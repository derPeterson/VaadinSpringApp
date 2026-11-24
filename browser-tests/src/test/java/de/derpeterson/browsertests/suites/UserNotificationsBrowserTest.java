package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static de.derpeterson.app.config.AppRouteConstants.ADMIN_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.LOGIN_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.NOTIFICATIONS_ROUTE;
import static de.derpeterson.browsertests.BrowserRoutes.path;
import static de.derpeterson.browsertests.BrowserRoutes.urlPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import de.derpeterson.app.config.AdminConfigGroup;
import de.derpeterson.browsertests.BrowserActor;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.pages.AccountPage;
import de.derpeterson.browsertests.pages.AdminConfigurationPage;
import de.derpeterson.browsertests.pages.AdminMailPage;
import de.derpeterson.browsertests.pages.AdminUserDialog;
import de.derpeterson.browsertests.pages.AdminUsersPage;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.NotificationComposePage;
import de.derpeterson.browsertests.pages.RegistrationPage;
import de.derpeterson.browsertests.pages.UserMenu;
import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
@Feature("Benachrichtigungen: Verfassen, eigene Inbox und Wartung")
public class UserNotificationsBrowserTest extends BrowserFixture {
  private AdminUsersPage admin() {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    return new AdminUsersPage(browserPage);
  }

  @Test
  @DisplayName("NOTIFY-01: Verfassen, Validierung und Vorschau am Smartphone")
  @Description(
      """
      1. Als Superadmin das Verfassenpanel bei 390 Pixeln öffnen.
      2. Leere Eingaben verlassen: keine Fehler; Prüfen markiert alle fehlenden Felder und meldet zuerst die fehlenden Empfänger.
      3. Alle aktiven Konten wählen: Empfängerfeld gesperrt und lokalisierte Anzahl sichtbar; zurück zur erhaltenen manuellen Auswahl.
      4. Vorschau prüfen, Empfänger-Popover öffnen und schließen. Zum erhaltenen Entwurf zurückkehren und ihn ändern.
      5. Text im Editor fett formatieren. Erneut prüfen und die Formatierung in der Vorschau sowie den Versand per Tastatur erreichen.
      6. Den Linkdialog am Smartphone öffnen.
      Erwartet: Entwürfe lassen sich erst nach einer aktuellen Prüfung versenden.
      """)
  @Tag("component-follow-up")
  void composeValidationAndReviewAreUsableOnASmartphone() {
    browserPage.setViewportSize(390, 1000);
    admin();
    NotificationComposePage compose = new NotificationComposePage(browserPage);
    compose.open();
    verifyRecipientSearchCanBeReset(compose);
    verifyPreviewReportsFirstInvalidField(compose);
    verifyEveryoneModeKeepsManualSelection(compose);
    compose.draft("Preview " + UUID.randomUUID(), "Original draft");
    assertThat(compose.root()).isHidden();
    verifyPreviewRecipientList(compose);
    compose.editDraft().click();
    assertThat(compose.body()).hasText("Original draft");
    assertThat(compose.send()).isHidden();
    compose.body().fill("Changed draft");
    compose.body().press("Control+a");
    compose.body().press("Control+b");
    assertThat(compose.body().locator("strong, b")).hasText("Changed draft");

    captureEditor(
        "Cosmos-Editor am Smartphone", compose.root().locator("#admin-notifications-body"));
    compose.review().click();

    assertThat(compose.send()).isEnabled();
    Locator preview = browserPage.locator(".cosmos-notification-compose-preview-content");
    assertThat(preview.locator(".cosmos-formatted-text strong, .cosmos-formatted-text b"))
        .hasText("Changed draft");
    assertTrue(
        (Boolean) browserPage.evaluate("document.documentElement.scrollWidth <= innerWidth"));
    assertThat(compose.previewHeading()).isFocused();
    browserPage.keyboard().press("Tab");
    Locator recipientAvatars = browserPage.locator("#admin-notifications-recipient-avatars");
    assertThat(recipientAvatars).isFocused();
    recipientAvatars.press("Tab");
    assertThat(compose.editDraft()).isFocused();
    browserPage.keyboard().press("Tab");

    assertThat(compose.send()).isFocused();
    compose.editDraft().click();
    Locator message = compose.body();
    message.fill("");
    message.pressSequentially("[#10001](#10001) weiter");
    assertThat(message.locator("a")).hasText("#10001");
    assertThat(message).hasText("#10001 weiter");
    message.press("Control+k");
    Locator linkDialog = browserPage.locator(".tox-hugerte-aux .tox-dialog");
    assertThat(linkDialog).isVisible();
    Locator linkUrl = linkDialog.locator("input[type='url']");
    Locator linkTitle = linkDialog.getByPlaceholder(uiTexts.getRichEditorLinkTitlePlaceholder());
    assertThat(linkUrl).hasAttribute("placeholder", uiTexts.getRichEditorLinkUrlPlaceholder());
    Locator clearUrlButton = linkDialog.locator(".tox-control-wrap .cosmos-link-field-clear");
    assertThat(clearUrlButton).hasCount(1);
    assertThat(clearUrlButton).isHidden();
    linkTitle.fill("Ticket title");
    linkUrl.fill("https://example.com/");
    clearUrlButton.click();
    assertThat(linkUrl).hasValue("");
    assertThat(linkTitle).hasValue("Ticket title");
    captureEditor("Cosmos-Linkdialog am Smartphone", linkDialog);
  }

