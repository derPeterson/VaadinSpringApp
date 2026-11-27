package de.derpeterson.app.ui.components;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.ModalityMode;
import com.vaadin.flow.component.Text;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dependency.NpmPackage;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.details.DetailsVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Hr;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.popover.Popover;
import com.vaadin.flow.component.popover.PopoverPosition;
import com.vaadin.flow.component.virtuallist.VirtualList;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import de.derpeterson.app.config.AppRouteConstants;
import de.derpeterson.app.helper.text.MessageAttachmentLink;
import de.derpeterson.app.helper.text.RichTextContent;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.service.MessageAttachmentService.Attachment;
import java.text.NumberFormat;
import java.util.List;
import java.util.UUID;

/** Textanzeige für vom Server geprüfte Formatierungen. */
@StyleSheet("custom-theme/cosmos-rich-text-content.css")
@StyleSheet("custom-theme/cosmos-message-attachments.css")
@JsModule("./cosmos-message-images.js")
@JsModule("./cosmos-code-highlight.js")
@NpmPackage(value = "prismjs", version = "1.30.0")
public final class CosmosFormattedText extends Div {
  private static final String ARIA_HIDDEN = "aria-hidden";
  private static final String OVERLAY_CLOSE = "cosmos-overlay-close";

  public enum AttachmentPresentation {
    TICKET,
    NOTIFICATION
  }

  public CosmosFormattedText(String plainText, String html, boolean canOpenAdministration) {
    this(plainText, html, canOpenAdministration, List.of(), null);
  }

  public CosmosFormattedText(
      String plainText,
      String html,
      boolean canOpenAdministration,
      List<Attachment> attachments,
      MessageProperties texts) {
    this(plainText, html, canOpenAdministration, attachments, texts, AttachmentPresentation.TICKET);
  }

  public CosmosFormattedText(
      String plainText,
      String html,
      boolean canOpenAdministration,
      List<Attachment> attachments,
      MessageProperties texts,
      AttachmentPresentation attachmentPresentation) {
    if (html == null) {
      setText(plainText);
    } else {
      RichTextContent content = RichTextContent.parse(html);
      String displayHtml =
          content.htmlForDisplay(
              number ->
                  canOpenAdministration
                      ? "/" + AppRouteConstants.ADMIN_ROUTE + "?section=support&ticket=" + number
                      : null,
              id ->
                  attachments.stream()
                      .filter(attachment -> attachment.id().equals(id))
                      .map(attachment ->
                          attachment.isImage()
                              ? MessageAttachmentLink.url(id)
                              : MessageAttachmentLink.downloadUrl(id))
                      .findFirst()
                      .orElse(null));
      if (displayHtml.contains("<")) {
        add(new Html("<div class=\"cosmos-formatted-text\">" + displayHtml + "</div>"));
        addAttachListener(_ -> getElement().executeJs("window.cosmosHighlightCodeBlocks(this)"));
      } else {
        setText(content.text());
      }
    }
    if (!attachments.isEmpty()) {
      boolean ticket = attachmentPresentation == AttachmentPresentation.TICKET;
      addAttachmentActions(
          attachments, texts, ticket, ticket && (plainText == null || plainText.isBlank()));
    }
  }

