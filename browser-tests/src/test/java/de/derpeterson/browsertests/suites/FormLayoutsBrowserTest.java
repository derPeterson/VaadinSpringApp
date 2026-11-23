package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import de.derpeterson.app.config.AdminConfigGroup;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.mail.MailpitInbox;
import de.derpeterson.browsertests.pages.AccountFormAppearanceChecks;
import de.derpeterson.browsertests.pages.AccountPage;
import de.derpeterson.browsertests.pages.AccountSecurityPage;
import de.derpeterson.browsertests.pages.ActionGridChecks;
import de.derpeterson.browsertests.pages.AdminConfigurationPage;
import de.derpeterson.browsertests.pages.AdminMailPage;
import de.derpeterson.browsertests.pages.AdminUserDialog;
import de.derpeterson.browsertests.pages.AdminUsersPage;
import de.derpeterson.browsertests.pages.ForgotPasswordPage;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.NotificationComposePage;
import de.derpeterson.browsertests.pages.RegistrationPage;
import de.derpeterson.browsertests.pages.UserMenu;
import io.qameta.allure.Feature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Prüft, ob Felder und Aktionen in den Formularen an beiden Fenstergrößen erreichbar sind. */
@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
@Feature("Native Formularlayouts")
public class FormLayoutsBrowserTest extends BrowserFixture {
  @ParameterizedTest
  @CsvSource({"1280,false", "390,false", "1280,true", "390,true"})
  @DisplayName("Konfigurationsgruppen behalten erreichbare Felder und Aktionen")
  @Tag("configuration-footers")
  void generalConfigurationFormsKeepTheirArrangement(int viewportWidth, boolean superadmin) {
    signInForFormInspection(viewportWidth, superadmin);
    AdminConfigurationPage configurationPage = new AdminConfigurationPage(browserPage);

    for (AdminConfigGroup configurationGroup : AdminConfigGroup.values()) {
      if (configurationGroup == AdminConfigGroup.EXTERNAL_LOGIN
          || configurationGroup == AdminConfigGroup.TWO_FACTOR
          || !superadmin && configurationGroup.isSuperadminOnly()
          || superadmin
              && !configurationGroup.isSuperadminOnly()
              && configurationGroup != AdminConfigGroup.QUEUE) {
        continue;
      }
      configurationPage.open(configurationGroup);
      Locator configurationPanel = browserPage.locator(".cosmos-config-card");
      assertFormFieldsReachable(configurationPanel);
      assertConfigurationFooterReachable(configurationPanel);
      if (configurationGroup == AdminConfigGroup.QUEUE && superadmin) {
        browserPage
            .locator("#admin-queue-tabs")
            .getByRole(
                AriaRole.TAB,
                new Locator.GetByRoleOptions()
                    .setName(uiTexts.getAdminQueueCleanupAssistantsTab())
                    .setExact(true))
            .click();
        assertConfigurationFooterReachable(configurationPanel);
      }
    }
  }

  @ParameterizedTest
  @ValueSource(ints = {1280, 390})
  @DisplayName("Anbieter und 2FA-Rollen behalten Felder, Tabs und Feldhilfen")
  @Tag("configuration-footers")
  @Tag("switch-style")
  void providerAndRoleFormsKeepTheirArrangement(int viewportWidth) {
    signInForFormInspection(viewportWidth, true);
    AdminConfigurationPage configurationPage = new AdminConfigurationPage(browserPage);
    configurationPage.open(AdminConfigGroup.EXTERNAL_LOGIN);
    for (String providerId : new String[] {"google", "microsoft"}) {
      browserPage.locator("#provider-tab-" + providerId).click();
      assertThat(browserPage.locator("#provider-" + providerId + "-enabled")).isVisible();
      Locator providerPanel = browserPage.locator("#admin-provider-settings");
      assertFormFieldsReachable(providerPanel);
      assertConfigurationFooterReachable(providerPanel);
    }

    configurationPage.open(AdminConfigGroup.TWO_FACTOR);
    Locator twoFactorSettings = browserPage.locator("#admin-two-factor-settings");
    assertThat(twoFactorSettings.locator("#two-factor-inactivity-enabled")).isVisible();
    Locator roleTabsLocator = browserPage.locator("#two-factor-role-tabs").getByRole(AriaRole.TAB);
    int roleCount = roleTabsLocator.count();
    assertTrue(roleCount > 0);
    for (int roleIndex = 0; roleIndex < roleCount; roleIndex++) {
      roleTabsLocator.nth(roleIndex).click();
      Locator rolePanel = browserPage.locator(".cosmos-mfa-settings");
      assertFormFieldsReachable(rolePanel);
      assertConfigurationFooterReachable(rolePanel);
    }
  }

