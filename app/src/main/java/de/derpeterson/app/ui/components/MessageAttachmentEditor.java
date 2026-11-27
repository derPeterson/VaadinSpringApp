package de.derpeterson.app.ui.components;

import com.vaadin.flow.component.ClientCallable;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Text;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.details.DetailsVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Hr;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.SvgIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.popover.Popover;
import com.vaadin.flow.component.popover.PopoverPosition;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.UploadButton;
import com.vaadin.flow.component.upload.UploadDropZone;
import com.vaadin.flow.component.upload.UploadFileList;
import com.vaadin.flow.component.upload.UploadFileListI18N;
import com.vaadin.flow.component.upload.UploadFormat;
import com.vaadin.flow.component.upload.UploadManager;
import com.vaadin.flow.component.virtuallist.VirtualList;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.function.SerializableConsumer;
import com.vaadin.flow.function.SerializableRunnable;
import com.vaadin.flow.server.streams.UploadEvent;
import com.vaadin.flow.server.streams.UploadHandler;
import com.vaadin.flow.shared.Registration;
import de.derpeterson.app.config.UploadLimits;
import de.derpeterson.app.helper.text.MessageAttachmentLink;
import de.derpeterson.app.helper.text.RichTextContent;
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
import de.derpeterson.app.service.SupportTicketService;
import de.derpeterson.app.service.SupportTicketService.DraftStorageRequestAlreadyOpen;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serializable;
import java.text.NumberFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.util.WebUtils;

/** Native Upload-Aktion und bearbeitbare Anhänge zu einem konkreten Nachrichtenentwurf. */
@StyleSheet("custom-theme/cosmos-message-attachments.css")
public final class MessageAttachmentEditor extends VerticalLayout {
  private static final String FORM_DRAFTS = MessageAttachmentEditor.class.getName() + ".formDrafts";

  private record FormDraft(String scope, Serializable content) implements Serializable {}

  private static final class FormDrafts implements Serializable {
    private final Map<Draft, FormDraft> entries = new HashMap<>();
  }

  private static final String DRAFT_HEADER = "X-Message-Image-Draft";
  private static final String LIMIT_REJECTION_HEADER = "X-Cosmos-Upload-Limit";
  private static final String INLINE_HEADER = "X-Message-Image-Inline";
  private static final String CLIPBOARD_POSITION_HEADER = "X-Message-Image-Clipboard-Position";

  private final transient MessageAttachmentService messageAttachmentService;
  private final transient HttpServletRequest request;
  private final MessageProperties texts;
  private final CosmosRichTextEditor editor;
  private final UploadButton chooseFileButton = new UploadButton();
  private final UploadDropZone dropZone = new UploadDropZone();
  private final UploadFileList uploadFiles = new UploadFileList();
  private final Details uploadQueue = new Details();
  private final Span uploadQueueTitle = new Span();
  private final Span uploadQueueCount = new Span("(0)");
  private final Span uploadQueueEmptyTextSpan = new Span();
  private final Span chooseFileLabelSpan = new Span();
  private final Span uploadHintSpan = new Span();
  private final Span attachmentsTitleSpan = new Span();
  private final Span attachmentCountSpan = new Span();
  private final Details attachmentDetails = new Details();
  private final Details savedAttachmentsDetails = new Details();
  private final Span savedAttachmentsTitleSpan = new Span();
  private final Span savedAttachmentsCountSpan = new Span();
  private final Span savedAttachmentsEmptyTextSpan = new Span();
  private final HorizontalLayout savedAttachmentsEmptyLayout =
      createAttachmentEmptyState(AppIcon.PAPERCLIP, savedAttachmentsEmptyTextSpan);
  private final VirtualList<MessageAttachmentListItem> attachmentVirtualList = new VirtualList<>();
  private final PortalConfirmationDialog deleteImageDialog;
  private final PortalConfirmationDialog storageRequestDialog;
  private transient SupportTicketService supportTickets;
  private transient Registration cleanupListener;
  private transient Registration uploadLimitsListener;
  private Notification storageLimitNotification;
  private final Span feedback = new Span();
  private final AtomicInteger activeUploads = new AtomicInteger();
  private final UploadHandler uploadHandler = new AttachmentUploadHandler();
  private UploadManager upload;
  private boolean uploadBatchActive;
  // Der Upload-Thread liest den Entwurf außerhalb der Vaadin-Sitzungssperre.
  private final AtomicReference<Draft> activeDraft = new AtomicReference<>();
  private String draftStorageScope;
  private SerializableConsumer<Serializable> formDraftRestorer;
  private List<Attachment> attachments = List.of();