  private void addAttachmentActions(
      List<Attachment> attachments, MessageProperties texts, boolean ticket, boolean open) {
    List<Attachment> visibleAttachments = List.copyOf(attachments);
    getElement()
        .addEventListener(
            "message-image-open",
            event -> {
              UUID id =
                  MessageAttachmentLink.id(event.getEventData().get("event.detail.src").asString());
              visibleAttachments.stream()
                  .filter(image -> image.id().equals(id) && image.isImage())
                  .findFirst()
                  .ifPresent(image -> openImage(image, texts));
            })
        .addEventData("event.detail.src");

    List<MessageAttachmentListItem> items =
        MessageAttachmentListItem.from(visibleAttachments, texts);
    VerticalLayout attachmentRows = new VerticalLayout(readAttachmentList(items, texts, ticket));
    attachmentRows.addClassName("cosmos-message-attachments-content");
    attachmentRows.setPadding(false);
    attachmentRows.setSpacing(false);
    attachmentRows.setAlignItems(Alignment.STRETCH);
    attachmentRows
        .getStyle()
        .set(
            "--cosmos-message-attachment-visible-rows",
            Integer.toString(Math.min(3, items.size())));
    Span count =
        ticket
            ? new Span(
                NumberFormat.getIntegerInstance(CustomI18NProvider.getCurrentLocale())
                    .format(visibleAttachments.size()))
            : null;
    Details attachmentDetails =
        new Details(
            attachmentSummary(new Span(texts.getMessageImageAttachments()), count), attachmentRows);
    attachmentDetails.addClassNames(
        "cosmos-message-attachments-details", "cosmos-message-read-attachments");
    if (ticket) {
      attachmentDetails.addClassName("cosmos-message-ticket-attachments");
      attachmentDetails.addThemeVariants(DetailsVariant.AURA_NO_PADDING);
      Span filenameWidthsSpan =
          new Span(items.stream().map(item -> new Span(item.displayName())).toArray(Span[]::new));
      filenameWidthsSpan.addClassName("cosmos-message-ticket-filename-widths");
      filenameWidthsSpan.getElement().setAttribute(ARIA_HIDDEN, "true");
      add(filenameWidthsSpan);
    } else {
      Hr attachmentSeparator = new Hr();
      attachmentSeparator.addClassName("cosmos-message-read-attachments-separator");
      add(attachmentSeparator);
      attachmentDetails.setWidthFull();
    }
    attachmentDetails.addThemeVariants(DetailsVariant.REVERSE);
    attachmentDetails.setOpened(open);
    add(attachmentDetails);
    addAttachListener(_ ->
        getElement()
            .executeJs(
                "window.CosmosMessageImages.connectDisplay(this, $0, $1)",
                texts.getMessageImageAttachment(),
                texts.getMessageImageUnavailable()));
  }

  private static Component readAttachmentList(
      List<MessageAttachmentListItem> items, MessageProperties texts, boolean ticket) {
    if (ticket) {
      // Echte Zeilen tragen zur Breite der Sprechblase bei. Eine virtuelle Liste tut das nicht.
      VerticalLayout listRows =
          new VerticalLayout(
              items.stream()
                  .map(item -> readAttachmentRow(item, texts, true))
                  .toArray(Component[]::new));
      listRows.setSpacing(false);
      listRows.setPadding(false);
      listRows.setAlignItems(Alignment.STRETCH);
      Scroller attachmentScroller = new Scroller(listRows, Scroller.ScrollDirection.VERTICAL);
      attachmentScroller.addClassName("cosmos-message-attachment-list");
      return attachmentScroller;
    }

    VirtualList<MessageAttachmentListItem> attachmentVirtualList = new VirtualList<>();
    attachmentVirtualList.addClassName("cosmos-message-attachment-list");
    attachmentVirtualList.setWidthFull();
    attachmentVirtualList.setRenderer(
        new ComponentRenderer<>(item -> readAttachmentRow(item, texts, false)));
    attachmentVirtualList.setItems(items);
    return attachmentVirtualList;
  }

  static Span attachmentSummary(Span title, Span count) {
    Span icon = new Span(AppIcon.PAPERCLIP.create());
    icon.addClassName(CosmosCssClasses.PANEL_ICON);
    icon.getElement().setAttribute(ARIA_HIDDEN, "true");
    Span summary = new Span(icon, title);
    if (count != null) {
      Span separator = new Span("·");
      separator.addClassName("cosmos-message-attachments-summary-meta");
      separator.getElement().setAttribute(ARIA_HIDDEN, "true");
      count.addClassName("cosmos-message-attachments-summary-meta");
      summary.add(new Text(" "), separator, new Text(" "), count);
    }
    summary.addClassName("cosmos-message-attachments-summary");
    return summary;
  }

