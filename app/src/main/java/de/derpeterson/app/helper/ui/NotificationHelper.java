package de.derpeterson.app.helper.ui;

import static de.derpeterson.app.ui.components.CosmosCssClasses.REFERENCE_PORTAL;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.Text;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.UnorderedList;
import com.vaadin.flow.component.icon.SvgIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.page.WindowSize;
import com.vaadin.flow.function.SerializableRunnable;
import com.vaadin.flow.signals.Signal;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.ui.components.AppIcon;
import de.derpeterson.app.ui.components.CosmosCssClasses;
import java.io.Serializable;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.StringUtils;

/**
 * Kurzlebige UI-Rückmeldungen (Toasts); gespeicherte Hinweise verwaltet UserNotificationService.
 */
@NoArgsConstructor
public class NotificationHelper implements Serializable {
  private static final int DESKTOP_NOTIFICATION_MIN_WIDTH = 768;

  private Span titleText = null;
  // Request-/Service-Supplier nicht mit einer passivierten UI serialisieren.
  private transient Supplier<String> titleSupplier = null;
  private Paragraph messageText = null;
  private transient Supplier<String> highlightedTextSupplier;
  private transient Supplier<String> messageSupplier = null;
  private transient Supplier<List<String>> detailsSupplier;
  private VerticalLayout textLayout = null;
  private Button closeButton;
  private Button actionButton;
  private transient Supplier<String> actionLabel;

  public enum NotificationType {
    NORMAL,
    ERROR,
    SUCCESS,
    WARNING
  }

  public static final Integer DEFAULT_NOTIFICATION_DURATION = 3000;

  private Notification currentNotification = new Notification();
  private NotificationType currentNotificationType;

  public static NotificationHelper getInstance() {
    UI currentUi = UI.getCurrent();
    if (currentUi == null) {
      throw new IllegalStateException("Notifications require a current UI");
    }
    // Meldungen gehören zum einzelnen Browserfenster, auch bei mehreren Tabs derselben Sitzung.
    // Kein globaler Helfer darf Hinweise anderer Benutzer schließen oder deren Texte verändern.
    NotificationHelper uiNotificationHelper =
        ComponentUtil.getData(currentUi, NotificationHelper.class);

    if (uiNotificationHelper == null) {
      uiNotificationHelper = new NotificationHelper();
      ComponentUtil.setData(currentUi, NotificationHelper.class, uiNotificationHelper);
    }

    return uiNotificationHelper;
  }

  public void showTextNotification(Supplier<String> messageSupplier) {
    showTextNotification(
        null, messageSupplier, DEFAULT_NOTIFICATION_DURATION, NotificationType.NORMAL);
  }

  public void showTextNotification(
      Supplier<String> messageSupplier, NotificationType notificationType) {
    showTextNotification(null, messageSupplier, DEFAULT_NOTIFICATION_DURATION, notificationType);
  }

  /**
   * Reiner Nachrichtentext ohne HTML-Auswertung, mit denselben Anzeige- und Sprachwechselregeln.
   */
  public void showTextNotification(
      Supplier<String> titleSupplier,
      Supplier<String> messageSupplier,
      NotificationType notificationType) {
    showTextNotification(
        titleSupplier, messageSupplier, DEFAULT_NOTIFICATION_DURATION, notificationType);
  }

  /** Gibt die konkrete Meldung zurück, damit der Aufrufer sie gezielt schließen kann. */
  public Notification showTextNotification(
      Supplier<String> titleSupplier,
      Supplier<String> messageSupplier,
      Integer displayDurationMillis,
      NotificationType notificationType) {
    openTextNotification(
        titleSupplier, messageSupplier, null, displayDurationMillis, notificationType, null);
    return currentNotification;
  }

  public void showSuccessWhenNoErrorIsOpen(Supplier<String> title, Supplier<String> message) {
    if (currentNotification.isOpened() && currentNotificationType == NotificationType.ERROR) {
      return;
    }
    showTextNotification(title, message, NotificationType.SUCCESS);
  }

  public void showTextNotificationWithDetails(
      Supplier<String> titleSupplier,
      Supplier<String> messageSupplier,
      Supplier<List<String>> detailsSupplier,
      Integer displayDurationMillis,
      NotificationType notificationType) {
    openTextNotification(
        titleSupplier,
        messageSupplier,
        detailsSupplier,
        displayDurationMillis,
        notificationType,
        null);
  }

