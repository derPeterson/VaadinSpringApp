package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.Route;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.BoundingBox;
import com.microsoft.playwright.options.FilePayload;
import com.microsoft.playwright.options.ForcedColors;
import com.microsoft.playwright.options.KeyboardModifier;
import com.microsoft.playwright.options.ViewportSize;
import com.microsoft.playwright.options.WaitUntilState;
import de.derpeterson.app.config.AdminConfigGroup;
import de.derpeterson.browsertests.BrowserActor;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.BrowserTestRunner;
import de.derpeterson.browsertests.PersistentBrowserActor;
import de.derpeterson.browsertests.i18n.UiTexts;
import de.derpeterson.browsertests.mail.MailpitInbox;
import de.derpeterson.browsertests.pages.ActionGridChecks;
import de.derpeterson.browsertests.pages.AdminConfigurationPage;
import de.derpeterson.browsertests.pages.AdminUserDialog;
import de.derpeterson.browsertests.pages.AdminUsersPage;
import de.derpeterson.browsertests.pages.CosmosFollowUpChecks;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.NotificationInboxPage;
import de.derpeterson.browsertests.pages.RichEditorInput;
import de.derpeterson.browsertests.pages.TwoFactorPage;
import de.derpeterson.browsertests.pages.UiActions;
import de.derpeterson.browsertests.pages.UserMenu;
import io.qameta.allure.Description;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
public class TwoFactorBrowserTest extends BrowserFixture {
  @Test
  @Tag("editor-regression")
  @DisplayName("EDITOR-10: Entwurfsspeicher pro Konto beantragen, freigeben und erneut nutzen")
  void draftStorageReleaseFromLimitFreesOnlyTheRequestersAttachments() {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    String email = "draft-release-" + UUID.randomUUID() + "@example.test";
    new AdminUsersPage(browserPage).createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);
    AdminConfigurationPage configuration = new AdminConfigurationPage(browserPage);
    configuration.open(AdminConfigGroup.IMAGE_UPLOADS);
    List<String> limitLabels =
        List.of(
            uiTexts.getAdminConfigMessageDraftBudgetFactor(),
            uiTexts.getAdminConfigMessageImageCount(),
            uiTexts.getAdminConfigMessageImageLimit(),
            uiTexts.getAdminConfigMessageFileLimit());
    List<String> previousLimits = limitLabels.stream().map(configuration::value).toList();
    configuration.enter(uiTexts.getAdminConfigMessageDraftBudgetFactor(), "1");
    configuration.enter(uiTexts.getAdminConfigMessageImageCount(), "2");
    configuration.enter(uiTexts.getAdminConfigMessageImageLimit(), "5");
    configuration.enter(uiTexts.getAdminConfigMessageFileLimit(), "25");
    configuration.save();

    try (BrowserActor requester = new BrowserActor(testBrowser, true);
        BrowserActor administrator = new BrowserActor(testBrowser);
        Page unrelatedDraft = browserContext.newPage()) {
      unrelatedDraft.navigate("/admin?section=notifications");
      attachToTicket(
          unrelatedDraft,
          unrelatedDraft.locator("#admin-notifications-body"),
          new FilePayload("kept.txt", "text/plain", new byte[] {66}));
      requester.login(email, BrowserTestAccounts.USER_PASSWORD);
      new UserMenu(requester.browserPage).selectTestLanguage();
      administrator.loginAdmin(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
      Page openDraft = requester.browserPage;
      openDraft.navigate("/recovery-help");
      byte[] draftBytes = new byte[20 * 1_048_576];
      Arrays.fill(draftBytes, (byte) 'A');
      FilePayload retainedFile = new FilePayload("draft.txt", "text/plain", draftBytes);
      attachToTicket(openDraft, openDraft.locator("#support-reply"), retainedFile);
      reloadWithPendingDraftRestore(openDraft);
      Locator openAttachments = RichEditorInput.openSavedAttachments(openDraft.locator("body"));
      assertThat(openAttachments.getByText("draft.txt")).isVisible();
      Locator attachmentRow =
          openAttachments
              .locator(".cosmos-message-attachment-row")
              .filter(new Locator.FilterOptions().setHasText("draft.txt"));
      attachmentRow
          .getByRole(
              AriaRole.BUTTON,
              new Locator.GetByRoleOptions().setName(uiTexts.getNotificationsMoreActions() + " · "))
          .click();
      Download restored =
          openDraft.waitForDownload(() ->
              openDraft
                  .locator(".cosmos-message-attachment-menu:visible")
                  .getByText(uiTexts.getMessageImageDownload())
                  .click());
      assertEquals("draft.txt", restored.suggestedFilename());

      try (Page nextDraft = requester.browserContext.newPage()) {
        nextDraft.navigate("/recovery-help");
        attachToTicket(nextDraft, nextDraft.locator("#support-reply"), retainedFile);
        requestDraftStorageRelease(nextDraft, retainedFile);
        assertThat(nextDraft.getByText(uiTexts.getDraftStorageRequestCreated())).isVisible();
        requestDraftStorageRelease(nextDraft, retainedFile);
        assertThat(nextDraft.getByText(uiTexts.getDraftStorageRequestAlreadyOpen())).isVisible();

        Page support = administrator.browserPage;
        support.navigate("/admin?section=support&tab=draft_storage");
        assertThat(
                support
                    .locator("#support-ticket-categories")
                    .getByRole(
                        AriaRole.TAB,
                        new Locator.GetByRoleOptions().setName(uiTexts.getDraftStorageCategory())))
            .hasAttribute("aria-selected", "true");
        Locator requestRow =
            support
                .locator("#support-ticket-grid")
                .getByText(
                    uiTexts.getDraftStorageRequestSubject(),
                    new Locator.GetByTextOptions().setExact(true))
                .first();
        requestRow.click();
        String ticketLabel =
            support.locator("#support-ticket-panel .support-ticket-number").innerText().strip();
        String ticketNumber = ticketLabel.substring(ticketLabel.indexOf('#'));
        UiActions.complete(support, () -> support.locator("#support-claim").click());
        assertThat(support.locator("#support-close")).isDisabled();
        support.locator("#support-draft-storage-action").click();
        assertThat(support.locator("#support-draft-storage-release-submit"))
            .hasText(uiTexts.getDraftStorageReleaseConfirm());
        UiActions.complete(
            support, () -> support.locator("#support-draft-storage-release-submit").click());
        assertThat(support.locator("[data-event='DRAFT_STORAGE_RELEASED']"))
            .containsText(uiTexts.getDraftStorageReleasedTitle());
        assertThat(openDraft.getByText("draft.txt", new Page.GetByTextOptions().setExact(true)))
            .isHidden();
        assertThat(unrelatedDraft.getByText("kept.txt", new Page.GetByTextOptions().setExact(true)))
            .isVisible();
        UiActions.complete(support, () -> support.locator("#support-close").click());

        browserPage.navigate("/admin?section=configuration&group=image_uploads");
        browserPage
            .locator("#admin-uploads-tabs")
            .getByRole(
                AriaRole.TAB,
                new Locator.GetByRoleOptions().setName(uiTexts.getAdminQueueCleanupAssistantsTab()))
            .click();
        browserPage
            .locator(
                "#admin-attachment-cleanup .admin-queue-cleanup-history-details > vaadin-details-summary")
            .click();
        assertThat(browserPage.getByText(uiTexts.getDraftStorageRunOnRequest())).isVisible();
        browserPage
            .locator("#admin-attachment-cleanup [data-cleanup-ticket='" + ticketNumber + "']")
            .click();
        Locator accountPopover =
            browserPage.locator("vaadin-popover.admin-user-activity-popover[opened]");
        assertThat(accountPopover).containsText(email);
        accountPopover
            .getByRole(
                AriaRole.LINK,
                new Locator.GetByRoleOptions()
                    .setName(uiTexts.getSupportTicketNumber(ticketNumber)))
            .click();
        assertThat(browserPage.locator("[data-event='DRAFT_STORAGE_RELEASED']")).isVisible();
        attachToTicket(nextDraft, nextDraft.locator("#support-reply"), retainedFile);
        // Der Wiederherstellungsbereich lässt den Zugriff auf das Portal erst nach Anmeldung zu.
        try (BrowserActor signedInRequester = new BrowserActor(testBrowser, true)) {
          signedInRequester.login(email, BrowserTestAccounts.USER_PASSWORD);
          NotificationInboxPage inbox = new NotificationInboxPage(signedInRequester.browserPage);
          inbox.open();
          assertThat(inbox.row(inbox.inbox(), uiTexts.getDraftStorageReleasedTitle())).isVisible();
        }
      }
    } finally {
      configuration.open(AdminConfigGroup.IMAGE_UPLOADS);
      for (int index = 0; index < limitLabels.size(); index++) {
        configuration.enter(limitLabels.get(index), previousLimits.get(index));
      }
      configuration.save();
    }
  }

  private static void reloadWithPendingDraftRestore(Page page) {
    AtomicReference<Route> pendingRestore = new AtomicReference<>();
    Consumer<Route> interceptFirstRestore =
        route -> {
          String body = route.request().postData();
          if (body == null
              || !body.contains("\"resumeDraft\"")
              || !pendingRestore.compareAndSet(null, route)) {
            route.resume();
          }
        };
    page.route("**/*", interceptFirstRestore);
    try {
      page.reload(new Page.ReloadOptions().setWaitUntil(WaitUntilState.DOMCONTENTLOADED));
      page.waitForCondition(() -> pendingRestore.get() != null);
      page.reload();
    } finally {
      page.unroute("**/*", interceptFirstRestore);
    }
  }

