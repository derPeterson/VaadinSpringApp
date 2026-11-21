package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static de.derpeterson.app.config.AppRouteConstants.ADMIN_ROUTE;
import static de.derpeterson.browsertests.BrowserRoutes.urlPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;

import de.derpeterson.app.config.TokenDurationPolicy;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.TokenConfigurationPage;
import de.derpeterson.browsertests.pages.UserMenu;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
@Feature("Mindestdauer für Tokens")
public class TokenConfigurationBrowserTest extends BrowserFixture {
  @Test
  @DisplayName("CONFIG-03A: Verifikationsgültigkeit verlangt mindestens eine Minute")
  @Description(
      "Speichern knapp unter einer Minute ablehnen. Den unveränderten Wert nach Neuladen prüfen und genau eine Minute speichern.")
  void verificationValidity() {
    assertDurationBoundary(
        uiTexts.getAdminConfigEntryVerificationTokenValidDuration(),
        TokenDurationPolicy.MINIMUM_TOKEN_VALIDITY,
        uiTexts.getAdminConfigEntryVerificationTokenValidDurationTooltip(),
        TokenDurationPolicy.MINIMUM_TOKEN_VALIDITY.minusNanos(1).toString());
  }

  @Test
  @DisplayName("CONFIG-03B: Verifikationstoken-Aufbewahrung verlangt mindestens zwei Minuten")
  @Description(
      "Speichern knapp unter zwei Minuten ablehnen. Den unveränderten Wert nach Neuladen prüfen und genau zwei Minuten speichern.")
  void verificationRetention() {
    assertDurationBoundary(
        uiTexts.getAdminConfigEntryVerificationTokenLiveDuration(),
        TokenDurationPolicy.MINIMUM_TOKEN_RETENTION,
        uiTexts.getAdminConfigEntryVerificationTokenLiveDurationTooltip(),
        TokenDurationPolicy.MINIMUM_TOKEN_RETENTION.minusNanos(1).toString());
  }

  @Test
  @DisplayName("CONFIG-03C: Resetgültigkeit verlangt mindestens eine Minute")
  @Description(
      "Null für die Resetgültigkeit ablehnen. Den unveränderten Wert nach Neuladen prüfen und genau eine Minute speichern.")
  void resetValidity() {
    assertDurationBoundary(
        uiTexts.getAdminConfigEntryPasswordResetTokenValidDuration(),
        TokenDurationPolicy.MINIMUM_TOKEN_VALIDITY,
        uiTexts.getAdminConfigEntryPasswordResetTokenValidDurationTooltip(),
        "PT0S");
  }

  @Test
  @DisplayName("CONFIG-03D: Resettoken-Aufbewahrung verlangt mindestens zwei Minuten")
  @Description(
      "Speichern knapp unter zwei Minuten ablehnen. Den unveränderten Wert nach Neuladen prüfen und genau zwei Minuten speichern.")
  void resetRetention() {
    assertDurationBoundary(
        uiTexts.getAdminConfigEntryPasswordResetTokenLiveDuration(),
        TokenDurationPolicy.MINIMUM_TOKEN_RETENTION,
        uiTexts.getAdminConfigEntryPasswordResetTokenLiveDurationTooltip(),
        TokenDurationPolicy.MINIMUM_TOKEN_RETENTION.minusNanos(1).toString());
  }

  private void assertDurationBoundary(
      String label, Duration minimum, String explanation, String invalidValue) {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);

    assertThat(browserPage).hasURL(urlPattern(ADMIN_ROUTE));
    new UserMenu(browserPage).selectTestLanguage();
    TokenConfigurationPage settings = new TokenConfigurationPage(browserPage);
    settings.open();
    String original = settings.value(label);
    settings.explain(label, minimum.toMinutes(), explanation);
    settings.enter(label, invalidValue);
    settings.reject(label, uiTexts.getAdminConfigValidationDurationMinimum(minimum.toMinutes()));
    settings.reload();

    assertEquals(original, settings.value(label));
    try {
      settings.enter(label, minimum.toMinutes() + "m");
      settings.save();
      settings.reload();

      assertEquals(minimum.toString(), settings.value(label));
    } finally {
      settings.enter(label, original);
      settings.save();
    }
  }
}
