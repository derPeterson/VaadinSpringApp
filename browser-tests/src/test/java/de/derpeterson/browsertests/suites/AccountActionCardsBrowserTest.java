package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.pages.AccountFormAppearanceChecks;
import de.derpeterson.browsertests.pages.AccountPage;
import de.derpeterson.browsertests.pages.ActionGridChecks;
import de.derpeterson.browsertests.pages.AdminUsersPage;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.UserMenu;
import io.qameta.allure.Feature;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
@Feature("Aktionen in der Kontoverwaltung")
public class AccountActionCardsBrowserTest extends BrowserFixture {
  @ParameterizedTest
  @ValueSource(ints = {1280, 390})
  @DisplayName(
      "ACCOUNT-CARDS-01: Beide Kontoaktionen bleiben erreichbar und ihre Bestätigung abbrechbar")
  void accountActionCardsKeepTheirActionsReachable(int viewportWidth) {
    LoginPage loginPage = new LoginPage(browserPage);
    loginPage.open();
    loginPage.signIn(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    String accountEmailAddress = "action-cards-" + UUID.randomUUID() + "@example.test";
    new AdminUsersPage(browserPage)
        .createActiveUser(accountEmailAddress, BrowserTestAccounts.USER_PASSWORD);
    new UserMenu(browserPage).signOut();
    loginPage.open();
    loginPage.signIn(accountEmailAddress, BrowserTestAccounts.USER_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    browserPage.setViewportSize(viewportWidth, viewportWidth == 390 ? 844 : 900);
    AccountPage accountPage = new AccountPage(browserPage);
    accountPage.open();
    accountPage.section("account-tab-security");
    browserPage.locator("#account-security-tab-lifecycle").click();

    assertThat(browserPage.locator(".account-lifecycle-action")).hasCount(2);
    for (String accountAction : new String[] {"DEACTIVATE", "DELETE"}) {
      Locator actionCardLocator =
          browserPage.locator(".account-lifecycle-action[data-action=" + accountAction + "]");
      Locator actionButtonLocator = actionCardLocator.locator("vaadin-button");
      String accountActionText =
          accountAction.equals("DELETE")
              ? uiTexts.getAccountDeleteAction()
              : uiTexts.getAccountDeactivateAction();

      assertThat(actionButtonLocator).hasText(accountActionText);
      if (viewportWidth <= 600) {
        ActionGridChecks.assertAtMobileWidths(
            browserPage,
            () ->
                ActionGridChecks.assertButtonsFillColumn(
                    actionCardLocator.locator(".account-lifecycle-copy"), actionButtonLocator));
      }

      actionButtonLocator.click();
      Locator identityDialogLocator = browserPage.locator("#account-lifecycle-proof[opened]");
      assertThat(identityDialogLocator.locator("#account-lifecycle-password")).isVisible();
      AccountFormAppearanceChecks.assertEqualDialogActions(
          browserPage, identityDialogLocator, uiTexts.getAdminUsersCancel(), accountActionText);
      identityDialogLocator
          .getByRole(
              AriaRole.BUTTON,
              new Locator.GetByRoleOptions().setName(uiTexts.getAdminUsersCancel()).setExact(true))
          .click();
      assertThat(identityDialogLocator).hasCount(0);
      assertThat(actionButtonLocator).isEnabled();
    }
    assertTrue(
        (boolean) browserPage.evaluate("document.documentElement.scrollWidth <= innerWidth"));
  }
}
