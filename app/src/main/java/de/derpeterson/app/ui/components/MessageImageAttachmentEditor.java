package de.derpeterson.app.ui.components;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.popover.Popover;
import com.vaadin.flow.component.popover.PopoverPosition;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.UploadFormat;
import com.vaadin.flow.component.upload.UploadI18N;
import com.vaadin.flow.component.virtuallist.VirtualList;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.function.SerializableRunnable;
import com.vaadin.flow.server.streams.UploadEvent;
import com.vaadin.flow.server.streams.UploadHandler;
import com.vaadin.flow.shared.Registration;
import de.derpeterson.app.helper.text.MessageImageLink;
import de.derpeterson.app.helper.text.RichTextContent;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.i18n.UserNotificationTexts;
import de.derpeterson.app.service.AvatarImageProcessor;
import de.derpeterson.app.service.MessageImageService;
import de.derpeterson.app.service.MessageImageService.Attachment;
import de.derpeterson.app.service.MessageImageService.Draft;
import de.derpeterson.app.service.MessageImageService.DraftImages;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serializable;
import java.text.NumberFormat;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/** Native Upload-Aktion und bearbeitbare Anhänge zu einem konkreten Nachrichtenentwurf. */
@StyleSheet("custom-theme/cosmos-message-attachments.css")
public final class MessageImageAttachmentEditor extends VerticalLayout {
  private static final String DRAFT_HEADER = "X-Message-Image-Draft";
  private static final String INLINE_HEADER = "X-Message-Image-Inline";

  private final transient MessageImageService messageImageService;
  private final transient HttpServletRequest request;
  private final MessageProperties texts;
  private final CosmosRichTextEditor editor;
  private final Button chooseImageButton = new Button();
  private final Span attachmentsTitleSpan = new Span();
  private final Span attachmentCountSpan = new Span();
  private final Details attachmentDetails = new Details();
  private final VirtualList<AttachmentListItem> attachmentVirtualList = new VirtualList<>();
  private final PortalConfirmationDialog deleteImageDialog;
  private final Span feedback = new Span();
  private final Upload upload =
      new Upload(new ImageUploadHandler(), MessageImageLink.UPLOAD_TARGET);
  private final AtomicInteger activeUploads = new AtomicInteger();
  private boolean uploadBatchActive;
  private volatile Draft draft;
  private List<Attachment> attachments = List.of();

  public MessageImageAttachmentEditor(
      MessageImageService messageImageService,
      HttpServletRequest request,
      MessageProperties texts,
      CosmosRichTextEditor editor) {
    this.messageImageService = messageImageService;
    this.request = request;
    this.texts = texts;
    this.editor = editor;
    deleteImageDialog = new PortalConfirmationDialog(texts, "message-image-delete-dialog");
    editor.getElement().setAttribute("data-image-attachments", "");
    setPadding(false);
    addClassName("cosmos-message-attachments");

    configureUpload();
    configureAttachmentList();
    refreshTexts();

    addAttachListener(_ -> {
      if (draft == null) {
        restore(null);
      }
      editor
          .getElement()
          .executeJs("window.CosmosMessageImages.connect(this, $0)", upload.getElement());
    });
  }

  private void configureUpload() {
    chooseImageButton.addClassName("cosmos-message-image-choose");
    upload.setUploadButton(chooseImageButton);
    upload.setUploadFormat(UploadFormat.RAW);
    upload.setAcceptedMimeTypes("image/png", "image/jpeg");
    upload.setAcceptedFileExtensions(".png", ".jpg", ".jpeg");
    upload.setDropAllowed(true);
    upload.addClassName("cosmos-message-image-drop");
    upload.setWidthFull();
    upload.addFileRejectedListener(event -> showFeedback(event.getErrorMessage()));
    upload
        .getElement()
        .addEventListener(
            "upload-start",
            _ -> {
              if (!uploadBatchActive) {
                showFeedback("");
              }
              uploadBatchActive = true;
              attachmentDetails.setOpened(true);
            });
    upload.addAllFinishedListener(_ -> {
      uploadBatchActive = false;
      upload.clearFileList();
      updateUploadLimit();
    });
  }

