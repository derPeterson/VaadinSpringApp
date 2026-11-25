package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.KeyboardModifier;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.pages.AdminUserDialog;
import de.derpeterson.browsertests.pages.AdminUsersPage;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.NotificationComposePage;
import de.derpeterson.browsertests.pages.UiActions;
import de.derpeterson.browsertests.pages.UserMenu;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Empfängerauswahl in der Vorschau und je gesendeter Mitteilung prüfen. */
@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
public class AvatarGroupBrowserTest extends BrowserFixture {
  @Test
  void historyKeepsTheOriginalCountAndOnlyShowsAvailableRecipientsForThatMessage() {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    AdminUsersPage users = new AdminUsersPage(browserPage);
    String retainedEmail = "history-retained-" + UUID.randomUUID() + "@example.test";
    String deletedEmail = "history-deleted-" + UUID.randomUUID() + "@example.test";
    String otherEmail = "history-other-" + UUID.randomUUID() + "@example.test";
    for (String email : List.of(retainedEmail, deletedEmail, otherEmail)) {
      users.createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);
    }
    NotificationComposePage compose = new NotificationComposePage(browserPage);
    compose.open();
    compose.select(retainedEmail);
    compose.select(deletedEmail, 2);
    compose.draft("History recipients A", "First notification");
    compose.send().click();
    compose.notice(uiTexts.getNotificationsSent());
    assertThat(compose.title()).hasValue("");
    compose.recipients().locator("[part~='clear-button']").click();
    compose.assertSelectedRecipients(0);
    compose.select(otherEmail);
    compose.draft("History recipients B", "Second notification");
    compose.send().click();
    compose.notice(uiTexts.getNotificationsSent());
    assertThat(compose.title()).hasValue("");

    users.open();
    users.openEdit(deletedEmail).requestDelete().confirm();
    compose.open();
    Locator row =
        browserPage
            .locator(".cosmos-notification-sent-row")
            .filter(new Locator.FilterOptions().setHasText("History recipients A"));
    Locator avatarGroup = row.locator(".cosmos-notification-sent-avatar-group");
    avatarGroup.focus();
    avatarGroup.press("Enter");
    Locator recipients = browserPage.locator("vaadin-popover.cosmos-recipient-popover[opened]");
    assertThat(recipients).containsText(uiTexts.getNotificationsHistoryRecipients(2));
    assertThat(recipients).containsText(uiTexts.getNotificationsHistoryRecipientsUnavailable(1));
    assertThat(
            recipients
                .getByRole(AriaRole.BUTTON)
                .filter(new Locator.FilterOptions().setHasText(retainedEmail)))
        .isVisible();
    assertThat(recipients).not().containsText(deletedEmail);
    assertThat(recipients).not().containsText(otherEmail);
    recipients.locator(".cosmos-overlay-close").click();

