package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static de.derpeterson.app.config.AppRouteConstants.HOME_ROUTE;
import static de.derpeterson.browsertests.BrowserRoutes.urlPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.i18n.UiTexts;
import de.derpeterson.browsertests.pages.AdminUserDeleteDialog;
import de.derpeterson.browsertests.pages.AdminUserDialog;
import de.derpeterson.browsertests.pages.AdminUsersPage;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.NotificationAppearanceChecks;
import de.derpeterson.browsertests.pages.UserMenu;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
@Feature("Benutzerverwaltung: Finden, Filtern und Bearbeiten")
public class UserManagementBrowserTest extends BrowserFixture {
  @Tag("account-forms")
  @Test
  @DisplayName("USER-FORM: Anlage und Bearbeitung bleiben auf dem Smartphone bedienbar")
  void userFormsPreserveAppearanceAndSavedData() {
    browserPage.setViewportSize(390, 844);
    AdminUsersPage adminUsersPage = login();
    adminUsersPage.open();
    AdminUserDialog createUserDialog = adminUsersPage.openCreate();
    assertUserDialogFieldsAreReachable(createUserDialog);

    String accountEmailAddress = unique("form-layout") + "@example.test";
    createUserDialog.fillNewUser(
        accountEmailAddress, BrowserTestAccounts.USER_PASSWORD, true, false);
    createUserDialog.save();

    AdminUserDialog editUserDialog = adminUsersPage.openEdit(accountEmailAddress);
    assertThat(editUserDialog.firstName()).hasValue("Browser");
    assertThat(editUserDialog.email()).hasValue(accountEmailAddress);
    assertThat(editUserDialog.password()).hasValue("");
    assertUserDialogFieldsAreReachable(editUserDialog);
    editUserDialog.firstName().fill("Edited");
    editUserDialog.save();

    AdminUserDialog reopenedUserDialog = adminUsersPage.openEdit(accountEmailAddress);
    assertThat(reopenedUserDialog.firstName()).hasValue("Edited");
    assertThat(reopenedUserDialog.password()).hasValue("");
    reopenedUserDialog.cancel();
  }

  private void assertUserDialogFieldsAreReachable(AdminUserDialog dialog) {
    for (Locator field : List.of(dialog.firstName(), dialog.email(), dialog.password())) {
      assertThat(field).isVisible();
      assertTrue(
          (Boolean)
              field.evaluate(
                  "element => { const bounds = element.getBoundingClientRect(); return bounds.left >= -1 && bounds.right <= innerWidth + 1; }"),
          "Feld im Benutzerdialog muss horizontal erreichbar sein: " + field);
    }
  }

  @Test
  @DisplayName("USER-05A: Neue Konten bleiben über Suche und nummerierte Seiten erreichbar")
  @Description(
      """
      1. Als Admin anmelden und elf eigene normale Benutzer über das Formular anlegen.
      2. Jedes neue Konto anhand seiner eigenen E-Mail finden, ohne erste-Seite-Annahme.
      3. Auf der ersten Seite zehn Konten prüfen. Auf der zweiten Seite steht das elfte.
      4. Bei Seitengröße 20 sind alle elf Konten sichtbar. Eine erfolglose Suche zeigt den Leerzustand.
      **Erwartet:** Kein Konto wird ausgelassen oder doppelt gezählt; Suche setzt die Seite zurück.
      """)
  void searchAndPaginationFindAccountsBeyondTheFirstPage() {
    AdminUsersPage users = login();
    String prefix = unique("pages");
    Set<String> expected = new HashSet<>();
    for (int userNumber = 1; userNumber <= 11; userNumber++) {
      String email = prefix + "-" + userNumber + "@example.test";
      users.createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);
      expected.add(email);
    }
    users.search(prefix);

    assertThat(users.emailCells(prefix)).hasCount(10);
    Set<String> firstPage = new HashSet<>(users.emailCells(prefix).allTextContents());