  /** Eine dauerhaft sichtbare Meldung mit einer optionalen nächsten Aktion. */
  public void showErrorWithAction(
      Supplier<String> message, Supplier<String> label, SerializableRunnable action) {
    showErrorWithAction(message, label, null, action);
  }

  /** Mit Icon erscheint die Aktion als rahmenloser Cosmos-Textbutton. */
  public void showErrorWithAction(
      Supplier<String> message,
      Supplier<String> label,
      AppIcon textActionIcon,
      SerializableRunnable action) {
    showErrorWithAction(null, message, label, textActionIcon, action);
  }

  public Notification showErrorWithAction(
      Supplier<String> title,
      Supplier<String> message,
      Supplier<String> label,
      AppIcon textActionIcon,
      SerializableRunnable action) {
    // Dieselbe Textaktion kann einer anderen Datei oder einem anderen Entwurf gehören.
    if (textActionIcon == null
        && currentNotification.isOpened()
        && actionButton != null
        && messageSupplier != null
        && Objects.equals(messageSupplier.get(), message.get())) {
      return currentNotification;
    }
    showTextNotification(title, message, 0, NotificationType.ERROR);
    actionLabel = label;
    actionButton = new Button(label.get(), _ -> action.run());
    actionButton.addClassName("cosmos-toast-action");
    if (textActionIcon == null) {
      actionButton.addThemeVariants(ButtonVariant.SMALL);
    } else {
      actionButton.addThemeVariants(ButtonVariant.TERTIARY);
      actionButton.addClassName(CosmosCssClasses.INLINE_BUTTON);
      SvgIcon actionSvgIcon = textActionIcon.create();
      actionSvgIcon.addClassName(CosmosCssClasses.TEXT_PRIMARY);
      actionButton.setIcon(actionSvgIcon);
    }
    textLayout.add(actionButton);
    return currentNotification;
  }

  /** Hebt das erste genaue Vorkommen des gelieferten Texts hervor; wertet kein HTML aus. */
  public void showHighlightedTextNotification(
      Supplier<String> titleSupplier,
      Supplier<String> messageSupplier,
      Supplier<String> highlightedTextSupplier,
      Integer displayDurationMillis,
      NotificationType notificationType) {
    openTextNotification(
        titleSupplier,
        messageSupplier,
        null,
        displayDurationMillis,
        notificationType,
        highlightedTextSupplier);
  }

  private void openTextNotification(
      Supplier<String> titleSupplier,
      Supplier<String> messageSupplier,
      Supplier<List<String>> detailsSupplier,
      Integer displayDurationMillis,
      NotificationType notificationType,
      Supplier<String> highlightedTextSupplier) {
    closeAndClearAllNotifications();

    this.highlightedTextSupplier = highlightedTextSupplier;
    this.titleSupplier = () -> resolveTitle(titleSupplier, notificationType);
    this.messageSupplier = messageSupplier;
    this.detailsSupplier = detailsSupplier;
    currentNotificationType = notificationType;

    String notificationTitle = this.titleSupplier.get();

    String notificationMessage = null;
    if (messageSupplier != null) {
      notificationMessage = messageSupplier.get();
    }

    if (containsClass(UI.getCurrent(), "cosmos-theme")) {
      currentNotification.getElement().getThemeList().add("cosmos");
    }
    boolean usesReferenceTheme = containsClass(UI.getCurrent(), REFERENCE_PORTAL);
    if (usesReferenceTheme) {
      currentNotification.getElement().getThemeList().add("cosmos-reference");
      currentNotification
          .getElement()
          .getThemeList()
          .add("cosmos-reference-" + notificationType.name().toLowerCase(Locale.ROOT));
    }
    configureResponsivePosition(currentNotification);
    currentNotification.setDuration(displayDurationMillis);

    buildNotificationContent(
        notificationTitle, notificationMessage, notificationType, usesReferenceTheme);
    currentNotification.open();
  }

