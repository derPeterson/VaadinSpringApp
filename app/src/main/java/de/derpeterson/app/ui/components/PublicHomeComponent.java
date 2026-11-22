package de.derpeterson.app.ui.components;

import static de.derpeterson.app.ui.components.CosmosCssClasses.PANEL_ICON;

import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.UnorderedList;
import de.derpeterson.app.events.LanguageChangeEvent;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.views.LoginView;
import de.derpeterson.app.views.RegistrationView;

/** Öffentlicher Einstieg mit den wichtigsten Funktionen des Benutzerportals. */
public class PublicHomeComponent extends Div {
  public PublicHomeComponent(MessageProperties messageProperties) {
    addClassNames("portal-home-page", "portal-home-card", "public-home");

    Span welcomeKickerSpan = new Span();
    welcomeKickerSpan.addClassName("portal-home-kicker");
    H2 welcomeHeading = new H2();
    Span welcomeTextSpan = new Span();
    Span headlineDotSpan = new Span(".");
    headlineDotSpan.addClassName("portal-home-dot");
    welcomeHeading.add(welcomeTextSpan, headlineDotSpan);
    Paragraph publicHomeDescriptionParagraph = new Paragraph();
    publicHomeDescriptionParagraph.addClassName("portal-home-description");

    Button loginButton =
        new Button(
            "", AppIcon.SIGN_IN.create(), event -> UI.getCurrent().navigate(LoginView.class));

    Button registerButton =
        new Button(
            "",
            AppIcon.USER_PLUS.create(),
            event -> UI.getCurrent().navigate(RegistrationView.class));
    registerButton.addThemeVariants(ButtonVariant.PRIMARY);

    Div authenticationActionsDiv = new Div(registerButton, loginButton);
    authenticationActionsDiv.addClassName("portal-home-actions");
    Div welcomeContentDiv =
        new Div(
            welcomeKickerSpan,
            welcomeHeading,
            publicHomeDescriptionParagraph,
            authenticationActionsDiv);
    welcomeContentDiv.addClassName("portal-home-copy");

    Image planetImage = new Image("icons/portal-home-public.svg", "");
    planetImage.addClassName("portal-home-planet");
    Div planetArtDiv = new Div(planetImage);
    planetArtDiv.addClassName("portal-home-art");
    Div welcomeLayoutDiv = new Div(welcomeContentDiv, planetArtDiv);
    welcomeLayoutDiv.addClassName("portal-home-layout");

    H3 securityHeading = new H3();
    Paragraph securityDescription = new Paragraph();
    H3 notificationsHeading = new H3();
    Paragraph notificationsDescription = new Paragraph();
    H3 supportHeading = new H3();
    Paragraph supportDescription = new Paragraph();
    UnorderedList featuresList =
        new UnorderedList(
            createFeatureItem(AppIcon.LOCK, securityHeading, securityDescription),
            createFeatureItem(AppIcon.BELL, notificationsHeading, notificationsDescription),
            createFeatureItem(AppIcon.LOCK_QUESTION, supportHeading, supportDescription));
    featuresList.addClassName("public-home-features");
    featuresList.getElement().setAttribute("role", "list");

    add(welcomeLayoutDiv, featuresList);

    Runnable refreshHomeTextsAction =
        () -> {
          welcomeKickerSpan.setText(messageProperties.getPublicHomeKicker());
          welcomeTextSpan.setText(messageProperties.getPublicHomeHeadline());
          publicHomeDescriptionParagraph.setText(messageProperties.getPublicHomeDescription());
          loginButton.setText(messageProperties.getBaseLoginButton());
          registerButton.setText(messageProperties.getPublicHomeRegistrationAction());
          securityHeading.setText(messageProperties.getPublicHomeSecurityTitle());
          securityDescription.setText(messageProperties.getPublicHomeSecurityDescription());
          notificationsHeading.setText(messageProperties.getPublicHomeNotificationsTitle());
          notificationsDescription.setText(
              messageProperties.getPublicHomeNotificationsDescription());
          supportHeading.setText(messageProperties.getPublicHomeSupportTitle());
          supportDescription.setText(messageProperties.getPublicHomeSupportDescription());
        };

    refreshHomeTextsAction.run();
    ComponentUtil.addListener(
        UI.getCurrent(), LanguageChangeEvent.class, event -> refreshHomeTextsAction.run());
  }

  private static ListItem createFeatureItem(AppIcon appIcon, H3 heading, Paragraph description) {
    Div featureIconDiv = new Div(appIcon.create());
    featureIconDiv.addClassName(PANEL_ICON);
    featureIconDiv.getElement().setAttribute("aria-hidden", "true");
    Div featureTextDiv = new Div(heading, description);
    return new ListItem(featureIconDiv, featureTextDiv);
  }
}
