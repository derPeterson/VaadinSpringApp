package de.derpeterson.app.helper.ui;

import com.vaadin.flow.component.HtmlContainer;
import com.vaadin.flow.component.html.Span;
import java.util.regex.Pattern;

/** Stellt Sinnabschnitte eines Hinweises mit dem gemeinsamen kompakten Abstand dar. */
public final class CompactText {
  private static final String TEXT_SECTION_CLASS = "cosmos-text-section";
  // Ein oder mehrere Zeilenumbrüche trennen Sinnabschnitte im Textkatalog.
  private static final Pattern LINE_BREAKS = Pattern.compile("\\R+");

  private CompactText() {}

  public static void setText(HtmlContainer textContainer, String text) {
    String[] textParts = LINE_BREAKS.splitWithDelimiters(text, -1);
    if (textParts.length == 1) {
      textContainer.setText(text);
      return;
    }

    textContainer.setText("");
    textContainer.add(textSection(textParts[0]));
    for (int delimiterIndex = 1; delimiterIndex < textParts.length; delimiterIndex += 2) {
      // Der Umbruch bleibt im Text erhalten. Den sichtbaren Abstand bestimmt das Theme.
      textContainer.add(textSection(textParts[delimiterIndex] + textParts[delimiterIndex + 1]));
    }
  }

  private static Span textSection(String sectionText) {
    Span sectionSpan = new Span(sectionText);
    sectionSpan.addClassName(TEXT_SECTION_CLASS);
    return sectionSpan;
  }
}
