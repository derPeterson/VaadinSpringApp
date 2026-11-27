package de.derpeterson.app.views.admin;

import static de.derpeterson.app.helper.logging.LogSafety.safeFailure;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasAriaLabel;
import com.vaadin.flow.component.HasValidation;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Switch;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.UnorderedList;
import com.vaadin.flow.component.icon.SvgIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.tabs.TabSheetVariant;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.textfield.TextFieldBase;
import com.vaadin.flow.data.binder.ValueContext;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.function.SerializableConsumer;
import de.derpeterson.app.config.AdminConfigGroup;
import de.derpeterson.app.config.ConfigurationCatalog;
import de.derpeterson.app.config.TokenDurationPolicy;
import de.derpeterson.app.config.UploadLimits;
import de.derpeterson.app.helper.ui.CompactText;
import de.derpeterson.app.helper.ui.NotificationHelper;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.model.enums.ConfigEntry;
import de.derpeterson.app.service.AttachmentCleanupService;
import de.derpeterson.app.service.ConfigService;
import de.derpeterson.app.service.EmailQueueCleanupService;
import de.derpeterson.app.ui.components.AdminSidePanelDialog;
import de.derpeterson.app.ui.components.AppIcon;
import de.derpeterson.app.ui.components.BrowserUnsavedChangesGuard;
import de.derpeterson.app.ui.components.ConfigGroupIcons;
import de.derpeterson.app.ui.components.ConfigInfoButton;
import de.derpeterson.app.ui.components.CosmosBreadcrumbsComponent.ParentPath;
import de.derpeterson.app.ui.components.CosmosCardComponent;
import de.derpeterson.app.ui.components.CosmosCssClasses;
import de.derpeterson.app.ui.components.CosmosDurationCustomField;
import de.derpeterson.app.ui.components.CosmosDurationField;
import de.derpeterson.app.ui.components.CosmosSectionHeaderComponent;
import de.derpeterson.app.ui.components.FieldHelpRowLayout;
import de.derpeterson.app.ui.components.UnsavedChangesDialog;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.convert.DurationStyle;

@StyleSheet("custom-theme/cosmos-provider-settings.css")
@StyleSheet("custom-theme/cosmos-mailqueue-assistant.css")
@Slf4j
public class AdminConfigurationSection extends VerticalLayout {

  public enum QueueTab {
    GENERAL,
    ASSISTANTS
  }

  private static final int SERVICE_NAME_MAX_LENGTH = 30;
  private static final int SECRET_KEY_MIN_LENGTH = 8;
  // Nur eine oder mehrere ASCII-Ziffern, ohne Vorzeichen/Einheit/Leerzeichen; ^/$ begrenzen die
  // ganze Eingabe.
  private static final Pattern DURATION_NUMBER_ONLY_PATTERN = Pattern.compile("^\\d+$");

  // Bestehende SMTP-Adressregel: vor/nach @ und nach einem Domainpunkt nichtleer.
  // ^/$ begrenzen alles; ausgeschlossen sind @, Leerzeichen und ASCII-Steuerraum 09–0D.
  // Die expliziten Hexbereiche erhalten Javas bisherige ASCII-\s-Regel auch in JavaScript,
  // dessen \s zusätzlich Unicode-Leerraum erfassen würde. Nach dem ersten Domainzeichen
  // führt die punktfreie Wiederholung zum ersten weiteren Punkt; der Rest darf Punkte enthalten.
  // Flache Wiederholungen und eindeutige Trenner vermeiden verschachteltes Backtracking.
  private static final String SMTP_EMAIL_REGEX =
      "^[^\\x09-\\x0D @]+@[^\\x09-\\x0D @][^\\x09-\\x0D @.]*\\.[^\\x09-\\x0D @]+$";
  private static final Pattern SMTP_EMAIL_PATTERN = Pattern.compile(SMTP_EMAIL_REGEX);

  private static final String HELP_DEFAULT_CLASS = "admin-help-default";

  private static final Set<ConfigEntry> DURATION_ENTRIES =
      Set.of(
          ConfigEntry.USER_AUTO_ABSENT_TIMEOUT,
          ConfigEntry.VERIFICATION_TOKEN_VALID_DURATION,
          ConfigEntry.VERIFICATION_TOKEN_LIVE_DURATION,
          ConfigEntry.PASSWORD_RESET_TOKEN_VALID_DURATION,
          ConfigEntry.PASSWORD_RESET_TOKEN_LIVE_DURATION,
          ConfigEntry.EMAIL_QUEUE_SENT_LIVE_DURATION,
          ConfigEntry.EMAIL_QUEUE_CLEANUP_INTERVAL,
          ConfigEntry.ATTACHMENT_CLEANUP_INTERVAL,
          ConfigEntry.ATTACHMENT_CLEANUP_MINIMUM_AGE,
          ConfigEntry.EMAIL_QUEUE_CLEANUP_MINIMUM_AGE);

  private final transient MessageProperties messageProperties;
  private final BrowserUnsavedChangesGuard browserChangesGuard =
      new BrowserUnsavedChangesGuard(this, this::hasUnsavedChanges);
  private final transient ConfigService configService;
  private final transient Runnable configurationChangedAction;

  private final EnumMap<ConfigEntry, Component> configInputs = new EnumMap<>(ConfigEntry.class);
  private final EnumMap<ConfigEntry, String> loadedConfigValues = new EnumMap<>(ConfigEntry.class);
  private final EnumMap<ConfigEntry, VerticalLayout> configInputWrappers =
      new EnumMap<>(ConfigEntry.class);
  private final EnumMap<ConfigEntry, Span> configLabelSpans = new EnumMap<>(ConfigEntry.class);
  private final Map<AdminConfigGroup, Predicate<ConfigEntry>> configGroupFilters =
      new LinkedHashMap<>();

  private final Span configurationTitleSpan;
  private final Span configurationDescriptionSpan;
  private final H2 currentGroupTitle;
  private final SvgIcon currentGroupSvgIcon;
  private final Span currentGroupDescriptionSpan;
  private final Badge currentGroupSettingCountBadge;
  private final Span configurationSaveHintSpan;
  private final FormLayout configFieldsFormLayout;

  private final Button saveConfigButton;
  private final Button reloadConfigButton;

  private final AdminSidePanelDialog helpPanel;
  private ConfigEntry openHelpConfigEntry;
  private AdminConfigGroup selectedGroup = null;
  private AdminMailQueueCleanupComponent mailQueueCleanupComponent;
  private AdminAttachmentCleanupComponent attachmentCleanupComponent;
  private final TabSheet uploadsTabSheet = new TabSheet();
  private final Span uploadsGeneralLabel = new Span();
  private final Span uploadsAssistantsLabel = new Span();
  private final Tab uploadsGeneralTab = new Tab(AppIcon.SLIDERS.create(), uploadsGeneralLabel);
  private final Tab uploadsAssistantsTab = new Tab(AppIcon.BOT.create(), uploadsAssistantsLabel);
  private final FormLayout uploadsGeneralFields = createConfigurationFieldsFormLayout();
  private final TabSheet queueTabSheet = new TabSheet();
  private final Span queueGeneralTabLabelSpan = new Span();
  private final Span queueAssistantsTabLabelSpan = new Span();
  private final Tab queueGeneralTab = new Tab(AppIcon.SLIDERS.create(), queueGeneralTabLabelSpan);
  private final Tab queueAssistantsTab = new Tab(AppIcon.BOT.create(), queueAssistantsTabLabelSpan);
  private final FormLayout queueGeneralFieldsFormLayout = createConfigurationFieldsFormLayout();
  private SerializableConsumer<QueueTab> queueTabSelectionListener = selectedQueueTab -> {};

