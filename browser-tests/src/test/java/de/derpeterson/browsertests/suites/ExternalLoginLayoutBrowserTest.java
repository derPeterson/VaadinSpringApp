package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static de.derpeterson.app.config.AppRouteConstants.LOGIN_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.REGISTRATION_ROUTE;
import static de.derpeterson.browsertests.BrowserRoutes.path;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.BoundingBox;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.pages.AccountPage;
import de.derpeterson.browsertests.pages.ActionGridChecks;
import de.derpeterson.browsertests.pages.AdminConfigurationPage;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.TwoFactorPage;
import de.derpeterson.browsertests.pages.UiActions;
import de.derpeterson.browsertests.pages.UserMenu;
import io.qameta.allure.Feature;
import java.net.URI;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
@Feature("Externe Anmeldung")
public class ExternalLoginLayoutBrowserTest extends BrowserFixture {
  @Test
  @DisplayName(
      "Kontomenü und Sicherheitsreiter bleiben auf dem Smartphone nach dem Neuladen ausgewählt")
  void accountNavigationSurvivesReload() {
    browserPage.setViewportSize(390, 844);
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    AccountPage account = new AccountPage(browserPage);
    account.open();
    for (String section : List.of("sessions", "profile")) {
      account.section("account-tab-" + section);

      assertThat(browserPage).hasURL(Pattern.compile(".*/account\\?section=" + section + "$"));
      browserPage.reload();

      assertThat(account.host("account-panel-" + section)).isVisible();
    }

    account.section("account-tab-security");
    for (String tab : List.of("providers", "portal")) {
      Locator tabItem = account.host("account-security-tab-" + tab);
      tabItem.click();

      assertThat(browserPage)
          .hasURL(
              Pattern.compile(
                  ".*/account\\?(section=security&tab="
                      + tab
                      + "|tab="
                      + tab
                      + "&section=security)$"));
      browserPage.reload();

      assertThat(tabItem).hasAttribute("selected", "");
      assertThat(account.host("account-security-" + tab)).isVisible();
    }
    browserPage.navigate("/account?tab=providers&section=security");

    assertThat(account.host("account-security-providers")).isVisible();
  }

  @ParameterizedTest
  @CsvSource({"1280", "390"})
  @DisplayName("OIDC-12: Anbieteraktionen und Kontobestätigung bleiben per Tastatur erreichbar")
  void providerActionsAndConfirmationRemainUsable(int width) {
    browserPage.setViewportSize(width, 900);
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    browserPage.navigate("/account?section=security&tab=portal");
    Locator securityTabs = browserPage.locator("#account-security-tabs");

    assertThat(securityTabs.getByRole(AriaRole.TAB)).hasCount(3);
    Locator portalTab = browserPage.locator("#account-security-tab-portal");
    Locator providersTab = browserPage.locator("#account-security-tab-providers");
    Locator lifecycleTabLocator = browserPage.locator("#account-security-tab-lifecycle");

    assertThat(portalTab).hasText(uiTexts.getAccountSecurityPortalAccess());
    assertThat(providersTab).hasText(uiTexts.getProviderSettingsPanelTitle());
    assertThat(lifecycleTabLocator).hasText(uiTexts.getAccountLifecycleTab());
    assertThat(portalTab).hasAttribute("selected", "");
    assertThat(browserPage.locator("#account-security-portal .account-security-hint")).isVisible();
    assertThat(browserPage.locator("#account-password-edit-security")).isVisible();
    if (width <= 600) {
      for (String actionButtonId :
          List.of("account-password-edit-security", "account-email-edit-security")) {
        Locator actionButton = browserPage.locator("#" + actionButtonId);
        ActionGridChecks.assertButtonsFillColumn(
            actionButton.locator("xpath=..").locator(".account-entry-copy"), actionButton);
      }
    }

    portalTab.focus();
    portalTab.press("End");

    assertThat(lifecycleTabLocator).isFocused();
    lifecycleTabLocator.press("ArrowLeft");
    assertThat(providersTab).isFocused();
    providersTab.press("Space");

    assertThat(providersTab).hasAttribute("selected", "");
    assertThat(browserPage.locator("#account-security-portal .account-security-hint")).isHidden();
    assertThat(browserPage.locator("#account-password-edit-security")).isHidden();
    assertThat(browserPage.locator("#external-security-action")).hasCount(0);
    assertThat(browserPage.locator(".external-connection-row vaadin-badge")).hasCount(2);
    for (String provider : List.of("google", "microsoft")) {
      Locator action = browserPage.locator("#external-connect-" + provider);
      assertWithinViewport(action);
      ActionGridChecks.assertLabelFits(action);
    }
    browserPage.locator("#external-connect-google").click();
    Locator dialog = browserPage.locator("#external-identity-dialog");
    assertProviderConfirmationDialog(dialog);

    browserPage.locator("#external-connect-google").click();
    browserPage.locator("#external-proof-help").click();

    assertThat(browserPage.locator("#account-support")).isVisible();
    browserPage.locator("#support-back").click();

    assertThat(browserPage.locator("#account-security-portal")).isVisible();
    assertThat(dialog.locator("vaadin-dialog-overlay")).isHidden();

    browserPage.locator("#account-security-tab-providers").click();
    browserPage.locator("#external-connect-google").click();
    Locator otpInput = browserPage.locator("#external-confirm-factor input");

    assertThat(otpInput).isFocused();
    String code = TwoFactorPage.totp(browserPage, BrowserTestAccounts.ADMIN_EMAIL);
    if (width == 390) {
      browserContext.grantPermissions(List.of("clipboard-read", "clipboard-write"));
      browserPage.evaluate("code => navigator.clipboard.writeText(code)", code);
      browserPage.keyboard().press("ControlOrMeta+V");
    } else {
      otpInput.pressSequentially(code);
    }
    assertThat(browserPage.locator("#fixture-email")).isVisible();
  }

