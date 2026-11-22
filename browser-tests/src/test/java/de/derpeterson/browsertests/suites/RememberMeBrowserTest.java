package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static de.derpeterson.app.config.AppRouteConstants.HOME_ROUTE;
import static de.derpeterson.browsertests.BrowserRoutes.path;
import static de.derpeterson.browsertests.BrowserRoutes.urlPattern;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import de.derpeterson.browsertests.BrowserActor;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.BrowserTestRunner;
import de.derpeterson.browsertests.PersistentBrowserActor;
import de.derpeterson.browsertests.pages.AdminUsersPage;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.UserMenu;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
@Feature("Remember-me mit echtem Browserneustart")
public class RememberMeBrowserTest extends BrowserFixture {
  @TempDir Path profile;

  @Test
  @DisplayName("AUTH-07A: Ohne Remember-me bleibt nach Prozessneustart keine Anmeldung erhalten")
  @Description(
      """
      1. Eigenes aktives Konto über das Adminformular anlegen.
      2. In eigenem temporären Chromium-Profil anmelden, Remember-me nicht markieren.
      3. Identität prüfen und den gesamten separaten Browserprozess schließen.
      4. Denselben Profilordner mit neuem Browserprozess öffnen: Gastmenü ohne eigene Identität.
      **Erwartet:** Kein dauerhaftes Remember-me-Cookie und keine wiederhergestellte Anmeldung.
      """)
  void ordinarySessionDoesNotSurviveBrowserRestart() {
    String email = createUser();
    try (PersistentBrowserActor actor = new PersistentBrowserActor(playwrightRuntime, profile)) {
      signIn(actor, email, false);

      assertTrue(
          actor.browserContext.cookies().stream()
              .noneMatch(cookie -> cookie.name.equals("remember-me")));
    }
    try (PersistentBrowserActor actor = new PersistentBrowserActor(playwrightRuntime, profile)) {
      assertAnonymous(actor.browserPage, email);
    }
  }

  @Test
  @DisplayName("AUTH-07B: Remember-me überlebt Browserneustart; Logout beendet es dauerhaft")
  @Description(
      """
      1. Eigenes Konto im separaten temporären Chromium-Profil mit Checkbox Remember-me anmelden.
      2. Dauerhaftes Cookie nur auf Namen/Laufzeit prüfen; Prozess vollständig schließen.
      3. Echten neuen Prozess mit demselben Profil öffnen: eigene normale Identität wiederhergestellt.
      4. Über die Oberfläche abmelden, Prozess schließen und nochmals starten: Gast.
      **Erwartet:** Anmelden und Abmelden wirken über echte Neustarts; keine Cookie-/Storage-Injektion.
      """)
  void rememberMeSurvivesRestartUntilLogout() {
    String email = createUser();
    try (PersistentBrowserActor actor = new PersistentBrowserActor(playwrightRuntime, profile)) {
      signIn(actor, email, true);

      assertTrue(
          actor.browserContext.cookies().stream()
              .anyMatch(cookie ->
                  cookie.name.equals("remember-me")
                      && cookie.secure
                      && cookie.httpOnly
                      && cookie.sameSite == com.microsoft.playwright.options.SameSiteAttribute.LAX
                      && cookie.expires > System.currentTimeMillis() / 1000.0),
          "Dauerhaftes Remember-me-Cookie fehlt.");
    }
    try (PersistentBrowserActor actor = new PersistentBrowserActor(playwrightRuntime, profile)) {
      new UserMenu(actor.browserPage).assertUserSignedInWithoutAdminAction(email);
      new UserMenu(actor.browserPage).requestSignOut();
      actor.browserContext.waitForCondition(() ->
          actor.browserContext.cookies().stream()
              .noneMatch(cookie -> cookie.name.equals("remember-me")));
      // A normal user's public Home may remain the logout destination; prove anonymous access
      // instead.
      actor.browserPage.navigate(path(HOME_ROUTE));
      new UserMenu(actor.browserPage).selectTestLanguage();
      assertAnonymous(actor.browserPage, email);
    }
    try (PersistentBrowserActor actor = new PersistentBrowserActor(playwrightRuntime, profile)) {
      assertAnonymous(actor.browserPage, email);
    }
  }

