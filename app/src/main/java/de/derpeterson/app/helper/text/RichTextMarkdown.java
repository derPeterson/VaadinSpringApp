package de.derpeterson.app.helper.text;

import static de.derpeterson.app.helper.text.RichTextContent.ALIGNMENT_CLASS_PREFIX;
import static de.derpeterson.app.helper.text.RichTextContent.ALIGNMENT_DIRECTIONS;

import com.vladsch.flexmark.ast.HardLineBreak;
import com.vladsch.flexmark.ast.HtmlBlock;
import com.vladsch.flexmark.ext.gfm.strikethrough.StrikethroughExtension;
import com.vladsch.flexmark.ext.tables.TablesExtension;
import com.vladsch.flexmark.html.HtmlRenderer;
import com.vladsch.flexmark.html2md.converter.ExtensionConversion;
import com.vladsch.flexmark.html2md.converter.FlexmarkHtmlConverter;
import com.vladsch.flexmark.parser.Parser;
import com.vladsch.flexmark.util.ast.BlankLine;
import com.vladsch.flexmark.util.data.MutableDataSet;
import com.vladsch.flexmark.util.sequence.BasedSequence;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;

/** Übersetzt den Editormodus und bewahrt formatierte Abschnitte bei Bedarf als HTML. */
public final class RichTextMarkdown {
  // Einzelne geschützte Leerzeichen im Fließtext dürfen zu normalen Wortabständen werden.
  private static final Pattern SINGLE_NON_BREAKING_SPACE =
      Pattern.compile("(?<![ \u00a0])\u00a0(?![ \u00a0])");
  private static final MutableDataSet MARKDOWN_OPTIONS =
      new MutableDataSet()
          .set(Parser.BLANK_LINES_IN_AST, true)
          // Verbundene Tabellenzellen bleiben HTML. Doppelte Pipes sind kein GFM-Zellverbund.
          .set(TablesExtension.COLUMN_SPANS, false)
          .set(
              Parser.EXTENSIONS,
              List.of(TablesExtension.create(), StrikethroughExtension.create()));
  private static final Parser MARKDOWN_PARSER = Parser.builder(MARKDOWN_OPTIONS).build();
  private static final HtmlRenderer HTML_RENDERER = HtmlRenderer.builder(MARKDOWN_OPTIONS).build();
  private static final FlexmarkHtmlConverter MARKDOWN_CONVERTER =
      FlexmarkHtmlConverter.builder(
              new MutableDataSet()
                  .set(FlexmarkHtmlConverter.SETEXT_HEADINGS, false)
                  // Die Unterstreichung als Inline-HTML erhalten, auch in Markdown-Listen.
                  .set(FlexmarkHtmlConverter.EXT_INLINE_INS, ExtensionConversion.HTML)
                  // Auch wenn Ticketnummer und Linktext übereinstimmen, bleibt das Sprungziel
                  // erhalten.
                  .set(FlexmarkHtmlConverter.EXTRACT_AUTO_LINKS, false)
                  .set(FlexmarkHtmlConverter.TYPOGRAPHIC_QUOTES, false)
                  .set(FlexmarkHtmlConverter.TYPOGRAPHIC_SMARTS, false))
          .build();

  private RichTextMarkdown() {}

  public static String toMarkdown(String editorHtml) {
    Document editorDocument = Jsoup.parseBodyFragment(RichTextContent.parse(editorHtml).html());
    editorDocument.outputSettings().prettyPrint(false);
    for (Element link : editorDocument.select("a[href^='#ticket-']")) {
      link.attr("href", "#" + link.attr("href").substring("#ticket-".length()));
    }
    StringBuilder markdownDraft = new StringBuilder();
    int blankLines = 0;
    for (Node editorBlock : editorDocument.body().childNodes()) {
      if (editorBlock instanceof TextNode literalText && literalText.isBlank()) {
        continue;
      }
      if (isEmptyEditorLine(editorBlock)) {
        blankLines++;
        continue;
      }
      int separatorLines = markdownDraft.isEmpty() ? 0 : 2;
      markdownDraft.append("\n".repeat(separatorLines + blankLines));
      blankLines = 0;
      String originalHtml = editorBlock.outerHtml();
      String markdown =
          normalizeHardLineBreaks(
              MARKDOWN_CONVERTER.convert(htmlForMarkdownConverter(editorBlock)).stripTrailing());
      // Ausrichtung, verbundene Tabellenzellen und andere Sonderformate bleiben erhalten.
      boolean equivalent =
          equivalentHtml(fromMarkdown(markdown)).equals(equivalentHtml(originalHtml));
      if (equivalent) {
        markdownDraft.append(markdown);
      } else {
        if (editorBlock instanceof Element htmlBlock) {
          renameAlignmentClasses(htmlBlock, ALIGNMENT_CLASS_PREFIX, "");
        }
        markdownDraft.append(editorBlock.outerHtml());
      }
    }
    if (!markdownDraft.isEmpty() && blankLines > 0) {
      markdownDraft.append("\n".repeat(2 + blankLines));
    }
    return markdownDraft.toString();
  }

