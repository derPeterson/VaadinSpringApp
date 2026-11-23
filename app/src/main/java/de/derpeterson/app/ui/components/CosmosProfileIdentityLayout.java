package de.derpeterson.app.ui.components;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasComponents;
import com.vaadin.flow.component.HasStyle;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;

/** Ordnet die vorhandenen Kontodaten platzabhängig neben oder unter dem Avatar an. */
@Tag("cosmos-profile-identity")
@JsModule("./cosmos-profile-identity.js")
public final class CosmosProfileIdentityLayout extends Component
    implements HasComponents, HasStyle {
  public CosmosProfileIdentityLayout(
      OverlayUserIcon avatar, Span nameSpan, Span emailSpan, Div badgesDiv) {
    nameSpan.addClassName("cosmos-profile-identity-line");
    emailSpan.addClassName("cosmos-profile-identity-line");
    badgesDiv.addClassName("cosmos-profile-identity-badges");
    Div identityCopyDiv = new Div(nameSpan, emailSpan, badgesDiv);
    identityCopyDiv.addClassName("cosmos-profile-identity-copy");
    add(avatar, identityCopyDiv);
  }
}
