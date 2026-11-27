package de.derpeterson.app.ui.components;

import com.vaadin.flow.component.ClientCallable;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.Shortcuts;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.customfield.CustomField;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dependency.NpmPackage;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.function.SerializableRunnable;
import de.derpeterson.app.helper.text.RichTextContent;
import de.derpeterson.app.helper.text.RichTextMarkdown;
import de.derpeterson.app.i18n.MessageProperties;
import java.io.Serializable;
import java.util.Locale;
import org.vaadin.hugerte.HugeRte;
import org.vaadin.hugerte.Language;
import org.vaadin.hugerte.ResizeDirection;
import org.vaadin.hugerte.ValueChangeMode;
import tools.jackson.databind.JsonNode;

/** Vaadin-Feld für formatierten Benutzereingabetext mit austauschbarer Sprache. */
@StyleSheet("custom-theme/cosmos-rich-text.css")
@JsModule("./cosmos-link-dialog.js")
@JsModule("./cosmos-editor-tools.js")
@JsModule("./cosmos-editor-fullscreen.js")
@JsModule("./cosmos-message-images.js")
// Version 1.0.23 lädt das CPU-Modul über Node require nach.
@NpmPackage(value = "@vscode/vscode-languagedetection", version = "1.0.22")
public final class CosmosRichTextEditor extends CustomField<String> {
  private static final int MINIMUM_EDITOR_HEIGHT = 195;
  private static final int DEFAULT_EDITOR_HEIGHT = 240;
  private static final String SELECTED_MODE = "event.detail.value";
  private static final String MODE_TRANSFER =
      "window.CosmosMessageImages.recordModeTransfer(element, event.detail.value)";

  private record EditorTexts(String language, String label, String prompt)
      implements Serializable {}

  private record MarkdownDraft(String originalMarkdown, String originalHtml, String renderedHtml)
      implements Serializable {}

  private final Div editorSurface = new Div();
  private final Button clearDraftButton = new Button(AppIcon.CLOSE.create());
  private final Tab formattedModeTab = new Tab();
  private final Tab markdownModeTab = new Tab();
  private final Tabs writingModeTabs = new Tabs(formattedModeTab, markdownModeTab);
  private final CosmosMarkdownSource markdownSource = new CosmosMarkdownSource();
  private final Div markdownSurface = new Div(markdownSource);
  private final int maximumLength;
  private HugeRte editor;
  private EditorTexts editorTexts;
  private MessageProperties messageProperties;
  private CosmosEditorHelpDialog editorHelpDialog;
  private MarkdownDraft markdownDraft;
  private boolean awaitingFormattedDraftSync;

  public CosmosRichTextEditor(int maximumLength) {
    super("", true);
    this.maximumLength = maximumLength;
    addClassName("cosmos-rich-editor");
    setWidthFull();
    editorSurface.addClassName("cosmos-rich-editor-control");
    editorSurface.getElement().setAttribute("data-editor-mode", "formatted");
    clearDraftButton.addClassNames(CosmosCssClasses.ICON_BUTTON, "cosmos-rich-editor-clear");
    clearDraftButton.addThemeVariants(ButtonVariant.TERTIARY);
    clearDraftButton.setVisible(false);
    clearDraftButton.addClickListener(_ -> {
      if (markdownDraft == null) {
        clear();
      } else {
        markdownSource.clear();
        updateMarkdownDraft("");
      }
      focus();
    });
    writingModeTabs.addClassName("cosmos-rich-editor-mode");
    writingModeTabs.setVisible(false);
    writingModeTabs
        .getElement()
        .addEventListener(
            "selected-changed",
            event ->
                selectWritingMode(
                    event.getEventData().path(SELECTED_MODE).asInt(-1),
                    event.getEventData().path(MODE_TRANSFER)))
        .addEventData(SELECTED_MODE)
        .addEventData(MODE_TRANSFER);
    markdownSurface.addClassName("cosmos-rich-editor-markdown-surface");
    markdownSource.addValueChangeListener(event -> {
      if (event.isFromClient() && markdownDraft != null) {
        updateMarkdownDraft(event.getValue());
      }
    });
    editorSurface.add(clearDraftButton, markdownSurface, writingModeTabs);
    add(editorSurface);
    installEditor(new EditorTexts("en", "", ""));
    addValueChangeListener(_ -> updateClearDraftButton());
    addDetachListener(_ -> {
      if (editorHelpDialog != null) {
        editorHelpDialog.close();
      }
    });
  }