  public MessageAttachmentEditor(
      MessageAttachmentService messageAttachmentService,
      HttpServletRequest request,
      MessageProperties texts,
      CosmosRichTextEditor editor) {
    this.messageAttachmentService = messageAttachmentService;
    this.request = request;
    this.texts = texts;
    this.editor = editor;
    deleteImageDialog = new PortalConfirmationDialog(texts, "message-image-delete-dialog");
    storageRequestDialog = new PortalConfirmationDialog(texts, "draft-storage-request");
    storageRequestDialog.addClassName("cosmos-draft-storage-request");
    editor.getElement().setAttribute("data-image-attachments", "");
    setPadding(false);
    setWidthFull();
    addClassName("cosmos-message-attachments");

    configureUpload();
    configureAttachmentList();
    refreshTexts();

    addAttachListener(event -> {
      UI ui = event.getUI();
      uploadLimitsListener =
          messageAttachmentService.onUploadLimitsChanged(() ->
              ui.access(() -> {
                if (isAttached()) {
                  refreshUploadLimits();
                }
              }));
      connectUploadManager();
      if (activeDraft.get() == null) {
        restore(null);
      } else {
        rememberDraftInTab();
      }
      if (activeDraft.get() != null) {
        HttpSession session = request.getSession(false);
        cleanupListener =
            messageAttachmentService.onCleanup(
                activeDraft.get().ownerId(), () -> ui.access(() -> refreshAfterCleanup(session)));
      }
      editor
          .getElement()
          .executeJs(
              "window.CosmosMessageImages.connect(this, $0, $1, $2, $3)",
              dropZone.getElement(),
              chooseFileButton.getElement(),
              uploadQueue.getElement(),
              attachmentDetails.getElement());
    });
    addDetachListener(_ -> {
      if (cleanupListener != null) {
        cleanupListener.remove();
        cleanupListener = null;
      }
      if (uploadLimitsListener != null) {
        uploadLimitsListener.remove();
        uploadLimitsListener = null;
      }
      storageRequestDialog.close();
    });
    add(storageRequestDialog);
  }

  public void configureDraftStorageRelease(SupportTicketService supportTickets) {
    this.supportTickets = supportTickets;
  }

  public void setDraftStorageScope(String draftStorageScope) {
    this.draftStorageScope = draftStorageScope;
  }

  public void onFormDraftRestored(SerializableConsumer<Serializable> restorer) {
    formDraftRestorer = restorer;
  }

  public void saveFormDraft(Serializable content) {
    HttpSession session = request.getSession(false);
    if (activeDraft.get() == null || draftStorageScope == null || session == null) {
      return;
    }
    synchronized (WebUtils.getSessionMutex(session)) {
      FormDrafts forms = (FormDrafts) session.getAttribute(FORM_DRAFTS);
      if (content == null) {
        if (forms != null) {
          forms.entries.remove(activeDraft.get());
        }
        return;
      }
      if (forms == null) {
        forms = new FormDrafts();
        session.setAttribute(FORM_DRAFTS, forms);
      }
      forms.entries.put(activeDraft.get(), new FormDraft(draftStorageScope, content));
    }
  }

  private Serializable retainedForm(HttpSession session, Draft retainedDraft) {
    synchronized (WebUtils.getSessionMutex(session)) {
      FormDrafts forms = (FormDrafts) session.getAttribute(FORM_DRAFTS);
      FormDraft form = forms == null ? null : forms.entries.get(retainedDraft);
      return form != null && form.scope().equals(draftStorageScope) ? form.content() : null;
    }
  }

  @ClientCallable
  public void resumeDraft(String currentDraftId, String retainedDraftId) {
    if (activeDraft.get() == null
        || !activeDraft.get().id().toString().equals(currentDraftId)
        || hasAttachments()
        || uploading()
        || !editor.isEmpty()) {
      return;
    }
    try {
      HttpSession session = request.getSession(false);
      DraftAttachments retained =
          messageAttachmentService.resumeDraft(
              session, activeDraft.get(), UUID.fromString(retainedDraftId));
      Serializable form =
          formDraftRestorer == null ? null : retainedForm(session, retained.draft());
      if (!retained.attachments().isEmpty() || form != null) {
        restore(retained);
        if (form != null) {
          formDraftRestorer.accept(form);
        }
        fireEvent(new AttachmentsChangedEvent(this));
        return;
      }
    } catch (IllegalArgumentException | AccessDeniedException _) {
      // Der Tab kann nach einer erneuten Anmeldung noch einen früheren Entwurf kennen.
    }
    rememberDraftInTab();
  }

  private void rememberDraftInTab() {
    if (draftStorageScope != null && isAttached()) {
      getElement()
          .executeJs(
              "window.CosmosMessageImages.rememberDraft(this, $0, $1)",
              draftStorageScope,
              activeDraft.get().id().toString());
    }
  }

  private void refreshAfterCleanup(HttpSession session) {
    Draft current = activeDraft.get();
    if (current == null || !isAttached()) {
      return;
    }
    try {
      List<Attachment> refreshed = messageAttachmentService.draftAttachments(session, current);
      if (!attachments.equals(refreshed)) {
        removeDeletedReferences(refreshed);
        updateAttachments(refreshed);
      }
      if (storageLimitNotification != null
          && messageAttachmentService.hasDraftCapacity(session, current)) {
        storageLimitNotification.close();
        storageLimitNotification = null;
      }
    } catch (MessageAttachmentService.Rejected | AccessDeniedException _) {
      // Die Sitzung kann zwischen Bereinigung und Aktualisierung abgelaufen sein.
    }
  }

  private void removeDeletedReferences(List<Attachment> retained) {
    Set<UUID> retainedIds = retained.stream().map(Attachment::id).collect(Collectors.toSet());
    String original = editor.getValue();
    String updated = original;
    for (Attachment attachment : attachments) {
      if (!retainedIds.contains(attachment.id())) {
        updated = RichTextContent.changeImage(updated, attachment.id(), null);
      }
    }
    if (!Objects.equals(original, updated)) {
      editor.setValue(updated);
    }
  }