  @ParameterizedTest
  @ValueSource(ints = {1280, 390})
  @DisplayName("Mailtest und Superadmin-Zusatzfelder bleiben vollständig bedienbar")
  @Tag("switch-style")
  void mailAndSuperadminFormsKeepTheirArrangement(int viewportWidth) {
    signInForFormInspection(viewportWidth, true);
    new AdminMailPage(browserPage).open();
    assertFormFieldsReachable(browserPage.locator(".cosmos-mail-card"));
    NotificationComposePage notificationComposePage = new NotificationComposePage(browserPage);
    notificationComposePage.open();
    Locator everyoneSwitch =
        notificationComposePage.root().locator("#admin-notifications-everyone");
    Locator everyoneHint = everyoneSwitch.locator(".cosmos-notification-compose-everyone-hint");
    assertThat(everyoneHint).isVisible();
    everyoneSwitch.locator("[slot=label]").click();
    assertThat(notificationComposePage.everyone()).isChecked();
    everyoneSwitch.locator("[slot=label]").click();
    assertThat(notificationComposePage.everyone()).not().isChecked();
    assertFormFieldsReachable(notificationComposePage.root());
    if (viewportWidth <= 600) {
      ActionGridChecks.assertAtMobileWidths(
          browserPage,
          () ->
              ActionGridChecks.assertButtonsFillColumn(
                  notificationComposePage.review().locator("xpath=.."),
                  notificationComposePage.review()));
      notificationComposePage.everyone().setChecked(true);
      notificationComposePage.draft("Layout review", "Preview action layout");
      ActionGridChecks.assertAtMobileWidths(
          browserPage,
          () ->
              ActionGridChecks.assertButtonsFillColumn(
                  notificationComposePage.send().locator("xpath=.."),
                  notificationComposePage.editDraft().or(notificationComposePage.send())));
    }

    AdminUsersPage adminUsersPage = new AdminUsersPage(browserPage);
    adminUsersPage.open();
    AdminUserDialog createUserDialog = adminUsersPage.openCreate();
    ActionGridChecks.assertActions(
        createUserDialog.root().locator(".cosmos-dialog-actions"), 2, viewportWidth <= 479);
    assertThat(createUserDialog.confirmPassword()).isDisabled();
    Locator editor = createUserDialog.root().locator("vaadin-form-layout.cosmos-dialog-form");
    Locator switches = editor.locator("vaadin-switch.admin-user-option-switch");
    assertThat(switches).hasCount(3);
    for (Locator editorSwitch : switches.all()) {
      assertThat(editorSwitch.locator(".admin-user-option-hint")).isVisible();
    }
    Locator developmentSwitchLocator = createUserDialog.developmentAccountSwitch();
    Locator verificationSwitchLocator = createUserDialog.emailVerificationSwitch();
    assertThat(verificationSwitchLocator).isChecked();
    verificationSwitchLocator.focus();
    browserPage.keyboard().press("Tab");
    assertThat(developmentSwitchLocator).isFocused();
    developmentSwitchLocator.press("Space");
    assertThat(developmentSwitchLocator).isChecked();
    assertThat(verificationSwitchLocator).not().isChecked();
    assertThat(verificationSwitchLocator).isDisabled();
    developmentSwitchLocator.uncheck();
    assertThat(verificationSwitchLocator).isEnabled();
    assertThat(verificationSwitchLocator).isChecked();
    createUserDialog.cancel();

    AdminUserDialog editUserDialog = adminUsersPage.openEdit(BrowserTestAccounts.SUPERADMIN_EMAIL);
    assertThat(editUserDialog.password().locator("xpath=..").locator("[part=required-indicator]"))
        .not()
        .isVisible();
    Locator editActionsLocator = editUserDialog.root().locator(".cosmos-dialog-actions");
    ActionGridChecks.assertActions(editActionsLocator, 3, viewportWidth <= 479);
    if (viewportWidth <= 479) {
      Locator deleteButtonLocator = editActionsLocator.locator(".cosmos-delete-button");
      assertTrue(
          deleteButtonLocator.boundingBox().y
              > editActionsLocator.locator("vaadin-button[theme~='primary']").boundingBox().y);
    }
    editUserDialog.openSignInDetails();
    Locator editClose =
        editUserDialog
            .root()
            .getByRole(
                AriaRole.BUTTON,
                new Locator.GetByRoleOptions()
                    .setName(uiTexts.getAdminUsersCloseDialog())
                    .setExact(true));
    editClose.click();
    assertThat(editUserDialog.root()).hasCount(0);
  }

