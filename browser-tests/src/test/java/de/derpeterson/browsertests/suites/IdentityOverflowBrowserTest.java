package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static de.derpeterson.browsertests.BrowserRoutes.path;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import de.derpeterson.browsertests.BrowserActor;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.pages.AccountPage;
import de.derpeterson.browsertests.pages.AdminUserDeleteDialog;
import de.derpeterson.browsertests.pages.AdminUserDialog;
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
@Feature("Begrenzte Benutzerangaben")
public class IdentityOverflowBrowserTest extends BrowserFixture {
  @ParameterizedTest
  @ValueSource(ints = {1280, 390})
  @DisplayName(
      "IDENTITY-01: Lange Kontodaten bleiben vollständig gespeichert und lesbar erreichbar")
  void identitySurfacesKeepFullValuesWithinTheirAvailableSpace(int viewportWidth) {
    LoginPage administratorLoginPage = new LoginPage(browserPage);
    administratorLoginPage.open();
    administratorLoginPage.signIn(
        BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    AdminUsersPage usersPage = new AdminUsersPage(browserPage);
    String firstName = "Alexandermatthias".repeat(3);
    String lastName = "Langnamennachname".repeat(3);
    String accountId = UUID.randomUUID().toString();
    // Mit der kurzen Adresse kann die Desktop-Ansicht nach der Namensänderung zurückwechseln.
    String accountEmailAddress =
        viewportWidth == 1280
            ? "id-" + accountId.substring(0, 8) + "@x.test"
            : "identity-"
                + accountId
                + "@"
                + "d".repeat(60)
                + "."
                + "e".repeat(60)
                + "."
                + "f".repeat(60)
                + ".test";
    usersPage.createActiveUser(accountEmailAddress, BrowserTestAccounts.USER_PASSWORD);
    AdminUserDialog editUserDialog = usersPage.openEdit(accountEmailAddress);
    editUserDialog.firstName().fill(firstName);
    editUserDialog.lastName().fill(lastName);
    editUserDialog.save();
    browserPage.setViewportSize(viewportWidth, viewportWidth == 390 ? 844 : 900);
    editUserDialog = usersPage.openEdit(accountEmailAddress);
    AdminUserDeleteDialog deleteUserDialog = editUserDialog.requestDelete();
    assertIdentityText(
        browserPage,
        deleteUserDialog.root().locator(".admin-user-delete-name"),
        firstName + " " + lastName,
        viewportWidth < 640 ? 2 : 1,
        true);
    assertIdentityText(
        browserPage,
        deleteUserDialog.root().locator(".admin-user-delete-identity .cosmos-panel-description"),
        accountEmailAddress,
        viewportWidth < 640 ? 2 : 1,
        viewportWidth < 640);
    assertTrue(
        (boolean)
            deleteUserDialog
                .root()
                .locator(".admin-user-delete-identity")
                .evaluate("element => element.scrollWidth <= element.clientWidth + 1"));
    deleteUserDialog.cancel();
    editUserDialog.cancel();

    try (BrowserActor accountActor = new BrowserActor(testBrowser)) {
      Page accountBrowserPage = accountActor.browserPage;
      accountBrowserPage.setViewportSize(viewportWidth, viewportWidth == 390 ? 844 : 900);
      accountActor.login(accountEmailAddress, BrowserTestAccounts.USER_PASSWORD);
      new UserMenu(accountBrowserPage).selectTestLanguage();
      accountBrowserPage.navigate(path("account?section=profile"));
      assertThat(accountBrowserPage.locator("#account-email input")).hasValue(accountEmailAddress);
      UserMenu accountUserMenu = new UserMenu(accountBrowserPage);
      accountUserMenu.open();
      assertThat(accountBrowserPage.locator("vaadin-popover.portal-user-menu-popover")).isFocused();
      assertStackedIdentity(
          accountBrowserPage,
          accountBrowserPage.locator(".portal-menu-identity"),
          firstName + " " + lastName,
          accountEmailAddress);
      accountUserMenu.close();

      setMobileSidebarOpened(accountBrowserPage, true);
      assertStackedIdentity(
          accountBrowserPage,
          accountBrowserPage.locator(".account-summary-row"),
          firstName + " " + lastName,
          accountEmailAddress);
      setMobileSidebarOpened(accountBrowserPage, false);
      assertNativeIdentityTooltip(
          accountBrowserPage,
          accountBrowserPage.locator(".tracked-user-button"),
          firstName + " " + lastName + "\n" + accountEmailAddress,
          viewportWidth >= 640);
      assertTrue(
          (boolean)
              accountBrowserPage.evaluate("document.documentElement.scrollWidth <= innerWidth"));
      if (viewportWidth == 1280) {
        assertShorterNameRestoresCompactIdentity(
            accountBrowserPage, firstName, lastName, accountEmailAddress);
      }
      accountUserMenu.signOut();
    }
    // Abbruch hat das Konto weder gelöscht noch die vollständigen Stammdaten gekürzt.
    browserPage.setViewportSize(1280, 900);
    editUserDialog = usersPage.openEdit(accountEmailAddress);
    assertThat(editUserDialog.email()).hasValue(accountEmailAddress);
    assertThat(editUserDialog.firstName()).hasValue(firstName);
    assertThat(editUserDialog.lastName()).hasValue(lastName);
    editUserDialog.cancel();
  }

  private void setMobileSidebarOpened(Page accountBrowserPage, boolean opened) {
    Locator navigationToggleLocator = accountBrowserPage.locator("#account-navigation-toggle");
    if (navigationToggleLocator.isVisible()
        && !Boolean.toString(opened)
            .equals(navigationToggleLocator.getAttribute("aria-expanded"))) {
      navigationToggleLocator.click();
      assertThat(navigationToggleLocator).hasAttribute("aria-expanded", Boolean.toString(opened));
    }
  }

  private void assertStackedIdentity(
      Page accountBrowserPage, Locator identityLayout, String fullName, String emailAddress) {
    assertThat(identityLayout).hasAttribute("data-stacked", "");
    Locator identityLines = identityLayout.locator(".cosmos-profile-identity-line");
    assertThat(identityLines).hasText(new String[] {fullName, emailAddress});
    for (Locator identityLine : identityLines.all()) {
      assertTrue(
          (boolean) identityLine.evaluate("line => line.scrollWidth <= line.clientWidth"),
          "Die vollständige Angabe muss in die verfügbare Breite passen.");
    }
    assertReadableIdentityLine(accountBrowserPage, identityLines.first(), fullName);
    assertReadableIdentityLine(accountBrowserPage, identityLines.last(), emailAddress);
  }

  private void assertShorterNameRestoresCompactIdentity(
      Page accountBrowserPage, String firstName, String lastName, String accountEmailAddress) {
    AccountPage accountPage = new AccountPage(accountBrowserPage);
    accountPage.input("account-first-name").fill("Updated");
    accountPage.input("account-last-name").fill("Profile");
    accountPage.save();
    assertThat(accountBrowserPage.locator(".account-summary-row"))
        .not()
        .hasAttribute("data-stacked", "");
    assertIdentityText(
        accountBrowserPage,
        accountBrowserPage.locator(".account-summary-name"),
        "Updated Profile",
        1,
        false);
    UserMenu accountUserMenu = new UserMenu(accountBrowserPage);
    accountUserMenu.open();
    assertThat(accountBrowserPage.locator(".portal-menu-identity"))
        .not()
        .hasAttribute("data-stacked", "");
    assertIdentityText(
        accountBrowserPage,
        accountBrowserPage.locator(".portal-menu-name"),
        "Updated Profile",
        1,
        false);
    assertReadableIdentityLine(
        accountBrowserPage, accountBrowserPage.locator(".portal-menu-email"), accountEmailAddress);
    accountBrowserPage.locator("vaadin-popover.portal-user-menu-popover").focus();
    accountBrowserPage.keyboard().press("Tab");
    assertThat(accountBrowserPage.locator(".portal-menu-primary")).isFocused();
    assertThat(accountBrowserPage.getByRole(AriaRole.TOOLTIP)).not().isVisible();
    accountUserMenu.close();
    assertNativeIdentityTooltip(
        accountBrowserPage,
        accountBrowserPage.locator(".tracked-user-button"),
        "Updated Profile\n" + accountEmailAddress,
        true);
    accountPage.input("account-first-name").fill(firstName);
    accountPage.input("account-last-name").fill(lastName);
    accountPage.save();
    assertThat(accountBrowserPage.locator(".cosmos-header-identity > span").first())
        .hasText(firstName + " " + lastName);
  }

  private void assertIdentityText(
      Page accountBrowserPage,
      Locator identityTextLocator,
      String fullText,
      int maximumLines,
      boolean keyboardTooltip) {
    assertThat(identityTextLocator).hasText(fullText);
    assertTrue(
        (boolean)
            identityTextLocator.evaluate(
                """
                (element, maximumLines) => {
                  const bounds = element.getBoundingClientRect();
                  const lineHeight = parseFloat(getComputedStyle(element).lineHeight);
                  return bounds.height > 0 && bounds.height <= maximumLines * lineHeight + 1;
                }
                """,
                maximumLines),
        "Benutzerangaben dürfen die vereinbarte Zeilenanzahl nicht überschreiten.");
    if (keyboardTooltip) {
      assertThat(identityTextLocator).hasAttribute("tabindex", "0");
      assertNativeIdentityTooltip(accountBrowserPage, identityTextLocator, fullText, true);
    } else {
      assertReadableIdentityLine(accountBrowserPage, identityTextLocator, fullText);
    }
  }

  private void assertReadableIdentityLine(Page page, Locator line, String fullText) {
    assertThat(line).not().hasAttribute("tabindex", "0");
    line.hover();
    assertThat(page.getByRole(AriaRole.TOOLTIP)).hasText(fullText);
    page.mouse().move(0, 0);
    assertThat(page.getByRole(AriaRole.TOOLTIP)).not().isVisible();
  }

  private void assertNativeIdentityTooltip(
      Page accountBrowserPage, Locator identityTargetLocator, String fullText, boolean checkHover) {
    Locator tooltipTextLocator = accountBrowserPage.getByRole(AriaRole.TOOLTIP);
    if (checkHover) {
      identityTargetLocator.hover();
      assertThat(tooltipTextLocator).isVisible();
      assertThat(tooltipTextLocator).hasText(fullText);
    }
    accountBrowserPage.mouse().move(0, 0);
    identityTargetLocator.press("Tab");
    identityTargetLocator.focus();
    assertThat(tooltipTextLocator).isVisible();
    assertThat(tooltipTextLocator).hasText(fullText);
    identityTargetLocator.press("Tab");
  }
}
