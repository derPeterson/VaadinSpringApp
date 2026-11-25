package de.derpeterson.browsertests.pages;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import de.derpeterson.browsertests.i18n.UiTexts;

/** Locator für die sichtbare Eingabefläche des eingebetteten Editors. */
public final class RichEditorInput {
  private RichEditorInput() {}

  public static Locator body(Locator field) {
    Locator editor = field.locator("vaadin-huge-rte");
    // Das iframe ist bereits vor Abschluss der asynchronen Editor-Initialisierung sichtbar.
    editor
        .page()
        .waitForCondition(() ->
            Boolean.TRUE.equals(editor.evaluate("node => node.editor?.initialized === true")));
    return field.locator("iframe.tox-edit-area__iframe").contentFrame().locator("body");
  }

  public static Locator toolbar(Locator field, String command) {
    return field.locator(".tox-toolbar [data-mce-name='" + command + "']");
  }

  public static Locator markdown(Locator field) {
    return field.locator("cosmos-markdown-source").getByRole(AriaRole.TEXTBOX);
  }

  public static String markdownValue(Locator field) {
    return (String) field.locator("cosmos-markdown-source").evaluate("source => source.value");
  }

  public static void selectMode(Locator field, boolean markdown) {
    UiTexts texts = UiTexts.selected();
    String label =
        markdown ? texts.getRichEditorMarkdownMode() : texts.getRichEditorFormattedMode();
    field
        .locator(".cosmos-rich-editor-mode")
        .getByRole(AriaRole.TAB, new Locator.GetByRoleOptions().setName(label).setExact(true))
        .click();
    assertThat(field.locator(".cosmos-rich-editor-control"))
        .hasAttribute("data-editor-mode", markdown ? "markdown" : "formatted");
  }

  public static Locator menuItem(Page page, String english, String german) {
    return page.locator(".tox-menu:visible")
        .getByText(
            UiTexts.selected().language().equals("de") ? german : english,
            new Locator.GetByTextOptions().setExact(true));
  }

  public static Locator tableGridCell(Locator field, int columns, int rows) {
    // HugeRTE stellt die Zellen des Einfügerasters zeilenweise mit zehn Spalten bereit.
    return field
        .page()
        .locator(".tox-insert-table-picker:visible [role='button']")
        .nth((rows - 1) * 10 + columns - 1);
  }
}