  public AdminConfigurationSection(
      MessageProperties messageProperties,
      ConfigService configService,
      Runnable configurationChangedAction) {
    this.messageProperties = messageProperties;
    this.configService = configService;
    this.configurationChangedAction = configurationChangedAction;

    setPadding(false);
    setSpacing(false);
    setWidthFull();
    setAlignItems(FlexComponent.Alignment.CENTER);
    addClassNames("cosmos-admin-section", "cosmos-admin-section--config");

    helpPanel = new AdminSidePanelDialog(messageProperties, AppIcon.INFO_CIRCLE);
    helpPanel.addClassName("admin-config-help");
    helpPanel.setId("admin-config-help");
    add(helpPanel);

    configurationTitleSpan = new Span();

    configurationDescriptionSpan = new Span();
    configurationDescriptionSpan.addClassNames(CosmosCssClasses.TEXT_SECONDARY);

    currentGroupTitle = new H2();
    currentGroupTitle.addClassName("cosmos-config-group-title");
    currentGroupSvgIcon = AppIcon.COG.create();
    currentGroupSvgIcon.getElement().setAttribute("aria-hidden", "true");
    currentGroupDescriptionSpan = new Span();
    currentGroupDescriptionSpan.addClassName("cosmos-config-group-description");
    currentGroupSettingCountBadge = new Badge();
    currentGroupSettingCountBadge.addClassName("cosmos-config-setting-count");
    configurationSaveHintSpan = new Span();

    configFieldsFormLayout = createConfigurationFieldsFormLayout();

    queueTabSheet.setId("admin-queue-tabs");
    queueTabSheet.addClassName(CosmosCssClasses.PANEL_TABS);
    queueTabSheet.addThemeVariants(TabSheetVariant.NO_PADDING);
    queueTabSheet.setWidthFull();
    queueTabSheet.addSelectedChangeListener(event -> {
      refreshCurrentGroupTitle();
      queueTabSelectionListener.accept(getSelectedQueueTab());
    });
    queueTabSheet.add(queueGeneralTab, queueGeneralFieldsFormLayout);
    queueTabSheet.setVisible(false);

    uploadsTabSheet.setId("admin-uploads-tabs");
    uploadsTabSheet.addClassName(CosmosCssClasses.PANEL_TABS);
    uploadsTabSheet.addThemeVariants(TabSheetVariant.NO_PADDING);
    uploadsTabSheet.setWidthFull();
    uploadsTabSheet.add(uploadsGeneralTab, uploadsGeneralFields);
    uploadsTabSheet.addSelectedChangeListener(_ -> refreshCurrentGroupTitle());
    uploadsTabSheet.setVisible(false);

    registerConfigGroups();

    for (ConfigEntry configEntry : ConfigEntry.values()) {
      configInputWrappers.put(configEntry, createConfigInput(configEntry));
      browserChangesGuard.observeFields(configInputs.get(configEntry));
    }

    saveConfigButton = new Button();
    saveConfigButton.setPrefixComponent(AppIcon.CHECK.create());
    saveConfigButton.addThemeVariants(ButtonVariant.PRIMARY);
    saveConfigButton.addClickListener(clickEvent -> saveConfigValues());
    // Enter in der Navigation oder an einem Info-Button darf keine Werte speichern.
    saveConfigButton
        .addClickShortcut(Key.ENTER)
        .listenOn(configInputs.values().toArray(Component[]::new))
        .resetFocusOnActiveElement();

    reloadConfigButton = new Button();
    reloadConfigButton.setPrefixComponent(AppIcon.REFRESH.create());
    reloadConfigButton.addClickListener(clickEvent -> requestConfigReload());

    VerticalLayout configLayout = createConfigurationCardContent();

    CosmosCardComponent configCard = new CosmosCardComponent(configLayout);
    configCard.addClassNames("cosmos-admin-form-card", "cosmos-config-card");
    add(
        new CosmosSectionHeaderComponent(
            messageProperties,
            ParentPath.CONFIGURATION,
            configurationTitleSpan,
            configurationDescriptionSpan),
        configCard);

    if (!configGroupFilters.isEmpty()) {
      selectedGroup = configGroupFilters.keySet().iterator().next();
    }

    refreshTexts();
    renderSelectedGroup();
    loadConfigValues();
  }

  private static FormLayout createConfigurationFieldsFormLayout() {
    FormLayout configurationFieldsFormLayout = new FormLayout();
    configurationFieldsFormLayout.setWidthFull();
    configurationFieldsFormLayout.setAutoResponsive(false);
    configurationFieldsFormLayout.addClassName("cosmos-config-fields");
    configurationFieldsFormLayout.setResponsiveSteps(
        new FormLayout.ResponsiveStep("0", 1, FormLayout.ResponsiveStep.LabelsPosition.TOP),
        new FormLayout.ResponsiveStep(
            "var(--admin-config-two-column-min-width)",
            2,
            FormLayout.ResponsiveStep.LabelsPosition.TOP));
    return configurationFieldsFormLayout;
  }

  private @NonNull VerticalLayout createConfigurationCardContent() {
    Div configGroupIconBadgeDiv = new Div(currentGroupSvgIcon);
    configGroupIconBadgeDiv.addClassName("cosmos-config-group-icon");
    Div configGroupHeadingDiv = new Div(currentGroupTitle, currentGroupDescriptionSpan);
    configGroupHeadingDiv.addClassName("cosmos-config-group-heading");
    Div configCardHeaderDiv =
        new Div(configGroupIconBadgeDiv, configGroupHeadingDiv, currentGroupSettingCountBadge);
    configCardHeaderDiv.addClassName("cosmos-config-card-header");

    SvgIcon saveHintSvgIcon = AppIcon.INFO_CIRCLE.create();
    saveHintSvgIcon.getElement().setAttribute("aria-hidden", "true");
    Div saveHintDiv = new Div(saveHintSvgIcon, configurationSaveHintSpan);
    saveHintDiv.addClassName("cosmos-config-save-hint");
    Div configActionsDiv = new Div(reloadConfigButton, saveConfigButton);
    configActionsDiv.addClassName("cosmos-config-card-actions");
    Div configCardFooterDiv = new Div(saveHintDiv, configActionsDiv);
    configCardFooterDiv.addClassName("cosmos-config-card-footer");

    VerticalLayout configCardLayout =
        new VerticalLayout(
            configCardHeaderDiv,
            configFieldsFormLayout,
            queueTabSheet,
            uploadsTabSheet,
            configCardFooterDiv);
    configCardLayout.setPadding(false);
    configCardLayout.setSpacing(false);
    configCardLayout.addClassNames("cosmos-admin-form", "cosmos-config-form");
    configCardLayout.setAlignItems(Alignment.START);
    return configCardLayout;
  }

  public void refreshTexts() {
    queueGeneralTabLabelSpan.setText(messageProperties.getAdminQueueCleanupGeneralTab());
    queueAssistantsTabLabelSpan.setText(messageProperties.getAdminQueueCleanupAssistantsTab());
    uploadsGeneralLabel.setText(messageProperties.getAdminQueueCleanupGeneralTab());
    uploadsAssistantsLabel.setText(messageProperties.getAdminQueueCleanupAssistantsTab());
    if (attachmentCleanupComponent != null) {
      attachmentCleanupComponent.refreshTexts();
    }
    if (mailQueueCleanupComponent != null) {
      mailQueueCleanupComponent.refreshTexts();
    }
    configurationDescriptionSpan.setText(messageProperties.getAdminConfigDescription());
    saveConfigButton.setText(messageProperties.getAdminConfigSave());
    reloadConfigButton.setText(messageProperties.getAdminConfigReload());
    configurationSaveHintSpan.setText(messageProperties.getAdminConfigSaveHint());

    if (openHelpConfigEntry != null && helpPanel.isOpened()) {
      openHelp(openHelpConfigEntry);
    }

    refreshInputLabels();
    refreshInputPlaceholders();
    refreshCurrentGroupTitle();
  }

  public void loadConfigValues() {
    Map<ConfigEntry, String> valuesToLoad = new EnumMap<>(ConfigEntry.class);
    for (ConfigEntry configEntry : getVisibleConfigEntries()) {
      valuesToLoad.put(configEntry, getSafeConfigValue(configEntry));
    }
    loadedConfigValues.clear();
    for (ConfigEntry configEntry : getVisibleConfigEntries()) {
      Component configInputComponent = configInputs.get(configEntry);
      if (configInputComponent == null) {
        continue;
      }

      String storedConfigValue = valuesToLoad.get(configEntry);
      applyConfigValue(configInputComponent, configEntry, storedConfigValue);
      loadedConfigValues.put(configEntry, extractInputValue(configEntry));
    }

    clearValidationStatesForVisibleInputs();
    updateCleanupFieldsEnabled();
    browserChangesGuard.refresh();
  }

  public boolean hasUnsavedChanges() {
    return loadedConfigValues.entrySet().stream()
        .anyMatch(loadedConfigEntry ->
            !loadedConfigEntry.getValue().equals(extractInputValue(loadedConfigEntry.getKey())));
  }

  private String getSafeConfigValue(ConfigEntry configEntry) {
    String storedConfigValue = configService.getForAdministration(configEntry);
    return storedConfigValue == null ? "" : storedConfigValue;
  }

  private void applyConfigValue(
      Component configInputComponent, ConfigEntry configEntry, String storedConfigValue) {
    switch (configInputComponent) {
      case Switch settingSwitch -> settingSwitch.setValue(Boolean.parseBoolean(storedConfigValue));
      case CosmosDurationCustomField durationField -> {
        try {
          // Leere gespeicherte Sekunden-/Zeitspannenwerte verwenden wie bisher den Standard.
          // Ein vom Benutzer geleerter Entwurf bleibt dagegen bis zum Speichern unverändert.
          durationField.setValue(
              storedConfigValue.isBlank() && !isFixedDayDuration(configEntry)
                  ? configuredDefault(configEntry)
                  : storedConfigValue);
        } catch (IllegalArgumentException | ArithmeticException _) {
          durationField.setValue(configuredDefault(configEntry));
        }
      }
      case IntegerField integerField ->
          setIntegerFieldValue(integerField, configEntry, storedConfigValue);
      case PasswordField passwordField -> passwordField.setValue(storedConfigValue);
      case EmailField emailField -> emailField.setValue(storedConfigValue);
      case TextField textField -> textField.setValue(storedConfigValue);
      default -> {
        // no-op
      }
    }
  }