  private void assertProviderConfirmationDialog(Locator dialog) {
    Locator overlay = dialog.locator("vaadin-dialog-overlay > [part~=overlay]");
    assertWithinViewport(overlay);
    Locator appCodeTab = dialog.locator("#external-proof-app-code-tab");
    Locator appCode = dialog.locator("#external-confirm-factor");
    Locator otpInput = appCode.locator("input[slot=input]");

    assertThat(otpInput).isFocused();
    otpInput.pressSequentially("123");
    assertThat(otpInput).hasValue("123");

    Locator recoveryTab = dialog.locator("#external-proof-recovery-code-tab");
    UiActions.complete(browserPage, recoveryTab::click);

    assertThat(dialog.locator("#external-confirm-recovery-code")).isVisible();
    assertThat(appCode).isHidden();
    UiActions.complete(browserPage, appCodeTab::click);

    assertThat(appCode).isVisible();
    assertThat(otpInput).hasValue("");
    assertThat(
            dialog.getByRole(
                AriaRole.BUTTON,
                new Locator.GetByRoleOptions()
                    .setName(uiTexts.getAdminUsersCancel())
                    .setExact(true)))
        .isVisible();
    assertThat(
            dialog.getByRole(
                AriaRole.BUTTON,
                new Locator.GetByRoleOptions()
                    .setName(uiTexts.getExternalConnect("Google"))
                    .setExact(true)))
        .isVisible();
    browserPage.keyboard().press("Escape");

    assertThat(dialog).hasJSProperty("opened", false);
  }

