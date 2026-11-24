package de.derpeterson.app.helper.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RichTextContentTest {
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
        "<p><a href=\"/admin?section=support&amp;ticket=10001\">Ticket</a></p>",
        message.htmlForDisplay(number -> "/admin?section=support&ticket=" + number));
  }
}
