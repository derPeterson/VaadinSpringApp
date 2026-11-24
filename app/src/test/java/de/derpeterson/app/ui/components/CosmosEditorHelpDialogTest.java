package de.derpeterson.app.ui.components;

import static de.derpeterson.app.ComponentTestTree.streamComponentTree;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.html.Code;
import com.vaadin.flow.component.html.H4;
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
  void documentsMarkdownAndHtmlExamplesThatTheEditorPreserves(String language) {
    MessageProperties texts = messages(language);
    CosmosEditorHelpDialog help = new CosmosEditorHelpDialog(texts, "Message", false, false);

    assertEquals(
        List.of(
            texts.getRichEditorFormatHelpExamplesTitle(),
            texts.getRichEditorFormatHelpLinksTitle(),
            texts.getRichEditorFormatHelpToolsTitle(),
            texts.getRichEditorFormatHelpKeyboard()),
        streamComponentTree(help)
            .filter(H4.class::isInstance)
            .map(H4.class::cast)
            .map(H4::getText)
            .toList());

    List<String> examples =
        streamComponentTree(help)
            .filter(Code.class::isInstance)
            .map(Code.class::cast)
            .map(Code::getText)
            .toList();
    String markdownTable =
        examples.stream()
            .filter(example -> example.startsWith("| Name |"))
            .findFirst()
            .orElseThrow();
    String htmlTable =
        examples.stream()
            .filter(example -> example.startsWith("<table>"))
            .findFirst()
            .orElseThrow();
    assertTrue(RichTextMarkdown.fromMarkdown(markdownTable).contains("<thead>"));
    assertTrue(
        RichTextMarkdown.toMarkdown(RichTextMarkdown.fromMarkdown(htmlTable))
            .startsWith("<table>"));
    assertTrue(examples.contains("[#10001](#10001)"));
    assertTrue(examples.contains("<u>Text</u>"));
    assertTrue(examples.contains("<p class=\"center\">Text</p>"));
    assertEquals(
        List.of(
            texts.getRichEditorFormatHelpHtmlBadge(),
            texts.getRichEditorFormatHelpHtmlBadge(),
            texts.getRichEditorFormatHelpHtmlBadge()),
        streamComponentTree(help)
            .filter(Badge.class::isInstance)
            .map(Badge.class::cast)
            .map(Badge::getText)
            .toList());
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