  private static void captureEditor(String title, Locator editor) {
    Allure.attachment(
        title,
        "image/png",
        new ByteArrayInputStream(editor.screenshot()),
        AttachmentOptions.empty());
  }

  private void verifyRecipientSearchCanBeReset(NotificationComposePage compose) {
    Locator recipientField = compose.recipients();
    Locator searchInput = recipientField.locator("input");
    compose.select(BrowserTestAccounts.ADMIN_EMAIL);
    compose.select(BrowserTestAccounts.SUPERADMIN_EMAIL, 2);
    searchInput.fill("no-recipient-matches-this");
    assertThat(searchInput).hasAttribute("aria-expanded", "true");
    assertThat(browserPage.locator("vaadin-multi-select-combo-box-item:visible")).hasCount(0);
    Locator toggle = recipientField.locator("[part~='toggle-button']");
    toggle.click();
    assertThat(searchInput).hasValue("");
    compose.assertSelectedRecipients(2);
    toggle.click();
    assertThat(
            browserPage
                .getByRole(AriaRole.OPTION)
                .filter(new Locator.FilterOptions().setHasText(BrowserTestAccounts.ADMIN_EMAIL)))
        .hasAttribute("aria-selected", "true");
    searchInput.fill("no-recipient-matches-this-either");
    recipientField.locator("[part~='clear-button']").click();
    compose.assertSelectedRecipients(0);
    assertThat(searchInput).hasValue("");
    assertThat(searchInput).hasAttribute("placeholder", uiTexts.getNotificationsSelectRecipients());
    if ("true".equals(searchInput.getAttribute("aria-expanded"))) {
      toggle.click();
    }
  }

  private void verifyPreviewReportsFirstInvalidField(NotificationComposePage compose) {
    Locator title = compose.root().locator("#admin-notifications-title");
    Locator body = compose.root().locator("#admin-notifications-body");
    compose.recipients().click();
    compose.recipients().press("Escape");
    compose.title().focus();
    compose.body().focus();
    compose.review().focus();

    assertThat(compose.recipients()).not().hasAttribute("invalid", "");
    assertThat(title).not().hasAttribute("invalid", "");
    assertThat(body).not().hasAttribute("invalid", "");
    compose.assertEmptyReview();
    compose.select(BrowserTestAccounts.ADMIN_EMAIL);
    assertThat(compose.recipients()).not().hasAttribute("invalid", "");
    assertThat(compose.root().locator("#admin-notifications-title[invalid]")).hasCount(1);
    assertThat(compose.root().locator("#admin-notifications-body[invalid]")).hasCount(1);

    compose.review().click();
    compose.notice(uiTexts.getBaseFailedTitle(), uiTexts.getNotificationsInvalidSubject());
    compose.title().fill("Subject");
    assertThat(compose.root().locator("#admin-notifications-title[invalid]")).hasCount(0);
    assertThat(compose.root().locator("#admin-notifications-body[invalid]")).hasCount(1);
    compose.review().click();
    compose.notice(uiTexts.getBaseFailedTitle(), uiTexts.getNotificationsInvalidBody());
    assertThat(compose.send()).isHidden();
  }