  @ParameterizedTest
  @ValueSource(ints = {1280, 390})
  @DisplayName("Kontodialoge behalten Eingaben, Hinweise und Aktionsbereiche")
  void accountDialogsKeepTheirArrangement(int viewportWidth) {
    browserPage.setViewportSize(viewportWidth, viewportWidth == 390 ? 844 : 900);
    String accountEmailAddress = "form-layout-" + viewportWidth + "@example.test";
    RegistrationPage registrationPage = new RegistrationPage(browserPage);
    registrationPage.open();
    registrationPage.fillValid(accountEmailAddress, BrowserTestAccounts.USER_PASSWORD);
    registrationPage.submit();
    registrationPage.assertSubmitted(accountEmailAddress);
    MailpitInbox mailpitInbox = new MailpitInbox(browserContext);
    try (Page verificationPage =
        mailpitInbox.openVerificationLink(
            mailpitInbox.awaitVerificationMail(accountEmailAddress))) {
      assertThat(verificationPage)
          .hasTitle(de.derpeterson.app.config.AppRouteConstants.VERIFICATION_PAGE_TITLE);
    }
    LoginPage loginPage = new LoginPage(browserPage);
    loginPage.open();
    loginPage.signIn(accountEmailAddress, BrowserTestAccounts.USER_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    new AccountPage(browserPage).open();
    Locator readonlyEmail = browserPage.locator("#account-email");
    assertThat(readonlyEmail.locator("input")).hasAttribute("readonly", "");
    assertThat(readonlyEmail.locator("[part=required-indicator]")).not().isVisible();
    AccountSecurityPage accountSecurityPage = new AccountSecurityPage(browserPage);
    accountSecurityPage.openPassword();
    AccountFormAppearanceChecks.assertEqualDialogActions(
        browserPage,
        browserPage.locator("#account-password-change-dialog"),
        uiTexts.getAdminUsersCancel(),
        uiTexts.getAccountSettingsChangePassword());
    assertFormFieldsReachable(
        browserPage.locator("#account-password-change-dialog .cosmos-dialog-form"));
    browserPage.locator("#account-password-cancel").click();

    accountSecurityPage.openEmail();
    AccountFormAppearanceChecks.assertEqualDialogActions(
        browserPage,
        browserPage.locator("#account-email-change-dialog"),
        uiTexts.getAdminUsersCancel(),
        uiTexts.getAccountEmailDialogRequest());
    assertFormFieldsReachable(
        browserPage.locator("#account-email-change-dialog .cosmos-dialog-form"));
    browserPage.locator("#account-email-cancel").click();

    browserPage.locator("#account-security-tab-providers").click();
    browserPage.locator("#external-connect-google").click();
    AccountFormAppearanceChecks.assertEqualDialogActions(
        browserPage,
        browserPage.locator("#external-identity-dialog"),
        uiTexts.getAdminUsersCancel(),
        uiTexts.getExternalConnect("Google"));
    assertFormFieldsReachable(browserPage.locator("#external-identity-dialog .cosmos-dialog-form"));
    browserPage.locator("#external-proof-cancel").click();
  }

  @ParameterizedTest
  @ValueSource(ints = {1280, 390})
  @DisplayName("Öffentliche Formularpanels behalten erreichbare Eingaben")
  void publicFormsKeepTheirArrangement(int viewportWidth) {
    browserPage.setViewportSize(viewportWidth, viewportWidth == 390 ? 844 : 900);
    new LoginPage(browserPage).open();
    assertFormFieldsReachable(browserPage.locator(".public-panel-body").first());

    new RegistrationPage(browserPage).open();
    assertFormFieldsReachable(browserPage.locator(".public-panel-body"));

    new ForgotPasswordPage(browserPage).open();
    assertFormFieldsReachable(browserPage.locator(".public-panel-body"));
  }

  private void signInForFormInspection(int viewportWidth, boolean superadmin) {
    browserPage.setViewportSize(viewportWidth, viewportWidth == 390 ? 844 : 900);
    LoginPage loginPage = new LoginPage(browserPage);
    loginPage.open();
    loginPage.signIn(
        superadmin ? BrowserTestAccounts.SUPERADMIN_EMAIL : BrowserTestAccounts.ADMIN_EMAIL,
        superadmin ? BrowserTestAccounts.SUPERADMIN_PASSWORD : BrowserTestAccounts.ADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    browserPage.navigate("/admin");
  }

  private void assertFormFieldsReachable(Locator formPanel) {
    assertThat(formPanel).isVisible();
    Locator firstField =
        formPanel
            .locator(
                "vaadin-text-field:visible, vaadin-email-field:visible, vaadin-password-field:visible, "
                    + "vaadin-big-decimal-field:visible, vaadin-integer-field:visible, vaadin-select:visible, "
                    + "vaadin-combo-box:visible, vaadin-multi-select-combo-box:visible, vaadin-switch:visible, vaadin-text-area:visible")
            .first();
    assertThat(firstField).isVisible();
    firstField.scrollIntoViewIfNeeded();
    assertThat(firstField).isInViewport();
    assertTrue(
        (Boolean)
            formPanel.evaluate(
                """
                panel => Array.from(panel.querySelectorAll('.cosmos-config-input-row'))
                  .filter(row => row.getBoundingClientRect().width > 0).every(row => {
                    const slot = row.querySelector(':scope > .cosmos-config-help-slot');
                    if (!slot) return true;
                    const input = row.firstElementChild.getBoundingClientRect();
                    const help = slot.getBoundingClientRect();
                    const bounds = row.getBoundingClientRect();
                    return help.left >= input.right - 1 && help.right <= bounds.right + 1;
                  })
                """),
        "Feldhilfen bleiben erreichbar und verdecken keine Eingaben.");
  }

  private void assertConfigurationFooterReachable(Locator formPanel) {
    Locator footerActions = formPanel.locator(".cosmos-config-card-actions:visible");
    assertThat(footerActions).hasCount(1);
    Locator actionButtons = footerActions.locator("vaadin-button:visible");
    assertThat(actionButtons).hasCount(2);
    footerActions.scrollIntoViewIfNeeded();
    for (Locator actionButton : actionButtons.all()) {
      ActionGridChecks.assertLabelFits(actionButton);
    }
    if (browserPage.viewportSize().width <= 600) {
      ActionGridChecks.assertButtonsFillColumn(footerActions, actionButtons);
      assertTrue(
          actionButtons.first().boundingBox().y + actionButtons.first().boundingBox().height
              <= actionButtons.last().boundingBox().y,
          "Die mobilen Aktionen liegen untereinander.");
    }
  }
}
