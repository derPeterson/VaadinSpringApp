package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static de.derpeterson.app.config.AppRouteConstants.ADMIN_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.NOTIFICATIONS_ROUTE;
import static de.derpeterson.browsertests.BrowserRoutes.path;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import de.derpeterson.app.config.AdminConfigGroup;
import de.derpeterson.browsertests.BrowserActor;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.pages.AccountPage;
import de.derpeterson.browsertests.pages.AdminConfigurationPage;
import de.derpeterson.browsertests.pages.AdminNavigation;
import de.derpeterson.browsertests.pages.AdminUsersPage;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.NotificationComposePage;
import de.derpeterson.browsertests.pages.RichEditorInput;
import de.derpeterson.browsertests.pages.UiActions;
import de.derpeterson.browsertests.pages.UserMenu;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
@Feature("Gemeinsame native Karten")
public class NativeCardsBrowserTest extends BrowserFixture {
  @ParameterizedTest
  @ValueSource(ints = {1280, 390})
  @DisplayName(
      "CARD-01: Konto- und Verwaltungskarten bleiben auf Desktop und Smartphone erreichbar")
  @Description(
      "Konto, Sicherheitsreiter, Sitzungen, Postfach und Verwaltungskarten bleiben sichtbar und horizontal erreichbar. Ein neuer Vorgang erscheint in der Navigation und lässt sich per Direktlink bearbeiten.")
  void accountAndAdministrativeCardsKeepTheirArrangement(int viewportWidth) {
    browserPage.setViewportSize(viewportWidth, viewportWidth == 390 ? 844 : 900);
    LoginPage loginPage = new LoginPage(browserPage);
    loginPage.open();
    loginPage.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();

    AccountPage accountPage = new AccountPage(browserPage);
    accountPage.open();
    assertCardFitsViewport("Persönliche Daten", "#account-panel-profile");
    accountPage.section("account-tab-security");
    for (String securityTab : new String[] {"portal", "providers", "lifecycle"}) {
      browserPage.locator("#account-security-tab-" + securityTab).click();
      assertCardFitsViewport("Kontosicherheit: " + securityTab, "#account-panel-security");
    }
    accountPage.section("account-tab-sessions");
    assertCardFitsViewport("Geräte und Sitzungen", "#account-panel-sessions");
    browserPage.navigate(path(NOTIFICATIONS_ROUTE));
    assertCardFitsViewport("Postfach", ".cosmos-notification-inbox-card");

    browserPage.navigate(path(ADMIN_ROUTE));
    new AdminUsersPage(browserPage).open();
    assertCardFitsViewport("Benutzerverwaltung", ".cosmos-admin-users-card");
    AdminConfigurationPage configurationPage = new AdminConfigurationPage(browserPage);
    configurationPage.open(AdminConfigGroup.GENERAL);
    assertCardFitsViewport("Allgemeine Konfiguration", ".cosmos-config-card");
    configurationPage.open(AdminConfigGroup.QUEUE);
    browserPage
        .locator("#admin-queue-tabs")
        .getByRole(
            AriaRole.TAB,
            new Locator.GetByRoleOptions()
                .setName(uiTexts.getAdminQueueCleanupAssistantsTab())
                .setExact(true))
        .click();
    assertCardFitsViewport("Mailqueue-Assistent", "#admin-mail-queue-resolution");
    String ownTicketNumber = createUnreadTicket();
    new NotificationComposePage(browserPage).open();
    assertCardFitsViewport("Mitteilung erstellen", ".cosmos-admin-section .cosmos-card:visible");
    AdminNavigation adminNavigation = new AdminNavigation(browserPage);
    adminNavigation.openDrawer();
    assertThat(browserPage.locator("#admin-nav-support-activity")).isVisible();
    adminNavigation.openSection(uiTexts.getSupportTitle());
    assertCardFitsViewport("Tickets", "#support-panel");

    browserPage.navigate(
        path(ADMIN_ROUTE) + "?section=support&ticket=" + ownTicketNumber.substring(1));
    assertThat(browserPage.locator("#support-ticket-panel .support-ticket-number"))
        .hasText(uiTexts.getSupportTicketNumber(ownTicketNumber));
    UiActions.complete(browserPage, () -> browserPage.locator("#support-claim").click());
    UiActions.complete(browserPage, () -> browserPage.locator("#support-close").click());
  }

  private String createUnreadTicket() {
    String requesterEmailAddress = "card-navigation-" + UUID.randomUUID() + "@example.test";
    new AdminUsersPage(browserPage)
        .createActiveUser(requesterEmailAddress, BrowserTestAccounts.USER_PASSWORD);
    try (BrowserActor requestingActor = new BrowserActor(testBrowser)) {
      requestingActor.login(requesterEmailAddress, BrowserTestAccounts.USER_PASSWORD);
      requestingActor.browserPage.navigate("/recovery-help");
      RichEditorInput.body(requestingActor.browserPage.locator("#support-reply"))
          .fill("Native card navigation with unread ticket activity.");
      UiActions.complete(
          requestingActor.browserPage,
          () -> requestingActor.browserPage.locator("#support-create").click());
      // Die angezeigte Vorgangsnummer besteht aus einer Raute und mindestens einer Ziffer.
      return requestingActor
          .browserPage
          .locator("#support-ticket-grid")
          .getByText(Pattern.compile("^#[0-9]+$"))
          .first()
          .innerText();
    }
  }

  private void assertCardFitsViewport(String viewName, String panelSelector) {
    Locator panelLocator = browserPage.locator(panelSelector).first();
    assertThat(panelLocator).isVisible();
    browserPage.evaluate("() => document.fonts.ready");
    assertTrue(
        (Boolean)
            panelLocator.evaluate(
                "panel => { const r = panel.getBoundingClientRect(); return r.left >= -1 && r.right <= innerWidth + 1; }"),
        "Karten müssen horizontal erreichbar bleiben: " + viewName);
  }
}
