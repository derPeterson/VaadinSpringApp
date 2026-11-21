package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static de.derpeterson.app.config.AppRouteConstants.ADMIN_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.FORGOT_PASSWORD_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.HOME_PAGE_TITLE;
import static de.derpeterson.app.config.AppRouteConstants.HOME_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.LOGIN_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.REGISTRATION_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.RESET_PASSWORD_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.VERIFICATION_ROUTE;
import static de.derpeterson.browsertests.BrowserRoutes.path;
import static de.derpeterson.browsertests.BrowserRoutes.urlPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.BoundingBox;
import de.derpeterson.app.config.AdminConfigGroup;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.mail.MailpitInbox;
import de.derpeterson.browsertests.pages.AdminConfigurationPage;
import de.derpeterson.browsertests.pages.AdminNavigation;
import de.derpeterson.browsertests.pages.AdminUsersPage;
import de.derpeterson.browsertests.pages.ForgotPasswordPage;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.RegistrationPage;
import de.derpeterson.browsertests.pages.ResetPasswordPage;
import de.derpeterson.browsertests.pages.UserMenu;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
@Feature("Gemeinsames Cosmos-Design")
public class CosmosDesignBrowserTest extends BrowserFixture {
  @Tag("fast")
  @ParameterizedTest(name = "{0}: Fünf Kontoansichten bei {1}×{2}")
  @CsvSource({"COSMOS-01A,320,568", "COSMOS-01C,820,1180", "COSMOS-01D,1280,900"})
  @Story("Erreichbare Kontoformulare")
  @Description(
      "Anmeldung, Registrierung, Passwortanfrage und ungültige Bestätigungslinks öffnen. Logo, Formular, Felder und Aktionen bleiben auf Smartphone, Tablet und Desktop horizontal erreichbar.")
  void accountViewsFitTheViewport(String id, int width, int height) {
    browserPage.setViewportSize(width, height);
    for (String route :
        new String[] {
          path(LOGIN_ROUTE),
          path(REGISTRATION_ROUTE),
          path(FORGOT_PASSWORD_ROUTE),
          path(VERIFICATION_ROUTE) + "/" + UUID.randomUUID(),
          path(RESET_PASSWORD_ROUTE) + "/" + UUID.randomUUID()
        }) {
      browserPage.navigate(route);
      assertAccountPanelFitsViewport(browserPage);
    }
  }

  @Test
  @DisplayName("COSMOS-02: Mobile Aktivierung und Passwortänderung über echte Testmails")
  @Story("Bedienbare Bestätigung und Passwortänderung")
  @Description(
      "Ein Konto am Smartphone registrieren, über die Testmail aktivieren, ein neues Passwort setzen und sich damit anmelden. Die Formularfelder und Aktionen bleiben erreichbar.")
  void mobileActivationAndResetRemainUsable() {
    browserPage.setViewportSize(390, 844);
    String email = "cosmos-" + UUID.randomUUID() + "@example.test";
    RegistrationPage registration = new RegistrationPage(browserPage);
    registration.open();
    registration.fillValid(email, BrowserTestAccounts.USER_PASSWORD);
    registration.submit();
    registration.assertSubmitted(email);
    MailpitInbox inbox = new MailpitInbox(browserContext);
    Page activated = inbox.openVerificationLink(inbox.awaitVerificationMail(email));
    activated.setViewportSize(390, 844);
    assertAccountPanelFitsViewport(activated);
    ForgotPasswordPage forgotPasswordPage = new ForgotPasswordPage(activated);
    forgotPasswordPage.open();
    forgotPasswordPage.enterEmail(email);
    forgotPasswordPage.submit();
    forgotPasswordPage.requestedResponse();
    Page resetPage = inbox.openPasswordResetLink(inbox.awaitPasswordResetMail(email));
    resetPage.setViewportSize(390, 844);
    assertAccountPanelFitsViewport(resetPage);
    ResetPasswordPage reset = new ResetPasswordPage(resetPage);
    reset.fillPasswords(BrowserTestAccounts.RESET_PASSWORD, BrowserTestAccounts.RESET_PASSWORD);
    reset.submit();
    reset.assertChanged();

    LoginPage login = new LoginPage(resetPage);
    login.open();
    login.signIn(email, BrowserTestAccounts.RESET_PASSWORD);

    assertThat(resetPage).hasURL(urlPattern(HOME_ROUTE));
  }

