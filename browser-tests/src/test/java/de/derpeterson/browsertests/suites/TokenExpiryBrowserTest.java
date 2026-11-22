package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static de.derpeterson.app.config.AppRouteConstants.HOME_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.VERIFICATION_ROUTE;
import static de.derpeterson.browsertests.BrowserRoutes.path;
import static de.derpeterson.browsertests.BrowserRoutes.urlPattern;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import de.derpeterson.app.config.TokenDurationPolicy;
import de.derpeterson.browsertests.BrowserActor;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.mail.MailpitInbox;
import de.derpeterson.browsertests.mail.MailpitInbox.CapturedMail;
import de.derpeterson.browsertests.pages.ForgotPasswordPage;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.RegistrationPage;
import de.derpeterson.browsertests.pages.ResetPasswordPage;
import de.derpeterson.browsertests.pages.TokenConfigurationPage;
import de.derpeterson.browsertests.pages.UserMenu;
import de.derpeterson.browsertests.pages.VerificationPage;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
@Feature("Tatsächlicher Tokenablauf und erneuter Mailversand")
public class TokenExpiryBrowserTest extends BrowserFixture {
  @Test
  @DisplayName("VER-03A: Abgelaufener Mailbutton, erneuter Versand und tatsächliche Aktivierung")
  @Description(
      """
      1. Verifikationsgültigkeit als Admin vorübergehend auf die echte Mindestdauer eine Minute setzen.
      2. Eigenes Konto registrieren und reguläre SMTP-Mail einschließlich ersetztem Branding-Footer erfassen.
      3. Den Ablauf ab gelieferter Mail abwarten. Der alte Mailbutton zeigt den Ablaufhinweis.
      4. Erneut senden anklicken; nur neue Mail-ID erfassen, deren echten Button nutzen und anmelden.
      5. Originaldauer über Adminoberfläche wiederherstellen.
      **Erwartet:** Ablauf und erneuter Versand funktionieren ohne künstliche Zeit-/Tokenmanipulation.
      """)
  void expiredVerificationCanBeResentAndActivated() {
    TokenConfigurationPage config = admin();
    String label = uiTexts.getAdminConfigEntryVerificationTokenValidDuration();
    String original = config.value(label);
    try {
      config.enter(label, TokenDurationPolicy.MINIMUM_TOKEN_VALIDITY.toString());
      config.save();
      try (BrowserActor browserActor = new BrowserActor(testBrowser)) {
        String email = email();
        RegistrationPage registration = new RegistrationPage(browserActor.browserPage);
        registration.open();
        registration.fillValid(email, BrowserTestAccounts.USER_PASSWORD);
        registration.submit();
        registration.assertSubmitted(email);
        MailpitInbox inbox = new MailpitInbox(browserActor.browserContext);
        CapturedMail old = inbox.awaitVerificationMail(email);
        long mailReceivedAt = System.nanoTime();
        waitForExpiry(browserActor.browserContext, mailReceivedAt);
        try (Page expired = inbox.openVerificationAction(old)) {
          assertThat(
                  expired.getByRole(
                      AriaRole.HEADING,
                      new Page.GetByRoleOptions()
                          .setName(uiTexts.getVerificationExpiredTitle())
                          .setExact(true)))
              .isVisible();
          expired
              .getByRole(
                  AriaRole.BUTTON,
                  new Page.GetByRoleOptions().setName(uiTexts.getBaseResendButton()).setExact(true))
              .click();

          assertThat(expired.locator("vaadin-notification-card:not([closing])"))
              .containsText(
                  uiTexts.visibleText(expired, uiTexts.getVerificationExpiredSuccessMessage()));
          CapturedMail fresh = inbox.awaitVerificationMailAfter(email, old);

          assertNotEquals(old.id(), fresh.id());
          inbox.openVerificationLink(fresh).close();
          try (Page stale = inbox.openVerificationAction(old)) {
            new VerificationPage(stale).assertExpired();
          }
        }
        browserActor.login(email, BrowserTestAccounts.USER_PASSWORD);

        assertThat(browserActor.browserPage).hasURL(urlPattern(HOME_ROUTE));
        new UserMenu(browserActor.browserPage).selectTestLanguage();
        new UserMenu(browserActor.browserPage).assertUserSignedInWithoutAdminAction(email);
      }
    } finally {
      config.open();
      config.enter(label, original);
      config.save();
    }
  }