  private void configureAttachmentList() {
    Span separatorSpan = new Span("·");
    separatorSpan.getElement().setAttribute("aria-hidden", "true");
    Span summarySpan = new Span(attachmentsTitleSpan, separatorSpan, attachmentCountSpan);
    summarySpan.addClassName("cosmos-message-attachments-summary");

    attachmentVirtualList.addClassName("cosmos-message-attachment-list");
    attachmentVirtualList.setWidthFull();
    attachmentVirtualList.setRenderer(new ComponentRenderer<>(this::buildAttachmentRow));
    feedback.addClassName(CosmosCssClasses.PANEL_DESCRIPTION);
    feedback.getElement().setAttribute("role", "status");

    VerticalLayout detailsContentLayout =
        new VerticalLayout(upload, feedback, attachmentVirtualList);
    detailsContentLayout.addClassName("cosmos-message-attachments-content");
    detailsContentLayout.setPadding(false);
    detailsContentLayout.setSpacing(false);
    attachmentDetails.addClassName("cosmos-message-attachments-details");
    attachmentDetails.setWidthFull();
    attachmentDetails.setSummary(summarySpan);
    attachmentDetails.add(detailsContentLayout);
    add(attachmentDetails, deleteImageDialog);
  }

  public void refreshTexts() {
    chooseImageButton.setAriaLabel(texts.getMessageImageAttach());
    attachmentsTitleSpan.setText(texts.getMessageImageAttachments());
    upload.setI18n(
        new UploadI18N()
            .setDropFiles(
                new UploadI18N.DropFiles()
                    .setOne(texts.getMessageImageDrop())
                    .setMany(texts.getMessageImageDrop()))
            .setError(
                new UploadI18N.Error()
                    .setIncorrectFileType(texts.getMessageImageUploadFailed())
                    .setFileIsTooBig(texts.getMessageImageUploadFailed())
                    .setTooManyFiles(texts.getMessageImageTooMany())));
    renderRows();
  }

  public boolean hasAttachments() {
    return !attachments.isEmpty();
  }

  public boolean uploading() {
    return uploadBatchActive || activeUploads.get() > 0;
  }

  public DraftImages snapshot() {
    if (uploading()) {
      showFeedback(texts.getMessageImageBusy());
      throw new MessageImageService.Rejected(MessageImageService.Problem.UNAVAILABLE);
    }
    return rememberedDraft();
  }

  public DraftImages rememberedDraft() {
    return draft == null ? null : new DraftImages(draft, attachments);
  }

  public void restore(DraftImages selection) {
    if (selection == null) {
      draft = messageImageService.startDraft(request);
      attachments = List.of();
    } else {
      draft = selection.draft();
      attachments = messageImageService.draftAttachments(request.getSession(false), draft);
    }
    upload.setMaxFileSize(messageImageService.uploadLimit());
    upload.getElement().setProperty("headers", "{\"" + DRAFT_HEADER + "\":\"" + draft.id() + "\"}");
    upload.clearFileList();
    uploadBatchActive = false;
    attachmentDetails.setOpened(!attachments.isEmpty());
    showFeedback("");
    renderRows();
    updateUploadLimit();
  }

  public Registration addMutationListener(
      com.vaadin.flow.component.ComponentEventListener<AttachmentsChangedEvent> listener) {
    return addListener(AttachmentsChangedEvent.class, listener);
  }

  public static final class AttachmentsChangedEvent
      extends com.vaadin.flow.component.ComponentEvent<MessageImageAttachmentEditor> {
    private AttachmentsChangedEvent(MessageImageAttachmentEditor source) {
      super(source, false);
    }
  }

