package de.derpeterson.app.ui.components;

import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import de.derpeterson.app.config.AppRouteConstants;
import de.derpeterson.app.helper.text.RichTextContent;

/** Textanzeige für vom Server geprüfte Formatierungen. */
@StyleSheet("custom-theme/cosmos-rich-text-content.css")
public final class CosmosFormattedText extends Div {
  public CosmosFormattedText(String plainText, String html, boolean canOpenAdministration) {
    if (html == null) {
      setText(plainText);
      return;
    }
    RichTextContent content = RichTextContent.parse(html);
    String displayHtml =
        content.htmlForDisplay(number ->
            canOpenAdministration
                ? "/" + AppRouteConstants.ADMIN_ROUTE + "?section=support&ticket=" + number
                : null);
    if (!displayHtml.contains("<")) {
      setText(content.text());
      return;
    }
    add(new Html("<div class=\"cosmos-formatted-text\">" + displayHtml + "</div>"));
  }
}