  private void setIntegerFieldValue(
      IntegerField integerField, ConfigEntry configEntry, String storedConfigValue) {
    if (isNotificationRetention(configEntry) && storedConfigValue.isBlank()) {
      integerField.clear();
      return;
    }

    try {
      integerField.setValue(Integer.parseInt(storedConfigValue));
    } catch (NumberFormatException _) {
      integerField.setValue(Integer.parseInt(configuredDefault(configEntry)));
    }
  }

  public void showGroup(AdminConfigGroup configGroup) {
    if (configGroup == null || !configGroupFilters.containsKey(configGroup)) {
      return;
    }

    selectedGroup = configGroup;
    renderSelectedGroup();
    loadConfigValues();
  }

  public void configureMailQueueCleanup(EmailQueueCleanupService emailQueueCleanupService) {
    if (emailQueueCleanupService.canManageCleanup()) {
      mailQueueCleanupComponent =
          new AdminMailQueueCleanupComponent(messageProperties, emailQueueCleanupService);
      mailQueueCleanupComponent.setSettingsFields(
          configInputWrappers.get(ConfigEntry.EMAIL_QUEUE_CLEANUP_ENABLED),
          configInputWrappers.get(ConfigEntry.EMAIL_QUEUE_CLEANUP_HISTORY_DAYS),
          configInputWrappers.get(ConfigEntry.EMAIL_QUEUE_CLEANUP_INTERVAL),
          configInputWrappers.get(ConfigEntry.EMAIL_QUEUE_CLEANUP_MINIMUM_AGE));
      queueTabSheet.add(queueAssistantsTab, mailQueueCleanupComponent);
      renderSelectedGroup();
    }
  }

  public void setQueueTabSelectionListener(
      SerializableConsumer<QueueTab> queueTabSelectionListener) {
    this.queueTabSelectionListener = Objects.requireNonNull(queueTabSelectionListener);
  }

  public void configureAttachmentCleanup(AttachmentCleanupService cleanup) {
    if (cleanup.canManageCleanup()) {
      attachmentCleanupComponent = new AdminAttachmentCleanupComponent(messageProperties, cleanup);
      attachmentCleanupComponent.setSettingsFields(
          configInputWrappers.get(ConfigEntry.ATTACHMENT_CLEANUP_ENABLED),
          configInputWrappers.get(ConfigEntry.ATTACHMENT_CLEANUP_HISTORY_DAYS),
          configInputWrappers.get(ConfigEntry.ATTACHMENT_CLEANUP_INTERVAL),
          configInputWrappers.get(ConfigEntry.ATTACHMENT_CLEANUP_MINIMUM_AGE));
      uploadsTabSheet.add(uploadsAssistantsTab, attachmentCleanupComponent);
      renderSelectedGroup();
    }
  }

  public QueueTab getSelectedQueueTab() {
    return queueTabSheet.getSelectedTab() == queueAssistantsTab
        ? QueueTab.ASSISTANTS
        : QueueTab.GENERAL;
  }

  public void selectQueueTab(QueueTab requestedQueueTab) {
    boolean canOpenAssistants =
        requestedQueueTab == QueueTab.ASSISTANTS
            && mailQueueCleanupComponent != null
            && mailQueueCleanupComponent.canManageCleanup();
    queueTabSheet.setSelectedTab(canOpenAssistants ? queueAssistantsTab : queueGeneralTab);
  }

  private void requestConfigReload() {
    if (hasUnsavedChanges()) {
      UnsavedChangesDialog.confirmDiscard(messageProperties, this::reloadConfigValues);
    } else {
      reloadConfigValues();
    }
  }

  private void reloadConfigValues() {
    try {
      loadConfigValues();
      NotificationHelper.getInstance()
          .showTextNotification(
              messageProperties::getBaseSuccessTitle,
              messageProperties::getAdminConfigReloadSuccess,
              NotificationHelper.NotificationType.SUCCESS);
    } catch (RuntimeException reloadFailure) {
      log.error("Configuration reload failed", safeFailure(reloadFailure));
      NotificationHelper.getInstance()
          .showTextNotification(
              messageProperties::getBaseFailedTitle,
              messageProperties::getAdminConfigReloadFailed,
              NotificationHelper.NotificationType.ERROR);
    }
  }

  private void renderSelectedGroup() {
    if (selectedGroup == null || !configGroupFilters.containsKey(selectedGroup)) {
      if (configGroupFilters.isEmpty()) {
        return;
      }
      selectedGroup = configGroupFilters.keySet().iterator().next();
    }

    refreshCurrentGroupTitle();
    configFieldsFormLayout.removeAll();
    queueGeneralFieldsFormLayout.removeAll();
    uploadsGeneralFields.removeAll();
    boolean queueGroupSelected = selectedGroup == AdminConfigGroup.QUEUE;
    boolean uploadsTabsSelected =
        selectedGroup == AdminConfigGroup.IMAGE_UPLOADS && attachmentCleanupComponent != null;
    configFieldsFormLayout.setVisible(!queueGroupSelected && !uploadsTabsSelected);
    queueTabSheet.setVisible(queueGroupSelected);
    uploadsTabSheet.setVisible(uploadsTabsSelected);

    Predicate<ConfigEntry> selectedGroupFilter = configGroupFilters.get(selectedGroup);
    if (selectedGroupFilter == null) {
      return;
    }

    for (ConfigEntry configEntry : ConfigEntry.values()) {
      if (!selectedGroupFilter.test(configEntry) || !isCleanupSettingAccessible(configEntry)) {
        continue;
      }

      addConfigFieldToCurrentGroup(configEntry, queueGroupSelected, uploadsTabsSelected);
    }
    queueAssistantsTab.setVisible(
        mailQueueCleanupComponent != null && mailQueueCleanupComponent.canManageCleanup());
    if (!queueAssistantsTab.isVisible() && getSelectedQueueTab() == QueueTab.ASSISTANTS) {
      queueTabSheet.setSelectedTab(queueGeneralTab);
    }
  }

  private void addConfigFieldToCurrentGroup(
      ConfigEntry configEntry, boolean queueGroupSelected, boolean uploadsTabsSelected) {
    VerticalLayout configFieldLayout = configInputWrappers.get(configEntry);
    if (configFieldLayout == null) {
      return;
    }

    if (ConfigurationCatalog.isAttachmentCleanupSetting(configEntry)
        || ConfigurationCatalog.isMailCleanupSetting(configEntry)) {
      return;
    }

    if (uploadsTabsSelected) {
      uploadsGeneralFields.add(configFieldLayout);
    } else if (!queueGroupSelected) {
      configFieldsFormLayout.add(configFieldLayout);
    } else {
      queueGeneralFieldsFormLayout.add(configFieldLayout);
    }
  }

  private boolean isCleanupSettingAccessible(ConfigEntry configEntry) {
    return (!ConfigurationCatalog.isMailCleanupSetting(configEntry)
            && !ConfigurationCatalog.isAttachmentCleanupSetting(configEntry))
        || configService.canAdminister(configEntry);
  }

  private List<ConfigEntry> getVisibleConfigEntries() {
    if (selectedGroup == null) {
      return List.of();
    }

    Predicate<ConfigEntry> selectedGroupFilter = configGroupFilters.get(selectedGroup);
    if (selectedGroupFilter == null) {
      return List.of();
    }

    return Arrays.stream(ConfigEntry.values())
        .filter(selectedGroupFilter)
        .filter(this::isCleanupSettingAccessible)
        .toList();
  }

  private void clearValidationStatesForVisibleInputs() {
    for (ConfigEntry configEntry : getVisibleConfigEntries()) {
      Component configInputComponent = configInputs.get(configEntry);
      if (configInputComponent != null) {
        clearValidationState(configInputComponent);
      }
    }
  }

  private void refreshCurrentGroupTitle() {
    if (selectedGroup != null) {
      String groupLabelText = messageProperties.getAdminConfigGroupLabel(selectedGroup);
      currentGroupTitle.setText(groupLabelText);
      currentGroupDescriptionSpan.setText(
          messageProperties.getAdminConfigGroupDescription(selectedGroup));
      currentGroupSettingCountBadge.setText(
          messageProperties.getAdminConfigSettingsCount(countSettingsInActiveTab()));
      currentGroupSvgIcon.setSrc(ConfigGroupIcons.forGroup(selectedGroup).getSource());
      configurationTitleSpan.setText(groupLabelText);
    }
  }

