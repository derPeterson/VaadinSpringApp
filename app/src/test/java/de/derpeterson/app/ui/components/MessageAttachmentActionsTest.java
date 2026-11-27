package de.derpeterson.app.ui.components;

import static de.derpeterson.app.ConfirmDialogTestActions.click;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.function.SerializableRunnable;
import com.vaadin.flow.server.StreamResourceRegistry;
import com.vaadin.flow.server.VaadinSession;
import de.derpeterson.app.helper.text.MessageAttachmentLink;
import de.derpeterson.app.helper.ui.NotificationHelper;
import de.derpeterson.app.helper.ui.NotificationHelper.NotificationType;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.service.MessageAttachmentService;
import de.derpeterson.app.service.MessageAttachmentService.Attachment;
import de.derpeterson.app.service.MessageAttachmentService.Draft;
import de.derpeterson.app.service.MessageAttachmentService.DraftAttachments;
import de.derpeterson.app.service.MessageAttachmentService.Problem;
import de.derpeterson.app.service.SupportTicketService;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;

class MessageAttachmentActionsTest {
  private final UI ui = new UI();
  private final MockHttpServletRequest request = new MockHttpServletRequest();
  private final MessageAttachmentService service = mock(MessageAttachmentService.class);
  private final Draft draft = new Draft(UUID.randomUUID(), 1L, UUID.randomUUID());
  private final MessageProperties texts =
      MessageProperties.forLocale(new CustomI18NProvider(), Locale.ENGLISH);
  private final CosmosRichTextEditor input = new CosmosRichTextEditor(2000);
  private MessageAttachmentEditor attachments;

  @BeforeEach
  void createDraftEditor() {
    VaadinSession session = mock(VaadinSession.class);
    when(session.hasLock()).thenReturn(true);
    when(session.getResourceRegistry()).thenReturn(new StreamResourceRegistry(session));
    when(session.getLocale()).thenReturn(Locale.ENGLISH);
    VaadinSession.setCurrent(session);
    ui.getInternals().setSession(session);
    UI.setCurrent(ui);
    request.getSession();
    when(service.maximumAttachmentCount()).thenReturn(3);
    when(service.startDraft(request))
        .thenReturn(new Draft(UUID.randomUUID(), draft.ownerId(), draft.sessionKey()));
    attachments = new MessageAttachmentEditor(service, request, texts, input);
  }

