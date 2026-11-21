package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static de.derpeterson.app.config.AppRouteConstants.ACCOUNT_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.ADMIN_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.HOME_ROUTE;
import static de.derpeterson.browsertests.BrowserRoutes.path;
import static de.derpeterson.browsertests.BrowserRoutes.urlPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.assertions.LocatorAssertions.IsCheckedOptions;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.BoundingBox;
import com.microsoft.playwright.options.ForcedColors;
import de.derpeterson.app.config.AdminConfigGroup;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.i18n.UiTexts;
import de.derpeterson.browsertests.pages.ActionGridChecks;
import de.derpeterson.browsertests.pages.AdminConfigurationPage;
import de.derpeterson.browsertests.pages.AdminMailPage;
import de.derpeterson.browsertests.pages.AdminNavigation;
import de.derpeterson.browsertests.pages.AdminUserDialog;
import de.derpeterson.browsertests.pages.AdminUsersPage;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.UiActions;
import de.derpeterson.browsertests.pages.UnsavedChangesPrompt;
import de.derpeterson.browsertests.pages.UserMenu;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
@Feature("Gemeinsame Cosmos-Komponenten")
public class CosmosComponentsBrowserTest extends BrowserFixture {
  @Test
  @Tag("breadcrumbs")
  @DisplayName(
      "COMPONENT-11: Seitenpfade navigieren einheitlich und respektieren Sicherheitssperren")
  void pageBreadcrumbsFollowHierarchyAndKeepSecurityFlowsLocked() {
    browserPage.setViewportSize(390, 900);
    for (String publicRoute : List.of("login", "registration", "forgot-password")) {
      browserPage.navigate(path(publicRoute));
      assertBreadcrumbPath(List.of(uiTexts.getAccountNavigationPortal()), List.of("/home"));
    }

    LoginPage superadminLoginPage = new LoginPage(browserPage);
    superadminLoginPage.open();
    superadminLoginPage.signIn(
        BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    assertPortalAndAdminPagePaths();
    assertConfigurationGroupPaths();
    assertBreadcrumbNavigationProtectsProfileDraft();
    assertSecurityFlowBreadcrumbsStayUnlinked();

    new UserMenu(browserPage).signOut();
    signIn();
    browserPage.navigate(path("admin?section=configuration&group=security"));
    assertBreadcrumbPath(
        List.of(uiTexts.getAdminHeaderTitle(), uiTexts.getAdminConfigTitle()),
        List.of("/admin", "/admin?section=configuration&group=general"));
    breadcrumbLink(1).click();

    assertThat(browserPage)
        .hasURL(Pattern.compile(".*/admin\\?section=configuration&group=general$"));
    assertThat(browserPage.locator(".cosmos-section-title"))
        .hasText(uiTexts.getAdminConfigGroupGeneral() + ".");
  }

  private void assertPortalAndAdminPagePaths() {
    for (String portalRoute :
        List.of("home", "account?section=profile", "account?section=security&tab=portal")) {
      browserPage.navigate(path(portalRoute));
      boolean isAccountPage = portalRoute.startsWith("account");
      assertBreadcrumbPath(
          isAccountPage
              ? List.of(uiTexts.getAccountNavigationPortal(), uiTexts.getAccountSettingsOverview())
              : List.of(uiTexts.getAccountNavigationPortal()),
          isAccountPage ? List.of("/home", "/account?section=profile") : List.of("/home"));
    }

    for (String adminSection : List.of("dashboard", "support")) {
      browserPage.navigate(path("admin?section=" + adminSection));
      assertBreadcrumbPath(List.of(uiTexts.getAdminHeaderTitle()), List.of("/admin"));
    }
  }

  private void assertConfigurationGroupPaths() {
    for (AdminConfigGroup configGroup :
        List.of(AdminConfigGroup.SECURITY, AdminConfigGroup.QUEUE)) {
      browserPage.navigate(
          path("admin?section=configuration&group=" + configGroup.name().toLowerCase(Locale.ROOT)));
      assertBreadcrumbPath(
          List.of(uiTexts.getAdminHeaderTitle(), uiTexts.getAdminConfigTitle()),
          List.of("/admin", "/admin?section=configuration&group=general"));
      assertThat(browserPage.locator(".cosmos-section-title"))
          .hasText(uiTexts.getAdminConfigGroupLabel(configGroup) + ".");
    }

    String otherLanguageTag = uiTexts.language().equals("de") ? "en" : "de";
    UiTexts otherUiTexts = new UiTexts(otherLanguageTag);
    new UserMenu(browserPage).selectLanguage(otherLanguageTag);
    assertBreadcrumbPath(
        List.of(otherUiTexts.getAdminHeaderTitle(), otherUiTexts.getAdminConfigTitle()),
        List.of("/admin", "/admin?section=configuration&group=general"));
    assertThat(browserPage.locator(".cosmos-section-title"))
        .hasText(otherUiTexts.getAdminConfigGroupLabel(AdminConfigGroup.QUEUE) + ".");
    new UserMenu(browserPage).selectTestLanguage();

    assertBreadcrumbOverflowMenu();

    breadcrumbLink(1).focus();
    assertThat(breadcrumbLink(1)).isFocused();
    breadcrumbLink(1).press("Enter");
    assertThat(browserPage.locator(".cosmos-section-title"))
        .hasText(uiTexts.getAdminConfigGroupGeneral() + ".");
  }

  private void assertBreadcrumbOverflowMenu() {
    Locator pageBreadcrumbsLocator = browserPage.locator(".cosmos-breadcrumbs");
    pageBreadcrumbsLocator.evaluate("element => element.style.maxWidth = '160px'");
    assertThat(pageBreadcrumbsLocator).hasAttribute("has-overflow", "");
    Locator overflowButtonLocator = pageBreadcrumbsLocator.locator("[part=overflow-button]");
    assertThat(overflowButtonLocator).hasAttribute("aria-label", uiTexts.getPageBreadcrumbsMore());
    overflowButtonLocator.click();
    assertThat(overflowButtonLocator).hasAttribute("aria-expanded", "true");
    assertThat(pageBreadcrumbsLocator.locator("vaadin-breadcrumbs-item[slot=overlay] a"))
        .hasAttribute("href", "/admin");
    overflowButtonLocator.press("Escape");
    assertThat(overflowButtonLocator).hasAttribute("aria-expanded", "false");
    pageBreadcrumbsLocator.evaluate("element => element.style.removeProperty('max-width')");
    assertThat(pageBreadcrumbsLocator).not().hasAttribute("has-overflow", "");
  }

  private void assertBreadcrumbNavigationProtectsProfileDraft() {
    browserPage.navigate(path("account?section=profile"));
    Locator firstNameInputLocator = browserPage.locator("#account-first-name input");
    String savedFirstName = firstNameInputLocator.inputValue();
    firstNameInputLocator.fill("Breadcrumb draft");
    breadcrumbLink(0).click();
    UnsavedChangesPrompt unsavedChangesPrompt = new UnsavedChangesPrompt(browserPage, uiTexts);
    assertThat(unsavedChangesPrompt.root()).hasAttribute("opened", "");
    unsavedChangesPrompt.keepEditing();
    assertThat(firstNameInputLocator).hasValue("Breadcrumb draft");
    breadcrumbLink(0).click();
    unsavedChangesPrompt.discard();
    assertThat(browserPage).hasURL(Pattern.compile(".*/home$"));

    browserPage.navigate(path("account?section=profile"));
    assertThat(firstNameInputLocator).hasValue(savedFirstName);
    breadcrumbLink(1).click();
    assertThat(browserPage).hasURL(Pattern.compile(".*/account\\?section=profile$"));
  }

  private void assertSecurityFlowBreadcrumbsStayUnlinked() {
    browserPage.navigate(path("two-factor?recover"));
    assertLockedAccountBreadcrumbs(uiTexts);
    String otherLanguageTag = uiTexts.language().equals("de") ? "en" : "de";
    new UserMenu(browserPage).selectLanguage(otherLanguageTag);
    assertLockedAccountBreadcrumbs(new UiTexts(otherLanguageTag));
    new UserMenu(browserPage).selectTestLanguage();
    browserPage.navigate(path("admin"));
    assertLockedAccountBreadcrumbs(uiTexts);
    assertThat(browserPage).hasURL(urlPattern("two-factor"));
    UiActions.complete(browserPage, () -> browserPage.locator("#two-factor-cancel").click());
    assertThat(browserPage).hasURL(Pattern.compile(".*/account\\?section=security&tab=portal$"));
    browserPage.navigate(path("recovery-help"));
    assertLockedAccountBreadcrumbs(uiTexts);
    browserPage.navigate(path("home"));
    assertLockedAccountBreadcrumbs(uiTexts);
    assertThat(browserPage).hasURL(Pattern.compile(".*/recovery-help$"));
    UiActions.complete(browserPage, () -> browserPage.locator("#support-back").click());
    assertThat(browserPage).hasURL(Pattern.compile(".*/account\\?section=security&tab=portal$"));
  }

  private void assertLockedAccountBreadcrumbs(UiTexts expectedUiTexts) {
    Locator breadcrumbItemsLocator =
        browserPage.locator(".cosmos-breadcrumbs > vaadin-breadcrumbs-item");
    assertThat(breadcrumbItemsLocator)
        .hasText(
            new String[] {
              expectedUiTexts.getAccountNavigationPortal(),
              expectedUiTexts.getAccountSettingsOverview(),
              expectedUiTexts.getAccountSettingsSecurityTab()
            });
    assertThat(browserPage.locator(".cosmos-breadcrumbs a")).hasCount(0);
  }

  private void assertBreadcrumbPath(
      List<String> breadcrumbLabels, List<String> breadcrumbLocations) {
    Locator breadcrumbItemsLocator =
        browserPage.locator(".cosmos-breadcrumbs > vaadin-breadcrumbs-item");
    assertThat(breadcrumbItemsLocator).hasText(breadcrumbLabels.toArray(String[]::new));
    for (int itemIndex = 0; itemIndex < breadcrumbLocations.size(); itemIndex++) {
      assertThat(breadcrumbLink(itemIndex))
          .hasAttribute("href", breadcrumbLocations.get(itemIndex));
    }
    assertTrue(
        (Boolean) browserPage.evaluate("() => document.documentElement.scrollWidth <= innerWidth"));
  }

  private Locator breadcrumbLink(int itemIndex) {
    return browserPage
        .locator(".cosmos-breadcrumbs > vaadin-breadcrumbs-item")
        .nth(itemIndex)
        .locator("a");
  }

  @Test
  @Tag("duration-field")
  @Tag("component-follow-up")
  @DisplayName("COMPONENT-10: Zeitfelder lassen sich erhöhen, leeren und neu befüllen")
  void durationFieldsCanBeSteppedAndCleared() {
    browserPage.setViewportSize(390, 844);
    signIn();
    AdminConfigurationPage configurationPage = new AdminConfigurationPage(browserPage);

    configurationPage.open(AdminConfigGroup.SECURITY);
    assertDurationStepAndClear(configurationPage, uiTexts.getAdminConfigEntryRememberMeDuration());

    configurationPage.open(AdminConfigGroup.QUEUE);
    assertDurationStepAndClear(
        configurationPage, uiTexts.getAdminConfigEntryEmailQueueSentLiveDuration());
  }

  private Locator findDurationIncreaseButton(Locator durationFieldLocator) {
    return durationFieldLocator.locator(
        "[part~=increase-button], .cosmos-duration-suffix .cosmos-duration-step");
  }

  private void assertDurationStepAndClear(
      AdminConfigurationPage configurationPage, String fieldLabelText) {
    Locator durationFieldLocator = configurationPage.duration(fieldLabelText);
    Locator amountInputLocator = configurationPage.input(fieldLabelText);
    String originalAmountText = amountInputLocator.inputValue();
    String increasedAmountText =
        new BigDecimal(originalAmountText).add(BigDecimal.ONE).toPlainString();
    findDurationIncreaseButton(durationFieldLocator).click();
    assertThat(amountInputLocator).hasValue(increasedAmountText);

    Locator clearButtonLocator = durationFieldLocator.locator("[part~=clear-button]");
    assertClearedNumberKeepsPlaceholder(amountInputLocator, clearButtonLocator, originalAmountText);
  }

  private void assertClearedNumberKeepsPlaceholder(
      Locator amountInputLocator, Locator clearButtonLocator, String originalAmountText) {
    clearButtonLocator.click();

    assertThat(amountInputLocator).hasValue("");
    assertThat(clearButtonLocator).not().isVisible();
    assertThat(amountInputLocator.and(browserPage.locator("input:placeholder-shown"))).isVisible();

    amountInputLocator.fill(originalAmountText);
    amountInputLocator.press("Tab");
    assertThat(amountInputLocator).hasValue(originalAmountText);
    assertThat(clearButtonLocator).isVisible();
  }

  @Test
  @Tag("component-follow-up")
  @DisplayName("Zeitfelder behalten Zahl, Tastaturbedienung und gültige Einheiten")
  void durationVariantsKeepKeyboardAndValidationContracts() {
    LoginPage loginPage = new LoginPage(browserPage);
    loginPage.open();
    loginPage.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    AdminConfigurationPage configurationPage = new AdminConfigurationPage(browserPage);

    browserPage.setViewportSize(390, 844);
    configurationPage.open(AdminConfigGroup.SECURITY);
    String durationLabel = uiTexts.getAdminConfigEntryRememberMeDuration();
    String originalAmount = configurationPage.input(durationLabel).inputValue();

    assertInvalidDurationCanBeCorrected(configurationPage, durationLabel, originalAmount);
    checkUnitKeyboardSelectionAndRestoreDays(configurationPage, durationLabel);
    checkDurationDraftAcrossLanguagesAndRestore(configurationPage, durationLabel, originalAmount);
    assertPreciseDurationPersistence(configurationPage);
  }

  private void assertInvalidDurationCanBeCorrected(
      AdminConfigurationPage configurationPage,
      String durationLabelText,
      String originalAmountText) {
    Locator amountInputLocator = configurationPage.input(durationLabelText);
    amountInputLocator.fill("0");
    amountInputLocator.press("Tab");
    configurationPage.submit();
    assertThat(browserPage.locator("vaadin-notification-card:not([closing])"))
        .containsText(uiTexts.getAdminConfigDurationInvalid());
    browserPage
        .locator("vaadin-notification-card:not([closing])")
        .getByRole(AriaRole.BUTTON)
        .click();
    assertThat(configurationPage.duration(durationLabelText).locator("vaadin-integer-field"))
        .hasAttribute("invalid", "");
    amountInputLocator.fill(originalAmountText);
    amountInputLocator.press("Tab");
  }

  private void checkUnitKeyboardSelectionAndRestoreDays(
      AdminConfigurationPage configurationPage, String durationLabelText) {
    Locator amountInputLocator = configurationPage.input(durationLabelText);
    String originalAmountText = amountInputLocator.inputValue();
    Locator unitSelectLocator =
        configurationPage.duration(durationLabelText).locator("vaadin-select");
    Locator unitValueButtonLocator = unitSelectLocator.locator("vaadin-select-value-button");
    unitValueButtonLocator.focus();
    unitValueButtonLocator.press("Space");
    Locator firstUnitOptionLocator =
        browserPage.getByRole(
            AriaRole.OPTION,
            new Page.GetByRoleOptions()
                .setName(uiTexts.getAdminConfigDurationUnitSeconds())
                .setExact(true));
    assertThat(firstUnitOptionLocator).isVisible();
    firstUnitOptionLocator.press("Home");
    firstUnitOptionLocator.press("Enter");
    assertThat(amountInputLocator).hasValue(originalAmountText);
    assertThat(unitSelectLocator.locator("vaadin-select-value-button"))
        .hasText(uiTexts.getAdminConfigDurationUnitSeconds());
    unitValueButtonLocator.press("Space");
    browserPage.keyboard().press("Escape");
    assertThat(firstUnitOptionLocator).not().isVisible();
    unitValueButtonLocator.press("Tab");
    assertThat(unitValueButtonLocator).not().isFocused();
    unitSelectLocator.click();
    browserPage
        .getByRole(
            AriaRole.OPTION,
            new Page.GetByRoleOptions()
                .setName(uiTexts.getAdminConfigDurationUnitDays())
                .setExact(true))
        .click();
  }

  private void checkDurationDraftAcrossLanguagesAndRestore(
      AdminConfigurationPage configurationPage,
      String durationLabelText,
      String originalAmountText) {
    Locator amountInputLocator = configurationPage.input(durationLabelText);
    String draftAmountText = Integer.toString(Integer.parseInt(originalAmountText) + 1);
    amountInputLocator.fill(draftAmountText);
    amountInputLocator.press("Tab");
    UiTexts alternateUiTexts = new UiTexts(uiTexts.language().equals("de") ? "en" : "de");
    new UserMenu(browserPage).selectLanguage(alternateUiTexts.language());
    String translatedDurationLabelText = alternateUiTexts.getAdminConfigEntryRememberMeDuration();
    assertThat(
            configurationPage
                .duration(translatedDurationLabelText)
                .locator("vaadin-select-value-button"))
        .hasText(alternateUiTexts.getAdminConfigDurationUnitDays());
    assertThat(configurationPage.input(translatedDurationLabelText)).hasValue(draftAmountText);
    new UserMenu(browserPage).selectTestLanguage();
    assertThat(amountInputLocator).hasValue(draftAmountText);
    amountInputLocator.fill(originalAmountText);
    amountInputLocator.press("Tab");
  }

  private void assertPreciseDurationPersistence(AdminConfigurationPage configurationPage) {
    configurationPage.open(AdminConfigGroup.USER_STATUS);
    String preciseDurationLabelText = uiTexts.getAdminConfigEntryUserAutoAbsentTimeout();
    java.math.BigDecimal originalPreciseDurationSeconds =
        configurationPage.seconds(preciseDurationLabelText);
    configurationPage.enterSeconds(preciseDurationLabelText, new java.math.BigDecimal("120.125"));
    assertEquals(
        0,
        new java.math.BigDecimal("120.125")
            .compareTo(configurationPage.seconds(preciseDurationLabelText)));
    configurationPage.save();
    configurationPage.reload();
    assertEquals(
        0,
        new java.math.BigDecimal("120.125")
            .compareTo(configurationPage.seconds(preciseDurationLabelText)));
    configurationPage.enterSeconds(preciseDurationLabelText, originalPreciseDurationSeconds);
    configurationPage.save();
  }

  @Test
  @Tag("scrollbar-style")
  @Tag("form-details")
  @DisplayName("COMPONENT-06: Native Scrollbereiche bleiben per Maus und Tastatur bedienbar")
  @Description(
      "Chat, Raster, Textbereich und Dialog lassen sich in der schmalen Ansicht scrollen. Bei erzwungenen Systemfarben gilt die Scrollleistendarstellung des Browsers.")
  void globalScrollbarsPreserveNativeScrolling() {
    browserPage.setViewportSize(390, 900);
    signIn();
    browserPage.navigate("/admin?section=support");

    assertThat(browserPage.locator("#support-ticket-categories")).isVisible();
    browserPage.evaluate(
        """
        async () => {
          await Promise.all(['vaadin-scroller', 'vaadin-grid', 'vaadin-grid-column',
            'vaadin-text-area', 'vaadin-dialog'].map(tag => customElements.whenDefined(tag)));
          const fixture = document.createElement('vaadin-vertical-layout');
          fixture.id = 'scrollbar-test';
          fixture.className = 'cosmos-theme cosmos-reference-portal';
          fixture.style.cssText = 'position:fixed;inset:80px 16px 16px;z-index:100;background:#091120;padding:16px;gap:16px;overflow:auto';
          const chat = document.createElement('vaadin-scroller');
          chat.id = 'scrollbar-test-chat';
          chat.className = 'support-message-scroll';
          chat.style.cssText = 'height:130px;min-height:130px;width:100%';
          const thread = document.createElement('vaadin-vertical-layout');
          thread.className = 'support-message-thread';
          for (let index = 0; index < 12; index++) {
            const line = document.createElement('span');
            line.textContent = `Synthetic message ${index + 1}`;
            thread.append(line);
          }
          chat.append(thread);
          const grid = document.createElement('vaadin-grid');
          grid.id = 'scrollbar-test-grid';
          grid.style.cssText = 'height:130px;min-height:130px;width:100%';
          const column = document.createElement('vaadin-grid-column');
          column.header = 'Synthetic rows';
          column.width = '2000px';
          column.flexGrow = 0;
          column.renderer = (root, _column, data) => root.textContent = data.item.label;
          grid.append(column);
          grid.items = Array.from({length:30}, (_, index) => ({label:`Row ${index + 1}`}));
          const field = document.createElement('vaadin-text-area');
          field.id = 'scrollbar-test-field';
          field.label = 'Synthetic text';
          field.style.cssText = 'width:100%;max-height:130px;min-height:130px';
          field.value = Array.from({length:30}, (_, index) => `Line ${index + 1}`).join('\\n');
          fixture.append(chat, grid, field);
          const spacer = document.createElement('div');
          spacer.id = 'scrollbar-test-spacer';
          spacer.style.height = '200vh';
          document.body.append(fixture, spacer);
        }
        """);
    try {
      Locator chat = browserPage.locator("#scrollbar-test-chat");
      Locator grid = browserPage.locator("#scrollbar-test-grid #table");
      Locator field = browserPage.locator("#scrollbar-test-field [part=input-field]");
      for (Locator area : List.of(chat, grid, field)) {
        assertThat(area).isVisible();
        assertWheelScrolling(area);
      }
      grid.evaluate("element => element.scrollLeft = 40");

      assertTrue((Boolean) grid.evaluate("element => element.scrollLeft > 0"));
      chat.evaluate("element => { element.scrollTop = 0; element.focus(); }");
      browserPage.keyboard().press("PageDown");
      browserPage.waitForCondition(
          () -> (Boolean) chat.evaluate("element => element.scrollTop > 0"));

      browserPage.evaluate(
          """
          () => {
            const dialog = document.createElement('vaadin-dialog');
            dialog.id = 'scrollbar-test-dialog';
            dialog.className = 'cosmos-reference-overlay';
            dialog.setAttribute('theme', 'cosmos');
            dialog.height = '180px';
            dialog.width = '280px';
            dialog.renderer = root => {
              const content = document.createElement('vaadin-vertical-layout');
              content.style.minHeight = '2000px';
              content.textContent = 'Synthetic dialog content';
              root.replaceChildren(content);
            };
            document.body.append(dialog);
            dialog.opened = true;
          }
          """);
      Locator content = browserPage.locator("#scrollbar-test-dialog [part=content]").first();
      assertThat(content).isVisible();
      assertWheelScrolling(content);
      browserPage.evaluate("document.querySelector('#scrollbar-test-dialog').remove()");

      browserPage.evaluate("window.scrollTo(0, 50)");

      assertTrue((Boolean) browserPage.evaluate("window.scrollY > 0"));
      browserPage.emulateMedia(new Page.EmulateMediaOptions().setForcedColors(ForcedColors.ACTIVE));

      assertThat(browserPage.locator("#scrollbar-test-chat")).hasCSS("scrollbar-color", "auto");
      assertThat(browserPage.locator("#scrollbar-test-chat")).hasCSS("scrollbar-width", "auto");
    } finally {
      browserPage.emulateMedia(new Page.EmulateMediaOptions().setForcedColors(ForcedColors.NONE));
      browserPage.evaluate(
          "document.querySelectorAll('[id^=scrollbar-test]').forEach(element => element.remove())");
    }
  }

  private void assertWheelScrolling(Locator area) {
    area.evaluate("element => element.scrollTop = 0");
    area.hover();
    browserPage.mouse().wheel(0, 80);
    browserPage.waitForCondition(() -> (Boolean) area.evaluate("element => element.scrollTop > 0"));
  }

  @Test
  @DisplayName("COMPONENT-01: Rollenfilter erhält Auswahl und Anzahl in Anlage und Bearbeitung")
  @Tag("form-details")
  @Description(
      "Beim Anlegen und Bearbeiten am Smartphone bleiben zwei ausgewählte Rollen beim Suchen und Wiederöffnen sichtbar. Abbrechen verwirft die Auswahl.")
  void roleSearchPreservesSelectedRolesInBothDialogs() {
    browserPage.setViewportSize(390, 900);
    LoginPage loginPage = new LoginPage(browserPage);
    loginPage.open();
    loginPage.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();

    AdminUsersPage adminUsersPage = new AdminUsersPage(browserPage);
    String testUserEmail = "role-search-" + UUID.randomUUID() + "@example.test";
    adminUsersPage.createActiveUser(testUserEmail, BrowserTestAccounts.USER_PASSWORD);
    adminUsersPage.open();
    assertRoleSearchPreservesSelection(adminUsersPage.openCreate());
    assertRoleSearchPreservesSelection(adminUsersPage.openEdit(testUserEmail));
  }

  private void assertRoleSearchPreservesSelection(AdminUserDialog adminUserDialog) {
    adminUserDialog.setRole(uiTexts.getRoleUser(), true);
    Locator roleSearchInputLocator = adminUserDialog.root().locator(".admin-user-roles input");
    Locator roleSummaryLocator = adminUserDialog.root().locator(".admin-user-role-summary");

    assertThat(roleSummaryLocator).hasText(uiTexts.getAdminUsersSelectedRoles(1));
    roleSearchInputLocator.fill(uiTexts.getRoleAdmin().substring(0, 4));
    Locator administratorOptionLocator =
        browserPage.getByRole(
            AriaRole.OPTION,
            new Page.GetByRoleOptions().setName(uiTexts.getRoleAdmin()).setExact(true));

    assertThat(administratorOptionLocator).isVisible();
    administratorOptionLocator.click();

    assertThat(roleSummaryLocator).hasText(uiTexts.getAdminUsersSelectedRoles(2));
    roleSearchInputLocator.fill("no-role-matches-this");

    assertThat(browserPage.locator("vaadin-multi-select-combo-box-item:visible")).hasCount(0);
    assertThat(roleSummaryLocator).hasText(uiTexts.getAdminUsersSelectedRoles(2));
    roleSearchInputLocator.fill("");

    assertThat(adminUserDialog.role(uiTexts.getRoleUser())).hasAttribute("aria-selected", "true");
    assertThat(administratorOptionLocator).hasAttribute("aria-selected", "true");
    roleSearchInputLocator.press("Escape");
    roleSearchInputLocator.click();

    Locator userOptionLocator = adminUserDialog.role(uiTexts.getRoleUser());
    assertThat(userOptionLocator).hasAttribute("aria-selected", "true");
    assertThat(administratorOptionLocator).hasAttribute("aria-selected", "true");
    assertThat(roleSummaryLocator).hasText(uiTexts.getAdminUsersSelectedRoles(2));

    adminUserDialog.cancel();
  }

  @Test
  @Tag("form-details")
  @DisplayName("Feste Tage bleiben bei den Aufbewahrungsfeldern sichtbar")
  void fixedDayUnitsRemainReachable() {
    browserPage.setViewportSize(390, 900);
    signIn();
    AdminConfigurationPage configurationPage = new AdminConfigurationPage(browserPage);
    configurationPage.open(AdminConfigGroup.NOTIFICATIONS);
    assertFixedDaySuffixesRemainInsideFields(configurationPage);
  }

  private void assertFixedDaySuffixesRemainInsideFields(AdminConfigurationPage configurationPage) {
    for (String fieldLabel :
        List.of(
            uiTexts.getAdminConfigEntryNotificationInboxRetention(),
            uiTexts.getAdminConfigEntryNotificationHistoryRetention())) {
      Locator dayFieldLocator = configurationPage.duration(fieldLabel);
      Locator unitSuffixLocator =
          dayFieldLocator.locator(
              "vaadin-integer-field > .cosmos-duration-unit-label[slot=suffix]");
      assertThat(unitSuffixLocator).hasText(uiTexts.getAdminConfigDurationUnitDays());
      assertThat(dayFieldLocator.locator("vaadin-select")).hasCount(0);
      BoundingBox inputBounds = dayFieldLocator.locator("[part=input-field]").boundingBox();
      BoundingBox suffixBounds = unitSuffixLocator.boundingBox();
      BoundingBox increaseButtonBounds =
          dayFieldLocator
              .locator("vaadin-integer-field")
              .locator("[part~=increase-button]")
              .boundingBox();
      assertTrue(suffixBounds.x > inputBounds.x);
      assertTrue(suffixBounds.x >= increaseButtonBounds.x + increaseButtonBounds.width);
      assertTrue(suffixBounds.x + suffixBounds.width <= inputBounds.x + inputBounds.width);
    }
  }

  @Test
  @Tag("switch-style")
  @DisplayName("COMPONENT-02: Beschriftung und Schalter bleiben beide bedienbar")
  void configurationSwitchesCanBeOperatedFromBothTargets() {
    signIn();
    AdminConfigurationPage settings = new AdminConfigurationPage(browserPage);
    for (int width : new int[] {1280, 390}) {
      browserPage.setViewportSize(width, 900);
      for (AdminConfigGroup group : List.of(AdminConfigGroup.SECURITY, AdminConfigGroup.SMTP)) {
        settings.open(group);
        Locator row = browserPage.locator(".admin-config-switch .cosmos-config-input-row").first();
        Locator toggle = row.locator("vaadin-switch");
        Locator input = toggle.getByRole(AriaRole.SWITCH);
        Locator label = toggle.locator("[id^=config-label-]");
        Locator track = toggle.locator("[part=switch]");

        assertThat(row.locator(".cosmos-config-info")).isVisible();
        boolean original = input.isChecked();
        label.click();

        assertThat(input).isChecked(new IsCheckedOptions().setChecked(!original));
        // Der native Input liegt über der sichtbaren Schalterfläche und empfängt den Klick.
        BoundingBox trackBounds = track.boundingBox();
        browserPage
            .mouse()
            .click(trackBounds.x + trackBounds.width / 2, trackBounds.y + trackBounds.height / 2);

        assertThat(input).isChecked(new IsCheckedOptions().setChecked(original));
      }
    }
  }

  @Test
  @DisplayName("COMPONENT-03: Mobile Seitennavigation führt zur Konfiguration und zum Profil")
  @Tag("form-details")
  void mobileNavigationOpensConfigurationAndProfile() {
    browserPage.setViewportSize(390, 900);
    signIn();
    AdminNavigation navigation = new AdminNavigation(browserPage);
    navigation.openGroup(AdminConfigGroup.GENERAL);

    assertThat(browserPage.locator(".cosmos-section-title"))
        .hasText(uiTexts.getAdminConfigGroupGeneral() + ".");
    navigation.closeOverlayDrawer();
    browserPage.navigate(path(HOME_ROUTE));

    assertThat(browserPage.locator("#portal-home-account")).isVisible();
    ActionGridChecks.assertActions(browserPage.locator(".portal-home-actions"), 2, true);
    openPortalNavigation();
    UiActions.complete(
        browserPage, () -> browserPage.locator("#account-nav-profile [part=link]").click());

    assertThat(browserPage.locator("#account-panel-profile")).isVisible();
  }

  private void openPortalNavigation() {
    Locator toggle = browserPage.locator("#account-navigation-toggle");

    assertThat(toggle).hasCount(1);
    if (toggle.isVisible() && !"true".equals(toggle.getAttribute("aria-expanded"))) {
      UiActions.complete(browserPage, toggle::click);
    }
    assertThat(browserPage.locator("#account-sidebar")).isVisible();
  }

  @Test
  @DisplayName("COMPONENT-04: Aktions-Tooltips und seitliche Feldhilfe bleiben unterscheidbar")
  @Description(
      "Der Tooltip erscheint bei Hover und Fokus. Die Mail-Feldhilfe bleibt ein eigener, per Escape schließbarer Dialog.")
  void actionTooltipsAndFieldHelpUseDistinctOverlays() {
    browserPage.setViewportSize(1280, 900);
    signIn();
    Locator account =
        browserPage
            .locator(".cosmos-topbar")
            .getByRole(
                AriaRole.BUTTON,
                new Locator.GetByRoleOptions()
                    .setName(uiTexts.getBaseManageAccountButton())
                    .setExact(true));
    Locator tooltip = browserPage.locator("vaadin-tooltip-overlay[opened] [part=overlay]");
    account.hover();
    assertWithinViewport(tooltip);

    browserPage.mouse().move(1, 1);
    account.focus();
    assertWithinViewport(tooltip);
    browserPage.keyboard().press("Escape");
    new AdminMailPage(browserPage).open();
    browserPage
        .getByRole(
            AriaRole.BUTTON,
            new Page.GetByRoleOptions().setName(uiTexts.getAdminMailRecipient()).setExact(true))
        .click();
    Locator fieldHelp = browserPage.locator("#admin-mail-field-help[opened]");

    assertThat(fieldHelp.locator("vaadin-dialog-overlay > [part~=overlay]")).isVisible();
    assertThat(fieldHelp.locator(".admin-help-description"))
        .hasText(uiTexts.getAdminMailRecipientHint());
    assertThat(browserPage.getByRole(AriaRole.TOOLTIP)).hasCount(0);
    browserPage.keyboard().press("Escape");

    assertThat(fieldHelp).hasCount(0);
  }

  @Test
  @DisplayName("COMPONENT-05: Benutzermenü navigiert und bleibt in beiden Breiten erreichbar")
  @Description(
      "Profil, Startseite und Abmeldung sind bedienbar. Ein Sprachwechsel übersetzt den ausgewählten Sprachentwurf. Außenklick und Escape schließen das Menü.")
  void userMenuKeepsItsNavigationAndCanBeDismissed() {
    signIn();
    UserMenu userMenu = new UserMenu(browserPage);
    verifyUserMenuAtRoute(userMenu, ADMIN_ROUTE, 1280);
    verifyUserMenuAtRoute(userMenu, HOME_ROUTE, 390);
    verifyUserMenuFooterNavigation(userMenu);
    signIn();
    browserPage.navigate(path(ACCOUNT_ROUTE));
    assertPreferredLanguageLabels(userMenu);
  }

  private void verifyUserMenuAtRoute(UserMenu userMenu, String route, int width) {
    browserPage.setViewportSize(width, 900);
    browserPage.navigate(path(route));
    Locator profileButton = browserPage.locator("vaadin-button.tracked-user-button");
    profileButton.focus();
    profileButton.press("Enter");
    Locator body = browserPage.locator(".portal-user-menu-body:visible");
    Locator overlay = browserPage.locator("vaadin-popover-overlay[opened] > [part~='overlay']");

    assertWithinViewport(overlay);
    BoundingBox menuBounds = overlay.boundingBox();
    assertTrue(menuBounds.y >= 0 && menuBounds.y + menuBounds.height <= 901);
    assertThat(body.locator(".portal-menu-name")).isVisible();
    assertThat(body.locator(".portal-menu-email")).isVisible();
    assertThat(body.locator(".portal-status-option")).hasCount(4);
    assertThat(body.locator(".portal-status-option[aria-pressed=true]")).hasCount(1);
    assertThat(body.locator(".portal-language-switch vaadin-button")).hasCount(2);
    Locator account =
        body.getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions()
                .setName(uiTexts.getBaseManageAccountButton())
                .setExact(true));
    Locator home =
        body.getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName(uiTexts.getBaseHomeButton()).setExact(true));
    Locator admin =
        body.getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions()
                .setName(uiTexts.getBaseManageApplicationButton())
                .setExact(true));

    assertThat(home).hasCount(route.equals(HOME_ROUTE) ? 0 : 1);
    assertThat(admin).hasCount(route.equals(ADMIN_ROUTE) ? 0 : 1);
    assertThat(body.locator(".portal-menu-logout")).isVisible();
    browserPage.keyboard().press("Escape");

    assertThat(overlay).isHidden();
    userMenu.open();
    browserPage.mouse().click(1, 880);
    assertThat(overlay).isHidden();

    userMenu.open();
    account.click();

    assertThat(browserPage.locator("#account-panel-profile")).isVisible();
    assertThat(overlay).isHidden();
  }

  private void verifyUserMenuFooterNavigation(UserMenu userMenu) {
    Locator footer = browserPage.locator(".portal-menu-footer:visible");
    Locator homeButton =
        footer.getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName(uiTexts.getBaseHomeButton()).setExact(true));
    userMenu.open();
    homeButton.focus();
    homeButton.press("Enter");
    browserPage.waitForURL("**" + path(HOME_ROUTE));

    userMenu.open();
    Locator logoutButton = footer.locator(".portal-menu-logout");
    logoutButton.focus();
    UiActions.complete(browserPage, () -> logoutButton.press("Enter"));
    browserPage.navigate(path(ACCOUNT_ROUTE));
    new LoginPage(browserPage).assertFormVisible();
  }

  private void assertPreferredLanguageLabels(UserMenu userMenu) {
    Locator languageChoice = browserPage.locator("#account-language");
    Locator input = languageChoice.locator("input");
    Locale originalLanguage = Locale.forLanguageTag(uiTexts.language());
    String otherTag = uiTexts.language().equals("de") ? "en" : "de";
    Locale otherLanguage = Locale.forLanguageTag(otherTag);
    languageChoice.click();
    browserPage
        .getByRole(
            AriaRole.OPTION,
            new Page.GetByRoleOptions()
                .setName(otherLanguage.getDisplayLanguage(originalLanguage))
                .setExact(true))
        .click();
    browserPage.locator("#account-first-name input").click();

    userMenu.selectLanguage(otherTag);
    assertThat(input).hasValue(otherLanguage.getDisplayLanguage(otherLanguage));
    languageChoice.click();
    for (Locale option : List.of(Locale.GERMAN, Locale.ENGLISH)) {
      assertThat(
              browserPage.getByRole(
                  AriaRole.OPTION,
                  new Page.GetByRoleOptions()
                      .setName(option.getDisplayLanguage(otherLanguage))
                      .setExact(true)))
          .isVisible();
    }
    input.press("Escape");
    userMenu.selectTestLanguage();

    assertThat(input).hasValue(otherLanguage.getDisplayLanguage(originalLanguage));
  }

  private void assertWithinViewport(Locator control) {
    assertThat(control).isVisible();
    BoundingBox bounds = control.boundingBox();

    assertTrue(
        bounds.x >= -1 && bounds.x + bounds.width <= browserPage.viewportSize().width + 1,
        "Das Element muss horizontal erreichbar sein: " + control);
  }

  private void signIn() {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
  }
}
