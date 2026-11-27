package de.derpeterson.app.ui.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.upload.UploadManager.FileRejectedEvent;
import com.vaadin.flow.component.upload.UploadManager.FileRejectionReason;
import com.vaadin.flow.component.virtuallist.VirtualList;
import com.vaadin.flow.server.Command;
import com.vaadin.flow.server.StreamResourceRegistry;
import com.vaadin.flow.server.VaadinResponse;
import com.vaadin.flow.server.VaadinServletRequest;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.streams.UploadEvent;
import com.vaadin.flow.server.streams.UploadHandler;
import com.vaadin.flow.shared.Registration;
import de.derpeterson.app.config.UploadLimits;
import de.derpeterson.app.helper.text.MessageAttachmentLink;
import de.derpeterson.app.helper.ui.NotificationHelper;
import de.derpeterson.app.helper.ui.NotificationHelper.NotificationType;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.service.AvatarImageProcessor;
import de.derpeterson.app.service.MessageAttachmentService;
import de.derpeterson.app.service.MessageAttachmentService.Attachment;
import de.derpeterson.app.service.MessageAttachmentService.Draft;
import de.derpeterson.app.service.MessageAttachmentService.DraftAttachments;
import de.derpeterson.app.service.MessageAttachmentService.Problem;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.Serializable;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;

class MessageAttachmentEditorTest {
  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void uploadResultUpdatesOnlyTheDraftThatStartedTheTransfer(boolean switchDraft)
      throws IOException {
    MessageAttachmentService service = mock(MessageAttachmentService.class);
    MockHttpServletRequest request = new MockHttpServletRequest();
    Draft draft = new Draft(UUID.randomUUID(), 1L, UUID.randomUUID());
    Draft next = new Draft(UUID.randomUUID(), 1L, draft.sessionKey());
    when(service.startDraft(request)).thenReturn(draft, next);
    when(service.maximumAttachmentCount()).thenReturn(2);
    MessageProperties texts = MessageProperties.forLocale(new CustomI18NProvider(), Locale.ENGLISH);
    MessageAttachmentEditor attachments =
        new MessageAttachmentEditor(service, request, texts, new CosmosRichTextEditor(2000));
    attachments.restore(null);
    Attachment file =
        new Attachment(UUID.randomUUID(), null, 0, 0, "notes.txt", 5, Instant.EPOCH, "text/plain");
    VaadinServletRequest servletRequest = mock(VaadinServletRequest.class);
    when(servletRequest.getHeader("X-Message-Image-Draft")).thenReturn(draft.id().toString());
    UploadEvent upload = mock(UploadEvent.class);
    when(upload.getRequest()).thenReturn(servletRequest);
    when(upload.getFileName()).thenReturn("notes.txt");
    ByteArrayInputStream data = new ByteArrayInputStream(new byte[] {1, 2, 3, 4, 5});
    when(upload.getInputStream()).thenReturn(data);
    when(service.upload(servletRequest, draft, data, "notes.txt"))
        .thenAnswer(_ -> {
          assertTrue(attachments.uploading());
          if (switchDraft) {
            attachments.restore(null);
          }
          return file;
        });
    when(service.draftAttachments(null, draft)).thenReturn(List.of(file));

    UI uploadUi = mock(UI.class);
    when(upload.getUI()).thenReturn(uploadUi);
    doAnswer(
            invocation -> {
              invocation.getArgument(0, Command.class).execute();
              return null;
            })
        .when(uploadUi)
        .accessSynchronously(any(Command.class));
    UI currentUi = new UI();
    NotificationHelper notifications = mock(NotificationHelper.class);
    UI previousUi = UI.getCurrent();
    UI.setCurrent(currentUi);
    try {
      ComponentUtil.setData(currentUi, NotificationHelper.class, notifications);

      uploadHandler(attachments).handleUploadRequest(upload);

      assertFalse(attachments.uploading());
      assertEquals(switchDraft ? next : draft, attachments.snapshot().draft());
      assertEquals(switchDraft ? List.of() : List.of(file), attachments.snapshot().attachments());
      verify(notifications, times(switchDraft ? 0 : 1)).showSuccessWhenNoErrorIsOpen(any(), any());
      verify(upload, never()).reject();
    } finally {
      UI.setCurrent(previousUi);
    }
  }