  private void verifyEveryoneModeKeepsManualSelection(NotificationComposePage compose) {
    assertThat(compose.root().locator(".cosmos-notification-compose-everyone-hint"))
        .hasText(uiTexts.getNotificationsEveryoneHint());
    assertThat(
            compose
                .root()
                .getByRole(
                    AriaRole.SWITCH,
                    new Locator.GetByRoleOptions().setName(uiTexts.getNotificationsEveryone())))
        .hasCount(1);
    compose.everyone().setChecked(true);
    Locator everyoneRecipientsField =
        browserPage.locator("#admin-notifications-everyone-recipients");

    assertThat(compose.recipients()).isHidden();
    assertThat(everyoneRecipientsField).hasAttribute("disabled", "");
    assertThat(everyoneRecipientsField.locator("input")).isDisabled();
    String recipientSummary = (String) everyoneRecipientsField.evaluate("element => element.value");
    int countStart = recipientSummary.lastIndexOf('(');
    int countEnd = recipientSummary.lastIndexOf(')');
    assertTrue(countStart >= 0 && countEnd > countStart);
    int recipientCount = Integer.parseInt(recipientSummary.substring(countStart + 1, countEnd));
    assertTrue(recipientCount >= 2);
    assertEquals(uiTexts.getNotificationsEveryonePlaceholder(recipientCount), recipientSummary);

    compose.everyone().setChecked(false);
    assertThat(compose.recipients()).isVisible();
    compose.assertSelectedRecipients(1);
    compose.everyone().setChecked(true);
  }

  private void verifyPreviewRecipientList(NotificationComposePage compose) {
    Locator recipientAvatars = browserPage.locator("#admin-notifications-recipient-avatars");
    Locator recipientPopover = browserPage.locator("#admin-notifications-preview-recipients");
    assertThat(compose.previewHeading()).isFocused();
    browserPage.keyboard().press("Tab");
    assertThat(recipientAvatars).isFocused();
    recipientAvatars.press("Space");
    assertThat(recipientPopover).hasAttribute("opened", "");
    Locator recipients =
        searchPreviewRecipients(recipientPopover, BrowserTestAccounts.SUPERADMIN_EMAIL);
    assertThat(recipients).hasCount(1);
    assertThat(recipients).containsText(BrowserTestAccounts.SUPERADMIN_EMAIL);
    recipientPopoverCloseButton(recipientPopover).click();
    assertThat(recipientPopover).not().hasAttribute("opened", "");
    assertThat(recipientAvatars).isFocused();
    assertThat(compose.send()).isEnabled();
  }

  private Locator searchPreviewRecipients(Locator recipientPopover, String email) {
    recipientPopover.locator("#admin-notifications-recipient-search input").fill(email);
    return recipientPopover.locator(".cosmos-recipient-button:visible");
  }

  private Locator recipientPopoverCloseButton(Locator recipientPopover) {
    return recipientPopover.getByRole(
        AriaRole.BUTTON,
        new Locator.GetByRoleOptions().setName(uiTexts.getNotificationsClose()).setExact(true));
  }

