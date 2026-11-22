package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static de.derpeterson.app.config.AppRouteConstants.LOGIN_ROUTE;
import static de.derpeterson.browsertests.BrowserRoutes.urlPattern;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.JSHandle;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.BoundingBox;
import de.derpeterson.browsertests.BrowserActor;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.i18n.UiTexts;
import de.derpeterson.browsertests.mail.MailpitInbox;
import de.derpeterson.browsertests.mail.MailpitInbox.CapturedMail;
import de.derpeterson.browsertests.pages.AccountPage;
import de.derpeterson.browsertests.pages.AdminUserDeleteDialog;
import de.derpeterson.browsertests.pages.AdminUserDialog;
import de.derpeterson.browsertests.pages.AdminUsersPage;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.ProfileFormAppearanceChecks;
import de.derpeterson.browsertests.pages.TwoFactorPage;
import de.derpeterson.browsertests.pages.UiActions;
import de.derpeterson.browsertests.pages.UnsavedChangesPrompt;
import de.derpeterson.browsertests.pages.UserMenu;
import de.derpeterson.browsertests.pages.UserStatusMenu;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
@Feature("Kontoverwaltung: Profil und E-Mail-Dialogentwurf")
public class AccountSettingsBrowserTest extends BrowserFixture {
  @Test
  @DisplayName("Selbst deaktiviertes Konto lässt sich über die empfangene E-Mail reaktivieren")
  @Description(
      """
      1. Eigenes Testkonto über die normale Oberfläche anlegen und anmelden.
      2. Deaktivierung mit dem Portalpasswort bestätigen und Abmeldung prüfen.
      3. Nach der echten Wartezeit erneut senden und mit dem neuen Mail-Link reaktivieren.
      4. Beide Links nach der Reaktivierung als verbraucht prüfen und wieder anmelden.
      """)
  void accountDeactivationSendsAUsableReactivationLink() {
    int viewportWidth = 1280;
    browserPage.setViewportSize(viewportWidth, 900);
    String accountEmail = account();
    openAccountLifecycleTab();
    browserPage.locator("#account-deactivate").click();
    assertLifecycleConfirmationIsReachable();
    assertThat(browserPage.locator("#account-lifecycle-password input")).isVisible();
    assertThat(browserPage.locator("#account-lifecycle-proof")).not().hasAttribute("opening", "");
    confirmLifecycleWithPortalPassword();
    Instant reactivationResendAllowedInstant = Instant.now().plusSeconds(301);

    assertThat(browserPage).hasURL(urlPattern(LOGIN_ROUTE));
    assertThat(browserPage.getByText(uiTexts.getAccountDeactivatedSuccess())).isVisible();
    assertThat(browserPage.getByText(uiTexts.getAccountLifecycleMailQueued())).isVisible();
    LoginPage restrictedLoginPage = new LoginPage(browserPage);
    restrictedLoginPage.signInFirstFactor(accountEmail, BrowserTestAccounts.USER_PASSWORD);
    assertThat(browserPage.locator("#pending-reactivation-email")).hasText(accountEmail);
    browserPage.reload();
    assertThat(browserPage.locator("#pending-reactivation-email")).hasText(accountEmail);
    browserPage.navigate(de.derpeterson.browsertests.BrowserRoutes.path("account"));
    assertThat(browserPage.locator("#pending-reactivation-email")).hasText(accountEmail);
    browserPage.locator("#resend-reactivation-email").click();
    assertThat(
            browserPage
                .locator("vaadin-notification-card:not([closing])")
                .getByText(uiTexts.getAccountReactivationPendingWait()))
        .isVisible();
    MailpitInbox mailpitInbox = new MailpitInbox(browserContext);
    CapturedMail deactivationMail =
        mailpitInbox.awaitSecurityMail(accountEmail, uiTexts.getAccountDeactivatedMailSubject());
    CapturedMail resentReactivationMail =
        resendReactivationMailAfterCooldown(
            mailpitInbox, deactivationMail, reactivationResendAllowedInstant);
    try (Page reactivationPage =
        mailpitInbox.openAccountReactivationAction(resentReactivationMail)) {
      reactivationPage.setViewportSize(viewportWidth, 900);
      reactivationPage.locator("#account-reactivation-submit").click();
      assertThat(reactivationPage.getByText(uiTexts.getAccountReactivateSuccess())).isVisible();
    }

    // Die ursprüngliche Mail bleibt bis zur Reaktivierung gültig. Danach sind alle Links
    // verbraucht.
    assertReactivationLinkConsumed(mailpitInbox, deactivationMail);
    assertReactivationLinkConsumed(mailpitInbox, resentReactivationMail);

    mailpitInbox.assertAccountConfirmationWithoutAction(
        mailpitInbox.awaitSecurityMail(accountEmail, uiTexts.getAccountReactivatedMailSubject()));

    LoginPage loginPage = new LoginPage(browserPage);
    loginPage.open();
    loginPage.signIn(accountEmail, BrowserTestAccounts.USER_PASSWORD);
    assertThat(browserPage.locator(".portal-home-page")).isVisible();
  }

  private void assertReactivationLinkConsumed(
      MailpitInbox mailpitInbox, CapturedMail reactivationMail) {
    try (Page consumedReactivationPage =
        mailpitInbox.openAccountReactivationAction(reactivationMail)) {
      consumedReactivationPage.locator("#account-reactivation-submit").click();
      assertThat(consumedReactivationPage.getByText(uiTexts.getAccountReactivateInvalid()))
          .isVisible();
    }
  }

