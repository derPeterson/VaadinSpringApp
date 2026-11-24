package de.derpeterson.app.helper.text;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Cleaner;
import org.jsoup.safety.Safelist;

/** Unbekannte Formatierungen und Linkziele werden an der Eingabegrenze verworfen. */
public final class RichTextContent {
  static final int MAX_HTML_LENGTH = 64 * 1024;
  // Ein Ticketverweis besteht aus einer Raute und der sichtbaren Dezimalnummer.
  private static final Pattern TICKET_REFERENCE = Pattern.compile("#(?:ticket-)?([1-9]\\d{0,18})");
  static final String TICKET_LINK_PREFIX = "#ticket-";
  static final String LINK_TITLE = "title";
  static final String ALIGNMENT_CLASS_PREFIX = "cosmos-rich-align-";
  static final Set<String> ALIGNMENT_DIRECTIONS = Set.of("left", "center", "right");
  private static final String COLUMN_SPAN = "colspan";
  private static final String ROW_SPAN = "rowspan";
  // HugeRTE erwartet genau diese Klassen beim erneuten Öffnen eines Codeblocks.
  private static final String MARKUP_LANGUAGE_CLASS = "language-markup";
  private static final Set<String> CODE_LANGUAGES =
      Set.of(
          MARKUP_LANGUAGE_CLASS,
          "language-javascript",
          "language-css",
          "language-php",
          "language-ruby",
          "language-python",
          "language-java",
          "language-c",
          "language-csharp",
          "language-cpp");
  private static final Map<String, String> CODE_LANGUAGE_ALIASES =
      Map.of(
          "language-html", MARKUP_LANGUAGE_CLASS,
          "language-xml", MARKUP_LANGUAGE_CLASS,
          "language-js", "language-javascript",
          "language-py", "language-python",
          "language-c#", "language-csharp",
          "language-c++", "language-cpp");
  private static final Safelist ALLOWED_MARKUP =
      new Safelist()
          .addTags(
              "p",
              "br",
              "b",
              "strong",
              "i",
              "em",
              "u",
              "s",
              "strike",
              "h1",
              "h2",
              "h3",
              "h4",
              "h5",
              "h6",
              "blockquote",
              "pre",
              "code",
              "ul",
              "ol",
              "li",
              "table",
              "thead",
              "tbody",
              "tfoot",
              "tr",
              "th",
              "td",
              "a")
          .addAttributes(":all", "class")
          .addAttributes("a", "href", LINK_TITLE)
          .addAttributes("th", COLUMN_SPAN, ROW_SPAN)
          .addAttributes("td", COLUMN_SPAN, ROW_SPAN)
          .addProtocols("a", "href", "https", "http", "mailto", "#")
          .preserveRelativeLinks(true);

  private final String html;
  private final String text;

  private RichTextContent(String html, String text) {
    this.html = html;
    this.text = text;
  }

  public static RichTextContent parse(String source) {
    if (source == null || source.isBlank()) {
      return new RichTextContent("", "");
    }
    if (source.length() > MAX_HTML_LENGTH) {
      throw new IllegalArgumentException("Formatted text is too large");
    }
    Document draft = Jsoup.parseBodyFragment(source);
    for (Element element : draft.body().select("[style], [class]")) {
      retainFormatting(element);
    }
    normalizeLinks(draft);
    Document cleaned = new Cleaner(ALLOWED_MARKUP).clean(draft);
    cleaned.outputSettings().prettyPrint(false);
    for (Element codeBlock : cleaned.body().select("pre")) {
      String codeText = codeBlock.wholeText();
      codeBlock.empty().appendElement("code").text(codeText);
    }
    for (Element cell :
        cleaned.body().select("th[colspan], th[rowspan], td[colspan], td[rowspan]")) {
      limitTableSpan(cell, COLUMN_SPAN);
      limitTableSpan(cell, ROW_SPAN);
    }
    return new RichTextContent(cleaned.body().html(), cleaned.body().text());
  }

  public String html() {
    return html;
  }

  public String text() {
    return text;
  }

