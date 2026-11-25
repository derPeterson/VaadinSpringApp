package de.derpeterson.app.ui.components;

import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.i18n.UserNotificationTexts;
import de.derpeterson.app.service.MessageAttachmentService.Attachment;
import java.io.Serializable;
import java.text.NumberFormat;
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
    Map<String, Integer> filenameCounters = new HashMap<>();
    return attachments.stream()
        .map(attachment -> {
          String filename = filename(attachment, texts);
          int occurrence = filenameCounters.merge(filename, 1, Integer::sum);
          if (occurrence == 1) {
            return new MessageAttachmentListItem(attachment, filename);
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
    Span filenameSpan = new Span(displayName);
    filenameSpan.addClassName("cosmos-message-attachment-filename");
    Locale locale = CustomI18NProvider.getCurrentLocale();
    NumberFormat numbers = NumberFormat.getNumberInstance(locale);
    numbers.setMaximumFractionDigits(1);
    int byteCount = attachment.byteCount();
    String sizeText;
    if (byteCount < 1_000) {
      sizeText = numbers.format(byteCount) + " B";
    } else if (byteCount < 1_000_000) {
      sizeText = numbers.format(byteCount / 1_000.0) + " kB";
    } else {
      sizeText = numbers.format(byteCount / 1_000_000.0) + " MB";
    }
    String dateText =
        UserNotificationTexts.formatNotificationTimestamp(attachment.createdAt(), locale);
    Span sizeAndDate = new Span(sizeText + " · " + dateText);
    sizeAndDate.addClassName(CosmosCssClasses.PANEL_DESCRIPTION);
    VerticalLayout metadata = new VerticalLayout(filenameSpan, sizeAndDate);
    metadata.setPadding(false);
    metadata.setSpacing(false);
    metadata.addClassName("cosmos-message-attachment-metadata");
    if (!attachment.isImage() && attachment.description() != null) {
      Span description = new Span(attachment.description());
      description.addClassName(CosmosCssClasses.PANEL_DESCRIPTION);
      metadata.add(description);
    }
    return metadata;
  }
}