    assertThat(
            browserPage.getByText(
                uiTexts.getPortalPaginationRange(1, 10, 11),
                new Page.GetByTextOptions().setExact(true)))
        .isVisible();
    button(uiTexts.getAdminUsersPaginationPage(2)).click();

    assertThat(users.emailCells(prefix)).hasCount(1);
    Set<String> secondPage = new HashSet<>(users.emailCells(prefix).allTextContents());

    assertTrue(Collections.disjoint(firstPage, secondPage));
    Set<String> all = new HashSet<>(firstPage);
    all.addAll(secondPage);

    assertEquals(expected, all);
    assertThat(button(uiTexts.getAdminUsersPaginationPage(2))).hasAttribute("aria-current", "page");
    assertThat(button(uiTexts.getAdminUsersPaginationNextPage())).isDisabled();
    Locator pageSize =
        browserPage.getByRole(
            AriaRole.COMBOBOX,
            new Page.GetByRoleOptions()
                .setName(uiTexts.getAdminUsersPaginationPerPage())
                .setExact(true));

    pageSize.click();
    browserPage
        .getByRole(AriaRole.OPTION, new Page.GetByRoleOptions().setName("20").setExact(true))
        .click();

    assertThat(users.emailCells(prefix)).hasCount(11);
    assertEquals(expected, new HashSet<>(users.emailCells(prefix).allTextContents()));
    users.search(unique("nothing"));

