package de.derpeterson.app.views.admin;

import static de.derpeterson.app.helper.logging.LogSafety.safeFailure;
import static de.derpeterson.app.ui.components.CosmosCssClasses.PANEL_CARD;
import static de.derpeterson.app.ui.components.CosmosCssClasses.PANEL_DESCRIPTION;
import static de.derpeterson.app.ui.components.CosmosCssClasses.PANEL_HEADER;
import static de.derpeterson.app.ui.components.CosmosCssClasses.PANEL_HEADING;
import static de.derpeterson.app.ui.components.CosmosCssClasses.PANEL_ICON;
import static de.derpeterson.app.ui.components.CosmosCssClasses.PANEL_TITLE;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.UnorderedList;
import com.vaadin.flow.component.icon.SvgIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.shared.Tooltip;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.shared.Registration;
import de.derpeterson.app.helper.ui.NotificationHelper;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.model.enums.AppRoute;
import de.derpeterson.app.security.MaintenanceService;
import de.derpeterson.app.security.MaintenanceService.State;
import de.derpeterson.app.service.EmailService;
import de.derpeterson.app.service.SmtpHealthService;
import de.derpeterson.app.service.SmtpHealthService.Status;
import de.derpeterson.app.ui.components.AdminSidePanelDialog;
import de.derpeterson.app.ui.components.AppIcon;
import de.derpeterson.app.ui.components.ConfigInfoButton;
import de.derpeterson.app.ui.components.CosmosBreadcrumbsComponent.ParentPath;
import de.derpeterson.app.ui.components.CosmosCardComponent;
import de.derpeterson.app.ui.components.CosmosCssClasses;
import de.derpeterson.app.ui.components.CosmosSectionHeaderComponent;
import de.derpeterson.app.ui.components.FieldHelpRowLayout;
import de.derpeterson.app.validation.UserInputRules;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.security.core.userdetails.UserDetails;

@Slf4j
public class AdminMailTestSection extends VerticalLayout {
  private static final String ARIA_HIDDEN = "aria-hidden";
  private static final String ARIA_LABEL = "aria-label";

  private record FieldHelp(
      Supplier<String> title, Supplier<String> description, Supplier<String> rule) {}

  private final transient MessageProperties messageProperties;
  private final transient EmailService emailService;
  private final transient MaintenanceService maintenanceService;
  private final transient SmtpHealthService smtpHealthService;
  private final VerticalLayout mailCardContentLayout;
  private final Badge deliveryStatusBadge = new Badge();
  private final Tooltip deliveryTooltip = Tooltip.forComponent(deliveryStatusBadge);
  private transient Registration maintenancePollRegistration;
  private int previousPollInterval;
  private int installedPollInterval;

  private final Span mailTestTitleSpan;
  private final H2 mailCardTitleH2;
  private final Span mailCardDescriptionSpan;
  private final Span mailSendHintSpan;
  private final Span mailBodyHintSpan = new Span();
  private final Span mailTestDescriptionSpan;
  private final EmailField testRecipientField;
  private final TextField testSubjectField;
  private final TextArea testBodyField;
  private final Button sendTestMailButton;
  private final Anchor smtpLink =
      new Anchor(AppRoute.ADMIN.getRoute() + "?section=configuration&group=smtp", "");
  private final Span smtpLinkCaptionSpan = new Span();
  private final ConfigInfoButton recipientInfoButton;
  private final ConfigInfoButton subjectInfoButton;
  private final ConfigInfoButton bodyInfoButton;
  private final AdminSidePanelDialog mailFieldHelpPanel;
  private final Button closeHelpButton = new Button(AppIcon.CLOSE.create());
  private transient FieldHelp selectedMailFieldHelp;

