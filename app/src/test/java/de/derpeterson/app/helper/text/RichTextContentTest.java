package de.derpeterson.app.helper.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RichTextContentTest {
  @Test
  void contentPreviewKeepsAttachmentPositionsAndLinkLabels() {
    UUID image = UUID.randomUUID();
    UUID file = UUID.randomUUID();
    RichTextContent message =
        RichTextContent.parse(
            ("<p>Before <img src=\"%s\" alt=\"Preview &amp; settings\"> after "
                    + "<a href=\"%s\"><strong>Review</strong></a> and <a href=\"https://example.org\">Help</a></p>")
                .formatted(
                    MessageAttachmentLink.url(image), MessageAttachmentLink.reference(file)));

    assertEquals(
        List.of(
            new RichTextContent.PreviewPart("Before ", null, ""),
            new RichTextContent.PreviewPart("", image, "Preview & settings"),
            new RichTextContent.PreviewPart(" after ", null, ""),
            new RichTextContent.PreviewPart("Review", file, ""),
            new RichTextContent.PreviewPart(" and Help", null, "")),
        message.previewParts());
  }

  @Test
  void imageReferencesRoundTripWithoutForeignSourcesOrImageTextInTheCharacterCount() {
    UUID id = UUID.fromString("a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11");
    String url = MessageAttachmentLink.url(id);
    RichTextContent content =
        RichTextContent.parse(
            """
            <p><img src="%s" alt="Screenshot" onerror="ignored" srcset="/foreign.png">
            <img src="https://example.org/a.png"><img src="%s?foreign"></p>
            """
                .formatted(url, url));

    assertEquals(Set.of(id), content.imageIds());
    assertEquals("", content.text());
    assertFalse(content.html().contains("foreign"));
    assertFalse(content.html().contains("onerror"));
    String markdown = RichTextMarkdown.toMarkdown(content.html());
    assertEquals("![Screenshot](" + url + ")", markdown);
    RichTextContent roundTrip = RichTextContent.parse(RichTextMarkdown.fromMarkdown(markdown));
    assertEquals(Set.of(id), roundTrip.imageIds());
    assertTrue(roundTrip.html().contains("alt=\"Screenshot\""));
  }

  @Test
  void imageSizeSurvivesTheMarkdownRoundTripAndUnrecognizedSizesAreDiscarded() {
    UUID imageId = UUID.randomUUID();
    String html =
        ("<p><img src=\"%s\" alt=\"Screenshot\" data-size=\"small\">"
                + "<img src=\"%s\" alt=\"Screenshot\" data-size=\"500px\"></p>")
            .formatted(MessageAttachmentLink.url(imageId), MessageAttachmentLink.url(imageId));
    RichTextContent approvedContent = RichTextContent.parse(html);
    String markdown = RichTextMarkdown.toMarkdown(approvedContent.html());

    assertTrue(approvedContent.html().contains("data-size=\"small\""));
    assertFalse(approvedContent.html().contains("500px"));
    assertTrue(
        RichTextMarkdown.hasSameEditorContent(
            approvedContent.html(), RichTextMarkdown.fromMarkdown(markdown)));
    assertTrue(
        RichTextContent.changeImage(approvedContent.html(), imageId, "New alt text")
            .contains("data-size=\"small\""));
  }

  @Test
  void customImageSizeKeepsOnlyTheValidatedPercentageAcrossMarkdown() {
    String url = MessageAttachmentLink.url(UUID.randomUUID());
    RichTextContent content =
        RichTextContent.parse(
            ("<p><img src=\"%s\" alt=\"Bild\" data-size=\"37.4\" style=\"position:absolute\">"
                    + "<img src=\"%s\" data-size=\"100.1\"></p>")
                .formatted(url, url));
    assertTrue(content.html().contains("data-size=\"37.4\""));
    assertTrue(content.html().contains("max-width: 37.4%"));
    assertFalse(content.html().contains("position:absolute"));
    assertFalse(content.html().contains("100.1"));
    assertTrue(
        RichTextMarkdown.hasSameEditorContent(
            content.html(),
            RichTextMarkdown.fromMarkdown(RichTextMarkdown.toMarkdown(content.html()))));
  }

  @Test
  void attachmentLinkKeepsItsIdentityAndIsOnlyActiveInTheMatchingMessage() {
    UUID imageId = UUID.randomUUID();
    String reference = MessageAttachmentLink.reference(imageId);
    String markdown = "[See attachment](" + reference + ")";
    RichTextContent content = RichTextContent.parse(RichTextMarkdown.fromMarkdown(markdown));
    String displayHtml =
        content.htmlForDisplay(
            _ -> null, id -> imageId.equals(id) ? MessageAttachmentLink.url(id) : null);

    assertEquals(Set.of(imageId), content.attachmentIds());
    assertTrue(content.imageIds().isEmpty());
    assertEquals(markdown, RichTextMarkdown.toMarkdown(content.html()));
    assertTrue(displayHtml.contains("href=\"" + MessageAttachmentLink.url(imageId) + "\""));
    assertTrue(displayHtml.contains("data-message-image-link"));
    String fileLink = content.htmlForDisplay(_ -> null, MessageAttachmentLink::downloadUrl);
    assertTrue(fileLink.contains("href=\"" + MessageAttachmentLink.downloadUrl(imageId) + "\""));
    assertTrue(fileLink.contains(" download"));
    assertTrue(fileLink.contains(" router-ignore"));
    assertFalse(fileLink.contains("data-message-image-link"));
    assertEquals("<p>See attachment</p>", content.htmlForDisplay(_ -> null).strip());
    assertEquals(
        "<p>See attachment</p>",
        RichTextContent.changeImage(content.html(), imageId, null).strip());
  }

  @Test
  void keepsSupportedStructureAndCountsTheVisibleText() {
    RichTextContent message =
        RichTextContent.parse(
            """
            <h2>Summary</h2><p style="text-align:center"><strong>Changed</strong></p>
            <ol><li>First</li></ol><table><tbody><tr><td>Cell</td></tr></tbody></table>
            """);

    assertEquals("Summary Changed First Cell", message.text());
    assertTrue(message.html().contains("class=\"cosmos-rich-align-center\""));
    assertTrue(message.html().contains("<strong>Changed</strong>"));
    assertTrue(message.html().contains("<ol><li>First</li></ol>"));
    assertTrue(message.html().contains("<td>Cell</td>"));
  }

  @Test
  void stripsUnsupportedMarkupAttributesAndLinkSchemes() {
    RichTextContent message =
        RichTextContent.parse(
            """
            <p class="unrelated" style="color: red"><img src="/other.svg">Text
            <a href="file:///example.txt">File</a></p>
            """);

    assertEquals("Text File", message.text());
    assertFalse(message.html().contains("<img"));
    assertFalse(message.html().contains("style="));
    assertFalse(message.html().contains("unrelated"));
    assertFalse(message.html().contains("href="));
  }

  @Test
  void preservesUnderliningAndStrikingAsSemanticMarkup() {
    RichTextContent content =
        RichTextContent.parse(
            "<p><span style=\"text-decoration:underline line-through\">Text</span></p>");

    assertEquals("<p><s><u>Text</u></s></p>", content.html());
  }

  @Test
  void preservesQuoteFormattingWithoutCustomAttributes() {
    RichTextContent content =
        RichTextContent.parse("<blockquote cite=\"https://example.org\"><p>Zitat</p></blockquote>");

    assertEquals("Zitat", content.text());
    assertEquals("<blockquote><p>Zitat</p></blockquote>", content.html());
    assertEquals(content.html(), content.htmlForDisplay(_ -> null));
  }

  @Test
  void preservesCodeWithIndentationAndOnlyTheKnownBlockLanguage() {
    String storedHtml =
        """
        <p>Use <code>example</code>.</p>\
        <pre class="language-java"><code>if (left &lt; right) {
          run();
        }</code></pre>\
        """;
    RichTextContent content =
        RichTextContent.parse(storedHtml.replace("language-java", "language-java unrelated"));

    assertEquals(storedHtml, content.html());
    assertEquals(storedHtml, content.htmlForDisplay(_ -> null));
    assertEquals("Use example. if (left < right) {\n  run();\n}", content.text());
  }

  @Test
  void storesDirectlyEditedCodeBlocksAsCodeWithLiteralText() {
    RichTextContent content =
        RichTextContent.parse(
            "<pre class=\"language-java\">List&lt;String&gt;<br>  <b>literal</b></pre>");

    assertEquals(
        "<pre class=\"language-java\"><code>List&lt;String&gt;\n  literal</code></pre>",
        content.html());
  }

  @Test
  void ticketReferenceOnlyBecomesALinkForAnAllowedDestination() {
    RichTextContent message = RichTextContent.parse("<p><a href=\"#10001\">Ticket</a></p>");

    assertTrue(message.html().contains("href=\"#ticket-10001\""));
    assertEquals("<p>Ticket</p>", message.htmlForDisplay(_ -> null));
    assertEquals(
        "<p><a href=\"/admin?section=support&amp;ticket=10001\""
            + " class=\"cosmos-support-ticket-reference\">Ticket</a></p>",
        message.htmlForDisplay(number -> "/admin?section=support&ticket=" + number));
  }
}
