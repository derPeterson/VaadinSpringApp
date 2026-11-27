package de.derpeterson.app.views.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasValidation;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.checkbox.Switch;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.dom.Node;
import com.vaadin.flow.server.VaadinSession;
import de.derpeterson.app.config.AdminConfigGroup;
import de.derpeterson.app.config.ConfigurationCatalog;
import de.derpeterson.app.helper.ui.NotificationHelper;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.model.enums.ConfigEntry;
import de.derpeterson.app.service.ConfigService;
import de.derpeterson.app.service.EmailQueueCleanupService;
import de.derpeterson.app.ui.components.AdminSidePanelDialog;
import de.derpeterson.app.ui.components.ConfigInfoButton;
import de.derpeterson.app.ui.components.CosmosDurationCustomField;
import de.derpeterson.app.ui.components.CosmosDurationField;
import de.derpeterson.app.views.admin.AdminConfigurationSection.QueueTab;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

/** Group identity and language-refresh lifecycle; no application, database or browser. */
class AdminConfigurationGroupTest {
  private final CustomI18NProvider i18nProvider = new CustomI18NProvider();
  private final AtomicReference<Locale> localeReference = new AtomicReference<>(Locale.GERMAN);
  private UI testUi;
  private VaadinSession vaadinSession;
  private AdminConfigurationSection configurationSection;
  private ConfigService configService;

  @BeforeEach
  void setup() {
    testUi = new UI();
    UI.setCurrent(testUi);
    vaadinSession = mock(VaadinSession.class);
    when(vaadinSession.getLocale()).thenAnswer(ignored -> localeReference.get());
    when(vaadinSession.hasLock()).thenReturn(true);
    VaadinSession.setCurrent(vaadinSession);
    configService = mock(ConfigService.class);
    when(configService.canAdminister(any(ConfigEntry.class))).thenReturn(true);
    when(configService.getForAdministration(any(ConfigEntry.class)))
        .thenAnswer(call -> ((ConfigEntry) call.getArgument(0)).getDefaultValueString());
    configurationSection =
        new AdminConfigurationSection(new MessageProperties(i18nProvider), configService, () -> {});
  }