  @Test
  void staleUploadIsRejectedBeforeReadingTheRequestBody() throws IOException {
    MessageAttachmentService service = mock(MessageAttachmentService.class);
    MockHttpServletRequest request = new MockHttpServletRequest();
    Draft draft = new Draft(UUID.randomUUID(), 1L, UUID.randomUUID());
    when(service.startDraft(request)).thenReturn(draft);
    MessageAttachmentEditor attachments =
        new MessageAttachmentEditor(
            service,
            request,
            MessageProperties.forLocale(new CustomI18NProvider(), Locale.ENGLISH),
            new CosmosRichTextEditor(2000));
    attachments.restore(null);
    UploadEvent upload = mock(UploadEvent.class);
    VaadinServletRequest servletRequest = mock(VaadinServletRequest.class);
    when(upload.getRequest()).thenReturn(servletRequest);

    uploadHandler(attachments).handleUploadRequest(upload);

    verify(upload).reject();
    verify(upload, never()).getInputStream();
    verify(service, never()).upload(any(), any(), any(), any());
    assertFalse(attachments.uploading());
  }

  @ParameterizedTest
  @CsvSource({
    "file limit, true",
    "image limit, true",
    "invalid image, false",
    "read failure, false"
  })
  void onlyLimitRejectionsReplaceTheRetryableTransferError(String scenario, boolean hasLimitHeader)
      throws IOException {
    MockHttpServletRequest request = new MockHttpServletRequest();
    MessageAttachmentService service = mock(MessageAttachmentService.class);
    Draft draft = new Draft(UUID.randomUUID(), 1L, UUID.randomUUID());
    when(service.startDraft(request)).thenReturn(draft);
    MessageProperties texts = MessageProperties.forLocale(new CustomI18NProvider(), Locale.ENGLISH);
    MessageAttachmentEditor attachments =
        new MessageAttachmentEditor(service, request, texts, new CosmosRichTextEditor(2000));
    attachments.restore(null);

    UploadEvent event = mock(UploadEvent.class);
    VaadinServletRequest servletRequest = mock(VaadinServletRequest.class);
    VaadinResponse response = mock(VaadinResponse.class);
    UI uploadUi = mock(UI.class);
    when(event.getRequest()).thenReturn(servletRequest);
    when(event.getResponse()).thenReturn(response);
    when(event.getUI()).thenReturn(uploadUi);
    when(servletRequest.getHeader("X-Message-Image-Draft")).thenReturn(draft.id().toString());
    when(servletRequest.getHeader("X-Message-Image-Inline")).thenReturn("clipboard");
    when(servletRequest.getHeader("X-Message-Image-Clipboard-Position")).thenReturn("1");
    ByteArrayInputStream data = new ByteArrayInputStream(new byte[] {1, 2});
    when(event.getInputStream()).thenReturn(data);
    Exception failure =
        switch (scenario) {
          case "file limit" -> new MessageAttachmentService.Rejected(Problem.FILE_TOO_LARGE);
          case "image limit" ->
              new AvatarImageProcessor.InvalidImage(AvatarImageProcessor.Problem.SIZE);
          case "invalid image" ->
              new AvatarImageProcessor.InvalidImage(AvatarImageProcessor.Problem.TYPE);
          case "read failure" -> new IOException("Test stream interrupted");
          default -> throw new IllegalArgumentException(scenario);
        };
    when(service.upload(servletRequest, draft, data, null)).thenThrow(failure);

    uploadHandler(attachments).handleUploadRequest(event);

    verify(event).reject();
    verify(response, times(hasLimitHeader ? 1 : 0)).setHeader("X-Cosmos-Upload-Limit", "true");
    verify(uploadUi, times(hasLimitHeader ? 1 : 0)).access(any(Command.class));
    assertFalse(attachments.uploading());
    assertFalse(attachments.hasAttachments());
  }