  private void receive(UploadEvent event) throws IOException {
    Draft uploadDraft = draft;
    if (uploadDraft == null
        || !uploadDraft.id().toString().equals(event.getRequest().getHeader(DRAFT_HEADER))) {
      event.reject();
      return;
    }
    boolean insertInline = "true".equals(event.getRequest().getHeader(INLINE_HEADER));
    HttpServletRequest uploadRequest = (HttpServletRequest) event.getRequest();
    HttpSession session = uploadRequest.getSession(false);
    activeUploads.incrementAndGet();
    try (InputStream stream = event.getInputStream()) {
      Attachment attachment =
          messageImageService.upload(
              uploadRequest, uploadDraft, stream, insertInline ? null : event.getFileName());
      event
          .getUI()
          .accessSynchronously(() -> {
            if (uploadDraft.equals(draft)) {
              attachmentDetails.setOpened(true);
              reload(session);
              if (insertInline) {
                insert(attachment);
              }
            }
          });
    } catch (MessageImageService.Rejected failure) {
      reject(event, uploadDraft, failure.problem() == MessageImageService.Problem.FULL);
    } catch (AvatarImageProcessor.InvalidImage
        | IOException
        | org.springframework.security.access.AccessDeniedException _) {
      reject(event, uploadDraft, false);
    } finally {
      activeUploads.decrementAndGet();
    }
  }

  private void reject(UploadEvent event, Draft uploadDraft, boolean full) {
    event.reject();
    event
        .getUI()
        .access(() -> {
          if (uploadDraft.equals(draft)) {
            showFeedback(
                full ? texts.getMessageImageTooMany() : texts.getMessageImageUploadFailed());
          }
        });
  }

  private void reload(HttpSession session) {
    attachments = messageImageService.draftAttachments(session, draft);
    renderRows();
    if (!uploading()) {
      updateUploadLimit();
    }
    fireEvent(new AttachmentsChangedEvent(this));
  }

  private void updateUploadLimit() {
    int maximumCount = messageImageService.maximumAttachmentCount();
    if (maximumCount == 0) {
      upload.setMaxFiles(-1);
      upload.setEnabled(true);
    } else {
      int remainingCount = maximumCount - attachments.size();
      upload.setMaxFiles(Math.max(1, remainingCount));
      upload.setEnabled(remainingCount > 0);
    }
  }

  private void renderRows() {
    List<AttachmentListItem> attachmentListItems = attachmentListItems();
    attachmentVirtualList.setItems(attachmentListItems);
    attachmentVirtualList.setVisible(!attachmentListItems.isEmpty());
    attachmentVirtualList
        .getStyle()
        .set(
            "--cosmos-message-attachment-visible-rows",
            Integer.toString(Math.min(5, attachmentListItems.size())));

    NumberFormat numbers = NumberFormat.getIntegerInstance(CustomI18NProvider.getCurrentLocale());
    String attachedCountText = numbers.format(attachments.size());
    int maximumCount = messageImageService.maximumAttachmentCount();
    attachmentCountSpan.setText(
        maximumCount == 0
            ? attachedCountText
            : texts.getMessageImageAttachmentCount(
                attachedCountText, numbers.format(maximumCount)));
  }

  private List<AttachmentListItem> attachmentListItems() {
    Set<String> reservedNames = new HashSet<>();
    for (Attachment attachment : attachments) {
      reservedNames.add(filename(attachment));
    }
    Map<String, Integer> filenameCounters = new HashMap<>();
    return attachments.stream()
        .map(attachment -> {
          String filename = filename(attachment);
          int occurrence = filenameCounters.merge(filename, 1, Integer::sum);
          if (occurrence == 1) {
            return new AttachmentListItem(attachment, filename);
          }
          int extensionStartIndex = filename.lastIndexOf('.');
          if (extensionStartIndex <= 0) {
            extensionStartIndex = filename.length();
          }
          String baseName = filename.substring(0, extensionStartIndex);
          String extension = filename.substring(extensionStartIndex);
          String displayName = baseName + " (" + occurrence + ")" + extension;
          while (!reservedNames.add(displayName)) {
            occurrence = filenameCounters.merge(filename, 1, Integer::sum);
            displayName = baseName + " (" + occurrence + ")" + extension;
          }
          return new AttachmentListItem(attachment, displayName);
        })
        .toList();
  }

