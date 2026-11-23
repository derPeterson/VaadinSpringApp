package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static de.derpeterson.app.config.AppRouteConstants.ADMIN_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.HOME_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.LOGIN_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.NEWS_ROUTE;
import static de.derpeterson.browsertests.BrowserRoutes.path;
import static de.derpeterson.browsertests.BrowserRoutes.urlPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.Cookie;
import de.derpeterson.browsertests.BrowserActor;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.i18n.UiTexts;
import de.derpeterson.browsertests.pages.AdminUsersPage;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.RegistrationPage;
import de.derpeterson.browsertests.pages.TwoFactorPage;
import de.derpeterson.browsertests.pages.UiActions;
import de.derpeterson.browsertests.pages.UserMenu;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.qameta.allure.playwright.AllurePlaywright;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
@Feature("Sprache und Bedienung")
public class PresentationBrowserTest extends BrowserFixture {
  @Tag("fast")
  @Test
  @DisplayName("LANG-01C: Sichtbares Startseitenmenü wechselt in beide Sprachen")
  @Story("Verfügbarer Sprachschalter")
  @Description(
      """
      1. Anonyme Startseite öffnen und ihren DE-/EN-Schalter bedienen.
      2. Erst andere, dann Ausgangssprache wählen; jeweils übersetzten Loginbutton prüfen.
      3. Ausgewählten Sprachbutton und erhaltene Startseitenroute prüfen.
      **Erwartet:** Tatsächlich vorhandener Schalter funktioniert in beiden Richtungen ohne Neuladen.
      Nicht angebotene Schalter auf anonymen Formular-/Tokenseiten bleiben ausdrücklich offen.
      """)
  void homeLanguageMenuChangesBothDirections() {
    UiTexts alternate = languages()[0];
    UserMenu userMenu = new UserMenu(browserPage);
    userMenu.selectLanguage(alternate.language());
    assertAnonymousHomeLanguage(alternate);

    List<Cookie> durableCookies =
        browserContext.cookies().stream()
            .filter(cookie -> cookie.expires != null && cookie.expires > 0)
            .toList();
    try (BrowserContext reopened =
        testBrowser.newContext(
            new Browser.NewContextOptions()
                .setBaseURL(System.getProperty("browser.tests.baseUrl"))
                .setLocale(uiTexts.browserLocale()))) {
      reopened.addCookies(durableCookies);
      Page visitor = reopened.newPage();
      visitor.navigate(path(HOME_ROUTE));

      assertThat(visitor.locator(".public-languages vaadin-button[aria-pressed=true]"))
          .hasAttribute("lang", alternate.language());
    }

    userMenu.selectTestLanguage();
    assertAnonymousHomeLanguage(uiTexts);
  }

  private void assertAnonymousHomeLanguage(UiTexts expected) {
    assertThat(
            browserPage
                .locator(".public-navigation")
                .getByRole(
                    AriaRole.BUTTON,
                    new Locator.GetByRoleOptions()
                        .setName(expected.getBaseLoginButton())
                        .setExact(true)))
        .isVisible();
    assertThat(browserPage).hasURL(urlPattern(HOME_ROUTE));
    assertThat(browserPage.locator(".public-languages vaadin-button[aria-pressed=true]"))
        .hasAttribute("lang", expected.language());
  }