  @Test
  void reloadRestoresTheFormAndAttachmentsOnlyInTheMatchingDraftScope() {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.getSession();
    MessageAttachmentService service = mock(MessageAttachmentService.class);
    UUID key = UUID.randomUUID();
    Draft previous = new Draft(UUID.randomUUID(), 1L, key);
    Draft reloaded = new Draft(UUID.randomUUID(), 1L, key);
    Draft different = new Draft(UUID.randomUUID(), 1L, key);
    Attachment file =
        new Attachment(
            UUID.randomUUID(), "Notes", 0, 0, "notes.txt", 5, Instant.EPOCH, "text/plain");
    DraftAttachments retained = new DraftAttachments(previous, List.of(file));
    when(service.maximumAttachmentCount()).thenReturn(2);
    when(service.startDraft(request)).thenReturn(previous, different, reloaded);
    when(service.draftAttachments(request.getSession(false), previous)).thenReturn(List.of(file));
    when(service.resumeDraft(request.getSession(false), reloaded, previous.id()))
        .thenReturn(retained);
    when(service.resumeDraft(request.getSession(false), different, previous.id()))
        .thenReturn(new DraftAttachments(previous, List.of()));
    MessageProperties texts = MessageProperties.forLocale(new CustomI18NProvider(), Locale.ENGLISH);
    MessageAttachmentEditor first =
        new MessageAttachmentEditor(service, request, texts, new CosmosRichTextEditor(2000));
    first.setDraftStorageScope("notification");
    first.restore(null);
    first.saveFormDraft("Pending message");

    MessageAttachmentEditor ticket =
        new MessageAttachmentEditor(service, request, texts, new CosmosRichTextEditor(2000));
    ticket.setDraftStorageScope("support-62");
    AtomicReference<Serializable> restored = new AtomicReference<>();
    ticket.onFormDraftRestored(restored::set);
    ticket.restore(null);
    ticket.resumeDraft(different.id().toString(), previous.id().toString());
    assertNull(restored.get());
    assertEquals(different, ticket.snapshot().draft());

    MessageAttachmentEditor notification =
        new MessageAttachmentEditor(service, request, texts, new CosmosRichTextEditor(2000));
    notification.setDraftStorageScope("notification");
    notification.onFormDraftRestored(restored::set);
    AtomicInteger attachmentEvents = new AtomicInteger();
    notification.addMutationListener(_ -> attachmentEvents.incrementAndGet());
    notification.restore(null);
    notification.resumeDraft(previous.id().toString(), previous.id().toString());
    assertNull(restored.get());
    notification.resumeDraft(reloaded.id().toString(), previous.id().toString());
    assertEquals("Pending message", restored.get());
    assertEquals(retained, notification.snapshot());
    assertEquals(1, attachmentEvents.get());
  }