  private int countSettingsInActiveTab() {
    List<ConfigEntry> visibleConfigEntries = getVisibleConfigEntries();
    if (selectedGroup == AdminConfigGroup.IMAGE_UPLOADS && attachmentCleanupComponent != null) {
      boolean assistantSelected = uploadsTabSheet.getSelectedTab() == uploadsAssistantsTab;
      return (int)
          visibleConfigEntries.stream()
              .filter(entry ->
                  ConfigurationCatalog.isAttachmentCleanupSetting(entry) == assistantSelected)
              .count();
    }
    if (selectedGroup != AdminConfigGroup.QUEUE) {
      return visibleConfigEntries.size();
    }

    boolean assistantTabSelected =
        queueTabSheet.getSelectedTab() == queueAssistantsTab && queueAssistantsTab.isVisible();
    return (int)
        visibleConfigEntries.stream()
            .filter(configEntry ->
                ConfigurationCatalog.isMailCleanupSetting(configEntry) == assistantTabSelected)
            .count();
  }

  private void refreshInputLabels() {
    configLabelSpans.forEach((configEntry, configLabelSpan) ->
        configLabelSpan.setText(messageProperties.getAdminConfigEntryLabel(configEntry)));
  }

  private void refreshInputPlaceholders() {
    configInputs.forEach((configEntry, configInputComponent) ->
        updatePlaceholder(
            configInputComponent,
            configInputComponent instanceof CosmosDurationCustomField
                ? configuredDefault(configEntry)
                : buildPlaceholder(configEntry)));
  }

  private void updatePlaceholder(Component configInputComponent, String placeholder) {
    String safePlaceholder = placeholder == null ? "" : placeholder;
    switch (configInputComponent) {
      case EmailField emailField -> emailField.setPlaceholder(safePlaceholder);
      case PasswordField passwordField -> passwordField.setPlaceholder(safePlaceholder);
      case IntegerField integerField -> integerField.setPlaceholder(safePlaceholder);
      case CosmosDurationCustomField durationField -> {
        durationField.setDefaultValue(safePlaceholder);
        durationField.refreshTexts();
      }
      case TextField textField -> textField.setPlaceholder(safePlaceholder);
      default -> {
        /* Switches haben keinen Platzhalter. */
      }
    }
  }

  private void registerConfigGroups() {
    for (AdminConfigGroup configGroup : AdminConfigGroup.values()) {
      if (Arrays.stream(ConfigEntry.values())
          .anyMatch(configEntry -> ConfigurationCatalog.group(configEntry) == configGroup)) {
        configGroupFilters.put(
            configGroup, configEntry -> ConfigurationCatalog.group(configEntry) == configGroup);
      }
    }
  }

  private VerticalLayout createConfigInput(ConfigEntry configEntry) {
    Component configInputComponent = createInputComponent(configEntry);

    updatePlaceholder(
        configInputComponent,
        configInputComponent instanceof CosmosDurationCustomField
            ? configuredDefault(configEntry)
            : buildPlaceholder(configEntry));
    installValidationResetListener(configInputComponent);
    configInputs.put(configEntry, configInputComponent);

    return createFieldWrapper(configInputComponent, configEntry);
  }

  private void updateCleanupFieldsEnabled() {
    Component automationInput = configInputs.get(ConfigEntry.EMAIL_QUEUE_CLEANUP_ENABLED);
    boolean automaticCleanupEnabled =
        automationInput instanceof Switch automationSwitch && automationSwitch.getValue();
    for (ConfigEntry timeSetting :
        List.of(
            ConfigEntry.EMAIL_QUEUE_CLEANUP_INTERVAL,
            ConfigEntry.EMAIL_QUEUE_CLEANUP_MINIMUM_AGE)) {
      if (configInputs.get(timeSetting) instanceof CosmosDurationCustomField durationField) {
        durationField.setEnabled(automaticCleanupEnabled);
      }
    }
  }

  private Component createInputComponent(ConfigEntry configEntry) {
    Object defaultValue = configEntry.getDefaultValue();
    Component configInputComponent;

    if (isBooleanLikeEntry(configEntry, defaultValue)) {
      configInputComponent = createBooleanSettingSwitch(configEntry);
    } else if (isEmailEntry(configEntry)) {
      EmailField emailField = new EmailField();
      emailField.setPattern(SMTP_EMAIL_REGEX);
      emailField.setClearButtonVisible(true);
      emailField.setWidthFull();
      configInputComponent = emailField;
    } else if (usesSecondsDuration(configEntry)
        || DURATION_ENTRIES.contains(configEntry)
        || isFixedDayDuration(configEntry)) {
      configInputComponent = createDurationSettingField(configEntry);
    } else if (defaultValue instanceof Integer) {
      configInputComponent = createIntegerInput(configEntry);
    } else if (configEntry == ConfigEntry.REMEMBER_ME_SECRET_KEY
        || configEntry == ConfigEntry.MAIL_PASSWORD) {
      PasswordField passwordField = new PasswordField();
      passwordField.setRevealButtonVisible(true);
      passwordField.setClearButtonVisible(true);
      if (configEntry == ConfigEntry.REMEMBER_ME_SECRET_KEY) {
        passwordField.setMinLength(SECRET_KEY_MIN_LENGTH);
      }
      passwordField.setWidthFull();
      configInputComponent = passwordField;
    } else {
      TextField textField = new TextField();
      textField.setClearButtonVisible(true);
      textField.setWidthFull();
      configInputComponent = textField;
    }

    if (configInputComponent instanceof TextFieldBase<?, ?> textField) {
      textField.setManualValidation(true);
      textField.setValueChangeMode(ValueChangeMode.EAGER);
    } else if (configInputComponent instanceof IntegerField integerField) {
      integerField.setManualValidation(true);
      integerField.setValueChangeMode(ValueChangeMode.EAGER);
      integerField.addValidationStatusChangeListener(_ -> clearValidationState(integerField));
    }
    return configInputComponent;
  }

  private Switch createBooleanSettingSwitch(ConfigEntry configEntry) {
    Switch settingSwitch = new Switch();
    settingSwitch.setWidthFull();
    settingSwitch.addClassName("cosmos-config-switch");
    if (configEntry == ConfigEntry.EMAIL_QUEUE_CLEANUP_ENABLED) {
      settingSwitch.addValueChangeListener(event -> updateCleanupFieldsEnabled());
    }
    return settingSwitch;
  }

  private CosmosDurationCustomField createDurationSettingField(ConfigEntry configEntry) {
    CosmosDurationCustomField durationField =
        new CosmosDurationCustomField(messageProperties, durationStorage(configEntry));
    if (ConfigurationCatalog.group(configEntry) == AdminConfigGroup.ACCOUNT_MANAGEMENT
        || configEntry == ConfigEntry.EMAIL_QUEUE_CLEANUP_HISTORY_DAYS
        || configEntry == ConfigEntry.ATTACHMENT_CLEANUP_HISTORY_DAYS) {
      durationField.requireWholeDays(
          configEntry == ConfigEntry.SELF_DEACTIVATION_REMINDER_DAYS ? 0 : 1);
    }
    return durationField;
  }

  private static boolean usesSecondsDuration(ConfigEntry configEntry) {
    return configEntry == ConfigEntry.REMEMBER_ME_DURATION
        || configEntry == ConfigEntry.SESSION_TIMEOUT_SECONDS
        || configEntry == ConfigEntry.LOGIN_ATTEMPT_WINDOW_SECONDS
        || configEntry == ConfigEntry.EMAIL_QUEUE_RETRY_DELAY_SECONDS;
  }

  private CosmosDurationField.Storage durationStorage(ConfigEntry configEntry) {
    if (DURATION_ENTRIES.contains(configEntry)) {
      return CosmosDurationField.Storage.DURATION;
    }

    if (isFixedDayDuration(configEntry)) {
      return CosmosDurationField.Storage.DAYS;
    }

    return CosmosDurationField.Storage.SECONDS;
  }

  private IntegerField createIntegerInput(ConfigEntry configEntry) {
    IntegerField configIntegerField = new IntegerField();
    configIntegerField.setWidthFull();
    configIntegerField.setStepButtonsVisible(true);
    configIntegerField.setClearButtonVisible(true);
    boolean allowsZero =
        configEntry == ConfigEntry.EMAIL_QUEUE_MAX_RETRY
            || configEntry == ConfigEntry.SELF_DEACTIVATION_REMINDER_DAYS;
    configIntegerField.setMin(allowsZero ? 0 : 1);

    if (configEntry == ConfigEntry.MAIL_PORT) {
      configIntegerField.setMax(65535);
    } else if (UploadLimits.isSizeEntry(configEntry)) {
      configIntegerField.setMax(UploadLimits.MAX_MB);
    } else if (configEntry == ConfigEntry.MESSAGE_IMAGE_MAX_COUNT) {
      configIntegerField.setMax(UploadLimits.MAX_ATTACHMENTS_PER_DRAFT);
    } else if (configEntry == ConfigEntry.MESSAGE_ATTACHMENT_DRAFT_BUDGET_FACTOR) {
      configIntegerField.setMax(UploadLimits.MAX_DRAFT_BUDGET_FACTOR);
    }

    return configIntegerField;
  }

