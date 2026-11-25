package de.derpeterson.app.ui.components;

import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.ModalityMode;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dependency.NpmPackage;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import de.derpeterson.app.config.AppRouteConstants;
import de.derpeterson.app.helper.text.MessageImageLink;
import de.derpeterson.app.helper.text.RichTextContent;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.service.MessageImageService.Attachment;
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
  public CosmosFormattedText(String plainText, String html, boolean canOpenAdministration) {
    this(plainText, html, canOpenAdministration, List.of(), null);
  }

  public CosmosFormattedText(
      String plainText,
      String html,
      boolean canOpenAdministration,
      List<Attachment> attachments,
      MessageProperties texts) {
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
              id -> attachments.stream().anyMatch(attachment -> attachment.id().equals(id)));
      if (displayHtml.contains("<")) {
        add(new Html("<div class=\"cosmos-formatted-text\">" + displayHtml + "</div>"));
        addAttachListener(_ -> getElement().executeJs("window.cosmosHighlightCodeBlocks(this)"));
      } else {
        setText(content.text());
      }
    }
    if (!attachments.isEmpty()) {
      addImageActions(attachments, texts, plainText == null || plainText.isBlank());
    }
  }

  private void addImageActions(
      List<Attachment> attachments, MessageProperties texts, boolean open) {
    List<Attachment> visibleAttachments = List.copyOf(attachments);
    getElement()
        .addEventListener(
            "message-image-open",
            event -> {
              UUID id =
                  MessageImageLink.id(event.getEventData().get("event.detail.src").asString());
              visibleAttachments.stream()
                  .filter(image -> image.id().equals(id))
                  .findFirst()
                  .ifPresent(image -> openImage(image, texts));
            })
        .addEventData("event.detail.src");

    VerticalLayout attachmentRows = new VerticalLayout();
    attachmentRows.addClassName("cosmos-message-attachments-content");
    attachmentRows.setSpacing(false);
    for (Attachment attachment : visibleAttachments) {
      attachmentRows.add(readAttachmentRow(attachment, texts));
    }
    String countText =
        NumberFormat.getIntegerInstance(CustomI18NProvider.getCurrentLocale())
            .format(visibleAttachments.size());
    Details attachmentDetails =
        new Details(texts.getMessageImageAttachments() + " · " + countText, attachmentRows);
    attachmentDetails.addClassNames(
        "cosmos-message-attachments-details", "cosmos-message-read-attachments");
    attachmentDetails.setWidthFull();
    attachmentDetails.setOpened(open);
    add(attachmentDetails);
    addAttachListener(_ ->
        getElement()
            .executeJs(
                "window.CosmosMessageImages.connectDisplay(this, $0, $1)",
                texts.getMessageImageAttachment(),
                texts.getMessageImageUnavailable()));
  }

  private static HorizontalLayout readAttachmentRow(
      Attachment attachment, MessageProperties texts) {
    String filename =
        attachment.originalFilename() == null
            ? texts.getMessageImageClipboard()
            : attachment.originalFilename();
    Span filenameSpan = new Span(filename);
    filenameSpan.addClassNames(
        "cosmos-message-attachment-filename", "cosmos-message-attachment-metadata");
    Button downloadButton =
        new Button(AppIcon.DOWNLOAD.create(), _ -> downloadButtonAction(attachment));
    downloadButton.setAriaLabel(texts.getMessageImageDownload() + " · " + filename);
    downloadButton.addThemeVariants(ButtonVariant.SMALL, ButtonVariant.TERTIARY);
    HorizontalLayout attachmentRow =
        new HorizontalLayout(imageButton(attachment, texts), filenameSpan, downloadButton);
    attachmentRow.addClassName("cosmos-message-attachment-row");
    attachmentRow.setAlignItems(Alignment.CENTER);
    return attachmentRow;
  }

  private static void downloadButtonAction(Attachment attachment) {
    UI.getCurrent()
        .getPage()
        .executeJs(
            "window.CosmosMessageImages.download($0, $1)",
            MessageImageLink.url(attachment.id()),
            attachment.originalFilename());
  }

  static Button imageButton(Attachment attachment, MessageProperties texts) {
    Image thumbnail = image(attachment, texts);
    thumbnail.getElement().setAttribute("loading", "lazy");
    thumbnail.addClassName("cosmos-message-image-thumbnail");
    Button open = new Button(thumbnail, _ -> openImage(attachment, texts));
    open.addClassName("cosmos-message-image-thumbnail-button");
    open.setAriaLabel(label(attachment, texts));
    open.addThemeVariants(ButtonVariant.TERTIARY);
    return open;
  }

  static void openImage(Attachment attachment, MessageProperties texts) {
    Dialog dialog = imageDialog(texts.getMessageImageAttachment(), AppIcon.PICTURE, texts);
    dialog.addClassName("cosmos-message-image-dialog");
    Image image = image(attachment, texts);
    dialog.add(image);
    dialog
        .getFooter()
        .add(
            new Button(texts.getNotificationsClose(), AppIcon.CLOSE.create(), _ -> dialog.close()));
    dialog.open();
    dialog
        .getElement()
        .executeJs(
            "window.CosmosMessageImages.connectDisplay(this, $0, $1)",
            texts.getMessageImageAttachment(),
            texts.getMessageImageUnavailable());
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
    closeDialogButton.addClassName("cosmos-overlay-close");
    Div headerDiv = new Div(shellIconDiv, headingDiv, closeDialogButton);
    headerDiv.addClassName("account-change-dialog-header");
    dialog.getHeader().add(headerDiv);
    return dialog;
  }

  private static Image image(Attachment attachment, MessageProperties texts) {
    return new Image(MessageImageLink.url(attachment.id()), label(attachment, texts));
  }

  private static String label(Attachment attachment, MessageProperties texts) {
    if (attachment.description() != null) {
      return attachment.description();
    }
    return texts.getMessageImageAttachment();
  }
}