  @Test
  @DisplayName("NOTIFY-06: Die Vorschau verwendet nur aktuell erreichbare Empfänger")
  @Description(
      """
      Die Vorschau für alle schließt gesperrte, selbst deaktivierte und unbestätigte Konten aus.
      Die manuelle Auswahl unterscheidet eine leere Eingabe von einer Auswahl, in der
      eines von zwei Konten inzwischen gesperrt ist. Die Prüfung versendet keine Mitteilung.
      """)
  void previewsRejectIneligibleAndStaleRecipients() {
    AdminUsersPage users = admin();
    UUID fixtureId = UUID.randomUUID();
    String eligibleEmail = "preview-eligible-" + fixtureId + "@example.test";
    String blockedEmail = "preview-blocked-" + fixtureId + "@example.test";
    String deactivatedEmail = "preview-deactivated-" + fixtureId + "@example.test";
    String unverifiedEmail = "preview-unverified-" + fixtureId + "@example.test";
    users.createActiveUser(eligibleEmail, BrowserTestAccounts.USER_PASSWORD);
    users.createActiveUser(deactivatedEmail, BrowserTestAccounts.USER_PASSWORD);
    users.createActiveUser(blockedEmail, BrowserTestAccounts.USER_PASSWORD);
    AdminUserDialog blockedAccount = users.openEdit(blockedEmail);
    blockedAccount.setEnabled(false);
    blockedAccount.save();
    deactivatePreviewAccount(deactivatedEmail);
    try (BrowserActor visitor = new BrowserActor(testBrowser)) {
      RegistrationPage registration = new RegistrationPage(visitor.browserPage);
      registration.open();
      registration.fillValid(unverifiedEmail, BrowserTestAccounts.USER_PASSWORD);
      registration.submit();
      registration.assertSubmitted(unverifiedEmail);
    }

    NotificationComposePage compose = new NotificationComposePage(browserPage);
    compose.open();
    compose.everyone().setChecked(true);
    compose.draft("Recipient eligibility", "A draft for examining the preview.");
    Locator avatars = browserPage.locator("#admin-notifications-recipient-avatars");
    Locator popover = browserPage.locator("#admin-notifications-preview-recipients");
    browserPage.setViewportSize(390, 900);
    avatars.click();
    assertThat(popover).hasAttribute("opened", "");
    Locator eligibleResult = searchPreviewRecipients(popover, eligibleEmail);
    assertThat(eligibleResult).hasCount(1);
    assertThat(eligibleResult).containsText(eligibleEmail);
    for (String excludedEmail : List.of(blockedEmail, deactivatedEmail, unverifiedEmail)) {
      assertThat(searchPreviewRecipients(popover, excludedEmail)).hasCount(0);
      assertThat(popover.getByText(uiTexts.getNotificationsRecipientSearchEmpty())).isVisible();
    }
    Locator closeButton = recipientPopoverCloseButton(popover);
    closeButton.focus();
    closeButton.press("Enter");
    assertThat(popover).not().hasAttribute("opened", "");
    assertThat(avatars).isFocused();

    compose.editDraft().click();
    compose.everyone().setChecked(false);
    compose.review().click();
    compose.notice(uiTexts.getBaseFailedTitle(), uiTexts.getNotificationsNoRecipients());
    assertThat(compose.send()).isHidden();
    compose.select(eligibleEmail);
    compose.select(BrowserTestAccounts.SUPERADMIN_EMAIL, 2);
    compose.review().click();
    assertThat(compose.send()).isEnabled();

    try (Page editor = browserContext.newPage()) {
      editor.navigate(path(ADMIN_ROUTE));
      AdminUserDialog selectedAccount = new AdminUsersPage(editor).openEdit(eligibleEmail);
      selectedAccount.setEnabled(false);
      selectedAccount.save();
    }
    compose.editDraft().click();
    compose.review().click();
    compose.notice(uiTexts.getBaseFailedTitle(), uiTexts.getNotificationsRecipientsChanged());
    assertThat(compose.recipients()).hasAttribute("invalid", "");
    assertThat(compose.send()).isHidden();
  }