  private VerticalLayout createFieldWrapper(
      Component configInputComponent, ConfigEntry configEntry) {
    VerticalLayout configFieldLayout = new VerticalLayout();
    configFieldLayout.setPadding(false);
    configFieldLayout.setSpacing(false);
    configFieldLayout.setWidthFull();
    configFieldLayout.addClassName("cosmos-config-field");
    configFieldLayout.setClassName("admin-config-switch", configInputComponent instanceof Switch);

    Span configLabelSpan = new Span(messageProperties.getAdminConfigEntryLabel(configEntry));
    configLabelSpan.setId("config-label-" + configEntry.name().toLowerCase(Locale.ROOT));
    configLabelSpan.addClassName("cosmos-config-label");
    configLabelSpan.setClassName(
        "admin-config-required",
        !(configInputComponent instanceof Switch)
            && !(configInputComponent instanceof IntegerField)
            && (!(configInputComponent instanceof CosmosDurationCustomField)
                || DURATION_ENTRIES.contains(configEntry))
            && validateValue(configEntry, "") != null);
    configLabelSpans.put(configEntry, configLabelSpan);
    if (configInputComponent instanceof Switch settingSwitch) {
      settingSwitch.setLabelComponent(configLabelSpan);
    } else {
      HorizontalLayout configLabelLayout = new HorizontalLayout();
      configLabelLayout.setPadding(false);
      configLabelLayout.setSpacing(false);
      configLabelLayout.setWidthFull();
      configLabelLayout.add(configLabelSpan);
      configFieldLayout.add(configLabelLayout);
    }
    String configLabelId = configLabelSpan.getId().orElseThrow();
    if (configInputComponent instanceof HasAriaLabel labelledConfigInput) {
      labelledConfigInput.setAriaLabelledBy(configLabelId);
    }

    ConfigInfoButton configInfoButton = new ConfigInfoButton(() -> openHelp(configEntry));
    configInfoButton.setAriaLabelledBy(configLabelId);
    FieldHelpRowLayout configInputRowLayout =
        new FieldHelpRowLayout(configInputComponent, configInfoButton);
    configFieldLayout.add(configInputRowLayout);
    return configFieldLayout;
  }

  private void openHelp(ConfigEntry configEntry) {
    openHelpConfigEntry = configEntry;
    helpPanel.removeAll();
    helpPanel.getFooter().removeAll();
    helpPanel.setHeading(messageProperties.getAdminConfigHelpTitle());
    helpPanel.setDescription(messageProperties.getAdminConfigHelpDescription());
    helpPanel.refreshCloseText(messageProperties);

    Span helpGroupSpan = new Span(messageProperties.getAdminConfigGroupLabel(selectedGroup));
    helpGroupSpan.addClassName("admin-help-group");
    H3 fieldTitleH3 = new H3(messageProperties.getAdminConfigEntryLabel(configEntry));
    fieldTitleH3.addClassName("admin-help-field-title");
    Span fieldDescriptionSpan = new Span();
    String fieldDescription = messageProperties.getAdminConfigEntryTooltip(configEntry);
    if (UploadLimits.isSizeEntry(configEntry)) {
      fieldDescription += "\n" + messageProperties.getAdminConfigUploadSizeUnit();
    }
    CompactText.setText(fieldDescriptionSpan, fieldDescription);
    fieldDescriptionSpan.addClassName("admin-help-description");

    Div defaultValueDiv =
        new Div(new Span(defaultLabel(configEntry)), new Span(defaultDisplayValue(configEntry)));
    defaultValueDiv.addClassName(HELP_DEFAULT_CLASS);
    H4 rulesTitleH4 = new H4(messageProperties.getAdminConfigInputRules());
    UnorderedList inputRulesList = new UnorderedList();
    buildInputRules(configEntry)
        .forEach(inputRuleText -> inputRulesList.add(new ListItem(inputRuleText)));
    Div inputRulesDiv = new Div(rulesTitleH4, inputRulesList);
    inputRulesDiv.addClassName("admin-help-rules");

    helpPanel.add(helpGroupSpan, fieldTitleH3, fieldDescriptionSpan);
    if (configEntry == ConfigEntry.COPYRIGHT_TEXT) {
      addCopyrightPlaceholderHelp();
    }
    if (configInputs.get(configEntry) instanceof CosmosDurationCustomField durationField) {
      addDurationValueHelp(durationField, !isFixedDayDuration(configEntry));
    }

    helpPanel.add(defaultValueDiv, inputRulesDiv);
    helpPanel.addEffectiveUse(
        messageProperties, messageProperties.getAdminConfigEffectiveUse(configEntry));
    if (ConfigurationCatalog.requiresRestart(configEntry)) {
      addRestartHelp();
    }

    Button closeHelpButton =
        new Button(
            messageProperties.getNotificationsClose(),
            AppIcon.CLOSE.create(),
            event -> helpPanel.close());
    closeHelpButton.setWidthFull();
    helpPanel.getFooter().add(closeHelpButton);
    helpPanel.open();
  }

  private void addCopyrightPlaceholderHelp() {
    Div copyrightPlaceholdersDiv =
        new Div(
            new H4(messageProperties.getAdminConfigHelpPlaceholders()),
            placeholderRow("{year}", messageProperties.getAdminConfigHelpYear()),
            placeholderRow("{serviceName}", messageProperties.getAdminConfigHelpServiceName()));
    copyrightPlaceholdersDiv.addClassName("admin-help-placeholders");
    helpPanel.add(copyrightPlaceholdersDiv);
  }

  private void addDurationValueHelp(
      CosmosDurationCustomField durationField, boolean showEquivalentSeconds) {
    Div currentDurationDiv =
        new Div(
            new Span(messageProperties.getAdminConfigDurationCurrent()),
            new Span(durationField.getDisplayValue()));
    currentDurationDiv.addClassName(HELP_DEFAULT_CLASS);
    helpPanel.add(currentDurationDiv);
    if (showEquivalentSeconds) {
      Div equivalentDurationDiv =
          new Div(
              new Span(messageProperties.getAdminConfigDurationEquivalent()),
              new Span(durationField.getEquivalentValue()));
      equivalentDurationDiv.addClassName(HELP_DEFAULT_CLASS);
      helpPanel.add(equivalentDurationDiv);
    }
  }

  private void addRestartHelp() {
    Span restartWarningHeadingSpan =
        new Span(messageProperties.getAdminConfigRestartRequired() + " ");
    restartWarningHeadingSpan.addClassName("cosmos-security-warning-label");
    HorizontalLayout restartWarningLayout =
        new HorizontalLayout(
            AppIcon.WARNING_TRIANGLE.create(),
            new Span(
                restartWarningHeadingSpan,
                new Span(messageProperties.getAdminConfigRestartDetail())));
    restartWarningLayout.setSpacing(false);
    restartWarningLayout.setPadding(false);
    restartWarningLayout.setAlignItems(FlexComponent.Alignment.START);
    restartWarningLayout.addClassNames("cosmos-security-warning", "admin-help-restart-warning");
    helpPanel.add(restartWarningLayout);
  }

  private Div placeholderRow(String placeholderToken, String placeholderMeaning) {
    Span placeholderTokenSpan = new Span(placeholderToken);
    placeholderTokenSpan.addClassName("admin-help-token");
    return new Div(placeholderTokenSpan, new Span(placeholderMeaning));
  }