  private static String resolveTitle(
      Supplier<String> titleSupplier, NotificationType notificationType) {
    String title = titleSupplier == null ? null : titleSupplier.get();
    if (StringUtils.isNotBlank(title)) {
      return title;
    }

    MessageProperties texts = new MessageProperties(new CustomI18NProvider());
    return switch (notificationType) {
      case ERROR -> texts.getBaseFailedTitle();
      case SUCCESS -> texts.getBaseSuccessTitle();
      case WARNING -> texts.getBaseWarningTitle();
      case NORMAL -> texts.getBaseInfoTitle();
    };
  }

  private void configureResponsivePosition(Notification notification) {
    Signal<WindowSize> windowSizeSignal = UI.getCurrent().getPage().windowSizeSignal();
    updateNotificationPosition(notification, windowSizeSignal.peek().width());
    // Der native Effekt folgt der Lebensdauer genau dieser Meldung und ihres Browserfensters.
    Signal.effect(
        notification,
        () -> updateNotificationPosition(notification, windowSizeSignal.get().width()));
  }

  private void updateNotificationPosition(Notification notification, int viewportWidth) {
    if (viewportWidth >= DESKTOP_NOTIFICATION_MIN_WIDTH) {
      notification.setPosition(Notification.Position.TOP_END);
      notification.addThemeName("cosmos-notification-top");
    } else {
      notification.setPosition(Notification.Position.BOTTOM_CENTER);
      notification.removeThemeName("cosmos-notification-top");
    }
  }

  private void buildNotificationContent(
      String notificationTitle,
      String notificationMessage,
      NotificationType notificationType,
      boolean usesReferenceTheme) {
    titleText = new Span(notificationTitle);
    titleText.addClassName("cosmos-toast-title");

    HorizontalLayout notificationContentLayout = new HorizontalLayout();
    notificationContentLayout.setAlignItems(FlexComponent.Alignment.CENTER);
    notificationContentLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
    notificationContentLayout.setWidthFull();
    notificationContentLayout.setSpacing(false);
    notificationContentLayout.addClassName("cosmos-toast-content");

    addStatusIcon(notificationContentLayout, notificationType, usesReferenceTheme);

    this.textLayout = new VerticalLayout();
    textLayout.addClassName("cosmos-toast-text");
    textLayout.setSpacing(false);
    textLayout.setWidth(null);

    createTextLayoutContent(notificationMessage);

    notificationContentLayout.add(textLayout);

    currentNotification.add(notificationContentLayout);
    closeButton = createNotificationCloseButton(currentNotification);
    closeButton.setAriaLabel(localizedCloseLabel());
    if (usesReferenceTheme) {
      closeButton.setIcon(AppIcon.CLOSE_CIRCLE.create());
    }
    currentNotification.add(closeButton);
  }

  private void addStatusIcon(
      HorizontalLayout notificationContentLayout,
      NotificationType notificationType,
      boolean usesReferenceTheme) {
    SvgIcon statusSvgIcon = null;
    if (notificationType == NotificationType.ERROR) {
      statusSvgIcon = AppIcon.ERROR.create();
      statusSvgIcon.addClassName(CosmosCssClasses.TEXT_ERROR);
      if (titleText != null) {
        titleText.addClassName(CosmosCssClasses.TEXT_ERROR);
      }
    } else if (notificationType == NotificationType.SUCCESS) {
      statusSvgIcon = AppIcon.CHECK_CIRCLE.create();
      statusSvgIcon.addClassName(CosmosCssClasses.TEXT_SUCCESS);
      if (titleText != null) {
        titleText.addClassName(CosmosCssClasses.TEXT_SUCCESS);
      }
    } else if (notificationType == NotificationType.WARNING) {
      statusSvgIcon = AppIcon.WARNING_TRIANGLE.create();
      statusSvgIcon.addClassName(CosmosCssClasses.TEXT_WARNING);
      if (titleText != null) {
        titleText.addClassName(CosmosCssClasses.TEXT_WARNING);
      }
    }

    if (statusSvgIcon != null) {
      statusSvgIcon.addClassName("cosmos-notification-icon");
    }

    if (usesReferenceTheme) {
      AppIcon statusAppIcon =
          switch (notificationType) {
            case ERROR -> AppIcon.ERROR;
            case SUCCESS -> AppIcon.CHECK_CIRCLE;
            case WARNING -> AppIcon.WARNING_TRIANGLE;
            case NORMAL -> AppIcon.INFO_CIRCLE;
          };
      SvgIcon referenceStatusSvgIcon = statusAppIcon.create();
      referenceStatusSvgIcon.addClassName("cosmos-notification-icon");
      notificationContentLayout.add(referenceStatusSvgIcon);
    } else if (statusSvgIcon != null) {
      notificationContentLayout.add(statusSvgIcon);
    }
  }

