package de.derpeterson.app.ui.components;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.Shortcuts;
import com.vaadin.flow.component.Text;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.customfield.CustomField;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import de.derpeterson.app.helper.text.RichTextContent;
import de.derpeterson.app.i18n.MessageProperties;
import java.io.Serializable;
import java.util.Locale;
import org.vaadin.hugerte.HugeRte;
import org.vaadin.hugerte.Language;
import org.vaadin.hugerte.ResizeDirection;
import org.vaadin.hugerte.ValueChangeMode;

/** Vaadin-Feld für formatierten Benutzereingabetext mit austauschbarer Sprache. */
@StyleSheet("custom-theme/cosmos-rich-text.css")
@JsModule("./cosmos-link-dialog.js")
@JsModule("./cosmos-editor-help.js")
@JsModule("./cosmos-editor-fullscreen.js")
public final class CosmosRichTextEditor extends CustomField<String> {
  private static final int MINIMUM_EDITOR_HEIGHT = 195;
  private static final String TICKET_LINK_EXAMPLE = "[#10001]";

  private record EditorTexts(String language, String label, String prompt)
      implements Serializable {}

  private final Div editorSurface = new Div();
  private final Button clearDraftButton = new Button(AppIcon.CLOSE.create());
  private final int maximumLength;
  private HugeRte editor;
  private EditorTexts editorTexts;

  public CosmosRichTextEditor(int maximumLength) {
    super("", true);
    this.maximumLength = maximumLength;
    addClassName("cosmos-rich-editor");
    setWidthFull();
    editorSurface.addClassName("cosmos-rich-editor-control");
    clearDraftButton.addClassNames(CosmosCssClasses.ICON_BUTTON, "cosmos-rich-editor-clear");
    clearDraftButton.addThemeVariants(ButtonVariant.TERTIARY);
    clearDraftButton.setVisible(false);
    clearDraftButton.addClickListener(_ -> clear());
    editorSurface.add(clearDraftButton);
    add(editorSurface);
    installEditor(new EditorTexts("en", "", ""));
    addValueChangeListener(_ -> clearDraftButton.setVisible(!isEmpty()));
  }

  public void setTexts(
      Locale locale, String label, String prompt, MessageProperties messageProperties) {
    setLabel(label);
    setHelperComponent(createTicketLinkHint(messageProperties.getRichEditorTicketHelp()));
    clearDraftButton.setAriaLabel(messageProperties.getRichEditorClear());

    editorSurface
        .getElement()
        .setAttribute("data-link-url-prompt", messageProperties.getRichEditorLinkUrlPlaceholder());
    editorSurface
        .getElement()
        .setAttribute(
            "data-link-text-prompt", messageProperties.getRichEditorLinkTextPlaceholder());
    editorSurface
        .getElement()
        .setAttribute(
            "data-link-title-prompt", messageProperties.getRichEditorLinkTitlePlaceholder());
    editorSurface
        .getElement()
        .setAttribute("data-link-clear-label", messageProperties.getRichEditorClear());
    editorSurface.getElement().setAttribute("data-link-clear-icon", AppIcon.CLOSE.getSource());
    editorSurface
        .getElement()
        .setAttribute("data-format-help-title", messageProperties.getRichEditorFormatHelpTitle());
    editorSurface
        .getElement()
        .setAttribute("data-format-help-intro", messageProperties.getRichEditorFormatHelpIntro());
    editorSurface
        .getElement()
        .setAttribute("data-format-help-space", messageProperties.getRichEditorFormatHelpSpace());
    editorSurface
        .getElement()
        .setAttribute("data-format-help-links", messageProperties.getRichEditorFormatHelpLinks());
    editorSurface
        .getElement()
        .setAttribute("data-format-help-tools", messageProperties.getRichEditorFormatHelpTools());
    editorSurface
        .getElement()
        .setAttribute(
            "data-format-help-keyboard", messageProperties.getRichEditorFormatHelpKeyboard());

    EditorTexts texts = new EditorTexts(locale.getLanguage(), label, prompt);
    if (!texts.equals(editorTexts)) {
      installEditor(texts);
    }
  }

  private static Span createTicketLinkHint(String helpText) {
    int exampleStartIndex = helpText.indexOf(TICKET_LINK_EXAMPLE);
    if (exampleStartIndex < 0) {
      return new Span(helpText);
    }

    Span exampleSpan = new Span(TICKET_LINK_EXAMPLE);
    exampleSpan.addClassName("cosmos-rich-editor-ticket-example");
    Span hintSpan = new Span();
    hintSpan.add(
        new Text(helpText.substring(0, exampleStartIndex)),
        exampleSpan,
        new Text(helpText.substring(exampleStartIndex + TICKET_LINK_EXAMPLE.length())));
    return hintSpan;
  }