  /** Beschreibt die vorhandene Prüfung; führt keine zweite Validierung aus. */
  private List<String> buildInputRules(ConfigEntry configEntry) {
    return switch (configEntry) {
      case SERVICE_NAME ->
          List.of(
              messageProperties.getAdminConfigValidationServiceName(),
              messageProperties.getAdminConfigHelperServiceNameMax(SERVICE_NAME_MAX_LENGTH));
      case COPYRIGHT_TEXT, MAIL_USERNAME, MAIL_PASSWORD ->
          List.of(messageProperties.getAdminConfigRuleOptional());
      case BASE_URL -> List.of(messageProperties.getAdminConfigValidationUrl());
      case REMEMBER_ME_SECRET_KEY ->
          List.of(messageProperties.getAdminConfigValidationSecretKey(SECRET_KEY_MIN_LENGTH));
      case LOGIN_ATTEMPT_WINDOW_SECONDS ->
          List.of(
              messageProperties.getAdminConfigDurationRule(86_400),
              messageProperties.getAdminConfigDurationUnitHint(),
              messageProperties.getAdminConfigRuleEmptyUsesDefault());
      case REMEMBER_ME_DURATION, SESSION_TIMEOUT_SECONDS, EMAIL_QUEUE_RETRY_DELAY_SECONDS ->
          List.of(
              messageProperties.getAdminConfigDurationRule(Integer.MAX_VALUE),
              messageProperties.getAdminConfigDurationUnitHint(),
              messageProperties.getAdminConfigRuleEmptyUsesDefault());
      case LOGIN_ATTEMPTS_LIMIT,
          MAX_SESSIONS_PER_USER,
          SELF_DEACTIVATION_RETENTION_DAYS,
          EMAIL_QUEUE_CLEANUP_HISTORY_DAYS,
          ATTACHMENT_CLEANUP_HISTORY_DAYS,
          EMAIL_QUEUE_POOL_SIZE,
          EMAIL_QUEUE_CAPACITY ->
          List.of(
              messageProperties.getAdminConfigRuleInteger(1, Integer.MAX_VALUE),
              messageProperties.getAdminConfigRuleEmptyUsesDefault());
      case USER_NOTIFICATIONS_INBOX_RETENTION_DAYS, USER_NOTIFICATIONS_HISTORY_RETENTION_DAYS ->
          List.of(
              messageProperties.getAdminConfigRuleInteger(1, Integer.MAX_VALUE),
              messageProperties.getAdminConfigRuleEmptyUnlimited());
      case MESSAGE_IMAGE_UPLOAD_MIB, AVATAR_IMAGE_UPLOAD_MIB, MESSAGE_FILE_UPLOAD_MB ->
          List.of(
              messageProperties.getAdminConfigUploadSizeRule(UploadLimits.MAX_MB),
              messageProperties.getAdminConfigRuleEmptyUsesDefault());
      case MESSAGE_IMAGE_MAX_COUNT ->
          List.of(
              messageProperties.getAdminConfigRuleInteger(
                  1, UploadLimits.MAX_ATTACHMENTS_PER_DRAFT),
              messageProperties.getAdminConfigRuleEmptyUsesDefault(),
              messageProperties.getAdminConfigAttachmentDraftBudget());
      case MESSAGE_ATTACHMENT_DRAFT_BUDGET_FACTOR ->
          List.of(
              messageProperties.getAdminConfigRuleInteger(1, UploadLimits.MAX_DRAFT_BUDGET_FACTOR),
              messageProperties.getAdminConfigRuleEmptyUsesDefault(),
              messageProperties.getAdminConfigAttachmentAccountBudget());
      case EMAIL_QUEUE_MAX_RETRY, SELF_DEACTIVATION_REMINDER_DAYS ->
          List.of(
              messageProperties.getAdminConfigRuleInteger(0, Integer.MAX_VALUE),
              messageProperties.getAdminConfigRuleEmptyUsesDefault());
      case MAIL_PORT ->
          List.of(
              messageProperties.getAdminConfigRuleInteger(1, 65535),
              messageProperties.getAdminConfigRuleEmptyUsesDefault());
      case MAINTENANCE_MODE,
          EMAIL_QUEUE_CLEANUP_ENABLED,
          ATTACHMENT_CLEANUP_ENABLED,
          MAIL_SMTP_AUTH,
          MAIL_SMTP_STARTTLS_ENABLE,
          MAIL_SMTP_SSL_ENABLE,
          MAIL_DEBUG ->
          List.of(messageProperties.getAdminConfigRuleBoolean());
      case EMAIL_FROM, EMAIL_ADMIN -> List.of(messageProperties.getAdminConfigValidationEmail());
      case MAIL_HOST -> List.of(messageProperties.getAdminConfigRuleHost());
      case MAIL_SMTP_SSL_TRUST -> List.of(messageProperties.getAdminConfigRuleSslTrust());
      case USER_AUTO_ABSENT_TIMEOUT ->
          List.of(
              messageProperties.getAdminConfigDurationNumberRule(),
              messageProperties.getAdminConfigDurationUnitHint(),
              messageProperties.getAdminConfigRuleDurationNoMinimum());
      case EMAIL_QUEUE_CLEANUP_INTERVAL, EMAIL_QUEUE_CLEANUP_MINIMUM_AGE ->
          List.of(
              messageProperties.getAdminQueueCleanupMinimumRule(),
              messageProperties.getAdminConfigDurationUnitHint());
      case ATTACHMENT_CLEANUP_INTERVAL, ATTACHMENT_CLEANUP_MINIMUM_AGE ->
          List.of(
              messageProperties.getAdminAttachmentCleanupDurationRule(),
              messageProperties.getAdminConfigDurationUnitHint());
      case EMAIL_QUEUE_SENT_LIVE_DURATION ->
          List.of(
              messageProperties.getAdminConfigDurationNumberRule(),
              messageProperties.getAdminConfigDurationUnitHint(),
              messageProperties.getAdminConfigValidationPositiveDuration());
      case VERIFICATION_TOKEN_VALID_DURATION,
          VERIFICATION_TOKEN_LIVE_DURATION,
          PASSWORD_RESET_TOKEN_VALID_DURATION,
          PASSWORD_RESET_TOKEN_LIVE_DURATION ->
          List.of(
              messageProperties.getAdminConfigDurationNumberRule(),
              messageProperties.getAdminConfigDurationUnitHint(),
              messageProperties.getAdminConfigValidationDurationMinimum(
                  configEntry.getMinimumTokenDuration().toMinutes()));
    };
  }

  private void saveConfigValues() {
    if (!validateVisibleInputs()) {
      return;
    }

    try {
      List<ConfigEntry> changedEntries = persistVisibleConfigValues();
      loadConfigValues();
      if (!changedEntries.isEmpty()) {
        log.info(
            "Configuration group stored: group={}, changedEntries={}",
            selectedGroup,
            changedEntries.size());
      }

      if (configurationChangedAction != null
          && (changedEntries.contains(ConfigEntry.SERVICE_NAME)
              || changedEntries.contains(ConfigEntry.MAINTENANCE_MODE))) {
        configurationChangedAction.run();
      }

      notifyConfigurationSaved(
          changedEntries.stream().filter(ConfigurationCatalog::requiresRestart).toList());
    } catch (Exception saveException) {
      log.error(
          "Configuration group update interrupted: group={}, individual entries may already be committed",
          selectedGroup,
          safeFailure(saveException));
      NotificationHelper.getInstance()
          .showTextNotification(
              messageProperties::getBaseFailedTitle,
              messageProperties::getBaseFailedMessage,
              -1,
              NotificationHelper.NotificationType.ERROR);
    }
  }

  private List<ConfigEntry> persistVisibleConfigValues() {
    List<ConfigEntry> changedEntries = new ArrayList<>();
    Map<ConfigEntry, String> smtpSettings = new LinkedHashMap<>();
    for (ConfigEntry configEntry : getVisibleConfigEntries()) {
      String submittedConfigValue = normalizeValue(configEntry, extractInputValue(configEntry));
      String previousConfigValue = configService.getForAdministration(configEntry);

      if (selectedGroup == AdminConfigGroup.SMTP) {
        smtpSettings.put(configEntry, submittedConfigValue);
      } else {
        configService.set(configEntry, submittedConfigValue);
      }

      if (!Objects.equals(previousConfigValue, submittedConfigValue)) {
        changedEntries.add(configEntry);
      }
    }

    if (!smtpSettings.isEmpty()) {
      configService.saveSmtpSettings(smtpSettings);
    }

    return changedEntries;
  }

  private void notifyConfigurationSaved(List<ConfigEntry> restartEntries) {
    NotificationHelper notificationHelper = NotificationHelper.getInstance();
    if (restartEntries.isEmpty()) {
      notificationHelper.showTextNotification(
          messageProperties::getBaseSuccessTitle,
          messageProperties::getAdminConfigSaveSuccess,
          NotificationHelper.NotificationType.SUCCESS);
      return;
    }

    notificationHelper.showTextNotificationWithDetails(
        messageProperties::getAdminConfigSaveSuccess,
        messageProperties::getAdminConfigRestartSaved,
        () -> restartEntries.stream().map(messageProperties::getAdminConfigEntryLabel).toList(),
        0,
        NotificationHelper.NotificationType.WARNING);
  }

