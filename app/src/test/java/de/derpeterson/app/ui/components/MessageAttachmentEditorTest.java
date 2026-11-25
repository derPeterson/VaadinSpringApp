package de.derpeterson.app.ui.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import de.derpeterson.app.config.UploadLimits;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.service.MessageAttachmentService;
import java.util.Locale;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;

class MessageAttachmentEditorTest {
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
}