  private void deactivatePreviewAccount(String email) {
    try (BrowserActor requester = new BrowserActor(testBrowser)) {
      requester.login(email, BrowserTestAccounts.USER_PASSWORD);
      new UserMenu(requester.browserPage).selectTestLanguage();
      AccountPage account = new AccountPage(requester.browserPage);
      account.open();
      account.section("account-tab-security");
      requester.browserPage.locator("#account-security-tab-lifecycle").click();
      requester.browserPage.locator("#account-deactivate").click();
      requester
          .browserPage
          .locator("#account-lifecycle-password input")
          .fill(BrowserTestAccounts.USER_PASSWORD);
      requester.browserPage.locator("#account-lifecycle-submit").click();
      assertThat(requester.browserPage).hasURL(urlPattern(LOGIN_ROUTE));
    }
  }

  @ParameterizedTest(
      name = "NOTIFY-02: Persistenter Versand an alle={0}, private Inbox und Lesestatus")
  @ValueSource(booleans = {false, true})
  @Description(
      """
      1. Zwei eigene aktive Benutzer ausschließlich über die Benutzerverwaltung anlegen.
      2. Als Superadmin wahlweise einen Empfänger oder alle aktiven Konten wählen, prüfen und senden.
      3. In getrennter Benutzersitzung die direkte persönliche Inbox öffnen, Detail zunächst ungelesen sehen, ausdrücklich als gelesen markieren und nach Reload als gelesen wiederfinden.
      4. Der zweite Benutzer erhält bei Einzelversand keinen Eintrag, bei Sammelversand seinen eigenen Eintrag.
      Erwartet: Persistenter Versand, Empfängertrennung und Lesestatus ohne Benachrichtigungs-Header-Overlay oder gesendete Historie.
      """)
  void targetedAndEveryoneDeliveryRemainPrivateAndPersistent(boolean everyone) {
    AdminUsersPage users = admin();
    users.open();
    String first = "notify-first-" + UUID.randomUUID() + "@example.test";
    String second = "notify-second-" + UUID.randomUUID() + "@example.test";
    users.createActiveUser(first, BrowserTestAccounts.USER_PASSWORD);
    users.open();
    users.createActiveUser(second, BrowserTestAccounts.USER_PASSWORD);
    String subject = "Notification " + UUID.randomUUID(),
        message = "Own persistent notification ÄÖÜ";
    NotificationComposePage compose = new NotificationComposePage(browserPage);
    compose.open();
    if (everyone) {
      compose.everyone().setChecked(true);
    } else {
      compose.select(first);
    }
    compose.draft(subject, message);
    compose.send().click();
    compose.notice(uiTexts.getNotificationsSent());

    assertThat(compose.send()).isHidden();
    try (BrowserActor browserActor = new BrowserActor(testBrowser);
        BrowserActor other = new BrowserActor(testBrowser)) {
      browserActor.login(first, BrowserTestAccounts.USER_PASSWORD);
      new UserMenu(browserActor.browserPage).selectTestLanguage();
      NotificationComposePage.readOwn(browserActor.browserPage, subject, message);
      other.login(second, BrowserTestAccounts.USER_PASSWORD);
      new UserMenu(other.browserPage).selectTestLanguage();
      if (everyone) {
        NotificationComposePage.readOwn(other.browserPage, subject, message);
      } else {
        other.browserPage.navigate(path(NOTIFICATIONS_ROUTE));

        assertThat(
                other
                    .browserPage
                    .locator("#notifications-inbox .cosmos-notification-title")
                    .filter(new Locator.FilterOptions().setHasText(subject)))
            .hasCount(0);
      }
    }
  }