  @Test
  @DisplayName("LANG-02A: Gespeicherte Kontosprache überlebt Logout und frische Anmeldung")
  @Story("Sprachpräferenz speichern")
  @Description(
      """
      1. Eigenes normales Konto als Admin anlegen, abmelden und als Benutzer anmelden.
      2. Andere Sprache ausdrücklich wählen; über den übersetzten Logoutbutton abmelden.
      3. In einer frischen Sitzung die entgegengesetzte Sprache wählen und dasselbe Konto anmelden.
      4. Ohne erneuten Sprachklick gespeicherte Sprache an Logoutbutton/Sprachbutton prüfen.
      **Erwartet:** Kontopräferenz bestimmt nach neuer Anmeldung die Sprache.
      """)
  void preferredLanguageIsLoadedAfterLogin() {
    String email = create();
    new UserMenu(browserPage).signOut();
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(email, BrowserTestAccounts.USER_PASSWORD);

    assertThat(browserPage).hasURL(urlPattern(HOME_ROUTE));
    new UserMenu(browserPage).selectTestLanguage();
    UiTexts chosen = languages()[0];
    new UserMenu(browserPage).selectLanguage(chosen.language());
    new UserMenu(browserPage).open();
    // Vor der Navigation muss die tatsächliche Abmeldung auf dem Server abgeschlossen sein.
    UiActions.complete(
        browserPage,
        () ->
            browserPage
                .getByRole(
                    AriaRole.BUTTON,
                    new Page.GetByRoleOptions()
                        .setName(chosen.getBaseLogoutButton())
                        .setExact(true))
                .click());
    // Normal Home logout invalidates the session but need not change the displayed route.
    browserPage.navigate(path(LOGIN_ROUTE));

    assertThat(browserPage).hasURL(urlPattern(LOGIN_ROUTE));
    try (BrowserContext other =
        testBrowser.newContext(
            new Browser.NewContextOptions()
                .setBaseURL(System.getProperty("browser.tests.baseUrl"))
                .setLocale(uiTexts.browserLocale()))) {
      AllurePlaywright.register(other);
      try (var _ = AllurePlaywright.startTracing(other)) {
        Page visitor = other.newPage();
        visitor.navigate(path(HOME_ROUTE));
        new UserMenu(visitor).selectTestLanguage();
        LoginPage fresh = new LoginPage(visitor);
        fresh.open();
        fresh.signIn(email, BrowserTestAccounts.USER_PASSWORD);

        assertThat(visitor).hasURL(urlPattern(HOME_ROUTE));
        new UserMenu(visitor).open();

        assertThat(
                visitor.getByRole(
                    AriaRole.BUTTON,
                    new Page.GetByRoleOptions()
                        .setName(chosen.getBaseLogoutButton())
                        .setExact(true)))
            .isVisible();
        assertThat(visitor.locator("#portal-language-" + chosen.language()))
            .hasAttribute("aria-pressed", "true");
      }
    }
  }

  @Test
  @DisplayName("UI-01A: Registrierung bleibt bei schmalen Hoch-/Querformaten bedienbar")
  @Story("Schmale Viewports")
  @Description(
      "Registrierung im schmalen Hochformat ausfüllen. Zum Querformat wechseln und absenden. Der bereits eingegebene Geburtstag bleibt übernommen.")
  void narrowRegistrationCanBeUsed() {
    browserPage.setViewportSize(390, 844);
    RegistrationPage form = new RegistrationPage(browserPage);
    form.open();
    String email = "mobile-" + UUID.randomUUID() + "@example.test";
    form.fillValid(email, BrowserTestAccounts.USER_PASSWORD);
    browserPage.setViewportSize(844, 390);
    form.submit();
    form.assertBirthDateCommitted(LocalDate.of(1990, 1, 1));
    form.assertSubmitted(email);
  }

  @Tag("fast")
  @Test
  @DisplayName("UI-01B: Geburtstag über das Kalender-Icon auswählen und wiederfinden")
  @Story("Mobiler Kalender")
  @Description(
      """
      1. Registrierung bei 390×844 öffnen; gültige Angaben außer Geburtstag eingeben.
      2. Klick ins Datumsfeld öffnet keinen Kalender; erst das rechte Icon öffnet ihn.
      3. Im Kalender zum Vortag navigieren und den Tag anklicken; Datum wird ohne Texteingabe übernommen.
      4. Kalender erneut über das Icon öffnen: Datum ist markiert; denselben Tag wählen.
      5. Registrieren klicken; übernommenes Datum und tatsächliche Erfolgsbestätigung prüfen.
      **Erwartet:** Kalenderauswahl und Wiederöffnen funktionieren ohne künstliche Zustandsinjektion.
      """)
  void birthDateCanBePickedWithoutTypingAndIsSelectedAfterReopening() {
    browserPage.setViewportSize(390, 844);
    RegistrationPage form = new RegistrationPage(browserPage);
    form.open();
    String email = "calendar-" + UUID.randomUUID() + "@example.test";
    LocalDate selected = form.fillValidUsingCalendar(email, BrowserTestAccounts.USER_PASSWORD);
    form.submit();
    form.assertBirthDateCommitted(selected);
    form.assertSubmitted(email);
  }