  private record AttachmentListItem(Attachment attachment, String displayName)
      implements Serializable {}

  private Component buildAttachmentRow(AttachmentListItem item) {
    Attachment attachment = item.attachment();
    Button thumbnailButton = CosmosFormattedText.imageButton(attachment, texts);
    Button insertButton =
        new Button(texts.getMessageImageInsert(), AppIcon.PLUS.create(), _ -> insert(attachment));
    insertButton.addThemeVariants(ButtonVariant.SMALL, ButtonVariant.TERTIARY);
    Button moreActionsButton = new Button(AppIcon.ELLIPSIS.create());
    moreActionsButton.setAriaLabel(
        texts.getNotificationsMoreActions() + " · " + item.displayName());
    moreActionsButton.addThemeVariants(ButtonVariant.SMALL, ButtonVariant.TERTIARY);
    Popover actionsPopover = createActionsPopover(item, moreActionsButton);

    HorizontalLayout actionsLayout =
        new HorizontalLayout(insertButton, moreActionsButton, actionsPopover);
    actionsLayout.addClassName("cosmos-message-attachment-actions");
    HorizontalLayout row =
        new HorizontalLayout(thumbnailButton, attachmentMetadata(item), actionsLayout);
    row.setAlignItems(Alignment.CENTER);
    row.addClassName("cosmos-message-attachment-row");
    row.getElement()
        .addEventListener("dblclick", _ -> CosmosFormattedText.openImage(attachment, texts))
        .setFilter(
            "!event.composedPath().some(node => node.localName === 'vaadin-button' || node.localName === 'vaadin-popover')");
    return row;
  }

  private VerticalLayout attachmentMetadata(AttachmentListItem item) {
    Attachment attachment = item.attachment();
    Span filenameSpan = new Span(item.displayName());
    filenameSpan.addClassName("cosmos-message-attachment-filename");
    Locale locale = CustomI18NProvider.getCurrentLocale();
    NumberFormat numbers = NumberFormat.getNumberInstance(locale);
    numbers.setMaximumFractionDigits(1);
    String sizeText =
        attachment.byteCount() < 1024
            ? numbers.format(attachment.byteCount()) + " B"
            : numbers.format(attachment.byteCount() / 1024.0) + " KiB";
    String dateText =
        UserNotificationTexts.formatNotificationTimestamp(attachment.createdAt(), locale);
    Span attachmentDetailsSpan = new Span(sizeText + " · " + dateText);
    attachmentDetailsSpan.addClassName(CosmosCssClasses.PANEL_DESCRIPTION);
    VerticalLayout metadataLayout = new VerticalLayout(filenameSpan, attachmentDetailsSpan);
    metadataLayout.setPadding(false);
    metadataLayout.setSpacing(false);
    metadataLayout.addClassName("cosmos-message-attachment-metadata");
    return metadataLayout;
  }

  private String filename(Attachment attachment) {
    return attachment.originalFilename() == null
        ? texts.getMessageImageClipboard()
        : attachment.originalFilename();
  }