  @Test
  @DisplayName(
      "RESET-06A: Bereits geöffnetes Resetformular akzeptiert keinen inzwischen abgelaufenen Token")
  @Description(
      """
      1. Resetgültigkeit vorübergehend auf eine Minute setzen; eigenes Konto registrieren und aktivieren.
      2. Passwort vergessen über UI anfordern; echte Mail mit Branding-Footer öffnen: Formular sichtbar.
      3. Den Ablauf ab gelieferter Mail abwarten. Ein gültiges Passwort löst den Ablaufhinweis aus.
      4. Ursprüngliches Passwort funktioniert weiterhin; Originaldauer wiederherstellen.
      **Erwartet:** Auch ein zuvor gültiges offenes Formular verlängert den Token nicht.
      """)
  void openResetFormCannotExtendItsToken() {
    TokenConfigurationPage config = admin();
    String label = uiTexts.getAdminConfigEntryPasswordResetTokenValidDuration();
    String original = config.value(label);
    try {
      config.enter(label, TokenDurationPolicy.MINIMUM_TOKEN_VALIDITY.toString());
      config.save();
      try (BrowserActor browserActor = new BrowserActor(testBrowser)) {
        String email = email();
        RegistrationPage registration = new RegistrationPage(browserActor.browserPage);
        registration.open();
        registration.fillValid(email, BrowserTestAccounts.USER_PASSWORD);
        registration.submit();
        registration.assertSubmitted(email);
        MailpitInbox inbox = new MailpitInbox(browserActor.browserContext);
        inbox.openVerificationLink(inbox.awaitVerificationMail(email)).close();
        ForgotPasswordPage forgot = new ForgotPasswordPage(browserActor.browserPage);
        forgot.open();
        forgot.enterEmail(email);
        forgot.submit();
        forgot.requestedResponse();
        CapturedMail resetMail = inbox.awaitPasswordResetMail(email);
        long mailReceivedAt = System.nanoTime();
        try (Page reset = inbox.openPasswordResetLink(resetMail)) {
          waitForExpiry(browserActor.browserContext, mailReceivedAt);
          ResetPasswordPage form = new ResetPasswordPage(reset);
          form.fillPasswords("ChangedPassword!", "ChangedPassword!");
          form.submit();

          assertThat(reset.locator("vaadin-notification-card:not([closing])"))
              .containsText(uiTexts.getResetPasswordExpiredText());
          assertThat(reset.locator("vaadin-notification-card:not([closing])"))
              .not()
              .containsText(uiTexts.getBaseSuccessTitle());
          reset.reload();
          new ResetPasswordPage(reset).assertExpired();
        }
        browserActor.login(email, "ChangedPassword!");
        new LoginPage(browserActor.browserPage).assertRejected();
        browserActor.login(email, BrowserTestAccounts.USER_PASSWORD);

        assertThat(browserActor.browserPage).hasURL(urlPattern(HOME_ROUTE));
        new UserMenu(browserActor.browserPage).selectTestLanguage();
        new UserMenu(browserActor.browserPage).assertUserSignedInWithoutAdminAction(email);
      }
    } finally {
      config.open();
      config.enter(label, original);
      config.save();
    }
  }