  private static String normalizeHardLineBreaks(String markdown) {
    if (!markdown.contains("   \n")) {
      return markdown;
    }
    // Nur erkannte Umbruchmarker kürzen, damit Leerzeichen im Code erhalten bleiben.
    StringBuilder normalizedMarkdown = new StringBuilder(markdown.length());
    int copiedThrough = 0;
    for (com.vladsch.flexmark.util.ast.Node markdownNode :
        MARKDOWN_PARSER.parse(markdown).getDescendants()) {
      if (markdownNode instanceof HardLineBreak lineBreak
          && lineBreak.getChars().startsWith("   ")) {
        normalizedMarkdown
            .append(markdown, copiedThrough, lineBreak.getStartOffset())
            .append("  \n");
        copiedThrough = lineBreak.getEndOffset();
      }
    }
    return normalizedMarkdown.append(markdown, copiedThrough, markdown.length()).toString();
  }

  private static boolean isEmptyEditorLine(Node editorBlock) {
    if (editorBlock instanceof TextNode literalText) {
      return literalText.isBlank();
    }
    return editorBlock instanceof Element paragraph
        && paragraph.normalName().equals("p")
        && paragraph.attributesSize() == 0
        && paragraph.wholeText().replace('\u00a0', ' ').isBlank()
        && paragraph.children().stream().allMatch(child -> child.normalName().equals("br"));
  }

  private static String htmlForMarkdownConverter(Node editorBlock) {
    if (!(editorBlock.clone() instanceof Element converterBlock)) {
      return editorBlock.outerHtml();
    }
    // Ohne die code-Hülle gibt Flexmark auch sprachlose Codeblöcke mit Backticks aus.
    for (Element code : converterBlock.select("pre > code")) {
      String languageClass =
          code.parent().classNames().stream()
              .filter(className -> className.startsWith("language-"))
              .findFirst()
              .orElse("");
      if (languageClass.isEmpty()) {
        code.unwrap();
      } else {
        code.addClass(languageClass);
      }
    }
    // Flexmark erwartet del für durchgestrichenen Text.
    converterBlock.select("s").forEach(struckText -> struckText.tagName("del"));
    return converterBlock.outerHtml();
  }

  public static String fromMarkdown(String markdown) {
    if (markdown.length() > RichTextContent.MAX_HTML_LENGTH) {
      throw new IllegalArgumentException("Markdown draft is too large");
    }
    com.vladsch.flexmark.util.ast.Document markdownDocument = MARKDOWN_PARSER.parse(markdown);
    restoreBlankParagraphs(markdownDocument);
    Document renderedDocument = Jsoup.parseBodyFragment(HTML_RENDERER.render(markdownDocument));
    renderedDocument.outputSettings().prettyPrint(false);
    renameAlignmentClasses(renderedDocument.body(), "", ALIGNMENT_CLASS_PREFIX);
    for (Element code : renderedDocument.select("pre > code[class]")) {
      Element codeBlock = code.parent();
      if (!codeBlock.hasAttr("class")) {
        codeBlock.classNames(code.classNames());
      }
    }
    renderedDocument.select("del").forEach(deletedText -> deletedText.tagName("s"));
    return RichTextContent.parse(renderedDocument.body().html()).html();
  }

  private static void renameAlignmentClasses(
      Element root, String sourcePrefix, String targetPrefix) {
    for (Element element : root.select("[class]")) {
      Set<String> renamedClasses = new LinkedHashSet<>();
      for (String className : element.classNames()) {
        String direction =
            className.startsWith(sourcePrefix) ? className.substring(sourcePrefix.length()) : "";
        renamedClasses.add(
            ALIGNMENT_DIRECTIONS.contains(direction) ? targetPrefix + direction : className);
      }
      element.classNames(renamedClasses);
    }
  }