  private static Div readAttachmentRow(
      MessageAttachmentListItem item, MessageProperties texts, boolean ticket) {
    Attachment attachment = item.attachment();
    Button downloadButton =
        new Button(
            AppIcon.DOWNLOAD.create(), event -> downloadAttachment(attachment, event.getSource()));
    downloadButton.setAriaLabel(texts.getMessageImageDownload() + " · " + item.displayName());
    downloadButton.addThemeVariants(ButtonVariant.SMALL, ButtonVariant.TERTIARY);
    if (ticket) {
      downloadButton.addClassNames(CosmosCssClasses.INLINE_BUTTON, CosmosCssClasses.ICON_BUTTON);
    }
    Span filename = new Span(item.displayName());
    filename.addClassName("cosmos-message-attachment-filename");
    HorizontalLayout attachmentRow =
        new HorizontalLayout(attachmentPreviewButton(attachment, texts), filename, downloadButton);
    attachmentRow.addClassName("cosmos-message-attachment-row");
    attachmentRow.setAlignItems(Alignment.CENTER);
    Div listItem = new Div(attachmentRow);
    listItem.addClassName("cosmos-message-attachment-list-item");
    return listItem;
  }

  private static void downloadAttachment(Attachment attachment, Button trigger) {
    trigger
        .getElement()
        .executeJs(
            "window.CosmosMessageImages.download($0, $1, this.parentElement)",
            MessageAttachmentLink.downloadUrl(attachment.id()),
            attachment.originalFilename());
  }

  static Component attachmentThumbnail(Attachment attachment, MessageProperties texts) {
    if (!attachment.isImage()) {
      Div icon = new Div(fileIcon(attachment).create());
      icon.addClassName("cosmos-message-file-thumbnail");
      icon.getElement().setAttribute(ARIA_HIDDEN, "true");
      return icon;
    }
    Button open = new Button(imageThumbnail(attachment, texts), _ -> openImage(attachment, texts));
    open.addClassNames("cosmos-message-image-thumbnail-button", CosmosCssClasses.INLINE_BUTTON);
    open.setAriaLabel(label(attachment, texts));
    open.addThemeVariants(ButtonVariant.TERTIARY);
    return open;
  }

  static Component attachmentPreviewButton(Attachment attachment, MessageProperties texts) {
    Component thumbnail = attachmentThumbnail(attachment, texts);
    if (attachment.isImage()) {
      return thumbnail;
    }
    Button open = new Button(thumbnail, _ -> openAttachment(attachment, texts));
    open.addClassNames("cosmos-message-image-thumbnail-button", CosmosCssClasses.INLINE_BUTTON);
    open.setAriaLabel(
        texts.getMessageAttachmentOpen()
            + " · "
            + MessageAttachmentListItem.filename(attachment, texts));
    open.addThemeVariants(ButtonVariant.TERTIARY);
    return open;
  }

  private static AppIcon fileIcon(Attachment attachment) {
    return switch (attachment.mediaType()) {
      case "application/pdf" -> AppIcon.FILE_TYPE_PDF;
      case "application/zip" -> AppIcon.FILE_TYPE_ZIP;
      case "text/plain" -> AppIcon.FILE_TYPE_TXT;
      default -> AppIcon.FILE_TEXT;
    };
  }

  static Image imageThumbnail(Attachment attachment, MessageProperties texts) {
    Image thumbnail = image(attachment, texts);
    thumbnail.getElement().setAttribute("loading", "lazy");
    thumbnail.addClassName("cosmos-message-image-thumbnail");
    return thumbnail;
  }

  static void openImage(Attachment attachment, MessageProperties texts) {
    openAttachment(attachment, texts);
  }