  public AdminMailTestSection(
      MessageProperties messageProperties,
      EmailService emailService,
      MaintenanceService maintenanceService,
      SmtpHealthService smtpHealthService,
      UserDetails authenticatedUser) {
    this.messageProperties = messageProperties;
    this.emailService = emailService;
    this.maintenanceService = maintenanceService;
    this.smtpHealthService = smtpHealthService;

    setPadding(false);
    setSpacing(false);
    setWidthFull();
    setAlignItems(FlexComponent.Alignment.CENTER);
    addClassNames("cosmos-admin-section", "cosmos-admin-section--mail");

    mailTestTitleSpan = new Span();
    mailCardTitleH2 = new H2();
    mailCardTitleH2.addClassName(PANEL_TITLE);
    mailCardDescriptionSpan = new Span();
    mailCardDescriptionSpan.addClassName(PANEL_DESCRIPTION);
    deliveryStatusBadge.addClassNames("cosmos-panel-meta", "cosmos-mail-delivery");
    deliveryStatusBadge.setAriaRole("status");
    deliveryStatusBadge.getElement().setAttribute("tabindex", "0");
    mailSendHintSpan = new Span();

    mailTestDescriptionSpan = new Span();
    mailTestDescriptionSpan.addClassNames(CosmosCssClasses.TEXT_SECONDARY);

    testRecipientField = new EmailField();
    testRecipientField.setManualValidation(true);
    testRecipientField.setValueChangeMode(ValueChangeMode.EAGER);
    testRecipientField.addValueChangeListener(_ -> testRecipientField.setInvalid(false));
    testRecipientField.setPattern(UserInputRules.EMAIL_REGEX);
    testRecipientField.setClearButtonVisible(true);
    testRecipientField.setWidthFull();
    testRecipientField.setRequiredIndicatorVisible(true);

    if (authenticatedUser != null) {
      testRecipientField.setValue(authenticatedUser.getUsername());
    }

    testSubjectField = new TextField();
    testSubjectField.setManualValidation(true);
    testSubjectField.setValueChangeMode(ValueChangeMode.EAGER);
    testSubjectField.addValueChangeListener(_ -> testSubjectField.setInvalid(false));
    testSubjectField.setClearButtonVisible(true);
    testSubjectField.setWidthFull();
    testSubjectField.setRequiredIndicatorVisible(true);

    testBodyField = new TextArea();
    testBodyField.setManualValidation(true);
    testBodyField.setValueChangeMode(ValueChangeMode.EAGER);
    testBodyField.addValueChangeListener(_ -> testBodyField.setInvalid(false));
    testBodyField.setClearButtonVisible(true);
    testBodyField.setWidthFull();
    testBodyField.setRequiredIndicatorVisible(true);
    testBodyField.addClassName("cosmos-mail-body-field");
    testSubjectField.setValue(messageProperties.getAdminMailDefaultSubject());
    testBodyField.setValue(messageProperties.getAdminMailDefaultBody());

    mailFieldHelpPanel = new AdminSidePanelDialog(messageProperties, AppIcon.INFO_CIRCLE);
    mailFieldHelpPanel.addClassName("admin-config-help");
    mailFieldHelpPanel.setId("admin-mail-field-help");
    closeHelpButton.setWidthFull();
    closeHelpButton.addClickListener(_ -> mailFieldHelpPanel.close());
    mailFieldHelpPanel.getFooter().add(closeHelpButton);

    recipientInfoButton =
        buildMailFieldInfoButton(
            new FieldHelp(
                messageProperties::getAdminMailRecipient,
                messageProperties::getAdminMailRecipientHint,
                messageProperties::getAdminMailValidationRecipient));
    subjectInfoButton =
        buildMailFieldInfoButton(
            new FieldHelp(
                messageProperties::getAdminMailSubject,
                messageProperties::getAdminMailSubjectHint,
                messageProperties::getAdminMailValidationSubject));
    bodyInfoButton =
        buildMailFieldInfoButton(
            new FieldHelp(
                messageProperties::getAdminMailBody,
                messageProperties::getAdminMailBodyHint,
                messageProperties::getAdminMailValidationBody));

    sendTestMailButton = new Button();
    sendTestMailButton.setPrefixComponent(AppIcon.PAPERPLANE.create());
    sendTestMailButton.addThemeVariants(ButtonVariant.PRIMARY);
    sendTestMailButton.addClickListener(_ -> sendTestMail());

    // Enter im Nachrichtentext bleibt ein Zeilenumbruch. Navigation und Info-Buttons
    // dürfen ebenfalls keinen Versand auslösen.
    sendTestMailButton
        .addClickShortcut(Key.ENTER)
        .listenOn(testRecipientField, testSubjectField)
        .resetFocusOnActiveElement();

    mailCardContentLayout = buildMailCardContentLayout();
    CosmosCardComponent mailCard = new CosmosCardComponent(mailCardContentLayout);
    mailCard.addClassNames("cosmos-admin-form-card", PANEL_CARD, "cosmos-mail-card");
    add(
        new CosmosSectionHeaderComponent(
            messageProperties,
            ParentPath.ADMINISTRATION,
            mailTestTitleSpan,
            mailTestDescriptionSpan),
        mailCard,
        mailFieldHelpPanel);

    refreshDeliveryState();
    addAttachListener(
        mailSectionAttachEvent -> startMaintenancePolling(mailSectionAttachEvent.getUI()));
    addDetachListener(
        mailSectionDetachEvent -> stopMaintenancePolling(mailSectionDetachEvent.getUI()));
  }

