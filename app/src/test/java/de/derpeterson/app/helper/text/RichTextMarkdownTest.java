package de.derpeterson.app.helper.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RichTextMarkdownTest {
  @Test
  void switchesBetweenFormattedWordsAndMarkdownSyntax() {
    String html = "<p><strong>Fett</strong> und <em>kursiv</em> mit <code>Code</code>.</p>";

    String markdown = RichTextMarkdown.toMarkdown(html);

    assertEquals("**Fett** und *kursiv* mit `Code`.", markdown);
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

    assertEquals("Hallo test **Fett**\\\nNeue Zeile", markdown);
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
  void retainsLabelFormattingAndLinkTitleRegardlessOfAttributeOrder() {
    String dialogHtml =
        "<p><a title=\"Editorhilfe\" href=\"https://example.org\"><strong>Hilfe</strong></a></p>";
    String markdown = RichTextMarkdown.toMarkdown(dialogHtml);

    assertEquals("[**Hilfe**](https://example.org \"Editorhilfe\")", markdown);
    assertTrue(
        RichTextMarkdown.hasSameEditorContent(dialogHtml, RichTextMarkdown.fromMarkdown(markdown)));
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
    assertFalse(
        RichTextMarkdown.hasSameEditorContent(
            compact, spaced.replace("<td>Inhalt</td>", "<th>Inhalt</th>")));
    assertFalse(
        RichTextMarkdown.hasSameEditorContent(
            "<p><a href=\"#10001\">Ticket</a></p>", "<p><a href=\"#10002\">Ticket</a></p>"));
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

  @ParameterizedTest
  @ValueSource(strings = {"<pre></pre>", "<pre>&nbsp;</pre>"})
  void keepsAnEmptyCodeBlockAsEditableMarkdown(String editorHtml) {
    String markdown = RichTextMarkdown.toMarkdown(editorHtml);

    assertEquals("```\n```", markdown);
    assertEquals(
        "<pre><code></code></pre>", RichTextMarkdown.fromMarkdown(markdown).stripTrailing());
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

  @Test
  void retainsLiteralMarkdownCharactersAndWindowsLineBreaks() {
    String markdown =
        "Text mit \\*Stern\\* und \\`Code\\`  \r\nWert: 3 &lt; 4 &amp; 5 &gt; 2\r\n\r\n\r\nAbsatz";
    String formatted = RichTextMarkdown.fromMarkdown(markdown);

    assertEquals(
        """
        <p>Text mit *Stern* und `Code`<br>
        Wert: 3 &lt; 4 &amp; 5 &gt; 2</p>
        <p>&nbsp;</p>
        <p>Absatz</p>
        """
            .stripTrailing(),
        formatted.stripTrailing());
    assertTrue(
        RichTextMarkdown.hasSameEditorContent(
            formatted, RichTextMarkdown.fromMarkdown(RichTextMarkdown.toMarkdown(formatted))));
  }

  @Test
  void retainsFormattingBoundariesAroundAnUnformattedWord() {
    String html =
        "<p><strong><em>Eins</em></strong> Zwei <strong>Drei</strong>"
            + " <u>Frist</u> <s>Alt</s> <code>run()</code></p>";
    String markdown = RichTextMarkdown.toMarkdown(html);

    assertEquals("***Eins*** Zwei **Drei** <u>Frist</u> ~~Alt~~ `run()`", markdown);
    Element paragraph = Jsoup.parseBodyFragment(RichTextMarkdown.fromMarkdown(markdown)).body();
    assertEquals("Eins Zwei Drei Frist Alt run()", paragraph.text());
    assertEquals(List.of("Eins", "Drei"), paragraph.select("strong").eachText());
    assertEquals(List.of("Eins"), paragraph.select("em").eachText());
    assertEquals(List.of("Frist"), paragraph.select("u").eachText());
    assertEquals(List.of("Alt"), paragraph.select("s").eachText());
    assertEquals(List.of("run()"), paragraph.select("code").eachText());
  }

  @Test
  void retainsNestedListAndFormattedQuote() {
    String markdown =
        """
        1. Erster
           - **Unterpunkt**
        2. Zweiter

        > *Antwort* mit **Hinweis**
        """
            .stripTrailing();
    String html = RichTextMarkdown.fromMarkdown(markdown);
    Element body = Jsoup.parseBodyFragment(html).body();

    assertEquals(List.of("Erster Unterpunkt", "Zweiter"), body.select("ol > li").eachText());
    assertEquals("Unterpunkt", body.select("ol > li > ul > li > strong").text());
    assertEquals("Antwort", body.select("blockquote em").text());
    assertEquals("Hinweis", body.select("blockquote strong").text());
    String exported = RichTextMarkdown.toMarkdown(html);
    assertTrue(exported.contains("**Unterpunkt**"), exported);
    assertTrue(exported.contains("> *Antwort* mit **Hinweis**"), exported);
    assertTrue(
        RichTextMarkdown.hasSameEditorContent(html, RichTextMarkdown.fromMarkdown(exported)));
  }

  @Test
  void orderedListKeepsItsStartingNumberInBothEditorModes() {
    String markdown = "3. Drittens\n4. Viertens";
    String html = RichTextMarkdown.fromMarkdown(markdown);

    assertEquals("3", Jsoup.parseBodyFragment(html).select("ol").attr("start"));
    assertEquals(markdown, RichTextMarkdown.toMarkdown(html));
    assertEquals(
        "<ol><li>Eintrag</li></ol>",
        RichTextContent.parse("<ol start=\"falsch\"><li>Eintrag</li></ol>").html());
  }

  @Test
  void convertsHeaderTableToMarkdownAndRetainsPipeInsideCell() {
    String markdown =
        """
        | Name | Wert |
        | ---- | ---- |
        | A    | B\\|C |
        """
            .stripTrailing();
    String html = RichTextMarkdown.fromMarkdown(markdown);
    String exported = RichTextMarkdown.toMarkdown(html);
    Element table = Jsoup.parseBodyFragment(RichTextMarkdown.fromMarkdown(exported)).body();

    assertTrue(exported.startsWith("|"), exported);
    assertTrue(exported.contains("B\\|C"), exported);
    assertEquals(List.of("Name", "Wert"), table.select("thead th").eachText());
    assertEquals(List.of("A", "B|C"), table.select("tbody td").eachText());
  }

  @Test
  void tableBecomesMarkdownWhenMergedCellsReturnToAnOrdinaryHeaderTable() {
    String html =
        """
        <table><thead><tr><th colspan="2">Name</th></tr></thead>
        <tbody><tr><td>A</td><td>B</td></tr></tbody></table>
        """;
    String merged = RichTextMarkdown.toMarkdown(html);
    assertTrue(merged.contains("<th colspan=\"2\">Name</th>"), merged);

    String split =
        RichTextMarkdown.toMarkdown(
            RichTextMarkdown.fromMarkdown(
                merged.replace("<th colspan=\"2\">Name</th>", "<th>Name</th><th>Wert</th>")));
    assertTrue(split.startsWith("|"), split);
    assertTrue(split.contains("Name") && split.contains("Wert"), split);
    Element table = Jsoup.parseBodyFragment(RichTextMarkdown.fromMarkdown(split)).body();

    assertEquals(List.of("Name", "Wert"), table.select("thead th").eachText());
    assertEquals(List.of("A", "B"), table.select("tbody td").eachText());
    assertFalse(RichTextMarkdown.hasSameEditorContent(html, RichTextMarkdown.fromMarkdown(split)));
  }

  @Test
  void preservesComplexTableAndOnlyUpdatesTheChosenLinkAndListItem() {
    String markdown =
        """
        <table><tbody><tr><th>Merkmal</th><td><blockquote class="center"><p><a href="#10001">Ticket</a> und <a href="https://example.org" title="Hilfe">Web</a></p></blockquote></td></tr><tr><td colspan="2">Verbunden</td></tr></tbody><tfoot><tr><td>Fuß</td><td>Summe</td></tr></tfoot></table>

        1. Vorgang
           - Alt

        ```java
        int level = 2;

          run();
        ```
        """
            .stripTrailing();
    String originalHtml = RichTextMarkdown.fromMarkdown(markdown);
    String originalSource = RichTextMarkdown.toMarkdown(originalHtml);
    String editedSource = originalSource.replace("#10001", "#10002").replace("Alt", "Neu");
    String editedHtml = RichTextMarkdown.fromMarkdown(editedSource);
    Element body = Jsoup.parseBodyFragment(editedHtml).body();

    assertEquals(editedSource, RichTextMarkdown.toMarkdown(editedHtml));
    assertEquals("Merkmal", body.select("tbody th").text());
    assertEquals("Verbunden", body.select("td[colspan=2]").text());
    assertEquals(List.of("Fuß", "Summe"), body.select("tfoot td").eachText());
    Element quote = body.select("td blockquote.cosmos-rich-align-center").first();
    assertNotNull(quote, editedHtml);
    assertEquals(
        List.of("#ticket-10002", "https://example.org"), quote.select("a").eachAttr("href"));
    assertEquals("Hilfe", quote.select("a").last().attr("title"));
    assertEquals("Neu", body.select("ol ul li").text());
    assertEquals(
        "int level = 2;\n\n  run();\n", body.expectFirst("pre.language-java > code").wholeText());
    assertFalse(RichTextMarkdown.hasSameEditorContent(originalHtml, editedHtml));
  }

  @Test
  void keepsFormerTicketShorthandAsTextAndDropsUnknownCodeLanguage() {
    String html =
        RichTextMarkdown.fromMarkdown("[#10001]\n\n```unknown-lang\n  **unformatted**\n```");
    Element body = Jsoup.parseBodyFragment(html).body();

    assertEquals("[#10001]", body.select("p").text());
    assertTrue(body.select("a, pre[class]").isEmpty());
    assertEquals("  **unformatted**\n", body.expectFirst("pre > code").wholeText());
    assertTrue(RichTextMarkdown.toMarkdown(html).contains("```\n  **unformatted**\n```"));
  }

  @Test
  void rejectsOversizedMarkdownSourceBeforeRendering() {
    String tooLarge = " ".repeat(RichTextContent.MAX_HTML_LENGTH + 1);

    assertThrows(IllegalArgumentException.class, () -> RichTextMarkdown.fromMarkdown(tooLarge));
  }
}