  private void requestDraftStorageRelease(Page draft, FilePayload file) {
    Locator field = draft.locator("#support-reply");
    draft
        .waitForFileChooser(() -> RichEditorInput.toolbar(field, "cosmosattachimage").click())
        .setFiles(file);
    Locator notification =
        draft
            .locator("vaadin-notification-card:not([closing])")
            .filter(new Locator.FilterOptions().setHasText(uiTexts.getMessageFileDraftQuota()));
    assertThat(notification).isVisible();
    notification
        .getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions()
                .setName(uiTexts.getDraftStorageRequestAction())
                .setExact(true))
        .click();
    assertThat(draft.getByText(uiTexts.getDraftStorageRequestWarning())).isVisible();
    UiActions.complete(draft, () -> draft.locator("#draft-storage-request-submit").click());
  }

  @Test
  @Tag("editor-regression")
  @DisplayName("EDITOR-02: Ticketantwort am Smartphone in beiden Schreibansichten bearbeiten")
  void mobileRecoveryReplyRetainsItsFormattingAndTicketLink() throws IOException {
    LoginPage administrator = new LoginPage(browserPage);
    administrator.open();
    administrator.signIn(
        BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    String email = "editor-recovery-" + UUID.randomUUID() + "@example.test";
    new AdminUsersPage(browserPage).createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);

    try (BrowserActor requester = new BrowserActor(testBrowser, true)) {
      Page phone = requester.browserPage;
      requester.login(email, BrowserTestAccounts.USER_PASSWORD);
      phone.navigate("/account?section=security&tab=portal");
      phone.locator("#account-two-factor-setup").tap();
      phone.locator("#two-factor-password input").fill(BrowserTestAccounts.USER_PASSWORD);
      phone.locator("#two-factor-submit").tap();
      TwoFactorPage.enrollCurrent(phone, email);
      assertThat(phone).hasURL(Pattern.compile(".*/account\\?section=security&tab=portal$"));
      new UserMenu(phone).selectTestLanguage();
      new UserMenu(phone).signOut();
      new LoginPage(phone).signInFirstFactor(email, BrowserTestAccounts.USER_PASSWORD);
      TwoFactorPage.openLoginHelp(phone);
      phone.locator("#two-factor-help").tap();

      Locator field = phone.locator("#support-reply");
      Locator body = RichEditorInput.body(field);
      body.fill("Synthetic recovery request");
      Locator fullscreen = RichEditorInput.toolbar(field, "cosmosfullscreen");
      fullscreen.tap();
      Locator uploadPanel = phone.locator(".support-user-editor .cosmos-message-attachments");
      uploadPanel.locator(".cosmos-message-attachments-summary").tap();
      byte[] publicPdf = "%PDF-1.7\n% recovery test\n".getBytes(StandardCharsets.US_ASCII);
      attachToTicket(phone, field, new FilePayload("recovery.pdf", "application/pdf", publicPdf));
      String longFilename = "Recovery details for the affected device ".repeat(5).strip() + ".txt";
      byte[] publicText = "Public recovery details".getBytes(StandardCharsets.UTF_8);
      attachToTicket(phone, field, new FilePayload(longFilename, "text/plain", publicText));
      String imageFilename = "Screenshot from second device 2026-11-27.png";
      body.tap();
      RichEditorInput.dropFiles(
          body, List.of(RichEditorInput.attachmentImage(imageFilename, "png", 0x885522)));
      Locator draftImage = body.locator("img");
      assertThat(draftImage).isVisible();
      String imagePath = draftImage.getAttribute("src");
      fullscreen.tap();
      assertThat(field.locator("[data-editor-fullscreen]")).hasCount(0);
      UiActions.complete(phone, () -> phone.locator("#support-create").tap());
      Locator ownTicket =
          phone
              .locator("#support-ticket-grid .support-user-ticket-button")
              .filter(new Locator.FilterOptions().setHasText(Pattern.compile("#[0-9]+")));
      assertThat(ownTicket).hasCount(1);
      String ticketNumber = ownTicket.getByText(Pattern.compile("^#[0-9]+$")).innerText();
      if (!"true".equals(ownTicket.getAttribute("aria-pressed"))) {
        UiActions.complete(phone, ownTicket::tap);
      }
      Locator initialMessage =
          phone
              .locator(".support-message-thread .support-message")
              .filter(new Locator.FilterOptions().setHasText("Synthetic recovery request"));
      verifyTicketAttachments(
          phone, initialMessage, imageFilename, longFilename, publicText, imagePath);
      verifyRequesterAttachmentActions(phone, initialMessage, publicPdf, imagePath);

      verifyMoreFormattingWithTouch(field);
      writeMobileRecoveryReply(phone, field, body, ticketNumber);
      assertThat(body.locator("a")).hasAttribute("href", "#ticket-" + ticketNumber.substring(1));
      UiActions.complete(phone, () -> phone.locator("#support-add-reply").tap());

      Locator message =
          phone
              .locator(".support-message-thread .support-message")
              .filter(new Locator.FilterOptions().setHasText("Second line updated"));
      assertThat(message.locator("ul li")).containsText("First point");
      assertThat(message.locator("br")).hasCount(1);
      assertThat(message).containsText("Reference");
      assertThat(message.locator("a")).hasCount(0);
      assertThat(message.locator("table td")).hasText("Touch cell");
      assertThat(ownTicket).hasAttribute("aria-pressed", "true");

      String adminTicketPath = "/admin?section=support&ticket=" + ticketNumber.substring(1);
      browserPage.navigate(adminTicketPath);
      Locator administrativeInitialMessage =
          browserPage
              .locator(".support-message-thread .support-message")
              .filter(new Locator.FilterOptions().setHasText("Synthetic recovery request"));
      verifyTicketAttachments(
          browserPage,
          administrativeInitialMessage,
          imageFilename,
          longFilename,
          publicText,
          imagePath);
      browserPage.setViewportSize(1280, 900);
      verifyAdminReplyFormattingAndCopiedCode(adminTicketPath);

      verifyInternalAttachmentStaysPrivate(phone);
    }
  }

  private void verifyTicketAttachments(
      Page page,
      Locator message,
      String imageFilename,
      String longFilename,
      byte[] fileBytes,
      String imagePath)
      throws IOException {
    Locator bubble = message.locator(".support-message-copy");
    Locator attachmentDetails = bubble.locator(".cosmos-message-ticket-attachments");
    Locator attachmentSummary = attachmentDetails.locator("vaadin-details-summary");
    Locator fileRow = ticketAttachmentRow(attachmentDetails, longFilename);
    Locator imageRow = ticketAttachmentRow(attachmentDetails, imageFilename);

    for (int viewportWidth : List.of(1280, 320)) {
      page.setViewportSize(viewportWidth, 900);
      assertThat(attachmentSummary).isVisible();
      assertThat(attachmentDetails).not().hasAttribute("opened", "");
      double closedWidth = bubble.boundingBox().width;
      attachmentSummary.click();
      assertThat(fileRow).isVisible();
      assertThat(imageRow).isVisible();
      assertEquals(closedWidth, bubble.boundingBox().width, 1);
      Locator imageName = imageRow.locator(".cosmos-message-attachment-filename");
      assertEquals(viewportWidth == 1280 ? 1 : 2, visibleFilenameLines(imageName));
      Locator longName = fileRow.locator(".cosmos-message-attachment-filename");
      assertEquals(2, visibleFilenameLines(longName));
      assertTrue((Boolean) longName.evaluate("name => name.scrollHeight > name.clientHeight"));
      for (Locator attachmentRow : List.of(fileRow, imageRow)) {
        assertTrue(
            (Boolean)
                attachmentRow.evaluate(
                    """
                    row => {
                      const bubble = row.closest('.support-message-copy').getBoundingClientRect();
                      return [...row.querySelectorAll('vaadin-button')].every(button => {
                        const bounds = button.getBoundingClientRect();
                        return bounds.left >= bubble.left && bounds.right <= bubble.right;
                      });
                    }
                    """),
            "Vorschau und Download müssen innerhalb der Sprechblase liegen.");
      }
      if (viewportWidth == 1280) {
        attachmentSummary.click();
        assertThat(fileRow).isHidden();
      }
    }

    Locator viewer = page.locator("vaadin-dialog.cosmos-message-image-dialog[opened]");
    fileRow.locator(".cosmos-message-image-thumbnail-button").click();
    assertThat(viewer.locator(".cosmos-message-file-lightbox")).isVisible();
    Locator infoButton =
        viewer.getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions()
                .setName(uiTexts.getMessageAttachmentInfo())
                .setExact(true));
    infoButton.click();
    Locator infoPopover = page.locator("vaadin-popover.cosmos-message-attachment-info[opened]");
    assertThat(infoPopover).containsText(longFilename);
    infoButton.click();
    assertThat(infoPopover).hasCount(0);
    Download fileDownload =
        page.waitForDownload(() ->
            viewer
                .getByRole(
                    AriaRole.BUTTON,
                    new Locator.GetByRoleOptions()
                        .setName(uiTexts.getMessageImageDownload())
                        .setExact(true))
                .click());
    assertEquals(longFilename, fileDownload.suggestedFilename());
    assertArrayEquals(fileBytes, Files.readAllBytes(fileDownload.path()));
    Locator closeButton = viewer.locator(".cosmos-message-image-lightbox-close");
    closeButton.click();
    assertThat(viewer).hasCount(0);

    imageRow.locator(".cosmos-message-image-thumbnail-button").click();
    assertThat(viewer.locator("img")).hasAttribute("src", imagePath);
    closeButton.click();
    assertThat(viewer).hasCount(0);
    assertEquals(
        imageFilename, downloadTicketFile(page, message, imageFilename).suggestedFilename());
  }

  private Locator ticketAttachmentRow(Locator attachments, String filename) {
    return attachments
        .locator(".cosmos-message-attachment-row")
        .filter(
            new Locator.FilterOptions()
                .setHas(
                    attachments
                        .page()
                        .getByText(filename, new Page.GetByTextOptions().setExact(true))));
  }

  private int visibleFilenameLines(Locator filename) {
    return ((Number)
            filename.evaluate(
                "name => Math.round(name.clientHeight / parseFloat(getComputedStyle(name).lineHeight))"))
        .intValue();
  }

  private void attachToTicket(Page page, Locator editor, FilePayload file) {
    page.waitForFileChooser(() -> RichEditorInput.toolbar(editor, "cosmosattachimage").click())
        .setFiles(file);
    Locator attachmentList =
        RichEditorInput.openSavedAttachments(page.locator(".cosmos-message-attachments"));
    assertThat(
            attachmentList
                .locator(".cosmos-message-attachment-filename")
                .getByText(file.name, new Locator.GetByTextOptions().setExact(true)))
        .isVisible();
  }

  private Download downloadTicketFile(Page page, Locator message, String filename) {
    return page.waitForDownload(() -> openTicketDownload(message, filename));
  }

  private String awaitTicketDownloadPath(Page page, Locator message, String filename) {
    Response response =
        page.waitForResponse(
            candidate -> candidate.url().contains("/editor-anhaenge/"),
            () -> openTicketDownload(message, filename));
    assertEquals(200, response.status());
    return URI.create(response.url()).getRawPath();
  }

  private void openTicketDownload(Locator message, String filename) {
    Locator details = message.locator(".cosmos-message-read-attachments");
    if (details.getAttribute("opened") == null) {
      details.locator("vaadin-details-summary").click();
    }
    details
        .getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions()
                .setName(uiTexts.getMessageImageDownload() + " · " + filename)
                .setExact(true))
        .click();
  }

  private void writeMobileRecoveryReply(
      Page phone, Locator field, Locator body, String ticketNumber) {
    body.fill("First point");
    RichEditorInput.moreFormatting(field, "bullist").tap();
    body.press("End");
    body.press("Shift+Enter");
    body.pressSequentially("Second line");
    body.press("Enter");
    body.press("Enter");
    RichEditorInput.moreFormatting(field, "link").tap();
    Locator dialog = phone.locator(".tox-hugerte-aux .tox-dialog");
    dialog.getByPlaceholder(uiTexts.getRichEditorLinkUrlPlaceholder()).fill(ticketNumber);
    dialog.getByPlaceholder(uiTexts.getRichEditorLinkTextPlaceholder()).fill("Reference");
    dialog.locator(".tox-dialog__footer .tox-button:not(.tox-button--secondary)").tap();
    assertThat(body.locator("a")).hasText("Reference");
    body.press("Control+End");
    body.press("Enter");
    RichEditorInput.moreFormatting(field, "table").tap();
    RichEditorInput.menuItem(phone, "Table", "Tabelle").tap();
    RichEditorInput.tableGridCell(field, 1, 1).tap();
    Locator touchCell = body.locator("td");
    touchCell.tap();
    phone.keyboard().type("Touch cell");
    assertThat(touchCell).hasText("Touch cell");

    Locator fullscreen = RichEditorInput.toolbar(field, "cosmosfullscreen");
    fullscreen.tap();
    RichEditorInput.selectMode(field, true);
    Locator markdown = RichEditorInput.markdown(field);
    assertThat(markdown).isVisible();
    String source = RichEditorInput.markdownValue(field);
    assertTrue(source.contains("[Reference](" + ticketNumber + ")"), source);
    assertTrue(source.contains("First point\\\n  Second line"), source);
    assertTrue(source.contains("<table>") && source.contains("Touch cell"), source);
    assertThat(fullscreen).isInViewport();
    RichEditorInput.toolbar(field, "cosmosformathelp").tap();
    Locator help = phone.locator("vaadin-dialog.cosmos-editor-field-help[opened]");
    assertThat(help.locator(".admin-help-field-title")).isInViewport();
    help.locator("vaadin-button").last().tap();
    assertThat(help).isHidden();
    markdown.fill(
        source.replace("Second line", "Second line updated")
            + "\n\n```java\nint count = 3;\n  if (count < 5) print(\"Grüße & Co\");\n```");
    RichEditorInput.selectMode(field, false);
    assertThat(body.locator("ul li")).containsText("Second line updated");
    fullscreen.tap();
    assertThat(field.locator("[data-editor-fullscreen]")).hasCount(0);
    assertThat(body.locator("table td")).hasText("Touch cell");
  }

  private void verifyInternalAttachmentStaysPrivate(Page phone) {
    UiActions.complete(browserPage, () -> browserPage.locator("#support-claim").click());
    browserPage.locator("#support-internal-note").click();
    Locator adminEditor = browserPage.locator("#support-reply");
    RichEditorInput.body(adminEditor).fill("Internal file for the support team");
    Locator adminFullscreen = RichEditorInput.toolbar(adminEditor, "cosmosfullscreen");
    adminFullscreen.click();
    browserPage
        .locator(".cosmos-message-attachments .cosmos-message-attachments-summary:visible")
        .click();
    byte[] internalFile = "Private test note".getBytes(StandardCharsets.UTF_8);
    attachToTicket(
        browserPage, adminEditor, new FilePayload("internal.txt", "text/plain", internalFile));
    adminFullscreen.click();
    assertThat(adminEditor.locator("[data-editor-fullscreen]")).hasCount(0);
    browserPage.reload();
    assertThat(RichEditorInput.body(adminEditor)).hasText("Internal file for the support team");
    assertThat(
            RichEditorInput.openSavedAttachments(
                    browserPage.locator(".cosmos-message-attachments:visible"))
                .getByText("internal.txt"))
        .isVisible();
    UiActions.complete(browserPage, () -> browserPage.locator("#support-add-reply").click());
    Locator internalNote =
        browserPage
            .locator(".support-internal-message")
            .filter(new Locator.FilterOptions().setHasText("Internal file for the support team"));
    String downloadPath = awaitTicketDownloadPath(browserPage, internalNote, "internal.txt");
    assertEquals(404, RichEditorInput.attachmentStatus(phone, downloadPath));
    UiActions.complete(phone, () -> phone.locator("#support-reload").tap());
    assertThat(
            phone
                .locator(".support-message-thread .support-message")
                .filter(new Locator.FilterOptions().setHasText("Synthetic recovery request")))
        .isVisible();
    assertThat(phone.locator(".support-message-thread"))
        .not()
        .containsText("Internal file for the support team");
  }

  private void verifyAdminReplyFormattingAndCopiedCode(String adminTicketPath) {
    Locator administrativeMessage =
        browserPage
            .locator(".support-message-thread .support-message")
            .filter(new Locator.FilterOptions().setHasText("Second line updated"));
    assertThat(administrativeMessage.locator("a")).hasText("Reference");
    assertThat(administrativeMessage.locator("a")).hasAttribute("href", adminTicketPath);
    Locator code = administrativeMessage.locator("pre.language-java code");
    assertThat(code.locator(".token.keyword").first()).hasText("int");
    browserContext.grantPermissions(List.of("clipboard-read", "clipboard-write"));
    browserPage.bringToFront();
    code.evaluate("code => window.getSelection().selectAllChildren(code)");
    browserPage.keyboard().press("Control+c");
    String copiedCode = (String) browserPage.evaluate("navigator.clipboard.readText()");
    assertEquals(
        "int count = 3;\n  if (count < 5) print(\"Grüße & Co\");",
        copiedCode.replace("\r\n", "\n"));
  }

  private void verifyRequesterAttachmentActions(
      Page phone, Locator initialMessage, byte[] publicPdf, String imagePath) throws IOException {
    phone.setViewportSize(390, 844);
    Download accessiblePdf = downloadTicketFile(phone, initialMessage, "recovery.pdf");
    assertArrayEquals(publicPdf, Files.readAllBytes(accessiblePdf.path()));
    Locator storedImage = initialMessage.locator(".cosmos-formatted-text img");
    assertThat(storedImage).hasAttribute("src", imagePath);
    storedImage.tap();
    Locator imageDialog = phone.locator("vaadin-dialog.cosmos-message-image-dialog[opened]");
    assertThat(imageDialog.locator("img")).hasAttribute("src", imagePath);
    imageDialog
        .getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName(uiTexts.getNotificationsClose()).setExact(true))
        .last()
        .tap();
    assertThat(imageDialog).hasCount(0);
  }

  private void verifyMoreFormattingWithTouch(Locator field) {
    for (boolean markdown : List.of(true, false)) {
      RichEditorInput.selectMode(field, markdown);
      Locator moreFormattingButton = RichEditorInput.moreFormattingButton(field);
      Locator overflowToolbar = RichEditorInput.moreFormattingPopup(field);
      moreFormattingButton.tap();
      assertThat(overflowToolbar).isVisible();
      assertThat(moreFormattingButton).isFocused();
      assertThat(overflowToolbar.locator("button:visible").last()).isInViewport();
      moreFormattingButton.tap();
      assertThat(overflowToolbar).isHidden();
    }
  }

  @Test
  @Tag("ticket-filters")
  @Tag("follow-up-regression")
  @Tag("ticket-browser-detail")
  @DisplayName("MFA-23: Vorgangsseiten erhalten Details und Entwurf bei 10, 20 und 50 Einträgen")
  @Description(
      """
      Am Desktop bleibt das Detail beim Blättern offen. Auf dem Smartphone ist die Pagination
      nach der Rückkehr erreichbar. Bei 320 px bleiben auch auf der zweiten gefilterten Seite
      die Listenposition, der Filter und beim Wiederöffnen der Entwurf erhalten.
      Live-Übernahmen leeren die letzte gefilterte Seite und beide Ansichten wechseln zurück.
      """)
  void ticketPagesPreserveDetailsAndDrafts() {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    AdminUsersPage users = new AdminUsersPage(browserPage);
    users.open();
    List<String> numbers = new ArrayList<>();
    for (int index = 0; index < 12; index++) {
      String email = "ticket-pages-" + UUID.randomUUID() + "@example.test";
      AdminUserDialog requesterAccount = users.openCreate();
      requesterAccount.fillNewUser(email, BrowserTestAccounts.USER_PASSWORD, true, false);
      requesterAccount.save();
      users.verifyCreatedAccount(email);
      try (BrowserActor requester = new BrowserActor(testBrowser)) {
        requester.login(email, BrowserTestAccounts.USER_PASSWORD);
        requester.browserPage.navigate("/recovery-help");
        RichEditorInput.body(requester.browserPage.locator("#support-reply"))
            .fill("Synthetic request for pagination " + index);
        UiActions.complete(
            requester.browserPage, () -> requester.browserPage.locator("#support-create").click());
        numbers.add(
            requester
                .browserPage
                .locator("#support-ticket-grid")
                .getByText(Pattern.compile("^#[0-9]+$"))
                .first()
                .innerText()
                .substring(1));
      }
    }
    String newestTicket = numbers.getLast();
    for (int width : new int[] {1280, 390}) {
      boolean mobile = width == 390;
      browserPage.setViewportSize(width, 1000);
      browserPage.navigate("/admin?section=support&ticket=" + newestTicket);

      assertThat(browserPage.locator("#support-ticket-panel")).isVisible();
      if (browserPage.locator("#support-claim").isVisible()) {
        UiActions.complete(browserPage, () -> browserPage.locator("#support-claim").click());
      }
      Locator paging = browserPage.locator("#support-pagination");
      Locator next = paging.locator(".cosmos-pagination-next");
      Locator previous = paging.locator(".cosmos-pagination-previous");
      Locator rows = browserPage.locator("#support-ticket-grid .support-admin-ticket-card:visible");
      Locator input = RichEditorInput.body(browserPage.locator("#support-reply"));

      assertThat(rows).hasCount(10);
      Locator scroll = browserPage.locator(".support-admin-ticket-scroll");

      assertTrue((Boolean) scroll.evaluate("area => area.scrollHeight > area.clientHeight"));
      if (mobile) {
        assertThat(browserPage.locator("#support-master-detail")).hasAttribute("overlay", "");
      } else {
        verifyTicketReplyFieldOnDesktop();
      }
      String replyDraft = "This unsent reply survives changing ticket pages.";
      input.fill(replyDraft);
      assertThat(browserPage.locator("#support-reply[invalid]")).hasCount(0);
      if (mobile) {
        returnToTicketList(browserPage);
        assertTicketLocation("all", null);
      }
      rows.last().scrollIntoViewIfNeeded();

      assertTrue((Boolean) scroll.evaluate("area => area.scrollTop > 0"));
      assertThat(previous).isDisabled();
      assertThat(next).isEnabled();
      assertThat(paging.locator(".admin-user-pagination-arrow:visible")).hasCount(2);
      UiActions.complete(browserPage, next::click);

      assertThat(previous).isEnabled();
      if (!mobile) {
        assertThat(browserPage.locator("#support-ticket-panel .support-ticket-number"))
            .hasText(uiTexts.getSupportTicketNumber("#" + newestTicket));
        assertThat(input).hasText(replyDraft);
      }
      UiActions.complete(browserPage, previous::click);

      assertThat(previous).isDisabled();
      for (int size : new int[] {20, 50, 10}) {
        if (mobile) {
          browserPage.emulateMedia(
              new Page.EmulateMediaOptions().setForcedColors(ForcedColors.ACTIVE));
        }
        paging.locator("vaadin-combo-box").click();
        UiActions.completeValueChange(
            browserPage,
            () ->
                browserPage
                    .getByRole(
                        AriaRole.OPTION,
                        new Page.GetByRoleOptions().setName(Integer.toString(size)).setExact(true))
                    .click());
        if (mobile) {
          browserPage.emulateMedia(
              new Page.EmulateMediaOptions().setForcedColors(ForcedColors.NONE));
        }
        assertThat(paging.locator("vaadin-combo-box input")).hasValue(Integer.toString(size));
        assertThat(previous).isDisabled();
        String range = paging.locator(".admin-user-pagination-total").innerText();
        int total = Integer.parseInt(range.substring(range.lastIndexOf(' ') + 1));

        assertThat(rows).hasCount(Math.min(size, total));
        if (!mobile) {
          assertThat(input).hasText(replyDraft);
        }
      }
      if (mobile) {
        UiActions.complete(browserPage, () -> ticketCard(browserPage, "#" + newestTicket).click());
        assertTicketLocation("all", newestTicket);
        assertThat(input).hasText(replyDraft);
      }
      input.clear();
    }
    verifyLivePaginationAndFilteredDraft(newestTicket);
    verifyFilteredTicketDetailAt320Pixels();
  }

  private void verifyTicketReplyFieldOnDesktop() {
    Locator field = browserPage.locator("#support-reply");
    assertThat(field).not().hasAttribute("invalid", "");
    browserPage.locator("#support-add-reply").click();
    assertThat(field).hasAttribute("invalid", "");
    assertThat(field.locator("[part=error-message]:visible")).hasCount(0);
    Locator notice =
        browserPage
            .locator("vaadin-notification-card:not([closing])")
            .filter(new Locator.FilterOptions().setHasText(uiTexts.getSupportReplyRequired()));
    assertThat(notice).isVisible();
    notice.getByRole(AriaRole.BUTTON).click();
  }

  private void verifyFilteredTicketDetailAt320Pixels() {
    try (Page narrowView = browserContext.newPage()) {
      narrowView.setViewportSize(320, 760);
      narrowView.navigate("/admin?section=support");

      Locator filter = narrowView.locator("#support-filter-panel");
      Locator statusFilter = filter.locator("#support-filter-status");
      narrowView.locator("#support-filter").click();
      for (String status : List.of(uiTexts.getSupportOpen(), uiTexts.getSupportInProgress())) {
        statusFilter.getByText(status, new Locator.GetByTextOptions().setExact(true)).click();
      }
      UiActions.complete(narrowView, () -> filter.locator("#support-filter-apply").click());
      Locator filterCount = narrowView.locator("#support-active-filter-count");
      assertThat(filterCount).hasText("1");

      Locator pagination = narrowView.locator("#support-pagination");
      Locator previous = pagination.locator(".cosmos-pagination-previous");
      Locator next = pagination.locator(".cosmos-pagination-next");
      Locator range = pagination.locator(".admin-user-pagination-total");
      assertThat(previous).isDisabled();
      String firstPage = range.innerText();
      UiActions.complete(narrowView, next::click);
      assertThat(range).not().hasText(firstPage);
      String secondPage = range.innerText();

      Locator numbers =
          narrowView
              .locator("#support-ticket-grid .support-admin-ticket-card:visible")
              .getByText(Pattern.compile("^#[0-9]+$"));
      assertThat(numbers.first()).isVisible();
      String ticketNumber = numbers.first().innerText();
      Locator ticket = ticketCard(narrowView, ticketNumber);
      UiActions.complete(narrowView, ticket::click);
      Locator claim = narrowView.locator("#support-claim");
      if (claim.isVisible()) {
        UiActions.complete(narrowView, claim::click);
      }

      Locator replyInput = RichEditorInput.body(narrowView.locator("#support-reply"));
      String draft = "Draft for a ticket on the second filtered page at 320 px.";
      replyInput.fill(draft);
      returnToTicketList(narrowView);
      assertThat(range).hasText(secondPage);
      assertThat(previous).isEnabled();
      assertThat(filterCount).hasText("1");
      UiActions.complete(narrowView, ticket::click);
      assertThat(replyInput).hasText(draft);
      replyInput.clear();
    }
  }

  private void verifyLivePaginationAndFilteredDraft(String assigned) {
    String route = "/admin?section=support";
    String rowSelector = "#support-ticket-grid .support-admin-ticket-card:visible";
    try (Page mobile = browserContext.newPage();
        Page editor = browserContext.newPage()) {
      browserPage.setViewportSize(1280, 1000);
      mobile.setViewportSize(390, 900);
      for (Page view : List.of(browserPage, mobile)) {
        view.navigate(route + "&ticket=" + assigned);

        assertThat(view.locator("#support-ticket-panel")).isVisible();
        RichEditorInput.body(view.locator("#support-reply"))
            .fill("Draft retained outside the filtered list.");
        if (view == mobile) {
          returnToTicketList(view);
        }
        view.locator("#support-filter").click();
        Locator filter = view.locator("#support-filter-panel");
        filter
            .locator("#support-filter-status")
            .getByText(uiTexts.getSupportOpen(), new Locator.GetByTextOptions().setExact(true))
            .click();
        UiActions.complete(view, () -> filter.locator("#support-filter-apply").click());

        assertThat(
                view.locator(rowSelector)
                    .filter(new Locator.FilterOptions().setHasText("#" + assigned)))
            .hasCount(0);
        assertThat(view.locator("#support-ticket-panel")).hasCount(0);
        Locator next = view.locator("#support-pagination .cosmos-pagination-next");
        Locator range = view.locator("#support-pagination .admin-user-pagination-total");
        String firstRange = range.innerText();
        int total = Integer.parseInt(firstRange.substring(firstRange.lastIndexOf(' ') + 1));
        int pages = (total + 9) / 10;

        assertTrue(pages > 1, "Für das Abklemmen muss es mehrere Seiten geben");
        for (int current = 1; current < pages; current++) {
          String before = range.innerText();
          UiActions.complete(view, next::click);

          assertThat(range).not().hasText(before);
        }
        assertThat(next).isDisabled();
      }
      List<String> lastNumbers =
          browserPage
              .locator(rowSelector)
              .getByText(Pattern.compile("^#[0-9]+$"))
              .allTextContents();

      assertTrue(!lastNumbers.isEmpty());
      assertThat(mobile.locator(rowSelector)).hasCount(lastNumbers.size());
      for (int index = 0; index < lastNumbers.size(); index++) {
        if (index == lastNumbers.size() - 1) {
          assertSingleTicketListFits(browserPage);
          assertSingleTicketListFits(mobile);
        }
        String number = lastNumbers.get(index);
        editor.navigate(route + "&ticket=" + number.substring(1));
        UiActions.complete(editor, () -> editor.locator("#support-claim").click());
        int remaining = lastNumbers.size() - index - 1;
        for (Page view : List.of(browserPage, mobile)) {
          assertThat(
                  view.locator(rowSelector).filter(new Locator.FilterOptions().setHasText(number)))
              .hasCount(0);
          // Vor der letzten Übernahme bleibt die Seite erhalten, danach greift die vorige Seite.
          assertThat(view.locator(rowSelector)).hasCount(remaining == 0 ? 10 : remaining);
          assertThat(view.locator("#support-pagination .cosmos-pagination-next")).isDisabled();
          assertThat(view.locator("#support-active-filter-count")).hasText("1");
          assertThat(view.locator("#support-ticket-panel")).hasCount(0);
        }
      }
      for (Page view : List.of(browserPage, mobile)) {
        jumpToTicket(view, assigned);
        assertThat(RichEditorInput.body(view.locator("#support-reply")))
            .hasText("Draft retained outside the filtered list.");
      }
    }
  }

  private void assertSingleTicketListFits(Page view) {
    Locator scroll = view.locator(".support-admin-ticket-scroll");

    assertTrue(
        (Boolean)
            scroll.evaluate(
                """
                area => {
                  const grid = area.querySelector('#support-ticket-grid').getBoundingClientRect();
                  const footer = document.querySelector('#support-queue-footer').getBoundingClientRect();
                  return area.scrollHeight <= area.clientHeight + 1
                    && Math.abs(grid.bottom - footer.top) <= 1;
                }
                """));
  }

  private void returnToTicketList(Page view) {
    UiActions.complete(view, () -> view.locator("#support-return-to-list").click());

    assertThat(view.locator("#support-ticket-panel")).hasCount(0);
    assertThat(view.locator("#support-ticket-categories vaadin-tab[selected]")).isFocused();
  }

  private void jumpToTicket(Page view, String number) {
    view.locator("#support-filter").click();
    Locator filter = view.locator("#support-filter-panel");
    filter.locator("#support-jump-number input").fill(number);
    UiActions.complete(view, () -> filter.locator("#support-jump").click());

    assertThat(filter).not().hasAttribute("opened", "");
  }

  @Test
  @Tag("ticket-filters")
  @Tag("follow-up-regression")
  @DisplayName("MFA-22: Vorgangsfilter und Ticketsprung verwenden die gemeinsamen Filterbausteine")
  void ticketFiltersAndDirectJumpUseNativeControls() {
    browserContext.grantPermissions(List.of("clipboard-read", "clipboard-write"));
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    String email = "ticket-filter-" + UUID.randomUUID() + "@example.test";
    new AdminUsersPage(browserPage).createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);
    try (BrowserActor requester = new BrowserActor(testBrowser)) {
      requester.login(email, BrowserTestAccounts.USER_PASSWORD);
      requester.browserPage.navigate("/recovery-help");
      RichEditorInput.body(requester.browserPage.locator("#support-reply"))
          .fill("Synthetic request for ticket filters.");
      UiActions.complete(
          requester.browserPage, () -> requester.browserPage.locator("#support-create").click());
      String number =
          requester
              .browserPage
              .locator("#support-ticket-grid")
              .getByText(Pattern.compile("^#[0-9]+$"))
              .first()
              .innerText();
      int width = 390;
      browserPage.setViewportSize(width, 900);
      browserPage.navigate("/admin");
      RichEditorInput.body(requester.browserPage.locator("#support-reply"))
          .fill("Unread activity at width " + width);
      UiActions.complete(
          requester.browserPage, () -> requester.browserPage.locator("#support-add-reply").click());
      assertSupportNavigationActivity(width);
      browserPage.navigate("/admin?section=support");

      assertThat(browserPage.locator("#support-queue-panel")).isVisible();
      browserPage.locator("#support-filter").click();
      Locator panel = browserPage.locator("#support-filter-panel");

      panel
          .locator("#support-filter-status")
          .getByText(uiTexts.getSupportOpen(), new Locator.GetByTextOptions().setExact(true))
          .click();
      panel
          .locator("#support-filter-assignment")
          .getByText(uiTexts.getSupportFilterMine(), new Locator.GetByTextOptions().setExact(true))
          .click();
      panel
          .locator("#support-filter-reading")
          .getByText(
              uiTexts.getNotificationsUnread(), new Locator.GetByTextOptions().setExact(true))
          .click();

      assertThat(panel.locator("#support-filter-draft-count"))
          .hasText(uiTexts.getAdminUsersActiveFilterCount(3));
      assertThat(panel.locator("#support-jump-info"))
          .hasText(uiTexts.getSupportJumpTicketNumberHint());
      panel.locator("#support-filter-cancel").click();
      browserPage.locator("#support-filter").click();

      assertThat(panel.locator("#support-filter-status input:checked")).hasCount(0);
      Locator openStatus =
          panel
              .locator("#support-filter-status")
              .getByText(uiTexts.getSupportOpen(), new Locator.GetByTextOptions().setExact(true));
      openStatus.click();
      panel.locator("#support-filter-reset").click();

      assertThat(panel.locator("#support-filter-status input:checked")).hasCount(0);
      openStatus.click();
      browserPage.keyboard().press("Escape");

      assertThat(panel).not().hasAttribute("opened", "");
      browserPage.locator("#support-filter").click();

      assertThat(panel.locator("#support-filter-status input:checked")).hasCount(0);
      // Auf dem schmalen Display lässt nur die Queransicht eine Fläche neben dem Drawer frei.
      browserPage.setViewportSize(width, 340);
      openStatus.click();
      Locator overlay = panel.locator("vaadin-dialog-overlay [part~=overlay]");

      assertThat(overlay).isVisible();
      BoundingBox overlayBounds = overlay.boundingBox();

      assertTrue(overlayBounds.x > 0, "Der Außenklick braucht eine sichtbare Fläche");
      Locator drawerBody = panel.locator("vaadin-dialog-overlay [part=content]");
      assertTouchScroll(browserPage, drawerBody);
      browserPage.mouse().click(overlayBounds.x / 2, 150);

      assertThat(panel).not().hasAttribute("opened", "");
      browserPage.setViewportSize(width, 900);
      verifyUnreadFilterAndDirectJump(requester.browserPage, panel, number, width);
    }
  }

  private void verifyUnreadFilterAndDirectJump(
      Page requester, Locator panel, String number, int width) {
    browserPage.locator("#support-filter").click();

    assertThat(panel.locator("#support-filter-status input:checked")).hasCount(0);
    panel
        .locator("#support-filter-reading")
        .getByText(uiTexts.getNotificationsUnread(), new Locator.GetByTextOptions().setExact(true))
        .click();
    panel.locator("#support-filter-apply").click();

    assertThat(browserPage.locator("#support-active-filter-count")).hasText("1");
    Locator unread = ticketCard(browserPage, number).locator(".support-ticket-unread");
    int previousUnread = Integer.parseInt(unread.innerText());
    RichEditorInput.body(requester.locator("#support-reply")).fill("Live change at width " + width);
    UiActions.complete(requester, () -> requester.locator("#support-add-reply").click());

    assertThat(unread).hasText(Integer.toString(previousUnread + 1));
    assertThat(browserPage.locator("#support-active-filter-count")).hasText("1");
    assertThat(ticketCard(browserPage, number)).isVisible();
    UiActions.complete(browserPage, () -> ticketCard(browserPage, number).click());

    assertThat(browserPage.locator("#support-ticket-panel")).isVisible();
    assertThat(ticketCard(browserPage, number)).not().isVisible();
    assertThat(browserPage.locator("#support-ticket-panel")).isVisible();
    if (width == 390) {
      returnToTicketList(browserPage);
    }
    browserPage.locator("#support-filter").click();
    Locator numberInput = panel.locator("#support-jump-number input");
    numberInput.fill("0");
    UiActions.complete(browserPage, () -> panel.locator("#support-jump").click());

    assertThat(panel).hasAttribute("opened", "");
    assertThat(browserPage.locator("#support-active-filter-count")).hasText("1");
    numberInput.clear();
    numberInput.pressSequentially(number.substring(1));
    UiActions.complete(browserPage, () -> panel.locator("#support-jump").click());

    assertThat(panel).not().hasAttribute("opened", "");
    assertThat(browserPage.locator("#support-ticket-panel")).isVisible();
    assertThat(browserPage)
        .hasURL(Pattern.compile(".*[?&]ticket=" + number.substring(1) + "(?:&.*)?$"));
    assertThat(browserPage.locator("#support-active-filter-count")).not().isVisible();
    if (width == 390) {
      returnToTicketList(browserPage);
    }
    browserPage.locator("#support-filter").click();
    numberInput.click();

    assertThat(numberInput).isFocused();
    browserPage.evaluate("value => navigator.clipboard.writeText(value)", number);
    numberInput.press("ControlOrMeta+V");

    assertThat(numberInput).hasValue(number);
    UiActions.complete(browserPage, () -> panel.locator("#support-jump").click());

    assertThat(panel).not().hasAttribute("opened", "");
    assertThat(browserPage.locator("#support-ticket-panel .support-ticket-number"))
        .hasText(uiTexts.getSupportTicketNumber(number));
  }

  private void assertSupportNavigationActivity(int width) {
    if (width == 390) {
      Locator toggle = browserPage.locator("#account-navigation-toggle");

      assertThat(toggle).isVisible();
      UiActions.complete(browserPage, toggle::click);

      assertThat(toggle).hasAttribute("aria-expanded", "true");
    }
    assertThat(browserPage.locator("#admin-nav-support-activity"))
        .hasAttribute("aria-label", uiTexts.getSupportNewActivity());
    Locator item = browserPage.locator("#admin-nav-support");
    item.hover();

    assertThat(browserPage.getByRole(AriaRole.TOOLTIP)).hasText(uiTexts.getSupportNewActivity());
  }

  private void assertTouchScroll(Page target, Locator scroller) {
    scroller.evaluate("element => element.scrollTop = 0");

    assertTrue(
        (Boolean) scroller.evaluate("element => element.scrollHeight > element.clientHeight"));
    UiActions.swipeUp(target, scroller);
    target.waitForCondition(() -> (Boolean) scroller.evaluate("element => element.scrollTop > 0"));
  }

  @Test
  @Tag("otp-behavior")
  @Tag("switch-style")
  @DisplayName("MFA-21: Alle sechsstelligen OTP-Ansichten fokussieren und bestätigen automatisch")
  void otpFocusAndAutomaticConfirmationCoverSetupLoginReplacementAndRecovery() {
    int width = 390;
    LoginPage administrator = new LoginPage(browserPage);
    administrator.open();
    administrator.signIn(
        BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    String email = "otp-behavior-" + UUID.randomUUID() + "@example.test";
    String adminEmail = "otp-admin-" + UUID.randomUUID() + "@example.test";
    AdminUsersPage users = new AdminUsersPage(browserPage);
    users.createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);
    users.createUser(adminEmail, BrowserTestAccounts.USER_PASSWORD, true, true);
    try (BrowserActor actor = new BrowserActor(testBrowser)) {
      actor.browserPage.setViewportSize(width, 900);
      actor.login(email, BrowserTestAccounts.USER_PASSWORD);
      new UserMenu(actor.browserPage).selectTestLanguage();
      verifyFirstAuthenticatorEnrollment(actor.browserPage, email);
      verifyAuthenticatorReplacement(actor.browserPage, email);

      LoginPage login = new LoginPage(actor.browserPage);
      login.signInFirstFactor(email, BrowserTestAccounts.USER_PASSWORD);
      assertOtpFocus(actor.browserPage, "two-factor-code");
      TwoFactorPage.selectTestLanguageIfNeeded(actor.browserPage);
      assertThat(actor.browserPage.locator("#two-factor-submit")).isVisible();
      assertThat(actor.browserPage.locator("#two-factor-cancel")).isVisible();
      assertLoginCodeMethods(actor.browserPage);
      checkOtpInputAndConfirm(actor.browserPage, email, "two-factor-code", false);
      actor.browserPage.waitForURL(url -> !URI.create(url).getPath().equals("/two-factor"));
      signOutToLogin(actor.browserPage);

      verifyAuthenticatorRecovery(actor.browserPage, login, email);
      verifyAdministrationOtp(actor.browserPage, login, adminEmail);
    }
  }

  private void verifyFirstAuthenticatorEnrollment(Page actorPage, String email) {
    actorPage.navigate("/account?section=security&tab=portal");
    assertTwoFactorAccountActions(actorPage, 1);
    actorPage.locator("#account-password-edit-security").click();
    Locator passwordDialog = actorPage.locator("vaadin-dialog.account-password-dialog[opened]");
    assertThat(passwordDialog.locator("#account-password-current")).isVisible();
    assertThat(passwordDialog.locator(".two-factor-code-tabs:visible")).hasCount(0);
    passwordDialog.locator("#account-password-cancel").click();
    actorPage.locator("#account-two-factor-setup").click();
    Locator setupPassword = actorPage.locator("#two-factor-password");
    CosmosFollowUpChecks.assertNativeRequiredIndicator(setupPassword);
    setupPassword.locator("input").fill(BrowserTestAccounts.USER_PASSWORD);
    actorPage.locator("#two-factor-submit").click();
    checkEnrollmentOtp(actorPage, email, false);
  }

  private void verifyAuthenticatorReplacement(Page actorPage, String email) {
    assertTwoFactorAccountActions(actorPage, 3);
    verifyPortalPasswordCodeTabs(actorPage, email);
    actorPage.locator("#account-two-factor-replace").click();
    assertActionDialogCodeMethods(actorPage);
    TwoFactorPage.enterActionCode(actorPage, TwoFactorPage.nextCode(actorPage, email));
    actorPage.locator("#two-factor-action-confirm").click();
    checkEnrollmentOtp(actorPage, email, true);
    signOutToLogin(actorPage);
  }

  private void verifyAuthenticatorRecovery(Page actorPage, LoginPage login, String email) {
    login.signInFirstFactor(email, BrowserTestAccounts.USER_PASSWORD);
    TwoFactorPage.selectTestLanguageIfNeeded(actorPage);
    TwoFactorPage.openLoginHelp(actorPage);
    UiActions.complete(actorPage, () -> actorPage.locator("#two-factor-recover").click());
    Locator recoveryInput = actorPage.locator("vaadin-text-field#two-factor-code input");

    assertThat(recoveryInput).isVisible();
    assertThat(actorPage.locator("#two-factor-panel > [slot=header] .two-factor-code-tabs:visible"))
        .hasCount(0);
    recoveryInput.fill(TwoFactorPage.nextCode(actorPage, email));
    actorPage.locator("#two-factor-submit").click();
    checkEnrollmentOtp(actorPage, email, true);
    signOutToLogin(actorPage);
  }

  private void verifyAdministrationOtp(Page actorPage, LoginPage login, String adminEmail) {
    login.signInFirstFactor(adminEmail, BrowserTestAccounts.USER_PASSWORD);
    TwoFactorPage.selectTestLanguageIfNeeded(actorPage);

    assertThat(actorPage.locator("#two-factor-introduction-title")).isVisible();
    actorPage.locator("#two-factor-submit").click();
    checkEnrollmentOtp(actorPage, adminEmail, true);
    signOutToLogin(actorPage);
    login.signInFirstFactor(adminEmail, BrowserTestAccounts.USER_PASSWORD);
    actorPage.navigate("/two-factor?administration");
    assertOtpFocus(actorPage, "two-factor-code");
    TwoFactorPage.selectTestLanguageIfNeeded(actorPage);
    assertLoginCodeMethods(actorPage);
    checkOtpInputAndConfirm(actorPage, adminEmail, "two-factor-code", true);
    actorPage.waitForURL(url -> !URI.create(url).getPath().equals("/two-factor"));
    signOutToLogin(actorPage);
  }

  private void verifyPortalPasswordCodeTabs(Page actor, String email) {
    actor.locator("#account-password-edit-security").click();
    Locator confirmation = actor.locator("#external-identity-dialog[opened]");
    Locator overlay = confirmation.locator("vaadin-dialog-overlay[opened]");
    Locator content = overlay.locator("[part=content]");
    assertThat(content).isVisible();
    assertThat(overlay).not().hasAttribute("opening", "");
    Locator tabs = confirmation.locator(".two-factor-code-tabs");
    Locator appTab = tabs.locator("#external-proof-app-code-tab");
    Locator recoveryTab = tabs.locator("#external-proof-recovery-code-tab");
    Locator panel = confirmation.locator("#external-proof-code-input");
    Locator appInput = panel.locator("#external-confirm-factor input");
    Locator recoveryInput = panel.locator("#external-confirm-recovery-code input");

    assertActiveCodeTab(tabs, panel, appTab, appInput);
    appInput.pressSequentially("123");
    assertThat(appInput).hasValue("123");
    selectCodeTabWithKeyboard(actor, appTab, recoveryTab, "ArrowRight");
    assertActiveCodeTab(tabs, panel, recoveryTab, recoveryInput);
    assertThat(appInput).not().isVisible();
    recoveryInput.focus();

    selectCodeTabWithKeyboard(actor, recoveryTab, appTab, "ArrowLeft");
    assertActiveCodeTab(tabs, panel, appTab, appInput);
    assertThat(recoveryInput).not().isVisible();
    assertThat(appInput).hasValue("");
    appInput.focus();

    appInput.fill(TwoFactorPage.totp(actor, email));
    confirmation.locator("#external-confirm-local").click();
    Locator passwordDialog = actor.locator("vaadin-dialog.account-password-dialog[opened]");
    assertThat(passwordDialog.locator("#account-password-new")).isVisible();
    assertThat(passwordDialog.locator("#account-password-current")).isHidden();
    assertThat(passwordDialog.locator(".two-factor-code-tabs:visible")).hasCount(0);
    Locator closePasswordDialog = passwordDialog.locator("#account-password-close");
    closePasswordDialog.focus();
    assertThat(closePasswordDialog).isFocused();
    closePasswordDialog.press("Enter");
    assertThat(passwordDialog).hasCount(0);
  }

  private void assertActionDialogCodeMethods(Page actor) {
    Locator dialog = actor.locator("#two-factor-action-dialog[opened]");
    Locator tabs = dialog.locator(".two-factor-code-tabs");
    Locator appTab = tabs.locator("#two-factor-action-app-code-tab");
    Locator recoveryTab = tabs.locator("#two-factor-action-recovery-code-tab");
    Locator panel = dialog.locator("#two-factor-action-code-input");
    Locator appInput = panel.locator("#two-factor-action-factor input");
    Locator recoveryInput = panel.locator("#two-factor-action-recovery-code input");

    assertActiveCodeTab(tabs, panel, appTab, appInput);
    selectCodeTabWithKeyboard(actor, appTab, recoveryTab, "ArrowRight");
    assertActiveCodeTab(tabs, panel, recoveryTab, recoveryInput);
    assertThat(appInput).not().isVisible();
    selectCodeTabWithKeyboard(actor, recoveryTab, appTab, "ArrowLeft");
    assertActiveCodeTab(tabs, panel, appTab, appInput);
    assertThat(recoveryInput).not().isVisible();
  }

  private void assertLoginCodeMethods(Page actor) {
    Locator header = actor.locator("#two-factor-panel > [slot=header]");
    Locator tabs = header.locator(".two-factor-code-tabs");
    Locator appTab = tabs.locator("#two-factor-authenticator-tab");
    Locator recoveryTab = tabs.locator("#two-factor-recovery-tab");
    Locator panel = actor.locator("#two-factor-confirmation-input");
    Locator appInput = panel.locator("fc-otp-field#two-factor-code input");
    Locator recoveryInput = panel.locator("vaadin-text-field#two-factor-code input");
    assertActiveCodeTab(tabs, panel, appTab, appInput);
    selectCodeTabWithKeyboard(actor, appTab, recoveryTab, "ArrowRight");
    assertActiveCodeTab(tabs, panel, recoveryTab, recoveryInput);
    assertThat(appInput).not().isVisible();
    selectCodeTabWithKeyboard(actor, recoveryTab, appTab, "ArrowLeft");
    assertActiveCodeTab(tabs, panel, appTab, appInput);
    assertThat(recoveryInput).not().isVisible();
  }

  private void assertActiveCodeTab(
      Locator tabs, Locator panel, Locator selectedTab, Locator input) {
    assertThat(tabs).hasAttribute("role", "tablist");
    assertThat(tabs.getByRole(AriaRole.TAB)).hasCount(2);
    assertThat(panel).hasAttribute("role", "tabpanel");
    for (Locator tab : tabs.getByRole(AriaRole.TAB).all()) {
      assertThat(tab).hasAttribute("aria-controls", panel.getAttribute("id"));
    }
    assertThat(selectedTab).hasAttribute("aria-selected", "true");
    assertThat(panel).hasAttribute("aria-labelledby", selectedTab.getAttribute("id"));
    assertThat(selectedTab).hasAttribute("selected", "");
    assertThat(input).isVisible();
  }

  private void selectCodeTabWithKeyboard(Page actor, Locator from, Locator to, String direction) {
    from.focus();
    from.press(direction);
    assertThat(to).isFocused();
    UiActions.complete(actor, () -> to.press("Enter"));
  }

  private void assertTwoFactorAccountActions(Page actor, int actionCount) {
    Locator actions = actor.locator(".two-factor-account-actions");
    ActionGridChecks.assertActions(actions, actionCount, actor.viewportSize().width <= 600);
  }

  private void signOutToLogin(Page actor) {
    new UserMenu(actor).requestSignOut();

    assertThat(actor.locator(".public-header")).isVisible();
    new LoginPage(actor).open();
  }

  private void checkEnrollmentOtp(Page actor, String email, boolean pasteValidCode) {
    assertThat(actor.locator("#two-factor-qr")).isVisible();
    TwoFactorPage.rememberEnrollment(actor, email);
    if (!pasteValidCode) {
      assertPartialAndInvalidOtp(actor, email);
    }
    checkOtpInputAndConfirm(actor, email, "two-factor-enrollment-code", pasteValidCode);
    TwoFactorPage.captureCodes(actor, email);
    Locator codesSaved = actor.locator("#two-factor-codes-saved").getByRole(AriaRole.SWITCH);
    codesSaved.setChecked(true);
    assertThat(codesSaved).isChecked();
    actor.locator("#two-factor-submit").click();
    actor.waitForURL(url -> !URI.create(url).getPath().equals("/two-factor"));
  }

  private void assertOtpFocus(Page actor, String id) {
    Locator otp = actor.locator("#" + id);
    Locator input = otp.locator("input[slot=input]");
    Locator firstSlot = otp.locator("[part=slot]").first();

    assertThat(input).isFocused();
    assertThat(input).hasAttribute("autocomplete", "one-time-code");
    assertTrue((Boolean) input.evaluate("input => input.selectionStart === 0"));

    assertThat(firstSlot).hasAttribute("active", "");
  }

  private void assertPartialAndInvalidOtp(Page actor, String email) {
    String id = "two-factor-enrollment-code";
    assertOtpFocus(actor, id);
    Locator otp = actor.locator("#" + id);
    Locator input = otp.locator("input");
    String invalid = TwoFactorPage.invalidCode(email);
    actor.keyboard().type(invalid.substring(0, 5));

    assertThat(input).hasValue(invalid.substring(0, 5));
    assertThat(otp.locator("[part=slot][filled]")).hasCount(5);
    actor.keyboard().type(invalid.substring(5));

    assertThat(otp).hasAttribute("invalid", "");
    assertThat(input).hasValue("");
    assertThat(input).isFocused();

    actor.context().grantPermissions(List.of("clipboard-read", "clipboard-write"));
    pasteOtp(actor, invalid.substring(0, 5));

    assertThat(input).hasValue(invalid.substring(0, 5));
    actor.keyboard().press("ControlOrMeta+A");
    pasteOtp(actor, invalid.substring(0, 3) + " " + invalid.substring(3));

    assertThat(input).hasValue("");
    assertThat(input).isFocused();
    assertThat(actor.locator("#two-factor-submit")).isEnabled();
  }

  private void checkOtpInputAndConfirm(
      Page actor, String email, String id, boolean pasteValidCode) {
    assertOtpFocus(actor, id);
    String valid = TwoFactorPage.totp(actor, email);
    if (pasteValidCode) {
      actor.context().grantPermissions(List.of("clipboard-read", "clipboard-write"));
      pasteOtp(actor, valid + "99");
    } else {
      actor.keyboard().type(valid);
    }
  }

  private void pasteOtp(Page actor, String value) {
    actor.evaluate("value => navigator.clipboard.writeText(value)", value);
    actor.keyboard().press("ControlOrMeta+V");
  }

  @TempDir Path profile;

  @Test
  @Tag("ticket-layout")
  @Tag("switch-style")
  @Tag("follow-up-regression")
  @Tag("ticket-browser-detail")
  @DisplayName("MFA-20: Ticketzähler und Glocke folgen Zuständigkeit, Beobachtung und Abschluss")
  @Tag("avatars")
  void ticketUnreadAndNotificationsFollowAssignmentAndClosure() {
    int width = 390;
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    String suffix = UUID.randomUUID().toString();
    String requesterEmail = "ticket-requester-" + suffix + "@example.test";
    String otherRequesterEmail = "ticket-other-" + suffix + "@example.test";
    String assigneeEmail = "ticket-assignee-" + suffix + "@example.test";
    String firstName = "AlexandervonWiederherstellungsanfragen";
    String lastName = "MusterbearbeiterMitBesondersLangemNamen";
    AdminUsersPage users = new AdminUsersPage(browserPage);
    users.createActiveUser(requesterEmail, BrowserTestAccounts.USER_PASSWORD);
    users.createActiveUser(otherRequesterEmail, BrowserTestAccounts.USER_PASSWORD);
    AdminUserDialog assigneeForm = users.openCreate();
    assigneeForm.fillNewUser(assigneeEmail, BrowserTestAccounts.USER_PASSWORD, true, true);
    assigneeForm.firstName().fill(firstName);
    assigneeForm.lastName().fill(lastName);
    assigneeForm.save();
    users.verifyCreatedAccount(assigneeEmail, firstName + " " + lastName);
    browserPage.setViewportSize(width, 1000);
    browserPage.navigate("/home");

    assertThat(browserPage.locator("#account-header-notifications")).isVisible();
    int previousNotifications = notificationCount(browserPage);
    try (BrowserActor assignee = new BrowserActor(testBrowser);
        BrowserActor requester = new BrowserActor(testBrowser)) {
      assignee.login(assigneeEmail, BrowserTestAccounts.USER_PASSWORD);
      requester.login(requesterEmail, BrowserTestAccounts.USER_PASSWORD);
      Page admin = assignee.browserPage;
      Page user = requester.browserPage;
      new UserMenu(admin).selectTestLanguage();
      new UserMenu(user).selectTestLanguage();
      admin.setViewportSize(width, 1000);
      user.setViewportSize(width, 1000);
      user.navigate("/recovery-help");
      RichEditorInput.body(user.locator("#support-reply"))
          .fill("Eigene isolierte Anfrage für die Glockenregeln.");
      UiActions.complete(user, () -> user.locator("#support-create").click());
      String number =
          user.locator("#support-ticket-grid")
              .getByText(Pattern.compile("^#[0-9]+$"))
              .first()
              .innerText();
      assertNotificationCount(browserPage, previousNotifications + 1);
      assertNotificationCount(admin, 1);
      NotificationInboxPage inbox = new NotificationInboxPage(browserPage);
      verifyClaimNotification(admin, inbox, number, previousNotifications);
      browserPage.navigate("/admin?section=support");

      assertThat(ticketCard(browserPage, number).locator(".support-ticket-unread")).hasCount(0);
      UiActions.complete(browserPage, () -> ticketCard(browserPage, number).click());
      verifyAssignedIdentities(
          admin, number, requesterEmail, assigneeEmail, firstName + " " + lastName);
      assertRequesterCardLayout(user, number);
      verifyWatchedAndUnwatchedReplies(admin, user, number, previousNotifications);
      UiActions.complete(admin, () -> ticketCard(admin, number).click());
      setTicketWatch(admin, true);
      admin.navigate("/home");
      RichEditorInput.body(user.locator("#support-reply"))
          .fill("Neue Nachricht für den beobachtenden Bearbeiter.");
      UiActions.complete(user, () -> user.locator("#support-add-reply").click());
      assertNotificationCount(admin, 1);
      admin.navigate("/admin?section=support");
      UiActions.complete(admin, () -> ticketCard(admin, number).click());
      assertNotificationCount(admin, 0);
      setTicketWatch(admin, false);
      UiActions.complete(browserPage, () -> ticketCard(browserPage, number).click());
      setTicketWatch(browserPage, true);
      browserPage.navigate("/admin?section=support");
      admin.navigate("/home");
      verifyRequesterClosureSurvivesOlderRead(user, number, previousNotifications);
      assertNotificationCount(browserPage, previousNotifications + 1);
      // Der Bearbeiter erhält den Nutzerabschluss ausdrücklich auch ohne aktiviertes Beobachten.
      assertNotificationCount(admin, 1);

      assertThat(user.locator("#support-add-reply")).not().isVisible();
      verifyClosureNotification(admin, inbox, number, previousNotifications);

      verifyUnassignedClosure(admin, user, number, previousNotifications);
      verifyLiveRequesterSwitch(number, otherRequesterEmail);
    }
  }

  private void verifyUnassignedClosure(
      Page admin, Page user, String number, int previousNotifications) {
    RichEditorInput.body(user.locator("#support-reply")).fill("Zweite Anfrage ohne Bearbeiter.");
    UiActions.complete(user, () -> user.locator("#support-create").click());

    assertThat(user.locator("#support-ticket-grid").getByText(Pattern.compile("^#[0-9]+$")).first())
        .not()
        .hasText(number);
    String unassignedNumber =
        user.locator("#support-ticket-grid")
            .getByText(Pattern.compile("^#[0-9]+$"))
            .first()
            .innerText();
    UiActions.complete(user, () -> user.locator("#support-close").click());
    assertNotificationCount(browserPage, previousNotifications + 1);
    assertNotificationCount(admin, 1);

    assertThat(ticketCard(admin, unassignedNumber).locator(".support-ticket-unread")).hasText("1");
    openAdminTicketFromList(admin, unassignedNumber);
    assertNotificationCount(admin, 0);
    UiActions.complete(admin, () -> admin.locator("#support-close").click());
    assertNotificationCount(browserPage, previousNotifications);

    assertThat(admin.locator("#support-ticket-status-note"))
        .hasText(uiTexts.getSupportClosedHint());
    verifyOtherTicketCounterSurvivesReading(admin, user, number);
  }

  private void verifyWatchedAndUnwatchedReplies(
      Page admin, Page user, String number, int previousNotifications) {
    setTicketWatch(browserPage, true);
    browserPage.navigate("/home");
    admin.navigate("/home");
    RichEditorInput.body(user.locator("#support-reply"))
        .fill("Neue Nachricht für den beobachtenden Superadmin.");
    UiActions.complete(user, () -> user.locator("#support-add-reply").click());
    assertNotificationCount(browserPage, previousNotifications + 1);
    assertNotificationCount(admin, 0);
    browserPage.navigate("/admin?section=support");
    admin.navigate("/admin?section=support");

    assertThat(ticketCard(browserPage, number).locator(".support-ticket-unread")).hasText("1");
    assertThat(ticketCard(admin, number).locator(".support-ticket-unread")).hasText("1");
    try (Page second = browserPage.context().newPage()) {
      second.setViewportSize(browserPage.viewportSize().width, 900);
      second.navigate("/admin?section=support");

      assertThat(ticketCard(second, number).locator(".support-ticket-unread")).hasText("1");
      Locator unread = ticketCard(second, number).locator(".support-ticket-unread");
      withDelayedTicketRead(
          browserPage,
          number,
          acknowledge -> {
            RichEditorInput.body(user.locator("#support-reply"))
                .fill("Nachricht während der Lesequittierung.");
            UiActions.complete(user, () -> user.locator("#support-add-reply").click());

            assertThat(unread).hasText("2");
            acknowledge.run();

            assertThat(unread).hasText("1");
          });

      assertThat(ticketCard(second, number).locator(".support-ticket-unread")).hasCount(0);
      assertNotificationCount(second, previousNotifications);
    }
    assertNotificationCount(browserPage, previousNotifications);
    setTicketWatch(browserPage, false);
    browserPage.navigate("/home");
    RichEditorInput.body(user.locator("#support-reply"))
        .fill("Ohne Beobachtung bleibt die Glocke ruhig.");
    UiActions.complete(user, () -> user.locator("#support-add-reply").click());
    // Erst die tatsächlich eingetroffene Live-Aktualisierung prüfen, dann das Ausbleiben des
    // Zählers.
    assertThat(ticketCard(admin, number).locator(".support-ticket-unread")).hasText("3");
    browserPage.navigate("/admin?section=support");

    assertThat(ticketCard(browserPage, number).locator(".support-ticket-unread")).hasCount(0);
    assertNotificationCount(browserPage, previousNotifications);
    assertNotificationCount(admin, 0);
  }

  private void verifyRequesterClosureSurvivesOlderRead(
      Page requester, String number, int previousNotifications) {
    RichEditorInput.body(requester.locator("#support-reply"))
        .fill("Letzte Nachricht vor dem Nutzerabschluss.");
    UiActions.complete(requester, () -> requester.locator("#support-add-reply").click());
    assertNotificationCount(browserPage, previousNotifications + 1);
    try (Page reader = browserPage.context().newPage()) {
      reader.setViewportSize(browserPage.viewportSize().width, 900);
      reader.navigate("/admin?section=support");
      withDelayedTicketRead(
          reader,
          number,
          acknowledge -> {
            UiActions.complete(requester, () -> requester.locator("#support-close").click());
            assertNotificationCount(browserPage, previousNotifications + 1);

            assertThat(ticketCard(browserPage, number).locator(".support-ticket-status"))
                .hasText(uiTexts.getSupportClosedByRequester());
            Locator unread = ticketCard(browserPage, number).locator(".support-ticket-unread");

            assertThat(unread).hasText("1");
            UiActions.complete(reader, acknowledge);

            assertThat(unread).hasCount(0);
            assertNotificationCount(browserPage, previousNotifications + 1);
            reader.navigate("/home");
          });
    }
  }

  private void withDelayedTicketRead(Page reader, String number, Consumer<Runnable> whileHeld) {
    // Die echte Vaadin-Rückmeldung anhalten, bis die neuere Änderung gespeichert ist.
    Predicate<String> uidl =
        url -> {
          String query = URI.create(url).getRawQuery();
          return query != null && List.of(query.split("&")).contains("v-r=uidl");
        };
    Deque<Route> acknowledgements = new ArrayDeque<>();
    Consumer<Route> hold =
        route -> {
          if (UiActions.carriesSuccessfulReturn(route.request())) {
            acknowledgements.addLast(route);
          } else {
            route.resume();
          }
        };
    reader.route(uidl, hold);
    try {
      reader.bringToFront();
      UiActions.complete(reader, () -> ticketCard(reader, number).click());
      reader.waitForCondition(() -> !acknowledgements.isEmpty());
      whileHeld.accept(() -> acknowledgements.removeFirst().resume());
    } finally {
      reader.unroute(uidl, hold);
      while (!acknowledgements.isEmpty()) {
        acknowledgements.removeFirst().resume();
      }
    }
  }

  private void verifyClaimNotification(
      Page admin, NotificationInboxPage inbox, String number, int previousNotifications) {
    browserPage.navigate("/admin?section=support");

    assertThat(ticketCard(browserPage, number)).isVisible();
    browserPage.locator("#support-filter").click();
    Locator filters = browserPage.locator("#support-filter-panel");
    filters
        .locator("#support-filter-assignment")
        .getByText(uiTexts.getSupportFilterMine(), new Locator.GetByTextOptions().setExact(true))
        .click();
    UiActions.complete(browserPage, () -> filters.locator("#support-filter-apply").click());

    assertThat(browserPage.locator("#support-active-filter-count")).hasText("1");
    assertThat(ticketCard(browserPage, number)).isHidden();
    inbox.openPreview();
    Locator ticketPreviewRow =
        inbox.row(inbox.preview(), uiTexts.getSupportRecoverySubject()).first();
    assertThat(ticketPreviewRow.locator("[data-read=false]")).isVisible();
    String notificationId = ticketPreviewRow.getAttribute("data-notification-id");
    ticketPreviewRow.locator(".cosmos-notification-row-open").click();

    assertThat(inbox.dialog().locator(".cosmos-notification-detail-state"))
        .hasText(uiTexts.getNotificationsUnread());
    Locator target = inbox.dialog().locator(".cosmos-notification-detail-ticket");

    assertThat(target).hasAccessibleName(uiTexts.getNotificationsOpenTicket());
    assertThat(inbox.dialog().locator(".cosmos-notification-detail-account")).hasCount(0);
    target.click();

    assertThat(browserPage)
        .hasURL(
            Pattern.compile(
                "(?=.*[?&]section=support(?:&|$))(?=.*[?&]ticket="
                    + number.substring(1)
                    + "(?:&|$)).*/admin\\?.*"));
    assertThat(browserPage.locator("#support-ticket-panel .support-ticket-number"))
        .hasText(uiTexts.getSupportTicketNumber(number));
    assertThat(browserPage.locator("#support-active-filter-count")).isHidden();
    assertThat(ticketCard(browserPage, number)).isVisible();
    assertThat(browserPage.locator("#support-claim")).isVisible();
    // Erst der sichtbare Verlauf quittiert die darin dargestellte Nachricht.
    assertNotificationCount(browserPage, previousNotifications);
    inbox.open();
    inbox.filter(inbox.inbox(), uiTexts.getNotificationsAll());
    inbox
        .row(inbox.inbox(), uiTexts.getSupportRecoverySubject())
        .locator(".cosmos-notification-row-open")
        .first()
        .click();

    assertThat(inbox.dialog().locator(".cosmos-notification-detail-state"))
        .hasText(uiTexts.getNotificationsRead());
    admin.navigate("/admin?section=support");

    assertThat(ticketCard(admin, number).locator(".support-ticket-unread")).hasText("1");
    UiActions.complete(admin, () -> ticketCard(admin, number).click());
    assertNotificationCount(admin, 0);

    assertThat(admin.locator("#support-ticket-status-note"))
        .hasText(uiTexts.getSupportUnassignedHint());
    UiActions.complete(admin, () -> admin.locator("#support-claim").click());

    assertThat(admin.locator("#support-ticket-status-note")).not().isVisible();
    assertThat(inbox.dialog().locator("[data-relevance=TICKET_ASSIGNED]"))
        .hasText(uiTexts.getNotificationsTicketAssigned());
    assertNotificationCount(browserPage, previousNotifications);
    inbox.closeDetail();
    inbox.openPreview();
    inbox.filter(inbox.preview(), uiTexts.getNotificationsAll());
    Locator assignedPreviewRow =
        inbox.preview().locator("[data-notification-id='" + notificationId + "']");
    assertThat(assignedPreviewRow.locator("[data-relevance=TICKET_ASSIGNED]"))
        .hasText(uiTexts.getNotificationsTicketAssigned());
  }

  private void verifyClosureNotification(
      Page admin, NotificationInboxPage inbox, String number, int previousNotifications) {
    inbox.open();
    inbox.search(uiTexts.getSupportTicketNumber("").strip());
    inbox
        .row(inbox.inbox(), uiTexts.getSupportRequesterClosedNotificationTitle(number))
        .locator(".cosmos-notification-row-open")
        .click();
    admin.navigate("/admin?section=support");
    UiActions.complete(admin, () -> ticketCard(admin, number).click());
    assertNotificationCount(admin, 0);

    assertThat(admin.locator("#support-ticket-status-note"))
        .hasText(uiTexts.getSupportRequesterClosedHint());
    assertThat(admin.locator("#support-add-reply")).not().isVisible();
    UiActions.complete(admin, () -> admin.locator("#support-close").click());

    assertThat(admin.locator("#support-ticket-status-note"))
        .hasText(uiTexts.getSupportClosedHint());
    assertThat(ticketCard(admin, number).locator(".support-ticket-unread")).hasCount(0);
    assertThat(inbox.dialog().locator("[data-relevance=TICKET_CLOSED]"))
        .hasText(uiTexts.getSupportClosed());
    assertNotificationCount(browserPage, previousNotifications);
    inbox.closeDetail();
  }

  private Locator ticketCard(Page target, String number) {
    return target
        .locator(".support-admin-ticket-card")
        .filter(
            new Locator.FilterOptions()
                .setHas(target.getByText(number, new Page.GetByTextOptions().setExact(true))));
  }

  private void verifyOtherTicketCounterSurvivesReading(Page admin, Page requester, String closed) {
    Locator newestRequest =
        requester.locator("#support-ticket-grid").getByText(Pattern.compile("^#[0-9]+$")).first();
    String previous = newestRequest.innerText();
    RichEditorInput.body(requester.locator("#support-reply"))
        .fill("Unabhängiger Vorgang für den Zähler.");
    UiActions.complete(requester, () -> requester.locator("#support-create").click());

    assertThat(newestRequest).not().hasText(previous);
    String other = newestRequest.innerText();
    Locator unread = ticketCard(admin, other).locator(".support-ticket-unread");

    assertThat(unread).hasText("1");
    openAdminTicketFromList(admin, closed);

    assertThat(admin.locator("#support-ticket-panel .support-ticket-number"))
        .hasText(uiTexts.getSupportTicketNumber(closed));
    assertThat(unread).hasText("1");
    assertNotificationCount(admin, 1);
    openAdminTicketFromList(admin, other);
    assertNotificationCount(admin, 0);
    UiActions.complete(admin, () -> admin.locator("#support-claim").click());
    verifyInternalNoteLeavesHiddenConversationUnread(admin, requester, closed, other);
    UiActions.complete(admin, () -> admin.locator("#support-close").click());
  }

  private void openAdminTicketFromList(Page administratorPage, String ticketNumber) {
    if (administratorPage.locator("#support-return-to-list").isVisible()) {
      returnToTicketList(administratorPage);
    }
    UiActions.complete(
        administratorPage, () -> ticketCard(administratorPage, ticketNumber).click());
  }

  private Locator requesterCard(Page requester, String number) {
    return requester
        .locator(".support-user-requests .support-ticket-row")
        .filter(
            new Locator.FilterOptions()
                .setHas(requester.getByText(number, new Page.GetByTextOptions().setExact(true))));
  }

  private void verifyInternalNoteLeavesHiddenConversationUnread(
      Page admin, Page requester, String closed, String other) {
    Locator activeCard = requesterCard(requester, other);

    assertThat(activeCard.locator(".support-ticket-status"))
        .hasText(uiTexts.getSupportInProgress());
    requester.bringToFront();
    UiActions.complete(
        requester,
        () -> requesterCard(requester, closed).locator(".support-ticket-number").click());
    Locator displayedNumber =
        requester.locator(".support-conversation-heading .support-ticket-number");

    assertThat(displayedNumber).hasText(closed);
    Locator composer = RichEditorInput.body(admin.locator("#support-reply"));
    String reply = "Öffentliche Antwort für den Ungelesen-Zähler.";
    composer.fill(reply);
    UiActions.complete(admin, () -> admin.locator("#support-add-reply").click());
    assertThat(admin.locator(".support-message-thread")).containsText(reply);
    assertThat(composer).hasText("");
    Locator unread = activeCard.locator(".support-ticket-unread");

    assertThat(unread).hasText("1");
    assertThat(requester.locator(".support-message-thread")).not().containsText(reply);

    String note = "Interner Vermerk während ein anderer Verlauf geöffnet ist.";
    composer.fill(note);
    // Der Reiter wechselt die Editorbeschriftung. Zuerst muss der Entwurf angekommen sein.
    assertThat(admin.locator("#support-reply .cosmos-rich-editor-clear")).isVisible();
    UiActions.complete(admin, () -> admin.locator("#support-internal-note").click());

    assertThat(admin.locator(".support-admin-editor")).hasAttribute("data-internal", "true");
    assertThat(composer).hasText(note);
    UiActions.complete(admin, () -> admin.locator("#support-add-reply").click());

    assertThat(admin.locator(".support-internal-message")).containsText(note);
    UiActions.complete(requester, () -> requester.locator("#support-reload").click());

    assertThat(unread).hasText("1");
    assertThat(displayedNumber).hasText(closed);
    assertThat(requester.locator(".support-message-thread")).not().containsText(reply);
    UiActions.complete(requester, () -> activeCard.locator(".support-ticket-number").click());

    assertThat(displayedNumber).hasText(other);
    assertThat(requester.locator(".support-message-thread")).containsText(reply);
    assertThat(requester.locator(".support-message-thread")).not().containsText(note);
    assertThat(unread).hasCount(0);
  }

  private void verifyLiveRequesterSwitch(String firstTicket, String otherEmail) {
    browserPage.navigate("/admin?section=support&ticket=" + firstTicket.substring(1));
    Locator avatar = browserPage.locator("#support-detail-requester .cosmos-user-avatar");

    assertThat(avatar).isVisible();
    String firstEmail =
        browserPage.locator("#support-detail-requester .support-admin-person-email").innerText();
    assertIdentityTooltip(browserPage, avatar, "Browser Testuser", firstEmail, false);
    try (BrowserActor other = new BrowserActor(testBrowser)) {
      other.login(otherEmail, BrowserTestAccounts.USER_PASSWORD);
      other.browserPage.setViewportSize(browserPage.viewportSize().width, 1000);
      other.browserPage.navigate("/recovery-help");
      RichEditorInput.body(other.browserPage.locator("#support-reply"))
          .fill("Anfrage eines anderen Testkontos.");
      UiActions.complete(
          other.browserPage, () -> other.browserPage.locator("#support-create").click());
      String number =
          other
              .browserPage
              .locator("#support-ticket-grid .support-ticket-number")
              .first()
              .innerText();
      openAdminTicketFromList(browserPage, number);
      assertIdentityTooltip(browserPage, avatar, "Browser Testuser", otherEmail, false);
      String followUp = "Ergänzung des zweiten Testkontos im Live-Verlauf.";
      RichEditorInput.body(other.browserPage.locator("#support-reply")).fill(followUp);
      UiActions.complete(
          other.browserPage, () -> other.browserPage.locator("#support-add-reply").click());
      Locator message =
          browserPage
              .locator("#admin-support .support-message")
              .filter(new Locator.FilterOptions().setHasText(followUp));

      assertThat(message).isVisible();
      assertIdentityTooltip(
          browserPage,
          message.locator(".cosmos-user-avatar"),
          "Browser Testuser",
          otherEmail,
          false);
      assertIdentityTooltip(browserPage, avatar, "Browser Testuser", otherEmail, false);
    }
  }

  private void assertRequesterCardLayout(Page requester, String number) {
    Locator card = requesterCard(requester, number);

    assertThat(card.locator(".support-ticket-details .support-ticket-number")).hasText(number);
    assertThat(card.locator(".support-ticket-details .support-ticket-title")).isVisible();
    assertThat(card.locator(".support-ticket-details .support-ticket-updated")).isVisible();
    assertThat(card.locator(".support-ticket-indicators .support-ticket-status")).isVisible();
    assertThat(card.locator(".support-admin-ticket-footer")).hasCount(0);
  }

  private void verifyAssignedIdentities(
      Page assignee,
      String number,
      String requesterEmail,
      String assigneeEmail,
      String assigneeName) {
    Locator foreign = browserPage.locator("#support-detail-assignee");
    Locator own = assignee.locator("#support-detail-assignee");
    Locator requester = browserPage.locator("#support-detail-requester");

    assertThat(requester.locator(".support-admin-person-label"))
        .hasText(uiTexts.getSupportRequester());
    assertThat(foreign.locator(".support-admin-person-label"))
        .hasText(uiTexts.getSupportAssigneeColumn());
    assertThat(foreign.locator(".support-admin-person-email")).hasText(assigneeEmail);
    Locator name = foreign.locator(".support-admin-person-name");

    assertThat(name).hasText(assigneeName);
    if (browserPage.viewportSize().width == 390) {
      assertTrue(
          (Boolean)
              name.evaluate(
                  """
                  name => name.getBoundingClientRect().height > parseFloat(getComputedStyle(name).lineHeight)
                      && name.scrollWidth <= name.clientWidth
                  """));
    }
    assertThat(foreign.locator(".support-assignee-self")).hasCount(0);
    assertThat(ticketCard(browserPage, number).locator(".support-assignee-self")).hasCount(0);
    assertThat(own.locator(".support-assignee-self")).hasText(uiTexts.getSupportYou());
    assertThat(ticketCard(assignee, number).locator(".support-assignee-self"))
        .hasText(uiTexts.getSupportYou());
    assertIdentityTooltip(
        browserPage, foreign.locator(".cosmos-user-avatar"), assigneeName, assigneeEmail, true);

    assertThat(requester.locator(".support-admin-person-email")).hasText(requesterEmail);
    assertThat(requester.locator(".support-admin-person-name")).hasText("Browser Testuser");
    assertIdentityTooltip(
        browserPage,
        requester.locator(".cosmos-user-avatar"),
        "Browser Testuser",
        requesterEmail,
        false);

    Locator returnButtonLocator = browserPage.locator("#support-return-to-list");
    boolean detailOverlayOpen = returnButtonLocator.isVisible();
    if (detailOverlayOpen) {
      UiActions.complete(browserPage, returnButtonLocator::click);
      assertThat(foreign).hasCount(0);
    }
    Locator assignedTicketCardLocator = ticketCard(browserPage, number);
    assertIdentityTooltip(
        browserPage,
        assignedTicketCardLocator.locator(".cosmos-user-avatar"),
        assigneeName,
        assigneeEmail,
        false);
    if (detailOverlayOpen) {
      UiActions.complete(browserPage, assignedTicketCardLocator::click);
      assertThat(foreign).isVisible();
    }
  }

  private void assertIdentityTooltip(
      Page view, Locator avatar, String name, String email, boolean keyboard) {
    if (keyboard) {
      view.mouse().move(0, 0);
      view.keyboard().press("Tab");
      avatar.focus();

      assertThat(avatar).isFocused();
    } else {
      avatar.hover();
    }
    Locator tooltip =
        view.getByRole(AriaRole.TOOLTIP).filter(new Locator.FilterOptions().setHasText(email));

    assertThat(tooltip).isVisible();
    assertEquals(name + "\n" + email, tooltip.textContent());
    assertTrue(
        (Boolean)
            tooltip.evaluate(
                """
                text => {
                  const bounds = text.getBoundingClientRect();
                  return bounds.left >= 0 && bounds.right <= document.documentElement.clientWidth;
                }
                """),
        "Die Angaben zum Bearbeiter beziehungsweise Antragsteller müssen im Fenster bleiben.");
  }

  private int notificationCount(Page target) {
    return ((Number)
            target.evaluate(
                """
                () => {
                  const badge = document.querySelector('.cosmos-notification-count');
                  return badge?.getClientRects().length ? Number(badge.textContent) : 0;
                }
                """))
        .intValue();
  }

  private void assertNotificationCount(Page target, int expected) {
    assertThat(target.locator("#account-header-notifications")).isVisible();
    target.waitForCondition(() -> notificationCount(target) == expected);
  }

  private void setTicketWatch(Page target, boolean checked) {
    Locator control = target.locator("#support-subscription");
    // Eine noch laufende Lesequittierung ist keine Bestätigung der Switch-Änderung.
    target
        .waitForResponse(
            response ->
                response.request().method().equals("POST")
                    && response.url().contains("v-r=uidl")
                    && response.request().postData() != null
                    && response.request().postData().contains("\"checked\""),
            () -> control.getByRole(AriaRole.SWITCH).setChecked(checked))
        .finished();
    if (checked) {
      assertThat(control).hasAttribute("checked", "");
    } else {
      assertThat(control).not().hasAttribute("checked", "");
    }
  }

  @Test
  @Tag("ticket-layout")
  @Tag("ticket-panel-style")
  @Tag("follow-up-regression")
  @Tag("ticket-browser-detail")
  @DisplayName("MFA-19: Ticketliste, Panel-Tabs und Auswahlhinweis passen zur verfügbaren Breite")
  void administrativeTicketLayoutKeepsTabsAndCardsUnclipped() {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    browserPage.navigate("/recovery-help");
    CosmosFollowUpChecks.assertNativeRequiredIndicator(browserPage.locator("#support-reply"));
    RichEditorInput.body(browserPage.locator("#support-reply"))
        .fill("Synthetische erste Anfrage für die Layoutprüfung.");
    UiActions.complete(browserPage, () -> browserPage.locator("#support-create").click());
    String ownClosedNumber =
        browserPage
            .locator("#support-ticket-grid")
            .getByText(Pattern.compile("^#[0-9]+$"))
            .first()
            .innerText();
    UiActions.complete(browserPage, () -> browserPage.locator("#support-close").click());
    RichEditorInput.body(browserPage.locator("#support-reply"))
        .fill("Synthetische offene Anfrage für die Layoutprüfung.");
    UiActions.complete(browserPage, () -> browserPage.locator("#support-create").click());

    assertThat(
            browserPage
                .locator("#support-ticket-grid")
                .getByText(Pattern.compile("^#[0-9]+$"))
                .first())
        .not()
        .hasText(ownClosedNumber);
    String ownOpenNumber =
        browserPage
            .locator("#support-ticket-grid")
            .getByText(Pattern.compile("^#[0-9]+$"))
            .first()
            .innerText();
    browserPage.locator("#support-back").click();

    assertThat(browserPage.locator("#account-panel-security")).isVisible();
    browserPage.setViewportSize(1280, 1000);
    browserPage.navigate("/admin?section=support");
    Locator categories = browserPage.locator("#support-ticket-categories");
    Locator hint = browserPage.locator("#support-select-ticket");
    Locator heading = browserPage.locator("#support-page-header");

    assertThat(heading).containsText(uiTexts.getSupportPageDescription());
    assertThat(browserPage.locator("#support-panel .cosmos-panel-description").first())
        .hasText(uiTexts.getSupportInboxDescription());
    assertThat(hint).containsText(uiTexts.getSupportSelectTicket());
    UiActions.complete(browserPage, () -> categories.locator("vaadin-tab").nth(1).click());
    assertTicketLocation("recovery", null);
    verifyTicketCategorySurvivesLanguageChange(categories, heading);

    assertThat(ticketCard(browserPage, ownClosedNumber)).hasCount(1);
    assertThat(ticketCard(browserPage, ownOpenNumber)).hasCount(1);
    verifyUnselectedTicketLayout(categories, ownOpenNumber);
    Locator ticketPanel = browserPage.locator("#support-ticket-panel");
    Locator tools = ticketPanel.locator("#support-ticket-tools");
    Locator footer = ticketPanel.locator("#support-ticket-footer");
    String openNumber = verifyTicketSelectionAfterReload(categories, ticketPanel);
    verifyOpenTicketAndFocusMode(ticketPanel, tools, footer, openNumber);
    verifyAssignedTicketActions(ticketPanel, tools, footer);
    verifyMobileTicketDetailReturn(ticketPanel, openNumber);
    verifyTicketHistoryAndInternalEditor(ticketPanel);
    browserPage.navigate("/recovery-help");

    assertThat(browserPage.locator(".support-history-event")).hasCount(0);
    assertThat(browserPage.locator(".support-internal-message")).hasCount(0);
    assertThat(browserPage.locator(".support-message-copy")).not().containsText("Nur intern:");
    browserPage.locator("#support-back").click();

    assertThat(browserPage.locator("#account-panel-security")).isVisible();
    browserPage.navigate("/notifications");

    assertThat(browserPage.locator(".portal-notification-source-system").first()).isVisible();
  }

  private void verifyTicketCategorySurvivesLanguageChange(Locator categories, Locator heading) {
    Locator selectedCategory = categories.locator("vaadin-tab[selected]");
    assertThat(heading).containsText(uiTexts.getSupportPageDescription());
    UiTexts otherLanguage = new UiTexts(uiTexts.language().equals("de") ? "en" : "de");
    new UserMenu(browserPage).selectLanguage(otherLanguage.language());

    assertThat(heading).containsText(otherLanguage.getSupportPageDescription());
    assertThat(selectedCategory).hasText(otherLanguage.getSupportRecoveryCategory());
    new UserMenu(browserPage).selectTestLanguage();
    browserPage.reload();

    assertThat(selectedCategory).hasText(uiTexts.getSupportRecoveryCategory());
  }

  private void verifyUnselectedTicketLayout(Locator categories, String ownOpenNumber) {
    Locator ticketLayout = browserPage.locator("#support-master-detail");
    Locator selectionHint = browserPage.locator("#support-select-ticket");
    for (int width : new int[] {1280, 1024, 390}) {
      browserPage.setViewportSize(width, 1000);
      assertThat(ticketCard(browserPage, ownOpenNumber)).isVisible();
      assertThat(categories.locator("vaadin-tab[selected]"))
          .hasText(uiTexts.getSupportRecoveryCategory());
      assertTrue(
          (Boolean) browserPage.evaluate("document.documentElement.scrollWidth <= innerWidth"));
      if (width == 390) {
        assertThat(ticketLayout).hasAttribute("overlay", "");
        assertThat(selectionHint).not().isVisible();
      } else if (width == 1280) {
        assertThat(ticketLayout).not().hasAttribute("overlay", "");
        assertThat(selectionHint).isVisible();
      }
    }
  }

  private void verifyMobileTicketDetailReturn(Locator ticketPanel, String ticketNumber) {
    Locator ticketLayout = browserPage.locator("#support-master-detail");
    Locator replyInput = RichEditorInput.body(ticketPanel.locator("#support-reply"));
    Locator returnButton = ticketPanel.locator("#support-return-to-list");
    String previousDraft = replyInput.innerText().strip();

    browserPage.setViewportSize(320, 568);
    assertThat(ticketLayout).hasAttribute("overlay", "");
    assertThat(returnButton).hasAttribute("aria-label", uiTexts.getSupportReturnToTicketList());
    assertThat(ticketPanel.locator("#support-focus-toggle")).not().isVisible();
    Locator replyButton = ticketPanel.locator("#support-add-reply");
    replyButton.scrollIntoViewIfNeeded();
    assertThat(replyButton).isInViewport();

    String draft = "Unsaved mobile reply";
    replyInput.fill(draft);
    returnButton.focus();
    UiActions.complete(browserPage, () -> returnButton.press("Escape"));
    assertTicketListAfterMobileReturn(ticketPanel);
    UiActions.complete(browserPage, () -> ticketCard(browserPage, "#" + ticketNumber).click());
    assertTicketLocation("all", ticketNumber);
    assertThat(replyInput).hasText(draft);

    UiActions.complete(browserPage, returnButton::click);
    assertTicketListAfterMobileReturn(ticketPanel);
    UiActions.complete(browserPage, () -> ticketCard(browserPage, "#" + ticketNumber).click());
    assertTicketLocation("all", ticketNumber);
    assertThat(replyInput).hasText(draft);

    String ticketUrl = browserPage.url();
    browserPage.navigate(ticketUrl);
    assertTicketLocation("all", ticketNumber);
    assertThat(ticketLayout).hasAttribute("overlay", "");
    assertThat(returnButton).isVisible();
    browserPage.setViewportSize(390, 900);
    RichEditorInput.body(ticketPanel.locator("#support-reply")).fill(previousDraft);
  }

  private void assertTicketListAfterMobileReturn(Locator ticketPanel) {
    assertTicketLocation("all", null);
    assertThat(ticketPanel).hasCount(0);
    assertThat(browserPage.locator("#support-ticket-categories vaadin-tab[selected]")).isFocused();
    assertThat(browserPage.locator("#support-select-ticket")).not().isVisible();
  }

  private void verifyTicketHistoryAndInternalEditor(Locator ticketPanel) {
    Locator history = ticketPanel.locator(".support-history-event");
    Locator statusChange = ticketPanel.locator(".support-history-event[data-event=STATUS_CHANGED]");
    assertThat(history).hasCount(2);
    assertThat(statusChange).containsText(uiTexts.getSupportOpen());
    assertThat(statusChange).containsText(uiTexts.getSupportInProgress());
    Locator messageCount = ticketPanel.locator(".support-section-header vaadin-badge");
    assertThat(messageCount).hasText(uiTexts.getSupportMessageCount(1));

    Locator createdTime = ticketPanel.locator("#support-ticket-header .support-ticket-updated");
    String originalTimestamp = createdTime.innerText();
    Locator editor = ticketPanel.locator(".support-admin-editor");
    Locator publicReply = editor.locator("#support-public-reply");
    Locator internalNote = editor.locator("#support-internal-note");
    Locator reply = ticketPanel.locator("#support-reply");
    Locator saveReply = ticketPanel.locator("#support-add-reply");

    assertThat(publicReply).hasAttribute("selected", "");
    assertThat(reply).hasJSProperty("label", uiTexts.getSupportReply());
    UiActions.complete(browserPage, internalNote::click);

    assertThat(editor).hasAttribute("data-internal", "true");
    assertThat(editor.locator(".cosmos-security-warning"))
        .containsText(uiTexts.getSupportInternalSecurityNotice());
    assertThat(reply).hasJSProperty("label", uiTexts.getSupportInternal());
    assertThat(saveReply).hasText(uiTexts.getSupportSaveInternal());
    assertThat(RichEditorInput.body(reply))
        .hasText("Dieser Entwurf bleibt beim Vergrößern erhalten.");
    UiActions.complete(browserPage, publicReply::click);
    assertThat(editor.locator(".cosmos-security-warning"))
        .containsText(uiTexts.getSupportSecurityNotice());

    UiActions.complete(browserPage, internalNote::click);
    RichEditorInput.body(reply).fill("Nur intern: synthetischer Vermerk.");
    UiActions.complete(browserPage, saveReply::click);

    assertThat(ticketPanel.locator(".support-internal-message .support-message-copy"))
        .hasText("Nur intern: synthetischer Vermerk.");
    assertThat(messageCount).hasText(uiTexts.getSupportMessageCount(2));
    assertThat(history).hasCount(2);
    assertThat(createdTime).hasText(originalTimestamp);
    Locator messages = ticketPanel.locator(".support-message-scroll");
    assertTrue(
        (Boolean) messages.evaluate("element => element.scrollWidth <= element.clientWidth"));
  }

  private void verifyAssignedTicketActions(Locator ticketPanel, Locator tools, Locator footer) {
    UiActions.complete(browserPage, () -> tools.locator("#support-claim").click());
    assertThat(ticketPanel.locator("#support-ticket-header"))
        .containsText(uiTexts.getSupportInProgress());
    assertThat(tools.locator("#support-instructions")).isVisible();
    assertThat(footer.locator("#support-add-reply")).isVisible();
    assertThat(footer.locator("#support-close")).isVisible();
    assertThat(ticketPanel.locator("#support-ticket-status-note")).not().isVisible();

    Locator reply = RichEditorInput.body(ticketPanel.locator("#support-reply"));
    String draft = "Dieser Entwurf bleibt beim Vergrößern erhalten.";
    reply.fill(draft);
    Locator focus = ticketPanel.locator("#support-focus-toggle");
    UiActions.complete(browserPage, focus::click);
    UiActions.complete(browserPage, focus::click);
    assertThat(reply).hasText(draft);

    browserPage.locator("#support-instructions").click();
    Locator preview = browserPage.locator("#support-instruction-preview");
    assertThat(preview).hasJSProperty("opened", true);
    browserPage.locator("#support-instruction-preview-cancel").click();
    assertThat(preview).hasJSProperty("opened", false);
  }

  private void verifyOpenTicketAndFocusMode(
      Locator ticketPanel, Locator tools, Locator footer, String openNumber) {
    assertThat(ticketPanel.locator("#support-ticket-header"))
        .containsText(uiTexts.getSupportRecoverySubject());
    assertThat(tools.locator("#support-claim")).isVisible();
    assertThat(footer).not().isVisible();
    assertThat(ticketPanel.locator("#support-ticket-status-note")).isVisible();
    assertThat(ticketPanel.locator(".support-admin-policy-label"))
        .hasText(uiTexts.getSupportSecurityPolicy());
    assertThat(tools.locator("vaadin-switch.cosmos-config-switch")).isVisible();
    browserPage.setViewportSize(1280, 500);
    Locator queueScroll = browserPage.locator(".support-admin-ticket-scroll");
    queueScroll.evaluate("scroller => scroller.scrollTop = scroller.scrollHeight");
    browserPage.waitForCondition(
        () -> ((Number) queueScroll.evaluate("scroller => scroller.scrollTop")).doubleValue() > 0);
    double scrollPosition =
        ((Number) queueScroll.evaluate("scroller => scroller.scrollTop")).doubleValue();
    Locator focus = ticketPanel.locator("#support-focus-toggle");
    UiActions.complete(browserPage, focus::click);
    UiActions.complete(browserPage, focus::click);
    browserPage.waitForCondition(() ->
        Math.abs(
                ((Number) queueScroll.evaluate("scroller => scroller.scrollTop")).doubleValue()
                    - scrollPosition)
            < 2);
    browserPage.setViewportSize(1280, 1000);
    UiActions.complete(browserPage, focus::click);

    assertThat(browserPage.locator(".support-admin-queue")).not().isVisible();
    assertThat(focus).hasAttribute("aria-label", uiTexts.getSupportRestoreSplitView());
    assertTicketLocation("all", openNumber);
    browserPage.waitForCondition(() ->
        (Boolean)
            ticketPanel.evaluate(
                """
                panel => {
                  const detail = panel.getBoundingClientRect();
                  const workspace = document.querySelector('.support-admin-columns');
                  const bounds = workspace.getBoundingClientRect();
                  const style = getComputedStyle(workspace);
                  return Math.abs(detail.width - bounds.width + parseFloat(style.paddingLeft)
                      + parseFloat(style.paddingRight)) < 2;
                }
                """));
    ticketPanel.scrollIntoViewIfNeeded();
    UiActions.complete(browserPage, focus::click);

    assertThat(browserPage.locator(".support-admin-queue")).isVisible();
    assertThat(
            browserPage
                .locator(
                    ".support-admin-ticket-list vaadin-grid-cell-content .support-ticket-number")
                .first())
        .hasText("#" + openNumber);
  }

  private String verifyTicketSelectionAfterReload(Locator categories, Locator ticketPanel) {
    browserPage.setViewportSize(1280, 1000);
    String openNumber =
        browserPage
            .locator(".support-admin-ticket-card .support-ticket-number")
            .first()
            .innerText()
            .substring(1);
    UiActions.complete(
        browserPage, () -> browserPage.locator(".support-admin-ticket-card").first().click());
    assertTicketLocation("recovery", openNumber);
    browserPage.reload();

    assertThat(ticketPanel.locator(".support-ticket-number"))
        .hasText(uiTexts.getSupportTicketNumber("#" + openNumber));
    assertThat(categories.locator("vaadin-tab[selected]"))
        .hasText(uiTexts.getSupportRecoveryCategory());
    UiActions.complete(browserPage, () -> categories.locator("vaadin-tab").first().click());
    assertTicketLocation("all", openNumber);
    browserPage.reload();

    assertThat(categories.locator("vaadin-tab[selected]")).hasText(uiTexts.getSupportAllTickets());
    assertThat(ticketPanel.locator(".support-ticket-number"))
        .hasText(uiTexts.getSupportTicketNumber("#" + openNumber));
    String closedNumber =
        browserPage
            .locator(".support-admin-ticket-card .support-ticket-number")
            .nth(1)
            .innerText()
            .substring(1);
    UiActions.complete(
        browserPage, () -> browserPage.locator(".support-admin-ticket-card").nth(1).click());
    assertTicketLocation("all", closedNumber);
    browserPage.reload();

    assertThat(ticketPanel.locator(".support-ticket-number"))
        .hasText(uiTexts.getSupportTicketNumber("#" + closedNumber));
    UiActions.complete(
        browserPage, () -> browserPage.locator(".support-admin-ticket-card").first().click());
    assertTicketLocation("all", openNumber);
    return openNumber;
  }

  private void assertTicketLocation(String tab, String number) {
    browserPage.waitForCondition(() ->
        (Boolean)
            browserPage.evaluate(
                """
                expected => {
                  const parameters = new URL(window.location.href).searchParams;
                  return parameters.get('section') === 'support'
                      && parameters.get('tab') === expected.tab
                      && (parameters.get('ticket') ?? '') === expected.number;
                }
                """,
                Map.of("tab", tab, "number", number == null ? "" : number)));
  }

  @Test
  @Tag("setup-screen")
  @DisplayName(
      "MFA-17: Verpflichtender Einstieg A nutzt die frische Passwortanmeldung ohne zweite Abfrage")
  void requiredIntroductionReusesFreshPasswordWithoutGrantingPortalAccess() {
    int width = 390;
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    String email = "intro-mfa-" + UUID.randomUUID() + "@example.test";
    new AdminUsersPage(browserPage)
        .createUser(email, BrowserTestAccounts.USER_PASSWORD, true, true);
    try (BrowserActor actor = new BrowserActor(testBrowser)) {
      actor.browserPage.setViewportSize(width, 900);
      LoginPage fresh = new LoginPage(actor.browserPage);
      fresh.open();
      fresh.signInFirstFactor(email, BrowserTestAccounts.USER_PASSWORD);
      new UserMenu(actor.browserPage).selectTestLanguage();

      assertThat(actor.browserPage.locator("#two-factor-introduction-title"))
          .hasText(uiTexts.getTwoFactorRequiredTitle());
      assertThat(actor.browserPage.locator("#two-factor-password")).hasCount(0);
      assertThat(actor.browserPage.locator("#two-factor-submit"))
          .hasText(uiTexts.getTwoFactorBeginSetup());
      assertThat(actor.browserPage.locator("#two-factor-cancel"))
          .hasText(uiTexts.getBaseLogoutButton());
      assertTrue(
          (Boolean)
              actor
                  .browserPage
                  .locator(".two-factor-introduction-art")
                  .evaluate("image => image.complete && image.naturalWidth > 0"));
      assertTrue(
          (Boolean)
              actor.browserPage.evaluate(
                  "document.documentElement.scrollWidth <= window.innerWidth"));
      actor.browserPage.locator("#two-factor-cancel").click();

      assertThat(actor.browserPage).hasURL(Pattern.compile(".*/login$"));
      actor.browserPage.navigate("/home");

      assertThat(actor.browserPage.locator(".public-header")).isVisible();
      actor.browserPage.navigate("/account");

      assertThat(actor.browserPage).hasURL(Pattern.compile(".*/login.*"));
      new UserMenu(actor.browserPage).selectTestLanguage();
      fresh.assertFormVisible();
      fresh.signInFirstFactor(email, BrowserTestAccounts.USER_PASSWORD);
      actor.browserPage.reload();

      assertThat(actor.browserPage.locator("#two-factor-introduction-title")).isVisible();
      actor.browserPage.navigate("/admin");

      assertThat(actor.browserPage).hasURL(Pattern.compile(".*/two-factor.*"));
      actor.browserPage.locator("#two-factor-submit").click();

      assertThat(actor.browserPage.locator("#two-factor-qr")).isVisible();
      assertThat(actor.browserPage.locator("#two-factor-password")).hasCount(0);
      assertEnrollmentControls(actor.browserPage);
      TwoFactorPage.enrollCurrent(actor.browserPage, email);

      assertThat(actor.browserPage).hasURL(Pattern.compile(".*/admin$"));
    }
  }

  private void assertEnrollmentControls(Page enrollment) {
    assertThat(enrollment.locator(".two-factor-app-links a")).hasCount(3);
    assertThat(enrollment.locator(".two-factor-app-compatibility"))
        .hasText(uiTexts.getTwoFactorAppCompatibility());
    assertThat(enrollment.locator("#two-factor-qr")).hasJSProperty("complete", true);
    assertTrue(
        (Boolean)
            enrollment
                .locator("#two-factor-qr-pane")
                .evaluate(
                    """
                    pane => {
                      const image = pane.querySelector('img');
                      return image.complete && image.naturalWidth > 0
                        && pane.scrollWidth <= pane.clientWidth;
                    }
                    """));
    enrollment.locator("#two-factor-manual-tab").click();
    Locator manual = enrollment.locator("#two-factor-manual-key");
    Locator manualInput = manual.locator("textarea");
    // Genau zwei Zeilen aus Base32-Zeichen und Gruppierungsleerzeichen zulassen.
    assertThat(manualInput).hasValue(Pattern.compile("[A-Z2-7 ]+\\n[A-Z2-7 ]+"));
    assertThat(manual).hasJSProperty("value", "");
    assertThat(manualInput).hasAttribute("readonly", "");
    String formattedKey = manualInput.inputValue();
    manualInput.focus();

    assertThat(manual).hasJSProperty("value", "");
    enrollment.context().grantPermissions(java.util.List.of("clipboard-read", "clipboard-write"));
    manual.locator("#two-factor-copy-key").click();

    assertThat(
            enrollment
                .locator("vaadin-notification-card:not([closing])")
                .filter(new Locator.FilterOptions().setHasText(uiTexts.getTwoFactorManualCopied())))
        .isVisible();
    org.junit.jupiter.api.Assertions.assertEquals(
        formattedKey.replace(" ", "").replace("\n", ""),
        enrollment.evaluate("navigator.clipboard.readText()"));
    TwoFactorPage.assertCopyFailure(
        enrollment, manual.locator("#two-factor-copy-key"), uiTexts.getTwoFactorManualCopyFailed());

    assertThat(manualInput).hasValue(formattedKey);
    assertThat(manual).hasJSProperty("value", "");
    UiTexts other = new UiTexts(uiTexts.language().equals("de") ? "en" : "de");
    new UserMenu(enrollment).selectLanguage(other.language());

    assertThat(enrollment.locator("#two-factor-manual-tab")).hasAttribute("selected", "");
    assertThat(manual).hasJSProperty("label", other.getTwoFactorManualLabel());
    assertThat(manualInput).hasValue(formattedKey);
    assertThat(manual).hasJSProperty("value", "");
    new UserMenu(enrollment).selectTestLanguage();

    assertThat(manualInput).hasValue(formattedKey);
    enrollment.locator("#two-factor-qr-tab").click();

    assertThat(enrollment.locator("#two-factor-qr")).isVisible();
    assertThat(enrollment.locator("#two-factor-qr")).hasJSProperty("complete", true);
    assertOtpInput(enrollment);
  }

  private void assertOtpInput(Page enrollment) {
    Locator otp = enrollment.locator("#two-factor-enrollment-code");
    Locator slots = otp.locator("[part=slot]");
    Locator input = otp.locator("input");

    assertThat(slots).hasCount(6);
    assertThat(slots).hasText(new String[] {"•", "•", "•", "•", "•", "•"});
    assertThat(otp.locator("[part=slot][active]:not([filled])")).hasCount(1);
    assertThat(input).not().isFocused();
    input.pressSequentially("12");

    assertThat(otp.locator("[part=slot][filled]")).hasCount(2);
    assertThat(slots.nth(2)).hasAttribute("active", "");
    input.press("Backspace");

    assertThat(input).hasValue("1");
    assertThat(slots.nth(1)).hasAttribute("active", "");
    input.press("ArrowLeft");

    assertThat(slots.first()).hasAttribute("active", "");
    input.press("ArrowRight");

    assertThat(slots.nth(1)).hasAttribute("active", "");
    // Auch eingefügte, vom Add-on auf sechs Ziffern begrenzte Codes werden sofort geprüft.
    for (String copiedCode : new String[] {"1234567", "123 456 7"}) {
      enrollment.evaluate("value => navigator.clipboard.writeText(value)", copiedCode);
      input.press("ControlOrMeta+A");
      input.press("ControlOrMeta+V");

      assertThat(otp).hasAttribute("invalid", "");
      assertThat(input).hasValue("");
      assertThat(
              enrollment
                  .locator("vaadin-notification-card:not([closing])")
                  .filter(
                      new Locator.FilterOptions().setHasText(uiTexts.getTwoFactorInvalidCode())))
          .isVisible();
      assertTrue(
          (Boolean)
              enrollment.evaluate("document.documentElement.scrollWidth <= window.innerWidth"));
    }
    input.fill("");
    enrollment.locator("#two-factor-submit").click();

    assertThat(otp).hasAttribute("invalid", "");
    assertThat(
            enrollment
                .locator("vaadin-notification-card:not([closing])")
                .filter(
                    new Locator.FilterOptions()
                        .setHasText(uiTexts.getBaseValidationRequiredMessage())))
        .isVisible();
    assertThat(enrollment.locator("#two-factor-qr")).isVisible();
  }

  @ParameterizedTest
  @CsvSource({"password,390", "google,1280", "microsoft,390"})
  @DisplayName(
      "MFA-12: Letzter Ersatzcode erlaubt nur den gezielten Wechsel vor neuem Kontozugriff")
  void lastRecoveryCodeReplacesTheLostAuthenticatorWithoutGeneralAccess(
      String provider, int width) {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    String email = "recover-mfa-" + UUID.randomUUID() + "@example.test";
    new AdminUsersPage(browserPage).createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);
    new UserMenu(browserPage).signOut();
    browserPage.setViewportSize(width, 900);
    login.signIn(email, BrowserTestAccounts.USER_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    browserPage.navigate("/account?section=security&tab=portal");
    browserPage.locator("#account-two-factor-setup").click();
    browserPage.locator("#two-factor-password input").fill(BrowserTestAccounts.USER_PASSWORD);
    browserPage.locator("#two-factor-submit").click();
    TwoFactorPage.enrollCurrent(browserPage, email);

    assertThat(browserPage).hasURL(Pattern.compile(".*/account\\?section=security&tab=portal$"));
    new UserMenu(browserPage).selectTestLanguage();
    if (!provider.equals("password")) {
      browserPage.locator("#account-security-tab-providers").click();
      browserPage.locator("#external-connect-" + provider).click();

      assertThat(browserPage.locator("#external-identity-dialog"))
          .not()
          .hasAttribute("opening", "");
      assertThat(browserPage.locator("#external-confirm-factor input")).isFocused();
      browserPage
          .locator("#external-confirm-factor input")
          .pressSequentially(TwoFactorPage.totp(browserPage, email));
      providerIdentity(email);

      assertThat(browserPage.locator("#external-connect-" + provider))
          .hasText(
              uiTexts.getExternalDisconnect(provider.equals("google") ? "Google" : "Microsoft"));
      browserPage.navigate("/account?section=security&tab=portal");
    }
    // Echte Bestätigungen ohne Kontoänderung verbrauchen alle bis auf den letzten ausgegebenen
    // Code.
    int confirmations = TwoFactorPage.remainingRecoveryCodes(email) - 1;
    for (int index = 0; index < confirmations; index++) {
      // Unterschiedliche Zwecke erfordern jeweils einen neuen Nachweis statt einer offenen
      // Freigabe.
      String action = index % 2 == 0 ? "password" : "email";
      browserPage.locator("#account-" + action + "-edit-security").click();
      browserPage.locator("#external-proof-recovery-code-tab").click();
      browserPage
          .locator("#external-confirm-recovery-code input")
          .fill(TwoFactorPage.nextCode(browserPage, email));
      browserPage.locator("#external-confirm-local").click();

      assertThat(browserPage.locator("#account-" + action + "-new")).isVisible();
      browserPage.locator("#account-" + action + "-cancel").click();

      assertThat(browserPage.locator("#account-" + action + "-new")).isHidden();
    }
    String last = TwoFactorPage.nextCode(browserPage, email);
    new UserMenu(browserPage).requestSignOut();

    assertThat(browserPage.locator(".public-header")).isVisible();
    signInUntilSecondFactor(email, provider);
    TwoFactorPage.openLoginHelp(browserPage);
    browserPage.locator("#two-factor-recover").click();

    assertThat(browserPage.locator("#two-factor-panel .cosmos-panel-header"))
        .containsText(uiTexts.getTwoFactorRecoverSubtitle());
    TwoFactorPage.enterCode(browserPage, last);
    browserPage.locator("#two-factor-submit").click();

    assertThat(browserPage.locator("#two-factor-qr")).isVisible();
    try (Page blocked = browserContext.newPage()) {
      blocked.navigate("/account?tab=profile");

      assertThat(blocked).hasURL(Pattern.compile(".*/two-factor.*"));
      assertThat(blocked.locator("#two-factor-qr")).isVisible();
      assertThat(blocked.locator("#account-panel-profile")).hasCount(0);
    }
    browserPage.reload();
    TwoFactorPage.enrollCurrent(browserPage, email);

    assertThat(browserPage).hasURL(Pattern.compile(".*/account\\?section=security&tab=portal$"));
    assertThat(browserPage.locator("#account-two-factor"))
        .containsText(uiTexts.getTwoFactorEnrolled());
    new UserMenu(browserPage).requestSignOut();

    assertThat(browserPage.locator(".public-header")).isVisible();
    signInUntilSecondFactor(email, provider);
    TwoFactorPage.enterCode(browserPage, last);
    browserPage.locator("#two-factor-submit").click();

    assertThat(browserPage.locator("#two-factor-code")).hasAttribute("invalid", "");
    assertThat(browserPage.locator("vaadin-notification-card:not([closing])"))
        .containsText(uiTexts.getTwoFactorInvalidCode());
    String nextCode = TwoFactorPage.nextCode(browserPage, email);
    TwoFactorPage.enterCode(browserPage, nextCode);
    if (nextCode.length() > 6) {
      browserPage.locator("#two-factor-submit").click();
    }
    assertThat(browserPage).hasURL(Pattern.compile(".*/home$"));
  }

  private void signInUntilSecondFactor(String email, String provider) {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    if (provider.equals("password")) {
      login.signInFirstFactor(email, BrowserTestAccounts.USER_PASSWORD);
    } else {
      browserPage.locator("#external-login-" + provider).click();
      providerIdentity(email);
    }
    assertThat(browserPage).hasURL(Pattern.compile(".*/two-factor.*"));
    TwoFactorPage.selectTestLanguageIfNeeded(browserPage);
  }

  @Test
  @DisplayName(
      "MFA-11: Freiwilliger Authenticator wird nur mit eigenem Faktor gewechselt und entfernt")
  @Tag("follow-up-regression")
  void ownAuthenticatorCanBeReplacedAndRemovedWithIndependentProof() {
    int width = 390;
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    String email = "manage-mfa-" + UUID.randomUUID() + "@example.test";
    new AdminUsersPage(browserPage).createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);
    try (BrowserActor user = new BrowserActor(testBrowser)) {
      user.browserPage.setViewportSize(width, 900);
      user.login(email, BrowserTestAccounts.USER_PASSWORD);
      user.browserPage.navigate("/account?section=security&tab=portal");
      user.browserPage.locator("#account-two-factor-setup").click();
      user.browserPage
          .locator("#two-factor-password input")
          .fill(BrowserTestAccounts.USER_PASSWORD);
      user.browserPage.locator("#two-factor-submit").click();
      TwoFactorPage.enrollCurrent(user.browserPage, email);

      assertThat(user.browserPage)
          .hasURL(Pattern.compile(".*/account\\?section=security&tab=portal$"));
      new UserMenu(user.browserPage).selectTestLanguage();
      user.browserPage.locator("#account-two-factor-replace").click();
      Locator actionOtp = user.browserPage.locator("#two-factor-action-factor");

      assertThat(actionOtp.locator("input[slot=input]")).isFocused();
      TwoFactorPage.enterActionCode(
          user.browserPage, TwoFactorPage.nextCode(user.browserPage, email));

      user.browserPage.locator("#two-factor-action-recovery-code input").press("Tab");

      assertThat(user.browserPage.locator("#two-factor-action-confirm")).isVisible();
      assertThat(user.browserPage)
          .hasURL(Pattern.compile(".*/account\\?section=security&tab=portal$"));
      user.browserPage.locator("#two-factor-action-confirm").click();
      TwoFactorPage.enrollCurrent(user.browserPage, email);

      assertThat(user.browserPage)
          .hasURL(Pattern.compile(".*/account\\?section=security&tab=portal$"));
      user.browserPage.locator("#account-two-factor-remove").click();
      TwoFactorPage.enterActionCode(
          user.browserPage, TwoFactorPage.nextCode(user.browserPage, email));
      user.browserPage.locator("#two-factor-action-confirm").click();

      assertThat(user.browserPage.locator("#account-two-factor-setup")).isVisible();
      assertThat(user.browserPage.locator("#account-two-factor vaadin-badge"))
          .hasText(uiTexts.getTwoFactorNotEnrolled());
      assertThat(user.browserPage.locator("vaadin-notification-card:not([closing])"))
          .containsText(uiTexts.getTwoFactorDisabled());
      new UserMenu(user.browserPage).signOut();
    }
  }

  @Test
  @DisplayName(
      "MFA-09: Neue Pflichtregel schützt ein bereits angemeldetes Konto und bleibt konfigurierbar")
  void policyChangesProtectAnExistingSession() {
    int width = 1280;
    browserPage.setViewportSize(width, 900);
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    String email = "policy-mfa-" + UUID.randomUUID() + "@example.test";
    new AdminUsersPage(browserPage).createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);
    try (BrowserActor user = new BrowserActor(testBrowser)) {
      user.login(email, BrowserTestAccounts.USER_PASSWORD);
      try {
        changeUserLoginRule(uiTexts.getTwoFactorModeRequired());
        user.browserPage.navigate("/account?tab=profile");

        assertThat(user.browserPage).hasURL(Pattern.compile(".*/two-factor.*"));
        assertThat(user.browserPage.locator("#account-first-name")).hasCount(0);
        TwoFactorPage.completeIfRequired(
            user.browserPage, email, BrowserTestAccounts.USER_PASSWORD);
        user.browserPage.navigate("/account?section=security&tab=portal");

        assertThat(user.browserPage.locator("#account-two-factor")).isVisible();
      } finally {
        changeUserLoginRule(uiTexts.getTwoFactorModeEnrolled());
        user.browserPage.navigate("/home");
        TwoFactorPage.completeIfRequired(
            user.browserPage, email, BrowserTestAccounts.USER_PASSWORD);
        new UserMenu(user.browserPage).requestSignOut();

        assertThat(user.browserPage.locator(".public-header")).isVisible();
      }
    }
  }

  private void changeUserLoginRule(String label) {
    browserPage.navigate("/admin?section=configuration&group=two_factor");
    TwoFactorPage.completeIfRequired(
        browserPage, BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    browserPage.navigate("/admin?section=configuration&group=two_factor");
    new UserMenu(browserPage).selectTestLanguage();
    browserPage
        .locator("#two-factor-role-tabs vaadin-tab")
        .getByText(uiTexts.getRoleUser(), new Locator.GetByTextOptions().setExact(true))
        .click();
    browserPage.locator("#two-factor-rule-role_user-login [part~='toggle-button']").click();
    browserPage
        .getByRole(AriaRole.OPTION, new Page.GetByRoleOptions().setName(label).setExact(true))
        .click();
    browserPage.locator("#two-factor-save").click();
    TwoFactorPage.enterActionCode(
        browserPage, TwoFactorPage.nextCode(browserPage, BrowserTestAccounts.SUPERADMIN_EMAIL));
    UiActions.complete(
        browserPage, () -> browserPage.locator("#two-factor-action-confirm").click());
    browserPage.waitForCondition(() ->
        java.net.URI.create(browserPage.url()).getPath().equals("/two-factor")
            || browserPage
                .locator("vaadin-notification-card:not([closing])")
                .filter(new Locator.FilterOptions().setHasText(uiTexts.getTwoFactorSaved()))
                .isVisible());
    // Die alte Ansicht darf parallel bereits den neuen Regelstand erkennen und weiterleiten.
    // Ein neuer Tab prüft die neue Anforderung ohne konkurrierende Navigation dieser Ansicht.
    try (Page fresh = browserContext.newPage()) {
      fresh.navigate("/admin?section=configuration&group=two_factor");
      TwoFactorPage.completeIfRequired(
          fresh, BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
      fresh.navigate("/admin?section=configuration&group=two_factor");

      assertThat(fresh.locator("#two-factor-save")).isVisible();
    }
  }

  @Test
  @DisplayName(
      "MFA-10: Echter Anwendungsneustart erhält den vorhandenen Faktorstatus derselben Sitzung")
  void serverRestartDoesNotInventOrDiscardSecondFactorFreshness() throws Exception {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
    browserPage.navigate("/account?section=security&tab=portal");
    try (Page second = browserContext.newPage()) {
      second.navigate("/account?section=security&tab=portal");

      assertThat(second.locator("#account-two-factor")).isVisible();
      BrowserTestRunner.restartTestApplication();
      browserPage.reload();
      second.reload();

      assertThat(browserPage).hasURL(Pattern.compile(".*/account\\?section=security&tab=portal$"));
      assertThat(second).hasURL(Pattern.compile(".*/account\\?section=security&tab=portal$"));
      assertThat(browserPage.locator("#account-two-factor")).isVisible();
      assertThat(second.locator("#account-two-factor")).isVisible();
      assertThat(browserPage.locator("#two-factor-code")).hasCount(0);
    }
  }

  @Test
  @DisplayName("MFA-08: Echter Browserneustart mit Remember-me verlangt einen neuen zweiten Faktor")
  void rememberedFirstFactorDoesNotRestoreThePreviousSecondFactor() {
    LoginPage administrator = new LoginPage(browserPage);
    administrator.open();
    administrator.signIn(
        BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    String email = "remember-mfa-" + UUID.randomUUID() + "@example.test";
    new AdminUsersPage(browserPage).createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);
    try (PersistentBrowserActor actor = new PersistentBrowserActor(playwrightRuntime, profile)) {
      LoginPage login = new LoginPage(actor.browserPage);
      login.open();
      actor
          .browserPage
          .getByRole(
              AriaRole.SWITCH,
              new Page.GetByRoleOptions()
                  .setName(uiTexts.getLoginRememberMeCheckbox())
                  .setExact(true))
          .setChecked(true);
      login.signIn(email, BrowserTestAccounts.USER_PASSWORD);
      actor.browserPage.navigate("/account?section=security&tab=portal");
      actor.browserPage.locator("#account-two-factor-setup").click();
      actor
          .browserPage
          .locator("#two-factor-password input")
          .fill(BrowserTestAccounts.USER_PASSWORD);
      actor.browserPage.locator("#two-factor-submit").click();
      TwoFactorPage.enrollCurrent(actor.browserPage, email);

      assertThat(actor.browserPage)
          .hasURL(Pattern.compile(".*/account\\?section=security&tab=portal$"));
      new UserMenu(actor.browserPage).selectTestLanguage();
    }
    try (PersistentBrowserActor actor =
        new PersistentBrowserActor(playwrightRuntime, profile, "two-factor")) {
      assertThat(actor.browserPage.locator("#two-factor-code")).isVisible();
      assertThat(actor.browserPage.locator("#admin-sidebar")).hasCount(0);
      TwoFactorPage.completeIfRequired(actor.browserPage, email, BrowserTestAccounts.USER_PASSWORD);
      actor.browserPage.navigate("/account?tab=sessions");
      actor.browserPage.locator("#account-logout-others").click();
      actor.browserPage.locator("#sessions-confirmation-submit").click();
      new UserMenu(actor.browserPage).signOut();
    }
  }

  @Test
  @Tag("ticket-browser-detail")
  @DisplayName(
      "MFA-07: Admin übernimmt eine eingeschränkte Hilfsanfrage und sendet die geprüfte Anleitung")
  @Tag("recovery-instructions")
  @Tag("follow-up-regression")
  @Tag("component-follow-up")
  @Tag("native-confirmations")
  void recoverySupportRemainsContactInsteadOfFactorReset() {
    int width = 390;
    browserPage.setViewportSize(width, 900);
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    String email = "support-mfa-" + UUID.randomUUID() + "@example.test";
    new AdminUsersPage(browserPage).createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);
    new UserMenu(browserPage).signOut();
    login.signIn(email, BrowserTestAccounts.USER_PASSWORD);
    browserPage.navigate("/account?section=security&tab=portal");
    browserPage.locator("#account-two-factor-setup").click();
    browserPage.locator("#two-factor-password input").fill(BrowserTestAccounts.USER_PASSWORD);
    browserPage.locator("#two-factor-submit").click();
    TwoFactorPage.enrollCurrent(browserPage, email);

    assertThat(browserPage).hasURL(Pattern.compile(".*/account\\?section=security&tab=portal$"));
    new UserMenu(browserPage).selectTestLanguage();
    new UserMenu(browserPage).signOut();
    login.signInFirstFactor(email, BrowserTestAccounts.USER_PASSWORD);
    TwoFactorPage.openLoginHelp(browserPage);
    browserPage.locator("#two-factor-help").click();

    assertThat(browserPage.locator("#account-support")).isVisible();
    RichEditorInput.body(browserPage.locator("#support-reply"))
        .fill("Synthetische Bitte um Hilfe mit meinen Ersatzcodes.");
    UiActions.complete(browserPage, () -> browserPage.locator("#support-create").click());

    assertThat(browserPage.locator("#support-request-count"))
        .hasText(uiTexts.getSupportRequestCount(1));
    String ticketNumber =
        browserPage
            .locator("#support-ticket-grid")
            .getByText(Pattern.compile("^#[0-9]+$"))
            .first()
            .innerText();
    try (BrowserActor administrator = new BrowserActor(testBrowser)) {
      administrator.login(
          BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
      Page admin = administrator.browserPage;
      new UserMenu(admin).selectTestLanguage();
      admin.setViewportSize(width, 900);
      admin.navigate("/admin?section=support");
      Locator ticketCategories = admin.locator("#support-ticket-categories");

      assertThat(ticketCategories).containsText(uiTexts.getSupportAllTickets());
      UiActions.complete(
          admin, () -> ticketCategories.getByText(uiTexts.getSupportRecoveryCategory()).click());
      Locator ticket =
          admin
              .locator("#support-ticket-grid")
              .getByText(ticketNumber, new Locator.GetByTextOptions().setExact(true));
      UiActions.complete(admin, ticket::click);

      assertThat(admin.locator("#admin-support .support-message[data-side=other]"))
          .containsText("Synthetische Bitte um Hilfe mit meinen Ersatzcodes.");
      UiActions.complete(admin, () -> admin.locator("#support-claim").click());
      String assigneeName =
          admin.locator("#support-detail-assignee .cosmos-user-avatar").getAttribute("aria-label");

      assertThat(browserPage.locator("#support-ticket-grid"))
          .containsText(uiTexts.getSupportInProgress());
      assertThat(admin.locator("#admin-support .cosmos-security-warning")).isVisible();
      assertThat(admin.locator("#support-add-reply")).isVisible();
      verifyPublicAndInternalRecoveryReplies(admin, assigneeName);
      verifyRecoveryInstructions(administrator, email);
      RichEditorInput.body(browserPage.locator("#support-reply"))
          .fill("Dieser Entwurf gehört nur zur alten Anfrage.");
      UiActions.complete(admin, () -> admin.locator("#support-close").click());

      assertThat(browserPage.locator("#support-ticket-grid"))
          .containsText(uiTexts.getSupportClosed());
      assertThat(browserPage.locator("#support-create")).isVisible();
      assertThat(RichEditorInput.body(browserPage.locator("#support-reply"))).hasText("");
      UiActions.complete(browserPage, () -> browserPage.locator("#support-reload").click());

      assertThat(browserPage.locator("vaadin-notification-card:not([closing])"))
          .containsText(uiTexts.getSupportRefreshed());
      RichEditorInput.body(browserPage.locator("#support-reply"))
          .fill("Eine zweite isolierte Anfrage.");
      UiActions.complete(browserPage, () -> browserPage.locator("#support-create").click());

      assertThat(browserPage.locator("#support-request-count"))
          .hasText(uiTexts.getSupportRequestCount(2));
      UiActions.complete(browserPage, () -> browserPage.locator("#support-close").click());
      verifyTicketSelectionKeepsReplyDraft(ticketNumber);
      new UserMenu(admin).signOut();
    }
    browserPage.navigate("/admin");

    assertThat(browserPage).hasURL(Pattern.compile(".*/recovery-help$"));
    browserPage.locator("#support-sign-out").click();
    new LoginPage(browserPage).assertFormVisible();
    login.signIn(email, BrowserTestAccounts.USER_PASSWORD);
    browserPage.navigate("/admin?section=support&ticket=" + ticketNumber.substring(1));

    assertThat(browserPage.locator("#support-ticket-panel, #admin-nav-support")).hasCount(0);
  }

  private void verifyTicketSelectionKeepsReplyDraft(String oldestTicketNumber) {
    Locator ticketList = browserPage.locator("#support-ticket-grid");
    Locator createRequestButton = browserPage.locator("#support-create");
    Locator replyInput = RichEditorInput.body(browserPage.locator("#support-reply"));
    assertThat(createRequestButton).isVisible();
    replyInput.fill("Dritte synthetische Wiederherstellungsanfrage");
    UiActions.complete(browserPage, createRequestButton::click);
    assertThat(browserPage.locator("#support-request-count"))
        .hasText(uiTexts.getSupportRequestCount(3));

    Locator selectedTicket = ticketList.locator(".support-user-ticket-button[aria-pressed=true]");
    String newestTicketLabel = selectedTicket.getAttribute("aria-label");
    Locator newestTicket =
        ticketList.getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName(newestTicketLabel).setExact(true));
    Locator oldestTicket =
        ticketList
            .locator(".support-user-ticket-button")
            .filter(new Locator.FilterOptions().setHasText(oldestTicketNumber));
    verifyNativeTicketReplyClears(replyInput);
    String replyDraft = "Diese Antwort bleibt ein Entwurf.";
    replyInput.fill(replyDraft);

    ticketList.scrollIntoViewIfNeeded();
    UiActions.complete(browserPage, () -> oldestTicket.press("Enter"));
    assertThat(oldestTicket).hasAttribute("aria-pressed", "true");
    UiActions.complete(browserPage, () -> newestTicket.press("Space"));

    assertThat(newestTicket).hasAttribute("aria-pressed", "true");
    assertThat(replyInput).hasText(replyDraft);
    UiActions.complete(
        browserPage,
        () ->
            newestTicket.click(
                new Locator.ClickOptions().setModifiers(List.of(KeyboardModifier.CONTROL))));
    assertThat(newestTicket).hasAttribute("aria-pressed", "false");
    UiActions.complete(browserPage, newestTicket::click);
    assertThat(replyInput).hasText(replyDraft);
    verifyOwnTicketActionsOnNarrowScreen(newestTicket, replyInput, replyDraft);
  }

  private void verifyOwnTicketActionsOnNarrowScreen(
      Locator ticket, Locator replyInput, String replyDraft) {
    ViewportSize viewport = browserPage.viewportSize();
    browserPage.setViewportSize(320, 760);
    try {
      Locator actions = browserPage.locator(".support-conversation-actions");
      actions.scrollIntoViewIfNeeded();
      Locator header =
          browserPage
              .locator(".support-section-header")
              .filter(new Locator.FilterOptions().setHas(actions));
      BoundingBox headerBounds = header.boundingBox();
      for (Locator action : actions.getByRole(AriaRole.BUTTON).all()) {
        assertThat(action).isVisible();
        BoundingBox bounds = action.boundingBox();
        assertTrue(bounds.x >= headerBounds.x - 1);
        assertTrue(bounds.x + bounds.width <= headerBounds.x + headerBounds.width + 1);
      }

      Locator refreshButton = browserPage.locator("#support-reload");
      UiActions.complete(browserPage, refreshButton::click);
      assertThat(replyInput).hasText(replyDraft);

      Locator backButton = actions.locator("#support-return-to-own-list");
      UiActions.complete(browserPage, backButton::click);
      assertThat(ticket).hasAttribute("aria-pressed", "false");
      assertThat(refreshButton).isFocused();
      UiActions.complete(browserPage, refreshButton::click);
      assertThat(ticket).hasAttribute("aria-pressed", "false");

      UiActions.complete(browserPage, ticket::click);
      assertThat(replyInput).hasText(replyDraft);
      UiActions.complete(browserPage, () -> actions.locator("#support-close").click());
    } finally {
      browserPage.setViewportSize(viewport.width, viewport.height);
    }
  }

  private void verifyNativeTicketReplyClears(Locator replyInput) {
    Locator replyField = browserPage.locator("#support-reply");
    Locator clearReplyButton = replyField.locator(".cosmos-rich-editor-clear");
    String unsentMessage = "Erste Zeile\nZweite Zeile";
    assertThat(clearReplyButton).not().isVisible();

    replyInput.fill(unsentMessage);
    clearReplyButton.click();
    assertThat(replyInput).hasText("");

    replyInput.fill(unsentMessage);
    replyInput.press("Escape");
    assertThat(replyInput).hasText("");
    assertThat(clearReplyButton).not().isVisible();
  }

  private void verifyPublicAndInternalRecoveryReplies(Page admin, String assigneeName) {
    String draft = "Eine Antwort bleibt beim Aktualisieren erhalten.";
    String followUp = "Eine synthetische Ergänzung zur Anfrage.";
    String privateNote = "Synthetischer interner Vermerk.";
    String publicReply = "Eine sichtbare Rückmeldung aus der Administration.";
    Locator adminComposer = RichEditorInput.body(admin.locator("#support-reply"));
    adminComposer.fill(draft);
    RichEditorInput.body(browserPage.locator("#support-reply")).fill(followUp);
    UiActions.complete(browserPage, () -> browserPage.locator("#support-add-reply").click());

    assertThat(admin.locator(".support-message-thread")).containsText(followUp);
    assertThat(adminComposer).hasText(draft);
    adminComposer.fill(privateNote);
    admin.locator("#support-internal-note").click();
    Locator requesterThread = browserPage.locator("#account-support .support-message-thread");
    String requesterCountBeforeNote = browserPage.locator("#support-request-count").innerText();
    Locator requesterMessageCount =
        browserPage
            .locator("#account-support .support-section-count")
            .filter(new Locator.FilterOptions().setHasText(uiTexts.getSupportMessageCount(2)));

    assertThat(requesterMessageCount).isVisible();
    UiActions.complete(admin, () -> admin.locator("#support-add-reply").click());

    assertThat(admin.locator(".support-internal-message")).containsText(privateNote);
    adminComposer.fill(publicReply);
    UiActions.complete(admin, () -> admin.locator("#support-add-reply").click());

    assertThat(browserPage.locator(".support-message-thread")).containsText(publicReply);
    assertThat(browserPage.locator(".support-message-thread")).not().containsText(privateNote);
    assertThat(browserPage.locator("#support-request-count")).hasText(requesterCountBeforeNote);
    assertThat(
            browserPage.getByText(
                uiTexts.getSupportMessageCount(3), new Page.GetByTextOptions().setExact(true)))
        .isVisible();
    assertThat(requesterThread).not().containsText(BrowserTestAccounts.SUPERADMIN_EMAIL);
    assertThat(requesterThread).not().containsText(assigneeName);
    assertThat(browserPage.locator("#account-support .support-message-sender"))
        .hasText(uiTexts.getSupportMessageSupport());
  }

  private void verifyRecoveryInstructions(BrowserActor administrator, String email) {
    Page admin = administrator.browserPage;
    admin.locator("#support-instructions").click();

    assertThat(admin.locator("#support-instruction-preview")).hasJSProperty("opened", true);
    assertThat(admin.locator("#support-instruction-preview"))
        .containsText(uiTexts.getSupportRecoveryInstructions().lines().findFirst().orElseThrow());
    assertThat(admin.locator("#support-instruction-preview .support-instruction-step")).hasCount(4);
    assertThat(admin.locator("#support-instruction-preview .cosmos-security-warning")).isVisible();
    admin.locator("#support-instruction-preview-submit").click();

    Locator queuedNotice = admin.locator("vaadin-notification-card:not([closing])");
    assertThat(queuedNotice).containsText(uiTexts.getSupportQueued());
    queuedNotice.getByRole(AriaRole.BUTTON).click();
    assertThat(queuedNotice).hasCount(0);
    new MailpitInbox(administrator.browserContext)
        .awaitSecurityMail(email, uiTexts.getSupportRecoverySubject());
    Locator guide = browserPage.locator(".support-instruction-message");

    assertThat(guide).containsText(uiTexts.getSupportInstructionMessageTitle());
    assertThat(guide.locator(".support-instruction-details")).not().hasAttribute("opened", "");
    guide.evaluate("element => element.scrollIntoView({block: 'nearest'})");
    UiActions.complete(browserPage, () -> guide.locator(".support-instruction-toggle").click());

    assertThat(guide.locator(".support-instruction-details")).hasAttribute("opened", "");
    assertThat(guide.locator(".support-instruction-step")).hasCount(4);
    assertThat(guide.locator(".cosmos-security-warning")).isVisible();
    browserPage.setViewportSize(390, 650);
    assertTouchScroll(browserPage, browserPage.locator("html"));
    browserPage.setViewportSize(390, 900);
    Locator thread = browserPage.locator("#account-support .support-message-scroll");
    thread.scrollIntoViewIfNeeded();
    assertTouchScroll(browserPage, thread);
    UiActions.complete(browserPage, () -> browserPage.locator("#support-reload").click());

    assertThat(guide.locator(".support-instruction-details")).hasAttribute("opened", "");
  }

  @ParameterizedTest
  @CsvSource({"google,390", "microsoft,1280"})
  @DisplayName(
      "MFA-05: Externes Konto richtet 2FA sicher ein, bestätigt neu und verbindet einen zweiten Anbieter")
  void externalAccountEnrollmentAndIndependentSensitiveProof(String provider, int width) {
    browserPage.setViewportSize(width, 900);
    String identity = "mfa-" + UUID.randomUUID() + "@gmail.com";
    browserPage.navigate("/login");
    browserPage.locator("#external-login-" + provider).click();
    providerIdentity(identity);
    browserPage.locator("#external-register-first input").fill("Browser");
    browserPage.locator("#external-register-last input").fill("Testuser");
    browserPage.locator("#external-register-submit").click();
    if (provider.equals("microsoft")) {
      MailpitInbox inbox = new MailpitInbox(browserContext);
      try (Page activation = inbox.openVerificationLink(inbox.awaitVerificationMail(identity))) {
        assertThat(activation.locator(".public-panel")).isVisible();
      }
      browserPage.navigate("/login");
      browserPage.locator("#external-login-" + provider).click();
      providerIdentity(identity);
    }
    assertThat(browserPage).hasURL(Pattern.compile(".*/home$"));
    browserPage.navigate("/account?section=security&tab=portal");
    browserPage.locator("#account-two-factor-setup").click();
    browserPage.locator("#two-factor-confirm-" + provider).click();
    providerIdentity(identity);
    if (provider.equals("google")) {
      assertThat(browserPage.locator("#two-factor-code")).isVisible();
      browserPage
          .locator("#two-factor-code input")
          .fill(new MailpitInbox(browserContext).awaitAuthenticatorSetupCode(identity));
      browserPage.locator("#two-factor-submit").click();
    }
    TwoFactorPage.enrollCurrent(browserPage, identity);

    assertThat(browserPage).hasURL(Pattern.compile(".*/account\\?section=security&tab=portal$"));
    new UserMenu(browserPage).signOut();
    browserPage.locator("#external-login-" + provider).click();
    providerIdentity(identity);

    assertThat(browserPage).hasURL(Pattern.compile(".*/two-factor$"));
    TwoFactorPage.completeIfRequired(browserPage, identity, null);

    assertThat(browserPage).hasURL(Pattern.compile(".*/home$"));
    browserPage.navigate("/account?section=security&tab=portal");
    new UserMenu(browserPage).selectTestLanguage();
    browserPage.locator("#account-password-edit-security").click();

    assertThat(browserPage.locator("#external-confirm-password")).isHidden();
    assertThat(browserPage.locator("#external-confirm-" + provider)).hasCount(0);
    browserPage.locator("#external-confirm-factor input").fill("123");
    browserPage.locator("#external-confirm-local").click();

    assertThat(browserPage.locator("#external-confirm-factor")).hasJSProperty("invalid", true);
    assertThat(browserPage.locator("vaadin-notification-card:not([closing])"))
        .containsText(uiTexts.getBaseValidationRequiredMessage());
    assertThat(browserPage.locator("vaadin-notification-card:not([closing])"))
        .hasAttribute("theme", Pattern.compile(".*cosmos-reference-error.*"));
    browserPage
        .locator("vaadin-notification-card:not([closing])")
        .getByRole(AriaRole.BUTTON)
        .click();
    browserPage
        .locator("#external-confirm-factor input")
        .fill(TwoFactorPage.totp(browserPage, identity));
    browserPage.locator("#external-confirm-local").click();
    browserPage.locator("#account-password-new input").fill("OwnOptionalPortal1!");
    browserPage.locator("#account-password-confirm input").fill("OwnOptionalPortal1!");
    browserPage.locator("#account-password-save").click();

    assertThat(browserPage.locator("vaadin-notification-card:not([closing])"))
        .containsText(uiTexts.getAccountSecurityPasswordSuccess());
    browserPage.locator("#account-security-tab-providers").click();
    String second = provider.equals("google") ? "microsoft" : "google";
    browserPage.locator("#external-connect-" + second).click();

    assertThat(browserPage.locator("#external-confirm-factor input")).isFocused();
    browserContext.grantPermissions(List.of("clipboard-read", "clipboard-write"));
    pasteOtp(browserPage, TwoFactorPage.totp(browserPage, identity));
    providerIdentity("linked-" + UUID.randomUUID() + "@gmail.com");

    assertThat(browserPage.locator("#external-connect-" + second))
        .hasText(uiTexts.getExternalDisconnect(second.equals("google") ? "Google" : "Microsoft"));
  }

  private void providerIdentity(String identity) {
    assertThat(browserPage.locator("#fixture-email")).isVisible();
    browserPage.locator("#fixture-email").fill(identity);
    browserPage.locator("#fixture-mode").selectOption("valid");
    browserPage.locator("#fixture-signin").click();
  }

  @Test
  @DisplayName(
      "MFA-01: Authenticator einrichten und dieselbe Sitzung bei Refresh und weiterem Tab erhalten")
  void requiredAuthenticatorSetupAndSessionContinuity() {
    int width = 1280;
    browserPage.setViewportSize(width, 900);
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signInFirstFactor(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);

    assertThat(browserPage).hasURL(Pattern.compile(".*/two-factor$"));
    assertThat(browserPage.locator("#two-factor-panel")).isVisible();
    if (browserPage.locator("#two-factor-password").isVisible()) {
      browserPage.locator("#two-factor-password input").fill("WrongSetupPassword!");
      browserPage.locator("#two-factor-submit").click();

      assertThat(browserPage.locator("#two-factor-password")).hasAttribute("invalid", "");
      assertThat(browserPage.locator("vaadin-notification-card:not([closing])"))
          .containsText(uiTexts.getAccountSecurityWrongPassword());
    }
    TwoFactorPage.completeIfRequired(
        browserPage, BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);

    assertThat(browserPage).hasURL(Pattern.compile(".*/admin$"));
    browserPage.reload();

    assertThat(browserPage.locator("#admin-sidebar")).isAttached();
    try (Page tab = browserContext.newPage()) {
      tab.navigate("/account?section=security&tab=portal");
      new UserMenu(tab).selectTestLanguage();

      assertThat(tab.locator("#account-two-factor")).containsText(uiTexts.getTwoFactorEnrolled());
      assertThat(tab).hasURL(Pattern.compile(".*/account\\?section=security&tab=portal$"));
    }
    browserPage.navigate("/account?section=security&tab=portal");
    new UserMenu(browserPage).selectTestLanguage();

    assertThat(browserPage.locator("#account-two-factor"))
        .containsText(uiTexts.getTwoFactorEnrolled());
  }

  @Test
  @DisplayName("MFA-02: Neue Ersatzcodes nach eigener Bestätigung und geschütztes PDF")
  @Tag("recovery-output")
  void protectedRecoveryCodeIssuance() throws Exception {
    int width = 390;
    browserPage.setViewportSize(width, 900);
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
    browserPage.navigate("/account?section=security&tab=portal");
    browserPage.locator("#account-two-factor-renew").click();
    assertAccountActionCodeLayout();
    browserPage.locator("#two-factor-action-help").click();

    assertThat(browserPage.locator("#account-support")).isVisible();
    browserPage.locator("#support-back").click();

    assertThat(browserPage.locator("#account-two-factor-renew")).isVisible();
    assertThat(browserPage.locator("#two-factor-action-confirm")).isHidden();
    browserPage.locator("#account-two-factor-renew").click();
    TwoFactorPage.enterActionCode(
        browserPage, TwoFactorPage.nextCode(browserPage, BrowserTestAccounts.ADMIN_EMAIL));
    try (Page previous = browserContext.newPage()) {
      previous.navigate("/account?section=security&tab=portal");
      Locator oldRenew = previous.locator("#account-two-factor-renew");

      assertThat(oldRenew).isVisible();
      browserPage.locator("#two-factor-action-confirm").click();

      assertThat(browserPage.locator("#two-factor-recovery-toggle")).isVisible();
      oldRenew.click();

      assertThat(previous).hasURL(browserPage.url());
      assertThat(previous.locator("#two-factor-recovery-toggle")).isVisible();
    }
    java.time.Instant shortProofExpired = java.time.Instant.now().plusSeconds(301);
    String outputPage = browserPage.url();
    String url = assertRestrictedRecoveryOutput(outputPage);
    TwoFactorPage.captureCodes(browserPage, BrowserTestAccounts.ADMIN_EMAIL);
    java.util.List<String> originalCodes = TwoFactorPage.recoveryCodeValues(browserPage);
    for (int index = 1; index <= 10; index++) {
      assertThat(browserPage.locator("#two-factor-recovery-code-" + index))
          .hasJSProperty("value", "");
      assertThat(browserPage.locator("#two-factor-recovery-code-" + index + " input"))
          .hasAttribute("readonly", "");
    }
    verifyUnavailableRecoveryDownload(url, outputPage, originalCodes);
    com.microsoft.playwright.Download download =
        browserPage.waitForDownload(() -> browserPage.locator("#two-factor-download-pdf").click());
    org.junit.jupiter.api.Assertions.assertNull(download.failure());
    byte[] bytes = java.nio.file.Files.readAllBytes(download.path());

    assertEquals("%PDF-", new String(bytes, 0, 5, java.nio.charset.StandardCharsets.US_ASCII));
    assertThat(browserPage).hasURL(outputPage);
    org.junit.jupiter.api.Assertions.assertEquals(
        originalCodes, TwoFactorPage.recoveryCodeValues(browserPage));
    // Die echte Fünf-Minuten-Frist darf nur den kurzen Sicherheitsnachweis beenden,
    // nicht die noch unbestätigte sitzungsgebundene Codeausgabe oder deren PDF.
    browserPage.waitForCondition(
        () -> java.time.Instant.now().isAfter(shortProofExpired),
        new Page.WaitForConditionOptions().setTimeout(310_000));
    browserPage.reload();
    org.junit.jupiter.api.Assertions.assertEquals(
        originalCodes, TwoFactorPage.recoveryCodeValues(browserPage));
    com.microsoft.playwright.Download laterDownload =
        browserPage.waitForDownload(() -> browserPage.locator("#two-factor-download-pdf").click());
    org.junit.jupiter.api.Assertions.assertNull(laterDownload.failure());
    byte[] laterBytes = java.nio.file.Files.readAllBytes(laterDownload.path());

    assertEquals("%PDF-", new String(laterBytes, 0, 5, java.nio.charset.StandardCharsets.US_ASCII));
    assertThat(browserPage).hasURL(outputPage);
    browserPage.locator("#two-factor-codes-saved input").setChecked(true);
    browserPage.locator("#two-factor-submit").click();

    assertThat(browserPage).hasURL(Pattern.compile(".*/account\\?section=security&tab=portal$"));
    org.junit.jupiter.api.Assertions.assertTrue(
        ((Number)
                    browserPage.evaluate(
                        "async url => (await fetch(url, {cache:'no-store'})).status", url))
                .intValue()
            >= 400);
  }

  private String assertRestrictedRecoveryOutput(String outputPage) {
    assertThat(browserPage.locator("#two-factor-recovery-codes")).isVisible();
    browserPage.locator("#two-factor-recovery-toggle").click();

    assertThat(browserPage.locator("#two-factor-recovery-codes")).isHidden();
    assertThat(browserPage.locator("#two-factor-submit")).isDisabled();
    assertThat(browserPage.locator("#two-factor-cancel")).isHidden();
    assertThat(browserPage.locator(".public-header a.public-brand")).hasCount(0);
    assertThat(browserPage.locator("#public-nav-home, #public-nav-login, #public-nav-register"))
        .hasCount(0);
    assertThat(browserPage.locator(".public-languages vaadin-button")).hasCount(2);
    try (Page second = browserContext.newPage()) {
      for (String path : List.of("/home", "/admin", "/account", "/recovery-help")) {
        second.navigate(path);

        assertThat(second).hasURL(outputPage);
        assertThat(second.locator("#two-factor-recovery-toggle")).isVisible();
      }
    }
    assertThat(
            browserPage.getByRole(
                AriaRole.BUTTON,
                new Page.GetByRoleOptions()
                    .setName(uiTexts.getTwoFactorDownloadPdf())
                    .setExact(true)))
        .isVisible();
    String url = browserPage.locator("#two-factor-download-pdf").getAttribute("data-download-url");
    @SuppressWarnings("unchecked")
    Map<String, Object> pdf =
        (Map<String, Object>)
            browserPage.evaluate(
                "async url => { const response = await fetch(url, {cache:'no-store'}); return {status:response.status, cache:response.headers.get('cache-control'), size:(await response.arrayBuffer()).byteLength}; }",
                url);
    org.junit.jupiter.api.Assertions.assertEquals(200, ((Number) pdf.get("status")).intValue());
    org.junit.jupiter.api.Assertions.assertTrue(((String) pdf.get("cache")).contains("no-store"));
    org.junit.jupiter.api.Assertions.assertTrue(((Number) pdf.get("size")).intValue() > 1000);
    return url;
  }

  private void assertAccountActionCodeLayout() {
    Locator dialog = browserPage.locator("#two-factor-action-dialog");
    Locator appCode = dialog.locator("#two-factor-action-factor");
    Locator appCodeTab = dialog.locator("#two-factor-action-app-code-tab");

    assertThat(appCode.locator("input[slot=input]")).isFocused();
    assertThat(dialog.locator(".cosmos-overlay-close")).isVisible();
    assertThat(appCodeTab).hasAttribute("selected", "");
    Locator recoveryCodeTab = dialog.locator("#two-factor-action-recovery-code-tab");
    UiActions.complete(browserPage, recoveryCodeTab::click);

    assertThat(recoveryCodeTab).hasAttribute("selected", "");
    assertThat(dialog.locator("#two-factor-action-recovery-code input")).isVisible();
    assertThat(appCode).isHidden();
  }

  private void verifyUnavailableRecoveryDownload(
      String url, String outputPage, List<String> originalCodes) {
    // Ein tatsächlich nicht verfügbarer Codesatz wird vom geschützten Serverendpunkt
    // abgelehnt. Die native Downloadaktion muss auch dabei die sichtbare Ausgabe erhalten.
    String unavailable = "/internal/two-factor/recovery/" + UUID.randomUUID() + "/codes.pdf";
    browserPage
        .locator("#two-factor-download-pdf")
        .evaluate("(button, url) => button.setAttribute('data-download-url', url)", unavailable);
    java.util.List<com.microsoft.playwright.Download> failedDownloads = new java.util.ArrayList<>();
    java.util.function.Consumer<com.microsoft.playwright.Download> captureDownload =
        failedDownloads::add;
    browserPage.onDownload(captureDownload);
    try {
      browserPage.locator("#two-factor-download-pdf").click();

      assertThat(
              browserPage.getByText(
                  uiTexts.getTwoFactorDownloadFailed(), new Page.GetByTextOptions().setExact(true)))
          .isVisible();
      assertTrue(failedDownloads.isEmpty(), "Error responses must not offer a file download");
    } finally {
      browserPage.offDownload(captureDownload);
      browserPage
          .locator("#two-factor-download-pdf")
          .evaluate("(button, url) => button.setAttribute('data-download-url', url)", url);
    }
    assertThat(browserPage).hasURL(outputPage);
    org.junit.jupiter.api.Assertions.assertEquals(
        originalCodes, TwoFactorPage.recoveryCodeValues(browserPage));

    assertThat(browserPage.locator("#two-factor-submit")).isDisabled();
  }

  @Test
  @DisplayName(
      "MFA-03: Sicherheitskonfiguration nur für Superadmins mit nativen Rollenregeln und Feldhilfe")
  @Tag("two-factor-configuration")
  @Tag("configuration-field-help")
  void superadminOnlyConfiguration() {
    int width = 390;
    browserPage.setViewportSize(width, 900);
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    browserPage.navigate("/admin?section=configuration&group=two_factor");

    assertThat(browserPage.locator("#two-factor-save")).isVisible();
    assertThat(
            browserPage.getByText(
                uiTexts.getTwoFactorSettingsPageHint(), new Page.GetByTextOptions().setExact(true)))
        .isVisible();
    assertThat(
            browserPage
                .locator(".mfa-settings-header")
                .getByText(uiTexts.getTwoFactorSettingsHint()))
        .isVisible();
    Locator toggle = browserPage.locator("#account-navigation-toggle");
    if (toggle.isVisible()) {
      UiActions.complete(browserPage, toggle::click);
    }
    Locator configuration = browserPage.locator("#admin-nav-configuration-two_factor");
    configuration.hover();

    assertThat(browserPage.getByRole(AriaRole.TOOLTIP))
        .hasText(uiTexts.getTwoFactorSettingsTitle());
    if (toggle.isVisible()) {
      UiActions.complete(browserPage, toggle::click);
    }
    Locator tabs = browserPage.locator("#two-factor-role-tabs vaadin-tab");

    assertThat(tabs).hasCount(4);
    Locator roleContent = browserPage.locator(".mfa-role-content:visible");

    assertThat(roleContent.locator("vaadin-combo-box")).hasCount(9);
    assertThat(roleContent.locator(".mfa-config-heading").first())
        .hasText(uiTexts.getTwoFactorAccessGroup());
    Locator guide = roleContent.locator(".mfa-role-guide");

    assertThat(guide).containsText(uiTexts.getTwoFactorRoleScope(uiTexts.getRoleSuperadmin()));
    assertTrue(
        (Boolean)
            guide.evaluate(
                """
                (guide, desktop) => {
                  const fields = guide.parentElement.firstElementChild.getBoundingClientRect();
                  const help = guide.getBoundingClientRect();
                  return desktop ? help.left >= fields.right : help.top >= fields.bottom;
                }
                """,
                width == 1280));
    Locator administration = browserPage.locator("#two-factor-rule-role_superadmin-administration");
    verifyRuleChoice(administration);
    browserPage
        .getByRole(
            AriaRole.BUTTON,
            new Page.GetByRoleOptions()
                .setName(
                    uiTexts.getAdminConfigHelpTitle()
                        + " – "
                        + uiTexts.getTwoFactorRuleAdministration())
                .setExact(true))
        .click();
    Locator help = browserPage.locator("#two-factor-field-help");
    Locator helpOverlay = help.locator("vaadin-dialog-overlay > [part~=overlay]");

    assertThat(helpOverlay).isVisible();
    assertThat(help).containsText(uiTexts.getTwoFactorAdminAccessHelp());
    assertThat(help.locator(".admin-help-field-title"))
        .hasText(uiTexts.getTwoFactorRuleAdministration());
    assertThat(help.locator(".admin-help-default span").last())
        .hasText(uiTexts.getTwoFactorModeOff());
    List<String> helpItems = uiTexts.twoFactorRuleHelpItems();

    assertThat(help.locator(".admin-help-rules:not(.admin-help-effective-use) li"))
        .hasText(helpItems.toArray(String[]::new));
    AdminConfigurationPage.assertEffectiveUse(
        help,
        uiTexts,
        uiTexts.getAdminConfigEffectiveTwoFactorRule(),
        uiTexts.getAdminConfigEffectiveTwoFactorExisting());
    browserPage.keyboard().press("Escape");

    assertThat(helpOverlay).isHidden();
    assertTwoFactorFieldTiming(tabs, help);
    tabs.nth(2).click();

    assertThat(guide).containsText(uiTexts.getTwoFactorRoleScope(uiTexts.getRoleUser()));
    assertThat(browserPage.locator("#two-factor-inactivity-enabled")).isVisible();
    assertTrue(
        (Boolean)
            browserPage.evaluate("document.documentElement.scrollWidth <= window.innerWidth"));
    assertThat(
            browserPage.getByText(
                uiTexts.getTwoFactorDevelopmentTitle(), new Page.GetByTextOptions().setExact(true)))
        .isHidden();
    try (BrowserActor administrator = new BrowserActor(testBrowser)) {
      administrator.login(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
      new UserMenu(administrator.browserPage).selectTestLanguage();
      administrator.browserPage.navigate("/admin?section=configuration&group=two_factor");

      assertThat(administrator.browserPage.locator("#two-factor-save")).hasCount(0);
      assertThat(administrator.browserPage.locator("#admin-nav-configuration-two_factor"))
          .isHidden();
      administrator.browserPage.navigate("/admin?section=configuration&group=external_login");

      assertThat(administrator.browserPage.locator("#admin-provider-settings")).hasCount(0);
      new UserMenu(administrator.browserPage).signOut();
    }
  }

  private void assertTwoFactorFieldTiming(Locator roleTabsLocator, Locator fieldHelpDialogLocator) {
    for (Locator roleTabLocator : roleTabsLocator.all()) {
      roleTabLocator.click();
      Locator fieldHelpButtonsLocator =
          browserPage.locator(".mfa-role-content:visible .cosmos-config-info");

      assertThat(fieldHelpButtonsLocator).hasCount(9);
      for (Locator fieldHelpButtonLocator : fieldHelpButtonsLocator.all()) {
        fieldHelpButtonLocator.click();
        assertEffectiveUseHintAndCloseHelp(
            fieldHelpDialogLocator, uiTexts.getAdminConfigEffectiveTwoFactorRule());
      }
    }

    openTwoFactorFieldHelp(uiTexts.getTwoFactorInactivityEnabled());
    assertEffectiveUseHintAndCloseHelp(
        fieldHelpDialogLocator, uiTexts.getAdminConfigEffectiveTwoFactorInactivitySwitch());

    openTwoFactorFieldHelp(uiTexts.getTwoFactorInactivityDuration());
    assertEffectiveUseHintAndCloseHelp(
        fieldHelpDialogLocator, uiTexts.getAdminConfigEffectiveTwoFactorInactivityDuration());
  }

  private void openTwoFactorFieldHelp(String fieldLabelText) {
    browserPage
        .getByRole(
            AriaRole.BUTTON,
            new Page.GetByRoleOptions()
                .setName(uiTexts.getAdminConfigHelpTitle() + " – " + fieldLabelText)
                .setExact(true))
        .click();
  }

  private void assertEffectiveUseHintAndCloseHelp(
      Locator fieldHelpDialogLocator, String expectedEffectiveUseText) {
    AdminConfigurationPage.assertEffectiveUse(
        fieldHelpDialogLocator,
        uiTexts,
        expectedEffectiveUseText,
        uiTexts.getAdminConfigEffectiveTwoFactorExisting());
    browserPage.keyboard().press("Escape");

    assertThat(fieldHelpDialogLocator.locator("vaadin-dialog-overlay > [part~=overlay]"))
        .isHidden();
  }

  private void verifyRuleChoice(Locator field) {
    Locator input = field.locator("input");
    Locator menu = field.locator("vaadin-combo-box-overlay [part~=overlay]");
    field.locator("[part~=toggle-button]").click();

    assertThat(menu).isVisible();
    BoundingBox control = field.locator("[part~=input-field]").boundingBox();
    BoundingBox overlay = menu.boundingBox();

    assertTrue(
        overlay.y >= control.y + control.height - 1 || overlay.y + overlay.height <= control.y + 1);
    Locator off =
        browserPage.getByRole(
            AriaRole.OPTION,
            new Page.GetByRoleOptions().setName(uiTexts.getTwoFactorModeOff()).setExact(true));

    assertThat(off).hasAttribute("aria-selected", "true");
    browserPage.keyboard().press("Escape");

    assertThat(menu).isHidden();
    input.press("ArrowDown");

    assertThat(menu).isVisible();
    Locator required =
        browserPage.getByRole(
            AriaRole.OPTION,
            new Page.GetByRoleOptions().setName(uiTexts.getTwoFactorModeRequired()).setExact(true));
    UiActions.completeValueChange(browserPage, required::click);

    assertThat(input).hasValue(uiTexts.getTwoFactorModeRequired());
    input.clear();
    input.press("Tab");

    assertThat(input).hasValue(uiTexts.getTwoFactorModeRequired());
  }

  @Test
  @Tag("confirmation-screens")
  @Tag("follow-up-regression")
  @DisplayName("MFA-18: Codebestätigung, geschützter Faktorwechsel und Hilfe folgen Variante A")
  @Tag("component-follow-up")
  @Tag("avatars")
  void confirmationRecoveryAndHelpUseNativeControls() {
    int width = 390;
    browserPage.setViewportSize(width, 900);
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.SUPERADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    String email = "confirmation-long-" + width + "-" + uiTexts.language() + "@example.test";
    String firstName = "Alexandra Maria Elisabeth";
    String lastName = "Beispielmann Sonnenschein";
    AdminUsersPage users = new AdminUsersPage(browserPage);
    users.open();
    AdminUserDialog account = users.openCreate();
    account.fillNewUser(email, BrowserTestAccounts.USER_PASSWORD, true, true);
    account.firstName().fill(firstName);
    account.lastName().fill(lastName);
    account.save();
    users.verifyCreatedAccount(email, firstName + " " + lastName);
    new UserMenu(browserPage).signOut();
    login.signIn(email, BrowserTestAccounts.USER_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    new UserMenu(browserPage).signOut();
    login.signInFirstFactor(email, BrowserTestAccounts.USER_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    assertReducedSecurityHeader(firstName + " " + lastName, email);
    UiTexts other = new UiTexts(uiTexts.language().equals("de") ? "en" : "de");
    assertNativeConfirmationFields(other);
    assertNativeRecoveryFields();
    TwoFactorPage.openLoginHelp(browserPage);
    browserPage.locator("#two-factor-help").click();

    assertThat(browserPage.locator("#account-support")).containsText(uiTexts.getSupportEmpty());
    assertThat(browserPage.locator("html")).hasAttribute("lang", uiTexts.language());
    assertReducedSecurityHeader(firstName + " " + lastName, email);

    assertThat(browserPage.locator(".cosmos-panel-footer #support-back")).isVisible();
    assertThat(browserPage.locator("#support-ticket-grid")).isHidden();
    assertThat(browserPage.locator("#support-reload, #support-close, #support-add-reply"))
        .hasCount(0);
    assertThat(browserPage.locator(".support-user-footer #support-sign-out ~ #support-create"))
        .isVisible();
    String draft = "Synthetische Bitte um Hilfe zu meinen gesicherten Ersatzcodes.";
    RichEditorInput.body(browserPage.locator("#support-reply")).fill(draft);
    new UserMenu(browserPage).selectLanguage(other.language());

    assertThat(RichEditorInput.body(browserPage.locator("#support-reply"))).hasText(draft);
    assertThat(browserPage.locator("html")).hasAttribute("lang", other.language());
    new UserMenu(browserPage).selectTestLanguage();
    assertThat(browserPage.locator("html")).hasAttribute("lang", uiTexts.language());
    browserPage.locator("#support-create").click();

    assertThat(browserPage.locator("#support-ticket-grid"))
        .containsText(uiTexts.getSupportRecoverySubject());
    assertThat(browserPage.locator("#support-add-reply")).isVisible();
    assertThat(browserPage.locator("#support-back")).isVisible();
    assertThat(
            browserPage.locator(".support-conversation-actions #support-close ~ #support-reload"))
        .isVisible();
    assertThat(browserPage.locator(".support-user-footer #support-sign-out ~ #support-add-reply"))
        .isVisible();
    UiActions.complete(browserPage, () -> browserPage.locator("#support-close").click());

    assertThat(browserPage.locator("#support-add-reply")).isHidden();
    assertThat(browserPage.locator("#support-close")).isHidden();
    assertThat(browserPage.locator(".support-conversation-actions #support-reload")).isVisible();
    assertThat(browserPage.locator(".support-user-footer #support-sign-out ~ #support-create"))
        .isVisible();
    assertTrue(
        (Boolean)
            browserPage.evaluate("document.documentElement.scrollWidth <= window.innerWidth"));
    browserPage.locator("#support-back").click();

    assertThat(browserPage.locator("#two-factor-code")).isVisible();
  }

  private void assertNativeConfirmationFields(UiTexts other) {
    CosmosFollowUpChecks.assertDetailsWithoutHover(
        browserPage.locator("#two-factor-login-help-toggle"));
    assertThat(browserPage.locator("#two-factor-code")).hasJSProperty("length", 6);
    assertThat(browserPage.locator("#two-factor-code [part=slot]")).hasCount(6);
    browserPage.locator("#two-factor-code input").fill("12345");

    assertThat(browserPage.locator("#two-factor-code [part=slot]"))
        .hasText(new String[] {"1", "2", "3", "4", "5", "•"});
    browserPage.locator("#two-factor-recovery-tab").click();
    String recoveryCode = "12345678-12345678-12345678-12345678";
    TwoFactorPage.enterCode(browserPage, recoveryCode);

    assertThat(browserPage.locator("#two-factor-code input")).hasValue(recoveryCode);
    new UserMenu(browserPage).selectLanguage(other.language());

    assertThat(browserPage.locator("#two-factor-recovery-tab")).hasAttribute("selected", "");
    assertThat(browserPage.locator("#two-factor-code"))
        .hasJSProperty("label", other.getTwoFactorRecoveryCodeLabel());
    new UserMenu(browserPage).selectTestLanguage();
    browserPage.locator("#two-factor-authenticator-tab").click();

    assertThat(browserPage.locator("#two-factor-code [part=slot]")).hasCount(6);
    assertTrue(
        (Boolean)
            browserPage.evaluate("document.documentElement.scrollWidth <= window.innerWidth"));

    assertThat(browserPage.locator("#two-factor-recover, #two-factor-help").first()).isHidden();
  }

  private void assertNativeRecoveryFields() {
    TwoFactorPage.openLoginHelp(browserPage);
    browserPage.locator("#two-factor-recover").click();

    assertThat(browserPage.locator("vaadin-text-field#two-factor-code input"))
        .hasAttribute("maxlength", "35");
    assertThat(browserPage.locator("#two-factor-panel .two-factor-code-tabs")).hasCount(0);
    assertThat(browserPage.locator(".cosmos-panel-footer #two-factor-recovery-back"))
        .hasText(uiTexts.getTwoFactorReturnToCode());
    assertThat(browserPage.locator("#two-factor-help")).isHidden();
    assertThat(browserPage.locator("#two-factor-panel"))
        .containsText(uiTexts.getTwoFactorRecoveryConsumptionHint());
    browserPage.locator("#two-factor-recovery-back").click();

    assertThat(browserPage).hasURL(Pattern.compile(".*/two-factor$"));
    assertThat(browserPage.locator("#two-factor-authenticator-tab")).isVisible();
  }

  private void assertReducedSecurityHeader(String name, String email) {
    Locator identity = browserPage.locator("#public-security-identity");
    Locator languages = browserPage.locator(".public-security-navigation .public-languages");

    assertThat(identity.locator(".cosmos-header-identity > span"))
        .hasText(new String[] {name, email});
    assertThat(identity.locator(".cosmos-user-avatar")).isVisible();
    assertThat(identity.locator(".cosmos-avatar-status")).isHidden();
    assertThat(identity.locator("vaadin-button, a")).hasCount(0);
    assertThat(browserPage.locator("#public-nav-home, #public-nav-login, #public-nav-register"))
        .hasCount(0);
    assertThat(languages.locator("vaadin-button")).hasCount(2);
    BoundingBox languageBounds = languages.boundingBox();
    BoundingBox identityBounds = identity.boundingBox();

    assertTrue(languageBounds.x + languageBounds.width <= identityBounds.x);
    assertTrue(identityBounds.x + identityBounds.width <= browserPage.viewportSize().width);
    if (URI.create(browserPage.url()).getPath().equals("/two-factor")) {
      Locator avatar = identity.locator(".cosmos-user-avatar");
      assertThat(avatar).hasAttribute("aria-hidden", "true");
      assertThat(avatar).hasAttribute("tabindex", "-1");
    }
  }

  @Test
  @DisplayName(
      "MFA-04: Hilfszugang ohne zweiten Faktor zeigt nur eigene Wiederherstellungsanfragen")
  void restrictedRecoveryHelp() {
    int width = 390;
    browserPage.setViewportSize(width, 900);
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signInFirstFactor(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);

    assertThat(browserPage).hasURL(Pattern.compile(".*/two-factor$"));
    TwoFactorPage.openLoginHelp(browserPage);
    Locator help = browserPage.locator("#two-factor-help");

    assertThat(help).isVisible();
    assertTrue(
        (Boolean)
            help.evaluate(
                "button => { const box = button.getBoundingClientRect(); const area = button.parentElement.getBoundingClientRect(); const field = document.getElementById('two-factor-code').getBoundingClientRect(); return box.top >= field.bottom + 12 && box.left >= area.left - 1 && box.right <= area.right + 1 && button.scrollWidth <= button.clientWidth + 1; }"),
        "Der übersetzte Hilfebutton muss innerhalb des Inhalts bleiben.");
    // Der erste Fall hat dieses feste Testkonto eingerichtet. Im getrennten Hilfszugang
    // bleiben Authenticator und Backupcodes absichtlich unbenutzt.
    help.click();

    assertThat(browserPage.locator("#account-support")).isVisible();
    RichEditorInput.body(browserPage.locator("#support-reply"))
        .fill("Synthetische Anfrage: Ich finde meine gesicherten Ersatzcodes nicht.");
    if (browserPage.locator("#support-create").isVisible()) {
      browserPage.locator("#support-create").click();

      assertThat(browserPage.locator("#support-ticket-grid"))
          .containsText(uiTexts.getSupportRecoverySubject());
    }
    browserPage.navigate("/admin");

    assertThat(browserPage).hasURL(Pattern.compile(".*/recovery-help$"));
    browserPage.locator("#support-sign-out").click();

    assertThat(browserPage).hasURL(Pattern.compile(".*/login$"));
  }
}