  private void configureUpload() {
    SvgIcon uploadSvgIcon = AppIcon.UPLOAD.create();
    uploadSvgIcon.getElement().setAttribute("aria-hidden", "true");
    Span uploadIconSpan = new Span(uploadSvgIcon);
    uploadIconSpan.addClassName(CosmosCssClasses.PANEL_ICON);
    chooseFileLabelSpan.addClassName("cosmos-message-upload-title");
    uploadHintSpan.addClassName("cosmos-message-upload-hint");
    Span uploadContentSpan = new Span(uploadIconSpan, chooseFileLabelSpan, uploadHintSpan);
    uploadContentSpan.addClassName("cosmos-message-upload-content");
    chooseFileButton.getElement().appendChild(uploadContentSpan.getElement());
    chooseFileButton.addClassName("cosmos-message-image-choose");
    dropZone.setContent(chooseFileButton);
    dropZone.addClassName("cosmos-message-image-drop");
    dropZone.setWidthFull();
    dropZone.getElement().addEventListener("cosmos-upload-selection", _ -> clearFeedback());
    dropZone
        .getElement()
        .addEventListener(
            "cosmos-upload-limit-reached",
            _ -> {
              if (attachments.size() >= messageAttachmentService.maximumAttachmentCount()) {
                showUploadLimit(Problem.FULL);
              }
            });
    dropZone.getElement().addEventListener("upload-start", _ -> uploadBatchActive = true);
    dropZone
        .getElement()
        .addEventListener(
            "cosmos-hidden-upload-failure",
            event -> showHiddenUploadFailure(event.getEventData().get("event.detail").asString()))
        .addEventData("event.detail");
  }

  private void connectUploadManager() {
    if (upload != null) {
      return;
    }
    upload = new UploadManager(this);
    upload.setUploadHandler(uploadHandler, MessageAttachmentLink.UPLOAD_TARGET);
    upload.setUploadFormat(UploadFormat.RAW);
    upload.setAcceptedFileExtensions(".png", ".jpg", ".jpeg", ".pdf", ".zip", ".txt");
    upload.setAcceptedMimeTypes(
        "image/png",
        "image/jpeg",
        "application/pdf",
        "application/zip",
        "application/x-zip-compressed",
        "text/plain");
    chooseFileButton.setUploadManager(upload);
    dropZone.setUploadManager(upload);
    uploadFiles.setUploadManager(upload);
    upload.addFileRejectedListener(event -> {
      switch (event.getReason()) {
        case TOO_MANY_FILES -> showUploadLimit(Problem.FULL);
        case FILE_TOO_LARGE ->
            showUploadLimit(
                isImageFilename(event.getFileName())
                    ? Problem.IMAGE_TOO_LARGE
                    : Problem.FILE_TOO_LARGE);
        default -> showFeedback(texts::getMessageImageUploadFailed);
      }
    });
    upload.addAllFinishedListener(_ -> {
      uploadBatchActive = false;
      updateUploadLimit();
    });
    refreshUploadLimits();
    updateUploadLimit();
  }

  private static boolean isImageFilename(String filename) {
    String lower = Objects.requireNonNullElse(filename, "").toLowerCase(Locale.ROOT);
    return lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg");
  }

  private String uploadSizeLimitMessage(boolean image) {
    return image
        ? texts.getMessageImageUploadSizeError(
            messageAttachmentService.imageUploadLimit() / UploadLimits.BYTES_PER_MB)
        : texts.getMessageFileUploadSizeError(
            messageAttachmentService.fileUploadLimit() / UploadLimits.BYTES_PER_MB);
  }

  private void configureAttachmentList() {
    attachmentVirtualList.addClassName("cosmos-message-attachment-list");
    attachmentVirtualList.setWidthFull();
    attachmentVirtualList.setRenderer(new ComponentRenderer<>(this::buildAttachmentRow));
    feedback.addClassName(CosmosCssClasses.PANEL_DESCRIPTION);
    feedback.getElement().setAttribute("role", "status");

    uploadQueueCount.addClassName("cosmos-message-upload-queue-count");
    configureAttachmentSection(uploadQueue, uploadQueueTitle, uploadQueueCount);
    uploadQueue.add(
        createAttachmentEmptyState(AppIcon.UPLOAD, uploadQueueEmptyTextSpan), uploadFiles);
    uploadQueue.addClassName("cosmos-message-upload-queue");

    savedAttachmentsCountSpan.addClassName("cosmos-message-saved-attachments-count");
    configureAttachmentSection(
        savedAttachmentsDetails, savedAttachmentsTitleSpan, savedAttachmentsCountSpan);
    savedAttachmentsDetails.addClassName("cosmos-message-saved-attachments");
    savedAttachmentsDetails.setOpened(true);
    savedAttachmentsDetails.add(savedAttachmentsEmptyLayout, attachmentVirtualList);

    Hr uploadQueueSeparatorHr = new Hr();
    uploadQueueSeparatorHr.addClassName("cosmos-message-upload-queue-separator");
    VerticalLayout detailsContentLayout =
        new VerticalLayout(
            dropZone, uploadQueue, uploadQueueSeparatorHr, feedback, savedAttachmentsDetails);
    detailsContentLayout.addClassName("cosmos-message-attachments-content");
    detailsContentLayout.setPadding(false);
    detailsContentLayout.setSpacing(false);
    attachmentDetails.addClassName("cosmos-message-attachments-details");
    attachmentDetails.addThemeVariants(DetailsVariant.REVERSE);
    attachmentDetails.setWidthFull();
    attachmentDetails.setSummary(
        CosmosFormattedText.attachmentSummary(attachmentsTitleSpan, attachmentCountSpan));
    attachmentDetails.add(detailsContentLayout);
    attachmentDetails.addOpenedChangeListener(event -> {
      if (event.isOpened()) {
        refreshUploadLimits();
      }
    });
    add(attachmentDetails, deleteImageDialog);
  }