  private Popover createActionsPopover(AttachmentListItem item, Button moreActionsButton) {
    Popover actionsPopover = new Popover();
    actionsPopover.setTarget(moreActionsButton);
    actionsPopover.setPosition(PopoverPosition.BOTTOM_END);
    actionsPopover.setAriaLabel(texts.getNotificationsMoreActions());
    actionsPopover.addClassName("cosmos-notification-actions-popover");

    Button descriptionButton =
        createMenuAction(
            texts.getMessageImageEdit(),
            AppIcon.EDIT,
            actionsPopover,
            () -> editDescription(item.attachment()));
    Button linkButton =
        createMenuAction(
            texts.getMessageImageInsertLink(),
            AppIcon.EDITOR_LINK,
            actionsPopover,
            () -> insertAttachmentLink(item.attachment()));
    Button downloadButton =
        createMenuAction(
            texts.getMessageImageDownload(),
            AppIcon.DOWNLOAD,
            actionsPopover,
            () -> download(item.attachment()));
    Button deleteButton =
        createMenuAction(
            texts.getMessageImageDelete(),
            AppIcon.TRASH,
            actionsPopover,
            () -> confirmDeletion(item));
    deleteButton.addThemeVariants(ButtonVariant.ERROR);
    VerticalLayout menuLayout =
        new VerticalLayout(linkButton, descriptionButton, downloadButton, deleteButton);
    menuLayout.setPadding(false);
    menuLayout.setSpacing(false);
    menuLayout.addClassNames(
        "cosmos-notification-detail-tools", "cosmos-theme", CosmosCssClasses.REFERENCE_OVERLAY);
    actionsPopover.add(menuLayout);
    return actionsPopover;
  }

  private static Button createMenuAction(
      String label, AppIcon icon, Popover actionsPopover, SerializableRunnable action) {
    Button actionButton =
        new Button(
            label,
            icon.create(),
            _ -> {
              actionsPopover.close();
              action.run();
            });
    actionButton.addThemeVariants(ButtonVariant.TERTIARY);
    return actionButton;
  }

  private void download(Attachment attachment) {
    getElement()
        .executeJs(
            "return window.CosmosMessageImages.download($0, $1)",
            MessageImageLink.url(attachment.id()),
            attachment.originalFilename())
        .then(
            Boolean.class,
            downloaded -> {
              if (!Boolean.TRUE.equals(downloaded)) {
                showFeedback(texts.getMessageImageUnavailable());
              }
            });
  }

  private void confirmDeletion(AttachmentListItem item) {
    Draft currentDraft = draft;
    deleteImageDialog.open(
        new PortalConfirmationDialog.Prompt(
            texts::getMessageImageDelete,
            texts::getPortalSessionCheckSelection,
            texts::getMessageImageDeleteQuestion,
            texts::getMessageImageDeleteExplanation,
            () -> {
              HorizontalLayout contextLayout =
                  new HorizontalLayout(
                      CosmosFormattedText.imageButton(item.attachment(), texts),
                      attachmentMetadata(item));
              contextLayout.setAlignItems(Alignment.CENTER);
              return contextLayout;
            },
            () -> "",
            texts::getPortalDeleteAction,
            true),
        () -> {
          if (currentDraft.equals(draft)) {
            remove(item.attachment());
          }
        });
  }

  private void insert(Attachment attachment) {
    String alternative = attachment.description() == null ? "" : attachment.description();
    editor
        .getElement()
        .executeJs(
            "window.CosmosMessageImages.insert(this, $0, $1)",
            MessageImageLink.url(attachment.id()),
            alternative);
  }

  private void insertAttachmentLink(Attachment attachment) {
    Draft currentDraft = draft;
    Dialog linkDialog =
        CosmosFormattedText.imageDialog(
            texts.getMessageImageInsertLink(), AppIcon.EDITOR_LINK, texts);
    TextField linkTextField = new TextField(texts.getMessageImageLinkText());
    linkTextField.setValue(texts.getMessageImageLinkPlaceholder());
    linkTextField.setPlaceholder(texts.getMessageImageLinkPlaceholder());
    linkTextField.setMaxLength(MessageImageService.DESCRIPTION_LIMIT);
    linkTextField.setClearButtonVisible(true);
    linkTextField.setAutofocus(true);
    linkTextField.setWidthFull();
    linkDialog.add(linkTextField);

    Button closeButton =
        new Button(texts.getNotificationsClose(), AppIcon.CLOSE.create(), _ -> linkDialog.close());
    Button insertButton =
        new Button(
            texts.getMessageImageInsertLink(),
            AppIcon.CHECK.create(),
            _ -> {
              if (currentDraft.equals(draft)
                  && attachments.stream().anyMatch(image -> image.id().equals(attachment.id()))) {
                String linkText = linkTextField.getValue().strip();
                editor
                    .getElement()
                    .executeJs(
                        "window.CosmosMessageImages.insertLink(this, $0, $1)",
                        MessageImageLink.reference(attachment.id()),
                        linkText.isEmpty() ? texts.getMessageImageLinkPlaceholder() : linkText);
              }
              linkDialog.close();
            });
    insertButton.addThemeVariants(ButtonVariant.PRIMARY);
    Div dialogActionsDiv = new Div(closeButton, insertButton);
    dialogActionsDiv.addClassNames(
        "cosmos-dialog-actions", CosmosCssClasses.EQUAL_WIDTH_DIALOG_ACTIONS);
    linkDialog.getFooter().add(dialogActionsDiv);
    linkDialog.open();
  }