    try (BrowserContext phoneContext =
        testBrowser.newContext(
            new Browser.NewContextOptions()
                .setBaseURL(System.getProperty("browser.tests.baseUrl"))
                .setStorageState(browserContext.storageState())
                .setLocale(uiTexts.browserLocale())
                .setViewportSize(390, 844)
                .setIsMobile(true)
                .setHasTouch(true))) {
      Page phone = phoneContext.newPage();
      new NotificationComposePage(phone).open();
      Locator secondRow =
          phone
              .locator(".cosmos-notification-sent-row")
              .filter(new Locator.FilterOptions().setHasText("History recipients B"));
      secondRow.locator(".cosmos-notification-sent-avatar-group").tap();
      Locator phoneRecipients = phone.locator("vaadin-popover.cosmos-recipient-popover[opened]");
      assertThat(phoneRecipients).containsText(uiTexts.getNotificationsHistoryRecipients(1));
      phoneRecipients.getByRole(AriaRole.TEXTBOX).fill(otherEmail);
      assertThat(phoneRecipients.locator(".cosmos-recipient-button")).containsText(otherEmail);
      assertThat(phoneRecipients).not().containsText(retainedEmail);
    }
  }

  @Test
  void recipientAvatarGroupOpensSearchablePreviewWithoutSending() {
    LoginPage loginPage = new LoginPage(browserPage);
    loginPage.open();
    loginPage.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    browserPage.setViewportSize(390, 844);
    List<String> recipientEmails = createRecipients();
    NotificationComposePage composePage = new NotificationComposePage(browserPage);
    composePage.open();
    // Frühere Fälle desselben Workers dürfen Versandeinträge hinterlassen; die Vorschau
    // darf keinen weiteren erzeugen.
    int sentRowCountBeforePreview = browserPage.locator(".cosmos-notification-sent-row").count();

    int selectedRecipientCount = 0;
    for (int recipientCount : new int[] {1, 2, 5, 6, 7}) {
      while (selectedRecipientCount < recipientCount) {
        String email = recipientEmails.get(selectedRecipientCount++);
        composePage.recipients().locator("input").fill(email);
        browserPage
            .getByRole(AriaRole.OPTION)
            .filter(new Locator.FilterOptions().setHasText(email))
            .click();
        composePage.recipients().locator("input").press("Escape");
        composePage.assertSelectedRecipients(selectedRecipientCount);
      }
      composePage.draft("Avatar Group", "Empfängervorschau / Recipient preview");
      Locator recipientAvatarGroupLocator =
          browserPage.locator("#admin-notifications-recipient-avatars");
      Locator individualAvatarLocators =
          recipientAvatarGroupLocator.locator(":scope > vaadin-avatar:not([slot]):visible");
      Locator overflowAvatarLocator =
          recipientAvatarGroupLocator.locator("vaadin-avatar[slot='overflow']");
      assertThat(individualAvatarLocators).hasCount(recipientCount <= 6 ? recipientCount : 5);
      String recipientCountLabel =
          recipientCount == 1
              ? uiTexts.getNotificationsAvatarGroupOneRecipient()
              : uiTexts
                  .getNotificationsAvatarGroupManyRecipients()
                  .replace("{count}", Integer.toString(recipientCount));
      assertThat(recipientAvatarGroupLocator).hasAttribute("aria-label", recipientCountLabel);
      assertThat(recipientAvatarGroupLocator).hasAttribute("role", "button");
      assertThat(recipientAvatarGroupLocator).hasAttribute("aria-haspopup", "dialog");
      if (recipientCount <= 6) {
        assertThat(overflowAvatarLocator).not().isVisible();
      } else {
        assertThat(overflowAvatarLocator).hasJSProperty("abbr", "+" + (recipientCount - 5));
      }
      assertThat(composePage.previewHeading()).isFocused();
      browserPage.keyboard().press("Tab");
      assertThat(recipientAvatarGroupLocator).isFocused();
      recipientAvatarGroupLocator.press("Enter");
      assertRecipientListFitsVisibleRows(recipientCount);
      verifyRecipientPopover(recipientEmails.get(recipientCount - 1));
      closeRecipientPopoverAndAssertSendEnabled(composePage, recipientAvatarGroupLocator);

      if (recipientCount == 2) {
        individualAvatarLocators.first().click();
        verifySelectionPersistsAcrossSearches(recipientEmails.get(0), recipientEmails.get(1));
        browserPage.mouse().click(1, 1);
        assertRecipientPopoverClosed(composePage, recipientAvatarGroupLocator);
      }
      if (recipientCount == 7) {
        overflowAvatarLocator.click();
        verifyRecipientPopover(recipientEmails.getFirst());
        verifyScrollableRecipientSelection(recipientEmails.getFirst(), recipientEmails.getLast());
        Locator closeButton =
            browserPage.locator("#admin-notifications-preview-recipients .cosmos-overlay-close");
        assertThat(closeButton).hasAccessibleName(uiTexts.getNotificationsClose());
        closeButton.focus();
        assertThat(closeButton).isFocused();
        closeButton.press("Enter");
        assertRecipientPopoverClosed(composePage, recipientAvatarGroupLocator);
      }
      composePage.editDraft().click();
      composePage.assertSelectedRecipients(recipientCount);
    }
    assertThat(browserPage.locator(".cosmos-notification-sent-row"))
        .hasCount(sentRowCountBeforePreview);
  }

  private void assertRecipientListFitsVisibleRows(int recipientCount) {
    Locator recipientList = browserPage.locator("#admin-notifications-recipient-list");
    Locator firstRecipient = recipientList.locator(".cosmos-recipient-button:visible").first();
    assertThat(firstRecipient).isVisible();
    boolean scrollable =
        (Boolean) recipientList.evaluate("list => list.scrollHeight > list.clientHeight + 1");
    assertEquals(recipientCount > 5, scrollable, "Die Liste scrollt ab dem sechsten Empfänger.");
  }

  private void verifySelectionPersistsAcrossSearches(String firstEmail, String secondEmail) {
    Locator recipientPopover = browserPage.locator("#admin-notifications-preview-recipients");
    Locator searchInput = recipientPopover.locator("#admin-notifications-recipient-search input");
    Locator recipientRows = recipientPopover.locator(".cosmos-recipient-button:visible");
    Locator firstRow = recipientRows.filter(new Locator.FilterOptions().setHasText(firstEmail));
    Locator secondRow = recipientRows.filter(new Locator.FilterOptions().setHasText(secondEmail));

    searchInput.fill(firstEmail);
    assertThat(recipientRows).hasCount(1);
    assertThat(firstRow).isVisible();
    searchInput.fill("Ada Berg");
    assertThat(recipientRows).hasCount(2);
    firstRow.focus();
    assertThat(firstRow).isFocused();
    UiActions.complete(browserPage, () -> firstRow.press("Enter"));
    assertThat(firstRow).hasAttribute("aria-pressed", "true");
    assertThat(secondRow).hasAttribute("aria-pressed", "false");

    searchInput.fill("no-matching-recipient");
    assertThat(recipientPopover.locator(".cosmos-recipient-empty"))
        .containsText(uiTexts.getNotificationsRecipientSearchEmpty());
    assertThat(recipientRows).hasCount(0);
    searchInput.clear();
    assertThat(firstRow).hasAttribute("aria-pressed", "true");
    secondRow.press("Space");
    assertThat(firstRow).hasAttribute("aria-pressed", "false");
    assertThat(secondRow).hasAttribute("aria-pressed", "true");
    secondRow.click(new Locator.ClickOptions().setModifiers(List.of(KeyboardModifier.CONTROL)));
    assertThat(secondRow).hasAttribute("aria-pressed", "false");
  }

  private void verifyScrollableRecipientSelection(String firstEmail, String lastEmail) {
    Locator recipientList = browserPage.locator("#admin-notifications-recipient-list");
    Locator recipientButtons = recipientList.locator(".cosmos-recipient-button");
    Locator firstRecipient =
        recipientButtons.filter(new Locator.FilterOptions().setHasText(firstEmail));
    Locator lastRecipient =
        recipientButtons.filter(new Locator.FilterOptions().setHasText(lastEmail));
    firstRecipient.click();
    assertThat(firstRecipient).hasAttribute("aria-pressed", "true");

    lastRecipient.scrollIntoViewIfNeeded();

    assertTrue((Boolean) recipientList.evaluate("list => list.scrollTop > 0"));
    assertThat(firstRecipient).hasAttribute("aria-pressed", "true");
    lastRecipient.click(new Locator.ClickOptions().setModifiers(List.of(KeyboardModifier.CONTROL)));
    assertThat(lastRecipient).hasAttribute("aria-pressed", "true");
    firstRecipient.scrollIntoViewIfNeeded();
    assertThat(firstRecipient).hasAttribute("aria-pressed", "false");
    assertThat(lastRecipient).hasAttribute("aria-pressed", "true");
  }

  private void verifyRecipientPopover(String emailAddress) {
    Locator recipientPopoverLocator =
        browserPage.locator("#admin-notifications-preview-recipients");
    Locator searchInputLocator =
        recipientPopoverLocator.locator("#admin-notifications-recipient-search input");
    assertThat(recipientPopoverLocator).hasAttribute("opened", "");
    assertThat(searchInputLocator).isFocused();
    assertThat(browserPage.locator("vaadin-avatar-group-menu:visible")).hasCount(0);

    Locator popoverFrameLocator = recipientPopoverLocator.locator("[part~='overlay']");
    assertTrue(popoverFrameLocator.boundingBox().x >= 0);
    assertTrue(
        popoverFrameLocator.boundingBox().x + popoverFrameLocator.boundingBox().width
            <= browserPage.viewportSize().width + 1);
    searchInputLocator.fill(emailAddress);
    Locator recipientButtonLocator =
        recipientPopoverLocator.locator(".cosmos-recipient-button:visible");
    assertThat(recipientButtonLocator).hasCount(1);
    assertThat(recipientButtonLocator).containsText(emailAddress);
    searchInputLocator.clear();
  }

  private void closeRecipientPopoverAndAssertSendEnabled(
      NotificationComposePage composePage, Locator recipientAvatarGroupLocator) {
    browserPage.keyboard().press("Escape");
    assertRecipientPopoverClosed(composePage, recipientAvatarGroupLocator);
  }

  private void assertRecipientPopoverClosed(
      NotificationComposePage composePage, Locator recipientAvatarGroupLocator) {
    assertThat(browserPage.locator("#admin-notifications-preview-recipients"))
        .not()
        .hasAttribute("opened", "");
    assertThat(recipientAvatarGroupLocator).isFocused();
    assertThat(composePage.send()).isEnabled();
  }

  private List<String> createRecipients() {
    String[][] recipientNames = {
      {"Ada", "Berg"}, {"Ada", "Berg"}, {"Cem", "Lang"},
      {"Dana", "Roth"}, {"Emil", "Wolf"}, {"Fara", "Jung"},
      {"Gina", "Koch"}
    };
    List<String> recipientEmails = new ArrayList<>();
    AdminUsersPage usersPage = new AdminUsersPage(browserPage);
    for (String[] recipientName : recipientNames) {
      String email = "avatars-" + UUID.randomUUID() + "@example.test";
      usersPage.open();
      AdminUserDialog userDialog = usersPage.openCreate();
      userDialog.fillNewUser(email, BrowserTestAccounts.USER_PASSWORD, true, false);
      userDialog.firstName().fill(recipientName[0]);
      userDialog.lastName().fill(recipientName[1]);
      userDialog.save();
      usersPage.verifyCreatedAccount(email, recipientName[0] + " " + recipientName[1]);
      recipientEmails.add(email);
    }
    return recipientEmails;
  }
}
