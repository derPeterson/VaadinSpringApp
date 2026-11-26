package de.derpeterson.app.ui.components;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.service.MessageAttachmentService.Attachment;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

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

  @ParameterizedTest
  @CsvSource({"de, '21,1 MB · 26.11.26 · 13:27'", "en-US, '21.1 MB · 11/26/26 · 1:27\u202fPM'"})
  void fileInfoSeparatesLocalizedSizeDateAndTime(String languageTag, String expectedFileInfo) {
    Instant uploadTimestamp =
        LocalDateTime.of(2026, 11, 26, 13, 27).atZone(ZoneId.systemDefault()).toInstant();
    Attachment attachment =
        new Attachment(
            UUID.randomUUID(),
            null,
            0,
            0,
            "archive.zip",
            21_100_000,
            uploadTimestamp,
            "application/zip");
    MessageAttachmentListItem item = new MessageAttachmentListItem(attachment, "archive.zip");

    UI previousUi = UI.getCurrent();
    UI testUi = new UI();
    UI.setCurrent(testUi);
    try {
      CustomI18NProvider.setUiLocale(testUi, Locale.forLanguageTag(languageTag));
      assertEquals(expectedFileInfo, item.metadata().getComponentAt(1).getElement().getText());
    } finally {
      UI.setCurrent(previousUi);
    }
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = "Example File")
  void draftMetadataKeepsTheFilenameAndItsOptionalDescriptionOnOneLine(String description) {
    Attachment attachment =
        new Attachment(
            UUID.randomUUID(),
            description,
            0,
            0,
            "archive.zip",
            1,
            Instant.EPOCH,
            "application/zip");
    MessageAttachmentListItem item = new MessageAttachmentListItem(attachment, "archive.zip");
    VerticalLayout draftMetadataLayout = item.draftMetadata();

    assertEquals(2, draftMetadataLayout.getComponentCount());
    String expectedNameLine = description == null ? "archive.zip" : "archive.zip · Example File";
    assertEquals(
        expectedNameLine, draftMetadataLayout.getComponentAt(0).getElement().getTextRecursively());
    assertEquals(
        expectedNameLine, item.metadata().getComponentAt(0).getElement().getTextRecursively());
  }

  private static Attachment attachment(String filename) {
    return new Attachment(
        UUID.randomUUID(), null, 0, 0, filename, 1, Instant.EPOCH, "application/zip");
  }
}