  public void setTexts(
      Locale locale, String label, String prompt, MessageProperties messageProperties) {
    this.messageProperties = messageProperties;
    setLabel(label);
    clearDraftButton.setAriaLabel(messageProperties.getRichEditorClear());
    markdownSource.setTexts(
        label + " · " + messageProperties.getRichEditorMarkdownMode(),
        prompt,
        messageProperties.getRichEditorMarkdownTooLong());
    writingModeTabs.getElement().setAttribute("aria-label", label);
    formattedModeTab.setLabel(messageProperties.getRichEditorFormattedMode());
    markdownModeTab.setLabel(messageProperties.getRichEditorMarkdownMode());
    writingModeTabs.setVisible(true);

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
        .setAttribute("data-image-attach-label", messageProperties.getMessageImageAttach());
    editorSurface
        .getElement()
        .setAttribute("data-image-size-small", messageProperties.getMessageImageSizeSmall());
    editorSurface
        .getElement()
        .setAttribute("data-image-size-medium", messageProperties.getMessageImageSizeMedium());
    editorSurface
        .getElement()
        .setAttribute("data-image-size-large", messageProperties.getMessageImageSizeLarge());
    editorSurface
        .getElement()
        .setAttribute("data-image-size-custom", messageProperties.getMessageImageSizeCustom());
    editorSurface
        .getElement()
        .setAttribute("data-image-size-label", messageProperties.getMessageImageSizeLabel());
    editorSurface
        .getElement()
        .setAttribute("data-image-size-value", messageProperties.getMessageImageSizeValue());
    editorSurface
        .getElement()
        .setAttribute("data-format-help-title", messageProperties.getRichEditorFormatHelpTitle());
    editorSurface
        .getElement()
        .setAttribute(
            "data-format-help-keyboard", messageProperties.getRichEditorFormatHelpKeyboard());
    editorSurface
        .getElement()
        .setAttribute("data-fullscreen-exit", messageProperties.getRichEditorFullscreenExit());
    editorSurface
        .getElement()
        .setAttribute("data-monospace-label", messageProperties.getRichEditorMonospace());
    editorSurface
        .getElement()
        .setAttribute(
            "data-more-formatting-label", messageProperties.getRichEditorMoreFormatting());
    editorSurface
        .getElement()
        .setAttribute(
            "data-code-block-label", messageProperties.getRichEditorFormatHelpCodeBlock());

    EditorTexts texts = new EditorTexts(locale.getLanguage(), label, prompt);
    if (!texts.equals(editorTexts)) {
      installEditor(texts);
    }
  }

  @ClientCallable
  public void openFormatHelp(boolean scrollToKeyboardHelp, boolean mac) {
    if (messageProperties == null || (editorHelpDialog != null && editorHelpDialog.isOpened())) {
      return;
    }
    editorHelpDialog =
        new CosmosEditorHelpDialog(
            messageProperties, editorTexts.label(), scrollToKeyboardHelp, mac);
    if (scrollToKeyboardHelp) {
      editorHelpDialog.addOpenedChangeListener(event -> {
        if (!event.isOpened() && isAttached() && isEnabled()) {
          focus();
        }
      });
    }
    editorHelpDialog.open();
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
    if (markdownDraft != null && getValue().equals(html)) {
      // Beim gleichen HTML aktualisiert setValue die Markdown-Eingabe nicht.
      loadMarkdownDraft(html);
    } else {
      setValue(html);
    }
    if (!html.isEmpty()) {
      installEditor(editorTexts);
    }
  }

  public void onDraftCleared(SerializableRunnable listener) {
    clearDraftButton.addClickListener(_ -> listener.run());
  }

