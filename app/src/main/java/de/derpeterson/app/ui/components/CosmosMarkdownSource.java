package de.derpeterson.app.ui.components;

import com.vaadin.flow.component.AbstractSinglePropertyField;
import com.vaadin.flow.component.Focusable;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.JsModule;

/** Markdown-Eingabefläche mit synchronisiertem Quelltext. */
@Tag("cosmos-markdown-source")
@JsModule("./cosmos-markdown-source.js")
final class CosmosMarkdownSource extends AbstractSinglePropertyField<CosmosMarkdownSource, String>
    implements Focusable<CosmosMarkdownSource> {
  CosmosMarkdownSource() {
    super("value", "", false);
    getElement().getClassList().add("cosmos-rich-editor-markdown");
  }

  void setTexts(String label, String prompt, String errorMessage) {
    getElement().setAttribute("aria-label", label);
    getElement().setAttribute("placeholder", prompt);
    getElement().setAttribute("data-error-message", errorMessage);
  }

  @Override
  public void setReadOnly(boolean readOnly) {
    super.setReadOnly(readOnly);
    getElement().setAttribute("readonly", readOnly);
  }

  void setInvalid(boolean invalid) {
    getElement().setAttribute("invalid", invalid);
  }

  boolean isInvalid() {
    return getElement().hasAttribute("invalid");
  }
}