  private static void configureAttachmentSection(Details details, Span titleSpan, Span countSpan) {
    Span summarySpan = new Span(titleSpan, new Text(" "), countSpan);
    summarySpan.addClassName("cosmos-message-attachment-section-summary");
    details.setSummary(summarySpan);
    details.addClassName("cosmos-message-attachment-section");
    details.addThemeVariants(DetailsVariant.REVERSE);
    details.setWidthFull();
  }

  private static HorizontalLayout createAttachmentEmptyState(AppIcon icon, Span emptyTextSpan) {
    SvgIcon emptyStateSvgIcon = icon.create();
    emptyStateSvgIcon.getElement().setAttribute("aria-hidden", "true");
    HorizontalLayout emptyStateLayout = new HorizontalLayout(emptyStateSvgIcon, emptyTextSpan);
    emptyStateLayout.setWidthFull();
    emptyStateLayout.setPadding(false);
    emptyStateLayout.setSpacing(false);
    emptyStateLayout.setAlignItems(Alignment.CENTER);
    emptyStateLayout.addClassName("cosmos-message-attachment-empty");
    return emptyStateLayout;
  }

  public void refreshTexts() {
    storageRequestDialog.refreshTexts();
    String chooseFileLabel = texts.getMessageFileChoose();
    chooseFileLabelSpan.setText(chooseFileLabel);
    chooseFileButton.setAriaLabel(chooseFileLabel);
    refreshUploadLimits();
    attachmentsTitleSpan.setText(texts.getMessageImageAttachments());
    uploadQueueTitle.setText(texts.getMessageFileUploadQueueTitle());
    uploadQueueEmptyTextSpan.setText(texts.getMessageFileUploadQueueEmpty());
    savedAttachmentsTitleSpan.setText(texts.getMessageFileSavedAttachments());
    savedAttachmentsEmptyTextSpan.setText(texts.getMessageFileSavedAttachmentsEmpty());
    uploadQueue
        .getElement()
        .setAttribute("lang", CustomI18NProvider.getCurrentLocale().toLanguageTag());
    uploadQueue.getElement().setAttribute("data-queued", texts.getMessageFileUploadQueued());
    uploadQueue
        .getElement()
        .setAttribute("data-queue-status", texts.getMessageFileUploadQueueStatus());
    uploadQueue.getElement().setAttribute("data-uploading", texts.getMessageFileUploadInProgress());
    uploadFiles.setI18n(
        new UploadFileListI18N()
            .setUploading(
                new UploadFileListI18N.Uploading()
                    .setStatus(
                        new UploadFileListI18N.Uploading.Status()
                            .setConnecting(texts.getMessageFileUploadConnecting())
                            .setHeld(texts.getMessageFileUploadQueued())
                            .setProcessing(texts.getMessageFileUploadProcessing())
                            .setStalled(texts.getMessageFileUploadStalled()))
                    .setRemainingTime(
                        new UploadFileListI18N.Uploading.RemainingTime()
                            .setPrefix(texts.getMessageFileUploadRemaining())
                            .setUnknown(texts.getMessageFileUploadRemainingUnknown()))
                    .setError(
                        new UploadFileListI18N.Uploading.UploadError()
                            .setServerUnavailable(texts.getMessageFileTransferFailed())
                            .setUnexpectedServerError(texts.getMessageFileTransferFailed())))
            .setError(
                new UploadFileListI18N.Error()
                    .setIncorrectFileType(texts.getMessageImageUploadFailed())
                    .setFileIsTooBig(texts.getMessageImageUploadFailed())
                    .setTooManyFiles(
                        texts.getMessageImageTooMany(
                            messageAttachmentService.maximumAttachmentCount()))));
    renderRows();
  }

  private void refreshUploadLimits() {
    int imageLimitBytes = messageAttachmentService.imageUploadLimit();
    int fileLimitBytes = messageAttachmentService.fileUploadLimit();
    if (upload != null) {
      upload.setMaxFileSize(Math.max(imageLimitBytes, fileLimitBytes));
    }
    int imageLimitMb = imageLimitBytes / UploadLimits.BYTES_PER_MB;
    int fileLimitMb = fileLimitBytes / UploadLimits.BYTES_PER_MB;
    String uploadHintText =
        imageLimitMb == fileLimitMb
            ? texts.getMessageFileUploadHint(fileLimitMb)
            : texts.getMessageFileUploadHintWithImageLimit(imageLimitMb, fileLimitMb);
    uploadHintSpan.setText(uploadHintText);
    chooseFileButton.getElement().setAttribute("aria-description", uploadHintText);
    refreshAttachmentCount();
    if (!uploading()) {
      updateUploadLimit();
    }
  }