  private CapturedMail resendReactivationMailAfterCooldown(
      MailpitInbox mailpitInbox, CapturedMail previousMail, Instant resendAllowedInstant) {
    // Die fachliche Fünf-Minuten-Frist gilt auch im Test; keine Datenbankabkürzung verwenden.
    browserPage.waitForCondition(
        () -> Instant.now().isAfter(resendAllowedInstant),
        new Page.WaitForConditionOptions().setTimeout(310_000));
    UiActions.complete(
        browserPage, () -> browserPage.locator("#resend-reactivation-email").click());
    assertThat(browserPage.locator("vaadin-notification-card:not([closing])"))
        .containsText(uiTexts.getEmailVerificationQueued());
    return mailpitInbox.awaitSecurityMailAfter(previousMail);
  }

  @Test
  @DisplayName("Endgültige Kontolöschung erfordert einen Nachweis und verschickt eine Bestätigung")
  @Description(
      """
      1. Eigenes Testkonto öffnen und endgültige Löschung wählen.
      2. Falsches Portalpasswort eingeben und den abgewiesenen Versuch prüfen.
      3. Mit dem richtigen Passwort bestätigen und Abmeldung prüfen.
      4. Die tatsächliche Bestätigungsmail des isolierten Maildienstes abwarten.
      """)
  @Tag("component-follow-up")
  void accountDeletionRejectsWrongPasswordAndSendsConfirmation() {
    int viewportWidth = 390;
    browserPage.setViewportSize(viewportWidth, 900);
    String accountEmail = account();
    openAccountLifecycleTab();
    browserPage.locator("#account-delete").click();
    assertLifecycleConfirmationIsReachable();
    browserPage.locator("#account-lifecycle-password input").fill("wrong-password");
    browserPage.locator("#account-lifecycle-submit").click();
    assertThat(browserPage.getByText(uiTexts.getAccountLifecycleInvalidProof())).isVisible();
    assertThat(browserPage.locator("#account-lifecycle-proof")).hasAttribute("opened", "");
    assertThat(browserPage.locator("#account-lifecycle-password input")).isVisible();

    confirmLifecycleWithPortalPassword();
    assertThat(browserPage).hasURL(urlPattern(LOGIN_ROUTE));
    assertThat(browserPage.getByText(uiTexts.getAccountDeletedSuccess())).isVisible();
    MailpitInbox mailpitInbox = new MailpitInbox(browserContext);
    mailpitInbox.assertAccountConfirmationWithoutAction(
        mailpitInbox.awaitSecurityMail(accountEmail, uiTexts.getAccountDeletedMailSubject()));
  }

  @Test
  @Tag("component-follow-up")
  @DisplayName("Kontodeaktivierung und Löschung können im Nachweisdialog abgebrochen werden")
  void securityCardsAndLifecycleProofRemainConsistent() {
    account();
    browserPage.setViewportSize(390, 844);
    openAccountLifecycleTab();
    for (String action : List.of("deactivate", "delete")) {
      Locator actionButton = browserPage.locator("#account-" + action);
      actionButton.click();
      assertLifecycleConfirmationIsReachable();
      browserPage.locator("#account-lifecycle-proof .cosmos-overlay-close").click();

      assertThat(browserPage.locator("#account-lifecycle-proof[opened]")).hasCount(0);
      assertThat(actionButton).isEnabled();
    }
  }

  private void openAccountLifecycleTab() {
    AccountPage accountPage = new AccountPage(browserPage);
    accountPage.open();
    accountPage.section("account-tab-security");
    browserPage.locator("#account-security-tab-lifecycle").click();
    assertThat(browserPage.locator("#account-delete")).isVisible();
  }

  @Test
  @DisplayName("Ein eingerichteter Authenticator bestätigt die Kontolöschung per Ersatzcode")
  @Description(
      """
      1. Ein eigenes Testkonto anlegen und über die Oberfläche einen Authenticator einrichten.
      2. Endgültige Löschung wählen und die gemeinsame App-Code-/Ersatzcode-Eingabe prüfen.
      3. Einen während der Einrichtung gesicherten Ersatzcode eingeben und bewusst bestätigen.
      4. Abmeldung und tatsächliche Löschbestätigung prüfen.
      """)
  @Tag("component-follow-up")
  void enrolledAccountCanBeDeletedWithARecoveryCode() {
    int viewportWidth = 390;
    browserPage.setViewportSize(viewportWidth, 900);
    String accountEmail = account();
    browserPage.navigate("/account?section=security&tab=portal");
    browserPage.locator("#account-two-factor-setup").click();
    browserPage.locator("#two-factor-password input").fill(BrowserTestAccounts.USER_PASSWORD);
    browserPage.locator("#two-factor-submit").click();
    TwoFactorPage.enrollCurrent(browserPage, accountEmail);

    openAccountLifecycleTab();
    browserPage.locator("#account-deactivate").click();
    assertLifecycleConfirmationIsReachable();
    assertThat(browserPage.locator("#account-lifecycle-password")).hasCount(0);
    browserPage.locator("#account-lifecycle-proof .cosmos-overlay-close").click();
    browserPage.locator("#account-delete").click();
    assertLifecycleConfirmationIsReachable();
    assertThat(browserPage.locator("#account-lifecycle-password")).hasCount(0);
    browserPage.locator("#account-lifecycle-recovery-code-tab").click();
    browserPage
        .locator("#account-lifecycle-recovery-code input")
        .fill(TwoFactorPage.nextCode(browserPage, accountEmail));
    browserPage.locator("#account-lifecycle-submit").click();

    assertThat(browserPage).hasURL(urlPattern(LOGIN_ROUTE));
    assertThat(browserPage.getByText(uiTexts.getAccountDeletedSuccess())).isVisible();
    new MailpitInbox(browserContext)
        .awaitSecurityMail(accountEmail, uiTexts.getAccountDeletedMailSubject());
  }

  private void confirmLifecycleWithPortalPassword() {
    browserPage
        .locator("#account-lifecycle-password input")
        .fill(BrowserTestAccounts.USER_PASSWORD);
    browserPage.locator("#account-lifecycle-submit").click();
  }

