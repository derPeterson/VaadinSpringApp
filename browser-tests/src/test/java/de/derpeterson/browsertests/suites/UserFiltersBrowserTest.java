package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.BoundingBox;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.i18n.UiTexts;
import de.derpeterson.browsertests.pages.AdminUsersPage;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.UserMenu;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Visible user filters, independently runnable without the edit/delete cases. */
@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
@Feature("Benutzerverwaltung: Filter")
public class UserFiltersBrowserTest extends BrowserFixture {
  private static final String ACTIVITY_BUTTON = "vaadin-button.admin-user-activity-trigger:visible";
  // Das Overlay zeigt den Inhalt aus dem Light DOM des Popovers über einen Slot.
  private static final String OPEN_ACTIVITY_POPOVER =
      "vaadin-popover.admin-user-activity-popover[opened]";
  private static final String ACTIVITY_TIMESTAMP = ".admin-user-activity-timestamp";

  @Test
  @Tag("component-follow-up")
  @DisplayName(
      "USER-05B: Optionale Filter kombinieren sich; direkte Datumeingabe funktioniert ohne Uhrzeit")
  @Description(
      """
      1. Eigenes aktives Benutzerkonto und deaktiviertes Konto mit beiden Rollen anlegen.
      2. Genauen Aktivitätszeitpunkt per Klick öffnen und wieder schließen. Danach im Filterpanel Freigabe wählen und anwenden; Ja/Nein liefern genau das passende Konto.
      3. Offline und Rollenmitgliedschaft kombinieren; Rollenbadge am freien Rand ab-/anwählen. Administrator filtert das Mehrrollen-Konto.
      4. Letzte Aktivität nur mit Datum setzen: Zukunft liefert keinen Treffer, Vergangenheit beide.
      5. Uhrzeit ergänzen und wieder leeren; Datum bleibt wirksam. Alle zurücksetzen leert Suche, Zusatzfilter und aktive Badges.
      **Erwartet:** Alle Bedingungen wirken gemeinsam; keine Uhrzeitpflicht, keine Datenbankvorbereitung.
      """)
  void combineAndClearTypedFilters() {
    browserPage.setViewportSize(390, 844);
    AdminUsersPage users = login();
    String prefix = unique("filters");
    String active = prefix + "-active@example.test", disabled = prefix + "-disabled@example.test";
    users.createUser(active, BrowserTestAccounts.USER_PASSWORD, true);
    users.createUser(disabled, BrowserTestAccounts.USER_PASSWORD, false, true);
    users.search(prefix);

    assertThat(users.emailCells(prefix)).hasCount(2);
    scrollToActivityColumn(users);
    Locator activityButton = users.grid().locator(ACTIVITY_BUTTON).first();
    Locator exactTimestamp = browserPage.locator(OPEN_ACTIVITY_POPOVER).locator(ACTIVITY_TIMESTAMP);
    Locator activityLabel = activityButton.locator("[part~='label']");
    assertThat(activityLabel).isVisible();
    assertTrue(
        (boolean)
            activityLabel.evaluate(
                """
                label => {
                  const button = label.getRootNode().host;
                  return label.scrollWidth <= label.clientWidth
                    && label.getBoundingClientRect().width <= button.clientWidth;
                }
                """),
        "Der relative Zeitwert muss im Button vollständig lesbar sein.");
    activityLabel.click();
    assertThat(exactTimestamp).isVisible();
    activityLabel.click();
    assertThat(exactTimestamp).not().isVisible();
    users.selectFilter(uiTexts.getAdminUsersGridEnabled(), uiTexts.getAdminUsersYes());

    assertThat(users.emailCells(prefix)).hasCount(1);
    assertThat(users.emailCells(prefix)).hasText(active);
    users.selectFilter(uiTexts.getAdminUsersGridEnabled(), uiTexts.getAdminUsersNo());

    assertThat(users.emailCells(prefix)).hasCount(1);
    assertThat(users.emailCells(prefix)).hasText(disabled);
    users.removeFilter(uiTexts.getAdminUsersGridEnabled());
    users.selectFilter(uiTexts.getAdminUsersGridStatus(), uiTexts.getUserStatusOffline());
    users.selectFilter(uiTexts.getAdminUsersFilterRole(), uiTexts.getRoleUser());

    assertThat(users.emailCells(prefix)).hasCount(2);
    users.selectDraftFilter(uiTexts.getAdminUsersFilterRole(), uiTexts.getRoleAdmin());
    Locator adminRole =
        users
            .filterField(uiTexts.getAdminUsersFilterRole())
            .locator("vaadin-checkbox")
            .filter(new Locator.FilterOptions().setHasText(uiTexts.getRoleAdmin()));
    // Auch der freie rechte Rand gehört zur sichtbaren Badge-Klickfläche.
    adminRole.click(
        new Locator.ClickOptions()
            .setPosition(adminRole.boundingBox().width - 6, adminRole.boundingBox().height / 2));

    assertThat(adminRole.getByRole(AriaRole.CHECKBOX)).not().isChecked();
    adminRole.click();

    assertThat(adminRole.getByRole(AriaRole.CHECKBOX)).isChecked();
    users.applyFilters();

    assertThat(users.emailCells(prefix)).hasCount(1);
    assertThat(users.emailCells(prefix)).hasText(disabled);
    users.selectFilter(uiTexts.getAdminUsersFilterRole(), uiTexts.getRoleUser());
    users.activeSince(LocalDate.of(2099, 1, 1));

    assertThat(users.emailCells(prefix)).hasCount(0);
    users.activeSince(LocalDate.of(2000, 1, 1));

    assertThat(users.emailCells(prefix)).hasCount(2);
    users.activityTime(LocalTime.of(14, 30));

    assertThat(users.emailCells(prefix)).hasCount(2);
    users.clearActivityTime();

    assertThat(users.emailCells(prefix)).hasCount(2);
    users.removeFilter(uiTexts.getAdminUsersFilterActiveSince());
    users.clearAllFilters();
    users.search(prefix);

    assertThat(users.emailCells(prefix)).hasCount(2);
  }