  public boolean hasAttachments() {
    return !attachments.isEmpty();
  }

  public boolean uploading() {
    return uploadBatchActive || activeUploads.get() > 0;
  }

  public DraftAttachments snapshot() {
    if (uploading()) {
      showFeedback(texts::getMessageImageBusy);
      throw new MessageAttachmentService.Rejected(MessageAttachmentService.Problem.UNAVAILABLE);
    }
    return rememberedDraft();
  }

  public DraftAttachments rememberedDraft() {
    Draft current = activeDraft.get();
    return current == null ? null : new DraftAttachments(current, attachments);
  }

  public void restore(DraftAttachments selection) {
    if (selection == null) {
      activeDraft.set(messageAttachmentService.startDraft(request));
      attachments = List.of();
    } else {
      activeDraft.set(selection.draft());
      attachments =
          messageAttachmentService.draftAttachments(request.getSession(false), activeDraft.get());
    }
    refreshUploadLimits();
    dropZone.getElement().setAttribute("data-upload-draft", activeDraft.get().id().toString());
    if (upload != null) {
      upload.clearFileList();
    }
    uploadBatchActive = false;
    uploadQueue.setOpened(false);
    clearFeedback();
    renderRows();
    updateUploadLimit();
    rememberDraftInTab();
  }

  public Registration addMutationListener(
      com.vaadin.flow.component.ComponentEventListener<AttachmentsChangedEvent> listener) {
    return addListener(AttachmentsChangedEvent.class, listener);
  }

  public static final class AttachmentsChangedEvent
      extends com.vaadin.flow.component.ComponentEvent<MessageAttachmentEditor> {
    private AttachmentsChangedEvent(MessageAttachmentEditor source) {
      super(source, false);
    }
  }

  private void showUploadLimit(Problem problem) {
    NotificationHelper notificationHelper = NotificationHelper.getInstance();
    switch (problem) {
      case FULL ->
          notificationHelper.showTextNotification(
              texts::getBaseFailedTitle,
              () -> texts.getMessageImageTooMany(messageAttachmentService.maximumAttachmentCount()),
              NotificationType.ERROR);
      case FILE_TOO_LARGE, IMAGE_TOO_LARGE ->
          notificationHelper.showTextNotification(
              texts::getBaseFailedTitle,
              () -> uploadSizeLimitMessage(problem == Problem.IMAGE_TOO_LARGE),
              NotificationType.ERROR);
      case QUOTA -> showDraftStorageLimit(texts::getMessageFileDraftQuota);
      default -> throw new IllegalArgumentException("Not an attachment limit: " + problem);
    }
  }

  private void showDraftStorageLimit(Supplier<String> message) {
    NotificationHelper notifications = NotificationHelper.getInstance();
    if (supportTickets == null) {
      storageLimitNotification =
          notifications.showTextNotification(
              texts::getBaseFailedTitle, message, 0, NotificationType.ERROR);
    } else {
      storageLimitNotification =
          notifications.showErrorWithAction(
              texts::getBaseFailedTitle,
              message,
              texts::getDraftStorageRequestAction,
              AppIcon.MESSAGE_SQUARE_PLUS,
              this::confirmDraftStorageRequest);
    }
  }

  private void confirmDraftStorageRequest() {
    storageRequestDialog.open(
        new PortalConfirmationDialog.Prompt(
            texts::getDraftStorageRequestAction,
            texts::getDraftStorageRequestSubject,
            texts::getDraftStorageRequestQuestion,
            texts::getDraftStorageRequestWarning,
            () -> null,
            texts::getDraftStorageRequestHint,
            texts::getDraftStorageRequestAction,
            false,
            AppIcon.CHECK::create),
        this::requestDraftStorageRelease);
  }

  private void requestDraftStorageRelease() {
    NotificationHelper notifications = NotificationHelper.getInstance();
    try {
      supportTickets.requestDraftStorageRelease(request);
      notifications.showTextNotification(
          texts::getBaseSuccessTitle,
          texts::getDraftStorageRequestCreated,
          NotificationType.SUCCESS);
    } catch (DraftStorageRequestAlreadyOpen _) {
      notifications.showTextNotification(
          texts::getDraftStorageRequestAlreadyOpen, NotificationType.WARNING);
    } catch (RuntimeException _) {
      notifications.showTextNotification(
          texts::getDraftStorageRequestFailed, NotificationType.ERROR);
    }
  }

  private void reload(HttpSession session) {
    updateAttachments(messageAttachmentService.draftAttachments(session, activeDraft.get()));
  }

  private void updateAttachments(List<Attachment> refreshedAttachments) {
    attachments = refreshedAttachments;
    renderRows();
    if (!uploading()) {
      updateUploadLimit();
    }
    fireEvent(new AttachmentsChangedEvent(this));
  }