  @Test
  @DisplayName(
      "COSMOS-03: Copyright über Admin speichern, neu laden und als sicheren Text anzeigen")
  @Story("Persistente Konfiguration des Fußtexts")
  @Description(
      "Copyrightvorlage speichern und neu laden. Platzhalter werden im Footer und in echten Testmails eingesetzt. Markup erscheint als Text.")
  void copyrightCanBeConfiguredThroughTheUi() {
    AdminConfigurationPage adminConfigurationPage = adminConfig();
    String label = uiTexts.getAdminConfigEntryCopyrightText();
    String original = adminConfigurationPage.value(label);
    String template = "© {year} {serviceName} · <b>Browser-Test</b>";
    try {
      adminConfigurationPage.enter(label, template);
      adminConfigurationPage.save();
      adminConfigurationPage.reload();

      assertEquals(template, adminConfigurationPage.value(label));
      new UserMenu(browserPage).signOut();
      Locator footer = browserPage.locator(".cosmos-footer");

      assertThat(footer).containsText("VaadinSpringApp (Browser-Test) · <b>Browser-Test</b>");
      assertFalse(footer.innerText().contains("{year}"));
      assertThat(footer.locator("b")).hasCount(0);
      String expectedFooter = footer.innerText();
      String email = "copyright-" + UUID.randomUUID() + "@example.test";
      RegistrationPage registration = new RegistrationPage(browserPage);
      registration.open();
      registration.fillValid(email, BrowserTestAccounts.USER_PASSWORD);
      registration.submit();
      registration.assertSubmitted(email);
      MailpitInbox inbox = new MailpitInbox(browserContext, expectedFooter);
      Page activated = inbox.openVerificationLink(inbox.awaitVerificationMail(email));
      ForgotPasswordPage forgotPasswordPage = new ForgotPasswordPage(activated);
      forgotPasswordPage.open();
      forgotPasswordPage.enterEmail(email);
      forgotPasswordPage.submit();
      forgotPasswordPage.requestedResponse();
      inbox.openPasswordResetLink(inbox.awaitPasswordResetMail(email));
    } finally {
      AdminConfigurationPage restore = adminConfig();
      restore.enter(label, original);
      restore.save();
    }
  }

  @Tag("fast")
  @Test
  @DisplayName("COSMOS-04: Anmeldefehler bleibt im schmalen Fenster erreichbar")
  @Description("Bei abgelehnter Anmeldung erscheint eine sichtbare, schließbare Meldung.")
  void loginErrorCanBeDismissedInANarrowWindow() {
    browserPage.setViewportSize(320, 568);
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.ADMIN_EMAIL, "DefinitelyWrong1!");
    login.assertRejected();
    Locator notice = browserPage.locator("vaadin-notification-card:not([closing])");

    assertWithinViewport(notice);
    notice.getByRole(AriaRole.BUTTON).click();