  private void remove(Attachment attachment) {
    messageImageService.remove(request.getSession(false), draft, attachment.id());
    editor.setValue(RichTextContent.changeImage(editor.getValue(), attachment.id(), null));
    reload(request.getSession(false));
  }

  private void editDescription(Attachment attachment) {
    Draft currentDraft = draft;
    Dialog dialog =
        CosmosFormattedText.imageDialog(texts.getMessageImageEdit(), AppIcon.EDIT, texts);
    dialog.addClassName("cosmos-message-image-description-dialog");
    TextField description = new TextField(texts.getMessageImageDescription());
    description.setMaxLength(MessageImageService.DESCRIPTION_LIMIT);
    description.setValue(attachment.description() == null ? "" : attachment.description());
    description.setPlaceholder(texts.getMessageImageDescriptionPlaceholder());
    description.setClearButtonVisible(true);
    description.setAutofocus(true);
    description.setWidthFull();
    Div descriptionHintDiv =
        new Div(AppIcon.INFO_CIRCLE.create(), new Span(texts.getMessageImageDescriptionHint()));
    descriptionHintDiv.addClassName("cosmos-panel-hint");
    VerticalLayout dialogFormLayout = new VerticalLayout(description, descriptionHintDiv);
    dialogFormLayout.setPadding(false);
    dialogFormLayout.addClassNames("cosmos-dialog-form", "account-change-dialog-form");
    dialog.add(dialogFormLayout);

    Button close =
        new Button(texts.getNotificationsClose(), AppIcon.CLOSE.create(), _ -> dialog.close());
    Button save =
        new Button(
            texts.getAccountSettingsSave(),
            AppIcon.CHECK.create(),
            _ -> {
              if (currentDraft.equals(draft)) {
                saveDescription(attachment, description.getValue());
                dialog.close();
              }
            });
    save.addThemeVariants(ButtonVariant.PRIMARY);
    Div dialogActionsDiv = new Div(close, save);
    dialogActionsDiv.addClassNames(
        "cosmos-dialog-actions", CosmosCssClasses.EQUAL_WIDTH_DIALOG_ACTIONS);
    dialog.getFooter().add(dialogActionsDiv);
    dialog.open();
  }

  private void saveDescription(Attachment attachment, String description) {
    Attachment updated =
        messageImageService.describe(
            request.getSession(false), draft, attachment.id(), description);
    String alternative = updated.description() == null ? "" : updated.description();
    editor.setValue(RichTextContent.changeImage(editor.getValue(), attachment.id(), alternative));
    reload(request.getSession(false));
  }

  private void showFeedback(String message) {
    feedback.setText(message);
    feedback.setVisible(!message.isEmpty());
  }

  private final class ImageUploadHandler implements UploadHandler {
    @Override
    public long getFileSizeMax() {
      return messageImageService.uploadLimit();
    }

    @Override
    public long getRequestSizeMax() {
      return getFileSizeMax();
    }

    @Override
    public long getFileCountMax() {
      return 1;
    }

    @Override
    public void handleUploadRequest(UploadEvent event) throws IOException {
      receive(event);
    }
  }
}