  @Tag("fast")
  @Test
  @DisplayName("UI-02A: Loginfelder sind per Tab und Enter bedienbar")
  @Story("Tastaturbedienung")
  @Description(
      """
      1. Login öffnen und das E-Mail-Feld fokussieren, Testadmin eingeben.
      2. Mit Tab ins Passwortfeld wechseln und dessen tatsächlichen Fokus prüfen.
      3. Passwort eingeben und ausschließlich mit Enter absenden.
      **Erwartet:** Admin-Dashboard erreichbar; kein unbeabsichtigter anderer Ablauf. Kein vollständiges Accessibility- oder Zoomaudit.
      """)
  void loginWithKeyboard() {
    new LoginPage(browserPage).open();
    Locator email =
        browserPage.getByLabel(
            uiTexts.getPublicEmailField(), new Page.GetByLabelOptions().setExact(true));
    Locator password =
        browserPage.getByLabel(
            uiTexts.getLoginPasswordField(), new Page.GetByLabelOptions().setExact(true));
    email.focus();

    assertThat(email).isFocused();
    email.fill(BrowserTestAccounts.ADMIN_EMAIL);
    browserPage.keyboard().press("Tab");

    assertThat(password).isFocused();
    password.fill(BrowserTestAccounts.ADMIN_PASSWORD);
    password.press("Enter");
    browserPage.waitForURL(url -> !URI.create(url).getPath().equals(path(LOGIN_ROUTE)));
    TwoFactorPage.completeIfRequired(
        browserPage, BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);

    assertThat(browserPage).hasURL(urlPattern(ADMIN_ROUTE));
    new UserMenu(browserPage).selectTestLanguage();
    new LoginPage(browserPage).assertAdminSignedIn(BrowserTestAccounts.ADMIN_EMAIL);
  }

  @Test
  @DisplayName("NEWS-01: Portalneuigkeiten und Markdown-Downloads sind auch mobil erreichbar")
  @Story("Aktuelle und frühere Release-Notizen lesen")
  void releaseNotesCanBeOpenedAndDownloadedInTheSelectedLanguage() throws IOException {
    browserPage.navigate(path(NEWS_ROUTE));
    assertThat(browserPage).hasURL(urlPattern(LOGIN_ROUTE));

    LoginPage loginPage = new LoginPage(browserPage);
    loginPage.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    UserMenu userMenu = new UserMenu(browserPage);
    userMenu.selectTestLanguage();
    browserPage.navigate(path(HOME_ROUTE));
    UiActions.complete(
        browserPage, () -> browserPage.locator("#account-nav-news [part=link]").click());
    assertThat(browserPage).hasURL(urlPattern(NEWS_ROUTE));

    browserPage.setViewportSize(320, 760);
    browserPage.navigate(path(HOME_ROUTE));
    UiActions.complete(
        browserPage, () -> browserPage.locator("#account-navigation-toggle").click());
    UiActions.complete(
        browserPage, () -> browserPage.locator("#account-nav-news [part=link]").click());
    assertThat(browserPage).hasURL(urlPattern(NEWS_ROUTE));
    Locator releaseNotes = browserPage.locator("#portal-news-releases");
    assertThat(releaseNotes).hasAttribute("lang", uiTexts.language());
    assertTrue(
        (Boolean)
            browserPage.evaluate("document.documentElement.scrollWidth <= window.innerWidth"));

    Locator latestRelease = releaseNotes.locator(".cosmos-news-release");
    Locator latestDownload =
        latestRelease.getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName(uiTexts.getPortalNewsDownloadMarkdown()));
    String displayedTitle = latestRelease.locator("h2").innerText();
    assertReleaseDownload(latestRelease, latestDownload, displayedTitle, uiTexts.language());

