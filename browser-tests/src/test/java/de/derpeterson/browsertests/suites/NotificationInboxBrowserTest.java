package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static de.derpeterson.app.config.AppRouteConstants.ADMIN_ROUTE;
import static de.derpeterson.browsertests.BrowserRoutes.urlPattern;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import de.derpeterson.browsertests.BrowserActor;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.pages.AdminUsersPage;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.NotificationComposePage;
import de.derpeterson.browsertests.pages.NotificationInboxPage;
import de.derpeterson.browsertests.pages.UiActions;
import de.derpeterson.browsertests.pages.UserMenu;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
@Feature("Mitteilungen in Glockenvorschau, Postfach und Archiv")
public class NotificationInboxBrowserTest extends BrowserFixture {
  private String prepareRecipient() {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    AdminUsersPage users = new AdminUsersPage(browserPage);
    users.open();
    String email = "inbox-" + UUID.randomUUID() + "@example.test";
    users.createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);
    return email;
  }

  private void send(String recipient, String subject, String body) {
    NotificationComposePage compose = new NotificationComposePage(browserPage);
    compose.open();
    compose.select(recipient);
    compose.draft(subject, body);
    compose.send().click();
    compose.notice(uiTexts.getNotificationsSent());

    assertThat(compose.send()).isHidden();
  }

  @Test
  @DisplayName("NOTIFY-03: Vorschau und Inbox bewahren ungelesene Einträge bei Löschaktionen")
  @Description(
      """
      1. Drei eigene Nachrichten über das echte Versandformular senden, eine mit 120 Zeichen Betreff und 4000 Zeichen Inhalt.
      2. Empfänger am Smartphone anmelden und die Vorschau öffnen.
      3. Karten-Hover, Tastaturfokus und unabhängige Aktionen prüfen. In Vorschau und Inbox vollständige Details öffnen: weiterhin ungelesen; Inbox-Link nur aus der Vorschau.
      4. Lange Titel und Texte bleiben lesbar. Die Filter zeigen den tatsächlichen Lesestatus.
      5. Einen Eintrag ausdrücklich lesen; Sammellöschen entfernt nur diesen und erhält zwei ungelesene Einträge.
      6. Einzelnes X entfernt einen weiteren Eintrag ohne Detailöffnung; alle als gelesen markieren, Sammellöschen und persistente leere Inbox prüfen.
      Erwartet: Kein Sammellöschen in der Vorschau, kein Statuswechsel allein beim Öffnen, keine verlorenen ungelesenen Nachrichten.
      """)
  @Tag("component-follow-up")
  @Tag("metric-cards")
  @Tag("native-confirmations")
  void previewInboxFiltersAndDismissalPreserveUnreadItems() {
    String recipient = prepareRecipient();
    String prefix = "Layout " + UUID.randomUUID();
    String subject = (prefix + " Long subject ".repeat(12)).substring(0, 120);
    String body = "Lange Nachricht ÄÖÜ ".repeat(250).substring(0, 3999) + "!";
    send(recipient, prefix + " first", "First body");
    send(recipient, prefix + " second", "Second body");
    send(recipient, subject, body);
    try (BrowserActor touchBrowserActor = new BrowserActor(testBrowser, true)) {
      verifyPreviewOpensByTouch(touchBrowserActor, recipient, prefix + " second");
    }
    try (BrowserActor browserActor = new BrowserActor(testBrowser)) {
      browserActor.login(recipient, BrowserTestAccounts.USER_PASSWORD);
      new UserMenu(browserActor.browserPage).selectTestLanguage();
      browserActor.browserPage.setViewportSize(390, 844);
      NotificationInboxPage inbox = new NotificationInboxPage(browserActor.browserPage);
      inbox.open();

      verifyUnreadPreview(browserActor.browserPage, inbox, subject, body);
      verifyExplicitRead(browserActor.browserPage, inbox, subject, body);
      verifyInboxDeletion(browserActor.browserPage, inbox, prefix + " first", subject);
    }
    // Der privilegierte Header muss auch von der Inbox aus zum Adminbereich führen.
    NotificationInboxPage own = new NotificationInboxPage(browserPage);
    own.open();
    UserMenu userMenu = new UserMenu(browserPage);
    userMenu.open();
    browserPage
        .getByRole(
            AriaRole.BUTTON,
            new Page.GetByRoleOptions()
                .setName(uiTexts.getBaseManageApplicationButton())
                .setExact(true))
        .click();

    assertThat(browserPage).hasURL(urlPattern(ADMIN_ROUTE));
  }

  private void verifyUnreadPreview(
      Page recipientPage, NotificationInboxPage inbox, String subject, String body) {
    assertThat(recipientPage.locator("#notifications-inbox-total")).hasText("3");
    assertThat(recipientPage.locator("#notifications-inbox-unread-total")).hasText("3");

    assertThat(inbox.rows(inbox.inbox())).hasCount(3);
    inbox.openPreview();

    assertThat(inbox.rows(inbox.preview())).hasCount(3);
    Locator previewClose = inbox.button(inbox.preview(), uiTexts.getNotificationsClose());
    assertThat(previewClose).hasAccessibleName(uiTexts.getNotificationsClose());
    Locator previewRow = inbox.row(inbox.preview(), subject);
    assertLongTitleWrapsOnMobile(previewRow);
    assertSingleTabStopForOpening(previewRow);
    verifyPreviewHighlight(recipientPage, previewRow);
    assertPreviewDeleteCanBeCancelled(recipientPage, inbox, subject);
    inbox.openDetail(inbox.preview(), subject, body, true);
    assertDetailTextFits(inbox.dialog());
    inbox.closeDetail();
    inbox.filter(inbox.preview(), uiTexts.getNotificationsRead());

    assertThat(inbox.rows(inbox.preview())).hasCount(0);
    inbox.filter(inbox.preview(), uiTexts.getNotificationsUnread());

    assertThat(inbox.rows(inbox.preview())).hasCount(3);
    inbox.button(inbox.preview(), uiTexts.getNotificationsHistory()).click();
  }

  private void verifyPreviewOpensByTouch(
      BrowserActor touchBrowserActor, String recipientEmail, String subject) {
    touchBrowserActor.login(recipientEmail, BrowserTestAccounts.USER_PASSWORD);
    new UserMenu(touchBrowserActor.browserPage).selectTestLanguage();
    NotificationInboxPage inbox = new NotificationInboxPage(touchBrowserActor.browserPage);
    inbox.open();
    inbox.openPreview();
    Locator previewRow = inbox.row(inbox.preview(), subject);
    previewRow.locator(".cosmos-notification-preview-message").tap();
    assertThat(inbox.dialog().locator(".cosmos-notification-detail-title")).hasText(subject);
    inbox.closeDetail();
    previewRow.locator(".cosmos-notification-row-open").tap();
    assertThat(inbox.dialog().locator(".cosmos-notification-detail-title")).hasText(subject);
  }

  private void verifyPreviewHighlight(Page recipientPage, Locator previewRow) {
    Locator titleButton = previewRow.locator(".cosmos-notification-title");
    Locator markReadButton = previewRow.locator(".cosmos-notification-preview-mark-read");
    recipientPage.mouse().move(0, 0);
    String idleBackground =
        (String) previewRow.evaluate("row => getComputedStyle(row).backgroundColor");
    String idleTitleColor =
        (String) titleButton.evaluate("button => getComputedStyle(button).color");

    previewRow.locator(".cosmos-notification-preview-message").hover();
    assertThat(previewRow).not().hasCSS("background-color", idleBackground);
    assertThat(titleButton).not().hasCSS("color", idleTitleColor);
    markReadButton.hover();
    assertThat(previewRow).hasCSS("background-color", idleBackground);
    assertThat(titleButton).hasCSS("color", idleTitleColor);
    previewRow.locator(".cosmos-notification-preview-dismiss").hover();
    assertThat(previewRow).hasCSS("background-color", idleBackground);

    recipientPage.mouse().move(0, 0);
    markReadButton.press("Shift+Tab");
    assertThat(titleButton).isFocused();
    assertThat(previewRow).not().hasCSS("background-color", idleBackground);
    assertThat(titleButton).not().hasCSS("color", idleTitleColor);
  }

  private void verifyExplicitRead(
      Page recipientPage, NotificationInboxPage inbox, String subject, String body) {
    assertThat(inbox.inbox()).isVisible();
    assertThat(inbox.preview()).not().isVisible();
    assertLongTitleWrapsOnMobile(inbox.row(inbox.inbox(), subject));
    assertSingleTabStopForOpening(inbox.row(inbox.inbox(), subject));
    inbox.openDetail(inbox.inbox(), subject, body, false);

    assertThat(recipientPage.locator("#notifications-inbox-unread-total")).hasText("3");
    markReadFromDetailAndVerifyItStaysRead(inbox, subject);
    inbox.openPreview();
    inbox.filter(inbox.preview(), uiTexts.getNotificationsAll());
    assertThat(inbox.row(inbox.preview(), subject)).isVisible();
    Locator previewClose = inbox.button(inbox.preview(), uiTexts.getNotificationsClose());
    previewClose.focus();
    assertThat(previewClose).isFocused();
    previewClose.press("Enter");
    assertThat(inbox.preview()).not().isVisible();
  }

  private void verifyInboxDeletion(
      Page recipientPage, NotificationInboxPage inbox, String firstSubject, String readSubject) {
    assertThat(recipientPage.locator("#notifications-inbox-unread-total")).hasText("2");
    inbox.filter(inbox.inbox(), uiTexts.getNotificationsRead());

    assertThat(inbox.rows(inbox.inbox())).hasCount(1);
    inbox.filter(inbox.inbox(), uiTexts.getNotificationsAll());
    inbox.button(inbox.inbox(), uiTexts.getNotificationsDismissRead()).click();
    inbox.confirm();

    assertThat(inbox.rows(inbox.inbox())).hasCount(2);
    assertThat(inbox.row(inbox.inbox(), readSubject)).hasCount(0);
    assertThat(recipientPage.locator("#notifications-inbox-unread-total")).hasText("2");
    assertThat(inbox.button(inbox.inbox(), uiTexts.getNotificationsDismissRead())).isDisabled();
    inbox.openDetail(inbox.inbox(), firstSubject, "First body", false);
    inbox.button(inbox.dialog(), uiTexts.getNotificationsMoreActions()).click();
    recipientPage
        .locator(".cosmos-notification-detail-tools:visible .cosmos-notification-detail-delete")
        .click();
    inbox.confirm();

    assertThat(inbox.rows(inbox.inbox())).hasCount(1);
    assertThat(inbox.dialog()).hasCount(0);
    inbox.button(inbox.inbox(), uiTexts.getNotificationsMarkAll()).click();
    inbox.confirm();

    assertThat(recipientPage.locator("#notifications-inbox-unread-total")).hasText("0");
    assertThat(inbox.button(inbox.inbox(), uiTexts.getNotificationsMarkAll())).isDisabled();
    inbox.button(inbox.inbox(), uiTexts.getNotificationsDismissRead()).click();
    inbox.confirm();

    assertThat(inbox.rows(inbox.inbox())).hasCount(0);
    assertThat(inbox.inbox().locator(".cosmos-notification-empty"))
        .containsText(uiTexts.getNotificationsEmpty());
    recipientPage.reload();

    assertThat(recipientPage.locator("#notifications-inbox-total")).hasText("0");
  }

  private void assertLongTitleWrapsOnMobile(Locator row) {
    Locator titleLabel = row.locator(".cosmos-notification-title [part=label]");
    assertTrue(
        (boolean)
            titleLabel.evaluate(
                "label => label.offsetHeight > parseFloat(getComputedStyle(label).lineHeight)"),
        "Der lange Titel bricht neben den Werkzeugen um.");
  }

  private void assertSingleTabStopForOpening(Locator row) {
    Locator title = row.locator(".cosmos-notification-title");
    assertThat(row.locator(".cosmos-notification-row-open")).hasAttribute("tabindex", "-1");
    title.press("Tab");
    assertThat(
            row.getByRole(
                AriaRole.BUTTON,
                new Locator.GetByRoleOptions().setName(uiTexts.getNotificationsMarkRead() + ": ")))
        .isFocused();
  }

  private void assertDetailTextFits(Locator detail) {
    Locator body = detail.locator(".cosmos-notification-detail-body");
    assertThat(body).isVisible();
    assertTrue(
        (Boolean) body.evaluate("body => body.scrollWidth <= body.clientWidth + 1"),
        "Lange Nachrichtentexte dürfen horizontal nicht abgeschnitten werden.");
  }

  private void assertPreviewDeleteCanBeCancelled(
      Page recipientPage, NotificationInboxPage inbox, String subject) {
    Locator deleteButton =
        inbox.row(inbox.preview(), subject).locator(".cosmos-notification-preview-dismiss");
    assertThat(deleteButton).hasAccessibleName(uiTexts.getNotificationsDismiss() + ": " + subject);
    deleteButton.focus();
    assertThat(deleteButton).isFocused();
    deleteButton.press("Enter");
    Locator confirmation = recipientPage.locator("#notifications-preview-confirmation[opened]");
    Locator openedOverlay = confirmation.locator("vaadin-confirm-dialog-overlay[opened]");
    assertThat(openedOverlay.locator("[part~=overlay]")).isVisible();
    assertThat(openedOverlay).not().hasAttribute("opening", "");
    recipientPage.keyboard().press("Escape");
    assertThat(confirmation).hasCount(0);
    assertThat(inbox.row(inbox.preview(), subject)).isVisible();
  }

  private void markReadFromDetailAndVerifyItStaysRead(NotificationInboxPage inbox, String subject) {
    Locator detail = inbox.dialog();
    assertDetailTextFits(detail);
    Locator markReadButton = detail.locator(".cosmos-notification-detail-mark-read");
    markReadButton.click();
    inbox.confirm();
    assertThat(markReadButton).isHidden();
    inbox.closeDetail();

    inbox.row(inbox.inbox(), subject).locator(".cosmos-notification-row-open").click();
    assertThat(detail.locator(".cosmos-notification-detail-state"))
        .hasText(uiTexts.getNotificationsRead());
    assertThat(markReadButton).isHidden();
    assertDetailTextFits(detail);
    inbox.closeDetail();
  }

  @Test
  @DisplayName(
      "NOTIFY-04: Inbox-Pagination, Vorschaugrenze und Versandarchiv mit echten UI-Sendungen")
  @Description(
      """
      1. Elf Nachrichten über das Versandformular an ein eigenes Konto senden.
      2. Die fünf neuesten Einträge im Versandarchiv sehen, Details öffnen und weiterblättern.
      3. Empfänger-Inbox: zehn und eine Nachricht auf zwei Seiten ohne Dopplung; Seitengröße 20 zeigt alle elf.
      4. Suche findet einen Betreff, erfolglose Suche zeigt den hervorgehobenen Leerzustand; Rücksetzen erhält alle Einträge.
      5. Header-Vorschau begrenzt auf fünf Einträge; Sammellesen markiert alle elf und bleibt nach Reload erhalten.
      Erwartet: Echte persistente Pagination und Suche, Vorschaugrenze fünf, Sammellesen auch jenseits der sichtbaren Seite.
      """)
  @Tag("component-follow-up")
  @Tag("inbox-pagination")
  void paginationPreviewLimitAndSentArchive() {
    browserPage.setViewportSize(390, 844);
    String recipient = prepareRecipient();
    String prefix = "Pages " + UUID.randomUUID();
    for (int index = 0; index < 11; index++) {
      send(recipient, prefix + " item " + index, "Archive body " + index);
    }

    verifySentArchivePagination(prefix);
    try (BrowserActor browserActor = new BrowserActor(testBrowser)) {
      browserActor.login(recipient, BrowserTestAccounts.USER_PASSWORD);
      Page recipientBrowserPage = browserActor.browserPage;
      new UserMenu(recipientBrowserPage).selectTestLanguage();
      recipientBrowserPage.setViewportSize(390, 844);
      NotificationInboxPage inbox = new NotificationInboxPage(recipientBrowserPage);
      inbox.open();

      verifyInboxPaginationAndSearch(inbox, recipientBrowserPage, prefix);
      verifyPreviewBulkReadPersists(inbox, recipientBrowserPage);
    }
  }

  private void verifySentArchivePagination(String prefix) {
    Locator archive = browserPage.locator("#admin-notifications-sent");

    assertThat(archive.locator(".cosmos-notification-sent-row")).hasCount(5);
    Locator latest = archive.locator(".cosmos-notification-sent-row").first();

    assertThat(latest).containsText(prefix + " item 10");
    latest.locator(".cosmos-notification-sent-toggle").click();

    assertThat(latest.locator(".cosmos-notification-sent-details")).hasAttribute("opened", "");
    assertThat(latest.locator(".cosmos-notification-sent-body")).hasText("Archive body 10");
    archive
        .getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions()
                .setName(uiTexts.getAdminUsersPaginationNextPage())
                .setExact(true))
        .click();

    assertThat(archive.locator(".cosmos-notification-sent-row").first())
        .containsText(prefix + " item 5");
  }

  private void verifyInboxPaginationAndSearch(
      NotificationInboxPage inbox, Page recipientBrowserPage, String prefix) {
    assertThat(inbox.rows(inbox.inbox())).hasCount(10);
    assertThat(recipientBrowserPage.locator("#notifications-inbox-total")).hasText("11");
    inbox.button(inbox.inbox(), uiTexts.getNotificationsNext()).click();

    assertThat(inbox.rows(inbox.inbox())).hasCount(1);
    assertThat(inbox.row(inbox.inbox(), prefix + " item 0")).hasCount(1);
    assertThat(inbox.button(inbox.inbox(), uiTexts.getNotificationsNext())).isDisabled();
    inbox.pageSize(inbox.inbox(), "20");
    assertThat(inbox.rows(inbox.inbox())).hasCount(11);
    Locator pageSize = recipientBrowserPage.locator("#notifications-inbox-page-size");
    pageSize.locator("[part~=toggle-button]").click();
    assertThat(
            recipientBrowserPage.getByRole(
                AriaRole.OPTION, new Page.GetByRoleOptions().setName("20").setExact(true)))
        .hasAttribute("selected", "");
    pageSize.locator("input").press("Escape");
    inbox.search(prefix + " item 10");

    assertThat(inbox.rows(inbox.inbox())).hasCount(1);
    inbox.filter(inbox.inbox(), uiTexts.getNotificationsRead());

    assertThat(inbox.rows(inbox.inbox())).hasCount(0);
    inbox.filter(inbox.inbox(), uiTexts.getNotificationsUnread());

    assertThat(inbox.rows(inbox.inbox())).hasCount(1);
    inbox.filter(inbox.inbox(), uiTexts.getNotificationsAll());

    assertThat(inbox.rows(inbox.inbox())).hasCount(1);
    inbox.search("no-result-" + UUID.randomUUID());

    assertThat(inbox.rows(inbox.inbox())).hasCount(0);
    assertThat(inbox.inbox().locator(".cosmos-notification-empty"))
        .containsText(uiTexts.getNotificationsSearchEmpty());
    inbox.search("");

    assertThat(inbox.rows(inbox.inbox())).hasCount(11);
  }

  private void verifyPreviewBulkReadPersists(
      NotificationInboxPage inbox, Page recipientBrowserPage) {
    inbox.openPreview();

    assertThat(inbox.rows(inbox.preview())).hasCount(5);
    inbox.button(inbox.preview(), uiTexts.getNotificationsMarkAll()).click();
    inbox.confirm();

    assertThat(inbox.button(inbox.preview(), uiTexts.getNotificationsMarkAll())).isDisabled();
    inbox.button(inbox.preview(), uiTexts.getNotificationsHistory()).click();

    assertThat(recipientBrowserPage.locator("#notifications-inbox-unread-total")).hasText("0");
    recipientBrowserPage.reload();

    assertThat(recipientBrowserPage.locator("#notifications-inbox-unread-total")).hasText("0");
    assertThat(recipientBrowserPage.locator("#notifications-inbox-total")).hasText("11");
  }

  @Test
  @DisplayName("NOTIFY-05: Sammellesen erfordert eine ausdrückliche Bestätigung")
  @Tag("confirmation-dialog")
  @Description(
      """
      Zwei Nachrichten über das Versandformular senden. Das Abbrechen in Inbox und Vorschau
      erhält beide ungelesenen Nachrichten. In der Vorschau sind Schließen und beide Aktionen per
      Tastatur erreichbar. Ausdrückliches Bestätigen speichert den Lesestatus.
      """)
  void markAllRequiresExplicitConfirmation() {
    String recipientEmail = prepareRecipient();
    send(recipientEmail, "Confirmation first", "First unread notification");
    send(recipientEmail, "Confirmation second", "Second unread notification");

    try (BrowserActor recipientBrowserActor = new BrowserActor(testBrowser)) {
      Page recipientBrowserPage = recipientBrowserActor.browserPage;
      recipientBrowserActor.login(recipientEmail, BrowserTestAccounts.USER_PASSWORD);
      new UserMenu(recipientBrowserPage).selectTestLanguage();
      recipientBrowserPage.setViewportSize(390, 844);
      NotificationInboxPage notificationInboxPage = new NotificationInboxPage(recipientBrowserPage);
      notificationInboxPage.open();

      Locator confirmation = recipientBrowserPage.locator(".portal-confirmation-dialog[opened]");
      Locator inboxAction =
          notificationInboxPage.button(
              notificationInboxPage.inbox(), uiTexts.getNotificationsMarkAll());
      openMarkAllConfirmation(recipientBrowserPage, inboxAction, confirmation);
      confirmation.locator("vaadin-button[id$='-cancel']").click();
      assertConfirmationCancelled(recipientBrowserPage, inboxAction);

      notificationInboxPage.openPreview();
      Locator previewAction =
          notificationInboxPage.button(
              notificationInboxPage.preview(), uiTexts.getNotificationsMarkAll());
      openMarkAllConfirmation(recipientBrowserPage, previewAction, confirmation);
      assertThat(confirmation.locator(".cosmos-panel-title"))
          .hasText(uiTexts.getNotificationsMarkAll());

      Locator close = confirmation.locator(".cosmos-overlay-close");
      Locator cancel = confirmation.locator("vaadin-button[id$='-cancel']");
      Locator confirm = confirmation.locator("vaadin-button[id$='-submit']");
      assertThat(close).isFocused();
      close.press("Tab");
      assertThat(cancel).isFocused();
      cancel.press("Tab");
      assertThat(confirm).isFocused();
      confirm.press("Shift+Tab");
      assertThat(cancel).isFocused();
      cancel.press("Shift+Tab");
      assertThat(close).isFocused();
      close.press("Enter");
      assertConfirmationCancelled(recipientBrowserPage, previewAction);

      openMarkAllConfirmation(recipientBrowserPage, previewAction, confirmation);
      recipientBrowserPage.keyboard().press("Escape");
      assertConfirmationCancelled(recipientBrowserPage, previewAction);

      openMarkAllConfirmation(recipientBrowserPage, previewAction, confirmation);
      recipientBrowserPage.mouse().click(2, 2);
      assertConfirmationCancelled(recipientBrowserPage, previewAction);

      notificationInboxPage
          .button(notificationInboxPage.preview(), uiTexts.getNotificationsMarkAll())
          .click();
      notificationInboxPage.confirm();
      assertThat(
              notificationInboxPage.button(
                  notificationInboxPage.preview(), uiTexts.getNotificationsMarkAll()))
          .isDisabled();
      recipientBrowserPage.reload();
      assertThat(recipientBrowserPage.locator("#notifications-inbox-unread-total")).hasText("0");
      assertThat(recipientBrowserPage.locator("#notifications-inbox-total")).hasText("2");
    }
  }

  private void assertConfirmationCancelled(
      Page recipientBrowserPage, Locator markAllButtonLocator) {
    assertThat(recipientBrowserPage.locator(".portal-confirmation-dialog[opened]")).hasCount(0);
    assertThat(recipientBrowserPage.locator("#notifications-inbox-unread-total")).hasText("2");
    assertThat(markAllButtonLocator).isEnabled();
  }

  private void openMarkAllConfirmation(
      Page recipientBrowserPage, Locator markAllButtonLocator, Locator confirmationDialogLocator) {
    UiActions.complete(recipientBrowserPage, markAllButtonLocator::click);
    assertThat(confirmationDialogLocator.locator("[part~='overlay']").first()).isVisible();
    recipientBrowserPage.waitForCondition(() ->
        (Boolean)
            confirmationDialogLocator.evaluate(
                "dialog => !dialog.hasAttribute('opening') && !dialog.hasAttribute('closing')"));
  }
}
