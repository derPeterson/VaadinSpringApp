package de.derpeterson.app.ui.components;

import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import de.derpeterson.app.helper.ui.FileSizeText;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.service.MessageAttachmentService.Attachment;
import java.io.Serializable;
import java.time.ZoneId;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.FormatStyle;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

record MessageAttachmentListItem(Attachment attachment, String displayName)
    implements Serializable {
  static List<MessageAttachmentListItem> from(
      List<Attachment> attachments, MessageProperties texts) {
    Set<String> reservedNames = new HashSet<>();
    for (Attachment attachment : attachments) {
      reservedNames.add(filename(attachment, texts));
    }
    Map<String, Integer> lastCopyNumberByFilename = new HashMap<>();
    return attachments.stream()
        .map(attachment -> {
          String filename = filename(attachment, texts);
          if (lastCopyNumberByFilename.putIfAbsent(filename, 0) == null) {
            return new MessageAttachmentListItem(attachment, filename);
          }
          int extensionStartIndex = filename.lastIndexOf('.');
          if (extensionStartIndex <= 0) {
            extensionStartIndex = filename.length();
          }
          String baseName = filename.substring(0, extensionStartIndex);
          String extension = filename.substring(extensionStartIndex);
          String displayName;
          do {
            int copyNumber = lastCopyNumberByFilename.merge(filename, 1, Integer::sum);
            displayName = baseName + " (" + copyNumber + ")" + extension;
          } while (!reservedNames.add(displayName));
          return new MessageAttachmentListItem(attachment, displayName);
        })
        .toList();
  }

  static String filename(Attachment attachment, MessageProperties texts) {
    return attachment.originalFilename() == null
        ? texts.getMessageImageClipboard()
        : attachment.originalFilename();
  }

  VerticalLayout metadata() {
    return metadata(false);
  }

  VerticalLayout draftMetadata() {
    return metadata(true);
  }

  private VerticalLayout metadata(boolean inlineDescription) {
    Span filenameSpan = new Span(displayName);
    filenameSpan.addClassName("cosmos-message-attachment-filename");
    Locale locale = CustomI18NProvider.getCurrentLocale();
    String sizeText = FileSizeText.format(attachment.byteCount(), locale);
    String timestampText =
        new DateTimeFormatterBuilder()
            .appendLocalized(FormatStyle.SHORT, null)
            .appendLiteral(" · ")
            .appendLocalized(null, FormatStyle.SHORT)
            .toFormatter(locale)
            .withZone(ZoneId.systemDefault())
            .format(attachment.createdAt());
    Span sizeAndTimestampSpan = new Span(sizeText + " · " + timestampText);
    sizeAndTimestampSpan.addClassName("cosmos-message-attachment-file-info");
    VerticalLayout metadataLayout = new VerticalLayout(sizeAndTimestampSpan);
    metadataLayout.setPadding(false);
    metadataLayout.setSpacing(false);
    metadataLayout.addClassName("cosmos-message-attachment-metadata");
    Span nameLineSpan = filenameSpan;
    String description = attachment.description();
    if (!attachment.isImage() && description != null) {
      if (inlineDescription) {
        Span descriptionSpan = new Span(" (" + description + ")");
        descriptionSpan.addClassName("cosmos-message-attachment-inline-description");
        nameLineSpan = new Span(filenameSpan, descriptionSpan);
      } else {
        Span descriptionSpan = new Span(description);
        descriptionSpan.addClassName(CosmosCssClasses.PANEL_DESCRIPTION);
        metadataLayout.add(descriptionSpan);
      }
    }
    metadataLayout.addComponentAtIndex(0, nameLineSpan);
    return metadataLayout;
  }
}