  @AfterEach
  void cleanup() {
    UI.setCurrent(null);
    VaadinSession.setCurrent(null);
    configurationSection = null;
    testUi = null;
    vaadinSession = null;
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void cleanupHistoryDateFiltersEnableTimeAfterADateAndIncludeTheEntireDay(String language) {
    localeReference.set(Locale.forLanguageTag(language));
    MessageProperties messages = new MessageProperties(i18nProvider);
    AdminMailQueueCleanupHistory history =
        new AdminMailQueueCleanupHistory(messages, mock(EmailQueueCleanupService.class));
    AdminDateTimeFilter fromField =
        (AdminDateTimeFilter) ReflectionTestUtils.getField(history, "fromField");
    AdminDateTimeFilter untilField =
        (AdminDateTimeFilter) ReflectionTestUtils.getField(history, "untilField");
    LocalDate cleanupDate = LocalDate.of(2026, 11, 23);

    for (AdminDateTimeFilter field : List.of(fromField, untilField)) {
      assertEquals(
          messages.getRegistrationBirthDatePlaceholder(), field.datePicker.getPlaceholder());
      assertFalse(field.timePicker.getPlaceholder().isBlank());
      assertFalse(field.timePicker.isEnabled());
      field.datePicker.setValue(cleanupDate);
      assertTrue(field.timePicker.isEnabled());
    }
    assertEquals(cleanupDate.atStartOfDay(), fromField.getValue());
    assertEquals(cleanupDate.atTime(23, 59), untilField.getValue());

    untilField.timePicker.setValue(LocalTime.of(10, 17));
    assertEquals(cleanupDate.atTime(10, 17), untilField.getValue());
    untilField.datePicker.clear();
    assertFalse(untilField.timePicker.isEnabled());
    assertTrue(untilField.timePicker.isEmpty());
    assertNull(untilField.getValue());
  }

  @Test
  void cleanupSettingsAreVisibleOnlyWithTheirAdministrativePermission() {
    configurationSection.showGroup(AdminConfigGroup.QUEUE);
    assertTrue(
        visibleEntries()
            .containsAll(
                List.of(
                    ConfigEntry.EMAIL_QUEUE_CLEANUP_ENABLED,
                    ConfigEntry.EMAIL_QUEUE_CLEANUP_INTERVAL,
                    ConfigEntry.EMAIL_QUEUE_CLEANUP_MINIMUM_AGE)));

    when(configService.canAdminister(any(ConfigEntry.class))).thenReturn(false);
    configurationSection.showGroup(AdminConfigGroup.GENERAL);
    configurationSection.showGroup(AdminConfigGroup.QUEUE);

    assertEquals(
        List.of(
            ConfigEntry.EMAIL_QUEUE_POOL_SIZE,
            ConfigEntry.EMAIL_QUEUE_CAPACITY,
            ConfigEntry.EMAIL_QUEUE_MAX_RETRY,
            ConfigEntry.EMAIL_QUEUE_RETRY_DELAY_SECONDS,
            ConfigEntry.EMAIL_QUEUE_SENT_LIVE_DURATION),
        visibleEntries());
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void allConfigurationDurationsUseTheNativeFieldAndKeepTheirAccessibleLabels(String language) {
    localeReference.set(Locale.forLanguageTag(language));
    configurationSection.refreshTexts();
    Map<?, ?> configInputsByEntry = getConfigInputsByEntry();
    Set<ConfigEntry> expectedEntries =
        Set.of(
            ConfigEntry.REMEMBER_ME_DURATION,
            ConfigEntry.SESSION_TIMEOUT_SECONDS,
            ConfigEntry.LOGIN_ATTEMPT_WINDOW_SECONDS,
            ConfigEntry.EMAIL_QUEUE_RETRY_DELAY_SECONDS,
            ConfigEntry.USER_AUTO_ABSENT_TIMEOUT,
            ConfigEntry.VERIFICATION_TOKEN_VALID_DURATION,
            ConfigEntry.VERIFICATION_TOKEN_LIVE_DURATION,
            ConfigEntry.PASSWORD_RESET_TOKEN_VALID_DURATION,
            ConfigEntry.PASSWORD_RESET_TOKEN_LIVE_DURATION,
            ConfigEntry.EMAIL_QUEUE_SENT_LIVE_DURATION,
            ConfigEntry.EMAIL_QUEUE_CLEANUP_INTERVAL,
            ConfigEntry.EMAIL_QUEUE_CLEANUP_MINIMUM_AGE,
            ConfigEntry.EMAIL_QUEUE_CLEANUP_HISTORY_DAYS,
            ConfigEntry.ATTACHMENT_CLEANUP_HISTORY_DAYS,
            ConfigEntry.ATTACHMENT_CLEANUP_INTERVAL,
            ConfigEntry.ATTACHMENT_CLEANUP_MINIMUM_AGE,
            ConfigEntry.SELF_DEACTIVATION_RETENTION_DAYS,
            ConfigEntry.SELF_DEACTIVATION_REMINDER_DAYS,
            ConfigEntry.USER_NOTIFICATIONS_INBOX_RETENTION_DAYS,
            ConfigEntry.USER_NOTIFICATIONS_HISTORY_RETENTION_DAYS);
    assertEquals(
        expectedEntries,
        configInputsByEntry.entrySet().stream()
            .filter(entry -> entry.getValue() instanceof CosmosDurationCustomField)
            .map(Map.Entry::getKey)
            .collect(Collectors.toSet()));
    for (ConfigEntry configEntry : expectedEntries) {
      CosmosDurationCustomField durationField =
          (CosmosDurationCustomField) configInputsByEntry.get(configEntry);
      String labelId = "config-label-" + configEntry.name().toLowerCase(Locale.ROOT);
      assertEquals(labelId, durationField.getAriaLabelledBy().orElseThrow());
      assertEquals(
          labelId,
          durationField
              .getChildren()
              .findFirst()
              .orElseThrow()
              .getElement()
              .getAttribute("aria-labelledby"));
    }
  }

  @Test
  void queueTabsPreserveDraftAndAutomationOnlyControlsItsTwoTimeFields() {
    EmailQueueCleanupService cleanupService = mock(EmailQueueCleanupService.class);
    when(cleanupService.canManageCleanup()).thenReturn(true);
    configurationSection.configureMailQueueCleanup(cleanupService);
    configurationSection.showGroup(AdminConfigGroup.QUEUE);
    TabSheet queueTabSheet =
        (TabSheet) ReflectionTestUtils.getField(configurationSection, "queueTabSheet");
    Map<?, ?> inputs = getConfigInputsByEntry();
    Switch automaticCleanupSwitch = (Switch) inputs.get(ConfigEntry.EMAIL_QUEUE_CLEANUP_ENABLED);
    CosmosDurationCustomField intervalField =
        (CosmosDurationCustomField) inputs.get(ConfigEntry.EMAIL_QUEUE_CLEANUP_INTERVAL);
    CosmosDurationCustomField historyField =
        (CosmosDurationCustomField) inputs.get(ConfigEntry.EMAIL_QUEUE_CLEANUP_HISTORY_DAYS);
    BigDecimalField intervalInput =
        (BigDecimalField) durationMember(intervalField, "preciseDurationBigDecimalField");
    IntegerField historyInput =
        (IntegerField) durationMember(historyField, "durationAmountIntegerField");

    assertEquals(2, queueTabSheet.getTabCount());
    queueTabSheet.setSelectedIndex(1);
    assertFalse(intervalInput.isEnabled());
    assertTrue(historyInput.isEnabled());
    automaticCleanupSwitch.setValue(true);
    assertTrue(intervalInput.isEnabled());
    historyField.setValue("45");
    queueTabSheet.setSelectedIndex(1);
    queueTabSheet.setSelectedIndex(0);
    assertEquals("45", historyField.getValue());
    assertTrue(configurationSection.hasUnsavedChanges());
    automaticCleanupSwitch.setValue(false);
    assertFalse(intervalInput.isEnabled());
    assertEquals("PT15M", intervalField.getValue());
  }

  @Test
  void ordinaryAdminHasOnlyTheGeneralQueueTab() {
    when(configService.canAdminister(any(ConfigEntry.class))).thenReturn(false);
    configurationSection.showGroup(AdminConfigGroup.QUEUE);
    TabSheet queueTabSheet =
        (TabSheet) ReflectionTestUtils.getField(configurationSection, "queueTabSheet");
    assertEquals(1, queueTabSheet.getTabCount());
    assertEquals(5, visibleEntries().size());
    assertSettingCountBadge(5);
  }

  @Test
  void revokedCleanupPermissionPreventsRestoringTheAssistantsTab() {
    EmailQueueCleanupService emailQueueCleanupService = mock(EmailQueueCleanupService.class);
    when(emailQueueCleanupService.canManageCleanup()).thenReturn(true);
    configurationSection.configureMailQueueCleanup(emailQueueCleanupService);
    configurationSection.showGroup(AdminConfigGroup.QUEUE);
    configurationSection.selectQueueTab(QueueTab.ASSISTANTS);
    assertEquals(QueueTab.ASSISTANTS, configurationSection.getSelectedQueueTab());

    when(emailQueueCleanupService.canManageCleanup()).thenReturn(false);
    configurationSection.showGroup(AdminConfigGroup.QUEUE);
    configurationSection.selectQueueTab(QueueTab.ASSISTANTS);

    assertEquals(QueueTab.GENERAL, configurationSection.getSelectedQueueTab());
    assertSettingCountBadge(5);
    verify(configService, never()).set(any(ConfigEntry.class), anyString());
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void settingCountFollowsActiveQueueTabAndLanguageWithoutChangingDrafts(String languageCode) {
    localeReference.set(Locale.forLanguageTag(languageCode));
    EmailQueueCleanupService emailQueueCleanupService = mock(EmailQueueCleanupService.class);
    when(emailQueueCleanupService.canManageCleanup()).thenReturn(true);
    configurationSection.configureMailQueueCleanup(emailQueueCleanupService);
    configurationSection.showGroup(AdminConfigGroup.QUEUE);
    TabSheet queueTabSheet =
        (TabSheet) ReflectionTestUtils.getField(configurationSection, "queueTabSheet");
    assertSettingCountBadge(5);

    queueTabSheet.setSelectedIndex(1);
    assertSettingCountBadge(4);
    localeReference.set(languageCode.equals("de") ? Locale.ENGLISH : Locale.GERMAN);
    configurationSection.refreshTexts();
    assertSettingCountBadge(4);
    assertFalse(configurationSection.hasUnsavedChanges());

    queueTabSheet.setSelectedIndex(0);
    assertSettingCountBadge(5);
    configurationSection.showGroup(AdminConfigGroup.NOTIFICATIONS);
    assertSettingCountBadge(2);
    verify(configService, never()).set(any(ConfigEntry.class), anyString());
  }

  private void assertSettingCountBadge(int expectedSettingCount) {
    Badge settingCountBadge =
        (Badge) ReflectionTestUtils.getField(configurationSection, "currentGroupSettingCountBadge");
    MessageProperties messageProperties =
        MessageProperties.forLocale(i18nProvider, localeReference.get());
    assertEquals(
        messageProperties.getAdminConfigSettingsCount(expectedSettingCount),
        settingCountBadge.getText());
  }

  @Test
  void notificationGroupContainsTwoPositiveDaySettingsAndSavesThemIndependently() {
    configurationSection.showGroup(AdminConfigGroup.NOTIFICATIONS);

    assertEquals(
        List.of(
            ConfigEntry.USER_NOTIFICATIONS_INBOX_RETENTION_DAYS,
            ConfigEntry.USER_NOTIFICATIONS_HISTORY_RETENTION_DAYS),
        visibleEntries());
    Map<?, ?> configInputsByEntry = getConfigInputsByEntry();
    IntegerField inbox =
        (IntegerField)
            durationMember(
                configInputsByEntry.get(ConfigEntry.USER_NOTIFICATIONS_INBOX_RETENTION_DAYS),
                "durationAmountIntegerField");
    IntegerField history =
        (IntegerField)
            durationMember(
                configInputsByEntry.get(ConfigEntry.USER_NOTIFICATIONS_HISTORY_RETENTION_DAYS),
                "durationAmountIntegerField");

    assertEquals(180, inbox.getValue());
    assertEquals(365, history.getValue());
    inbox.setValue(0);
    ReflectionTestUtils.invokeMethod(configurationSection, "saveConfigValues");

    assertTrue(inbox.isInvalid());
    verify(configService, never()).set(any(), anyString());
    inbox.setValue(30);
    history.setValue(14);
    ReflectionTestUtils.invokeMethod(configurationSection, "saveConfigValues");

    verify(configService).set(ConfigEntry.USER_NOTIFICATIONS_INBOX_RETENTION_DAYS, "30");
    verify(configService).set(ConfigEntry.USER_NOTIFICATIONS_HISTORY_RETENTION_DAYS, "14");
    de.derpeterson.app.helper.ui.NotificationHelper.getInstance().closeAndClearAllNotifications();
  }

  @Test
  void accountManagementUsesFixedDayFieldsAndKeepsZeroReminderValid() {
    configurationSection.showGroup(AdminConfigGroup.ACCOUNT_MANAGEMENT);
    assertEquals(
        List.of(
            ConfigEntry.SELF_DEACTIVATION_RETENTION_DAYS,
            ConfigEntry.SELF_DEACTIVATION_REMINDER_DAYS),
        visibleEntries());
    Map<?, ?> configInputsByEntry = getConfigInputsByEntry();
    CosmosDurationCustomField retentionDurationField =
        (CosmosDurationCustomField)
            configInputsByEntry.get(ConfigEntry.SELF_DEACTIVATION_RETENTION_DAYS);
    CosmosDurationCustomField reminderDurationField =
        (CosmosDurationCustomField)
            configInputsByEntry.get(ConfigEntry.SELF_DEACTIVATION_REMINDER_DAYS);
    IntegerField retentionIntegerField =
        (IntegerField) durationMember(retentionDurationField, "durationAmountIntegerField");
    IntegerField reminderIntegerField =
        (IntegerField) durationMember(reminderDurationField, "durationAmountIntegerField");
    assertTrue(
        retentionDurationField
            .getChildren()
            .findFirst()
            .orElseThrow()
            .hasClassName("cosmos-duration-fixed-unit"));
    assertEquals(1, retentionIntegerField.getMin());
    assertEquals(0, reminderIntegerField.getMin());
    assertEquals("Tage", retentionIntegerField.getSuffixComponent().getElement().getText());
    assertNotEquals("Unbegrenzt", retentionIntegerField.getPlaceholder());

    reminderDurationField.setValue("0");
    ReflectionTestUtils.invokeMethod(configurationSection, "saveConfigValues");
    verify(configService).set(ConfigEntry.SELF_DEACTIVATION_REMINDER_DAYS, "0");
    assertFalse(reminderDurationField.isInvalid());
    NotificationHelper.getInstance().closeAndClearAllNotifications();
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(strings = {"de", "en"})
  void emptyNotificationRetentionStaysEmptyAfterSaveReloadAndLanguageChange(String language) {
    localeReference.set(Locale.forLanguageTag(language));
    EnumMap<ConfigEntry, String> stored =
        new java.util.EnumMap<ConfigEntry, String>(ConfigEntry.class);
    when(configService.getForAdministration(any()))
        .thenAnswer(call -> {
          ConfigEntry entry = call.getArgument(0);
          return stored.getOrDefault(entry, entry.getDefaultValueString());
        });
    doAnswer(
            call -> {
              stored.put(call.getArgument(0), call.getArgument(1));
              return null;
            })
        .when(configService)
        .set(any(), anyString());
    configurationSection.showGroup(AdminConfigGroup.NOTIFICATIONS);
    configurationSection.refreshTexts();
    Map<?, ?> configInputsByEntry = getConfigInputsByEntry();
    IntegerField inbox =
        (IntegerField)
            durationMember(
                configInputsByEntry.get(ConfigEntry.USER_NOTIFICATIONS_INBOX_RETENTION_DAYS),
                "durationAmountIntegerField");
    IntegerField history =
        (IntegerField)
            durationMember(
                configInputsByEntry.get(ConfigEntry.USER_NOTIFICATIONS_HISTORY_RETENTION_DAYS),
                "durationAmountIntegerField");
    inbox.clear();
    history.clear();
    MessageProperties messages = MessageProperties.forLocale(i18nProvider, localeReference.get());

    assertEquals(messages.getAdminConfigUnlimited(), inbox.getPlaceholder());
    assertEquals(messages.getAdminConfigUnlimited(), history.getPlaceholder());
    ReflectionTestUtils.invokeMethod(configurationSection, "saveConfigValues");

    assertFalse(inbox.isInvalid());
    assertFalse(history.isInvalid());
    assertEquals("", stored.get(ConfigEntry.USER_NOTIFICATIONS_INBOX_RETENTION_DAYS));
    assertEquals("", stored.get(ConfigEntry.USER_NOTIFICATIONS_HISTORY_RETENTION_DAYS));
    assertNull(inbox.getValue());
    assertNull(history.getValue());
    localeReference.set(language.equals("de") ? Locale.ENGLISH : Locale.GERMAN);
    configurationSection.refreshTexts();
    ReflectionTestUtils.invokeMethod(configurationSection, "loadConfigValues");

    assertNull(inbox.getValue());
    assertNull(history.getValue());
    assertEquals(
        MessageProperties.forLocale(i18nProvider, localeReference.get()).getAdminConfigUnlimited(),
        inbox.getPlaceholder());
    fieldHelpButton(ConfigEntry.USER_NOTIFICATIONS_INBOX_RETENTION_DAYS).click();
    AdminSidePanelDialog panel = fieldHelpPanel();
    String content = panel.getElement().getTextRecursively();
    MessageProperties translated = MessageProperties.forLocale(i18nProvider, localeReference.get());

    assertTrue(panel.isOpened());
    assertTrue(content.contains(translated.getAdminConfigRuleEmptyUnlimited()));
    assertFalse(content.contains(translated.getAdminConfigRuleEmptyUsesDefault()));
    de.derpeterson.app.helper.ui.NotificationHelper.getInstance().closeAndClearAllNotifications();
  }

  @Test
  void smtpGroupContainsOnlyTheSupportedTransportSettings() {
    configurationSection.showGroup(AdminConfigGroup.SMTP);

    assertEquals(
        List.of(
            ConfigEntry.MAIL_HOST,
            ConfigEntry.MAIL_PORT,
            ConfigEntry.MAIL_USERNAME,
            ConfigEntry.MAIL_PASSWORD,
            ConfigEntry.MAIL_SMTP_AUTH,
            ConfigEntry.MAIL_SMTP_STARTTLS_ENABLE,
            ConfigEntry.MAIL_SMTP_SSL_ENABLE,
            ConfigEntry.MAIL_SMTP_SSL_TRUST,
            ConfigEntry.MAIL_DEBUG),
        visibleEntries());
  }

  @Test
  void typedSelectionKeepsDefaultAndTokenFieldsAndIgnoresNull() {
    assertEquals(AdminConfigGroup.GENERAL, selectedGroup());
    assertEquals(
        List.of(ConfigEntry.SERVICE_NAME, ConfigEntry.COPYRIGHT_TEXT, ConfigEntry.BASE_URL),
        visibleEntries());
    configurationSection.showGroup(AdminConfigGroup.TOKENS);
    List<ConfigEntry> tokenEntries =
        List.of(
            ConfigEntry.VERIFICATION_TOKEN_VALID_DURATION,
            ConfigEntry.VERIFICATION_TOKEN_LIVE_DURATION,
            ConfigEntry.PASSWORD_RESET_TOKEN_VALID_DURATION,
            ConfigEntry.PASSWORD_RESET_TOKEN_LIVE_DURATION);

    assertEquals(tokenEntries, visibleEntries());
    configurationSection.showGroup(null);

    assertEquals(AdminConfigGroup.TOKENS, selectedGroup());
    assertEquals(tokenEntries, visibleEntries());
    configurationSection.showGroup(AdminConfigGroup.GENERAL);

    assertEquals(
        List.of(ConfigEntry.SERVICE_NAME, ConfigEntry.COPYRIGHT_TEXT, ConfigEntry.BASE_URL),
        visibleEntries());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(strings = {"de", "en"})
  void allTimeSpanFieldsPreserveValuesMinimumsAndUnsavedUnitChanges(String language) {
    localeReference.set(Locale.forLanguageTag(language));
    configurationSection.refreshTexts();
    Map<?, ?> configInputsByEntry = getConfigInputsByEntry();
    for (ConfigEntry entry :
        new ConfigEntry[] {
          ConfigEntry.USER_AUTO_ABSENT_TIMEOUT, ConfigEntry.VERIFICATION_TOKEN_VALID_DURATION,
          ConfigEntry.VERIFICATION_TOKEN_LIVE_DURATION,
              ConfigEntry.PASSWORD_RESET_TOKEN_VALID_DURATION,
          ConfigEntry.PASSWORD_RESET_TOKEN_LIVE_DURATION, ConfigEntry.EMAIL_QUEUE_SENT_LIVE_DURATION
        }) {
      CosmosDurationCustomField cosmosDurationField =
          (CosmosDurationCustomField) configInputsByEntry.get(entry);
      cosmosDurationField.setValue("PT90.123456789S");

      assertEquals("PT1M30.123456789S", cosmosDurationField.getValue());
      assertTrue(cosmosDurationField.getEquivalentValue().contains("123456789"));
      cosmosDurationField.setValue("PT9223372036854775807.999999999S");

      assertEquals("PT2562047788015215H30M7.999999999S", cosmosDurationField.getValue());
      cosmosDurationField.setValue("PT2H");
      @SuppressWarnings("unchecked")
      Select<CosmosDurationField.Unit> durationUnitSelect =
          (Select<CosmosDurationField.Unit>)
              durationMember(cosmosDurationField, "durationUnitSelect");
      durationUnitSelect.setValue(CosmosDurationField.Unit.MINUTES);

      assertEquals("PT2M", cosmosDurationField.getValue());
      BigDecimalField amount =
          (BigDecimalField) durationMember(cosmosDurationField, "preciseDurationBigDecimalField");
      amount.setValue(new BigDecimal("0.5"));

      assertEquals("PT30S", cosmosDurationField.getValue());
      String error =
          ReflectionTestUtils.invokeMethod(
              configurationSection, "validateValue", entry, cosmosDurationField.getValue());
      if (entry.getMinimumTokenDuration() != null) {
        assertNotNull(error);
      } else {
        assertNull(error);
      }
      amount.clear();

      assertEquals(
          "", ReflectionTestUtils.invokeMethod(configurationSection, "extractInputValue", entry));
      assertNotNull(
          ReflectionTestUtils.invokeMethod(configurationSection, "validateValue", entry, ""));
    }
    verify(configService, never()).set(any(), anyString());
  }

  @Test
  void timeSpanSavingUsesExistingIsoFormatAndRejectsInvalidPrecision() {
    configurationSection.showGroup(AdminConfigGroup.TOKENS);
    Map<?, ?> configInputsByEntry = getConfigInputsByEntry();
    CosmosDurationCustomField cosmosDurationField =
        (CosmosDurationCustomField)
            configInputsByEntry.get(ConfigEntry.VERIFICATION_TOKEN_VALID_DURATION);
    BigDecimalField amount =
        (BigDecimalField) durationMember(cosmosDurationField, "preciseDurationBigDecimalField");
    cosmosDurationField.setValue("PT1S");
    amount.setValue(new BigDecimal("0.0000000001"));

    assertEquals("invalid", cosmosDurationField.getValue());
    ReflectionTestUtils.invokeMethod(configurationSection, "saveConfigValues");

    assertTrue(cosmosDurationField.isInvalid());
    verify(configService, never()).set(any(), anyString());
    amount.setValue(new BigDecimal("0.0000000002"));
    assertFalse(cosmosDurationField.isInvalid());
    assertEquals("", cosmosDurationField.getErrorMessage());
    assertEquals("invalid", cosmosDurationField.getValue());
    cosmosDurationField.setValue("PT90S");
    ReflectionTestUtils.invokeMethod(configurationSection, "saveConfigValues");

    verify(configService).set(ConfigEntry.VERIFICATION_TOKEN_VALID_DURATION, "PT1M30S");
    de.derpeterson.app.helper.ui.NotificationHelper.getInstance().closeAndClearAllNotifications();
  }

  @Test
  void sessionTimeoutSavesInSeconds() {
    configurationSection.showGroup(AdminConfigGroup.SECURITY);
    Map<?, ?> configInputsByEntry = getConfigInputsByEntry();
    CosmosDurationCustomField cosmosDurationField =
        (CosmosDurationCustomField) configInputsByEntry.get(ConfigEntry.SESSION_TIMEOUT_SECONDS);

    assertEquals("1800", cosmosDurationField.getValue());
    cosmosDurationField.setValue("10");
    ReflectionTestUtils.invokeMethod(configurationSection, "saveConfigValues");

    verify(configService).set(ConfigEntry.SESSION_TIMEOUT_SECONDS, "10");
    de.derpeterson.app.helper.ui.NotificationHelper.getInstance().closeAndClearAllNotifications();
  }

  @Test
  void restartWarningNamesOnlyTheChangedStartupSetting() {
    configurationSection.showGroup(AdminConfigGroup.SECURITY);
    Map<?, ?> configInputsByEntry = getConfigInputsByEntry();
    CosmosDurationCustomField timeout =
        (CosmosDurationCustomField) configInputsByEntry.get(ConfigEntry.SESSION_TIMEOUT_SECONDS);
    PasswordField key = (PasswordField) configInputsByEntry.get(ConfigEntry.REMEMBER_ME_SECRET_KEY);
    MessageProperties messages = new MessageProperties(i18nProvider);
    NotificationHelper notification = NotificationHelper.getInstance();
    try {
      timeout.setValue("120");
      ReflectionTestUtils.invokeMethod(configurationSection, "saveConfigValues");
      Supplier<?> ordinary =
          (Supplier<?>) ReflectionTestUtils.getField(notification, "messageSupplier");

      assertEquals(messages.getAdminConfigSaveSuccess(), ordinary.get());

      timeout.setValue("120");
      key.setValue("fixture-new-key");
      ReflectionTestUtils.invokeMethod(configurationSection, "saveConfigValues");
      Supplier<?> warning =
          (Supplier<?>) ReflectionTestUtils.getField(notification, "messageSupplier");

      assertEquals(messages.getAdminConfigRestartSaved(), warning.get());
      Component layout = (Component) ReflectionTestUtils.getField(notification, "textLayout");

      assertEquals(
          List.of(messages.getAdminConfigEntryRememberMeSecretKey()),
          layout
              .getElement()
              .getChildren()
              .filter(element -> "ul".equals(element.getTag()))
              .flatMap(Node::getChildren)
              .map(Element::getTextRecursively)
              .toList());
    } finally {
      notification.closeAndClearAllNotifications();
    }
  }

  @Test
  void fieldHelpSeparatesLiveTimingFromTheRestartWarning() {
    configurationSection.showGroup(AdminConfigGroup.SECURITY);
    MessageProperties messages = new MessageProperties(i18nProvider);
    AdminSidePanelDialog help =
        (AdminSidePanelDialog) ReflectionTestUtils.getField(configurationSection, "helpPanel");

    ReflectionTestUtils.invokeMethod(
        configurationSection, "openHelp", ConfigEntry.SESSION_TIMEOUT_SECONDS);
    String timeoutCopy = help.getElement().getTextRecursively();

    assertTrue(timeoutCopy.contains(messages.getAdminConfigEffectiveTitle()));
    assertTrue(timeoutCopy.contains(messages.getAdminConfigEffectiveSessionNew()));
    assertTrue(timeoutCopy.contains(messages.getAdminConfigEffectiveSessionExisting()));
    assertFalse(timeoutCopy.contains(messages.getAdminConfigRestartRequired()));

    ReflectionTestUtils.invokeMethod(
        configurationSection, "openHelp", ConfigEntry.REMEMBER_ME_SECRET_KEY);

    assertTrue(
        help.getElement().getTextRecursively().contains(messages.getAdminConfigRestartRequired()));
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(strings = {"de", "en"})
  void allConfigurationFieldsRenderLocalizedTimingNotes(String language) {
    localeReference.set(Locale.forLanguageTag(language));
    AdminSidePanelDialog help =
        (AdminSidePanelDialog) ReflectionTestUtils.getField(configurationSection, "helpPanel");
    for (ConfigEntry entry : ConfigEntry.values()) {
      ReflectionTestUtils.invokeMethod(configurationSection, "openHelp", entry);
      Component timing =
          help.getChildren()
              .filter(
                  child -> child.getElement().getClassList().contains("admin-help-effective-use"))
              .findFirst()
              .orElseThrow(() -> new AssertionError("Feldhilfe ohne Wirksamkeit: " + entry));
      List<String> notes =
          timing
              .getElement()
              .getChildren()
              .filter(element -> "ul".equals(element.getTag()))
              .flatMap(Node::getChildren)
              .map(Element::getTextRecursively)
              .toList();

      assertFalse(notes.isEmpty(), entry.name());
      assertTrue(
          notes.stream().noneMatch(note -> note.isBlank() || note.contains("effective_")),
          entry.name());
    }
  }

  @Test
  void durationConvertsExactlyAndRejectsOverflowWithoutSaving() {
    configurationSection.showGroup(AdminConfigGroup.SECURITY);
    Map<?, ?> configInputsByEntry = getConfigInputsByEntry();
    CosmosDurationCustomField cosmosDurationField =
        (CosmosDurationCustomField) configInputsByEntry.get(ConfigEntry.REMEMBER_ME_DURATION);
    IntegerField amount =
        (IntegerField) durationMember(cosmosDurationField, "durationAmountIntegerField");
    @SuppressWarnings("unchecked")
    Select<CosmosDurationField.Unit> durationUnitSelect =
        (Select<CosmosDurationField.Unit>)
            durationMember(cosmosDurationField, "durationUnitSelect");

    assertEquals(14, amount.getValue());
    assertEquals(CosmosDurationField.Unit.DAYS, durationUnitSelect.getValue());
    for (int seconds : new int[] {61, 3600, 1209600, Integer.MAX_VALUE}) {
      cosmosDurationField.setValue(Integer.toString(seconds));

      assertEquals(String.valueOf(seconds), cosmosDurationField.getValue());
    }
    cosmosDurationField.setValue("1209600");
    durationUnitSelect.setValue(CosmosDurationField.Unit.HOURS);

    assertEquals("50400", cosmosDurationField.getValue());
    amount.setValue(999999);
    ReflectionTestUtils.invokeMethod(configurationSection, "saveConfigValues");

    assertTrue(cosmosDurationField.isInvalid());
    verify(configService, never()).set(any(), anyString());
    amount.clear();

    assertEquals(
        "1209600",
        ReflectionTestUtils.invokeMethod(
            configurationSection, "extractInputValue", ConfigEntry.REMEMBER_ME_DURATION));
    de.derpeterson.app.helper.ui.NotificationHelper.getInstance().closeAndClearAllNotifications();
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(strings = {"de", "en"})
  void durationHelpShowsUnsavedValueAndConversionOnlyInsideHelp(String language) {
    localeReference.set(Locale.forLanguageTag(language));
    configurationSection.showGroup(AdminConfigGroup.SECURITY);
    configurationSection.refreshTexts();
    Map<?, ?> configInputsByEntry = getConfigInputsByEntry();
    CosmosDurationCustomField cosmosDurationField =
        (CosmosDurationCustomField) configInputsByEntry.get(ConfigEntry.REMEMBER_ME_DURATION);
    IntegerField amount =
        (IntegerField) durationMember(cosmosDurationField, "durationAmountIntegerField");
    amount.setValue(7);
    ReflectionTestUtils.invokeMethod(
        configurationSection, "openHelp", ConfigEntry.REMEMBER_ME_DURATION);
    AdminSidePanelDialog help =
        (AdminSidePanelDialog) ReflectionTestUtils.getField(configurationSection, "helpPanel");
    String copy = help.getElement().getTextRecursively();

    assertTrue(copy.contains(cosmosDurationField.getDisplayValue()));
    assertTrue(copy.contains(cosmosDurationField.getEquivalentValue()));
    assertFalse(
        cosmosDurationField
            .getElement()
            .getTextRecursively()
            .contains(cosmosDurationField.getEquivalentValue()));
    localeReference.set(language.equals("de") ? Locale.ENGLISH : Locale.GERMAN);
    configurationSection.refreshTexts();

    assertEquals(7, amount.getValue());
    assertTrue(
        help.getElement().getTextRecursively().contains(cosmosDurationField.getDisplayValue()));
    verify(configService, never()).set(any(), anyString());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "de,SECONDS",
    "en,SECONDS",
    "de,DAYS",
    "en,DAYS",
    "de,DURATION",
    "en,DURATION"
  })
  void clearedDurationFieldsKeepDefaultUnlimitedAndRequiredMeanings(
      String language, CosmosDurationField.Storage storage) {
    localeReference.set(Locale.forLanguageTag(language));
    MessageProperties messageProperties = new MessageProperties(i18nProvider);
    CosmosDurationCustomField cosmosDurationField =
        new CosmosDurationCustomField(messageProperties, storage);
    if (storage == CosmosDurationField.Storage.DURATION) {
      cosmosDurationField.setDefaultValue("PT15M");
      cosmosDurationField.setValue("PT30S");
      BigDecimalField amount =
          (BigDecimalField) durationMember(cosmosDurationField, "preciseDurationBigDecimalField");
      amount.clear();

      assertEquals(
          messageProperties.getAdminConfigDurationInvalid(), cosmosDurationField.getDisplayValue());
      assertEquals(
          messageProperties.getAdminConfigDurationInvalid(),
          cosmosDurationField.getEquivalentValue());
    } else {
      cosmosDurationField.setValue(storage == CosmosDurationField.Storage.DAYS ? "7" : "1209600");
      IntegerField amount =
          (IntegerField) durationMember(cosmosDurationField, "durationAmountIntegerField");
      amount.clear();
      if (storage == CosmosDurationField.Storage.DAYS) {
        assertEquals(
            messageProperties.getAdminConfigUnlimited(), cosmosDurationField.getDisplayValue());
        assertEquals(
            messageProperties.getAdminConfigUnlimited(), cosmosDurationField.getEquivalentValue());
      } else {
        assertEquals(
            messageProperties.getAdminConfigDurationDays(BigDecimal.valueOf(14)),
            cosmosDurationField.getDisplayValue());
        assertEquals(
            messageProperties.getAdminConfigDurationSeconds(BigDecimal.valueOf(1209600)),
            cosmosDurationField.getEquivalentValue());
      }
    }
    assertEquals("", cosmosDurationField.getValue());
    assertTrue(cosmosDurationField.isEmpty());
  }

  @Test
  void languageRefreshKeepsTheSelectedGroupAndUnsavedInput() {
    configurationSection.showGroup(AdminConfigGroup.SECURITY);
    List<ConfigEntry> securityEntries =
        List.of(
            ConfigEntry.REMEMBER_ME_DURATION,
            ConfigEntry.REMEMBER_ME_SECRET_KEY,
            ConfigEntry.LOGIN_ATTEMPTS_LIMIT,
            ConfigEntry.LOGIN_ATTEMPT_WINDOW_SECONDS,
            ConfigEntry.MAX_SESSIONS_PER_USER,
            ConfigEntry.SESSION_TIMEOUT_SECONDS,
            ConfigEntry.MAINTENANCE_MODE);

    assertEquals(securityEntries, visibleEntries());
    Map<?, ?> configInputsByEntry = getConfigInputsByEntry();
    PasswordField secretField =
        (PasswordField) configInputsByEntry.get(ConfigEntry.REMEMBER_ME_SECRET_KEY);
    secretField.setValue("edited-test-value");
    H2 title = (H2) ReflectionTestUtils.getField(configurationSection, "currentGroupTitle");
    String germanTitle =
        MessageProperties.forLocale(i18nProvider, Locale.GERMAN).getAdminConfigGroupSecurity();

    assertEquals(germanTitle, title.getText());

    localeReference.set(Locale.ENGLISH);
    configurationSection.refreshTexts();

    assertEquals(
        MessageProperties.forLocale(i18nProvider, Locale.ENGLISH).getAdminConfigGroupSecurity(),
        title.getText());
    assertNotEquals(germanTitle, title.getText());
    assertEquals(AdminConfigGroup.SECURITY, selectedGroup());
    assertEquals(securityEntries, visibleEntries());
    assertEquals("edited-test-value", secretField.getValue());

    localeReference.set(Locale.GERMAN);
    configurationSection.refreshTexts();

    assertEquals(germanTitle, title.getText());
    assertEquals(AdminConfigGroup.SECURITY, selectedGroup());
    assertEquals("edited-test-value", secretField.getValue());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(strings = {"de", "en"})
  void fieldHelpUsesConfiguredDefaultAndRefreshesLanguageWithoutSavingTheDraft(String language) {
    when(configService.getDefaultValue(ConfigEntry.SERVICE_NAME)).thenReturn("Configured default");
    when(configService.getDefaultValue(ConfigEntry.REMEMBER_ME_SECRET_KEY))
        .thenReturn("SecretDefault1!");
    localeReference.set(Locale.forLanguageTag(language));
    configurationSection.refreshTexts();
    MessageProperties messages = MessageProperties.forLocale(i18nProvider, localeReference.get());
    Map<?, ?> configInputsByEntry = getConfigInputsByEntry();
    TextField serviceName = (TextField) configInputsByEntry.get(ConfigEntry.SERVICE_NAME);
    serviceName.setValue("Unsaved draft");
    fieldHelpButton(ConfigEntry.SERVICE_NAME).click();
    AdminSidePanelDialog panel = fieldHelpPanel();
    String content = panel.getElement().getTextRecursively();

    assertTrue(panel.isOpened());
    assertEquals("Configured default", serviceName.getPlaceholder());
    PasswordField secretField =
        (PasswordField) configInputsByEntry.get(ConfigEntry.REMEMBER_ME_SECRET_KEY);
    assertEquals(messages.getAdminConfigPlaceholderSecretKey(), secretField.getPlaceholder());
    assertTrue(content.contains(messages.getAdminConfigDefault()));
    assertTrue(content.contains("Configured default"));
    assertTrue(content.contains(messages.getAdminConfigHelperServiceNameMax(30)));
    localeReference.set(language.equals("de") ? Locale.ENGLISH : Locale.GERMAN);
    configurationSection.refreshTexts();
    MessageProperties translated = MessageProperties.forLocale(i18nProvider, localeReference.get());

    assertEquals("Unsaved draft", serviceName.getValue());
    assertEquals(translated.getAdminConfigPlaceholderSecretKey(), secretField.getPlaceholder());
    assertTrue(panel.isOpened());
    assertTrue(
        panel.getElement().getTextRecursively().contains(translated.getAdminConfigDefault()));
    panel.close();

    configurationSection.showGroup(AdminConfigGroup.SECURITY);
    fieldHelpButton(ConfigEntry.REMEMBER_ME_SECRET_KEY).click();
    String secretHelp = panel.getElement().getTextRecursively();

    assertTrue(panel.isOpened());
    assertTrue(secretHelp.contains(translated.getAdminConfigDefaultConfidential()));
    assertFalse(secretHelp.contains("SecretDefault1!"));
    verify(configService, never()).set(any(ConfigEntry.class), anyString());
  }

  private AdminConfigGroup selectedGroup() {
    return (AdminConfigGroup) ReflectionTestUtils.getField(configurationSection, "selectedGroup");
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(strings = {"de", "en"})
  void everyFieldHelpKeepsRulesAndSafeDefaultsWithoutChangingConfiguration(String language) {
    localeReference.set(Locale.forLanguageTag(language));
    configurationSection.refreshTexts();
    MessageProperties messages = MessageProperties.forLocale(i18nProvider, localeReference.get());
    AdminSidePanelDialog panel = fieldHelpPanel();
    int checkedFields = 0;
    for (AdminConfigGroup group : AdminConfigGroup.values()) {
      if (group == AdminConfigGroup.EXTERNAL_LOGIN || group == AdminConfigGroup.TWO_FACTOR) {
        // Anbieter haben ein eigenes Panel ohne die generischen ConfigEntry-Feldhilfen.
        continue;
      }
      configurationSection.showGroup(group);
      for (Object value : visibleEntries()) {
        ConfigEntry entry = (ConfigEntry) value;
        fieldHelpButton(entry).click();

        assertTrue(panel.isOpened());
        String content = panel.getElement().getTextRecursively();

        assertTrue(content.contains(messages.getAdminConfigEntryLabel(entry)), entry.name());
        assertTrue(content.contains(messages.getAdminConfigEntryTooltip(entry)), entry.name());
        assertTrue(content.contains(messages.getAdminConfigGroupLabel(group)), entry.name());
        assertTrue(content.contains(messages.getAdminConfigInputRules()), entry.name());
        List<String> rules =
            ReflectionTestUtils.invokeMethod(configurationSection, "buildInputRules", entry);
        for (String rule : rules) {
          assertTrue(content.contains(rule), entry.name());
        }
        if (entry == ConfigEntry.COPYRIGHT_TEXT) {
          assertTrue(content.contains(messages.getAdminConfigHelpYear()));
          assertTrue(content.contains(messages.getAdminConfigHelpServiceName()));
        }
        if (entry == ConfigEntry.REMEMBER_ME_SECRET_KEY) {
          assertFalse(content.contains(entry.getDefaultValueString()));
          assertTrue(content.contains(messages.getAdminConfigDefaultConfidential()));
        }
        panel.close();
        checkedFields++;
      }
    }
    assertEquals(ConfigEntry.values().length, checkedFields);
    verify(configService, never()).set(any(ConfigEntry.class), anyString());
  }

  @ParameterizedTest
  @CsvSource({
    "de, MESSAGE_IMAGE_UPLOAD_MIB, 8, 8 MB",
    "en, MESSAGE_IMAGE_UPLOAD_MIB, 8, 8 MB",
    "de, MESSAGE_FILE_UPLOAD_MB, 15, 15 MB",
    "en, MESSAGE_FILE_UPLOAD_MB, 15, 15 MB",
    "de, AVATAR_IMAGE_UPLOAD_MIB, 6, 6 MB",
    "en, AVATAR_IMAGE_UPLOAD_MIB, 6, 6 MB",
    "de, MESSAGE_IMAGE_MAX_COUNT, 4, 4",
    "en, MESSAGE_IMAGE_MAX_COUNT, 4, 4",
    "de, MESSAGE_ATTACHMENT_DRAFT_BUDGET_FACTOR, 7, 7",
    "en, MESSAGE_ATTACHMENT_DRAFT_BUDGET_FACTOR, 7, 7"
  })
  void uploadFieldHelpExplainsTheConfiguredDefault(
      String language, ConfigEntry configEntry, String configuredDefault, String displayedDefault) {
    when(configService.getDefaultValue(configEntry)).thenReturn(configuredDefault);
    localeReference.set(Locale.forLanguageTag(language));
    configurationSection.showGroup(AdminConfigGroup.IMAGE_UPLOADS);

    fieldHelpButton(configEntry).click();

    MessageProperties messages = new MessageProperties(i18nProvider);
    String helpText = fieldHelpPanel().getElement().getTextRecursively();
    assertTrue(helpText.contains(messages.getAdminConfigDefault() + displayedDefault), helpText);
    assertTrue(helpText.contains(messages.getAdminConfigRuleEmptyUsesDefault()), helpText);
    boolean sizeField = displayedDefault.endsWith(" MB");
    assertEquals(sizeField, helpText.contains(messages.getAdminConfigUploadSizeUnit()), helpText);

    ((IntegerField) getConfigInputsByEntry().get(configEntry)).clear();
    ReflectionTestUtils.invokeMethod(configurationSection, "saveConfigValues");
    verify(configService).set(configEntry, configuredDefault);
  }

  @Test
  void uploadSizesAttachmentCountAndOpenDraftCountHaveIndependentLimits() {
    configurationSection.showGroup(AdminConfigGroup.IMAGE_UPLOADS);
    Map<?, ?> configInputs = getConfigInputsByEntry();
    IntegerField messageImageSize =
        (IntegerField) configInputs.get(ConfigEntry.MESSAGE_IMAGE_UPLOAD_MIB);
    IntegerField messageFileSize =
        (IntegerField) configInputs.get(ConfigEntry.MESSAGE_FILE_UPLOAD_MB);
    IntegerField avatarImageSize =
        (IntegerField) configInputs.get(ConfigEntry.AVATAR_IMAGE_UPLOAD_MIB);
    IntegerField attachmentCount =
        (IntegerField) configInputs.get(ConfigEntry.MESSAGE_IMAGE_MAX_COUNT);
    IntegerField draftBudgetFactor =
        (IntegerField) configInputs.get(ConfigEntry.MESSAGE_ATTACHMENT_DRAFT_BUDGET_FACTOR);

    assertEquals(1, messageImageSize.getMin());
    assertEquals(100, messageImageSize.getMax());
    assertEquals(1, messageFileSize.getMin());
    assertEquals(100, messageFileSize.getMax());
    assertEquals(1, avatarImageSize.getMin());
    assertEquals(100, avatarImageSize.getMax());
    assertEquals(1, attachmentCount.getMin());
    assertEquals(20, attachmentCount.getMax());
    assertEquals(1, draftBudgetFactor.getMin());
    assertEquals(10, draftBudgetFactor.getMax());

    messageImageSize.setValue(100);
    messageFileSize.setValue(100);
    avatarImageSize.setValue(100);
    attachmentCount.setValue(20);
    draftBudgetFactor.setValue(10);
    ReflectionTestUtils.invokeMethod(configurationSection, "saveConfigValues");

    verify(configService).set(ConfigEntry.MESSAGE_IMAGE_UPLOAD_MIB, "100");
    verify(configService).set(ConfigEntry.MESSAGE_FILE_UPLOAD_MB, "100");
    verify(configService).set(ConfigEntry.AVATAR_IMAGE_UPLOAD_MIB, "100");
    verify(configService).set(ConfigEntry.MESSAGE_IMAGE_MAX_COUNT, "20");
    verify(configService).set(ConfigEntry.MESSAGE_ATTACHMENT_DRAFT_BUDGET_FACTOR, "10");
  }

  private ConfigInfoButton fieldHelpButton(ConfigEntry entry) {
    Component input = (Component) getConfigInputsByEntry().get(entry);
    return input
        .getParent()
        .orElseThrow()
        .getChildren()
        .flatMap(Component::getChildren)
        .filter(ConfigInfoButton.class::isInstance)
        .map(ConfigInfoButton.class::cast)
        .findFirst()
        .orElseThrow();
  }

  private AdminSidePanelDialog fieldHelpPanel() {
    return (AdminSidePanelDialog) ReflectionTestUtils.getField(configurationSection, "helpPanel");
  }

  private List<?> visibleEntries() {
    return ReflectionTestUtils.invokeMethod(configurationSection, "getVisibleConfigEntries");
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void unparseablePortCannotSilentlySaveTheConfiguredDefault(String language) {
    localeReference.set(Locale.forLanguageTag(language));
    configurationSection.showGroup(AdminConfigGroup.SMTP);
    IntegerField port = (IntegerField) getConfigInputsByEntry().get(ConfigEntry.MAIL_PORT);
    port.getElement().setProperty("_inputElementValue", "1e");
    ReflectionTestUtils.invokeMethod(port, "setModelValue", null, true);
    assertFalse(port.isInvalid());
    ReflectionTestUtils.invokeMethod(configurationSection, "saveConfigValues");
    assertTrue(port.isInvalid());
    assertConfigurationError(new MessageProperties(i18nProvider), ConfigEntry.MAIL_PORT, "invalid");
    verify(configService, never()).saveSmtpSettings(any());
  }

  @ParameterizedTest
  @CsvSource({
    "de,SERVICE_NAME, ", "en,SERVICE_NAME, ",
    "de,BASE_URL,invalid", "en,BASE_URL,invalid",
    "de,EMAIL_FROM,invalid", "en,EMAIL_FROM,invalid",
    "de,MAIL_PORT,0", "en,MAIL_PORT,0",
    "de,REMEMBER_ME_SECRET_KEY,short", "en,REMEMBER_ME_SECRET_KEY,short",
    "de,VERIFICATION_TOKEN_VALID_DURATION,PT0S", "en,VERIFICATION_TOKEN_VALID_DURATION,PT0S",
    "de,USER_AUTO_ABSENT_TIMEOUT, ", "en,USER_AUTO_ABSENT_TIMEOUT, ",
    "de,SELF_DEACTIVATION_RETENTION_DAYS,0", "en,SELF_DEACTIVATION_RETENTION_DAYS,0",
    "de,USER_NOTIFICATIONS_INBOX_RETENTION_DAYS,0", "en,USER_NOTIFICATIONS_INBOX_RETENTION_DAYS,0",
    "de,EMAIL_QUEUE_CAPACITY,0", "en,EMAIL_QUEUE_CAPACITY,0",
    "de,MESSAGE_ATTACHMENT_DRAFT_BUDGET_FACTOR,11", "en,MESSAGE_ATTACHMENT_DRAFT_BUDGET_FACTOR,11",
    "de,EMAIL_QUEUE_CLEANUP_MINIMUM_AGE,PT0S", "en,EMAIL_QUEUE_CLEANUP_MINIMUM_AGE,PT0S"
  })
  void savingInvalidConfigurationReportsTheConcreteRuleWithoutInlineText(
      String language, ConfigEntry entry, String invalidValue) {
    localeReference.set(Locale.forLanguageTag(language));
    configurationSection.showGroup(ConfigurationCatalog.group(entry));
    Component field = (Component) getConfigInputsByEntry().get(entry);
    String submittedValue = invalidValue == null ? "" : invalidValue;
    switch (field) {
      case CosmosDurationCustomField durationField -> durationField.setValue(submittedValue);
      case IntegerField integerField -> integerField.setValue(Integer.valueOf(submittedValue));
      case EmailField emailField -> emailField.setValue(submittedValue);
      case PasswordField passwordField -> passwordField.setValue(submittedValue);
      case TextField textField -> textField.setValue(submittedValue);
      default -> throw new AssertionError("Unsupported configuration input");
    }
    HasValidation validatedField = (HasValidation) field;
    assertFalse(validatedField.isInvalid());
    ReflectionTestUtils.invokeMethod(configurationSection, "saveConfigValues");
    assertTrue(validatedField.isInvalid());
    assertTrue(
        validatedField.getErrorMessage() == null || validatedField.getErrorMessage().isEmpty());
    verify(configService, never()).set(any(), anyString());
    verify(configService, never()).saveSmtpSettings(any());
    MessageProperties messages = new MessageProperties(i18nProvider);
    assertConfigurationError(messages, entry, submittedValue);
    localeReference.set(language.equals("de") ? Locale.ENGLISH : Locale.GERMAN);
    configurationSection.refreshTexts();
    NotificationHelper.getInstance().updateText();
    assertConfigurationError(messages, entry, submittedValue);
    assertTrue(validatedField.isInvalid());
  }

  private void assertConfigurationError(
      MessageProperties messages, ConfigEntry entry, String submittedValue) {
    NotificationHelper notificationHelper = NotificationHelper.getInstance();
    String rule =
        ReflectionTestUtils.invokeMethod(
            configurationSection, "validateValue", entry, submittedValue);
    assertEquals(
        messages.getBaseFailedTitle(),
        ((Span) ReflectionTestUtils.getField(notificationHelper, "titleText")).getText());
    assertEquals(
        rule,
        ((Paragraph) ReflectionTestUtils.getField(notificationHelper, "messageText")).getText());
  }

  private Object durationMember(Object durationCustomField, String memberName) {
    return ReflectionTestUtils.getField(
        ReflectionTestUtils.getField(durationCustomField, "durationField"), memberName);
  }

  private Map<?, ?> getConfigInputsByEntry() {
    return (Map<?, ?>) ReflectionTestUtils.getField(configurationSection, "configInputs");
  }
}
