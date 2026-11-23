package de.derpeterson.browsertests.pages;

import com.microsoft.playwright.Locator;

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
}