  private void updateUploadLimit() {
    int maximumCount = messageAttachmentService.maximumAttachmentCount();
    int remainingCount = maximumCount - attachments.size();
    if (upload != null) {
      upload.setMaxFiles(Math.max(1, remainingCount));
      upload.setEnabled(remainingCount > 0);
    }
    editor.getElement().setAttribute("data-attachment-limit-reached", remainingCount <= 0);
  }

  private void renderRows() {
    List<MessageAttachmentListItem> attachmentListItems =
        MessageAttachmentListItem.from(attachments, texts);
    attachmentVirtualList.setItems(attachmentListItems);
    attachmentVirtualList.setVisible(!attachmentListItems.isEmpty());
    savedAttachmentsEmptyLayout.setVisible(attachmentListItems.isEmpty());
    attachmentVirtualList
        .getStyle()
        .set(
            "--cosmos-message-attachment-visible-rows",
            Integer.toString(Math.min(3, attachmentListItems.size())));

    refreshAttachmentCount();
  }

  private void refreshAttachmentCount() {
    NumberFormat numbers = NumberFormat.getIntegerInstance(CustomI18NProvider.getCurrentLocale());
    String attachedCountText = numbers.format(attachments.size());
    savedAttachmentsCountSpan.setText("(" + attachedCountText + ")");
    int maximumCount = messageAttachmentService.maximumAttachmentCount();
    attachmentCountSpan.setText(
        texts.getMessageImageAttachmentCount(attachedCountText, numbers.format(maximumCount)));
  }

  private Component buildAttachmentRow(MessageAttachmentListItem item) {
    Attachment attachment = item.attachment();
    Component thumbnail = CosmosFormattedText.attachmentPreviewButton(attachment, texts);
    HorizontalLayout actionsLayout = new HorizontalLayout();
    actionsLayout.addClassName("cosmos-message-attachment-actions");
    if (attachment.isImage()) {
      Button insertImageButton =
          new Button(texts.getMessageImageInsert(), AppIcon.PLUS.create(), _ -> insert(attachment));
      insertImageButton.setAriaLabel(insertImageButton.getText());
      insertImageButton.addClassName("cosmos-message-attachment-insert");
      insertImageButton.addThemeVariants(ButtonVariant.SMALL, ButtonVariant.TERTIARY);
      actionsLayout.add(insertImageButton);
    }
    Button moreActionsButton = new Button(AppIcon.ELLIPSIS.create());
    moreActionsButton.setAriaLabel(
        texts.getNotificationsMoreActions() + " · " + item.displayName());
    moreActionsButton.addThemeVariants(ButtonVariant.SMALL, ButtonVariant.TERTIARY);
    Popover actionsPopover = createActionsPopover(item, moreActionsButton);
    actionsLayout.add(moreActionsButton, actionsPopover);
    HorizontalLayout row = new HorizontalLayout(thumbnail, item.metadata(), actionsLayout);
    row.setAlignItems(Alignment.CENTER);
    row.addClassName("cosmos-message-attachment-row");
    row.getElement()
        .addEventListener(
            "dblclick",
            _ -> {
              if (attachment.isImage()) {
                CosmosFormattedText.openImage(attachment, texts);
              } else {
                download(attachment);
              }
            })
        .setFilter(
            "!event.composedPath().some(node => node.localName === 'vaadin-button' || node.localName === 'vaadin-popover')");
    Div listItemDiv = new Div(row);
    listItemDiv.addClassName("cosmos-message-attachment-list-item");
    return listItemDiv;
  }

  private Popover createActionsPopover(MessageAttachmentListItem item, Button moreActionsButton) {
    Popover actionsPopover = new Popover();
    actionsPopover.setTarget(moreActionsButton);
    actionsPopover.setPosition(PopoverPosition.BOTTOM_END);
    actionsPopover.setAriaLabel(texts.getNotificationsMoreActions());
    actionsPopover.addClassName("cosmos-message-attachment-popover");

    Button descriptionButton =
        createMenuAction(
            texts.getMessageFileEdit(),
            AppIcon.EDIT,
            actionsPopover,
            () -> editDescription(item.attachment()));
    Button linkButton =
        createMenuAction(
            texts.getMessageImageInsertLink(),
            AppIcon.EDITOR_LINK,
            actionsPopover,
            () -> insertAttachmentLink(item));
    Button downloadButton =
        createMenuAction(
            texts.getMessageImageDownload(),
            AppIcon.DOWNLOAD,
            actionsPopover,
            () -> download(item.attachment()));
    Button deleteButton =
        createMenuAction(
            item.attachment().isImage()
                ? texts.getMessageImageDelete()
                : texts.getMessageFileDelete(),
            AppIcon.TRASH,
            actionsPopover,
            () -> confirmDeletion(item));
    deleteButton.addClassName("cosmos-message-attachment-delete-action");
    Hr separator = new Hr();
    separator.addClassName("cosmos-message-attachment-menu-separator");
    VerticalLayout menuLayout =
        new VerticalLayout(linkButton, descriptionButton, downloadButton, separator, deleteButton);
    menuLayout.setPadding(false);
    menuLayout.setSpacing(false);
    menuLayout.addClassNames("cosmos-message-attachment-menu", "cosmos-theme");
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
    actionButton.addClassName(CosmosCssClasses.INLINE_BUTTON);
    return actionButton;
  }

