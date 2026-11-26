package de.derpeterson.app.ui.components;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.service.MessageAttachmentService.Attachment;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MessageAttachmentListItemTest {
  private final MessageProperties messageProperties =
      MessageProperties.forLocale(new CustomI18NProvider(), Locale.GERMAN);

  @Test
  void equalFilenamesReceiveCopyNumbersStartingAtOne() {
    List<Attachment> attachments =
        List.of(attachment("20mb.zip"), attachment("20mb.zip"), attachment("20mb.zip"));

    List<MessageAttachmentListItem> items =
        MessageAttachmentListItem.from(attachments, messageProperties);

    assertEquals(
        List.of("20mb.zip", "20mb (1).zip", "20mb (2).zip"),
        items.stream().map(MessageAttachmentListItem::displayName).toList());
    assertEquals(attachments, items.stream().map(MessageAttachmentListItem::attachment).toList());
  }

  @Test
  void copyNumberSkipsADisplayNameThatAlreadyBelongsToAnUploadedFile() {
    List<Attachment> attachments =
        List.of(attachment("20mb.zip"), attachment("20mb.zip"), attachment("20mb (1).zip"));

    List<MessageAttachmentListItem> items =
        MessageAttachmentListItem.from(attachments, messageProperties);

    assertEquals(
        List.of("20mb.zip", "20mb (2).zip", "20mb (1).zip"),
        items.stream().map(MessageAttachmentListItem::displayName).toList());
  }

  private static Attachment attachment(String filename) {
    return new Attachment(
        UUID.randomUUID(), null, 0, 0, filename, 1, Instant.EPOCH, "application/zip");
  }
}