  public static boolean hasSameEditorContent(String firstHtml, String secondHtml) {
    try {
      return editorHtmlWithoutStructuralWhitespace(firstHtml)
          .equals(editorHtmlWithoutStructuralWhitespace(secondHtml));
    } catch (IllegalArgumentException _) {
      return false;
    }
  }

  private static String editorHtmlWithoutStructuralWhitespace(String editorHtml) {
    Document editorDocument = editorDocumentWithNormalizedStructure(editorHtml);
    editorDocument.outputSettings().prettyPrint(false);
    for (TextNode separator : editorDocument.body().textNodes()) {
      if (separator.isBlank()
          && (isBlockBoundary(separator.previousSibling())
              || isBlockBoundary(separator.nextSibling()))) {
        separator.remove();
      }
    }
    return editorDocument.body().html();
  }

  private static boolean isBlockBoundary(Node node) {
    return node == null || node instanceof Element element && element.isBlock();
  }

  private static void restoreBlankParagraphs(
      com.vladsch.flexmark.util.ast.Document markdownDocument) {
    com.vladsch.flexmark.util.ast.Node lastContentBlock = markdownDocument.getLastChild();
    while (lastContentBlock instanceof BlankLine) {
      lastContentBlock = lastContentBlock.getPrevious();
    }
    if (lastContentBlock == null) {
      return;
    }
    for (com.vladsch.flexmark.util.ast.Node markdownBlock : markdownDocument.getChildren()) {
      if (markdownBlock instanceof BlankLine
          && (markdownBlock.getPrevious() == null
              || markdownBlock.getPrevious() instanceof BlankLine)) {
        // Die erste Leerzeile nach Inhalt trennt Blöcke. Weitere bleiben als Absatz sichtbar.
        HtmlBlock blankParagraph = new HtmlBlock();
        blankParagraph.setContent(List.of(BasedSequence.of("<p>&nbsp;</p>\n")));
        markdownBlock.insertBefore(blankParagraph);
      }
    }
  }

  private static Document editorDocumentWithNormalizedStructure(String editorHtml) {
    Document editorDocument = Jsoup.parseBodyFragment(RichTextContent.parse(editorHtml).html());
    for (Element tablePart : editorDocument.select("table, thead, tbody, tfoot, tr")) {
      // Der Editor und der Markdown-Parser setzen Strukturumbrüche an verschiedenen Stellen.
      tablePart.textNodes().stream().filter(TextNode::isBlank).toList().forEach(Node::remove);
    }
    for (Element link : editorDocument.select("a[href][title]")) {
      // Linkdialog und Markdown-Parser setzen dieselben Attribute in anderer Reihenfolge.
      String title = link.attr("title");
      link.removeAttr("title");
      link.attr("title", title);
    }
    return editorDocument;
  }

  private static String equivalentHtml(String editorHtml) {
    Document editorDocument = editorDocumentWithNormalizedStructure(editorHtml);
    editorDocument.select("b").forEach(boldText -> boldText.tagName("strong"));
    editorDocument.select("i").forEach(italicText -> italicText.tagName("em"));
    editorDocument.select("strike").forEach(struckText -> struckText.tagName("s"));
    for (Element emphasis : editorDocument.select("em > strong:only-child")) {
      Element italic = emphasis.parent();
      if (italic.childNodeSize() == 1) {
        // ***Text*** setzt Kursiv außen. Bei deckungsgleichen Grenzen wirken beide Folgen gleich.
        italic.tagName("strong");
        emphasis.tagName("em");
      }
    }
    editorDocument
        .body()
        .forEachNode(node -> {
          if (node instanceof TextNode text
              && text.parent() instanceof Element parent
              && parent.closest("pre, code") == null) {
            String visibleText =
                SINGLE_NON_BREAKING_SPACE.matcher(text.getWholeText()).replaceAll(" ");
            if (text.previousSibling() instanceof Element previous
                && previous.normalName().equals("br")) {
              visibleText = visibleText.stripLeading();
            }
            text.text(visibleText);
          }
        });
    for (Element code : editorDocument.select("pre > code")) {
      String codeText = code.wholeText();
      if (codeText.endsWith("\n")) {
        code.text(codeText.substring(0, codeText.length() - 1));
      }
    }
    return editorDocument.body().html();
  }
}