  private void download(Attachment attachment) {
    getElement()
        .executeJs(
            "return window.CosmosMessageImages.download($0, $1)",
            MessageAttachmentLink.downloadUrl(attachment.id()),
            attachment.originalFilename())
        .then(
            Boolean.class,
            downloaded -> {
              if (!Boolean.TRUE.equals(downloaded)) {
                showFeedback(texts::getMessageFileDownloadFailed);
              }
            });
  }

  private void confirmDeletion(MessageAttachmentListItem item) {
    Draft currentDraft = activeDraft.get();
    boolean isImage = item.attachment().isImage();
    deleteImageDialog.open(
        new PortalConfirmationDialog.Prompt(
            isImage ? texts::getMessageImageDelete : texts::getMessageFileDelete,
            texts::getPortalSessionCheckSelection,
            isImage ? texts::getMessageImageDeleteQuestion : texts::getMessageFileDeleteQuestion,
            isImage
                ? texts::getMessageImageDeleteExplanation
                : texts::getMessageFileDeleteExplanation,
            () -> buildDeletionContext(item),
            () -> "",
            texts::getPortalDeleteAction,
            true),
        () -> {
          if (currentDraft.equals(activeDraft.get())) {
            remove(item.attachment());
          }
        });
  }

  private Component buildDeletionContext(MessageAttachmentListItem item) {
    Attachment attachment = item.attachment();
    Component preview =
        attachment.isImage()
            ? CosmosFormattedText.imageThumbnail(attachment, texts)
            : CosmosFormattedText.attachmentThumbnail(attachment, texts);
    HorizontalLayout contextLayout = new HorizontalLayout(preview, item.metadata());
    contextLayout.setAlignItems(Alignment.CENTER);
    contextLayout.setWidthFull();
    contextLayout.addClassNames("portal-context-card", "cosmos-message-attachment-delete-context");
    return contextLayout;
  }

  private void insert(Attachment attachment) {
    insert(attachment, null);
  }

  private void insert(Attachment attachment, String clipboardPosition) {
    String alternative = attachment.description() == null ? "" : attachment.description();
    editor
        .getElement()
        .executeJs(
            "window.CosmosMessageImages.insert(this, $0, $1, $2)",
            MessageAttachmentLink.url(attachment.id()),
            alternative,
            clipboardPosition);
  }