  private boolean validateVisibleInputs() {
    ConfigEntry firstInvalidConfigEntry = null;
    String firstInvalidSubmittedValue = null;

    for (ConfigEntry configEntry : getVisibleConfigEntries()) {
      // Alle Felder markieren, die Meldung jedoch nur aus dem ersten Fehler bilden.
      if (!validateInput(configEntry) && firstInvalidConfigEntry == null) {
        firstInvalidConfigEntry = configEntry;
        firstInvalidSubmittedValue = extractInputValue(configEntry);
      }
    }

    if (firstInvalidConfigEntry != null) {
      log.debug("Configuration validation rejected field: key={}", firstInvalidConfigEntry.name());
      ConfigEntry invalidConfigEntry = firstInvalidConfigEntry;
      String invalidSubmittedValue = firstInvalidSubmittedValue;
      NotificationHelper.getInstance()
          .showTextNotification(
              messageProperties::getBaseFailedTitle,
              () -> validateValue(invalidConfigEntry, invalidSubmittedValue),
              NotificationHelper.NotificationType.ERROR);
    }

    return firstInvalidConfigEntry == null;
  }

  private boolean validateInput(ConfigEntry configEntry) {
    Component configInputComponent = configInputs.get(configEntry);
    if (configInputComponent == null) {
      return true;
    }

    clearValidationState(configInputComponent);

    String submittedConfigValue = extractInputValue(configEntry);
    String validationErrorMessage = validateValue(configEntry, submittedConfigValue);

    if (validationErrorMessage == null) {
      return true;
    }

    setValidationError(configInputComponent);
    return false;
  }

  private String validateUploadLimit(ConfigEntry entry, String value) {
    return switch (entry) {
      case MESSAGE_IMAGE_MAX_COUNT ->
          UploadLimits.validCount(value)
              ? null
              : messageProperties.getAdminConfigRuleInteger(
                  1, UploadLimits.MAX_ATTACHMENTS_PER_DRAFT);
      case MESSAGE_ATTACHMENT_DRAFT_BUDGET_FACTOR ->
          UploadLimits.validDraftBudgetFactor(value)
              ? null
              : messageProperties.getAdminConfigRuleInteger(
                  1, UploadLimits.MAX_DRAFT_BUDGET_FACTOR);
      default ->
          UploadLimits.valid(value)
              ? null
              : messageProperties.getAdminConfigRuleInteger(1, UploadLimits.MAX_MB);
    };
  }

  private String validateAttachmentCleanupDuration(String value) {
    return isValidCleanupDuration(value)
            && Duration.parse(value).compareTo(Duration.ofDays(365)) <= 0
        ? null
        : messageProperties.getAdminAttachmentCleanupDurationRule();
  }

  private String validateValue(ConfigEntry configEntry, String submittedConfigValue) {
    String trimmedConfigValue = submittedConfigValue == null ? "" : submittedConfigValue.trim();
    if (isNotificationRetention(configEntry) && trimmedConfigValue.isEmpty()) {
      return null;
    }

    return switch (configEntry) {
      case SERVICE_NAME -> validateServiceName(trimmedConfigValue);
      case BASE_URL ->
          !isValidHttpUrl(trimmedConfigValue)
              ? messageProperties.getAdminConfigValidationUrl()
              : null;
      case LOGIN_ATTEMPT_WINDOW_SECONDS -> validateLoginAttemptWindow(trimmedConfigValue);
      case REMEMBER_ME_DURATION, SESSION_TIMEOUT_SECONDS, EMAIL_QUEUE_RETRY_DELAY_SECONDS ->
          isInvalidPositiveInteger(trimmedConfigValue)
              ? messageProperties.getAdminConfigDurationInvalid()
              : null;
      case REMEMBER_ME_SECRET_KEY ->
          trimmedConfigValue.length() < SECRET_KEY_MIN_LENGTH
              ? messageProperties.getAdminConfigValidationSecretKey(SECRET_KEY_MIN_LENGTH)
              : null;
      case USER_AUTO_ABSENT_TIMEOUT ->
          !isValidSpringDuration(trimmedConfigValue)
              ? messageProperties.getAdminConfigValidationDuration()
              : null;
      case MESSAGE_IMAGE_UPLOAD_MIB,
          MESSAGE_FILE_UPLOAD_MB,
          AVATAR_IMAGE_UPLOAD_MIB,
          MESSAGE_IMAGE_MAX_COUNT,
          MESSAGE_ATTACHMENT_DRAFT_BUDGET_FACTOR ->
          validateUploadLimit(configEntry, trimmedConfigValue);
      case EMAIL_QUEUE_CLEANUP_INTERVAL, EMAIL_QUEUE_CLEANUP_MINIMUM_AGE ->
          isValidCleanupDuration(trimmedConfigValue)
              ? null
              : messageProperties.getAdminQueueCleanupMinimumRule();
      case ATTACHMENT_CLEANUP_INTERVAL, ATTACHMENT_CLEANUP_MINIMUM_AGE ->
          validateAttachmentCleanupDuration(trimmedConfigValue);
      case EMAIL_QUEUE_SENT_LIVE_DURATION -> validateQueueRetention(trimmedConfigValue);
      case VERIFICATION_TOKEN_VALID_DURATION,
          VERIFICATION_TOKEN_LIVE_DURATION,
          PASSWORD_RESET_TOKEN_VALID_DURATION,
          PASSWORD_RESET_TOKEN_LIVE_DURATION ->
          validateTokenDuration(configEntry, trimmedConfigValue);
      case LOGIN_ATTEMPTS_LIMIT,
          MAX_SESSIONS_PER_USER,
          SELF_DEACTIVATION_RETENTION_DAYS,
          EMAIL_QUEUE_CLEANUP_HISTORY_DAYS,
          ATTACHMENT_CLEANUP_HISTORY_DAYS,
          EMAIL_QUEUE_POOL_SIZE,
          EMAIL_QUEUE_CAPACITY,
          USER_NOTIFICATIONS_INBOX_RETENTION_DAYS,
          USER_NOTIFICATIONS_HISTORY_RETENTION_DAYS ->
          isInvalidPositiveInteger(trimmedConfigValue)
              ? messageProperties.getAdminConfigValidationMinOne()
              : null;
      case EMAIL_QUEUE_MAX_RETRY, SELF_DEACTIVATION_REMINDER_DAYS ->
          !isValidNonNegativeInteger(trimmedConfigValue)
              ? messageProperties.getAdminConfigValidationNonNegative()
              : null;
      case EMAIL_FROM, EMAIL_ADMIN ->
          !isValidEmail(trimmedConfigValue)
              ? messageProperties.getAdminConfigValidationEmail()
              : null;
      case MAIL_HOST ->
          isInvalidHost(trimmedConfigValue)
              ? messageProperties.getAdminConfigValidationHost()
              : null;
      case MAIL_PORT ->
          !isValidPort(trimmedConfigValue)
              ? messageProperties.getAdminConfigValidationPort()
              : null;
      case MAIL_SMTP_SSL_TRUST ->
          !isValidSslTrustValue(trimmedConfigValue)
              ? messageProperties.getAdminConfigValidationHost()
              : null;
      default -> null;
    };
  }

  private String validateLoginAttemptWindow(String configuredSecondsText) {
    return isInvalidPositiveInteger(configuredSecondsText)
            || Integer.parseInt(configuredSecondsText) > 86_400
        ? messageProperties.getAdminConfigDurationRule(86_400)
        : null;
  }

  private String validateServiceName(String trimmedConfigValue) {
    if (trimmedConfigValue.isBlank()) {
      return messageProperties.getAdminConfigValidationServiceName();
    }

    if (trimmedConfigValue.length() > SERVICE_NAME_MAX_LENGTH) {
      return messageProperties.getAdminConfigValidationServiceNameMax(SERVICE_NAME_MAX_LENGTH);
    }

    return null;
  }

  private String validateQueueRetention(String trimmedConfigValue) {
    if (!isValidSpringDuration(trimmedConfigValue)) {
      return messageProperties.getAdminConfigValidationDuration();
    }

    Duration queueRetentionDuration = DurationStyle.detectAndParse(trimmedConfigValue);
    return queueRetentionDuration.isZero() || queueRetentionDuration.isNegative()
        ? messageProperties.getAdminConfigValidationPositiveDuration()
        : null;
  }

  private String validateTokenDuration(ConfigEntry configEntry, String trimmedConfigValue) {
    Duration minimumTokenDuration = configEntry.getMinimumTokenDuration();
    if (!isValidSpringDuration(trimmedConfigValue)) {
      return messageProperties.getAdminConfigValidationTokenDuration(
          minimumTokenDuration.toMinutes());
    }

    return TokenDurationPolicy.meetsMinimumDuration(
            DurationStyle.detectAndParse(trimmedConfigValue), minimumTokenDuration)
        ? null
        : messageProperties.getAdminConfigValidationDurationMinimum(
            minimumTokenDuration.toMinutes());
  }

