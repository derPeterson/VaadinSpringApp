package de.derpeterson.app.ui.components;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HtmlComponent;
import com.vaadin.flow.component.ScrollIntoViewOption.Block;
import com.vaadin.flow.component.ScrollIntoViewOption.Inline;
import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.badge.BadgeVariant;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Code;
import com.vaadin.flow.component.html.DescriptionList;
import com.vaadin.flow.component.html.DescriptionList.Description;
import com.vaadin.flow.component.html.DescriptionList.Term;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.i18n.MessageTexts.RichEditorShortcut;

/**
 * Formatierungsbeispiele und Tastenkürzel in derselben Seitenleiste wie die Konfigurationshilfe.
 */
final class CosmosEditorHelpDialog extends AdminSidePanelDialog {
  private static final String HELP_LIST_CLASS = "cosmos-editor-help-list";

  private enum ExampleType {
    SYNTAX,
    SHORTCUT
  }

  CosmosEditorHelpDialog(
      MessageProperties messageProperties,
      String fieldLabel,
      boolean scrollToKeyboardHelp,
      boolean mac) {
    super(messageProperties, AppIcon.INFO_CIRCLE);
    addClassNames("admin-config-help", "cosmos-editor-field-help");
    setHeading(messageProperties.getAdminConfigHelpTitle());
    setDescription(messageProperties.getRichEditorFormatHelpTitle());

    Div keyboardHelpDiv = createKeyboardHelpSection(messageProperties, mac);
    H3 formatTitleH3 = new H3(fieldLabel);
    formatTitleH3.addClassName("admin-help-field-title");
    add(
        formatTitleH3,
        helpParagraph(messageProperties.getRichEditorFormatHelpIntro()),
        helpParagraph(messageProperties.getRichEditorFormatHelpParagraphs()),
        createMarkdownHelpSection(messageProperties),
        createLinkHelpSection(messageProperties),
        createToolHelpSection(messageProperties),
        keyboardHelpDiv);
    if (scrollToKeyboardHelp) {
      addOpenedChangeListener(event -> {
        if (event.isOpened()) {
          keyboardHelpDiv.scrollIntoView(Block.END, Inline.NEAREST);
        }
      });
    }

    Button closeHelpButton =
        new Button(
            messageProperties.getNotificationsClose(), AppIcon.CLOSE.create(), event -> close());
    closeHelpButton.setWidthFull();
    getFooter().add(closeHelpButton);
  }

  private static Paragraph helpParagraph(String text) {
    Paragraph paragraph = new Paragraph(text);
    paragraph.addClassName("admin-help-description");
    return paragraph;
  }

  private static Div createMarkdownHelpSection(MessageProperties messageProperties) {
    DescriptionList syntaxHelpList = new DescriptionList();
    syntaxHelpList.addClassNames(HELP_LIST_CLASS, "cosmos-editor-help-icon-list");
    syntaxHelpList.add(
        createIconHelpRow(
            createDecorativeIcon(VaadinIcon.HEADER),
            messageProperties.getRichEditorFormatHelpHeadings(),
            ExampleType.SYNTAX),
        createSyntaxHelpRow(AppIcon.EDITOR_BOLD, messageProperties.getRichEditorFormatHelpBold()),
        createSyntaxHelpRow(
            AppIcon.EDITOR_ITALIC, messageProperties.getRichEditorFormatHelpItalic()),
        createSyntaxHelpRow(
            AppIcon.EDITOR_STRIKETHROUGH, messageProperties.getRichEditorFormatHelpStrikethrough()),
        createSyntaxHelpRow(
            AppIcon.EDITOR_MONOSPACE, messageProperties.getRichEditorFormatHelpMonospace()),
        createSyntaxHelpRow(
            AppIcon.EDITOR_BULLET_LIST, messageProperties.getRichEditorFormatHelpBulletList()),
        createSyntaxHelpRow(
            AppIcon.EDITOR_NUMBERED_LIST, messageProperties.getRichEditorFormatHelpNumberedList()),
        createMarkdownBlockRow(
            AppIcon.EDITOR_TABLE,
            messageProperties.getRichEditorFormatHelpTableExampleTitle(),
            """
            | Name | Status |
            | ---- | ------ |
            | SMTP | OK     |\
            """),
        createSyntaxHelpRow(AppIcon.EDITOR_QUOTE, messageProperties.getRichEditorFormatHelpQuote()),
        createMarkdownBlockRow(
            AppIcon.EDITOR_CODE_BLOCK,
            messageProperties.getRichEditorFormatHelpCodeBlock(),
            "```java\nint count = 3;\n```",
            helpParagraph(messageProperties.getRichEditorFormatHelpCodeBlockHint())));
    return createHelpSection(
        messageProperties.getRichEditorFormatHelpExamplesTitle(),
        helpParagraph(messageProperties.getRichEditorFormatHelpExamplesIntro()),
        syntaxHelpList);
  }

