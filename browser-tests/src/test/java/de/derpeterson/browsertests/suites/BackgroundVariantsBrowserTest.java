package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static de.derpeterson.app.config.AppRouteConstants.ACCOUNT_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.ADMIN_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.HOME_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.REGISTRATION_ROUTE;
import static de.derpeterson.browsertests.BrowserRoutes.path;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.ReducedMotion;
import com.microsoft.playwright.options.WaitUntilState;
import de.derpeterson.app.config.AdminConfigGroup;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.pages.AdminConfigurationPage;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.UserMenu;
import io.qameta.allure.Feature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
@Feature("Gemeinsamer Cosmos-Hintergrund")
public class BackgroundVariantsBrowserTest extends BrowserFixture {
  @ParameterizedTest
  @Tag("background-variants")
  @ValueSource(ints = {1280, 390})
  @DisplayName(
      "BACKGROUND-01: Gemeinsamer Hintergrund bleibt hinter allen Rahmen und beachtet reduzierte Bewegung")
  void chosenBackgroundRemainsDecorativeAcrossPublicPortalAndAdministration(int viewportWidth) {
    browserPage.setViewportSize(viewportWidth, viewportWidth == 390 ? 844 : 900);
    LoginPage loginPage = new LoginPage(browserPage);
    loginPage.open();
    assertBackground("Anmeldung");
    assertParallaxRespectsReducedMotion();

    navigate(path(HOME_ROUTE));
    assertBackground("Besucher-Startseite");
    navigate(path(REGISTRATION_ROUTE));
    assertBackground("Registrierung");

    loginPage.open();
    loginPage.signIn(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    navigate(path(ACCOUNT_ROUTE));
    assertBackground("Portal");
    navigate(path(ADMIN_ROUTE));
    new AdminConfigurationPage(browserPage).open(AdminConfigGroup.GENERAL);
    assertBackground("Administration");
  }

  private void navigate(String route) {
    browserPage.navigate(
        route, new Page.NavigateOptions().setWaitUntil(WaitUntilState.DOMCONTENTLOADED));
    assertThat(browserPage.locator(".cosmos-page-frame")).isVisible();
  }

  private void assertBackground(String context) {
    Locator scene = browserPage.locator(".cosmos-sky");
    assertThat(scene).isVisible();
    assertThat(scene).hasAttribute("aria-hidden", "true");
    assertThat(scene).hasCSS("position", "fixed");
    assertThat(scene).hasCSS("pointer-events", "none");
    browserPage.evaluate("() => document.fonts.ready");
    assertTrue(
        (boolean)
            browserPage.evaluate(
                """
                () => {
                  const headings = [...document.querySelectorAll(
                    '.cosmos-section-title, .cosmos-section-description')]
                    .filter(element => element.getBoundingClientRect().height > 0)
                    .map(element => element.getBoundingClientRect());
                  return [...document.querySelectorAll('.cosmos-moon, .cosmos-spark')]
                    .every(element => {
                      const box = element.getBoundingClientRect();
                      return headings.every(heading => box.right <= heading.left
                        || box.left >= heading.right || box.bottom <= heading.top
                        || box.top >= heading.bottom);
                    });
                }
                """),
        context + ": Der Hintergrund darf Überschrift und Beschreibung nicht überdecken.");
    assertTrue(
        (boolean)
            browserPage.evaluate("() => document.documentElement.scrollWidth <= innerWidth + 1"),
        context + ": Die Seite darf nicht horizontal überlaufen.");
  }

  private void assertParallaxRespectsReducedMotion() {
    Locator scene = browserPage.locator(".cosmos-sky");
    String parallaxOffset =
        "element => element.style.getPropertyValue('--cosmos-background-parallax-x')";
    browserPage.emulateMedia(
        new Page.EmulateMediaOptions().setReducedMotion(ReducedMotion.NO_PREFERENCE));
    browserPage.mouse().move(10, 120);
    browserPage.mouse().move(browserPage.viewportSize().width - 10, 180);
    browserPage.waitForCondition(() -> !scene.evaluate(parallaxOffset).toString().isEmpty());

    browserPage.emulateMedia(new Page.EmulateMediaOptions().setReducedMotion(ReducedMotion.REDUCE));
    browserPage.waitForCondition(() -> scene.evaluate(parallaxOffset).toString().isEmpty());
    assertTrue(
        (boolean)
            browserPage.evaluate(
                """
                () => document.querySelector('.cosmos-page-frame')
                  .getAnimations({subtree: true})
                  .every(animation => animation.playState !== 'running')
                """),
        "Bei reduzierter Bewegung dürfen die Animationen der Anmeldeseite nicht laufen.");
    browserPage.emulateMedia(
        new Page.EmulateMediaOptions().setReducedMotion(ReducedMotion.NO_PREFERENCE));
  }
}