  @Test
  void cleanupRemovesDeletedFileAndImageReferencesWhilePreservingTheDraftText() {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.getSession();
    MessageAttachmentService service = mock(MessageAttachmentService.class);
    Draft draft = new Draft(UUID.randomUUID(), 1L, UUID.randomUUID());
    Attachment file =
        new Attachment(UUID.randomUUID(), null, 0, 0, "notes.txt", 5, Instant.EPOCH, "text/plain");
    Attachment picture =
        new Attachment(
            UUID.randomUUID(), "Overview", 20, 10, "overview.png", 5, Instant.EPOCH, "image/png");
    when(service.maximumAttachmentCount()).thenReturn(2);
    when(service.draftAttachments(request.getSession(false), draft))
        .thenReturn(List.of(file, picture), List.of(), List.of());
    Registration cleanupSubscription = mock(Registration.class);
    Registration limitsSubscription = mock(Registration.class);
    when(service.onCleanup(eq(1L), any())).thenReturn(cleanupSubscription);
    when(service.onUploadLimitsChanged(any())).thenReturn(limitsSubscription);
    MessageProperties texts = MessageProperties.forLocale(new CustomI18NProvider(), Locale.ENGLISH);
    CosmosRichTextEditor editor = new CosmosRichTextEditor(2000);
    MessageAttachmentEditor attachments =
        new MessageAttachmentEditor(service, request, texts, editor);
    UI ui = new UI();
    VaadinSession session = mock(VaadinSession.class);
    when(session.hasLock()).thenReturn(true);
    when(session.getResourceRegistry()).thenReturn(new StreamResourceRegistry(session));
    when(session.getLocale()).thenReturn(Locale.ENGLISH);
    ui.getInternals().setSession(session);
    VaadinSession.setCurrent(session);
    UI.setCurrent(ui);
    try {
      attachments.restore(new DraftAttachments(draft, List.of(file, picture)));
      ui.add(attachments);
      editor.setValue(
          "<p>Keep <a href=\""
              + MessageAttachmentLink.reference(file.id())
              + "\">the label</a> <img src=\""
              + MessageAttachmentLink.url(picture.id())
              + "\"></p>");
      AtomicInteger changes = new AtomicInteger();
      attachments.addMutationListener(_ -> changes.incrementAndGet());

      ReflectionTestUtils.invokeMethod(
          attachments, "refreshAfterCleanup", request.getSession(false));
      ReflectionTestUtils.invokeMethod(
          attachments, "refreshAfterCleanup", request.getSession(false));

      assertFalse(attachments.hasAttachments());
      assertTrue(editor.getValue().contains("Keep the label"));
      assertFalse(editor.getValue().contains("<img"));
      assertFalse(editor.getValue().contains("<a"));
      assertEquals(1, changes.get());
    } finally {
      ui.remove(attachments);
      UI.setCurrent(null);
      VaadinSession.setCurrent(null);
    }
    verify(cleanupSubscription).remove();
    verify(limitsSubscription).remove();
  }

  @ParameterizedTest
  @CsvSource({
    "de, 5, 5, 'JPG/JPEG, PNG, PDF, ZIP oder TXT, maximal 5 MB pro Datei'",
    "de, 10, 100, 'JPG/JPEG oder PNG bis 10 MB pro Datei · PDF, ZIP oder TXT bis 100 MB pro Datei'",
    "en, 5, 2, 'JPG/JPEG or PNG up to 5 MB per file · PDF, ZIP or TXT up to 2 MB per file'"
  })
  void displaysTheApplicableLimitForEachAttachmentType(
      String language, int imageLimitMegabytes, int fileLimitMegabytes, String expectedHintText) {
    MessageAttachmentService attachmentService = mock(MessageAttachmentService.class);
    when(attachmentService.imageUploadLimit())
        .thenReturn(imageLimitMegabytes * UploadLimits.BYTES_PER_MB);
    when(attachmentService.fileUploadLimit())
        .thenReturn(fileLimitMegabytes * UploadLimits.BYTES_PER_MB);
    MessageProperties texts =
        MessageProperties.forLocale(new CustomI18NProvider(), Locale.forLanguageTag(language));
    MessageAttachmentEditor attachmentEditor =
        new MessageAttachmentEditor(
            attachmentService, new MockHttpServletRequest(), texts, new CosmosRichTextEditor(2000));

    Span uploadHintSpan = (Span) ReflectionTestUtils.getField(attachmentEditor, "uploadHintSpan");
    Button chooseFileButton =
        (Button) ReflectionTestUtils.getField(attachmentEditor, "chooseFileButton");
    assertEquals(expectedHintText, uploadHintSpan.getText());
    assertEquals(expectedHintText, chooseFileButton.getElement().getAttribute("aria-description"));
  }