  public int textLength() {
    if (markdownDraft != null && markdownSource.isInvalid()) {
      return maximumLength + 1;
    }
    try {
      return RichTextContent.parse(getValue()).text().length();
    } catch (IllegalArgumentException _) {
      return maximumLength + 1;
    }
  }

  @Override
  protected String generateModelValue() {
    return markdownDraft == null ? editor.getValue() : markdownDraft.renderedHtml();
  }

  @Override
  protected void setPresentationValue(String html) {
    awaitingFormattedDraftSync = false;
    editor.setValue(html);
    if (markdownDraft != null) {
      loadMarkdownDraft(html);
    }
  }

  @Override
  public void focus() {
    if (markdownDraft == null) {
      editor.focus();
    } else {
      markdownSource.focus();
    }
  }

  @Override
  public void setReadOnly(boolean readOnly) {
    super.setReadOnly(readOnly);
    editor.setReadOnly(readOnly || !isEnabled());
    markdownSource.setReadOnly(readOnly || !isEnabled());
    updateClearDraftButton();
  }

  @Override
  public void onEnabledStateChanged(boolean enabled) {
    super.onEnabledStateChanged(enabled);
    if (editor != null) {
      editor.setReadOnly(!enabled || isReadOnly());
    }
    markdownSource.setReadOnly(!enabled || isReadOnly());
    updateClearDraftButton();
  }

  private void selectWritingMode(int selectedIndex, JsonNode transfer) {
    if (selectedIndex != 0 && selectedIndex != 1) {
      return;
    }
    boolean selectMarkdown = selectedIndex == 1;
    boolean switched = switchWritingMode(selectMarkdown);
    if (transfer.isArray()
        && transfer.size() == 3
        && transfer.get(0).isString()
        && transfer.get(2).isBoolean()) {
      boolean fromMarkdown = transfer.get(2).asBoolean();
      boolean accepted = selectMarkdown == (markdownDraft != null);
      boolean remap = accepted && (switched || fromMarkdown != selectMarkdown);
      String marked = transfer.get(1).isString() ? transfer.get(1).asString() : null;
      String converted =
          remap && marked != null ? convertMarkedDraft(marked, fromMarkdown, selectMarkdown) : null;
      getElement()
          .executeJs(
              "window.CosmosMessageImages.finishModeTransfer(this, $0, $1, $2)",
              transfer.get(0).asString(),
              remap,
              converted);
    }
  }

  private static String convertMarkedDraft(
      String markedDraft, boolean fromMarkdown, boolean toMarkdown) {
    // Der markierte Inhalt wird nur zum Übertragen der Positionen verwendet.
    try {
      if (fromMarkdown == toMarkdown) {
        return toMarkdown ? markedDraft : RichTextContent.parse(markedDraft).html();
      }
      return toMarkdown
          ? RichTextMarkdown.toMarkdown(markedDraft)
          : RichTextMarkdown.fromMarkdown(markedDraft);
    } catch (IllegalArgumentException _) {
      return null;
    }
  }

  private boolean switchWritingMode(boolean selectMarkdown) {
    if (selectMarkdown == (markdownDraft != null)) {
      return false;
    }
    if (selectMarkdown) {
      try {
        loadMarkdownDraft(getValue());
      } catch (IllegalArgumentException _) {
        setErrorMessage(messageProperties.getRichEditorMarkdownTooLong());
        setInvalid(true);
        writingModeTabs.setSelectedTab(formattedModeTab);
        return false;
      }
    } else {
      if (markdownSource.isInvalid()) {
        writingModeTabs.setSelectedTab(markdownModeTab);
        return false;
      }
      awaitingFormattedDraftSync = true;
      editor.setValue(markdownDraft.renderedHtml());
      markdownDraft = null;
    }
    editorSurface
        .getElement()
        .setAttribute("data-editor-mode", selectMarkdown ? "markdown" : "formatted");
    updateClearDraftButton();
    focus();
    return true;
  }

  private void loadMarkdownDraft(String html) {
    String markdown = RichTextMarkdown.toMarkdown(html);
    markdownDraft = new MarkdownDraft(markdown, html, html);
    markdownSource.setValue(markdown);
    markdownSource.setInvalid(false);
    updateClearDraftButton();
  }