  private static void openAttachment(Attachment attachment, MessageProperties texts) {
    String filename = MessageAttachmentListItem.filename(attachment, texts);
    Dialog dialog = new Dialog();
    dialog.addClassNames("cosmos-theme", "cosmos-message-image-dialog");
    dialog.setModality(ModalityMode.STRICT);
    dialog.setCloseOnEsc(true);
    dialog.setCloseOnOutsideClick(true);
    dialog.getElement().setProperty("ariaLabel", filename);

    Button infoButton = new Button(AppIcon.INFO_CIRCLE.create());
    infoButton.setAriaLabel(texts.getMessageAttachmentInfo());
    infoButton.addClassName(OVERLAY_CLOSE);
    Popover info = new Popover();
    info.setTarget(infoButton);
    info.setOpenOnClick(true);
    info.setOpenOnFocus(false);
    info.setOpenOnHover(false);
    info.setPosition(attachment.isImage() ? PopoverPosition.BOTTOM_END : PopoverPosition.TOP_END);
    info.setAriaLabel(texts.getMessageAttachmentInfo());
    info.addClassNames("cosmos-message-attachment-popover", "cosmos-message-attachment-info");
    info.add(new MessageAttachmentListItem(attachment, filename).metadata());
    Button downloadButton =
        new Button(
            AppIcon.DOWNLOAD.create(), event -> downloadAttachment(attachment, event.getSource()));
    downloadButton.setAriaLabel(texts.getMessageImageDownload());
    downloadButton.addClassName(OVERLAY_CLOSE);
    Button closeDialogButton = new Button(AppIcon.CLOSE_CIRCLE.create(), _ -> dialog.close());
    closeDialogButton.setAriaLabel(texts.getNotificationsClose());
    closeDialogButton.addClassNames(OVERLAY_CLOSE, "cosmos-message-image-lightbox-close");
    HorizontalLayout controlsLayout =
        new HorizontalLayout(infoButton, downloadButton, closeDialogButton);
    controlsLayout.addClassName("cosmos-message-image-lightbox-controls");
    if (attachment.isImage()) {
      dialog.add(controlsLayout, info, image(attachment, texts));
    } else {
      info.addClassName("cosmos-message-file-info");
      Div fileDisplay = new Div(fileIcon(attachment).create(), new Span(filename));
      fileDisplay.addClassName("cosmos-message-file-lightbox");
      dialog.add(controlsLayout, info, fileDisplay);
    }
    dialog.open();
    if (attachment.isImage()) {
      dialog
          .getElement()
          .executeJs(
              "window.CosmosMessageImages.connectDisplay(this, $0, $1)",
              texts.getMessageImageAttachment(),
              texts.getMessageImageUnavailable());
    }
  }

  static Dialog imageDialog(String title, AppIcon icon, MessageProperties texts) {
    Dialog dialog = new Dialog();
    dialog.addClassNames(
        "cosmos-theme", "account-change-dialog", CosmosCssClasses.REFERENCE_OVERLAY);
    dialog.getThemeNames().addAll(List.of("cosmos", "cosmos-reference"));
    dialog.setModality(ModalityMode.STRICT);
    dialog.getElement().setProperty("ariaLabel", title);
    dialog.setCloseOnEsc(true);
    dialog.setCloseOnOutsideClick(true);

    Div shellIconDiv = new Div(icon.create());
    shellIconDiv.addClassName(CosmosCssClasses.PANEL_ICON);
    H2 titleHeading = new H2(title);
    titleHeading.addClassName(CosmosCssClasses.PANEL_TITLE);
    Div headingDiv = new Div(titleHeading);
    headingDiv.addClassName(CosmosCssClasses.PANEL_HEADING);

    Button closeDialogButton = new Button(AppIcon.CLOSE_CIRCLE.create(), _ -> dialog.close());
    closeDialogButton.setAriaLabel(texts.getNotificationsClose());
    closeDialogButton.addClassName(OVERLAY_CLOSE);
    Div headerDiv = new Div(shellIconDiv, headingDiv, closeDialogButton);
    headerDiv.addClassName("account-change-dialog-header");
    dialog.getHeader().add(headerDiv);
    return dialog;
  }

  static Image image(Attachment attachment, MessageProperties texts) {
    return new Image(MessageAttachmentLink.url(attachment.id()), label(attachment, texts));
  }

  private static String label(Attachment attachment, MessageProperties texts) {
    if (attachment.description() != null) {
      return attachment.description();
    }
    return texts.getMessageImageAttachment();
  }
}