  /** Auch verschachtelte Seitenrahmen bestimmen die Palette der ausgelagerten Meldung. */
  private static boolean containsClass(Component rootComponent, String className) {
    return rootComponent != null
        && (rootComponent.getElement().getClassList().contains(className)
            || rootComponent
                .getChildren()
                .anyMatch(childComponent -> containsClass(childComponent, className)));
  }

  private static String localizedCloseLabel() {
    return new MessageProperties(new CustomI18NProvider()).getNotificationsClose();
  }

  private static Button createNotificationCloseButton(Notification targetNotification) {
    Button closeButton =
        new Button(AppIcon.CLOSE_CIRCLE.create(), clickEvent -> targetNotification.close());
    closeButton.addThemeVariants(ButtonVariant.TERTIARY);
    closeButton.addClassNames(
        "cosmos-overlay-close", CosmosCssClasses.INLINE_BUTTON, CosmosCssClasses.TEXT_PRIMARY);

    return closeButton;
  }

  private void createTextLayoutContent(String notificationMessage) {
    textLayout.removeAll();
    if (titleText != null) {
      textLayout.add(titleText);
    }
    messageText = null;
    if (StringUtils.isNotBlank(notificationMessage)) {
      messageText = createMessageParagraph(notificationMessage);
      messageText.addClassName("cosmos-notification-message");
      messageText.getStyle().set("max-width", "520px");
      textLayout.add(messageText);
    }

    if (detailsSupplier != null) {
      UnorderedList detailsList = new UnorderedList();
      detailsList.addClassNames("cosmos-notification-message", "cosmos-notification-details");
      detailsSupplier.get().forEach(detailText -> detailsList.add(new ListItem(detailText)));
      textLayout.add(detailsList);
    }
    if (actionButton != null) {
      textLayout.add(actionButton);
    }
  }

  private Paragraph createMessageParagraph(String notificationMessage) {
    String highlightedText = highlightedTextSupplier == null ? null : highlightedTextSupplier.get();
    int highlightStartIndex =
        highlightedText == null || highlightedText.isEmpty()
            ? -1
            : notificationMessage.indexOf(highlightedText);
    if (highlightedText == null || highlightStartIndex < 0) {
      Paragraph notificationMessageParagraph = new Paragraph();
      CompactText.setText(notificationMessageParagraph, notificationMessage);
      return notificationMessageParagraph;
    }

    Span highlightedSpan = new Span(highlightedText);
    highlightedSpan.addClassNames(CosmosCssClasses.TEXT_PRIMARY, "cosmos-toast-highlight");
    return new Paragraph(
        new Text(notificationMessage.substring(0, highlightStartIndex)),
        highlightedSpan,
        new Text(notificationMessage.substring(highlightStartIndex + highlightedText.length())));
  }

  public void closeAndClearAllNotifications() {
    if (currentNotification.isOpened()) {
      currentNotification.close();
    }

    this.titleText = null;
    this.titleSupplier = null;
    this.messageText = null;
    this.messageSupplier = null;
    this.highlightedTextSupplier = null;
    this.detailsSupplier = null;
    this.closeButton = null;
    this.actionButton = null;
    this.actionLabel = null;

    currentNotification = new Notification();
    currentNotificationType = null;
  }

  public void updateText() {
    if (actionButton != null && actionLabel != null) {
      actionButton.setText(actionLabel.get());
    }
    if (closeButton != null) {
      closeButton.setAriaLabel(localizedCloseLabel());
    }

    if (titleText != null && titleSupplier != null) {
      titleText.setText(titleSupplier.get());
    }
    if (messageSupplier != null || detailsSupplier != null) {
      createTextLayoutContent(messageSupplier == null ? null : messageSupplier.get());
    }
  }
}
