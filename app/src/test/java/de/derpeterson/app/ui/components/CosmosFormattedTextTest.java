package de.derpeterson.app.ui.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.popover.Popover;
import com.vaadin.flow.component.virtuallist.VirtualList;
import com.vaadin.flow.server.VaadinSession;
import de.derpeterson.app.helper.text.MessageAttachmentLink;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.service.MessageAttachmentService.Attachment;
import de.derpeterson.app.ui.components.CosmosFormattedText.AttachmentPresentation;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Stream;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CosmosFormattedTextTest {
  private final MessageProperties texts = new MessageProperties(new CustomI18NProvider());
  private final UI ui = new UI();
  private final Attachment image = attachment("image/png", "screenshot.png", "Overview");
  private final Attachment pdf = attachment("application/pdf", "guide.pdf", "Installation guide");

  @BeforeEach
  void attachToSession() {
    VaadinSession session = mock(VaadinSession.class);
    when(session.hasLock()).thenReturn(true);
    when(session.getLocale()).thenReturn(Locale.ENGLISH);
    VaadinSession.setCurrent(session);
    ui.getInternals().setSession(session);
    UI.setCurrent(ui);
  }

  @AfterEach
  void detachFromSession() {
    components(ui, Dialog.class).forEach(Dialog::close);
    ui.removeAll();
    UI.setCurrent(null);
    VaadinSession.setCurrent(null);
  }

  @Test
  void ticketDisplaysConcreteRowsAndProvidesNamesBeforeExpansion() {
    CosmosFormattedText message = ticket("Some text", null, List.of(image, pdf), false);
    Details attachments = components(message, Details.class).getFirst();

    assertFalse(attachments.isOpened());
    assertEquals(
        texts.getMessageImageAttachments() + " · 2",
        attachments.getSummary().getElement().getTextRecursively());
    Span filenames =
        components(message, Span.class).stream()
            .filter(span -> span.hasClassName("cosmos-message-ticket-filename-widths"))
            .findFirst()
            .orElseThrow();
    assertEquals("true", filenames.getElement().getAttribute("aria-hidden"));
    assertEquals(
        List.of("screenshot.png", "guide.pdf"),
        filenames.getChildren().map(child -> ((Span) child).getText()).toList());
    Scroller scroller = components(attachments, Scroller.class).getFirst();
    assertEquals(
        2,
        components(scroller, Button.class).stream()
            .filter(button -> button.hasClassName("cosmos-message-image-thumbnail-button"))
            .count());
  }

  @Test
  void attachmentOnlyTicketOpensItsListButNotificationsKeepTheListClosed() {
    CosmosFormattedText ticket = ticket("", null, List.of(pdf), false);
    CosmosFormattedText notification =
        new CosmosFormattedText(
            "", null, false, List.of(pdf), texts, AttachmentPresentation.NOTIFICATION);

    assertTrue(components(ticket, Details.class).getFirst().isOpened());
    Details details = components(notification, Details.class).getFirst();
    assertFalse(details.isOpened());
    assertEquals(
        texts.getMessageImageAttachments(), details.getSummary().getElement().getTextRecursively());
    assertEquals(1, components(details, VirtualList.class).size());
    assertTrue(
        descendants(notification)
            .anyMatch(item ->
                item.getElement()
                    .getClassList()
                    .contains("cosmos-message-read-attachments-separator")));
  }

  @ParameterizedTest
  @CsvSource({"true", "false"})
  void linksInDisplayedRichTextResolveOnlyForVisibleAttachmentsAndAuthorizedTickets(boolean admin) {
    UUID absent = UUID.randomUUID();
    String html =
        "<p><a href=\""
            + MessageAttachmentLink.reference(image.id())
            + "\">Image</a> "
            + "<a href=\""
            + MessageAttachmentLink.reference(pdf.id())
            + "\">Guide</a> "
            + "<a href=\""
            + MessageAttachmentLink.reference(absent)
            + "\">Missing</a> "
            + "<a href=\"#ticket-10042\">Support ticket</a></p>";
    CosmosFormattedText message = ticket("Formatted", html, List.of(image, pdf), admin);
    Html rendered = components(message, Html.class).getFirst();
    String display = rendered.getInnerHtml();

    assertTrue(display.contains("href=\"" + MessageAttachmentLink.url(image.id()) + "\""));
    assertTrue(display.contains("data-message-image-link"));
    assertTrue(display.contains("href=\"" + MessageAttachmentLink.downloadUrl(pdf.id()) + "\""));
    assertTrue(display.contains("router-ignore"));
    assertTrue(display.contains("Missing"));
    assertFalse(display.contains(absent.toString()));
    assertEquals(
        admin,
        Jsoup.parseBodyFragment(display).select("a[href]").stream()
            .anyMatch(link -> link.attr("href").contains("?section=support&ticket=10042")));
  }

  @Test
  void imagePreviewRetainsTheOriginalDescriptionInItsViewer() {
    Button preview =
        assertInstanceOf(Button.class, CosmosFormattedText.attachmentThumbnail(image, texts));
    ui.add(preview);
    Image thumbnail = components(preview, Image.class).getFirst();

    assertEquals("Overview", thumbnail.getAlt().orElseThrow());
    assertEquals("lazy", thumbnail.getElement().getAttribute("loading"));
    preview.click();

    Dialog viewer = openedViewer();
    Image displayed = components(viewer, Image.class).getFirst();
    assertEquals(MessageAttachmentLink.url(image.id()), displayed.getSrc());
    assertEquals("Overview", displayed.getAlt().orElseThrow());
    assertTrue(
        components(viewer, Popover.class)
            .getFirst()
            .getElement()
            .getTextRecursively()
            .contains("Overview"));
    closeViewer(viewer);
  }

  @ParameterizedTest
  @CsvSource({
    "application/pdf, guide.pdf",
    "application/zip, archive.zip",
    "text/plain, readme.txt"
  })
  void documentsOpenAFileViewerWithMetadataAndASeparateDownload(String mediaType, String filename) {
    Attachment file = attachment(mediaType, filename, "Example description");
    Button preview =
        assertInstanceOf(Button.class, CosmosFormattedText.attachmentPreviewButton(file, texts));
    ui.add(preview);

    preview.click();

    Dialog viewer = openedViewer();
    Component drawing =
        descendants(viewer)
            .filter(component ->
                component.getElement().getClassList().contains("cosmos-message-file-lightbox"))
            .findFirst()
            .orElseThrow();
    assertEquals(filename, drawing.getElement().getTextRecursively());
    assertTrue(components(viewer, Image.class).isEmpty());
    Popover info = components(viewer, Popover.class).getFirst();
    assertTrue(info.getElement().getTextRecursively().contains("Example description"));
    assertTrue(
        components(viewer, Button.class).stream()
            .anyMatch(button ->
                button.getAriaLabel().orElse("").equals(texts.getMessageImageDownload())));
    closeViewer(viewer);
  }

  private CosmosFormattedText ticket(
      String plain, String html, List<Attachment> files, boolean admin) {
    return new CosmosFormattedText(plain, html, admin, files, texts);
  }

  private Dialog openedViewer() {
    ui.getInternals().getStateTree().runExecutionsBeforeClientResponse();
    return components(ui, Dialog.class).stream().filter(Dialog::isOpened).findFirst().orElseThrow();
  }

  private void closeViewer(Dialog viewer) {
    components(viewer, Button.class).stream()
        .filter(button -> button.getAriaLabel().orElse("").equals(texts.getNotificationsClose()))
        .findFirst()
        .orElseThrow()
        .click();
    assertFalse(viewer.isOpened());
  }

  private static Attachment attachment(String type, String filename, String description) {
    return new Attachment(
        UUID.randomUUID(), description, 200, 100, filename, 2048, Instant.EPOCH, type);
  }

  private static <T extends Component> List<T> components(Component root, Class<T> type) {
    return descendants(root).filter(type::isInstance).map(type::cast).toList();
  }

  private static Stream<Component> descendants(Component root) {
    return Stream.concat(
        Stream.of(root), root.getChildren().flatMap(CosmosFormattedTextTest::descendants));
  }
}