  private static Div createSyntaxHelpRow(AppIcon syntaxIcon, String syntaxHelpText) {
    return createIconHelpRow(syntaxIcon.create(), syntaxHelpText, ExampleType.SYNTAX);
  }

  private static Div createMarkdownBlockRow(
      AppIcon syntaxIcon, String title, String example, Component... notes) {
    Description exampleDescription = new Description(new Code(example));
    exampleDescription.add(notes);
    Div exampleRowDiv = new Div(new Term(syntaxIcon.create(), new Span(title)), exampleDescription);
    exampleRowDiv.addClassName("cosmos-editor-help-markdown-block");
    return exampleRowDiv;
  }

  private static Div createKeyboardHelpSection(MessageProperties messageProperties, boolean mac) {
    String controlKey = mac ? "⌘" : messageProperties.getRichEditorControlKey();
    DescriptionList keyboardHelpList = new DescriptionList();
    keyboardHelpList.addClassNames(
        HELP_LIST_CLASS, "cosmos-editor-help-icon-list", "cosmos-editor-help-keyboard");
    for (RichEditorShortcut shortcut : RichEditorShortcut.values()) {
      Component shortcutIcon =
          switch (shortcut) {
            case UNDO -> AppIcon.EDITOR_UNDO.create();
            case REDO -> AppIcon.EDITOR_REDO.create();
            case BOLD -> AppIcon.EDITOR_BOLD.create();
            case ITALIC -> AppIcon.EDITOR_ITALIC.create();
            case UNDERLINE -> AppIcon.EDITOR_UNDERLINE.create();
            case FULLSCREEN -> AppIcon.EXPAND.create();
            case FULLSCREEN_EXIT -> AppIcon.MINIMIZE.create();
            case LINK_DIALOG -> AppIcon.EDITOR_LINK.create();
            case SELECT_ALL -> createDecorativeIcon(VaadinIcon.AREA_SELECT);
            case FOCUS_TOOLBAR -> createDecorativeIcon(VaadinIcon.MENU);
            case KEYBOARD_HELP -> createDecorativeIcon(VaadinIcon.KEYBOARD_O);
          };
      keyboardHelpList.add(
          createIconHelpRow(
              shortcutIcon,
              messageProperties.getRichEditorFormatHelpShortcut(shortcut, controlKey),
              ExampleType.SHORTCUT));
    }
    return createHelpSection(messageProperties.getRichEditorFormatHelpKeyboard(), keyboardHelpList);
  }

  private static Div createIconHelpRow(
      Component rowIcon, String helpText, ExampleType exampleType) {
    String[] entry = helpText.split(": ", 2);
    Term helpTerm = new Term(rowIcon, new Span(entry[0]));
    Description helpDescription = new Description();
    if (entry.length > 1) {
      addExample(helpDescription, entry[1], exampleType);
    }
    return new Div(helpTerm, helpDescription);
  }

  private static Div createLinkHelpSection(MessageProperties messageProperties) {
    DescriptionList linkHelpList =
        createLinkHelpList(messageProperties.getRichEditorFormatHelpLinks());
    linkHelpList.addClassName("cosmos-editor-help-links");
    return createHelpSection(messageProperties.getRichEditorFormatHelpLinksTitle(), linkHelpList);
  }