  @AfterEach
  void removeDraftEditor() {
    descendants(ui)
        .filter(Dialog.class::isInstance)
        .map(Dialog.class::cast)
        .toList()
        .forEach(Dialog::close);
    ui.removeAll();
    UI.setCurrent(null);
    VaadinSession.setCurrent(null);
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void editingDescriptionUpdatesTheAttachmentAndInlineImageAlternative(boolean isImage) {
    Attachment file = file(isImage, "Original");
    Attachment updated =
        new Attachment(
            file.id(),
            "Revised",
            file.width(),
            file.height(),
            file.originalFilename(),
            file.byteCount(),
            file.createdAt(),
            file.mediaType());
    show(file);
    if (isImage) {
      input.setValue(
          "<p><img src=\"" + MessageAttachmentLink.url(file.id()) + "\" alt=\"Original\"></p>");
    }
    when(service.describe(request.getSession(false), draft, file.id(), "Revised"))
        .thenReturn(updated);
    when(service.draftAttachments(request.getSession(false), draft)).thenReturn(List.of(updated));

    action(row(file), texts.getMessageFileEdit()).click();
    Dialog dialog = dialog("cosmos-message-image-description-dialog");
    TextField description = field(dialog);
    assertEquals("Original", description.getValue());
    assertEquals(
        isImage ? texts.getMessageImageDescription() : texts.getMessageFileDescription(),
        description.getLabel());
    description.setValue("Revised");
    action(dialog, texts.getAccountSettingsSave()).click();

    assertFalse(dialog.isOpened());
    assertEquals(List.of(updated), attachments.snapshot().attachments());
    if (isImage) {
      assertTrue(input.getValue().contains("alt=\"Revised\""));
    } else {
      assertTrue(input.isEmpty());
    }
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void deletionShowsTheAttachmentDescriptionAndRemovesItsReferences(boolean isImage) {
    Attachment file = file(isImage, "About this attachment");
    show(file);
    input.setValue(
        "<p>Keep <a href=\""
            + MessageAttachmentLink.reference(file.id())
            + "\">this label</a>"
            + (isImage ? " <img src=\"" + MessageAttachmentLink.url(file.id()) + "\">" : "")
            + "</p>");
    String originalText = input.getValue();
    when(service.draftAttachments(request.getSession(false), draft)).thenReturn(List.of());
    String label = isImage ? texts.getMessageImageDelete() : texts.getMessageFileDelete();
    PortalConfirmationDialog confirmation =
        (PortalConfirmationDialog) ReflectionTestUtils.getField(attachments, "deleteImageDialog");

    action(row(file), label).click();

    assertTrue(confirmation.isOpened());
    Div context = (Div) ReflectionTestUtils.getField(confirmation, "confirmationContextDiv");
    assertTrue(context.getElement().getTextRecursively().contains(file.originalFilename()));
    assertTrue(context.getElement().getTextRecursively().contains("About this attachment"));
    assertEquals(isImage, descendants(context).anyMatch(Image.class::isInstance));
    Button cancel = (Button) ReflectionTestUtils.getField(confirmation, "cancelButton");
    click(cancel);
    assertEquals(originalText, input.getValue());
    verify(service, never()).remove(request.getSession(false), draft, file.id());

    action(row(file), label).click();
    Button confirm = (Button) ReflectionTestUtils.getField(confirmation, "confirmButton");
    click(confirm);

    verify(service).remove(request.getSession(false), draft, file.id());
    assertTrue(input.getValue().contains("Keep this label"));
    assertFalse(input.getValue().contains(file.id().toString()));
    assertFalse(attachments.hasAttachments());
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void theLinkDialogUsesTheFileNameOrImageHintAndClosesAfterInsert(boolean isImage) {
    Attachment file = file(isImage, "Description");
    show(file);
    Component attachmentRow = row(file);
    assertEquals(
        isImage,
        descendants(attachmentRow)
            .anyMatch(component ->
                component
                    .getElement()
                    .getClassList()
                    .contains("cosmos-message-attachment-insert")));

    action(attachmentRow, texts.getMessageImageInsertLink()).click();

    Dialog dialog = dialog("cosmos-message-attachment-link-dialog");
    assertEquals(
        isImage ? texts.getMessageImageLinkPlaceholder() : file.originalFilename(),
        field(dialog).getValue());
    field(dialog).clear();
    action(dialog, texts.getMessageImageInsertLink()).click();

    assertFalse(dialog.isOpened());
    assertEquals(List.of(file), attachments.snapshot().attachments());
  }

  @Test
  void confirmationCannotDeleteAnAttachmentAfterTheEditorSwitchesDrafts() {
    Attachment file = file(false, "Description");
    show(file);
    action(row(file), texts.getMessageFileDelete()).click();
    PortalConfirmationDialog confirmation =
        (PortalConfirmationDialog) ReflectionTestUtils.getField(attachments, "deleteImageDialog");

    attachments.restore(null);
    Button confirm = (Button) ReflectionTestUtils.getField(confirmation, "confirmButton");
    click(confirm);

    verify(service, never()).remove(request.getSession(false), draft, file.id());
    assertFalse(attachments.hasAttachments());
  }

  @Test
  void aQuotaRejectionRequiresConsentAndTheNoticeClosesOnceCapacityReturns() {
    Attachment file = file(false, "Description");
    show(file);
    SupportTicketService tickets = mock(SupportTicketService.class);
    attachments.configureDraftStorageRelease(tickets);
    NotificationHelper notifications = mock(NotificationHelper.class);
    ComponentUtil.setData(ui, NotificationHelper.class, notifications);
    Notification quotaNotice = mock(Notification.class);
    when(notifications.showErrorWithAction(
            any(), any(), any(), eq(AppIcon.MESSAGE_SQUARE_PLUS), any()))
        .thenReturn(quotaNotice);

    ReflectionTestUtils.invokeMethod(attachments, "showUploadLimit", Problem.QUOTA);

    ArgumentCaptor<SerializableRunnable> requestAction =
        ArgumentCaptor.forClass(SerializableRunnable.class);
    verify(notifications)
        .showErrorWithAction(
            argThat(title -> title.get().equals(texts.getBaseFailedTitle())),
            argThat(message -> message.get().equals(texts.getMessageFileDraftQuota())),
            argThat(label -> label.get().equals(texts.getDraftStorageRequestAction())),
            eq(AppIcon.MESSAGE_SQUARE_PLUS),
            requestAction.capture());
    verify(tickets, never()).requestDraftStorageRelease(request);
    requestAction.getValue().run();
    PortalConfirmationDialog confirmation =
        (PortalConfirmationDialog)
            ReflectionTestUtils.getField(attachments, "storageRequestDialog");
    assertTrue(confirmation.isOpened());

    Button confirm = (Button) ReflectionTestUtils.getField(confirmation, "confirmButton");
    click(confirm);

    verify(tickets).requestDraftStorageRelease(request);
    verify(notifications)
        .showTextNotification(
            argThat(title -> title.get().equals(texts.getBaseSuccessTitle())),
            argThat(message -> message.get().equals(texts.getDraftStorageRequestCreated())),
            eq(NotificationType.SUCCESS));
    when(service.hasDraftCapacity(request.getSession(false), draft)).thenReturn(true);
    ReflectionTestUtils.invokeMethod(attachments, "refreshAfterCleanup", request.getSession(false));
    verify(quotaNotice).close();
  }

  private void show(Attachment file) {
    when(service.draftAttachments(request.getSession(false), draft)).thenReturn(List.of(file));
    attachments.restore(new DraftAttachments(draft, List.of(file)));
    ui.add(input, attachments);
  }

  private Component row(Attachment attachment) {
    MessageAttachmentListItem item =
        new MessageAttachmentListItem(attachment, attachment.originalFilename());
    return ReflectionTestUtils.invokeMethod(attachments, "buildAttachmentRow", item);
  }

  private Dialog dialog(String className) {
    ui.getInternals().getStateTree().runExecutionsBeforeClientResponse();
    return descendants(ui)
        .filter(Dialog.class::isInstance)
        .map(Dialog.class::cast)
        .filter(Dialog::isOpened)
        .filter(dialog -> dialog.hasClassName(className))
        .findFirst()
        .orElseThrow();
  }

  private static TextField field(Dialog dialog) {
    return descendants(dialog)
        .filter(TextField.class::isInstance)
        .map(TextField.class::cast)
        .findFirst()
        .orElseThrow();
  }

  private static Button action(Component parent, String text) {
    Stream<Component> controls =
        parent instanceof Dialog dialog
            ? dialog
                .getFooter()
                .getElement()
                .getChildren()
                .flatMap(element -> element.getComponent().stream())
                .flatMap(MessageAttachmentActionsTest::descendants)
            : descendants(parent);
    return controls
        .filter(Button.class::isInstance)
        .map(Button.class::cast)
        .filter(button -> button.getText().equals(text))
        .findFirst()
        .orElseThrow();
  }

  private static Attachment file(boolean image, String description) {
    return new Attachment(
        UUID.randomUUID(),
        description,
        image ? 100 : 0,
        image ? 100 : 0,
        image ? "screenshot.png" : "notes.txt",
        1024,
        Instant.EPOCH,
        image ? "image/png" : "text/plain");
  }

  private static Stream<Component> descendants(Component root) {
    return Stream.concat(
        Stream.of(root), root.getChildren().flatMap(MessageAttachmentActionsTest::descendants));
  }
}