  @ParameterizedTest
  @CsvSource({"1280", "390"})
  @Tag("configuration-field-help")
  @DisplayName("OIDC-10: Native Anbietertabs erhalten ungespeicherte Eingaben")
  void providerTabsKeepIndependentDrafts(int width) {
    browserPage.setViewportSize(width, 1000);
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    browserPage.navigate("/admin?section=configuration&group=external_login");
    Locator section = browserPage.locator("#admin-provider-settings");
    Locator tabs = section.locator("vaadin-tabsheet");
    assertThat(tabs.getByRole(AriaRole.TAB)).hasCount(2);
    assertThat(section.locator(".provider-panel-header h2"))
        .hasText(uiTexts.getProviderSettingsPanelTitle());
    for (String provider : new String[] {"google", "microsoft"}) {
      assertNativeProviderSetup(provider);
    }
    browserPage.locator("#provider-tab-google").click();
    Locator google = browserPage.locator("#provider-google-content");
    Locator microsoft = browserPage.locator("#provider-microsoft-content");

    assertThat(google).isVisible();
    assertThat(microsoft).isHidden();
    Locator clientId = browserPage.locator("#provider-google-client-id input");
    clientId.fill("unsaved-google-example");
    browserPage.locator("#provider-tab-microsoft").click();

    assertThat(google).isHidden();
    assertThat(microsoft).isVisible();
    assertThat(browserPage.locator("#provider-tab-microsoft"))
        .hasAttribute("aria-selected", "true");
    Locator microsoftId = browserPage.locator("#provider-microsoft-client-id input");
    microsoftId.fill("unsaved-microsoft-example");
    browserPage.locator("#provider-tab-google").click();

    assertThat(clientId).hasValue("unsaved-google-example");
    browserPage.locator("#provider-tab-microsoft").click();

    assertThat(microsoftId).hasValue("unsaved-microsoft-example");
    assertTrue(
        (Boolean)
            tabs.locator("vaadin-tabsheet-scroller[part=content]")
                .evaluate(
                    "e => e.scrollHeight <= e.clientHeight + 1 && e.scrollWidth <= e.clientWidth + 1"),
        "Der Tabinhalt wächst ohne eigenen Scrollbereich");
    assertTrue(
        (Boolean) browserPage.evaluate("document.documentElement.scrollWidth <= innerWidth"),
        "Anbietertabs erzeugen keinen horizontalen Seitenüberlauf");

    browserPage.navigate("/admin?section=mail_test");
    Locator smtp = browserPage.locator("a.admin-smtp-link");

    assertThat(smtp).hasText(uiTexts.getAdminConfigGroupSmtp());
    assertWithinViewport(smtp);
    String settingsUrl =
        URI.create(browserPage.url()).resolve(smtp.getAttribute("href")).toString();
    smtp.click();

    assertThat(browserPage).hasURL(settingsUrl);
  }

  private void assertNativeProviderSetup(String provider) {
    Locator badge = browserPage.locator("#provider-" + provider + "-status");

    assertThat(badge).hasAttribute("data-state", "active");
    assertThat(badge).hasText(uiTexts.getProviderSettingsActive());
    browserPage.keyboard().press("Tab");
    badge.focus();

    assertThat(browserPage.getByRole(AriaRole.TOOLTIP))
        .containsText(
            uiTexts.getProviderSettingsActiveHint(
                provider.equals("google") ? "Google" : "Microsoft"));
    browserPage.keyboard().press("Escape");
    browserPage.locator("#provider-tab-" + provider).click();
    Locator assistant = browserPage.locator("#provider-" + provider + "-content");
    Locator consoleLink = assistant.locator("a.provider-console-link");

    assertThat(consoleLink).hasText(uiTexts.getProviderSettingsOpenConsole());
    assertThat(consoleLink).hasAttribute("target", "_blank");
    assertThat(consoleLink).hasAttribute("rel", "noopener noreferrer");
    assertWithinViewport(consoleLink);
    assertWithinViewport(assistant.locator(".provider-copy"));
    assertWithinViewport(assistant.getByRole(AriaRole.SWITCH));
    assertProviderFieldHelp(provider);
  }

  private void assertProviderFieldHelp(String provider) {
    for (String field : new String[] {"client_id", "secret", "enabled"}) {
      Locator info = browserPage.locator("#provider-" + provider + "-" + field + "-info");
      info.click();
      Locator help = browserPage.locator("#provider-field-help");

      assertThat(help.locator("vaadin-dialog-overlay > [part~=overlay]")).isVisible();
      String explanation =
          switch (field) {
            case "client_id" ->
                uiTexts.getProviderSettingsClientIdHelp(provider.equals("microsoft"));
            case "secret" -> uiTexts.getProviderSettingsSecretHelp(provider.equals("microsoft"));
            default -> uiTexts.getProviderSettingsEnableHelp();
          };

      assertThat(help.locator(".admin-help-description")).hasText(explanation);
      String timing =
          switch (field) {
            case "client_id" -> uiTexts.getAdminConfigEffectiveProviderClient();
            case "secret" -> uiTexts.getAdminConfigEffectiveProviderSecret();
            default -> uiTexts.getAdminConfigEffectiveProviderEnabled();
          };
      AdminConfigurationPage.assertEffectiveUse(
          help, uiTexts, timing, uiTexts.getAdminConfigEffectiveProviderExisting());
      help.locator("[slot=footer] vaadin-button").click();
    }
    Locator enabled =
        browserPage.locator("#provider-" + provider + "-enabled").getByRole(AriaRole.SWITCH);
    Locator client = browserPage.locator("#provider-" + provider + "-client-id input");
    String originalClient = client.inputValue();
    enabled.uncheck();
    client.fill(" ");

    assertThat(enabled).isDisabled();
    client.fill(originalClient);

    assertThat(enabled).isEnabled();
    assertThat(browserPage.locator("#provider-" + provider + "-status"))
        .hasAttribute("data-state", "active");
    enabled.check();
    client.fill("");

    assertThat(enabled).isEnabled();
    enabled.uncheck();

    assertThat(enabled).isDisabled();
    client.fill(originalClient);
    enabled.check();
  }