  @Test
  @DisplayName(
      "VER-02B: Verifikationsanfrage mit Pflichtfeld, Syntaxfehler und korrigierter echter Mail")
  @Description(
      """
      1. Eigenes unverifiziertes Konto registrieren, echte Mail erfassen und nicht aktivieren.
      2. Unbekannten Verifikationslink öffnen; angebotenes Anfrageformular leer absenden: Pflichtfeldfehler.
      3. Ungültige Adresse versuchen: Syntaxfehler; echte eigene Adresse korrigieren und senden.
      4. Vor Ablauf der Minute einen Wartehinweis erwarten, danach erneut senden und den neuen echten Mailbutton zur Aktivierung nutzen.
      **Erwartet:** Korrigierbares Formular mit lokalisierten Fehlern; erneuter Versand über echte UI.
      """)
  void verificationRequestValidatesAndCanBeCorrected() {
    String emailAddress = email();
    RegistrationPage registrationPage = new RegistrationPage(browserPage);
    registrationPage.open();
    registrationPage.fillValid(emailAddress, BrowserTestAccounts.USER_PASSWORD);
    registrationPage.submit();
    registrationPage.assertSubmitted(emailAddress);
    Instant resendAllowedInstant = Instant.now().plusSeconds(61);
    MailpitInbox mailpitInbox = new MailpitInbox(browserContext);
    CapturedMail previousVerificationMail = mailpitInbox.awaitVerificationMail(emailAddress);
    browserPage.navigate(path(VERIFICATION_ROUTE) + "/" + UUID.randomUUID());
    new VerificationPage(browserPage).assertUnknownToken();
    Locator emailInputLocator =
        browserPage.getByLabel(
            uiTexts.getPublicEmailField(), new Page.GetByLabelOptions().setExact(true));
    Locator sendButtonLocator =
        browserPage.getByRole(
            AriaRole.BUTTON,
            new Page.GetByRoleOptions()
                .setName(uiTexts.getVerificationRequestActivationLink())
                .setExact(true));
    sendButtonLocator.click();
    checkRequestError(uiTexts.getBaseValidationRequiredMessage());
    emailInputLocator.fill("invalid");
    sendButtonLocator.click();
    checkRequestError(uiTexts.getBaseValidationEmailInvalidMessage());
    emailInputLocator.fill(emailAddress);
    sendButtonLocator.click();

    Locator waitNotificationLocator =
        browserPage.locator("vaadin-notification-card:not([closing])");
    assertThat(waitNotificationLocator).containsText(uiTexts.getEmailVerificationWait());
    waitNotificationLocator.getByRole(AriaRole.BUTTON).click();
    browserPage.waitForCondition(
        () -> Instant.now().isAfter(resendAllowedInstant),
        new Page.WaitForConditionOptions().setTimeout(65_000));
    sendButtonLocator.click();

    assertThat(browserPage.locator("vaadin-notification-card:not([closing])"))
        .containsText(
            uiTexts.visibleText(browserPage, uiTexts.getVerificationNotFoundSuccessMessage()));
    mailpitInbox
        .openVerificationLink(
            mailpitInbox.awaitVerificationMailAfter(emailAddress, previousVerificationMail))
        .close();
  }

  private void checkRequestError(String message) {
    Locator notice = browserPage.locator("vaadin-notification-card:not([closing])");

    assertThat(notice).containsText(uiTexts.visibleText(browserPage, message));
    assertThat(browserPage.locator("vaadin-email-field[invalid]")).hasCount(1);
    notice.getByRole(AriaRole.BUTTON).click();

    assertThat(notice).not().isVisible();
  }

  private TokenConfigurationPage admin() {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    TokenConfigurationPage config = new TokenConfigurationPage(browserPage);
    config.open();
    return config;
  }

  private void waitForExpiry(BrowserContext browserContext, long mailReceivedAt) {
    Duration validityWithMargin = TokenDurationPolicy.MINIMUM_TOKEN_VALIDITY.plusSeconds(1);
    // Beim SMTP-Eingang existiert das Token bereits. Die Formularnavigation zählt zur Wartezeit.
    browserContext.waitForCondition(
        () -> System.nanoTime() - mailReceivedAt >= validityWithMargin.toNanos(),
        new BrowserContext.WaitForConditionOptions()
            .setTimeout((double) validityWithMargin.plusSeconds(5).toMillis()));
  }

  private String email() {
    return "expiry-" + UUID.randomUUID() + "@example.test";
  }
}