  private void updateMarkdownDraft(String markdown) {
    try {
      String renderedHtml =
          markdownDraft.originalMarkdown().equals(markdown)
              ? markdownDraft.originalHtml()
              : RichTextMarkdown.fromMarkdown(markdown);
      markdownDraft =
          new MarkdownDraft(
              markdownDraft.originalMarkdown(), markdownDraft.originalHtml(), renderedHtml);
      markdownSource.setInvalid(false);
      updateValue();
    } catch (IllegalArgumentException _) {
      markdownSource.setInvalid(true);
    }
    updateClearDraftButton();
  }

  private void updateClearDraftButton() {
    boolean hasContent = markdownDraft == null ? !isEmpty() : !markdownSource.isEmpty();
    clearDraftButton.setVisible(hasContent && isEnabled() && !isReadOnly());
  }

  private void updateFormattedDraft(String html) {
    // HugeRTE kann beim Fokuswechsel die gerade gesetzte Tabelle anders serialisieren.
    boolean unchanged =
        awaitingFormattedDraftSync && RichTextMarkdown.hasSameEditorContent(getValue(), html);
    awaitingFormattedDraftSync = false;
    if (!unchanged) {
      updateValue();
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
          text_patterns_lookup: window.cosmosEditorInlineCodePatterns,
          init_instance_callback(editor) {
            window.cosmosConfigureEditorLinks(editor);
            window.cosmosConfigureEditorFullscreen(editor);
            window.cosmosConfigureEditorCode(editor);
            window.CosmosMessageImages.configureEditor(editor);
          } }
        """);
    editor.setWidthFull();
    editor.setHeight("auto");
    editor.configureMenubar(false);
    editor.configureStatusbar(true);
    editor.configure("elementpath", false);
    editor.configureResize(ResizeDirection.VERTICALLY);
    editor.configure("plugins", "lists", "link", "table", "cosmoseditortools");
    editor.configure("table_grid", true);
    // Kopfzeilen brauchen Kopfzellen, damit sie als Markdown-Tabelle darstellbar sind.
    editor.configure("table_header_type", "sectionCells");
    editor.configure("table_resize_bars", false);
    editor.configure("object_resizing", false);
    editor.configure(
        "table_toolbar",
        "tabledelete | tableinsertrowbefore tableinsertrowafter tabledeleterow | tableinsertcolbefore tableinsertcolafter tabledeletecol");
    editor.configure(
        "toolbar",
        "undo cosmosmarkdownundo redo cosmosmarkdownredo | blocks cosmosmarkdownblocks"
            + " | bold cosmosmarkdownbold italic cosmosmarkdownitalic underline"
            + " strikethrough cosmosmarkdownstrikethrough cosmosmonospace cosmosmarkdownmonospace"
            + " | removeformat cosmosmarkdownclear",
        "cosmosattachimage cosmosfullscreen cosmosformathelp | cosmosmoreformatting cosmosmarkdownmoreformatting");
    editor.configure("toolbar_mode", "floating");
    editor.configure("skin", "oxide-dark");
    editor.configure(
        "block_formats",
        "Paragraph=p;Heading 1=h1;Heading 2=h2;Heading 3=h3;Heading 4=h4;Heading 5=h5;Heading 6=h6");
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
    editor.setEditorHeight(DEFAULT_EDITOR_HEIGHT);
    editor.setValueChangeMode(ValueChangeMode.TIMEOUT);
    // Kleinster zulässiger Wert, damit eine direkt folgende Aktion den neuen Entwurf erhält.
    editor.setValueChangeTimeout(1);
    editor.setShortcutForwardingEnabled(true);
    editor.setReadOnly(isReadOnly() || !isEnabled());
    editor.setValue(getValue());
    editor.addValueChangeListener(event -> {
      if (event.isFromClient() && event.getSource() == editor && markdownDraft == null) {
        updateFormattedDraft(event.getValue());
      }
    });
    editorSurface.addComponentAtIndex(0, editor);
    Shortcuts.addShortcutListener(editor, this::clear, Key.ESCAPE).listenOn(editor);
    editorTexts = texts;
  }
}