  private void scrollToActivityColumn(AdminUsersPage users) {
    // Bei schmalem Viewport liegt die Aktivitätsspalte im horizontalen Grid-Scrollbereich.
    Locator scroller = users.grid().locator("#scroller");
    scroller.hover();
    browserPage.mouse().wheel(1200, 0);
    browserPage.waitForCondition(() ->
        Boolean.TRUE.equals(
            scroller.evaluate(
                "grid => grid.scrollWidth - grid.clientWidth - grid.scrollLeft <= 1")));
  }

  @Test
  @DisplayName("USER-05C: Aktivitätsdatum über Kalender-Icon und optionale Uhrzeit über Dropdown")
  @Description(
      """
      1. Eigenes aktives Konto über das Adminformular anlegen und exakt suchen.
      2. Aktivität per Tooltip und Tastatur-Popover prüfen. Heutiges Datum als lokalisierten Platzhalter prüfen; Feldklick öffnet keinen Kalender.
      3. Über das Icon morgen wählen: Konto verschwindet; Wiederöffnen markiert die Auswahl.
      4. Über den Kalender gestern wählen: Konto erscheint, Uhrzeit bleibt leer.
      5. Aktuellen Uhrzeitplatzhalter und optionalen Zeithinweis prüfen; Feldklick öffnet keine Zeitliste. Uhrzeit über Icon/Dropdown auswählen, zum Tagesende und zurück scrollen, dann leeren; Datum bleibt wirksam.
      6. Alle zurücksetzen leert Suche, Zusatzfilter und aktive Badges; Konto bleibt über Suche erreichbar.
      **Erwartet:** Echte Kalenderauswahl ohne direkte Datumeingabe, optionale Zeit und wirksame Trefferfilterung.
      """)
  void calendarAndOptionalTimeDropdownFilterTheActualAccount() {
    AdminUsersPage users = login();
    String email = unique("calendar-filter") + "@example.test";
    users.createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);
    users.search(email);