  @ParameterizedTest
  @CsvSource({"login,1280", "login,390", "register,1280", "register,390"})
  @DisplayName("OIDC-09: Anmeldung und Registrierung behalten getrennte responsive Panels")
  void separateSignInPanels(String route, int width) {
    boolean registration = route.equals("register");
    browserPage.setViewportSize(width, 1000);
    browserPage.navigate(path(registration ? REGISTRATION_ROUTE : LOGIN_ROUTE));
    new UserMenu(browserPage).selectTestLanguage();
    Locator local = browserPage.locator(".public-auth-panels > .public-panel");
    Locator external = browserPage.locator(".public-auth-panels > .external-login-panel");

    assertThat(local.locator(".external-login-buttons")).hasCount(0);
    assertThat(external.locator("h2")).hasText(uiTexts.getExternalPanelTitle());
    assertThat(external.locator(".external-login-hint")).hasText(uiTexts.getExternalPanelHint());
    assertThat(external.locator("#external-login-google"))
        .hasText(uiTexts.getExternalContinueGoogle());
    assertThat(external.locator("#external-login-microsoft"))
        .hasText(uiTexts.getExternalContinueMicrosoft());
    assertThat(external.locator(".external-login-alternative")).hasCount(0);
    assertThat(browserPage.locator(".public-auth-panels > .external-login-divider"))
        .hasText(uiTexts.getExternalOr());
    assertThat(local.locator(".public-panel-footer")).isVisible();
    assertPlacement(local, external, width, registration);
    assertProviderButtonsFlow(external, false);
    assertWithinViewport(browserPage.locator(".cosmos-footer"));
    if (registration) {
      assertRegistrationFields(local, width);
    } else if (width == 390) {
      assertRememberSwitch(local);
    } else {
      assertWithinViewport(local.getByRole(AriaRole.SWITCH));
    }
    if (width == 390) {
      assertResponsiveActions(local, registration);
    }
  }

  private void assertRememberSwitch(Locator loginPanelLocator) {
    Locator rememberSwitchLocator = loginPanelLocator.getByRole(AriaRole.SWITCH);

    assertThat(rememberSwitchLocator).hasCount(1);
    assertThat(rememberSwitchLocator).not().isChecked();
    rememberSwitchLocator.check();
    waitForRememberChoiceCookie(true);

    assertThat(rememberSwitchLocator).isChecked();
    browserPage.reload();

    assertThat(rememberSwitchLocator).isChecked();
    rememberSwitchLocator.focus();
    rememberSwitchLocator.press("Space");
    waitForRememberChoiceCookie(false);

    assertThat(rememberSwitchLocator).not().isChecked();
    browserPage.reload();

    assertThat(rememberSwitchLocator).not().isChecked();
  }

  private void waitForRememberChoiceCookie(boolean rememberLoginChoice) {
    // Erst das echte Antwort-Cookie belegt, dass die Wahl einen anschließenden Reload überlebt.
    browserPage.waitForCondition(() ->
        browserContext.cookies().stream()
            .anyMatch(browserCookie ->
                browserCookie.name.equals("login-remember-choice")
                    && browserCookie.value.equals(Boolean.toString(rememberLoginChoice))));
  }

