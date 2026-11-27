package de.derpeterson.app.helper.text;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.TextNode;
import org.jsoup.safety.Cleaner;
import org.jsoup.safety.Safelist;
import org.jsoup.select.NodeFilter.FilterResult;
import org.jsoup.select.NodeTraversor;

/** Unbekannte Formatierungen und Linkziele werden an der Eingabegrenze verworfen. */
public final class RichTextContent {
  static final int MAX_HTML_LENGTH = 64 * 1024;
  // Ein Ticketverweis besteht aus einer Raute und der sichtbaren Dezimalnummer.
  private static final Pattern TICKET_REFERENCE = Pattern.compile("#(?:ticket-)?([1-9]\\d{0,18})");
  static final String TICKET_LINK_PREFIX = "#ticket-";
  private static final String LINK_SELECTOR = "a[href]";
  private static final String STYLE_ATTRIBUTE = "style";
  static final String LINK_TITLE = "title";
  static final String ALIGNMENT_CLASS_PREFIX = "cosmos-rich-align-";
  static final Set<String> ALIGNMENT_DIRECTIONS = Set.of("left", "center", "right");
  private static final String ORDERED_LIST_START = "start";
  private static final String COLUMN_SPAN = "colspan";
  private static final String ROW_SPAN = "rowspan";
  private static final String IMAGE_SIZE_ATTRIBUTE = "data-size";
  private static final Set<String> IMAGE_SIZES = Set.of("small", "medium");
  // Erlaubt 1 bis 100 Prozent mit höchstens einer Nachkommastelle.
  private static final Pattern IMAGE_PERCENTAGE =
      Pattern.compile("(?:[1-9]\\d?(?:\\.\\d)?|100(?:\\.0)?)");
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
              "a",
              "img")
          .addAttributes(":all", "class")
          .addAttributes("a", "href", LINK_TITLE)
          .addAttributes("img", "src", "alt", IMAGE_SIZE_ATTRIBUTE)
          .addAttributes("ol", ORDERED_LIST_START)
          .addAttributes("th", COLUMN_SPAN, ROW_SPAN)
          .addAttributes("td", COLUMN_SPAN, ROW_SPAN)
          .addProtocols("a", "href", "https", "http", "mailto", "#")
          .preserveRelativeLinks(true);

  private final String html;
  private final String text;
  private final Set<UUID> imageIds;
  private final Set<UUID> attachmentIds;

  private RichTextContent(String html, String text, Set<UUID> imageIds, Set<UUID> attachmentIds) {
    this.html = html;
    this.text = text;
    this.imageIds = imageIds;
    this.attachmentIds = attachmentIds;
  }

  public static RichTextContent parse(String source) {
    if (source == null || source.isBlank()) {
      return new RichTextContent("", "", Set.of(), Set.of());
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
      // HugeRTE serialisiert leere Blöcke mit einem geschützten Leerzeichen.
      if (codeText.equals("\u00a0")) {
        codeText = "";
      }
      codeBlock.empty().appendElement("code").text(codeText);
    }
    for (Element orderedList : cleaned.body().select("ol[start]")) {
      normalizeOrderedListStart(orderedList);
    }
    for (Element cell :
        cleaned.body().select("th[colspan], th[rowspan], td[colspan], td[rowspan]")) {
      limitTableSpan(cell, COLUMN_SPAN);
      limitTableSpan(cell, ROW_SPAN);
    }
    Set<UUID> imageIds = normalizeImages(cleaned);
    Set<UUID> attachmentIds = new LinkedHashSet<>(imageIds);
    for (Element link : cleaned.body().select(LINK_SELECTOR)) {
      UUID linkedAttachmentId = MessageAttachmentLink.referenceId(link.attr("href"));
      if (linkedAttachmentId != null) {
        attachmentIds.add(linkedAttachmentId);
      }
    }
    return new RichTextContent(
        cleaned.body().html(),
        cleaned.body().text(),
        Set.copyOf(imageIds),
        Set.copyOf(attachmentIds));
  }

  public String html() {
    return html;
  }

  public String text() {
    return text;
  }

  public Set<UUID> imageIds() {
    return imageIds;
  }

  public Set<UUID> attachmentIds() {
    return attachmentIds;
  }

  public record PreviewPart(String text, UUID attachmentId, String alternative) {}

  /** Liefert Klartext und die Position interner Anhangsverweise in Lesereihenfolge. */
  public List<PreviewPart> previewParts() {
    List<PreviewPart> parts = new ArrayList<>();
    StringBuilder previewText = new StringBuilder();
    Element body = Jsoup.parseBodyFragment(html).body();
    NodeTraversor.filter(
        (node, _) -> {
          if (node instanceof TextNode textNode) {
            previewText.append(textNode.getWholeText());
          }
          if (!(node instanceof Element element)) {
            return FilterResult.CONTINUE;
          }
          if (element.isBlock() && !previewText.isEmpty() || element.normalName().equals("br")) {
            previewText.append(' ');
          }
          UUID attachmentId =
              switch (element.normalName()) {
                case "img" -> MessageAttachmentLink.id(element.attr("src"));
                case "a" -> MessageAttachmentLink.referenceId(element.attr("href"));
                default -> null;
              };
          if (attachmentId == null) {
            return FilterResult.CONTINUE;
          }
          if (!previewText.isEmpty()) {
            parts.add(new PreviewPart(previewText.toString(), null, ""));
            previewText.setLength(0);
          }
          parts.add(new PreviewPart(element.text(), attachmentId, element.attr("alt")));
          return FilterResult.SKIP_CHILDREN;
        },
        body);
    if (!previewText.isEmpty()) {
      parts.add(new PreviewPart(previewText.toString(), null, ""));
    }
    return List.copyOf(parts);
  }

  public static String changeImage(String html, UUID id, String alternative) {
    Document document = Jsoup.parseBodyFragment(parse(html).html());
    document.outputSettings().prettyPrint(false);
    for (Element image : document.body().select("img[src]")) {
      if (MessageAttachmentLink.url(id).equals(image.attr("src"))) {
        if (alternative == null) {
          image.remove();
        } else {
          image.attr("alt", alternative);
        }
      }
    }
    if (alternative == null) {
      for (Element link : document.body().select(LINK_SELECTOR)) {
        if (MessageAttachmentLink.reference(id).equals(link.attr("href"))) {
          link.unwrap();
        }
      }
    }
    return document.body().html();
  }

  private static Set<UUID> normalizeImages(Document document) {
    Set<UUID> imageIds = new LinkedHashSet<>();
    for (Element image : document.body().select("img")) {
      UUID id = MessageAttachmentLink.id(image.attr("src"));
      if (id == null) {
        image.remove();
        continue;
      }
      String alternative = image.attr("alt").strip();
      if (alternative.length() > MessageAttachmentLink.DESCRIPTION_LIMIT) {
        throw new IllegalArgumentException("Image description is too large");
      }
      String imageSize = image.attr(IMAGE_SIZE_ATTRIBUTE);
      image.clearAttributes();
      image.attr("src", MessageAttachmentLink.url(id));
      image.attr("alt", alternative);
      if (IMAGE_SIZES.contains(imageSize)) {
        image.attr(IMAGE_SIZE_ATTRIBUTE, imageSize);
      } else if (IMAGE_PERCENTAGE.matcher(imageSize).matches()) {
        image.attr(IMAGE_SIZE_ATTRIBUTE, imageSize);
        image.attr(STYLE_ATTRIBUTE, "max-width: " + imageSize + "%");
      }
      imageIds.add(id);
    }
    return imageIds;
  }

  /** Für die Anzeige liefert der Aufrufer nur die im aktuellen Kontext erreichbaren Ticketziele. */
  public String htmlForDisplay(UnaryOperator<String> ticketTarget) {
    return htmlForDisplay(ticketTarget, _ -> null);
  }

  public String htmlForDisplay(
      UnaryOperator<String> ticketTarget, Function<UUID, String> attachmentTarget) {
    Document document = Jsoup.parseBodyFragment(html);
    document.outputSettings().prettyPrint(false);
    for (Element image : document.body().select("img[src]")) {
      image.attr("loading", "lazy");
    }
    for (Element link : document.body().select(LINK_SELECTOR)) {
      String target = link.attr("href");
      UUID linkedAttachmentId = MessageAttachmentLink.referenceId(target);
      if (linkedAttachmentId != null) {
        resolveAttachmentLink(link, attachmentTarget.apply(linkedAttachmentId));
      } else if (target.startsWith(TICKET_LINK_PREFIX)) {
        String destination = ticketTarget.apply(target.substring(TICKET_LINK_PREFIX.length()));
        if (destination == null) {
          link.unwrap();
        } else {
          link.attr("href", destination);
          link.addClass("cosmos-support-ticket-reference");
        }
      } else {
        link.attr("rel", "noopener noreferrer");
        link.attr("target", "_blank");
      }
    }
    return document.body().html();
  }

  private static void resolveAttachmentLink(Element link, String destination) {
    if (destination == null) {
      link.unwrap();
      return;
    }
    link.attr("href", destination);
    if (MessageAttachmentLink.id(destination) != null) {
      link.attr("data-message-image-link", "");
    } else if (MessageAttachmentLink.downloadId(destination) != null) {
      link.attr("download", "");
      link.attr("router-ignore", "");
    }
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
    alignment = retainInlineFormatting(element, alignment);
    element.removeAttr(STYLE_ATTRIBUTE);
    element.removeAttr("class");
    if (!alignment.isEmpty()) {
      element.addClass(ALIGNMENT_CLASS_PREFIX + alignment);
    }
    if (!codeLanguage.isEmpty()) {
      element.addClass(codeLanguage);
    }
  }

  private static String retainInlineFormatting(Element element, String alignment) {
    for (String declaration : element.attr(STYLE_ATTRIBUTE).split(";")) {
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
    return alignment;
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
    for (Element link : draft.body().select(LINK_SELECTOR)) {
      String destination = link.attr("href").strip();
      Matcher reference = TICKET_REFERENCE.matcher(destination);
      if (reference.matches()) {
        link.attr("href", TICKET_LINK_PREFIX + reference.group(1));
      } else if (MessageAttachmentLink.referenceId(destination) != null) {
        link.attr("href", destination);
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

  private static void normalizeOrderedListStart(Element orderedList) {
    int startNumber;
    try {
      startNumber = Integer.parseInt(orderedList.attr(ORDERED_LIST_START).strip());
    } catch (NumberFormatException _) {
      startNumber = 1;
    }
    if (startNumber == 1) {
      orderedList.removeAttr(ORDERED_LIST_START);
    } else {
      orderedList.attr(ORDERED_LIST_START, Integer.toString(startNumber));
    }
  }
}