    assertThat(users.emailCells(email)).hasCount(1);
    verifyActivityTooltipAndPopover(users);
    users.activityDateUsingCalendar(1);

    assertThat(users.emailCells(email)).hasCount(0);
    users.activityDateUsingCalendar(-1);

    assertThat(users.emailCells(email)).hasCount(1);
    users.activityTimeUsingDropdown(LocalTime.of(14, 30));

    assertThat(users.emailCells(email)).hasCount(1);
    // Beide Scrollrichtungen unabhängig von der tatsächlichen Uhrzeit nachweisen.
    users.activityTimeUsingDropdown(LocalTime.of(23, 45));

    assertThat(users.emailCells(email)).hasCount(1);
    users.activityTimeUsingDropdown(LocalTime.of(14, 30));

    assertThat(users.emailCells(email)).hasCount(1);
    users.clearActivityTime();

    assertThat(users.emailCells(email)).hasCount(1);
    users.clearAllFilters();
    users.search(email);

    assertThat(users.emailCells(email)).hasCount(1);
  }

  private void verifyActivityTooltipAndPopover(AdminUsersPage users) {
    Locator activityButton = users.grid().locator(ACTIVITY_BUTTON);
    Locator activityTooltip = browserPage.getByRole(AriaRole.TOOLTIP);
    Locator activityPopover = browserPage.locator(OPEN_ACTIVITY_POPOVER);
    Locator activityHeading = activityPopover.locator(".admin-user-activity-label");
    Locator exactTimestamp = activityPopover.locator(ACTIVITY_TIMESTAMP);
    activityButton.hover();
    assertThat(activityTooltip).isVisible();
    String fullActivityText = activityTooltip.innerText();

    activityButton.press("Enter");
    assertThat(exactTimestamp).isVisible();
    assertEquals(activityHeading.innerText() + "\n" + exactTimestamp.innerText(), fullActivityText);
    assertThat(activityTooltip).not().isVisible();
    // Das nicht-modale Popover lässt den Fokus am Auslöser. Die Taste schaltet es wieder zu.
    activityButton.press("Enter");
    assertThat(exactTimestamp).not().isVisible();
  }

  @Test
  @DisplayName("INPUT-02: Kompakte Zeit 930/1430 bleibt nach Sprachwechsel verwendbar")
  @Description(
      "Aktivitätsfilter öffnen, Datum setzen, 930 per Tab und 1430 per Enter übernehmen. Sprache im UI wechseln, dieselben Eingaben mit neu lokalisiertem Zeitformat prüfen. Ungültige 2460 zurückweisen.")
  void compactTimeSurvivesLocaleChanges() {
    AdminUsersPage users = login();
    users.open();
    users.activeSince(LocalDate.of(2000, 1, 1));
    for (UiTexts expected :
        new de.derpeterson.browsertests.i18n.UiTexts[] {
          uiTexts,
          new de.derpeterson.browsertests.i18n.UiTexts(
              uiTexts.language().equals("de") ? "en" : "de")
        }) {
      if (!expected.language().equals(uiTexts.language())) {
        browserPage.keyboard().press("Escape");
        if (browserPage.locator("#admin-user-filter-panel[opened]").count() > 0) {
          browserPage
              .getByRole(
                  AriaRole.BUTTON,
                  new Page.GetByRoleOptions().setName(uiTexts.getAdminUsersCancel()).setExact(true))
              .click();

          assertThat(browserPage.locator("#admin-user-filter-panel[opened]")).hasCount(0);
        }
        new UserMenu(browserPage).selectLanguage(expected.language());
        users = new AdminUsersPage(browserPage, expected);
      }
      users.activityTime().fill("930");
      users.activityTime().press("Tab");

      assertThat(users.activityTime()).hasValue(expected.timeInput(LocalTime.of(9, 30)));
      users.activityTime().fill("1430");
      users.activityTime().press("Enter");

      assertThat(users.activityTime()).hasValue(expected.timeInput(LocalTime.of(14, 30)));
    }
    users.activityTime().fill("2460");
    users.activityTime().press("Tab");

    assertThat(browserPage.locator("vaadin-time-picker")).hasAttribute("invalid", "");
  }

  @Tag("fast")
  @Test
  @DisplayName("USER-11A: Suche und Filter sind Entwürfe; Abbrechen verwirft, Anwenden übernimmt")
  @Description(
      "Zwei eigene Konten suchen. Nein und eine andere Suche nur als Entwurf setzen. Escape verwirft beide. Nein anwenden reduziert auf ein Konto. Zurücksetzen wirkt erst nach Anwenden; Abbrechen erhält den aktiven Filter. Mehrere Status innerhalb einer Gruppe wirken als Oder, Status und Rolle zusammen als Und.")
  void draftApplyAndBadgeRemovalKeepTheirDistinctEffects() {
    AdminUsersPage users = login();
    String prefix = unique("drafts");
    String enabled = prefix + "-yes@example.test", disabled = prefix + "-no@example.test";
    users.createUser(enabled, BrowserTestAccounts.USER_PASSWORD, true);
    users.createUser(disabled, BrowserTestAccounts.USER_PASSWORD, false, true);
    users.search(prefix);
    users.selectDraftFilter(uiTexts.getAdminUsersGridEnabled(), uiTexts.getAdminUsersNo());
    users.searchField().fill("no-match-" + prefix);

    assertThat(users.emailCells(prefix)).hasCount(2);
    // Im nativen TextField leert Escape zuerst den Suchtext. Den Dialogabschluss
    // deshalb außerhalb dieses Felds auslösen und die Schließantwort abwarten.
    browserPage
        .getByRole(
            AriaRole.BUTTON,
            new Page.GetByRoleOptions().setName(uiTexts.getAdminUsersApplyFilters()).setExact(true))
        .focus();
    browserPage.keyboard().press("Escape");

    assertThat(browserPage.locator("#admin-user-filter-panel[opened]")).hasCount(0);
    users.openFilters();

    assertThat(users.searchField()).hasValue(prefix);
    assertThat(
            users
                .filterField(uiTexts.getAdminUsersGridEnabled())
                .getByRole(
                    AriaRole.TAB,
                    new Locator.GetByRoleOptions()
                        .setName(uiTexts.getAdminUsersFilterAll())
                        .setExact(true)))
        .hasAttribute("aria-selected", "true");
    users.selectDraftFilter(uiTexts.getAdminUsersGridEnabled(), uiTexts.getAdminUsersNo());
    users.applyFilters();

    assertThat(users.emailCells(prefix)).hasCount(1);
    assertThat(users.emailCells(prefix)).hasText(disabled);
    users.clearAllFilters();

    assertThat(users.emailCells(prefix)).hasCount(1);
    browserPage.keyboard().press("Escape");

    assertThat(browserPage.locator("#admin-user-filter-panel[opened]")).hasCount(0);
    assertThat(users.emailCells(prefix)).hasCount(1);
    users.clearAllFilters();
    users.searchField().fill(prefix);
    users.applyFilters();

    assertThat(users.emailCells(prefix)).hasCount(2);
    users.selectDraftFilter(uiTexts.getAdminUsersGridStatus(), uiTexts.getUserStatusOffline());
    users
        .filterField(uiTexts.getAdminUsersGridStatus())
        .getByText(uiTexts.getUserStatusEmployed(), new Locator.GetByTextOptions().setExact(true))
        .click();

    assertThat(browserPage.locator(".admin-user-active-filter-count"))
        .hasText(uiTexts.getAdminUsersActiveFilterCount(2));
    users.applyFilters();

    assertThat(users.emailCells(prefix)).hasCount(2);
    users.selectFilter(uiTexts.getAdminUsersFilterRole(), uiTexts.getRoleAdmin());
    users.openFilters();
    browserPage.setViewportSize(390, 844);

    assertThat(browserPage.locator(".admin-user-active-filter-count"))
        .hasText(uiTexts.getAdminUsersActiveFilterCount(3));
    browserPage.setViewportSize(1280, 900);
    users.applyFilters();

    assertThat(users.emailCells(prefix)).hasCount(1);
    assertThat(users.emailCells(prefix)).hasText(disabled);
  }

  @Tag("fast")
  @Test
  @DisplayName(
      "USER-11B: Uhrzeit braucht ein Datum; Overlay scrollt zum Platzhalter ohne einen Wert zu übernehmen")
  @Description(
      """
      1. Filterpanel öffnen: Uhrzeit ist ohne Datum deaktiviert.
      2. Gestern als Datum setzen: Uhrzeit wird aktiv und bleibt leer.
      3. Zeitliste über das Icon öffnen. Der aktuelle Viertelstunden-Platzhalter ist erreichbar.
      4. Ohne Auswahl schließen: Uhrzeit bleibt leer. Datum leeren: Uhrzeit wird wieder deaktiviert.
      **Erwartet:** Platzhalter ist keine Auswahl; Scrollposition und Abhängigkeit sind tatsächlich wirksam.
      """)
  void timeRequiresDateAndPlaceholderScrollDoesNotCommitAValue() {
    AdminUsersPage users = login();
    users.open();
    users.openFilters();

    assertThat(users.activityTime()).isDisabled();
    users.activeSince(LocalDate.now(ZoneId.of("Europe/Berlin")).minusDays(1));

    assertThat(users.activityTime()).isEnabled();
    Locator picker = browserPage.locator(".admin-user-activity-filter vaadin-time-picker");
    picker.locator("[part~='toggle-button']").click();
    Locator overlay = browserPage.locator("vaadin-time-picker-overlay[opened]");

    assertThat(overlay).isVisible();
    String placeholder = users.activityTime().getAttribute("placeholder");

    assertThat(
            browserPage.getByRole(
                AriaRole.OPTION, new Page.GetByRoleOptions().setName(placeholder).setExact(true)))
        .isVisible();
    users.activityTime().press("Escape");

    assertThat(overlay).hasCount(0);
    assertThat(users.activityTime()).hasValue("");
    users.activityDate().fill("");
    users.activityDate().press("Tab");

    assertThat(users.activityTime()).isDisabled();
    assertThat(users.activityTime()).hasValue("");
  }

  private AdminUsersPage login() {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    return new AdminUsersPage(browserPage);
  }

  @Test
  @DisplayName("AURA-02: Kalenderjahr und erneut geöffnete Zeitauswahl bleiben erreichbar")
  @Description(
      """
      1. Filterkalender öffnen und abbrechen. Das Datum bleibt ausgewählt.
      2. Am Smartphone einen Tag im Vorjahr wählen.
      3. Beim erneuten Öffnen der Zeitauswahl bleiben gewählte und benachbarte Zeiten erreichbar.
      """)
  @Tag("aura-fields")
  void calendarAndTimePickerKeepTheirCosmosPresentation() {
    browserPage.setViewportSize(390, 844);
    AdminUsersPage usersPage = login();
    usersPage.open();
    LocalDate filterDate = LocalDate.now(ZoneId.of("Europe/Berlin")).minusDays(1);
    usersPage.activeSince(filterDate);
    usersPage.openFilters();
    Locator datePickerLocator =
        browserPage.locator(".admin-user-activity-filter vaadin-date-picker");
    datePickerLocator.locator("[part~=toggle-button]").click();
    Locator selectedDateLocator =
        browserPage.locator("vaadin-month-calendar [part~=date][part~=selected]");
    assertThat(selectedDateLocator).isVisible();
    assertCalendarActionsAndYearNavigation(datePickerLocator, filterDate);

    for (LocalTime selectedTime : new LocalTime[] {LocalTime.of(7, 30), LocalTime.of(7, 37)}) {
      usersPage.activityTime(selectedTime);
      usersPage.openFilters();
      browserPage
          .locator(".admin-user-activity-filter vaadin-time-picker [part~=toggle-button]")
          .click();
      Locator displayedTimeLocator =
          browserPage.getByRole(
              AriaRole.OPTION,
              new Page.GetByRoleOptions()
                  .setName(uiTexts.timeInput(LocalTime.of(7, 30)))
                  .setExact(true));
      assertThat(displayedTimeLocator).isVisible();
      BoundingBox rowBounds = displayedTimeLocator.boundingBox();
      BoundingBox scrollerBounds =
          browserPage.locator("vaadin-time-picker-scroller:visible").boundingBox();
      assertTrue(
          rowBounds.y >= scrollerBounds.y - 1
              && rowBounds.y + rowBounds.height <= scrollerBounds.y + scrollerBounds.height + 1);
      if (selectedTime.equals(LocalTime.of(7, 30))) {
        assertThat(displayedTimeLocator).hasAttribute("aria-selected", "true");
      }
      browserPage.keyboard().press("Escape");
      assertThat(usersPage.activityTime()).hasValue(uiTexts.timeInput(selectedTime));
    }
  }

  private void assertCalendarActionsAndYearNavigation(Locator datePicker, LocalDate filterDate) {
    Locator calendar = browserPage.locator("vaadin-date-picker-overlay-content:visible");
    assertThat(calendar.locator("vaadin-button[slot=today-button]")).isVisible();
    calendar.locator("vaadin-button[slot=cancel-button]").click();
    assertThat(calendar).isHidden();
    assertThat(datePicker).hasJSProperty("value", filterDate.toString());

    datePicker.locator("[part~=toggle-button]").click();
    assertThat(calendar.locator("[part~=date][part~=selected]")).isInViewport();
    Locator yearToggle = calendar.locator("[part=years-toggle-button]");
    if (yearToggle.isVisible()) {
      yearToggle.click();
    }
    Locator yearScroller = calendar.locator("vaadin-date-picker-year-scroller");
    assertThat(yearScroller).isVisible();
    BoundingBox yearBounds = yearScroller.boundingBox();
    assertTrue(
        yearBounds.x >= -1
            && yearBounds.x + yearBounds.width <= browserPage.viewportSize().width + 1);

    LocalDate replacementDate = LocalDate.of(filterDate.getYear() - 1, 1, 15);
    Locator replacementYear =
        yearScroller.getByText(
            Integer.toString(replacementDate.getYear()),
            new Locator.GetByTextOptions().setExact(true));
    // Clicking an off-screen recycled year would also scroll the virtual calendars.
    assertThat(replacementYear).isInViewport();
    replacementYear.click();
    String monthName =
        replacementDate
            .getMonth()
            .getDisplayName(TextStyle.FULL, Locale.forLanguageTag(uiTexts.language()));
    String dayLabelPrefix =
        "%d %s %d,"
            .formatted(replacementDate.getDayOfMonth(), monthName, replacementDate.getYear());
    Locator replacementDay = calendar.locator("[part~=date][aria-label^='" + dayLabelPrefix + "']");
    assertThat(replacementDay).isInViewport();
    replacementDay.click();

    assertThat(datePicker).hasJSProperty("value", replacementDate.toString());
    assertThat(calendar).isHidden();
  }

  private String unique(String purpose) {
    return purpose + "-" + UUID.randomUUID();
  }
}