  private void startMaintenancePolling(UI mailTestUi) {
    refreshDeliveryState();

    previousPollInterval = mailTestUi.getPollInterval();
    installedPollInterval = previousPollInterval > 0 ? Math.min(previousPollInterval, 5000) : 5000;
    mailTestUi.setPollInterval(installedPollInterval);
    maintenancePollRegistration = mailTestUi.addPollListener(_ -> refreshDeliveryState());
  }

  private void stopMaintenancePolling(UI mailTestUi) {
    if (maintenancePollRegistration != null) {
      maintenancePollRegistration.remove();
    }

    maintenancePollRegistration = null;
    if (installedPollInterval != previousPollInterval
        && mailTestUi.getPollInterval() == installedPollInterval) {
      mailTestUi.setPollInterval(previousPollInterval);
    }
  }

  public void refreshDeliveryState() {
    State deliveryState = maintenanceService.state();
    boolean isDeliveryAvailable = deliveryState == MaintenanceService.State.OPEN;
    mailCardContentLayout.setEnabled(isDeliveryAvailable);
    mailCardContentLayout
        .getElement()
        .setAttribute("aria-disabled", Boolean.toString(!isDeliveryAvailable));
    deliveryStatusBadge
        .getElement()
        .setAttribute("data-state", deliveryState.name().toLowerCase(Locale.ROOT));

    Status smtpStatus = smtpHealthService.status(deliveryState);
    deliveryStatusBadge
        .getElement()
        .setAttribute("data-smtp-state", smtpStatus.name().toLowerCase(Locale.ROOT));
    String badgeLabel = messageProperties.getAdminMailCardBadge();
    String statusHint =
        switch (smtpStatus) {
          case PENDING -> messageProperties.getAdminSmtpTooltipPending();
          case REACHABLE -> messageProperties.getAdminSmtpTooltipReachable();
          case FAILED -> messageProperties.getAdminSmtpTooltipFailed();
          case PAUSED, UNAVAILABLE -> smtpStatusText(messageProperties, smtpStatus);
        };
    deliveryStatusBadge.setText(badgeLabel);
    deliveryStatusBadge.getElement().setAttribute(ARIA_LABEL, badgeLabel + ": " + statusHint);
    deliveryTooltip.setText(statusHint);
  }

  static String smtpStatusText(MessageProperties messages, Status smtpStatus) {
    return switch (smtpStatus) {
      case PENDING -> messages.getAdminSmtpCheckPending();
      case REACHABLE -> messages.getAdminSmtpCheckReachable();
      case FAILED -> messages.getAdminSmtpCheckFailed();
      case PAUSED -> messages.getMaintenanceStatusActive();
      case UNAVAILABLE -> messages.getMaintenanceStatusUnavailable();
    };
  }

