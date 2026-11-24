package de.derpeterson.app.ui.components;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.UploadFormat;
import com.vaadin.flow.server.streams.UploadEvent;
import com.vaadin.flow.server.streams.UploadHandler;
import com.vaadin.flow.shared.Registration;
import de.derpeterson.app.helper.text.MessageImageLink;
import de.derpeterson.app.helper.text.RichTextContent;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.service.AvatarImageProcessor;
import de.derpeterson.app.service.MessageImageService;
import de.derpeterson.app.service.MessageImageService.Attachment;
import de.derpeterson.app.service.MessageImageService.Draft;
import de.derpeterson.app.service.MessageImageService.DraftImages;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Native Upload-Aktion und bearbeitbare Anhänge zu einem konkreten Nachrichtenentwurf. */
public final class MessageImageAttachmentEditor extends VerticalLayout {
  private static final String DRAFT_HEADER = "X-Message-Image-Draft";
  private static final String INLINE_HEADER = "X-Message-Image-Inline";

  private final transient MessageImageService messageImageService;
  private final transient HttpServletRequest request;
  private final MessageProperties texts;
  private final CosmosRichTextEditor editor;
  private final Button chooseImageButton = new Button(AppIcon.PICTURE.create());
  private final VerticalLayout rows = new VerticalLayout();
  private final Span feedback = new Span();
  private final Upload upload =
      new Upload(new ImageUploadHandler(), MessageImageLink.UPLOAD_TARGET);
  private final AtomicInteger activeUploads = new AtomicInteger();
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
    editor.getElement().setAttribute("data-image-attachments", "");
    setPadding(false);
    addClassName("cosmos-message-attachments");

    chooseImageButton.addThemeVariants(ButtonVariant.SMALL);
    upload.setUploadButton(chooseImageButton);
    upload.setUploadFormat(UploadFormat.RAW);
    upload.setMaxFiles(1);
    upload.setMaxFileSize(MessageImageService.DEFAULT_UPLOAD_LIMIT);
    upload.setAcceptedFileTypes("image/png", "image/jpeg", ".png", ".jpg", ".jpeg");
    upload.setDropAllowed(false);
    upload.addFileRejectedListener(_ -> showFeedback(texts.getMessageImageUploadFailed()));

    rows.setPadding(false);
    feedback.addClassName(CosmosCssClasses.PANEL_DESCRIPTION);
    feedback.getElement().setAttribute("role", "status");
    add(upload, rows, feedback);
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

  public void refreshTexts() {
    chooseImageButton.setText(texts.getMessageImageAttach());
    renderRows();
  }

  public boolean hasAttachments() {
    return !attachments.isEmpty();
  }

  public boolean uploading() {
    return activeUploads.get() > 0;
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
    upload.getElement().setProperty("headers", "{\"" + DRAFT_HEADER + "\":\"" + draft.id() + "\"}");
    upload.clearFileList();
    showFeedback("");
    renderRows();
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
      Attachment attachment = messageImageService.upload(uploadRequest, uploadDraft, stream);
      event
          .getUI()
          .accessSynchronously(() -> {
            if (uploadDraft.equals(draft)) {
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
            upload.clearFileList();
            showFeedback(
                full ? texts.getMessageImageTooMany() : texts.getMessageImageUploadFailed());
          }
        });
  }

  private void reload(HttpSession session) {
    attachments = messageImageService.draftAttachments(session, draft);
    upload.clearFileList();
    showFeedback("");
    renderRows();
    fireEvent(new AttachmentsChangedEvent(this));
  }

  private void renderRows() {
    rows.removeAll();
    for (Attachment attachment : attachments) {
      Button thumbnail = CosmosFormattedText.imageButton(attachment, texts);
      Span label = new Span(label(attachment));
      Button insertButton =
          new Button(texts.getMessageImageInsert(), AppIcon.PLUS.create(), _ -> insert(attachment));
      insertButton.addThemeVariants(ButtonVariant.SMALL, ButtonVariant.TERTIARY);
      Button editButton = new Button(AppIcon.EDIT.create(), _ -> editDescription(attachment));
      editButton.setAriaLabel(texts.getMessageImageEdit());
      editButton.addThemeVariants(ButtonVariant.SMALL, ButtonVariant.TERTIARY);
      Button deleteButton = new Button(AppIcon.TRASH.create(), _ -> remove(attachment));
      deleteButton.setAriaLabel(texts.getRichEditorClear() + " · " + label(attachment));
      deleteButton.addThemeVariants(
          ButtonVariant.SMALL, ButtonVariant.TERTIARY, ButtonVariant.ERROR);
      HorizontalLayout row =
          new HorizontalLayout(thumbnail, label, insertButton, editButton, deleteButton);
      row.setAlignItems(Alignment.CENTER);
      row.addClassName("cosmos-message-attachment-row");
      rows.add(row);
    }
    rows.setVisible(!attachments.isEmpty());
    upload.setEnabled(attachments.size() < MessageImageService.MAX_ATTACHMENTS);
  }

  private String label(Attachment attachment) {
    return attachment.description() == null
        ? texts.getMessageImageAttachment()
        : attachment.description();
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

  private void remove(Attachment attachment) {
    messageImageService.remove(request.getSession(false), draft, attachment.id());
    editor.setValue(RichTextContent.changeImage(editor.getValue(), attachment.id(), null));
    reload(request.getSession(false));
  }

  private void editDescription(Attachment attachment) {
    Dialog dialog = new Dialog();
    dialog.addClassName("cosmos-theme");
    dialog.setHeaderTitle(texts.getMessageImageEdit());
    TextField description = new TextField(texts.getMessageImageDescription());
    description.setMaxLength(MessageImageService.DESCRIPTION_LIMIT);
    description.setValue(attachment.description() == null ? "" : attachment.description());
    description.setWidthFull();
    dialog.add(description);

    Button close =
        new Button(texts.getNotificationsClose(), AppIcon.CLOSE.create(), _ -> dialog.close());
    Button save =
        new Button(
            texts.getAccountSettingsSave(),
            AppIcon.CHECK.create(),
            _ -> {
              Attachment updated =
                  messageImageService.describe(
                      request.getSession(false), draft, attachment.id(), description.getValue());
              String alternative = updated.description() == null ? "" : updated.description();
              editor.setValue(
                  RichTextContent.changeImage(editor.getValue(), attachment.id(), alternative));
              reload(request.getSession(false));
              dialog.close();
            });
    save.addThemeVariants(ButtonVariant.PRIMARY);
    dialog.getFooter().add(close, save);
    dialog.open();
  }

  private void showFeedback(String message) {
    feedback.setText(message);
    feedback.setVisible(!message.isEmpty());
  }

  private final class ImageUploadHandler implements UploadHandler {
    @Override
    public long getFileSizeMax() {
      return MessageImageService.DEFAULT_UPLOAD_LIMIT;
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