    assertThat(users.emailCells(prefix)).hasCount(0);
    assertThat(
            browserPage.getByText(
                uiTexts.getAdminUsersGridEmptyState(), new Page.GetByTextOptions().setExact(true)))
        .isVisible();
    assertThat(button(uiTexts.getAdminUsersPaginationNextPage())).isDisabled();
    assertThat(button(uiTexts.getAdminUsersPaginationPreviousPage())).isDisabled();
  }

  @Tag("account-forms")
  @Test
  @DisplayName(
      "USER-06A: Anlage blockiert ungültige Eingaben und verwendet die gemeinsame Passwortregel")
  @Description(
      """
      1. Eigenes bestehendes Konto vorbereiten, dann neues Formular öffnen.
      2. Leeres Formular und schwaches Passwort absenden; konkrete Meldung und markiertes Feld prüfen.
      3. Blanken Vornamen, ungültige E-Mail und Dublette beim Speichern ablehnen und korrigieren.
      4. Mit ABCDEFG! speichern: acht Zeichen, Großbuchstaben/Sonderzeichen, ohne Zahl/Kleinbuchstaben.
      5. Die empfangene Verifikationsmail bestätigen und mit dem neuen Konto anmelden.
      **Erwartet:** Gemeinsame UserInputRules greifen; erfolgreicher UI-Ablauf nach Korrektur.
      """)
  void createValidationUsesTheSharedRuleAndAllowsCorrection() {
    AdminUsersPage users = login();
    String existing = unique("existing") + "@example.test";
    users.createActiveUser(existing, BrowserTestAccounts.USER_PASSWORD);
    AdminUserDialog form = users.openCreate();

    assertUserValidationOnSave(form, form.firstName(), uiTexts.getBaseValidationRequiredMessage());
    String email = unique("validated") + "@example.test";
    form.fillNewUser(email, "weak", true, false);

    assertThat(form.root()).containsText(uiTexts.getAdminUsersPasswordHelperCreate());
    assertUserValidationOnSave(
        form, form.password(), uiTexts.getAdminUsersPasswordValidationCreate());
    form.password().fill("ABCDEFG!");
    form.confirmPassword().fill("ABCDEFG!");
    form.password().press("Tab");

    assertThat(form.saveButton()).isEnabled();
    form.firstName().fill("   ");
    form.firstName().press("Tab");

    assertUserValidationOnSave(form, form.firstName(), uiTexts.getBaseValidationRequiredMessage());
    form.firstName().fill("Browser");
    form.email().fill("not-an-email");
    form.email().press("Tab");

    assertUserValidationOnSave(form, form.email(), uiTexts.getBaseValidationEmailInvalidMessage());
    form.email().fill(existing);
    form.email().press("Tab");

    assertUserValidationOnSave(form, form.email(), uiTexts.getBaseValidationEmailExistsMessage());
    form.email().fill(email);
    form.email().press("Tab");
    form.save();
    users.search(email);

    assertThat(users.emailCells(email)).hasCount(1);
    users.verifyCreatedAccount(email);
    signInAsCreatedUser(email, "ABCDEFG!");
  }

  private void assertUserValidationOnSave(
      AdminUserDialog userDialog, Locator fieldInputLocator, String expectedMessage) {
    Locator fieldLocator = fieldInputLocator.locator("xpath=..");
    assertThat(fieldLocator).hasJSProperty("invalid", false);
    assertThat(userDialog.saveButton()).isEnabled();

    userDialog.saveButton().click();
    assertThat(fieldLocator).hasJSProperty("invalid", true);
    assertTrue((Boolean) fieldLocator.evaluate("field => !field.errorMessage"));
    assertThat(browserPage.locator("vaadin-notification-card:not([closing])"))
        .containsText(expectedMessage);
    NotificationAppearanceChecks.close(browserPage);
  }

  @Tag("account-forms")
  @Tag("fast")
  @Test
  @DisplayName(
      "USER-06B: Bearbeitung bleibt nach erneutem Öffnen gespeichert; leeres Passwort erhält die Anmeldung")
  @Description(
      """
      1. Eigenes Konto anlegen, per E-Mail suchen und genau dessen Editierdialog öffnen.
      2. Namen und E-Mail ändern, Passwort leer lassen, speichern.
      3. Alte Adresse liefert keinen Treffer; neue Adresse findet das Konto und gespeicherte Angaben.
      4. Dialog abbrechen, neue Adresse verifizieren und mit dem ursprünglichen Passwort anmelden.
      **Erwartet:** Stammdaten dauerhaft gespeichert; leeres Passwort setzt es nicht zurück.
      """)
  void editAndReopenKeepsNamesEmailAndUnchangedPassword() {
    AdminUsersPage users = login();
    String original = unique("edit") + "@example.test",
        changed = unique("renamed") + "@example.test";
    users.createActiveUser(original, BrowserTestAccounts.USER_PASSWORD);
    AdminUserDialog form = users.openEdit(original);

    assertThat(form.firstName()).hasValue("Browser");
    assertThat(form.root()).containsText(uiTexts.getAdminUsersPasswordHelperEdit());
    form.firstName().fill("Edited");
    form.lastName().fill("Account");
    form.email().fill(changed);

    assertThat(form.password()).hasValue("");
    form.save();
    users.search(original);

    assertThat(users.emailCells(original)).hasCount(0);
    form = users.openEdit(changed);

    assertThat(form.firstName()).hasValue("Edited");
    assertThat(form.lastName()).hasValue("Account");
    assertThat(form.password()).hasValue("");
    form.cancel();
    users.verifyCreatedAccount(changed, "Edited Account");
    signInAsCreatedUser(changed, BrowserTestAccounts.USER_PASSWORD);
  }

  @Tag("fast")
  @Test
  @Tag("native-confirmations")
  @DisplayName(
      "USER-06C: Löschabbruch erhält das Konto; Bestätigung entfernt genau das ausgewählte Konto")
  @Description(
      """
      1. Eigenes wegwerfbares Konto anlegen und über exakte E-Mail zur Bearbeitung öffnen.
      2. Löschbestätigung mit Name/E-Mail öffnen und abbrechen; Editierdialog bleibt offen.
      3. Nochmals öffnen und die Löschung dieses Kontos bestätigen.
      4. Beide Dialoge sind geschlossen; Suche findet keinen Treffer, Neuladen ebenfalls nicht.
      **Erwartet:** Öffnen/Abbrechen löscht nicht; nur bestätigte Löschung wird dauerhaft wirksam.
      """)
  void cancelAndConfirmDeletionHaveDifferentVisibleOutcomes() {
    browserPage.setViewportSize(390, 844);
    AdminUsersPage users = login();
    String email = unique("delete") + "@example.test";
    users.createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);
    AdminUserDialog form = users.openEdit(email);
    AdminUserDeleteDialog confirmation = form.requestDelete();

    assertThat(confirmation.root()).containsText(email);
    assertThat(confirmation.root()).containsText(uiTexts.getAdminUsersDeleteDialogWarning());
    confirmation.cancel();

    assertThat(form.root()).hasCount(1);
    assertThat(form.email()).isVisible();
    assertThat(form.email()).hasValue(email);
    for (String dismissalAction : new String[] {"header", "escape", "outside"}) {
      confirmation = form.requestDelete();
      assertThat(confirmation.root().locator("[part~='overlay']").first()).isVisible();
      switch (dismissalAction) {
        case "header" -> confirmation.root().locator(".cosmos-overlay-close").click();
        case "escape" -> browserPage.keyboard().press("Escape");
        default -> browserPage.mouse().click(1, 1);
      }
      assertThat(confirmation.root()).hasCount(0);
      assertThat(form.email()).isVisible();
      assertThat(form.email()).hasValue(email);
    }
    confirmation = form.requestDelete();
    confirmation.confirm();

    assertThat(form.root()).hasCount(0);
    users.search(email);

    assertThat(users.emailCells(email)).hasCount(0);
    assertThat(
            browserPage.getByText(
                uiTexts.getAdminUsersGridEmptyState(), new Page.GetByTextOptions().setExact(true)))
        .isVisible();
    button(uiTexts.getAdminUsersRefreshTooltip()).click();

    assertThat(users.emailCells(email)).hasCount(0);
  }

  @Test
  @DisplayName("USER-06D: Das eigene Administratorkonto bietet keine ausführbare Selbstlöschung")
  @Description(
      """
      1. Als Bootstrap-Admin anmelden und das eigene Konto über seine genaue Adresse suchen.
      2. Editierdialog öffnen; Löschbutton ist sichtbar, aber deaktiviert.
      3. Abbrechen und Konto weiterhin in der Liste finden.
      **Erwartet:** Keine Löschbestätigung und kein Verlust des laufenden Administratorkontos.
      """)
  void selfDeletionIsDisabledInTheEditDialog() {
    AdminUsersPage users = login();
    users.open();
    AdminUserDialog form = users.openEdit(BrowserTestAccounts.ADMIN_EMAIL);

    assertThat(form.deleteButton()).isVisible();
    assertThat(form.deleteButton()).isDisabled();
    assertThat(browserPage.locator("vaadin-dialog.admin-user-delete-dialog[opened]")).hasCount(0);
    form.cancel();

    assertThat(users.emailCells(BrowserTestAccounts.ADMIN_EMAIL)).hasCount(1);
  }

  @Test
  @DisplayName("USER-06E: Sprachwechsel erhält Suche, Freigabefilter und dessen ausgewählten Wert")
  @Description(
      """
      1. Zwei eigene Konten anlegen, eines freigegeben und eines deaktiviert.
      2. Eigene Suche und Filter Nein setzen; genau deaktiviertes Konto sichtbar.
      3. Sprache über den echten Avatar wechseln; neue Labels/übersetzter Nein-Wert, gleicher Treffer.
      4. Ausgangssprache wieder wählen; Suche und Filter bleiben erhalten.
      **Erwartet:** Auswahl ist typisiert, unabhängig von übersetzten Strings und ohne Neuladen erhalten.
      """)
  @Tag("component-follow-up")
  void languageChangesRetainSelectedFilterAndSearch() {
    AdminUsersPage users = login();
    String prefix = unique("locale"), disabled = prefix + "-disabled@example.test";
    users.createUser(prefix + "-active@example.test", BrowserTestAccounts.USER_PASSWORD, true);
    users.createUser(disabled, BrowserTestAccounts.USER_PASSWORD, false);
    users.search(prefix);
    users.selectFilter(uiTexts.getAdminUsersGridEnabled(), uiTexts.getAdminUsersNo());

    assertThat(users.emailCells(prefix)).hasCount(1);
    assertThat(users.emailCells(prefix)).hasText(disabled);
    UiTexts other = new UiTexts(uiTexts.language().equals("de") ? "en" : "de");
    new UserMenu(browserPage).selectLanguage(other.language());
    AdminUsersPage translated = new AdminUsersPage(browserPage, other);
    translated.openFilters();

    assertThat(translated.searchField()).hasValue(prefix);
    assertThat(
            translated
                .filterField(other.getAdminUsersGridEnabled())
                .getByRole(
                    AriaRole.TAB,
                    new Locator.GetByRoleOptions().setName(other.getAdminUsersNo()).setExact(true)))
        .hasAttribute("aria-selected", "true");
    assertThat(translated.emailCells(prefix)).hasCount(1);
    assertThat(translated.emailCells(prefix)).hasText(disabled);
    browserPage.keyboard().press("Escape");
    new UserMenu(browserPage).selectTestLanguage();
    users.openFilters();

    assertThat(
            users
                .filterField(uiTexts.getAdminUsersGridEnabled())
                .getByRole(
                    AriaRole.TAB,
                    new Locator.GetByRoleOptions()
                        .setName(uiTexts.getAdminUsersNo())
                        .setExact(true)))
        .hasAttribute("aria-selected", "true");
    assertThat(users.emailCells(prefix)).hasCount(1);
    assertThat(users.emailCells(prefix)).hasText(disabled);
  }

  @Test
  @DisplayName("USER-06F: Passwortänderung im Adminformular lehnt das alte Passwort danach ab")
  @Description(
      """
      1. Eigenes Konto anlegen und bearbeiten; Speichern lehnt ein schwaches Passwort ab.
      2. Gültiges neues Passwort speichern, Dialog schließen und als Admin abmelden.
      3. Alte Zugangsdaten werden abgelehnt; neue Zugangsdaten melden dasselbe Konto an.
      **Erwartet:** Dieselbe Passwortregel gilt beim Editieren; Änderung ist tatsächlich wirksam.
      """)
  void changedPasswordWorksAndThePreviousPasswordIsRejected() {
    AdminUsersPage users = login();
    String email = unique("password") + "@example.test", changed = "ChangedBrowser2!";
    users.createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);
    AdminUserDialog form = users.openEdit(email);
    form.password().fill("weak");
    form.confirmPassword().fill("weak");
    form.confirmPassword().press("Tab");

    assertUserValidationOnSave(
        form, form.password(), uiTexts.getAdminUsersPasswordValidationCreate());
    form.password().fill(changed);
    form.confirmPassword().fill(changed);
    form.confirmPassword().press("Tab");
    form.save();
    new UserMenu(browserPage).signOut();
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(email, BrowserTestAccounts.USER_PASSWORD);
    login.assertRejected();
    login.signIn(email, changed);

    assertThat(browserPage).hasURL(urlPattern(HOME_ROUTE));
    new UserMenu(browserPage).selectTestLanguage();
    new UserMenu(browserPage).assertUserSignedInWithoutAdminAction(email);
  }

  @Tag("metric-cards")
  @Test
  @DisplayName("USER-10: Konten-Karte folgt Anlage, Löschung und Sprachwechsel")
  @Description(
      """
      1. Benutzerverwaltung öffnen und die aktuelle Gesamtanzahl merken.
      2. Eigenes aktives Konto über das Formular anlegen: Gesamtzahl steigt um eins.
      3. Suche ohne Treffer eingeben: Liste leer, Gesamtzahl bleibt unverändert.
      4. Sprache wechseln und zurück: lokalisierter Zähler, keine doppelte Zahl, Filter bleibt erhalten.
      5. Eigenes Konto über den Dialog löschen: Gesamtzahl kehrt zum Ausgangswert zurück.
      **Erwartet:** Der Card-Zähler zeigt die echten gesamten Konten unabhängig von den sichtbaren Treffern.
      """)
  void accountTotalTracksMutationsButNotFiltersAndFollowsLanguage() {
    AdminUsersPage adminUsersPage = login();
    browserPage.setViewportSize(1280, 900);
    adminUsersPage.open();

    Locator accountMetricLocator =
        browserPage.locator(
            ".cosmos-admin-users-card .cosmos-admin-users-content > .cosmos-panel-header .cosmos-panel-meta");
    // Entfernt alle Nichtziffern; so bleiben auch lokalisierte Zahlentrennzeichen außen vor.
    int originalAccountCount =
        Integer.parseInt(accountMetricLocator.innerText().replaceAll("\\D", ""));

    String createdAccountEmailAddress = unique("counter") + "@example.test";
    adminUsersPage.createActiveUser(createdAccountEmailAddress, BrowserTestAccounts.USER_PASSWORD);

    assertThat(accountMetricLocator)
        .hasAttribute("aria-label", uiTexts.getAdminUsersAccountCount(originalAccountCount + 1));
    String filterSearchText = unique("no-result");
    adminUsersPage.search(filterSearchText);

    assertThat(adminUsersPage.emailCells(createdAccountEmailAddress)).hasCount(0);
    assertThat(accountMetricLocator)
        .hasAttribute("aria-label", uiTexts.getAdminUsersAccountCount(originalAccountCount + 1));

    UiTexts otherUiTexts =
        new de.derpeterson.browsertests.i18n.UiTexts(uiTexts.language().equals("de") ? "en" : "de");
    try {
      new UserMenu(browserPage).selectLanguage(otherUiTexts.language());

      assertThat(accountMetricLocator)
          .hasAttribute(
              "aria-label", otherUiTexts.getAdminUsersAccountCount(originalAccountCount + 1));
      assertThat(new AdminUsersPage(browserPage, otherUiTexts).searchField())
          .hasValue(filterSearchText);
    } finally {
      new UserMenu(browserPage).selectTestLanguage();
    }

    AdminUserDialog editUserDialog = adminUsersPage.openEdit(createdAccountEmailAddress);
    editUserDialog.requestDelete().confirm();

    assertThat(accountMetricLocator)
        .hasAttribute("aria-label", uiTexts.getAdminUsersAccountCount(originalAccountCount));
  }

  @Tag("fast")
  @Test
  @DisplayName(
      "USER-12A: Passwortbestätigung bleibt optional, zeigt Fehler beim Speichern und wird beim Leeren zurückgesetzt")
  @Description(
      """
      1. Eigenes Konto anlegen und bearbeiten: leeres Passwort, deaktivierte Bestätigung und erlaubtes Speichern.
      2. Einen Buchstaben eingeben und Feld verlassen: Bestätigung aktiv, beide Felder ohne Fehler.
      3. Gültiges Passwort und abweichende Bestätigung eingeben und Feld verlassen: weiterhin kein Fehler.
      4. Speichern: Beide Felder werden markiert und die Abweichung erscheint als Meldung.
      5. Erstes Passwort leeren: Bestätigung leer/deaktiviert, Speichern wieder erlaubt. Abbrechen erhält das Konto.
      **Erwartet:** Keine frühe Fehlermeldung; kein versehentlicher Passwortwechsel und exakter Vergleich.
      """)
  void optionalConfirmationDefersErrorsAndClearsWithThePassword() {
    AdminUsersPage users = login();
    String email = unique("confirmation") + "@example.test";
    users.createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);
    AdminUserDialog form = users.openEdit(email);

    assertThat(form.confirmPassword()).isDisabled();
    assertThat(form.saveButton()).isEnabled();
    Locator passwordHost = form.root().locator("vaadin-password-field").nth(0);
    Locator confirmHost = form.root().locator("vaadin-password-field").nth(1);
    form.password().fill("w");

    assertThat(form.confirmPassword()).isEnabled();
    assertThat(form.saveButton()).isEnabled();
    assertThat(passwordHost).hasJSProperty("invalid", false);
    assertThat(confirmHost).hasJSProperty("invalid", false);
    form.password().press("Tab");

    assertThat(passwordHost).hasJSProperty("invalid", false);
    assertThat(confirmHost).hasJSProperty("invalid", false);
    form.password().fill("ChangedBrowser2!");
    form.confirmPassword().fill("DifferentBrowser2!");

    assertThat(confirmHost).hasJSProperty("invalid", false);
    form.firstName().click();

    assertUserValidationOnSave(
        form, form.confirmPassword(), uiTexts.getBaseValidationPasswordConfirmMessage());
    assertThat(passwordHost).hasJSProperty("invalid", true);
    form.password().fill("");

    assertThat(form.confirmPassword()).isDisabled();
    assertThat(form.confirmPassword()).hasValue("");
    assertThat(confirmHost).hasJSProperty("invalid", false);
    assertThat(form.saveButton()).isEnabled();
    form.cancel();
  }

  @Tag("fast")
  @Test
  @DisplayName(
      "USER-12B: Schließen im neuen Löschdialog erhält Benutzer und offenes Bearbeitungsformular")
  @Description(
      """
      1. Eigenes Konto anlegen und Bearbeitungsformular öffnen.
      2. Löschdialog öffnen: Untertitel, Löschfrage, Warntext, Name und E-Mail prüfen.
      3. Schließen-Button verwenden: Löschdialog weg, Bearbeitung bleibt mit unveränderten Daten offen.
      4. Auch Bearbeitung über Schließen beenden, Konto erneut finden.
      **Erwartet:** Beide Schließen-Buttons sind erreichbar und führen keine Mutation aus.
      """)
  void newDialogCloseActionsPreserveTheSelectedUser() {
    AdminUsersPage users = login();
    String email = unique("close-dialog") + "@example.test";
    users.createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);
    AdminUserDialog form = users.openEdit(email);
    AdminUserDeleteDialog confirmation = form.requestDelete();

    assertThat(confirmation.root()).containsText(uiTexts.getAdminUsersDeleteDialogDescription());
    assertThat(confirmation.root()).containsText(uiTexts.getAdminUsersDeleteDialogQuestion());
    assertThat(confirmation.root()).containsText(uiTexts.getAdminUsersDeleteDialogWarning());
    assertThat(confirmation.root()).containsText(email);
    confirmation
        .root()
        .getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions()
                .setName(uiTexts.getAdminUsersCloseDialog())
                .setExact(true))
        .click();

    assertThat(confirmation.root()).hasCount(0);
    assertThat(form.email()).hasValue(email);
    Locator editHeading =
        browserPage.getByRole(
            AriaRole.HEADING,
            new Page.GetByRoleOptions()
                .setName(uiTexts.getAdminUsersEditDialogTitle())
                .setExact(true));
    form.root()
        .locator(".admin-user-dialog-header")
        .filter(new Locator.FilterOptions().setHas(editHeading))
        .getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions()
                .setName(uiTexts.getAdminUsersCloseDialog())
                .setExact(true))
        .click();

    assertThat(form.root()).hasCount(0);
    users.search(email);

    assertThat(users.emailCells(email)).hasCount(1);
  }

  private AdminUsersPage login() {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    return new AdminUsersPage(browserPage);
  }

  private void signInAsCreatedUser(String email, String password) {
    new UserMenu(browserPage).signOut();
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(email, password);

    assertThat(browserPage).hasURL(urlPattern(HOME_ROUTE));
    new UserMenu(browserPage).selectTestLanguage();
    new UserMenu(browserPage).assertUserSignedInWithoutAdminAction(email);
  }

  private String unique(String purpose) {
    return purpose + "-" + UUID.randomUUID();
  }

  private Locator button(String name) {
    return browserPage.getByRole(
        AriaRole.BUTTON, new Page.GetByRoleOptions().setName(name).setExact(true));
  }
}