  private void assertRegistrationFields(Locator panel, int width) {
    Locator names = panel.locator("vaadin-text-field, #register-firstname, #register-lastname");

    assertThat(names).hasCount(2);
    assertThat(panel.locator("vaadin-email-field, .vp-field input[type=email]")).hasCount(2);
    assertThat(panel.locator("vaadin-password-field, .vp-field input[type=password]")).hasCount(2);
    BoundingBox first = names.nth(0).boundingBox();
    BoundingBox last = names.nth(1).boundingBox();
    if (width >= 640) {
      assertTrue(Math.abs(first.y - last.y) < 1, "Registrierungsformular behält zwei Feldspalten");
      assertTrue(last.x >= first.x + first.width, "Namensfelder dürfen sich nicht überdecken");
    } else {
      assertTrue(
          last.y >= first.y + first.height, "Registrierungsfelder stehen mobil untereinander");
    }
  }

  private void assertResponsiveActions(Locator panel, boolean registration) {
    Locator footer = panel.locator(".public-panel-footer, .vp-card-foot");
    Locator question = footer.locator(".cosmos-intro > span, .vp-account-switch > span");
    Locator link = footer.locator(".cosmos-intro > a, .vp-account-switch > a");
    Locator submit = footer.locator("vaadin-button, button[data-form-submit]");
    Locator external = panel.locator("..").locator(".external-login-panel");
    for (int width : new int[] {600, 280}) {
      browserPage.setViewportSize(width, 1000);
      assertPlacement(panel, external, width, registration);
      assertProviderButtonsFlow(external, width == 600);
      assertWithinViewport(question);
      assertWithinViewport(link);
      assertWithinViewport(submit);
      BoundingBox label = question.boundingBox();
      BoundingBox register = link.boundingBox();
      BoundingBox button = submit.boundingBox();

      assertTrue(
          register.x >= label.x + label.width || register.y >= label.y + label.height - 1,
          "Formularlink bleibt neben oder unter dem Kontohinweis erreichbar.");
      assertTrue(
          button.x >= register.x + register.width || button.y >= register.y + register.height - 1,
          "Die primäre Aktion und der Formularlink dürfen sich nicht überdecken.");
    }
  }

  private void assertProviderButtonsFlow(Locator external, boolean sideBySide) {
    Locator buttons = external.locator(".external-provider-button");

    assertThat(buttons).hasCount(2);
    BoundingBox google = buttons.nth(0).boundingBox();
    BoundingBox microsoft = buttons.nth(1).boundingBox();

    if (sideBySide) {
      assertTrue(
          microsoft.x >= google.x + google.width && Math.abs(google.y - microsoft.y) < 1,
          "Anbieterbuttons stehen bei ausreichend Platz nebeneinander.");
    } else {
      assertTrue(
          microsoft.y >= google.y + google.height,
          "Bei wenig Platz stehen Anbieterbuttons untereinander.");
    }
    assertWithinViewport(buttons.nth(0));
    assertWithinViewport(buttons.nth(1));
  }

  private void assertPlacement(Locator local, Locator external, int width, boolean registration) {
    assertWithinViewport(local);
    assertWithinViewport(external);
    BoundingBox form = local.boundingBox();
    BoundingBox providers = external.boundingBox();
    Locator divider = local.locator("..").locator(".external-login-divider");
    assertWithinViewport(divider);
    BoundingBox separator = divider.boundingBox();

    if (width >= (registration ? 1200 : 1024)) {
      assertTrue(
          separator.x >= form.x + form.width && separator.x + separator.width <= providers.x,
          "Der Trenner steht zwischen den nebeneinanderliegenden Panels.");
    } else {
      assertTrue(
          separator.y >= form.y + form.height && separator.y + separator.height <= providers.y,
          "Der Trenner steht zwischen den gestapelten Panels.");
    }
    assertTrue(
        (Boolean)
            browserPage.evaluate("() => document.documentElement.scrollWidth <= innerWidth + 1"),
        "Anmeldeoptionen und Formular bleiben ohne horizontalen Überlauf erreichbar.");
  }

  private void assertWithinViewport(Locator control) {
    assertThat(control).isVisible();
    BoundingBox bounds = control.boundingBox();

    assertTrue(
        bounds.x >= -1 && bounds.x + bounds.width <= browserPage.viewportSize().width + 1,
        "Das Element muss horizontal erreichbar sein: " + control);
  }
}
