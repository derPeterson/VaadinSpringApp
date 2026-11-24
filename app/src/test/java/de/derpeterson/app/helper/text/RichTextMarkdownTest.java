package de.derpeterson.app.helper.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RichTextMarkdownTest {
  @Test
  void switchesBetweenFormattedWordsAndMarkdownSyntax() {
    String html = "<p><strong>Fett</strong> und <em>kursiv</em> mit <code>Code</code>.</p>";

    String markdown = RichTextMarkdown.toMarkdown(html);

    assertTrue(markdown.startsWith("**Fett**"));
    assertTrue(markdown.contains("`Code`"));
    assertEquals(html, RichTextMarkdown.fromMarkdown(markdown).stripTrailing());
  }

  @ParameterizedTest
  @ValueSource(ints = {1, 2, 3, 4, 5, 6})
  void retainsHeadingLevelsAndInlineFormattingInBothDirections(int level) {
    String tag = "h" + level;
    String html = "<" + tag + "><strong>Wartung</strong></" + tag + ">";
    String markdown = "#".repeat(level) + " **Wartung**";

    assertEquals(markdown, RichTextMarkdown.toMarkdown(html));
    assertEquals(html, RichTextMarkdown.fromMarkdown(markdown).stripTrailing());
  }

  @Test
  void exportsEditorLineBreaksAndBoldAsMarkdown() {
    String html = "<p>Hallo test&nbsp;<strong>Fett</strong><br>Neue Zeile</p>";

    String markdown = RichTextMarkdown.toMarkdown(html);

    assertEquals("Hallo test **Fett**  \nNeue Zeile", markdown);
    assertTrue(RichTextMarkdown.fromMarkdown(markdown).contains("<strong>Fett</strong><br>"));
  }

  @Test
  void retainsTrailingBlankLinesAfterContentAndTreatsEmptyDraftsAsEmpty() {
    String markdown = RichTextMarkdown.toMarkdown("<p>Text</p><p>&nbsp;</p><p><br></p>");

    assertEquals("Text\n\n\n\n", markdown);
    assertEquals(markdown, RichTextMarkdown.toMarkdown(RichTextMarkdown.fromMarkdown(markdown)));
    assertEquals("", RichTextMarkdown.toMarkdown("<p>&nbsp;</p><p><br></p>"));
    assertEquals("", RichTextMarkdown.fromMarkdown("\n\n\n"));
  }

  @Test
  void keepsAnExplicitBlankLineBetweenParagraphsWithoutHtmlParagraphTags() {
    String markdown =
        RichTextMarkdown.toMarkdown("<p>Erster Absatz</p><p>&nbsp;</p><p>Zweiter Absatz</p>");

    assertEquals("Erster Absatz\n\n\nZweiter Absatz", markdown);
    assertTrue(RichTextMarkdown.fromMarkdown(markdown).contains("<p>&nbsp;</p>"));
  }

  @Test
  void keepsAlignmentUnderliningAndMergedTableCellsWhenAnotherParagraphChanges() {
    String html =
        "<p><strong>Original</strong></p>"
            + "<p class=\"cosmos-rich-align-right\"><u>Ausgerichtet</u></p>"
            + "<table><tbody><tr><td colspan=\"2\">Zelle</td></tr></tbody></table>";

    String markdown = RichTextMarkdown.toMarkdown(html).replace("**Original**", "**Aktualisiert**");
    String updatedHtml = RichTextMarkdown.fromMarkdown(markdown);

    assertTrue(updatedHtml.contains("<strong>Aktualisiert</strong>"));
    assertTrue(
        updatedHtml.contains("<p class=\"cosmos-rich-align-right\"><u>Ausgerichtet</u></p>"));
    assertTrue(updatedHtml.contains("<td colspan=\"2\">Zelle</td>"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"left", "center", "right"})
  void usesShortAlignmentClassesInMarkdownAndRestoresTheEditorAlignment(String direction) {
    String html = "<p class=\"cosmos-rich-align-" + direction + "\">Text</p>";
    String markdown = "<p class=\"" + direction + "\">Text</p>";

    assertEquals(markdown, RichTextMarkdown.toMarkdown(html));
    assertEquals(html, RichTextMarkdown.fromMarkdown(markdown).stripTrailing());
    assertEquals(html, RichTextMarkdown.fromMarkdown(html).stripTrailing());
  }

  @Test
  void exportsMixedAnnouncementWithoutWrappingTheListInHtml() {
    String html =
        """
        <h4 class="cosmos-rich-align-center"><strong>Liebe User</strong></h4>
        <p>Unsere <em>Cosmos App</em> hat neue Features:</p>
        <ul><li><u>Markdown</u></li><li><s>Kleinigkeiten</s></li></ul>
        <pre class="language-javascript"><code>function configure() {
          update();
        }</code></pre>
        <p>&nbsp;</p>
        <blockquote><p>Ein Zitat</p></blockquote>
        <p>&nbsp;</p>
        <table><tbody><tr><td>Grüße Superadmin</td></tr></tbody></table>
        """;

    String markdown = RichTextMarkdown.toMarkdown(html);

    assertEquals(
        """
        <h4 class="center"><strong>Liebe User</strong></h4>

        Unsere *Cosmos App* hat neue Features:

        * <u>Markdown</u>
        * ~~Kleinigkeiten~~

        ```javascript
        function configure() {
          update();
        }
        ```


        > Ein Zitat


        <table><tbody><tr><td>Grüße Superadmin</td></tr></tbody></table>
        """
            .stripTrailing(),
        markdown);
    String formatted = RichTextMarkdown.fromMarkdown(markdown);
    assertTrue(formatted.contains("<li><u>Markdown</u></li>"));
    assertTrue(formatted.contains("<li><s>Kleinigkeiten</s></li>"));
    assertEquals(markdown, RichTextMarkdown.toMarkdown(formatted));
  }

  @Test
  void exportsTicketAndWebLinksWithTheirOwnDestinationAsTheLinkText() {
    String html =
        "<p><a href=\"#ticket-10001\">#10001</a> weiter und "
            + "<a href=\"https://example.org\">https://example.org</a></p>";

    String markdown = RichTextMarkdown.toMarkdown(html);

    assertEquals(
        "[#10001](#10001) weiter und [https://example.org](https://example.org)", markdown);
    assertEquals(html, RichTextMarkdown.fromMarkdown(markdown).stripTrailing());
  }

  @Test
  void distinguishesTableSerializationFromChangesToTheDraft() {
    String compact = "<table><tbody><tr><td>Inhalt</td></tr></tbody></table><p>Danach</p>";
    String spaced =
        "<table>\n<tbody>\n<tr>\n<td>Inhalt</td>\n</tr>\n</tbody>\n</table>\n<p>Danach</p>\n";

    assertTrue(RichTextMarkdown.hasSameEditorContent(compact, spaced));
    assertFalse(RichTextMarkdown.hasSameEditorContent(compact, spaced.replace("Inhalt", "Neu")));
    assertFalse(
        RichTextMarkdown.hasSameEditorContent(
            compact, spaced.replace("<td>Inhalt</td>", "<td><strong>Inhalt</strong></td>")));
    assertFalse(
        RichTextMarkdown.hasSameEditorContent(
            "<pre><code>Text</code></pre>", "<pre><code>Text\n</code></pre>"));
  }

  @Test
  void keepsBackticksForUnlabelledCodeAndNormalizesLanguageAliases() {
    String code = "  a < b\n\n  run();";

    assertEquals(
        "```\n" + code + "\n```",
        RichTextMarkdown.toMarkdown("<pre><code>  a &lt; b\n\n  run();</code></pre>"));
    assertEquals(
        "```javascript\n" + code + "\n```",
        RichTextMarkdown.toMarkdown(RichTextMarkdown.fromMarkdown("```js\n" + code + "\n```")));
  }

  @Test
  void keepsTicketLinksAndCodeAndAppliesTheExistingHtmlSafelist() {
    String markdown =
        "[Ticket](#10001)\n\n```java\nif (left < right) {\n  run();   \n}\n```\n\n~~Alt~~";
    String html = RichTextMarkdown.fromMarkdown(markdown);

    assertTrue(html.contains("href=\"#ticket-10001\""));
    assertTrue(
        html.contains("<pre class=\"language-java\"><code>if (left &lt; right) {\n  run();"));
    assertTrue(html.contains("<s>Alt</s>"));
    String exportedMarkdown = RichTextMarkdown.toMarkdown(html);
    assertTrue(exportedMarkdown.contains("[Ticket](#10001)"), exportedMarkdown);
    assertTrue(exportedMarkdown.contains("```java"), exportedMarkdown);
    assertTrue(exportedMarkdown.contains("  run();   \n"), exportedMarkdown);
    assertTrue(exportedMarkdown.contains("~~Alt~~"), exportedMarkdown);
    assertEquals(
        "<p><u>Text</u></p>", RichTextMarkdown.fromMarkdown("<p><u>Text</u></p>").stripTrailing());
  }
}