  private void insertAttachmentLink(MessageAttachmentListItem item) {
    Attachment attachment = item.attachment();
    Draft currentDraft = activeDraft.get();
    Dialog linkDialog =
        CosmosFormattedText.imageDialog(
            texts.getMessageImageInsertLink(), AppIcon.EDITOR_LINK, texts);
    linkDialog.addClassName("cosmos-message-attachment-link-dialog");
    TextField linkTextField = new TextField(texts.getMessageImageLinkText());
    String suggestedText =
        attachment.isImage() ? texts.getMessageImageLinkPlaceholder() : item.displayName();
    if (suggestedText.length() > MessageAttachmentService.DESCRIPTION_LIMIT) {
      suggestedText = texts.getMessageImageLinkPlaceholder();
    }
    String fallbackText = suggestedText;
    linkTextField.setValue(suggestedText);
    linkTextField.setPlaceholder(texts.getMessageImageLinkPlaceholder());
    linkTextField.setMaxLength(MessageAttachmentService.DESCRIPTION_LIMIT);
    linkTextField.setClearButtonVisible(true);
    linkTextField.setAutofocus(true);
    linkTextField.setWidthFull();
    VerticalLayout form = new VerticalLayout(linkTextField);
    form.setPadding(false);
    form.addClassNames("cosmos-dialog-form", "account-change-dialog-form");
    linkDialog.add(form);

    Button closeButton =
        new Button(texts.getNotificationsClose(), AppIcon.CLOSE.create(), _ -> linkDialog.close());
    Button insertButton =
        new Button(
            texts.getMessageImageInsertLink(),
            AppIcon.CHECK.create(),
            _ -> {
              if (currentDraft.equals(activeDraft.get())
                  && attachments.stream()
                      .anyMatch(
                          currentAttachment -> currentAttachment.id().equals(attachment.id()))) {
                String linkText = linkTextField.getValue().strip();
                editor
                    .getElement()
                    .executeJs(
                        "window.CosmosMessageImages.insertLink(this, $0, $1)",
                        MessageAttachmentLink.reference(attachment.id()),
                        linkText.isEmpty() ? fallbackText : linkText);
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
    messageAttachmentService.remove(request.getSession(false), activeDraft.get(), attachment.id());
    editor.setValue(RichTextContent.changeImage(editor.getValue(), attachment.id(), null));
    reload(request.getSession(false));
  }

  private void editDescription(Attachment attachment) {
    Draft currentDraft = activeDraft.get();
    boolean isImage = attachment.isImage();
    Dialog dialog =
        CosmosFormattedText.imageDialog(texts.getMessageFileEdit(), AppIcon.EDIT, texts);
    dialog.addClassName("cosmos-message-image-description-dialog");
    TextField description =
        new TextField(
            isImage ? texts.getMessageImageDescription() : texts.getMessageFileDescription());
    description.setMaxLength(MessageAttachmentService.DESCRIPTION_LIMIT);
    description.setValue(attachment.description() == null ? "" : attachment.description());
    description.setPlaceholder(
        isImage
            ? texts.getMessageImageDescriptionPlaceholder()
            : texts.getMessageFileDescriptionPlaceholder());
    description.setClearButtonVisible(true);
    description.setAutofocus(true);
    description.setWidthFull();
    Div descriptionHintDiv =
        new Div(
            AppIcon.INFO_CIRCLE.create(),
            new Span(
                isImage
                    ? texts.getMessageImageDescriptionHint()
                    : texts.getMessageFileDescriptionHint()));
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
              if (currentDraft.equals(activeDraft.get())) {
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
        messageAttachmentService.describe(
            request.getSession(false), activeDraft.get(), attachment.id(), description);
    if (updated.isImage()) {
      String alternative = updated.description() == null ? "" : updated.description();
      editor.setValue(RichTextContent.changeImage(editor.getValue(), attachment.id(), alternative));
    }
    reload(request.getSession(false));
  }

  private void showHiddenUploadFailure(String failedDraftId) {
    Draft failedDraft = activeDraft.get();
    if (failedDraft == null || !failedDraft.id().toString().equals(failedDraftId)) {
      return;
    }
    NotificationHelper notifications = NotificationHelper.getInstance();
    notifications.showErrorWithAction(
        texts::getMessageFileTransferFailed,
        texts::getMessageFileOpenAttachments,
        AppIcon.PAPERCLIP,
        () -> {
          notifications.closeAndClearAllNotifications();
          if (isAttached() && failedDraft.equals(activeDraft.get())) {
            attachmentDetails.setOpened(true);
            uploadQueue.setOpened(true);
            uploadQueue
                .getElement()
                .executeJs(
                    "(this.querySelector('vaadin-upload-file[error]') ?? this).scrollIntoView({ block: 'nearest' })");
          }
        });
  }

  private void showFeedback(Supplier<String> message) {
    if (attachmentDetails.isOpened()) {
      feedback.setText(message.get());
      feedback.setVisible(true);
    } else {
      NotificationHelper.getInstance()
          .showTextNotification(texts::getBaseFailedTitle, message, NotificationType.ERROR);
    }
  }

  private void clearFeedback() {
    feedback.setText("");
    feedback.setVisible(false);
  }

  private final class AttachmentUploadHandler implements UploadHandler {
    @Override
    public long getFileSizeMax() {
      return messageAttachmentService.uploadLimit();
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
      Draft uploadDraft = activeDraft.get();
      if (uploadDraft == null
          || !uploadDraft.id().toString().equals(event.getRequest().getHeader(DRAFT_HEADER))) {
        event.reject();
        return;
      }
      String placement = event.getRequest().getHeader(INLINE_HEADER);
      boolean fromClipboard = "clipboard".equals(placement);
      boolean insertInline = fromClipboard || "drop".equals(placement);
      String clipboardPosition =
          fromClipboard ? event.getRequest().getHeader(CLIPBOARD_POSITION_HEADER) : null;
      HttpServletRequest uploadRequest = (HttpServletRequest) event.getRequest();
      HttpSession session = uploadRequest.getSession(false);
      activeUploads.incrementAndGet();
      try (InputStream stream = event.getInputStream()) {
        Attachment attachment =
            messageAttachmentService.upload(
                uploadRequest, uploadDraft, stream, fromClipboard ? null : event.getFileName());
        event
            .getUI()
            .accessSynchronously(() ->
                uploadCompleted(uploadDraft, session, attachment, insertInline, clipboardPosition));
      } catch (MessageAttachmentService.Rejected failure) {
        reject(event, uploadDraft, failure.problem());
      } catch (AvatarImageProcessor.InvalidImage failure) {
        reject(
            event,
            uploadDraft,
            failure.problem() == AvatarImageProcessor.Problem.SIZE
                ? Problem.IMAGE_TOO_LARGE
                : Problem.UNAVAILABLE);
      } catch (IOException | AccessDeniedException _) {
        reject(event, uploadDraft, Problem.UNAVAILABLE);
      } finally {
        activeUploads.decrementAndGet();
      }
    }

    private void uploadCompleted(
        Draft uploadDraft,
        HttpSession session,
        Attachment attachment,
        boolean insertInline,
        String clipboardPosition) {
      if (!uploadDraft.equals(activeDraft.get())) {
        return;
      }
      reload(session);
      rememberDraftInTab();
      if (insertInline && attachment.isImage()) {
        insert(attachment, clipboardPosition);
      }
      NotificationHelper.getInstance()
          .showSuccessWhenNoErrorIsOpen(
              texts::getBaseSuccessTitle, texts::getMessageFileUploadSuccess);
    }

    private void reject(UploadEvent event, Draft uploadDraft, Problem problem) {
      boolean limitReached =
          switch (problem) {
            case FULL, QUOTA, FILE_TOO_LARGE, IMAGE_TOO_LARGE -> true;
            default -> false;
          };
      if (!limitReached) {
        event.reject();
        return;
      }
      event.getResponse().setHeader(LIMIT_REJECTION_HEADER, "true");
      event.reject();
      event
          .getUI()
          .access(() -> {
            if (uploadDraft.equals(activeDraft.get())) {
              showUploadLimit(problem);
            }
          });
    }
  }
}