  @ParameterizedTest
  @CsvSource({
    "de, Gespeicherte Anhänge, Keine gespeicherten Anhänge.",
    "en, Saved attachments, No saved attachments."
  })
  void attachmentSectionsKeepTheirManualStateWhenRestoringFiles(
      String language, String expectedTitle, String expectedEmptyText) {
    MessageAttachmentService attachmentService = mock(MessageAttachmentService.class);
    MockHttpServletRequest uploadRequest = new MockHttpServletRequest();
    MessageProperties texts =
        MessageProperties.forLocale(new CustomI18NProvider(), Locale.forLanguageTag(language));
    MessageAttachmentEditor attachmentEditor =
        new MessageAttachmentEditor(
            attachmentService, uploadRequest, texts, new CosmosRichTextEditor(2000));
    Details savedAttachmentsDetails =
        (Details) ReflectionTestUtils.getField(attachmentEditor, "savedAttachmentsDetails");
    Details attachmentDetails =
        (Details) ReflectionTestUtils.getField(attachmentEditor, "attachmentDetails");
    Span titleSpan =
        (Span) ReflectionTestUtils.getField(attachmentEditor, "savedAttachmentsTitleSpan");
    Span countSpan =
        (Span) ReflectionTestUtils.getField(attachmentEditor, "savedAttachmentsCountSpan");
    HorizontalLayout emptyStateLayout =
        (HorizontalLayout)
            ReflectionTestUtils.getField(attachmentEditor, "savedAttachmentsEmptyLayout");
    VirtualList<?> savedAttachmentsList =
        (VirtualList<?>) ReflectionTestUtils.getField(attachmentEditor, "attachmentVirtualList");

    assertFalse(attachmentDetails.isOpened());
    assertTrue(savedAttachmentsDetails.isOpened());
    assertEquals(expectedTitle, titleSpan.getText());
    assertEquals("(0)", countSpan.getText());
    assertEquals(expectedEmptyText, emptyStateLayout.getElement().getTextRecursively());
    assertTrue(emptyStateLayout.isVisible());
    assertFalse(savedAttachmentsList.isVisible());

    savedAttachmentsDetails.setOpened(false);
    Draft draft = new Draft(UUID.randomUUID(), 1L, UUID.randomUUID());
    Attachment file =
        new Attachment(UUID.randomUUID(), null, 0, 0, "notes.txt", 1, Instant.EPOCH, "text/plain");
    when(attachmentService.draftAttachments(uploadRequest.getSession(false), draft))
        .thenReturn(List.of(file));
    attachmentEditor.restore(new DraftAttachments(draft, List.of(file)));

    assertFalse(attachmentDetails.isOpened());
    assertFalse(savedAttachmentsDetails.isOpened());
    assertEquals("(1)", countSpan.getText());
    assertFalse(emptyStateLayout.isVisible());
    assertTrue(savedAttachmentsList.isVisible());

    attachmentDetails.setOpened(true);
    savedAttachmentsDetails.setOpened(true);
    attachmentEditor.restore(new DraftAttachments(draft, List.of(file)));
    assertTrue(attachmentDetails.isOpened());
    assertTrue(savedAttachmentsDetails.isOpened());
  }