  @Test
  @DisplayName("AUTH-07C/D: Beide Anmeldearten überleben den Anwendungsneustart bis zur Abmeldung")
  @Description(
      "Zwei Konten mit und ohne Remember-me in getrennten Kontexten anmelden. Nach einem gemeinsamen Serverneustart bleiben beide Tabs je Kontext angemeldet. Ein weiterer Neustart erhält die Abmeldung.")
  void serverRestartRestoresBothLoginKinds() throws Exception {
    String ordinaryEmail = createUser();
    String savedEmail = createUserInAdmin();
    try (BrowserActor ordinary = new BrowserActor(testBrowser);
        BrowserActor remembered = new BrowserActor(testBrowser)) {
      Page ordinaryTab = signInInTwoTabs(ordinary, ordinaryEmail, false);
      Page rememberedTab = signInInTwoTabs(remembered, savedEmail, true);
      BrowserTestRunner.restartTestApplication();
      assertRestored(ordinary.browserPage, ordinaryEmail);
      assertRestored(ordinaryTab, ordinaryEmail);
      assertRestored(remembered.browserPage, savedEmail);
      assertRestored(rememberedTab, savedEmail);

      assertTrue(
          remembered.browserContext.cookies().stream()
              .anyMatch(cookie -> cookie.name.equals("remember-me")));
      signOutBeforeRestart(ordinary.browserPage, ordinaryEmail);
      signOutBeforeRestart(remembered.browserPage, savedEmail);
      BrowserTestRunner.restartTestApplication();
      openAnonymousHome(ordinary.browserPage, ordinaryEmail);
      openAnonymousHome(ordinaryTab, ordinaryEmail);
      openAnonymousHome(remembered.browserPage, savedEmail);
      openAnonymousHome(rememberedTab, savedEmail);
    }
  }

  private Page signInInTwoTabs(BrowserActor actor, String email, boolean remember) {
    actor.login(email, BrowserTestAccounts.USER_PASSWORD, remember);
    new UserMenu(actor.browserPage).assertUserSignedInWithoutAdminAction(email);
    Page second = actor.browserContext.newPage();
    second.navigate(path(HOME_ROUTE));
    new UserMenu(second).assertUserSignedInWithoutAdminAction(email);
    return second;
  }

  private void assertRestored(Page page, String email) {
    page.navigate(path(HOME_ROUTE));
    new UserMenu(page).assertUserSignedInWithoutAdminAction(email);
  }

  private void signOutBeforeRestart(Page page, String email) {
    new UserMenu(page).requestSignOut();
    openAnonymousHome(page, email);
  }

  private void openAnonymousHome(Page page, String email) {
    page.navigate(path(HOME_ROUTE));
    new UserMenu(page).selectTestLanguage();
    assertAnonymous(page, email);
  }

  private void signIn(PersistentBrowserActor actor, String email, boolean remember) {
    LoginPage login = new LoginPage(actor.browserPage);
    login.open();
    actor
        .browserPage
        .getByRole(
            AriaRole.SWITCH,
            new Page.GetByRoleOptions()
                .setName(uiTexts.getLoginRememberMeCheckbox())
                .setExact(true))
        .setChecked(remember);
    login.signIn(email, BrowserTestAccounts.USER_PASSWORD);

    assertThat(actor.browserPage).hasURL(urlPattern(HOME_ROUTE));
    new UserMenu(actor.browserPage).selectTestLanguage();
    new UserMenu(actor.browserPage).assertUserSignedInWithoutAdminAction(email);
  }

  private void assertAnonymous(Page browserPage, String email) {
    assertThat(browserPage.locator(".public-header")).isVisible();
    assertThat(browserPage.getByText(email, new Page.GetByTextOptions().setExact(true)))
        .hasCount(0);
    assertThat(
            browserPage
                .locator(".public-navigation")
                .getByRole(
                    AriaRole.BUTTON,
                    new com.microsoft.playwright.Locator.GetByRoleOptions()
                        .setName(uiTexts.getBaseLoginButton())
                        .setExact(true)))
        .isVisible();
    assertThat(
            browserPage.getByRole(
                AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName(uiTexts.getBaseLogoutButton()).setExact(true)))
        .hasCount(0);
  }

  private String createUser() {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    return createUserInAdmin();
  }

  private String createUserInAdmin() {
    String email = "remember-" + UUID.randomUUID() + "@example.test";
    new AdminUsersPage(browserPage).createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);
    return email;
  }
}
