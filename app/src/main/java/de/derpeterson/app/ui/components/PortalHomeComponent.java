package de.derpeterson.app.ui.components;

import static de.derpeterson.app.ui.components.CosmosCssClasses.PANEL_ICON;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.card.Card;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.views.AccountView;
import de.derpeterson.app.views.UserNotificationsView;
import de.derpeterson.app.views.WhatsNewView;

/** Persönlicher Einstieg zu Mitteilungen, Konto und Release-Notizen. */
public class PortalHomeComponent extends Div {
  private final MessageProperties messageProperties;
  private final Span welcomeEyebrowSpan = new Span();
  private final H2 welcomeTitleHeading = new H2();
  private final Span welcomeTextSpan = new Span();
  private final Paragraph portalDescriptionParagraph = new Paragraph();
  private final H2 newsTitleHeading = new H2();
  private final Paragraph newsDescriptionParagraph = new Paragraph();
  private final Badge unreadNotificationCountBadge = new Badge();
  private final Button openNotificationsButton = new Button();
  private final Button openAccountButton = new Button();
  private final Button openNewsButton =
      new Button(
          "", AppIcon.OPEN_SECTION.create(), _ -> UI.getCurrent().navigate(WhatsNewView.class));

  public PortalHomeComponent(MessageProperties messageProperties) {
    this.messageProperties = messageProperties;
    addClassNames("portal-home-page", "portal-home-content");
    welcomeEyebrowSpan.addClassName("portal-home-kicker");

    Span welcomeDotSpan = new Span(".");
    welcomeDotSpan.addClassName("portal-home-dot");
    welcomeTitleHeading.add(welcomeTextSpan, welcomeDotSpan);
    portalDescriptionParagraph.addClassName("portal-home-description");
    openNotificationsButton.setPrefixComponent(AppIcon.BELL.create());
    openNotificationsButton.setId("portal-home-notifications");
    openNotificationsButton.addThemeVariants(ButtonVariant.PRIMARY);
    openNotificationsButton.addClickListener(
        event -> UI.getCurrent().navigate(UserNotificationsView.class));
    unreadNotificationCountBadge.addClassName("portal-home-unread");
    unreadNotificationCountBadge.setVisible(false);
    openNotificationsButton.setSuffixComponent(unreadNotificationCountBadge);
    openAccountButton.setPrefixComponent(AppIcon.USER.create());
    openAccountButton.setId("portal-home-account");
    openAccountButton.addClickListener(event -> UI.getCurrent().navigate(AccountView.class));
    openNotificationsButton.addClassName("portal-button");
    openAccountButton.addClassName("portal-button");

    Div portalActionsDiv = new Div(openNotificationsButton, openAccountButton);
    portalActionsDiv.addClassName("portal-home-actions");

    Div welcomeContentDiv =
        new Div(
            welcomeEyebrowSpan, welcomeTitleHeading, portalDescriptionParagraph, portalActionsDiv);
    welcomeContentDiv.addClassName("portal-home-copy");

    Image planetImage = new Image("icons/portal-home.svg", "");
    planetImage.addClassName("portal-home-planet");
    planetImage.getElement().setAttribute("aria-hidden", "true");
    Div planetArtDiv = new Div(planetImage);
    planetArtDiv.addClassName("portal-home-art");
    Div welcomeLayoutDiv = new Div(welcomeContentDiv, planetArtDiv);
    welcomeLayoutDiv.addClassName("portal-home-layout");

    Div welcomeCardDiv = new Div(welcomeLayoutDiv);
    welcomeCardDiv.addClassName("portal-home-card");

    add(welcomeCardDiv, buildNewsCard());
    refreshTexts();
  }

  private Card buildNewsCard() {
    Div newsIconDiv = new Div(AppIcon.BULB.create());
    newsIconDiv.addClassName(PANEL_ICON);
    newsIconDiv.getElement().setAttribute("aria-hidden", "true");

    Div newsCopyDiv = new Div(newsTitleHeading, newsDescriptionParagraph);
    Div newsContentDiv = new Div(newsIconDiv, newsCopyDiv, openNewsButton);
    newsContentDiv.addClassName("portal-home-news-content");
    Card newsCard = new Card();
    newsCard.addClassName("portal-home-news-card");
    newsCard.add(newsContentDiv);
    return newsCard;
  }

  public void updateUnreadCount(long unreadCount) {
    unreadNotificationCountBadge.setVisible(unreadCount > 0);
    unreadNotificationCountBadge.setText(
        unreadCount > 99 ? "99+" : Long.toString(Math.max(0, unreadCount)));
  }

  public void refreshTexts() {
    welcomeEyebrowSpan.setText(messageProperties.getPortalHomeKicker());
    welcomeTextSpan.setText(messageProperties.getPortalHomeWelcome());
    portalDescriptionParagraph.setText(messageProperties.getPortalHomeDescription());
    String newsTitleText = messageProperties.getPortalNewsTitle();
    String openButtonText = messageProperties.getBaseOpenButton();
    newsTitleHeading.setText(newsTitleText);
    newsDescriptionParagraph.setText(messageProperties.getPortalHomeNewsDescription());
    openNewsButton.setText(openButtonText);
    openNewsButton.setAriaLabel(openButtonText + ": " + newsTitleText);
    openNotificationsButton.setText(messageProperties.getNotificationsTitle());
    openAccountButton.setText(messageProperties.getBaseManageAccountButton());
  }
}