  /** Für die Anzeige liefert der Aufrufer nur die im aktuellen Kontext erreichbaren Ticketziele. */
  public String htmlForDisplay(UnaryOperator<String> ticketTarget) {
    Document document = Jsoup.parseBodyFragment(html);
    document.outputSettings().prettyPrint(false);
    for (Element link : document.body().select("a[href]")) {
      String target = link.attr("href");
      if (target.startsWith(TICKET_LINK_PREFIX)) {
        String destination = ticketTarget.apply(target.substring(TICKET_LINK_PREFIX.length()));
        if (destination == null) {
          link.unwrap();
        } else {
          link.attr("href", destination);
        }
      } else {
        link.attr("rel", "noopener noreferrer");
        link.attr("target", "_blank");
      }
    }
    return document.body().html();
  }

  private static void retainFormatting(Element element) {
    String codeLanguage =
        element.normalName().equals("pre")
            ? element.classNames().stream()
                .map(RichTextContent::canonicalCodeLanguage)
                .filter(CODE_LANGUAGES::contains)
                .findFirst()
                .orElse("")
            : "";
    String alignment =
        element.classNames().stream()
            .filter(className -> className.startsWith(ALIGNMENT_CLASS_PREFIX))
            .map(className -> className.substring(ALIGNMENT_CLASS_PREFIX.length()))
            .filter(ALIGNMENT_DIRECTIONS::contains)
            .findFirst()
            .orElse("");
    for (String declaration : element.attr("style").split(";")) {
      String[] parts = declaration.split(":", 2);
      if (parts.length != 2) {
        continue;
      }
      String property = parts[0].strip().toLowerCase(Locale.ROOT);
      if (property.equals("text-align")) {
        String candidate = parts[1].strip().toLowerCase(Locale.ROOT);
        if (ALIGNMENT_DIRECTIONS.contains(candidate)) {
          alignment = candidate;
        }
      } else if (element.normalName().equals("span")
          && (property.equals("text-decoration") || property.equals("text-decoration-line"))) {
        retainDecoration(element, parts[1]);
      }
    }
    element.removeAttr("style");
    element.removeAttr("class");
    if (!alignment.isEmpty()) {
      element.addClass(ALIGNMENT_CLASS_PREFIX + alignment);
    }
    if (!codeLanguage.isEmpty()) {
      element.addClass(codeLanguage);
    }
  }

  private static String canonicalCodeLanguage(String className) {
    String lowerCase = className.toLowerCase(Locale.ROOT);
    return CODE_LANGUAGE_ALIASES.getOrDefault(lowerCase, lowerCase);
  }

  private static void retainDecoration(Element element, String decoration) {
    // CSS-Schlüsselwörter dürfen durch Leerraum voneinander getrennt sein.
    List<String> parts = List.of(decoration.strip().toLowerCase(Locale.ROOT).split("\\s+"));
    if (parts.contains("underline")) {
      element.tagName("u");
      if (parts.contains("line-through")) {
        element.wrap("<s></s>");
      }
    } else if (parts.contains("line-through")) {
      element.tagName("s");
    }
  }

  private static void normalizeLinks(Document draft) {
    for (Element link : draft.body().select("a[href]")) {
      String destination = link.attr("href").strip();
      Matcher reference = TICKET_REFERENCE.matcher(destination);
      if (reference.matches()) {
        link.attr("href", TICKET_LINK_PREFIX + reference.group(1));
      } else if (!destination.regionMatches(true, 0, "https://", 0, 8)
          && !destination.regionMatches(true, 0, "http://", 0, 7)
          && !destination.regionMatches(true, 0, "mailto:", 0, 7)) {
        link.unwrap();
      }
    }
  }

  private static void limitTableSpan(Element cell, String attribute) {
    if (!cell.hasAttr(attribute)) {
      return;
    }
    // Tabellengrößen akzeptieren ausschließlich kurze positive Dezimalzahlen.
    String value = cell.attr(attribute);
    if (!value.matches("[1-9]\\d?") || Integer.parseInt(value) > 20) {
      cell.removeAttr(attribute);
    }
  }
}