  @ParameterizedTest
  @CsvSource({
    "de, archive.zip, FILE_TOO_LARGE, Fehlgeschlagen, Dateianhänge dürfen maximal 25 MB groß sein.",
    "de, capture.PNG, IMAGE_TOO_LARGE, Fehlgeschlagen, Bildanhänge dürfen maximal 5 MB groß sein.",
    "en, archive.zip, FILE_TOO_LARGE, Failed, File attachments must not exceed 25 MB each.",
    "en, capture.PNG, IMAGE_TOO_LARGE, Failed, Image attachments must not exceed 5 MB each."
  })
  void oversizedAttachmentsReportTheirLimitBeforeAndDuringTransfer(
      String language,
      String filename,
      Problem problem,
      String expectedTitle,
      String expectedMessage) {
    MessageAttachmentService attachmentService = mock(MessageAttachmentService.class);
    when(attachmentService.imageUploadLimit()).thenReturn(5 * UploadLimits.BYTES_PER_MB);
    when(attachmentService.fileUploadLimit()).thenReturn(25 * UploadLimits.BYTES_PER_MB);
    Draft draft = new Draft(UUID.randomUUID(), 1L, UUID.randomUUID());
    MockHttpServletRequest uploadRequest = new MockHttpServletRequest();
    when(attachmentService.startDraft(uploadRequest)).thenReturn(draft);
    MessageProperties texts =
        MessageProperties.forLocale(new CustomI18NProvider(), Locale.forLanguageTag(language));
    MessageAttachmentEditor attachmentEditor =
        new MessageAttachmentEditor(
            attachmentService, uploadRequest, texts, new CosmosRichTextEditor(2000));
    NotificationHelper notificationHelper = mock(NotificationHelper.class);
    UI ui = new UI();
    UI previousUi = UI.getCurrent();
    UI.setCurrent(ui);
    try {
      ComponentUtil.setData(ui, NotificationHelper.class, notificationHelper);
      ReflectionTestUtils.invokeMethod(attachmentEditor, "connectUploadManager");
      attachmentEditor.restore(null);
      ComponentUtil.fireEvent(
          attachmentEditor,
          new FileRejectedEvent(
              attachmentEditor, true, FileRejectionReason.FILE_TOO_LARGE, filename));
      verify(notificationHelper)
          .showTextNotification(
              argThat(title -> expectedTitle.equals(title.get())),
              argThat(message -> expectedMessage.equals(message.get())),
              eq(NotificationType.ERROR));

      UploadEvent uploadEvent = mock(UploadEvent.class);
      VaadinResponse response = mock(VaadinResponse.class);
      UI uploadUi = mock(UI.class);
      when(uploadEvent.getResponse()).thenReturn(response);
      when(uploadEvent.getUI()).thenReturn(uploadUi);
      doAnswer(
              invocation -> {
                invocation.getArgument(0, Command.class).execute();
                return null;
              })
          .when(uploadUi)
          .access(any(Command.class));
      ReflectionTestUtils.invokeMethod(
          uploadHandler(attachmentEditor), "reject", uploadEvent, draft, problem);

      verify(response).setHeader("X-Cosmos-Upload-Limit", "true");
      verify(uploadEvent).reject();
      verify(notificationHelper, times(2))
          .showTextNotification(
              argThat(title -> expectedTitle.equals(title.get())),
              argThat(message -> expectedMessage.equals(message.get())),
              eq(NotificationType.ERROR));
      assertFalse(((Span) ReflectionTestUtils.getField(attachmentEditor, "feedback")).isVisible());
    } finally {
      UI.setCurrent(previousUi);
    }
  }

  @Test
  void aTransferFailureKeepsTheRetryableUploadStatus() {
    MessageProperties texts = MessageProperties.forLocale(new CustomI18NProvider(), Locale.GERMAN);
    MessageAttachmentEditor attachmentEditor =
        new MessageAttachmentEditor(
            mock(MessageAttachmentService.class),
            new MockHttpServletRequest(),
            texts,
            new CosmosRichTextEditor(2000));
    UploadEvent uploadEvent = mock(UploadEvent.class);
    Draft draft = new Draft(UUID.randomUUID(), 1L, UUID.randomUUID());

    ReflectionTestUtils.invokeMethod(
        uploadHandler(attachmentEditor), "reject", uploadEvent, draft, Problem.UNAVAILABLE);

    verify(uploadEvent).reject();
    verify(uploadEvent, never()).getResponse();
    verify(uploadEvent, never()).getUI();
  }

  private static UploadHandler uploadHandler(MessageAttachmentEditor editor) {
    return (UploadHandler) ReflectionTestUtils.getField(editor, "uploadHandler");
  }
}