  public int getMaxLength() {
    return maximumLength;
  }

  public boolean hasValidText() {
    int length = textLength();
    return length > 0 && length <= maximumLength;
  }

  /** Beim erneuten Öffnen lädt eine frische Editorinstanz den gespeicherten Entwurf. */
  public void restoreDraft(String html) {
    setValue(html);
    if (!html.isEmpty()) {
      installEditor(editorTexts);
    }
  }

  public int textLength() {
    try {
      return RichTextContent.parse(getValue()).text().length();
    } catch (IllegalArgumentException _) {
      return maximumLength + 1;
    }
  }

  @Override
  protected String generateModelValue() {
    return editor.getValue();
  }

  @Override
  protected void setPresentationValue(String html) {
    editor.setValue(html);
  }

  @Override
  public void focus() {
    editor.focus();
  }

  @Override
  public void setReadOnly(boolean readOnly) {
    super.setReadOnly(readOnly);
    editor.setReadOnly(readOnly || !isEnabled());
  }

  @Override
  public void onEnabledStateChanged(boolean enabled) {
    super.onEnabledStateChanged(enabled);
    if (editor != null) {
      editor.setReadOnly(!enabled || isReadOnly());
    }
  }

  private void installEditor(EditorTexts texts) {
    if (editor != null) {
      editorSurface.remove(editor);
    }
    editor = new HugeRte();
    editor.setRawConfig(
        """
        { text_patterns: window.cosmosEditorTextPatterns,
          init_instance_callback(editor) {
            window.cosmosConfigureEditorLinks(editor);
            window.cosmosConfigureEditorFullscreen(editor);
          } }
        """);
    editor.setWidthFull();
    editor.setHeight("auto");
    editor.configureMenubar(false);
    editor.configureStatusbar(true);
    editor.configure("elementpath", false);
    editor.configureResize(ResizeDirection.VERTICALLY);
    // Der Bindestrich kennzeichnet ein bereits lokal registriertes HugeRTE-Plugin.
    editor.configure(
        "plugins", "lists", "link", "table", "help", "fullscreen", "-cosmosformathelp");
    editor.configure("fullscreen_native", false);
    editor.configure("help_tabs", new String[] {"cosmosshortcuts"});
    editor.configure(
        "toolbar",
        "undo redo | blocks | bold italic underline strikethrough | removeformat | fullscreen cosmosformathelp",
        "bullist numlist | alignleft aligncenter alignright | link table | blockquote");
    editor.configure("toolbar_mode", "wrap");
    editor.configure("skin", "oxide-dark");
    editor.configure("block_formats", "Paragraph=p;Heading 2=h2;Heading 3=h3;Heading 4=h4");
    editor.configure("branding", false);
    editor.configure("promotion", false);
    editor.configure("convert_urls", false);
    editor.configure("link_assume_external_targets", false);
    editor.configure("link_target_list", false);
    editor.configure("placeholder", texts.prompt());
    editor.configure("iframe_aria_text", texts.label());
    editor.configure(
        "content_css",
        "/custom-theme/cosmos-palette.css",
        "/custom-theme/typography.css",
        "/custom-theme/cosmos-tokens.css",
        "/custom-theme/cosmos-scrollbars.css",
        "/custom-theme/cosmos-rich-text-content.css");
    if (texts.language().equals("de")) {
      editor.configureLanguage(Language.GERMAN);
    }
    editor.setEditorMinHeight(MINIMUM_EDITOR_HEIGHT);
    editor.setEditorHeight(MINIMUM_EDITOR_HEIGHT);
    editor.setValueChangeMode(ValueChangeMode.TIMEOUT);
    // Kleinster zulässiger Wert, damit eine direkt folgende Aktion den neuen Entwurf erhält.
    editor.setValueChangeTimeout(1);
    editor.setShortcutForwardingEnabled(true);
    editor.setReadOnly(isReadOnly() || !isEnabled());
    editor.setValue(getValue());
    editor.addValueChangeListener(event -> {
      if (event.isFromClient() && event.getSource() == editor) {
        updateValue();
      }
    });
    editorSurface.addComponentAtIndex(0, editor);
    Shortcuts.addShortcutListener(editor, this::clear, Key.ESCAPE).listenOn(editor);
    editorTexts = texts;
  }
}