  private void assertLifecycleConfirmationIsReachable() {
    Locator proofDialog = browserPage.locator("#account-lifecycle-proof[opened]");
    assertThat(proofDialog.locator(".account-change-dialog-header .cosmos-panel-description"))
        .hasText(uiTexts.getExternalProof());
    assertThat(proofDialog.locator("#account-lifecycle-submit")).isVisible();
  }

  private String account() {
    return createAccountAndSignIn("account-" + UUID.randomUUID() + "@example.test");
  }

  private String createAccountAndSignIn(String accountEmailAddress) {
    LoginPage loginPage = new LoginPage(browserPage);
    loginPage.open();
    loginPage.signIn(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    new AdminUsersPage(browserPage)
        .createActiveUser(accountEmailAddress, BrowserTestAccounts.USER_PASSWORD);
    new UserMenu(browserPage).signOut();

    loginPage.open();
    loginPage.signIn(accountEmailAddress, BrowserTestAccounts.USER_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    return accountEmailAddress;
  }

  @Test
  @DisplayName(
      "Beim Wechsel des Kontobereichs kann ein Profilentwurf behalten oder verworfen werden")
  @Tag("form-details")
  @Tag("profile-form")
  @Tag("native-confirmations")
  @Tag("mobile-confirmation-footers")
  void profileDraftSurvivesCancelledNavigationAndIsClearedOnDiscard() {
    int viewportWidth = 390;
    browserPage.setViewportSize(viewportWidth, viewportWidth < 640 ? 844 : 900);
    createAccountAndSignIn(
        "profile-form-" + viewportWidth + "-" + uiTexts.language() + "@example.test");
    AccountPage accountPage = new AccountPage(browserPage);
    UnsavedChangesPrompt unsavedChangesPrompt = new UnsavedChangesPrompt(browserPage, uiTexts);
    accountPage.open();
    ProfileFormAppearanceChecks.assertFieldsAreReachable(browserPage);

    Locator firstNameInputLocator = accountPage.input("account-first-name");
    String savedFirstName = firstNameInputLocator.inputValue();
    verifyUnreadableBirthDateIsAnUnsavedChange(accountPage, unsavedChangesPrompt);
    firstNameInputLocator.fill("Temporary draft");
    unsavedChangesPrompt.assertBrowserReloadCanBeCancelled();
    unsavedChangesPrompt.assertBrowserTabCloseCanBeCancelled();
    unsavedChangesPrompt.assertBrowserExternalNavigationCanBeCancelled();
    assertThat(firstNameInputLocator).hasValue("Temporary draft");
    firstNameInputLocator.fill(savedFirstName);
    unsavedChangesPrompt.assertBrowserReloadHasNoWarning();
    firstNameInputLocator.fill("Temporary draft");

    accountPage.section("account-tab-security");
    assertUnsavedChangesActionsAreReachable(unsavedChangesPrompt);
    unsavedChangesPrompt.keepEditing();
    assertThat(firstNameInputLocator).hasValue("Temporary draft");

    accountPage.section("account-tab-security");
    unsavedChangesPrompt.root().locator(".cosmos-overlay-close").click();
    assertThat(unsavedChangesPrompt.root()).hasCount(0);
    assertThat(firstNameInputLocator).hasValue("Temporary draft");

    accountPage.section("account-tab-security");
    assertThat(unsavedChangesPrompt.root().locator(".cosmos-overlay-close")).isVisible();
    assertThat(unsavedChangesPrompt.root().locator("#unsaved-changes-confirmation-submit"))
        .isFocused();
    browserPage.keyboard().press("Escape");
    assertThat(unsavedChangesPrompt.root()).hasCount(0);
    assertThat(firstNameInputLocator).hasValue("Temporary draft");

    accountPage.section("account-tab-security");
    unsavedChangesPrompt.discard();
    accountPage.section("account-tab-profile");
    assertThat(firstNameInputLocator).hasValue(savedFirstName);

    firstNameInputLocator.fill("");
    accountPage.save();
    assertThat(accountPage.host("account-first-name")).hasAttribute("invalid", "");
    unsavedChangesPrompt.assertBrowserReloadCanBeCancelled();

    firstNameInputLocator.fill("Saved profile");
    accountPage.save();
    unsavedChangesPrompt.assertBrowserReloadHasNoWarning();
    assertThat(firstNameInputLocator).hasValue("Saved profile");

    firstNameInputLocator.fill("Discarded by reload");
    unsavedChangesPrompt.assertBrowserReloadCanDiscardChanges();
    assertThat(firstNameInputLocator).hasValue("Saved profile");
  }

  private void verifyUnreadableBirthDateIsAnUnsavedChange(
      AccountPage accountPage, UnsavedChangesPrompt unsavedChangesPrompt) {
    Locator birthDatePicker = accountPage.host("account-birth-date");
    Locator birthDateInput = accountPage.input("account-birth-date");
    birthDatePicker.locator("[part~=clear-button]").click();
    accountPage.save();
    accountPage.assertMessage(uiTexts.getAccountSettingsSaveSuccess());
    accountPage.closeNotification();
    assertThat(birthDatePicker).hasJSProperty("value", "");

    birthDateInput.fill("kein-datum");
    birthDateInput.press("Tab");
    assertThat(birthDatePicker).not().hasAttribute("invalid", "");
    assertThat(birthDatePicker).hasJSProperty("value", "");
    unsavedChangesPrompt.assertBrowserReloadCanBeCancelled();
    accountPage.section("account-tab-security");
    unsavedChangesPrompt.keepEditing();
    assertThat(birthDateInput).hasValue("kein-datum");

    birthDateInput.clear();
    birthDateInput.press("Tab");
    unsavedChangesPrompt.assertBrowserReloadHasNoWarning();
    assertThat(birthDateInput).hasValue("");
  }

  private void assertUnsavedChangesActionsAreReachable(UnsavedChangesPrompt prompt) {
    Locator discard = prompt.root().locator(".cosmos-warning-button");
    Locator keepEditing =
        prompt
            .root()
            .getByRole(
                AriaRole.BUTTON,
                new Locator.GetByRoleOptions()
                    .setName(uiTexts.getUnsavedChangesKeepEditing())
                    .setExact(true));

    assertThat(discard).isVisible();
    assertThat(keepEditing).isFocused();
    BoundingBox discardBounds = discard.boundingBox();
    BoundingBox keepEditingBounds = keepEditing.boundingBox();
    assertTrue(
        discardBounds.y + discardBounds.height <= keepEditingBounds.y + 1,
        "Die Aktionen im schmalen Bestätigungsdialog stehen untereinander.");
  }

  @Test
  @DisplayName("ACCOUNT-01: Basisdaten speichern, neu laden und erneut speichern")
  @Description(
      """
      1. Eigenes aktives Konto über das Adminformular anlegen und normal anmelden.
      2. Kontoseite über das Benutzermenü öffnen; Namen/Geburtstag ändern und speichern.
      3. Erfolgsmeldung, Übersicht und deaktivierte unveränderte E-Mail prüfen; Seite neu laden.
      4. Gespeicherte Werte prüfen und eine zweite Änderung speichern; erneut neu laden.
      **Erwartet:** Basisdaten dauerhaft gespeichert, wiederholtes Speichern möglich, E-Mail unverändert.
      """)
  @Tag("avatars")
  @Tag("profile-form")
  @Tag("profile-notification")
  @Tag("notification-variants")
  void profilePersistsAndCanBeSavedTwice() {
    int viewportWidth = 1280;
    String email = account();
    browserPage.setViewportSize(viewportWidth, viewportWidth == 390 ? 844 : 900);
    AccountPage form = new AccountPage(browserPage);
    form.open();
    ProfileFormAppearanceChecks.assertFieldsAreReachable(browserPage);
    form.fill("Profile", "Saved", LocalDate.of(1992, 3, 4));
    form.host("account-gender").click();
    browserPage
        .getByRole(
            AriaRole.OPTION,
            new Page.GetByRoleOptions().setName(uiTexts.getGenderFemale()).setExact(true))
        .click();
    form.save();
    form.assertMessage(uiTexts.getAccountSettingsSaveSuccess());
    form.closeNotification();

    assertThat(browserPage.locator(".account-summary-name")).hasText("Profile Saved");
    assertThat(
            browserPage.locator(
                ".cosmos-topbar :is(.cosmos-avatar-initials, vaadin-avatar [part=abbr])"))
        .hasText("PS");
    new UserMenu(browserPage).open();

    assertThat(
            browserPage.locator(
                ".user-popover-avatar :is(.cosmos-avatar-initials, vaadin-avatar [part=abbr])"))
        .hasText("PS");
    new UserMenu(browserPage).close();

    assertThat(form.host("account-email")).hasJSProperty("readonly", true);
    assertThat(form.input("account-email")).isEnabled();
    assertThat(form.input("account-email")).hasAttribute("readonly", "");
    assertThat(form.input("account-email")).hasValue(email);
    browserPage.reload();

    assertThat(form.input("account-first-name")).hasValue("Profile");
    assertThat(form.input("account-last-name")).hasValue("Saved");
    assertThat(form.host("account-birth-date")).hasJSProperty("value", "1992-03-04");
    assertThat(form.input("account-gender")).hasValue(uiTexts.getGenderFemale());
    form.fill("Second", "Saved", LocalDate.of(1993, 4, 5));
    form.save();
    form.assertMessage(uiTexts.getAccountSettingsSaveSuccess());
    form.closeNotification();
    browserPage.reload();

    assertThat(form.input("account-first-name")).hasValue("Second");
    assertThat(
            browserPage.locator(
                ".cosmos-topbar :is(.cosmos-avatar-initials, vaadin-avatar [part=abbr])"))
        .hasText("SS");
    assertThat(form.host("account-birth-date")).hasJSProperty("value", "1993-04-05");
    assertThat(form.input("account-email")).hasValue(email);
    form.input("account-birth-date").fill("");
    form.host("account-gender").locator("[part~='clear-button']").click();
    form.input("account-first-name").click();
    form.save();
    form.assertMessage(uiTexts.getAccountSettingsSaveSuccess());
    browserPage.reload();

    assertThat(form.input("account-birth-date")).hasValue("");
    assertThat(form.input("account-gender")).hasValue("");
    verifyProfileNavigationHasNoClientErrors(form);
  }

  private void verifyProfileNavigationHasNoClientErrors(AccountPage account) {
    List<String> clientErrors = new ArrayList<>();
    Consumer<String> collectError = clientErrors::add;
    browserPage.onPageError(collectError);
    try {
      account.section("account-nav-notifications");
      assertThat(browserPage.locator("#notifications-inbox")).isVisible();
    } finally {
      browserPage.offPageError(collectError);
    }
    assertTrue(
        clientErrors.isEmpty(),
        () -> "JavaScript-Fehler beim Verlassen des Profils: " + clientErrors);
  }

  @Test
  @DisplayName("ACCOUNT-02: Pflichtfelder und Geburtsdatum verhindern ungültiges Speichern")
  @Description(
      """
      1. Eigenes Konto öffnen und Namen leeren; speichern: rote Felder und Pflichtfeldmeldung.
      2. Namen korrigieren und das heutige Datum als Geburtstag speichern.
      3. Jeweils rote Datumsmarkierung und Vergangenheitsregel prüfen; Seite neu laden.
      4. Sprache leeren, vor und nach dem Speichern die Markierung prüfen, Sprache neu wählen.
      **Erwartet:** Keine ungültigen Änderungen gespeichert; vorherige Werte bleiben erhalten.
      Die leere Sprache wird erst beim Speichern markiert; eine gültige Auswahl hebt dies auf.
      """)
  @Tag("profile-form")
  void invalidProfileNeverPersists() {
    int viewportWidth = 390;
    account();
    browserPage.setViewportSize(viewportWidth, viewportWidth == 390 ? 844 : 900);
    AccountPage form = new AccountPage(browserPage);
    form.open();
    String original = form.input("account-first-name").inputValue();
    for (String fieldId : List.of("account-first-name", "account-last-name")) {
      Locator clearButton = form.host(fieldId).locator("[part~=clear-button]");
      clearButton.click();
      form.input(fieldId).press("Tab");
      assertThat(form.input(fieldId)).hasValue("");
      assertThat(form.host(fieldId)).not().hasAttribute("invalid", "");
      assertThat(clearButton).not().isVisible();
    }
    form.input("account-first-name").fill(" ");
    form.save();
    form.assertMessage(uiTexts.getBaseValidationRequiredMessage());

    assertThat(form.host("account-first-name")).hasAttribute("invalid", "");
    assertThat(form.host("account-last-name")).hasAttribute("invalid", "");
    form.input("account-first-name").fill(original);
    assertThat(form.host("account-first-name")).not().hasAttribute("invalid", "");
    assertThat(form.host("account-last-name")).hasAttribute("invalid", "");
    form.closeNotification();
    LocalDate today = LocalDate.now(ZoneId.of("Europe/Berlin"));
    form.fill("NotSaved", "Invalid", today);
    form.save();
    form.assertMessage(uiTexts.getBaseValidationBirthDatePastMessage());

    assertThat(form.host("account-birth-date")).hasAttribute("invalid", "");
    form.closeNotification();
    browserPage.reload();

    assertThat(form.input("account-first-name")).hasValue(original);
    assertThat(form.host("account-birth-date")).hasJSProperty("value", "1990-01-01");

    Locator languageComboBox = form.host("account-language");
    Locator languageInput = form.input("account-language");
    languageInput.fill("");
    languageInput.press("Tab");
    assertThat(languageComboBox).hasJSProperty("value", "");
    assertThat(languageComboBox).not().hasAttribute("invalid", "");

    form.save();
    form.assertMessage(uiTexts.getBaseValidationRequiredMessage());
    assertThat(languageComboBox).hasAttribute("invalid", "");
    form.closeNotification();

    form.language(uiTexts.language());
    assertThat(languageComboBox).not().hasAttribute("invalid", "");
  }

  @Test
  @DisplayName("ACCOUNT-03: Gespeicherte Sprache gilt auch nach erneuter Anmeldung")
  @Description(
      """
      1. Eigenes Konto öffnen, Gegen-Sprache im Profil wählen und speichern.
      2. Erfolg und übersetzte Kontoseite prüfen; abmelden und erneut anmelden.
      3. Ohne Sprachkorrektur im Test die gespeicherte Sprache im Benutzermenü prüfen.
      **Erwartet:** Speicherung ändert die Sitzungssprache und die nächste Anmeldung übernimmt sie.
      """)
  @Tag("profile-form")
  void savedLanguageSurvivesNewLogin() {
    String email = account();
    AccountPage form = new AccountPage(browserPage);
    form.open();
    String other = uiTexts.language().equals("de") ? "en" : "de";
    UiTexts translated = new UiTexts(other);
    form.language(other);
    form.save();
    form.assertMessage(translated.getAccountSettingsSaveSuccess());

    assertThat(browserPage.locator(".account-settings"))
        .containsText(translated.getAccountSettingsTitle());
    // Logout mit der tatsächlich gespeicherten Sprache, ohne sie vor der Prüfung
    // zurückzustellen.
    new UserMenu(browserPage).open();
    UiActions.complete(
        browserPage,
        () ->
            browserPage
                .getByRole(
                    AriaRole.BUTTON,
                    new Page.GetByRoleOptions()
                        .setName(translated.getBaseLogoutButton())
                        .setExact(true))
                .click());
    new LoginPage(browserPage).assertFormVisible();
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(email, BrowserTestAccounts.USER_PASSWORD);
    new UserMenu(browserPage).open();

    assertThat(
            browserPage.getByRole(
                AriaRole.BUTTON,
                new Page.GetByRoleOptions()
                    .setName(translated.getBaseLogoutButton())
                    .setExact(true)))
        .isVisible();
    // Die gemeinsame Fixture meldet das Konto anschließend ab und stellt die Testsprache
    // zurück.
  }

  @Test
  @DisplayName("ACCOUNT-04: Schließen verwirft den E-Mail-Entwurf und erhält das Profil")
  @Description(
      "Den E-Mail-Dialog per Schließsymbol, Abbrechen, Escape und Außenklick schließen. Bei jedem erneuten Öffnen sind Adresse und Passwort leer. Gespeicherte Profildaten bleiben erhalten.")
  void emailDraftClosesWithoutChangingTheProfile() {
    String email = account();
    AccountPage form = new AccountPage(browserPage);
    form.open();
    form.input("account-first-name").fill("Draft");
    form.host("account-tab-security").click();
    new UnsavedChangesPrompt(browserPage, uiTexts).keepEditing();

    assertThat(form.input("account-first-name")).hasValue("Draft");
    form.save();
    form.assertMessage(uiTexts.getAccountSettingsSaveSuccess());
    form.closeNotification();
    assertThat(form.host("account-email-edit-profile")).hasCount(0);
    form.openEmail();

    assertThat(form.host("account-email-new"))
        .hasJSProperty("label", uiTexts.getAccountEmailDialogNewEmail());
    assertThat(form.host("account-email-confirm"))
        .hasJSProperty("label", uiTexts.getAccountEmailDialogConfirmEmail());
    assertThat(form.host("account-email-password"))
        .hasJSProperty("label", uiTexts.getAccountEmailDialogPassword());
    assertThat(form.dialog()).containsText(uiTexts.getAccountEmailDialogHint());
    assertThat(form.host("account-email-request")).hasText(uiTexts.getAccountEmailDialogRequest());
    assertThat(form.host("account-email-request")).isEnabled();
    for (String closeAction : List.of("icon", "cancel", "escape", "outside")) {
      form.input("account-email-new").fill("draft@example.test");
      form.input("account-email-confirm").fill("draft@example.test");
      Locator passwordInput = form.input("account-email-password");
      passwordInput.fill("Local-Draft-Only!");
      if ("escape".equals(closeAction)) {
        passwordInput.press("Escape");
        assertThat(passwordInput).hasValue("");
        assertThat(form.dialog()).hasCount(1);
      }
      form.closeEmail(closeAction);
      form.openEmail();

      assertThat(form.input("account-email-new")).hasValue("");
      assertThat(form.input("account-email-confirm")).hasValue("");
      assertThat(form.input("account-email-password")).hasValue("");
    }
    form.closeEmail("cancel");
    form.host("account-tab-profile").click();

    assertThat(form.input("account-first-name")).hasValue("Draft");
    assertThat(form.input("account-email")).hasValue(email);
  }

  @Test
  @DisplayName("AVATAR-01: Upload, Ausschnitt, Wiederöffnen, Initialen, Ersetzen und Löschen")
  @Description(
      "Profilbild per Drag-and-drop und Dateiauswahl hochladen. Ausschnitt, Wechsel zwischen Bild und Initialen, Abbrechen, Ersetzen und Löschen wirken sich erst beim Speichern aus.")
  @Tag("avatars")
  @Tag("native-confirmations")
  void avatarPersistsAcrossAllModes() throws Exception {
    int width = 1280;
    int height = 900;
    String email = account();
    browserPage.setViewportSize(width, height);
    AccountPage form = new AccountPage(browserPage);
    form.open();
    saveAndVerifyFirstAvatar();
    verifyAvatarInAdministration(email, width, height);
    cancelReplacementAndReturnToEditor();
    verifyModeSwitchAndAvatarReplacement();
    verifyAvatarRemovalRequiresSaving();
  }

  private void saveAndVerifyFirstAvatar() throws Exception {
    openAvatar();
    chooseMode(uiTexts.getAccountAvatarCustom());
    uploadAvatar(java.awt.Color.BLUE, true);

    assertThat(browserPage.locator(".account-avatar-upload")).isHidden();
    Locator reset = browserPage.locator("[data-avatar='reset']");

    browserPage.locator("[data-avatar='zoom']").focus();
    browserPage.keyboard().press("ArrowRight");
    reset.click();

    assertThat(browserPage.locator("[data-avatar='percent']")).hasText("100 %");
    browserPage.locator("[data-avatar='zoom']").focus();
    browserPage.keyboard().press("ArrowRight");
    saveAvatar();
    assertPhotos();
    browserPage.reload();
    assertPhotos();
    assertUnavailableImageFallsBackToInitials();
  }

  private void verifyAvatarInAdministration(String email, int width, int height) {
    try (BrowserActor administrator = new BrowserActor(testBrowser)) {
      AdminUsersPage users =
          administrator.loginAdmin(
              BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
      administrator.browserPage.setViewportSize(width, height);
      users.open();
      users.search(email);

      assertThat(users.emailCells(email)).hasCount(1);
      assertThat(users.grid().locator(".cosmos-avatar-circle img:visible")).hasCount(1);
      assertThat(users.grid().locator(".cosmos-avatar-circle img:visible")).isVisible();
      assertThat(users.grid().locator(".cosmos-avatar-status")).hasCount(0);
      AdminUserDialog editUserDialog = users.openEdit(email);
      AdminUserDeleteDialog deleteUserDialog = editUserDialog.requestDelete();
      assertThat(deleteUserDialog.root().locator(".admin-user-table-avatar img")).isVisible();
      deleteUserDialog.cancel();
      assertThat(
              administrator
                  .browserPage
                  .locator("vaadin-dialog.admin-user-delete-dialog")
                  .getByRole(
                      AriaRole.BUTTON,
                      new Locator.GetByRoleOptions()
                          .setName(uiTexts.getAdminUsersCancel())
                          .setExact(true)))
          .isHidden();
      editUserDialog.cancel();
      new UserMenu(administrator.browserPage).signOut();
    }
  }

  private void cancelReplacementAndReturnToEditor() throws Exception {
    openAvatar();

    assertThat(browserPage.locator("account-avatar-editor")).hasAttribute("data-mode", "CUSTOM");
    assertThat(browserPage.locator(".account-avatar-upload")).isVisible();
    assertThat(browserPage.locator(".account-avatar-crop-controls")).isHidden();
    uploadAvatar(java.awt.Color.RED);
    browserPage.locator("#account-avatar-cancel-selection").click();

    assertThat(browserPage.locator(".account-avatar-upload")).isVisible();
    assertThat(browserPage.locator("account-avatar-editor"))
        .hasAttribute("data-local-image", "false");
    uploadAvatar(java.awt.Color.RED);
    browserPage.locator("#account-avatar-cancel").click();
    openAvatar();

    assertThat(browserPage.locator("account-avatar-editor"))
        .hasAttribute("data-local-image", "false");
  }

  private void verifyModeSwitchAndAvatarReplacement() throws Exception {
    chooseMode(uiTexts.getAccountAvatarInitials());
    saveAvatar();

    assertThat(browserPage.locator(".account-summary-avatar .cosmos-avatar-circle img")).isHidden();
    openAvatar();
    chooseMode(uiTexts.getAccountAvatarCustom());
    saveAvatar();
    assertPhotos();
    openAvatar();
    uploadAvatar(java.awt.Color.RED);
    saveAvatar();
    assertPhotos();
    openAvatar();
  }

  private void verifyAvatarRemovalRequiresSaving() {
    browserPage.locator("#account-avatar-delete").click();
    Locator confirmation = browserPage.locator("#account-avatar-delete-confirmation");

    assertThat(confirmation).hasJSProperty("opened", true);
    assertThat(confirmation).containsText(uiTexts.getAccountAvatarDeleteQuestion());
    assertThat(confirmation).containsText(uiTexts.getAccountAvatarDeleteHint());
    browserPage.locator("#account-avatar-delete-confirmation-cancel").click();

    assertThat(browserPage.locator("account-avatar-editor")).hasAttribute("data-mode", "CUSTOM");
    browserPage.locator("#account-avatar-delete").click();
    browserPage.locator("#account-avatar-delete-confirmation-submit").click();

    assertThat(browserPage.locator("account-avatar-editor")).hasAttribute("data-mode", "INITIALS");
    browserPage.locator("#account-avatar-cancel").click();
    browserPage.reload();
    assertPhotos();
    openAvatar();
    browserPage.locator("#account-avatar-delete").click();
    browserPage.locator("#account-avatar-delete-confirmation-submit").click();
    saveAvatar();
    browserPage.reload();

    assertThat(browserPage.locator(".account-summary-avatar .cosmos-avatar-circle img")).isHidden();
    openAvatar();

    assertThat(browserPage.locator("#account-avatar-delete")).isHidden();
    browserPage.locator("#account-avatar-cancel").click();
  }

  @Test
  @DisplayName("AVATAR-02: Beschädigten Bildupload ablehnen und gültiges Bild speichern")
  @Description(
      """
      1. Eigenes Konto anlegen, Profilbilddialog öffnen und Bildmodus wählen.
      2. Eine als PNG bezeichnete Datei mit ungültigen Bilddaten hochladen.
      3. Lokalisierte Bildfehlermeldung und fehlenden lokalen Ausschnitt prüfen.
      4. Im selben Dialog ein gültiges PNG wählen, speichern und Seite neu laden.
      **Erwartet:** Ungültige Daten werden abgelehnt; der Dialog bleibt bedienbar,
      nur das anschließend gültige Profilbild wird dauerhaft angezeigt.
      """)
  @Tag("avatars")
  void corruptAvatarCanBeCorrectedWithoutReopeningDialog() throws Exception {
    browserPage.setViewportSize(390, 844);
    account();
    AccountPage form = new AccountPage(browserPage);
    form.open();
    openAvatar();
    chooseMode(uiTexts.getAccountAvatarCustom());
    browserPage
        .waitForFileChooser(() -> browserPage.locator("#account-avatar-choose").click())
        .setFiles(
            new com.microsoft.playwright.options.FilePayload(
                "broken.png", "image/png", new byte[] {(byte) 137, 80, 78, 71, 13, 10, 26, 10}));

    assertThat(browserPage.locator("[data-avatar='error']"))
        .hasText(uiTexts.getAccountAvatarImageError());
    assertThat(browserPage.locator("account-avatar-editor"))
        .hasAttribute("data-local-image", "false");
    assertThat(browserPage.locator(".account-avatar-crop-controls")).isHidden();
    form.assertMessage(uiTexts.getAccountAvatarImageError());
    form.closeNotification();
    uploadAvatar(java.awt.Color.BLUE);

    assertThat(browserPage.locator("[data-avatar='error']")).isEmpty();
    saveAvatar();
    browserPage.reload();
    assertPhotos();
  }

  private void openAvatar() {
    new AccountPage(browserPage).section("account-avatar-edit");

    assertThat(browserPage.locator("#account-avatar-choose")).isAttached();
  }

  private void chooseMode(String label) {
    Locator avatarModeTabLocator =
        browserPage
            .locator("#account-avatar-mode vaadin-tab")
            .filter(new Locator.FilterOptions().setHasText(label));

    assertThat(avatarModeTabLocator).isVisible();
    avatarModeTabLocator.click();
  }

  private void uploadAvatar(java.awt.Color color) throws Exception {
    uploadAvatar(color, false);
  }

  private void uploadAvatar(java.awt.Color color, boolean drop) throws Exception {
    BufferedImage image =
        new java.awt.image.BufferedImage(160, 120, java.awt.image.BufferedImage.TYPE_INT_RGB);
    Graphics2D graphics = image.createGraphics();
    graphics.setColor(color);
    graphics.fillRect(0, 0, 160, 120);
    graphics.setColor(java.awt.Color.WHITE);
    graphics.fillRect(60, 40, 40, 40);
    graphics.dispose();
    ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
    javax.imageio.ImageIO.write(image, color.equals(java.awt.Color.RED) ? "jpeg" : "png", bytes);
    String filename = color.equals(java.awt.Color.RED) ? "fixture.jpeg" : "fixture.png";
    String contentType = color.equals(java.awt.Color.RED) ? "image/jpeg" : "image/png";
    if (drop) {
      JSHandle transfer =
          browserPage.evaluateHandle(
              """
              data => {
                const bytes = Uint8Array.from(atob(data.bytes), c => c.charCodeAt(0));
                const transfer = new DataTransfer();
                transfer.items.add(new File([bytes], data.filename, { type: data.contentType }));
                return transfer;
              }
              """,
              Map.of(
                  "bytes", Base64.getEncoder().encodeToString(bytes.toByteArray()),
                  "filename", filename,
                  "contentType", contentType));
      try {
        Locator upload = browserPage.locator("#account-avatar-upload");
        upload.dispatchEvent("dragover", Map.of("dataTransfer", transfer));

        assertThat(upload).hasAttribute("dragover-valid", "true");
        upload.dispatchEvent("drop", Map.of("dataTransfer", transfer));
      } finally {
        transfer.dispose();
      }
    } else {
      browserPage
          .waitForFileChooser(() -> browserPage.locator("#account-avatar-choose").click())
          .setFiles(
              new com.microsoft.playwright.options.FilePayload(
                  filename, contentType, bytes.toByteArray()));
    }
    assertThat(browserPage.locator("account-avatar-editor"))
        .hasAttribute("data-local-image", "true");
    assertThat(browserPage.locator(".account-avatar-crop-controls")).isVisible();
  }

  private void saveAvatar() {
    UiActions.complete(browserPage, () -> browserPage.locator("#account-avatar-save").click());

    assertThat(browserPage.locator("vaadin-dialog.account-avatar-dialog[opened]")).hasCount(0);
    new AccountPage(browserPage).assertMessage(uiTexts.getAccountAvatarSaved());
    new AccountPage(browserPage).closeNotification();
  }

  private void assertPhotos() {
    Locator navigationToggle = browserPage.locator("#account-navigation-toggle");

    assertThat(navigationToggle).hasCount(1);
    boolean mobileNavigation = navigationToggle.isVisible();
    if (mobileNavigation) {
      if (!"true".equals(navigationToggle.getAttribute("aria-expanded"))) {
        UiActions.complete(browserPage, navigationToggle::click);
      }
      assertThat(navigationToggle).hasAttribute("aria-expanded", "true");
    }
    for (String selector : new String[] {".account-summary-avatar", ".cosmos-topbar"}) {
      Locator image = browserPage.locator(selector + " .cosmos-avatar-circle img");

      assertThat(image).isVisible();
      assertThat(image).hasJSProperty("complete", true);
      assertTrue(((Number) image.evaluate("e => e.naturalWidth")).intValue() > 0);
    }
    if (mobileNavigation) {
      UiActions.complete(browserPage, navigationToggle::click);

      assertThat(navigationToggle).hasAttribute("aria-expanded", "false");
    }
    new UserMenu(browserPage).open();

    assertThat(browserPage.locator(".user-popover-avatar .cosmos-avatar-circle img")).isVisible();
    new UserMenu(browserPage).close();
  }

  @Test
  @DisplayName("INPUT-01: Kompakte Geburtstage werden bei Blur und Enter lokalisiert übernommen")
  @Description(
      "Im Kontodatumsfeld vier/sechs/acht Ziffern und 1950/2049 per Enter und Tab prüfen. Ein ungültiger Tag wird beim Speichern abgelehnt.")
  void compactBirthDatesUseTheRealFrontendParser() {
    account();
    AccountPage form = new AccountPage(browserPage);
    form.open();
    boolean german = uiTexts.language().equals("de");
    String[][] samples = {
      {"4586", "5486", "1986-05-04"},
      {"26041986", "04261986", "1986-04-26"},
      {"010150", "010150", "1950-01-01"},
      {"010149", "010149", "2049-01-01"}
    };
    for (int dateSampleIndex = 0; dateSampleIndex < samples.length; dateSampleIndex++) {
      form.input("account-birth-date").fill(samples[dateSampleIndex][german ? 0 : 1]);
      form.input("account-birth-date").press(dateSampleIndex % 2 == 0 ? "Tab" : "Enter");

      assertThat(form.host("account-birth-date"))
          .hasJSProperty("value", samples[dateSampleIndex][2]);
      assertThat(form.input("account-birth-date"))
          .hasValue(uiTexts.dateInput(LocalDate.parse(samples[dateSampleIndex][2])));
    }
    form.input("account-birth-date").fill(german ? "310286" : "023186");
    form.input("account-birth-date").press("Tab");

    assertThat(form.host("account-birth-date")).not().hasAttribute("invalid", "");
    form.save();
    assertThat(form.host("account-birth-date")).hasAttribute("invalid", "");
    form.assertMessage(uiTexts.getBaseValidationBirthDatePastMessage());
    form.closeNotification();
  }

  @Test
  @DisplayName("STATUS-03: Der am Profilbild ausgewählte Status gilt auch im Benutzermenü")
  @Description("Statusliste per Tastatur öffnen, einen Status wählen und nach Neuladen prüfen.")
  @Tag("avatars")
  void accountAvatarStatusIsSynchronized() {
    account();
    new AccountPage(browserPage).open();
    Locator statusButton = browserPage.locator("#account-avatar-status vaadin-select-value-button");
    statusButton.focus();

    assertThat(statusButton).isFocused();
    statusButton.press("Space");
    String newStatus = uiTexts.getUserStatusEmployed();
    Locator option =
        browserPage
            .getByRole(AriaRole.OPTION)
            .filter(
                new Locator.FilterOptions()
                    .setHas(
                        browserPage.getByText(
                            newStatus, new Page.GetByTextOptions().setExact(true))));
    assertThat(option).isVisible();
    UiActions.completeValueChange(browserPage, option::click);

    new UserStatusMenu(browserPage).expect(newStatus);
    new UserMenu(browserPage).close();
    browserPage.reload();

    assertThat(browserPage.locator("#account-avatar-status")).containsText(newStatus);
  }

  private void assertUnavailableImageFallsBackToInitials() {
    String avatarResourcePattern = "**/VAADIN/dynamic/resource/**";
    browserPage.route(
        avatarResourcePattern,
        route ->
            route.fulfill(
                new com.microsoft.playwright.Route.FulfillOptions()
                    .setStatus(404)
                    .setBody("Missing test image")));
    try {
      browserPage.reload();
      assertThat(browserPage.locator(".cosmos-topbar .cosmos-avatar-circle img")).isHidden();
      assertThat(
              browserPage.locator(
                  ".cosmos-topbar :is(.cosmos-avatar-initials, vaadin-avatar [part=abbr])"))
          .isVisible();
    } finally {
      browserPage.unroute(avatarResourcePattern);
      browserPage.reload();
    }
    assertPhotos();
  }
}
