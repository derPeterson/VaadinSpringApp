package de.derpeterson.app.ui.components;

import static de.derpeterson.app.ComponentTestTree.streamComponentTree;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.html.Code;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.icon.SvgIcon;
import de.derpeterson.app.helper.text.RichTextMarkdown;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class CosmosEditorHelpDialogTest {
  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void showsMarkdownExamplesSeparatelyFromToolHelp(String language) {
    MessageProperties texts = messages(language);
    CosmosEditorHelpDialog help = new CosmosEditorHelpDialog(texts, "Message", false, false);

    List<H4> sectionHeadings =
        streamComponentTree(help).filter(H4.class::isInstance).map(H4.class::cast).toList();
    assertEquals(
        List.of(
            "Markdown",
            texts.getRichEditorFormatHelpLinksTitle(),
            texts.getRichEditorFormatHelpToolsTitle(),
            texts.getRichEditorFormatHelpKeyboard()),
        sectionHeadings.stream().map(H4::getText).toList());

    Component markdownSection = sectionHeadings.getFirst().getParent().orElseThrow();
    Component linksSection = sectionHeadings.get(1).getParent().orElseThrow();
    Component toolsSection = sectionHeadings.get(2).getParent().orElseThrow();
    List<String> markdownExamples = codeExamples(markdownSection);
    List<String> toolExamples = codeExamples(toolsSection);
    String markdownTable =
        markdownExamples.stream()
            .filter(example -> example.startsWith("| Name |"))
            .findFirst()
            .orElseThrow();
    String htmlTable =
        toolExamples.stream()
            .filter(example -> example.startsWith("<table>"))
            .findFirst()
            .orElseThrow();
    assertTrue(RichTextMarkdown.fromMarkdown(markdownTable).contains("<thead>"));
    assertTrue(
        RichTextMarkdown.toMarkdown(RichTextMarkdown.fromMarkdown(htmlTable))
            .startsWith("<table>"));
    assertTrue(codeExamples(linksSection).contains("[#10001](#10001)"));
    assertTrue(toolExamples.contains("<u>Text</u>"));
    assertTrue(toolExamples.contains("<p class=\"center\">Text</p>"));
    String codeBlockExample =
        markdownExamples.stream()
            .filter(example -> example.startsWith("```java"))
            .findFirst()
            .orElseThrow();
    assertTrue(RichTextMarkdown.fromMarkdown(codeBlockExample).contains("language-java"));
    assertTrue(
        markdownSection
            .getElement()
            .getTextRecursively()
            .contains(texts.getRichEditorFormatHelpCodeBlockHint()));
    assertTrue(
        toolsSection
            .getElement()
            .getTextRecursively()
            .contains(texts.getRichEditorFormatHelpCodeBlockTool()));
    assertTrue(
        streamComponentTree(toolsSection)
            .filter(SvgIcon.class::isInstance)
            .map(SvgIcon.class::cast)
            .anyMatch(icon -> AppIcon.EDITOR_CODE_BLOCK.getSource().equals(icon.getSrc())));
    assertEquals(
        List.of(
            texts.getRichEditorFormatHelpHtmlBadge(),
            texts.getRichEditorFormatHelpHtmlBadge(),
            texts.getRichEditorFormatHelpHtmlBadge()),
        streamComponentTree(toolsSection)
            .filter(Badge.class::isInstance)
            .map(Badge.class::cast)
            .map(Badge::getText)
            .toList());
  }

  private static List<String> codeExamples(Component helpSection) {
    return streamComponentTree(helpSection)
        .filter(Code.class::isInstance)
        .map(Code.class::cast)
        .map(Code::getText)
        .toList();
  }

  @ParameterizedTest
  @CsvSource({"de, false, Strg", "en, false, Ctrl", "en, true, ⌘"})
  void keyboardHelpExplainsTheAvailableShortcutsForThePlatform(
      String language, boolean mac, String controlKey) {
    CosmosEditorHelpDialog help =
        new CosmosEditorHelpDialog(messages(language), "Message", true, mac);
    Component keyboardList =
        streamComponentTree(help)
            .filter(component ->
                component.getElement().getClassList().contains("cosmos-editor-help-keyboard"))
            .findFirst()
            .orElseThrow();
    List<List<String>> shortcutKeys =
        keyboardList
            .getChildren()
            .map(row ->
                streamComponentTree(row)
                    .filter(component -> component.getElement().getTag().equals("kbd"))
                    .map(component -> component.getElement().getText())
                    .toList())
            .toList();

    assertTrue(shortcutKeys.contains(List.of(controlKey, "B")));
    assertTrue(shortcutKeys.contains(List.of(controlKey, "K")));
    assertTrue(shortcutKeys.contains(List.of("Alt", "0")));
    assertTrue(shortcutKeys.contains(List.of("Esc")));
  }

  private static MessageProperties messages(String language) {
    return MessageProperties.forLocale(new CustomI18NProvider(), Locale.forLanguageTag(language));
  }
}
