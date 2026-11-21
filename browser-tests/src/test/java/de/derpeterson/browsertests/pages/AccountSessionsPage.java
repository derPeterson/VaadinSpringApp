package de.derpeterson.browsertests.pages;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import de.derpeterson.browsertests.i18n.UiTexts;
import io.qameta.allure.Step;

public final class AccountSessionsPage {
  private final Page browserPage;
  private final UiTexts uiTexts = UiTexts.selected();

  public AccountSessionsPage(Page browserPage) {
    this.browserPage = browserPage;
  }

  @Step("Eigene Sitzungsliste im Konto öffnen")
  public void open() {
    new AccountPage(browserPage).open();
    new AccountPage(browserPage).section("account-tab-sessions");

    assertThat(browserPage.locator("#account-panel-sessions")).isVisible();
  }

  public Locator rows(String state) {
    return browserPage.locator("#account-session-entries [data-session-state='" + state + "']");
  }

  @Step("Aktive Anzahl, andere Sitzungen und gespeicherte Zugänge prüfen")
  public void assertCounts(int activeSessionCount, int otherSessionCount, int savedSignInCount) {
    assertThat(browserPage.locator("#account-panel-sessions vaadin-badge.account-session-count"))
        .hasText(uiTexts.getPortalSessionActiveCount(activeSessionCount));
    assertThat(rows("current")).hasCount(1);
    assertThat(browserPage.locator("#account-current-session")).isDisabled();
    assertThat(rows("active")).hasCount(otherSessionCount);
    assertThat(rows("saved")).hasCount(savedSignInCount);
    assertGroups(activeSessionCount, savedSignInCount);
  }

  public void assertGroups(int activeSessionCount, int savedSignInCount) {
    Locator activeGroupLocator = browserPage.locator("#account-session-group-active");
    Locator savedGroupLocator = browserPage.locator("#account-session-group-saved");

    assertThat(activeGroupLocator).hasText(uiTexts.getPortalSessionActiveGroup(activeSessionCount));
    if (savedSignInCount > 0) {
      assertThat(savedGroupLocator).hasText(uiTexts.getPortalSessionSavedGroup(savedSignInCount));
    } else {
      assertThat(savedGroupLocator).hasCount(0);
    }
  }

  public void assertSummaryIsReachable() {
    Locator heading = browserPage.locator(".account-session-heading");
    assertThat(heading.locator(".account-session-summary")).isVisible();
    assertThat(heading.locator(".account-session-count")).isVisible();
    assertThat(heading.locator("#account-sessions-limit")).isVisible();
    assertThat(
            browserPage
                .locator("#account-session-entries vaadin-badge.account-session-state")
                .first())
        .isVisible();

    assertTrue(
        (Boolean)
            browserPage.evaluate("() => document.documentElement.scrollWidth <= innerWidth + 1"),
        "Die Sitzungsübersicht muss horizontal erreichbar sein.");
  }

  public void assertConfirmationDetails() {
    Locator confirmationCardLocator =
        browserPage.locator("#sessions-confirmation .portal-context-card");
    Locator signInMethodLocator =
        confirmationCardLocator.locator(
            ".account-session-sign-in-method .account-session-detail-value");

    assertThat(signInMethodLocator).hasText(uiTexts.getSignInPortalPassword());
    assertThat(
            confirmationCardLocator.locator(
                ".portal-context-detail > .account-session-detail-value"))
        .hasCount(3);
    assertThat(confirmationCardLocator.locator("vaadin-badge.account-session-state"))
        .hasText(uiTexts.getPortalSessionActive());
  }

  @Step("Andere Sitzung gezielt abmelden")
  public void revokeOther(int index) {
    UiActions.complete(
        browserPage, () -> rows("active").nth(index).locator("vaadin-button").click());
    confirmDeviceRevocation();
  }

  @Step("Gespeicherten Zugang widerrufen")
  public void revokeSaved(int index) {
    UiActions.complete(
        browserPage, () -> rows("saved").nth(index).locator("vaadin-button").click());
    confirmDeviceRevocation();
  }

  @Step("Alle anderen Sitzungen abmelden")
  public void revokeOthers() {
    UiActions.complete(browserPage, () -> browserPage.locator("#account-logout-others").click());
    confirmDeviceRevocation();
  }

  public void confirmDeviceRevocation() {
    assertThat(browserPage.locator("#sessions-confirmation[opened] [part~='overlay']")).isVisible();
    UiActions.complete(
        browserPage, () -> browserPage.locator("#sessions-confirmation-submit").click());

    assertThat(browserPage.locator("#sessions-confirmation[opened]")).hasCount(0);
  }

  @Step("Sitzungsliste über Aktualisieren neu laden")
  public void refreshSessionList() {
    UiActions.complete(browserPage, () -> browserPage.locator("#account-sessions-refresh").click());
  }
}