  private static Div createToolHelpSection(MessageProperties messageProperties) {
    String htmlBadge = messageProperties.getRichEditorFormatHelpHtmlBadge();
    Div toolHelpListDiv =
        new Div(
            createToolHelpRow(
                AppIcon.EDITOR_UNDERLINE,
                messageProperties.getRichEditorFormatHelpUnderline(),
                createHtmlHelpExample(htmlBadge, "<u>Text</u>")),
            createToolHelpRow(
                AppIcon.EDITOR_CLEAR_FORMATTING,
                messageProperties.getRichEditorFormatHelpClearFormatting()),
            createToolHelpRow(
                AppIcon.EDITOR_ALIGN_LEFT,
                messageProperties.getRichEditorFormatHelpAlignment(),
                createHtmlHelpExample(htmlBadge, "<p class=\"center\">Text</p>")),
            createToolHelpRow(
                AppIcon.EDITOR_LINK, messageProperties.getRichEditorFormatHelpLinkDialog()),
            createTableHelpRow(messageProperties, htmlBadge),
            createToolHelpRow(
                AppIcon.EDITOR_CODE_BLOCK,
                messageProperties.getRichEditorFormatHelpCodeBlockTool()));
    toolHelpListDiv.addClassNames(HELP_LIST_CLASS, "cosmos-editor-help-tools");
    return createHelpSection(
        messageProperties.getRichEditorFormatHelpToolsTitle(), toolHelpListDiv);
  }

  private static Div createTableHelpRow(MessageProperties messageProperties, String htmlBadge) {
    Div htmlExample =
        createHtmlHelpExample(
            htmlBadge,
            """
            <table>
              <tbody>
                <tr><td>SMTP</td><td>OK</td></tr>
              </tbody>
            </table>\
            """);
    Paragraph tableHtmlHintParagraph =
        helpParagraph(messageProperties.getRichEditorFormatHelpTableHtml());
    tableHtmlHintParagraph.addClassName("cosmos-editor-help-tool-note");
    return createToolHelpRow(
        AppIcon.EDITOR_TABLE,
        messageProperties.getRichEditorFormatHelpTable(),
        tableHtmlHintParagraph,
        htmlExample);
  }

  private static Div createHtmlHelpExample(String badgeLabel, String example) {
    Badge badge = new Badge(badgeLabel);
    badge.addThemeVariants(BadgeVariant.SMALL);
    Div exampleDiv = new Div(badge, new Code(example));
    exampleDiv.addClassName("cosmos-editor-help-html-example");
    return exampleDiv;
  }

  private static Div createToolHelpRow(
      AppIcon toolIcon, String toolHelpText, Component... details) {
    String[] entry = toolHelpText.split(": ", 2);
    HtmlComponent toolTitleElement = new HtmlComponent("strong");
    toolTitleElement.getElement().setText(entry[0] + ":");
    Span toolHelpSpan = new Span(toolTitleElement);
    if (entry.length > 1) {
      toolHelpSpan.add(new Span(" " + entry[1]));
    }
    Div toolHelpDiv = new Div(toolHelpSpan);
    toolHelpDiv.add(details);
    return new Div(toolIcon.create(), toolHelpDiv);
  }

  private static Icon createDecorativeIcon(VaadinIcon vaadinIcon) {
    Icon helpIcon = vaadinIcon.create();
    helpIcon.getElement().setAttribute("aria-hidden", "true");
    return helpIcon;
  }

  private static Div createHelpSection(String title, Component... contentComponents) {
    Div helpSectionDiv = new Div(new H4(title));
    helpSectionDiv.addClassName("admin-help-rules");
    helpSectionDiv.add(contentComponents);
    return helpSectionDiv;
  }

  private static DescriptionList createLinkHelpList(String helpText) {
    DescriptionList helpList = new DescriptionList();
    helpList.addClassName(HELP_LIST_CLASS);
    helpText
        .lines()
        .forEach(line -> {
          String[] entry = line.split(": ", 2);
          Description helpDescription = new Description();
          if (entry.length > 1) {
            addExample(helpDescription, entry[1], ExampleType.SYNTAX);
          }
          helpList.add(new Div(new Term(entry[0]), helpDescription));
        });
    return helpList;
  }

  private static void addExample(
      Description helpDescription, String example, ExampleType exampleType) {
    switch (exampleType) {
      case SYNTAX -> {
        // Ein Tabulator trennt das Syntaxbeispiel vom optionalen Bedienhinweis.
        String[] parts = example.split("\t", 2);
        helpDescription.add(new Code(parts[0]));
        if (parts.length > 1) {
          helpDescription.add(new Span(parts[1]));
        }
      }
      case SHORTCUT -> {
        // Das Plus mit Leerraum trennt die Tasten einer Kombination.
        for (String key : example.split(" \\+ ")) {
          if (helpDescription.getChildren().findAny().isPresent()) {
            helpDescription.add(new Span("+"));
          }
          HtmlComponent keyElement = new HtmlComponent("kbd");
          keyElement.getElement().setText(key);
          helpDescription.add(keyElement);
        }
      }
    }
  }
}
