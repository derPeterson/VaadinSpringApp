package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static de.derpeterson.app.config.AppRouteConstants.ADMIN_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.HOME_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.LOGIN_ROUTE;
import static de.derpeterson.browsertests.BrowserRoutes.path;
import static de.derpeterson.browsertests.BrowserRoutes.urlPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.TimeoutError;
import de.derpeterson.browsertests.BrowserActor;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.pages.AdminUserDialog;
import de.derpeterson.browsertests.pages.AdminUsersPage;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.UserMenu;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
@Feature("Bestehende Sitzung nach administrativer Änderung")
public class SessionSecurityBrowserTest extends BrowserFixture {
  @ParameterizedTest(name = "{0}: Altes Adminformular nach {1}, Remember-me={2}")
  @CsvSource({"SESSION-01A,role,false", "SESSION-01D,disable,true", "SESSION-01E,delete,true"})
  @Description(
      """
      1. Eigenes zweites Administratorkonto über die Oberfläche anlegen und separat anmelden.
      2. Dort ein neues Benutzerformular vollständig ausfüllen, noch nicht speichern; Sperre/Löschung auch mit Remember-me.
      3. Als ursprünglicher Admin Rolle entziehen, Konto sperren bzw. löschen.
      4. Rollenentzug: automatische Weiterleitung auf Home bei erhaltenem Login, altes Formular verschwindet. Bei Sperre alten Speichern-Button anklicken: 401. Bei Löschung endet die Sitzung entweder durch Push mit der Loginmaske oder beim alten Callback mit sessionExpired.
      5. Bei Sperre/Löschung geschützte Seite neu aufrufen: Login. Als ursprünglicher Admin nach dem Probe-Konto suchen.
      **Erwartet:** Der alte privilegierte Callback wird verweigert, Probe-Konto fehlt tatsächlich.
      Die Neuanmeldung bleibt auch mit gespeichertem Login ohne HTTP-500-Antwort erreichbar.
      Keine synthetischen RPCs; bereits laufende Aktionen sind kein rückwirkender Widerruf.
      """)
  void oldPrivilegedCallbackIsRejected(String caseId, String change, boolean remember) {
    AdminUsersPage users = admin();
    String account = email("session"), probe = email("blocked-create");
    users.createUser(account, BrowserTestAccounts.USER_PASSWORD, true, true);
    try (BrowserActor browserActor = new BrowserActor(testBrowser)) {
      AtomicInteger serverErrors = new AtomicInteger();
      browserActor.browserPage.onResponse(response -> {
        if (response.status() >= 500
            && response.url().startsWith(System.getProperty("browser.tests.baseUrl"))) {
          serverErrors.incrementAndGet();
        }
      });
      AdminUsersPage other =
          browserActor.loginAdmin(account, BrowserTestAccounts.USER_PASSWORD, remember);
      other.open();
      AdminUserDialog stale = other.openCreate();
      stale.fillNewUser(probe, BrowserTestAccounts.USER_PASSWORD, true, false);
      AdminUserDialog current = users.openEdit(account);
      switch (change) {
        case "role" -> {
          current.setAdministrator(false);
          current.save();
        }
        case "disable" -> {
          current.setEnabled(false);
          current.save();
        }
        case "delete" -> current.requestDelete().confirm();
        default -> throw new IllegalArgumentException(change);
      }
      if (change.equals("role")) {
        // Rollenwechsel erhalten den Login; Push verwirft die alte privilegierte Ansicht.
        assertThat(browserActor.browserPage).hasURL(urlPattern(HOME_ROUTE));
        assertThat(browserActor.browserPage.locator("vaadin-dialog-overlay[opened]")).hasCount(0);
        UserMenu userMenu = new UserMenu(browserActor.browserPage);
        userMenu.assertUserSignedInWithoutAdminAction(account);
        userMenu.close();
        users.open();
        users.search(probe);

        assertThat(users.emailCells(probe)).hasCount(0);
        assertEquals(0, serverErrors.get(), "Der Rechtewechsel darf keinen Serverfehler auslösen.");
        return;
      }
      if (change.equals("delete")) {
        assertDeletedSessionRejected(browserActor.browserPage, stale);
      } else {
        Response deniedResponse =
            browserActor.browserPage.waitForResponse(
                response ->
                    response.url().startsWith(System.getProperty("browser.tests.baseUrl"))
                        && response.status() == 401,
                stale.saveButton()::click);
        assertEquals(401, deniedResponse.status());
      }

      // Nach der Abweisung können alte Push-Anfragen noch auslaufen. Das neue Dokument
      // und die sichtbare Loginmaske belegen die Abwehr, nicht das globale load-Ereignis.
      browserActor.browserPage.navigate(
          path(ADMIN_ROUTE),
          new Page.NavigateOptions()
              .setWaitUntil(com.microsoft.playwright.options.WaitUntilState.DOMCONTENTLOADED));
      new LoginPage(browserActor.browserPage).assertFormVisible();

      assertEquals(0, serverErrors.get(), "Die Neuanmeldung darf keinen Serverfehler auslösen.");
      users.open();
      users.search(probe);

      assertThat(users.emailCells(probe)).hasCount(0);
    }
  }

  private void assertDeletedSessionRejected(Page page, AdminUserDialog stale) {
    if (!urlPattern(LOGIN_ROUTE).matcher(page.url()).matches()) {
      try {
        Response rejectedCallback =
            page.waitForResponse(
                response ->
                    response.url().startsWith(System.getProperty("browser.tests.baseUrl"))
                        && response.request().method().equals("POST")
                        && response.url().contains("v-r=uidl"),
                new Page.WaitForResponseOptions().setTimeout(5_000),
                () -> stale.saveButton().click(new Locator.ClickOptions().setTimeout(5_000)));
        assertEquals(200, rejectedCallback.status());
        assertTrue(
            rejectedCallback.text().contains("\"sessionExpired\":true"),
            "Der alte Callback muss die bereits gelöschte Sitzung erkennen.");
        return;
      } catch (TimeoutError callbackTimeout) {
        // Push kann das Formular zwischen URL-Prüfung und Klick schließen.
        if (!urlPattern(LOGIN_ROUTE).matcher(page.url()).matches()) {
          throw callbackTimeout;
        }
      }
    }
    new LoginPage(page).assertFormVisible();
    assertThat(stale.root()).hasCount(0);
  }

  private AdminUsersPage admin() {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    login.assertAdminSignedIn(BrowserTestAccounts.ADMIN_EMAIL);
    return new AdminUsersPage(browserPage);
  }

  private String email(String purpose) {
    return purpose + "-" + UUID.randomUUID() + "@example.test";
  }
}
