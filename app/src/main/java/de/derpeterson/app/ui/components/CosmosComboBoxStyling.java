package de.derpeterson.app.ui.components;

import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.SvgIcon;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.function.SerializableFunction;

/** Gemeinsame native Auswahllisten; Werte, Tastatur und Filterung bleiben bei Vaadin. */
public final class CosmosComboBoxStyling {
  private CosmosComboBoxStyling() {}

  public static void styleCompactMultiSelect(MultiSelectComboBox<?> selectionComboBox) {
    selectionComboBox.addClassName("cosmos-compact-multi-select");
    selectionComboBox.setClearButtonVisible(true);
    // Vaadin lässt bei einer noch laufenden Abfrage den Suchtext beim Schließen stehen.
    selectionComboBox
        .getElement()
        .executeJs(
            """
            const resetSearch = () => {
              const searchInput = this.querySelector('input[slot="input"]');
              if (searchInput) {
                searchInput.value = '';
              }
              this.filter = '';
            };
            this.addEventListener('opened-changed', event => {
              if (!event.detail.value) {
                resetSearch();
              }
            });
            this.addEventListener('selected-items-changed', event => {
              if (event.detail.value.length === 0) {
                resetSearch();
              }
            });
            """);
  }

  public static <T> void styleChoice(
      ComboBox<T> choiceComboBox,
      SerializableFunction<T, String> itemLabelFunction,
      boolean compactOptions) {
    choiceComboBox.addClassName("cosmos-reference-choice");
    choiceComboBox.setClassNameGenerator(choiceValue ->
        compactOptions
            ? "cosmos-reference-option portal-pagination-option"
            : "cosmos-reference-option");
    choiceComboBox.setRenderer(
        new ComponentRenderer<>(choiceValue -> {
          Div optionRowLayout = new Div();
          optionRowLayout.addClassName("cosmos-reference-option-row");
          Span choiceTextLabel = new Span(itemLabelFunction.apply(choiceValue));
          SvgIcon selectedCheckIcon = AppIcon.CHECK.create();
          selectedCheckIcon.addClassName("cosmos-reference-option-check");
          optionRowLayout.add(choiceTextLabel, selectedCheckIcon);
          return optionRowLayout;
        }));
  }
}