  private String normalizeValue(ConfigEntry configEntry, String submittedConfigValue) {
    String trimmedConfigValue = submittedConfigValue == null ? "" : submittedConfigValue.trim();

    if (DURATION_ENTRIES.contains(configEntry) && !trimmedConfigValue.isBlank()) {
      return DurationStyle.detectAndParse(trimmedConfigValue).toString();
    }

    return trimmedConfigValue;
  }

  private String extractInputValue(ConfigEntry configEntry) {
    Component configInputComponent = configInputs.get(configEntry);

    if (configInputComponent instanceof Switch settingSwitch) {
      return String.valueOf(settingSwitch.getValue());
    }

    if (configInputComponent instanceof CosmosDurationCustomField durationField) {
      String storedDurationValue = durationField.getValue();
      return storedDurationValue.isEmpty() && usesSecondsDuration(configEntry)
          ? configuredDefault(configEntry)
          : storedDurationValue;
    }

    if (configInputComponent instanceof IntegerField integerField) {
      Integer submittedIntegerValue = integerField.getValue();
      if (submittedIntegerValue != null) {
        return String.valueOf(submittedIntegerValue);
      }
      if (integerField
          .getDefaultValidator()
          .apply(null, new ValueContext(integerField))
          .isError()) {
        return "invalid";
      }
      return isNotificationRetention(configEntry) ? "" : configuredDefault(configEntry);
    }

    if (configInputComponent instanceof PasswordField passwordField) {
      return Objects.toString(passwordField.getValue(), "");
    }

    if (configInputComponent instanceof EmailField emailField) {
      return Objects.toString(emailField.getValue(), "");
    }

    if (configInputComponent instanceof TextField textField) {
      return Objects.toString(textField.getValue(), "");
    }

    return configEntry.getDefaultValueString();
  }

  private String configuredDefault(ConfigEntry configEntry) {
    String configuredDefaultValue = configService.getDefaultValue(configEntry);
    return configuredDefaultValue == null
        ? configEntry.getDefaultValueString()
        : configuredDefaultValue;
  }

  private boolean isSecretEntry(ConfigEntry configEntry) {
    return ConfigurationCatalog.secret(configEntry);
  }

  private boolean isFixedDayDuration(ConfigEntry configEntry) {
    return isNotificationRetention(configEntry)
        || configEntry == ConfigEntry.EMAIL_QUEUE_CLEANUP_HISTORY_DAYS
        || configEntry == ConfigEntry.ATTACHMENT_CLEANUP_HISTORY_DAYS
        || ConfigurationCatalog.group(configEntry) == AdminConfigGroup.ACCOUNT_MANAGEMENT;
  }

  private boolean isNotificationRetention(ConfigEntry configEntry) {
    return configEntry == ConfigEntry.USER_NOTIFICATIONS_INBOX_RETENTION_DAYS
        || configEntry == ConfigEntry.USER_NOTIFICATIONS_HISTORY_RETENTION_DAYS;
  }

  private String buildPlaceholder(ConfigEntry configEntry) {
    if (configEntry == ConfigEntry.REMEMBER_ME_SECRET_KEY) {
      return messageProperties.getAdminConfigPlaceholderSecretKey();
    }

    if (isNotificationRetention(configEntry)) {
      return messageProperties.getAdminConfigUnlimited();
    }

    String defaultValue = configuredDefault(configEntry);
    if (defaultValue.isEmpty()) {
      return messageProperties.getAdminConfigPlaceholderEmpty();
    }

    return isSecretEntry(configEntry)
        ? messageProperties.getAdminConfigDefaultConfidential()
        : defaultValue;
  }

  private String defaultLabel(ConfigEntry configEntry) {
    return isNotificationRetention(configEntry)
        ? messageProperties.getAdminConfigInitialValue()
        : messageProperties.getAdminConfigDefault();
  }

  private String defaultDisplayValue(ConfigEntry configEntry) {
    String defaultValue = configuredDefault(configEntry);
    if (configInputs.get(configEntry) instanceof CosmosDurationCustomField durationField) {
      return durationField.displayStoredValue(defaultValue);
    }
    if (UploadLimits.isSizeEntry(configEntry)) {
      return defaultValue + " MB";
    }

    String displayValue = defaultValue;
    if (defaultValue.isEmpty()) {
      displayValue = messageProperties.getAdminConfigDefaultEmpty();
    } else if (isSecretEntry(configEntry)) {
      displayValue = messageProperties.getAdminConfigDefaultConfidential();
    }

    return displayValue;
  }

  private void installValidationResetListener(Component configInputComponent) {
    if (configInputComponent instanceof CosmosDurationCustomField durationField) {
      durationField.addInputChangeListener(() -> clearValidationState(durationField));
    } else if (configInputComponent instanceof EmailField emailField) {
      emailField.addValueChangeListener(event -> clearValidationState(emailField));
    } else if (configInputComponent instanceof PasswordField passwordField) {
      passwordField.addValueChangeListener(event -> clearValidationState(passwordField));
    } else if (configInputComponent instanceof TextField textField) {
      textField.addValueChangeListener(event -> clearValidationState(textField));
    } else if (configInputComponent instanceof IntegerField integerField) {
      integerField.addValueChangeListener(event -> clearValidationState(integerField));
    } else if (configInputComponent instanceof Switch settingSwitch) {
      settingSwitch.addValueChangeListener(event -> clearValidationState(settingSwitch));
    }
  }

  private void clearValidationState(Component configInputComponent) {
    if (configInputComponent instanceof HasValidation validationInput) {
      validationInput.setInvalid(false);
      validationInput.setErrorMessage(null);
    }
  }

  private void setValidationError(Component configInputComponent) {
    if (configInputComponent instanceof HasValidation validationInput) {
      validationInput.setErrorMessage(null);
      validationInput.setInvalid(true);
    }
  }

  private boolean isValidCleanupDuration(String durationValue) {
    try {
      return Duration.parse(durationValue).compareTo(Duration.ofMinutes(1)) >= 0;
    } catch (RuntimeException _) {
      return false;
    }
  }

  private boolean isBooleanLikeEntry(ConfigEntry configEntry, Object defaultValue) {
    return defaultValue instanceof Boolean || configEntry == ConfigEntry.MAIL_DEBUG;
  }

  private boolean isEmailEntry(ConfigEntry configEntry) {
    return configEntry == ConfigEntry.EMAIL_FROM || configEntry == ConfigEntry.EMAIL_ADMIN;
  }

  private boolean isValidHttpUrl(String urlText) {
    if (urlText == null || urlText.isBlank()) {
      return false;
    }

    try {
      URI uri = new URI(urlText);
      return uri.getScheme() != null
          && uri.getHost() != null
          && ("http".equalsIgnoreCase(uri.getScheme())
              || "https".equalsIgnoreCase(uri.getScheme()));
    } catch (URISyntaxException _) {
      return false;
    }
  }

  private boolean isValidSpringDuration(String durationText) {
    if (durationText == null) {
      return false;
    }

    String trimmedConfigValue = durationText.trim();
    if (trimmedConfigValue.isBlank()) {
      return false;
    }

    if (DURATION_NUMBER_ONLY_PATTERN.matcher(trimmedConfigValue).matches()) {
      return false;
    }

    try {
      DurationStyle.detectAndParse(trimmedConfigValue);
      return true;
    } catch (IllegalArgumentException _) {
      return false;
    }
  }

  private boolean isInvalidPositiveInteger(String integerText) {
    try {
      return Integer.parseInt(integerText) < 1;
    } catch (NumberFormatException _) {
      return true;
    }
  }

  private boolean isValidNonNegativeInteger(String integerText) {
    try {
      return Integer.parseInt(integerText) >= 0;
    } catch (NumberFormatException _) {
      return false;
    }
  }

  private boolean isValidEmail(String emailAddress) {
    return emailAddress != null && SMTP_EMAIL_PATTERN.matcher(emailAddress).matches();
  }

  private boolean isInvalidHost(String hostName) {
    return hostName == null
        || hostName.isBlank()
        || hostName.contains("://")
        || hostName.contains("/")
        || hostName.contains(" ");
  }

  private boolean isValidPort(String portText) {
    try {
      int port = Integer.parseInt(portText);
      return port >= 1 && port <= 65535;
    } catch (NumberFormatException _) {
      return false;
    }
  }

  private boolean isValidSslTrustValue(String sslTrustValue) {
    if (sslTrustValue == null || sslTrustValue.isBlank()) {
      return false;
    }

    if ("*".equals(sslTrustValue.trim())) {
      return true;
    }

    // Das Komma ist hier ein wörtliches Trennzeichen für die Hostliste, kein komplexes
    // Regex-Muster.
    String[] trustedHostNames = sslTrustValue.split(",");
    for (String trustedHostName : trustedHostNames) {
      if (isInvalidHost(trustedHostName.trim())) {
        return false;
      }
    }
    return true;
  }
}