  private VerticalLayout buildMailCardContentLayout() {
    SvgIcon mailEnvelopeSvgIcon = AppIcon.ENVELOPE.create();
    mailEnvelopeSvgIcon.getElement().setAttribute(ARIA_HIDDEN, "true");
    Div mailIconBadgeDiv = new Div(mailEnvelopeSvgIcon);
    mailIconBadgeDiv.addClassName(PANEL_ICON);
    Div mailCardHeadingDiv = new Div(mailCardTitleH2, mailCardDescriptionSpan);
    mailCardHeadingDiv.addClassName(PANEL_HEADING);
    Div mailCardHeaderDiv = new Div(mailIconBadgeDiv, mailCardHeadingDiv, deliveryStatusBadge);
    mailCardHeaderDiv.addClassName(PANEL_HEADER);

    VerticalLayout mailFieldsLayout =
        new VerticalLayout(
            buildMailFieldWithHelpComponent(testRecipientField, recipientInfoButton),
            buildMailFieldWithHelpComponent(testSubjectField, subjectInfoButton),
            buildMailFieldWithHelpComponent(testBodyField, bodyInfoButton));
    mailFieldsLayout.setPadding(false);
    mailFieldsLayout.setSpacing(false);
    mailFieldsLayout.setWidthFull();
    mailFieldsLayout.addClassName("cosmos-mail-fields");

    SvgIcon mailHintSvgIcon = AppIcon.INFO_CIRCLE.create();
    mailHintSvgIcon.getElement().setAttribute(ARIA_HIDDEN, "true");
    Div mailHintTextDiv = new Div(mailSendHintSpan, smtpLink);
    mailHintTextDiv.addClassName("admin-mail-hint-copy");
    Div mailHintDiv = new Div(mailHintSvgIcon, mailHintTextDiv);
    mailHintDiv.addClassName("cosmos-panel-hint");
    smtpLink.addClassName("admin-smtp-link");
    smtpLink.add(AppIcon.OPEN_SECTION.create(), smtpLinkCaptionSpan);
    smtpLinkCaptionSpan.setText(messageProperties.getAdminConfigGroupSmtp());
    testBodyField.setHelperText(messageProperties.getAdminMailBodyHint());

    Div mailCardActionsDiv = new Div(sendTestMailButton);
    mailCardActionsDiv.addClassName("cosmos-panel-actions");
    Div mailCardFooterDiv = new Div(mailHintDiv, mailCardActionsDiv);
    mailCardFooterDiv.addClassName("cosmos-panel-footer");

    VerticalLayout mailCardLayout =
        new VerticalLayout(mailCardHeaderDiv, mailFieldsLayout, mailCardFooterDiv);
    mailCardLayout.setPadding(false);
    mailCardLayout.setSpacing(false);
    mailCardLayout.setWidthFull();
    mailCardLayout.setAlignItems(Alignment.START);
    mailCardLayout.addClassName("cosmos-admin-form");
    return mailCardLayout;
  }

  private Component buildMailFieldWithHelpComponent(
      Component mailInputComponent, ConfigInfoButton fieldInfoButton) {
    FieldHelpRowLayout mailFieldRowLayout =
        new FieldHelpRowLayout(mailInputComponent, fieldInfoButton);
    mailFieldRowLayout.addClassName("cosmos-mail-field-row");
    if (mailInputComponent == testBodyField) {
      mailBodyHintSpan.addClassName("cosmos-mail-body-hint");
      // Die native Hilfsbeschreibung bleibt für assistive Technik am Eingabefeld erhalten.
      mailBodyHintSpan.getElement().setAttribute(ARIA_HIDDEN, "true");
      VerticalLayout mailBodyFieldLayout = new VerticalLayout(mailFieldRowLayout, mailBodyHintSpan);
      mailBodyFieldLayout.setWidthFull();
      mailBodyFieldLayout.setPadding(false);
      mailBodyFieldLayout.setSpacing(false);
      mailBodyFieldLayout.addClassName("cosmos-mail-body-row");
      return mailBodyFieldLayout;
    }
    return mailFieldRowLayout;
  }

  private ConfigInfoButton buildMailFieldInfoButton(FieldHelp fieldHelp) {
    return new ConfigInfoButton(() -> {
      selectedMailFieldHelp = fieldHelp;
      renderMailFieldHelp(fieldHelp);
      mailFieldHelpPanel.open();
    });
  }

  private void renderMailFieldHelp(FieldHelp fieldHelp) {
    mailFieldHelpPanel.removeAll();
    mailFieldHelpPanel.setHeading(messageProperties.getAdminConfigHelpTitle());
    mailFieldHelpPanel.setDescription(messageProperties.getAdminConfigHelpDescription());
    mailFieldHelpPanel.refreshCloseText(messageProperties);

    closeHelpButton.setText(messageProperties.getNotificationsClose());
    Span mailHelpGroupSpan = new Span(messageProperties.getAdminMailTitle());
    mailHelpGroupSpan.addClassName("admin-help-group");

    H3 fieldHelpTitleH3 = new H3(fieldHelp.title().get());
    fieldHelpTitleH3.addClassName("admin-help-field-title");
    Span fieldHelpDescriptionSpan = new Span(fieldHelp.description().get());
    fieldHelpDescriptionSpan.addClassName("admin-help-description");

    Div fieldHelpRulesDiv =
        new Div(
            new H4(messageProperties.getAdminConfigInputRules()),
            new UnorderedList(new ListItem(fieldHelp.rule().get())));
    fieldHelpRulesDiv.addClassName("admin-help-rules");
    mailFieldHelpPanel.add(
        mailHelpGroupSpan, fieldHelpTitleH3, fieldHelpDescriptionSpan, fieldHelpRulesDiv);
  }