    Locator archiveEntry = releaseNotes.locator("vaadin-details").first();
    Locator archiveDownload =
        archiveEntry.getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName(uiTexts.getPortalNewsDownloadMarkdown()));
    assertThat(archiveDownload).not().isVisible();
    archiveEntry.locator("vaadin-details-summary").press("Enter");
    assertThat(archiveEntry).hasJSProperty("opened", true);
    assertReleaseDownload(
        archiveEntry,
        archiveDownload,
        archiveEntry.locator(".cosmos-news-archive-release-title").innerText(),
        uiTexts.language());

    UiTexts alternate = languages()[0];
    userMenu.selectLanguage(alternate.language());
    assertThat(releaseNotes).hasAttribute("lang", alternate.language());
    String translatedTitle = latestRelease.locator("h2").innerText();
    assertNotEquals(displayedTitle, translatedTitle);
    Locator translatedDownload =
        latestRelease.getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName(alternate.getPortalNewsDownloadMarkdown()));
    assertReleaseDownload(latestRelease, translatedDownload, translatedTitle, alternate.language());
    assertThat(browserPage).hasURL(urlPattern(NEWS_ROUTE));

    assertAnonymousRequestDoesNotDownload(translatedDownload.getAttribute("data-download-url"));
    userMenu.selectTestLanguage();
    browserPage.setViewportSize(1280, 900);
    verifyReleaseAudienceAcrossRoles();
  }

  private void verifyReleaseAudienceAcrossRoles() throws IOException {
    boolean german = uiTexts.language().equals("de");
    String dashboardNote = german ? "Kennzahlen im Admin-Dashboard" : "Admin dashboard figures";
    String operationsNote = german ? "Hinweise zum Betrieb" : "Operational notes";
    String archiveNote = german ? "Empfänger schneller finden" : "Find recipients faster";
    String archiveVersion = "0.2.0";

    assertReleaseAudience(browserPage, "0.2.3", true, dashboardNote);
    String operationsDownloadUrl =
        assertReleaseAudience(browserPage, archiveVersion, true, operationsNote, archiveNote);
    String portalUserEmail = "release-reader-" + UUID.randomUUID() + "@example.test";
    browserPage.navigate(path(ADMIN_ROUTE));
    new AdminUsersPage(browserPage)
        .createActiveUser(portalUserEmail, BrowserTestAccounts.USER_PASSWORD);

    try (BrowserActor administrator = new BrowserActor(testBrowser);
        BrowserActor portalUser = new BrowserActor(testBrowser)) {
      administrator.login(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
      new UserMenu(administrator.browserPage).selectTestLanguage();
      administrator.browserPage.navigate(path(NEWS_ROUTE));
      assertReleaseAudience(administrator.browserPage, "0.2.3", true, dashboardNote);
      assertReleaseAudience(
          administrator.browserPage, archiveVersion, true, operationsNote, archiveNote);

      portalUser.login(portalUserEmail, BrowserTestAccounts.USER_PASSWORD);
      UserMenu portalUserMenu = new UserMenu(portalUser.browserPage);
      portalUserMenu.selectTestLanguage();
      portalUser.browserPage.navigate(path(NEWS_ROUTE));
      assertReleaseAudience(portalUser.browserPage, "0.2.3", false, dashboardNote);
      assertReleaseAudience(
          portalUser.browserPage, archiveVersion, false, operationsNote, archiveNote);

      UiTexts alternateTexts = languages()[0];
      portalUserMenu.selectLanguage(alternateTexts.language());
      assertThat(portalUser.browserPage.locator("#portal-news-releases"))
          .hasAttribute("lang", alternateTexts.language());
      String translatedOperationsNote = german ? "Operational notes" : "Hinweise zum Betrieb";
      assertReleaseAudience(
          portalUser.browserPage, archiveVersion, false, translatedOperationsNote);
      assertSessionCannotDownload(portalUser.browserContext, operationsDownloadUrl);
    }
  }

  private String assertReleaseAudience(
      Page releasePage, String version, boolean administrative, String... restrictedNotes)
      throws IOException {
    Locator releases = releasePage.locator("#portal-news-releases");
    Locator currentRelease = releases.locator(".cosmos-news-release");
    Locator releaseRegion = currentRelease;
    Locator noteRegion = releases.locator(":scope > :not(.cosmos-news-archive-section)");
    if (!currentRelease.locator("vaadin-badge").innerText().endsWith(" " + version)) {
      Locator versionBadge =
          releasePage
              .locator("vaadin-badge")
              .filter(new Locator.FilterOptions().setHasText(version));
      releaseRegion =
          releases
              .locator("vaadin-details")
              .filter(new Locator.FilterOptions().setHas(versionBadge));
      if (!Boolean.TRUE.equals(releaseRegion.evaluate("element => element.opened"))) {
        releaseRegion.locator("vaadin-details-summary").click();
      }
      assertThat(releaseRegion).hasJSProperty("opened", true);
      noteRegion = releaseRegion;
    }

    Locator downloadButton = releaseRegion.locator("vaadin-button[data-download-url]");
    Download download = releasePage.waitForDownload(downloadButton::click);
    assertNull(download.failure());
    String downloadText = Files.readString(download.path());
    assertTrue(downloadText.contains("Version " + version));
    for (String restrictedNote : restrictedNotes) {
      Locator note = noteRegion.getByText(restrictedNote);
      if (administrative) {
        assertThat(note).isVisible();
      } else {
        assertThat(note).hasCount(0);
      }
      assertEquals(administrative, downloadText.contains(restrictedNote));
    }
    assertFalse(downloadText.contains("audience: admin"));
    return downloadButton.getAttribute("data-download-url");
  }

  private void assertReleaseDownload(
      Locator releaseRegion, Locator downloadButton, String displayedTitle, String language)
      throws IOException {
    String versionLabel =
        releaseRegion
            .locator(
                ":is(.cosmos-news-release-metadata, .cosmos-news-archive-summary) vaadin-badge")
            .innerText();
    String version = versionLabel.substring(versionLabel.lastIndexOf(' ') + 1);
    String expectedFileName = "release-notes-%s-%s.md".formatted(version, language);

    Download download = browserPage.waitForDownload(downloadButton::click);

    assertNull(download.failure());
    assertEquals(expectedFileName, download.suggestedFilename());
    List<String> markdownLines = Files.readAllLines(download.path());
    assertEquals("# " + displayedTitle, markdownLines.getFirst());
    assertTrue(markdownLines.get(2).startsWith("Version " + version + " "));
  }

  private void assertAnonymousRequestDoesNotDownload(String downloadUrl) {
    try (BrowserContext anonymous =
        testBrowser.newContext(
            new Browser.NewContextOptions()
                .setBaseURL(System.getProperty("browser.tests.baseUrl")))) {
      assertSessionCannotDownload(anonymous, downloadUrl);
    }
  }

  private void assertSessionCannotDownload(BrowserContext context, String downloadUrl) {
    try (Page downloadPage = context.newPage()) {
      Response response = downloadPage.navigate(downloadUrl);
      assertNull(response.headers().get("content-disposition"));
      assertFalse(response.headers().getOrDefault("content-type", "").startsWith("text/markdown"));
    }
  }

  private UiTexts[] languages() {
    return new UiTexts[] {new UiTexts(uiTexts.language().equals("de") ? "en" : "de"), uiTexts};
  }

  private String create() {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);

    assertThat(browserPage).hasURL(urlPattern(ADMIN_ROUTE));
    new UserMenu(browserPage).selectTestLanguage();
    String email = "language-" + UUID.randomUUID() + "@example.test";
    new AdminUsersPage(browserPage).createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);
    return email;
  }
}