  @Test
  @DisplayName(
      "MAINT-06: Beide Versandpanels folgen Wartungswechsel im anderen Fenster und erhalten Entwürfe")
  @Description(
      """
      1. Als Superadmin Verfassen, Mail-Test und Konfiguration in eigenen Tabs derselben isolierten Sitzung öffnen.
      2. Entwürfe eingeben und Benachrichtigung prüfen; SMTP und interner Versand verfügbar.
      3. Wartung in Konfiguration einschalten: beide geöffneten Panels zeigen den Wartungszustand und sperren die Eingaben.
      4. Wartung ausschalten: ursprüngliche Eingaben erhalten, Mail-Test wieder bedienbar, Benachrichtigung erst nach neuer Prüfung freigegeben.
      Erwartet: Tatsächliche native Poll-Aktualisierung ohne Reload/erneuten Login; keine echte Mail versandt.
      """)
  void maintenanceUpdatesBothOpenPanelsAndPreservesDrafts() {
    admin();
    NotificationComposePage compose = new NotificationComposePage(browserPage);
    compose.open();
    compose.everyone().setChecked(true);
    compose.draft("Maintenance draft", "Preserved draft");
    Page mailPage = browserContext.newPage(), settingsPage = browserContext.newPage();
    AdminMailPage mail = new AdminMailPage(mailPage);
    AdminConfigurationPage settings = new AdminConfigurationPage(settingsPage);
    try {
      mailPage.navigate(path(ADMIN_ROUTE) + "?section=mail_test");
      settingsPage.navigate(path(ADMIN_ROUTE));
      settings.open(AdminConfigGroup.SECURITY);
      mail.input(uiTexts.getAdminMailSubject()).fill("Mail draft");
      mail.input(uiTexts.getAdminMailBody()).fill("Preserved mail draft");
      Locator internal = browserPage.locator("vaadin-badge.cosmos-notification-delivery"),
          smtp = mailPage.locator("vaadin-badge.cosmos-mail-delivery");

      assertThat(internal).hasAttribute("data-state", "open");
      assertThat(smtp).hasAttribute("data-state", "open");
      settings.input(uiTexts.getAdminConfigEntryMaintenanceMode()).setChecked(true);
      settings.save();

      assertThat(internal).hasAttribute("data-state", "active");
      assertThat(smtp).hasAttribute("data-state", "active");
      assertMailAndNotificationEditorsDisabled(compose, mail, mailPage);
      settings.input(uiTexts.getAdminConfigEntryMaintenanceMode()).setChecked(false);
      settings.save();

      assertThat(internal).hasAttribute("data-state", "open");
      assertThat(smtp).hasAttribute("data-state", "open");
      assertThat(compose.title()).hasValue("Maintenance draft");
      assertThat(compose.body()).hasText("Preserved draft");
      assertThat(compose.review()).isEnabled();
      assertThat(compose.send()).isHidden();
      assertThat(mail.input(uiTexts.getAdminMailSubject())).hasValue("Mail draft");
      assertThat(mail.input(uiTexts.getAdminMailBody())).hasValue("Preserved mail draft");
      compose.review().click();

      assertThat(compose.send()).isEnabled();
    } finally {
      settings.open(AdminConfigGroup.SECURITY);
      settings.input(uiTexts.getAdminConfigEntryMaintenanceMode()).setChecked(false);
      settings.save();
      mailPage.close();
      settingsPage.close();
    }
  }

  private void assertMailAndNotificationEditorsDisabled(
      NotificationComposePage composePage, AdminMailPage mailTestPage, Page mailBrowserPage) {
    assertThat(composePage.title()).isDisabled();
    assertThat(composePage.body()).hasJSProperty("isContentEditable", false);
    assertThat(composePage.everyone()).isDisabled();
    assertThat(composePage.review()).isDisabled();
    assertThat(composePage.send()).isHidden();

    assertThat(mailTestPage.input(uiTexts.getAdminMailRecipient())).isDisabled();
    assertThat(mailTestPage.input(uiTexts.getAdminMailSubject())).isDisabled();
    assertThat(mailTestPage.input(uiTexts.getAdminMailBody())).isDisabled();
    assertThat(
            mailBrowserPage.locator(".cosmos-mail-card vaadin-button.cosmos-config-info").first())
        .isDisabled();
  }
}