  public void refreshTexts() {
    mailCardTitleH2.setText(messageProperties.getAdminMailCardTitle());
    mailCardDescriptionSpan.setText(messageProperties.getAdminMailCardDescription());
    refreshDeliveryState();
    mailSendHintSpan.setText(messageProperties.getAdminMailSendHint());
    smtpLinkCaptionSpan.setText(messageProperties.getAdminConfigGroupSmtp());
    testBodyField.setHelperText(messageProperties.getAdminMailBodyHint());
    mailBodyHintSpan.setText(messageProperties.getAdminMailBodyHint());
    testRecipientField.setPlaceholder(messageProperties.getAccountEmailPlaceholder());
    testSubjectField.setPlaceholder(messageProperties.getAdminMailSubject());
    testBodyField.setPlaceholder(messageProperties.getAdminMailBody());

    recipientInfoButton
        .getElement()
        .setAttribute(ARIA_LABEL, messageProperties.getAdminMailRecipient());
    subjectInfoButton
        .getElement()
        .setAttribute(ARIA_LABEL, messageProperties.getAdminMailSubject());
    bodyInfoButton.getElement().setAttribute(ARIA_LABEL, messageProperties.getAdminMailBody());
    if (selectedMailFieldHelp != null && mailFieldHelpPanel.isOpened()) {
      renderMailFieldHelp(selectedMailFieldHelp);
    }

    mailTestTitleSpan.setText(messageProperties.getAdminMailTitle());
    mailTestDescriptionSpan.setText(messageProperties.getAdminMailDescription());
    sendTestMailButton.setText(messageProperties.getAdminMailSend());

    testRecipientField.setLabel(messageProperties.getAdminMailRecipient());
    testSubjectField.setLabel(messageProperties.getAdminMailSubject());
    testBodyField.setLabel(messageProperties.getAdminMailBody());
  }

  private void sendTestMail() {
    refreshDeliveryState();
    if (!mailCardContentLayout.isEnabled()) {
      return;
    }

    String recipientEmailAddress =
        Optional.ofNullable(testRecipientField.getValue()).orElse("").trim();
    String mailSubjectText = Optional.ofNullable(testSubjectField.getValue()).orElse("").trim();
    String mailBodyText = Optional.ofNullable(testBodyField.getValue()).orElse("").trim();

    if (!validateMailInputs(recipientEmailAddress, mailSubjectText, mailBodyText)) {
      return;
    }

    try {
      emailService.sendAdminEmail(recipientEmailAddress, mailSubjectText, mailBodyText);
      log.info("Test email accepted by transport");
      NotificationHelper.getInstance()
          .showTextNotification(
              messageProperties::getBaseSuccessTitle,
              messageProperties::getAdminMailSuccess,
              NotificationHelper.NotificationType.SUCCESS);
    } catch (MailException mailDispatchFailure) {
      log.error("Test email dispatch failed", safeFailure(mailDispatchFailure));
      NotificationHelper.getInstance()
          .showTextNotification(
              messageProperties::getBaseFailedTitle,
              messageProperties::getAdminMailError,
              -1,
              NotificationHelper.NotificationType.ERROR);
    }
  }

  private boolean validateMailInputs(
      String recipientEmailAddress, String mailSubjectText, String mailBodyText) {
    testRecipientField.setInvalid(!UserInputRules.isEmailValid(recipientEmailAddress));
    testSubjectField.setInvalid(mailSubjectText.isBlank());
    testBodyField.setInvalid(mailBodyText.isBlank());

    Supplier<String> errorMessageSupplier;
    if (testRecipientField.isInvalid()) {
      errorMessageSupplier = messageProperties::getAdminMailValidationRecipient;
    } else if (testSubjectField.isInvalid()) {
      errorMessageSupplier = messageProperties::getAdminMailValidationSubject;
    } else if (testBodyField.isInvalid()) {
      errorMessageSupplier = messageProperties::getAdminMailValidationBody;
    } else {
      return true;
    }

    NotificationHelper.getInstance()
        .showTextNotification(
            messageProperties::getBaseFailedTitle,
            errorMessageSupplier,
            -1,
            NotificationHelper.NotificationType.ERROR);
    return false;
  }
}
