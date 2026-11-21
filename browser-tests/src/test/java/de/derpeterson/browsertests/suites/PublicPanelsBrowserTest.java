package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.mail.MailpitInbox;
import de.derpeterson.browsertests.pages.AccountPage;
import de.derpeterson.browsertests.pages.AccountSecurityPage;
import de.derpeterson.browsertests.pages.ActionGridChecks;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.RegistrationPage;
import de.derpeterson.browsertests.pages.UiActions;
import de.derpeterson.browsertests.pages.UserMenu;
import de.derpeterson.browsertests.pages.VerificationPage;
import io.qameta.allure.Feature;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Prüft öffentliche Bestätigungsaktionen nach echten Mailpit-Links am Smartphone. */
@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
@Feature("Öffentliche Karten")
public class PublicPanelsBrowserTest extends BrowserFixture {
  @Test
  @DisplayName("CARD-04: Neue E-Mail-Adresse wird erst durch den Bestätigungsbutton übernommen")
  void emailChangeConfirmationFitsOnASmartphone() {
    setSmartphoneViewport(browserPage);
    String accountEmailAddress = registerVerifiedAccountEmail("email-change");
    LoginPage loginPage = new LoginPage(browserPage);
    loginPage.open();
    loginPage.signIn(accountEmailAddress, BrowserTestAccounts.USER_PASSWORD);

    String changedEmailAddress = "cards-changed-" + UUID.randomUUID() + "@example.test";
    new UserMenu(browserPage).selectTestLanguage();
    new AccountPage(browserPage).open();
    AccountSecurityPage accountSecurityPage = new AccountSecurityPage(browserPage);
    accountSecurityPage.openEmail();
    accountSecurityPage.email(
        changedEmailAddress, changedEmailAddress, BrowserTestAccounts.USER_PASSWORD);
    accountSecurityPage.requestEmail();

    MailpitInbox mailpitInbox = new MailpitInbox(browserContext);
    MailpitInbox.CapturedMail confirmationMail =
        mailpitInbox.awaitSecurityMail(changedEmailAddress, uiTexts.getAccountEmailChangeSubject());
    try (Page confirmationPage = mailpitInbox.openEmailChangeAction(confirmationMail)) {
      setSmartphoneViewport(confirmationPage);
      Locator confirmAction = confirmationPage.locator("#account-email-confirm-action");
      assertPanelAndActionFitViewport(confirmationPage, confirmAction);
      UiActions.complete(confirmationPage, confirmAction::click);

      assertThat(confirmationPage.locator("#account-email-confirmation"))
          .containsText(uiTexts.getAccountEmailConfirmationSuccess());
    }
  }

  @Test
  @DisplayName("CARD-05: Selbstdeaktivierung führt über Hinweisseite und echten Reaktivierungslink")
  void accountReactivationFitsOnASmartphone() {
    setSmartphoneViewport(browserPage);
    String accountEmailAddress = registerVerifiedAccountEmail("reactivation");
    LoginPage loginPage = new LoginPage(browserPage);
    loginPage.open();
    loginPage.signIn(accountEmailAddress, BrowserTestAccounts.USER_PASSWORD);

    browserPage.navigate("/account?section=security&tab=lifecycle");
    browserPage.locator("#account-deactivate").click();
    browserPage
        .locator("#account-lifecycle-password input")
        .fill(BrowserTestAccounts.USER_PASSWORD);
    browserPage.locator("#account-lifecycle-submit").click();
    assertThat(browserPage.getByText(uiTexts.getAccountDeactivatedSuccess())).isVisible();

    loginPage.open();
    loginPage.signInFirstFactor(accountEmailAddress, BrowserTestAccounts.USER_PASSWORD);
    assertThat(browserPage.locator("#pending-reactivation-email"))
        .containsText(accountEmailAddress);
    ActionGridChecks.assertActions(browserPage.locator(".pending-verification-actions"), 2, true);

    MailpitInbox mailpitInbox = new MailpitInbox(browserContext);
    MailpitInbox.CapturedMail deactivationMail =
        mailpitInbox.awaitSecurityMail(
            accountEmailAddress, uiTexts.getAccountDeactivatedMailSubject());
    try (Page reactivationPage = mailpitInbox.openAccountReactivationAction(deactivationMail)) {
      setSmartphoneViewport(reactivationPage);
      Locator reactivateAction = reactivationPage.locator("#account-reactivation-submit");
      assertPanelAndActionFitViewport(reactivationPage, reactivateAction);
      reactivateAction.click();

      assertThat(reactivationPage.locator(".public-panel"))
          .containsText(uiTexts.getAccountReactivateSuccess());
    }
  }

  private String registerAccountEmail(String scenarioName) {
    String accountEmailAddress =
        "cards-" + scenarioName + "-" + UUID.randomUUID() + "@example.test";
    RegistrationPage registrationPage = new RegistrationPage(browserPage);
    registrationPage.open();
    registrationPage.fillValid(accountEmailAddress, BrowserTestAccounts.USER_PASSWORD);
    registrationPage.submit();
    registrationPage.assertSubmitted(accountEmailAddress);
    return accountEmailAddress;
  }

  private String registerVerifiedAccountEmail(String scenarioName) {
    String accountEmailAddress = registerAccountEmail(scenarioName);
    MailpitInbox mailpitInbox = new MailpitInbox(browserContext);
    try (Page verificationPage =
        mailpitInbox.openVerificationLink(
            mailpitInbox.awaitVerificationMail(accountEmailAddress))) {
      new VerificationPage(verificationPage).assertActivated();
    }
    return accountEmailAddress;
  }

  private void setSmartphoneViewport(Page targetPage) {
    targetPage.setViewportSize(390, 844);
  }

  private void assertPanelAndActionFitViewport(Page targetPage, Locator action) {
    assertThat(targetPage.locator(".public-panel")).isVisible();
    assertThat(action).isVisible();
    assertTrue(
        (Boolean)
            action.evaluate(
                "button => { const bounds = button.getBoundingClientRect(); return bounds.left >= -1 && bounds.right <= innerWidth + 1; }"),
        "Die Bestätigung muss horizontal erreichbar sein.");
  }
}