    assertThat(notice).isHidden();
  }

  @Tag("fast")
  @ParameterizedTest(name = "{0}: Home und Admin bei {1}×{2}")
  @CsvSource({"COSMOS-05A,390,844", "COSMOS-05B,820,1180", "COSMOS-05C,1280,900"})
  @Story("App-Kopfzeile und erreichbare Adminnavigation")
  @Description(
      """
      1. Home bei der angegebenen Fenstergröße öffnen: Logo, Avatar, Fußzeile und fehlenden horizontalen Überlauf prüfen.
      2. Avatar-Popup öffnen, seine Erreichbarkeit prüfen und über die normale Anmeldung zum Admin wechseln.
      3. Die echte Navigation öffnen; Dashboard und Allgemein anklicken. Der Drawer darf den Inhalt nur im mobilen Overlaymodus überlagern.
      4. Benutzerverwaltung über die Navigation öffnen, Add User anklicken und die sichtbaren Formularfelder innerhalb der Fensterbreite prüfen.
      **Erwartet:** Hintergrund verdeckt keine Navigation. Topbar, Inhalt, Avatar-Popup und Benutzerformular bleiben erreichbar.
      Die Prüfung beurteilt keine gestalterische Perfektion und ersetzt kein echtes Mobilgerät.
      """)
  void appShellAndNavigationRemainUsable(String id, int width, int height) {
    browserPage.setViewportSize(width, height);
    browserPage.navigate(path(HOME_ROUTE));

    assertThat(browserPage).hasTitle(HOME_PAGE_TITLE);
    assertAppShell();

    assertThat(browserPage.locator(".public-navigation")).isVisible();
    assertThat(browserPage.locator(".public-languages vaadin-button")).hasCount(2);
    assertThat(browserPage.locator(".cosmos-topbar-account-menu")).hasCount(0);
    UserMenu userMenu = new UserMenu(browserPage);
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);

    assertThat(browserPage).hasURL(urlPattern(ADMIN_ROUTE));
    userMenu.selectTestLanguage();
    assertAppShell();
    userMenu.open();
    Locator popup = browserPage.locator("vaadin-popover-overlay[opened] > [part~='overlay']");

    assertThat(popup).isVisible();
    assertWithinViewport(popup);
    userMenu.close();
    openDrawerIfNeeded();
    Locator drawer = browserPage.locator("#admin-sidebar");

    assertThat(drawer).isVisible();
    assertWithinViewport(drawer);
    new AdminNavigation(browserPage).openSection(uiTexts.getAdminNavDashboard());
    closeOverlayDrawerIfNeeded();
    login.assertAdminSignedIn(BrowserTestAccounts.ADMIN_EMAIL);
    if (!browserPage.locator("#account-navigation-toggle").isVisible()) {
      double right =
          ((Number) drawer.evaluate("el => el.getBoundingClientRect().right")).doubleValue();
      double left =
          ((Number)
                  browserPage
                      .locator(".cosmos-admin-sections")
                      .evaluate("el => el.getBoundingClientRect().left"))
              .doubleValue();

      assertTrue(left >= right - 1, "Desktopinhalt muss neben der Navigation beginnen.");
    }
    openDrawerIfNeeded();
    new AdminConfigurationPage(browserPage).open(AdminConfigGroup.GENERAL);
    closeOverlayDrawerIfNeeded();
    assertWithinViewport(browserPage.locator(".cosmos-admin-form-card"));
    assertAppShell();
    openDrawerIfNeeded();
    AdminUsersPage users = new AdminUsersPage(browserPage);
    users.open();
    closeOverlayDrawerIfNeeded();
    users.openCreate();
    Locator dialog =
        browserPage.locator(
            "vaadin-dialog.admin-user-dialog vaadin-dialog-overlay[opened] > [part~='overlay']");

    assertThat(dialog).isVisible();
    assertWithinViewport(dialog);
    for (Locator field :
        browserPage
            .locator(
                "vaadin-dialog.admin-user-dialog vaadin-text-field, vaadin-dialog.admin-user-dialog vaadin-email-field, vaadin-dialog.admin-user-dialog vaadin-date-picker")
            .all()) {
      assertWithinViewport(field);
    }
  }

  @ParameterizedTest(name = "COSMOS-07: Gemeinsamer Seitenrahmen bei {0}px")
  @ValueSource(ints = {1280, 390})
  @Description(
      "Servicekopf bleibt beim Scrollen stehen. Bereichskopf und Seitennavigation scrollen mit dem Inhalt. Feldhilfe und Benutzerfilter bleiben am rechten Inhaltsrand und respektieren den sichtbaren Copyrightfooter.")
  void sharedFrameScrollsContentAndKeepsTheServiceHeader(int width) {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    browserPage.setViewportSize(width, 600);
    new AdminNavigation(browserPage).openGroup(AdminConfigGroup.SMTP);
    if (width == 390) {
      Locator toggle = browserPage.locator("#account-navigation-toggle");
      toggle.click();

      assertThat(toggle).hasAttribute("aria-expanded", "true");
      browserPage.keyboard().press("Escape");

      assertThat(toggle).hasAttribute("aria-expanded", "false");
      assertThat(toggle).isFocused();
    }
    Locator header = browserPage.locator(".cosmos-frame-header");
    Locator heading = browserPage.locator(".admin-reference-page-heading");
    Locator sidebar = browserPage.locator("#admin-sidebar");
    double sidebarTop = width == 1280 ? sidebar.boundingBox().y : 0;
    double headingTop = heading.boundingBox().y;
    browserPage.mouse().wheel(0, 600);
    browserContext.waitForCondition(() -> heading.boundingBox().y < headingTop - 20);

    assertEquals(0, header.boundingBox().y, 1);
    assertTrue(
        heading.boundingBox().y < headingTop - 20,
        "Der Bereichskopf darf nicht in einem eigenen festen Navbarbereich bleiben.");
    if (width == 1280) {
      assertTrue(
          sidebar.boundingBox().y < sidebarTop - 20,
          "Auch die Desktopnavigation muss mit dem Seiteninhalt scrollen.");
    }
    AdminConfigurationPage settings = new AdminConfigurationPage(browserPage);
    settings.info(uiTexts.getAdminConfigEntryMailHost()).click();
    Locator overlay =
        browserPage.locator("#admin-config-help vaadin-dialog-overlay > [part~='overlay']");

    assertThat(overlay).isVisible();
    assertDrawerAtContentEdge(overlay, width);
    BoundingBox bounds = overlay.boundingBox();

    assertTrue(bounds.y >= header.boundingBox().height - 1);
    BoundingBox footer = browserPage.locator(".cosmos-footer").boundingBox();
    if (footer.y < 600 && footer.y + footer.height > 0) {
      assertTrue(
          bounds.y + bounds.height <= footer.y + 1,
          "Die Hilfe darf den sichtbaren Copyrightfooter nicht überdecken.");
    }
    settings.closeHelp();
    AdminUsersPage users = new AdminUsersPage(browserPage);
    users.open();
    users.openFilters();
    Locator filter =
        browserPage.locator("#admin-user-filter-panel vaadin-dialog-overlay > [part~='overlay']");

    assertThat(filter).isVisible();
    assertDrawerAtContentEdge(filter, width);
    if (width == 1280) {
      browserPage.setViewportSize(2560, 600);
      assertDrawerAtContentEdge(filter, 2560);
    }
    browserPage.keyboard().press("Escape");

    assertThat(filter).isHidden();
  }

  private void assertDrawerAtContentEdge(Locator overlay, int width) {
    browserPage.waitForCondition(() -> {
      BoundingBox content = browserPage.locator(".cosmos-admin-sections").boundingBox();
      BoundingBox drawer = overlay.boundingBox();
      double right =
          width >= 1024
              ? content.x + content.width
              : ((Number) browserPage.evaluate("document.body.getBoundingClientRect().right"))
                  .doubleValue();
      return drawer != null && Math.abs(drawer.x + drawer.width - right) < 2;
    });

    assertTrue(overlay.boundingBox().x >= 0, "Die Seitenleiste bleibt im sichtbaren Bereich");
  }

  private void assertAppShell() {
    assertThat(browserPage.locator(".cosmos-app-shell.cosmos-theme")).isVisible();
    if (browserPage.locator(".public-header").isVisible()) {
      assertWithinViewport(browserPage.locator(".public-header"));

      assertThat(browserPage.locator(".public-brand img")).isVisible();
    } else {
      assertThat(browserPage.locator(".cosmos-topbar-logo")).isVisible();
      assertWithinViewport(browserPage.locator(".cosmos-topbar"));
      assertWithinViewport(browserPage.locator(".cosmos-topbar-account-menu"));
    }
    assertWithinViewport(browserPage.locator(".cosmos-app-main"));

    assertTrue(
        (Boolean)
            browserPage.evaluate("() => document.documentElement.scrollWidth <= innerWidth + 1"),
        "AppLayout erzeugt horizontalen Überlauf.");
  }

  private void openDrawerIfNeeded() {
    new AdminNavigation(browserPage).openDrawer();
  }

  private void closeOverlayDrawerIfNeeded() {
    new AdminNavigation(browserPage).closeOverlayDrawer();
  }

  private AdminConfigurationPage adminConfig() {
    browserPage.setViewportSize(1280, 900);
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    AdminConfigurationPage adminConfigurationPage = new AdminConfigurationPage(browserPage);
    adminConfigurationPage.open(AdminConfigGroup.GENERAL);
    return adminConfigurationPage;
  }

  private void assertAccountPanelFitsViewport(Page target) {
    assertThat(target.locator(".public-panel")).isVisible();
    Locator logo = target.locator(".public-brand img");

    assertThat(logo).isVisible();
    target.waitForFunction(
        "image => image.complete && image.naturalWidth > 0", logo.elementHandle());
    assertWithinViewport(logo);

    assertThat(target.locator(".cosmos-footer")).isVisible();
    target.evaluate("() => document.fonts.ready");

    assertTrue(
        (Boolean) target.evaluate("() => document.documentElement.scrollWidth <= innerWidth + 1"));
    for (Locator control :
        target
            .locator(
                ".public-panel, .cosmos-footer, .public-panel vaadin-button, .public-panel vaadin-text-field, .public-panel vaadin-email-field, .public-panel vaadin-password-field, .public-panel vaadin-date-picker, .public-panel vaadin-combo-box")
            .all()) {
      assertWithinViewport(control);
    }
  }

  private void assertWithinViewport(Locator control) {
    assertTrue(
        (Boolean)
            control.evaluate(
                "el => { const r=el.getBoundingClientRect(); return r.left >= -1 && r.right <= innerWidth + 1; }"),
        "Element liegt außerhalb der Fensterbreite: " + control);
  }
}
