package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static de.derpeterson.app.config.AppRouteConstants.ACCOUNT_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.ADMIN_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.LOGIN_ROUTE;
import static de.derpeterson.app.config.AppRouteConstants.NOTIFICATIONS_ROUTE;
import static de.derpeterson.browsertests.BrowserRoutes.path;
import static de.derpeterson.browsertests.BrowserRoutes.urlPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Mouse;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Route;
import com.microsoft.playwright.assertions.LocatorAssertions;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.BoundingBox;
import com.microsoft.playwright.options.FilePayload;
import de.derpeterson.app.config.AdminConfigGroup;
import de.derpeterson.browsertests.BrowserActor;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.i18n.UiTexts;
import de.derpeterson.browsertests.pages.AccountPage;
import de.derpeterson.browsertests.pages.AdminConfigurationPage;
import de.derpeterson.browsertests.pages.AdminMailPage;
import de.derpeterson.browsertests.pages.AdminUserDialog;
import de.derpeterson.browsertests.pages.AdminUsersPage;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.NotificationComposePage;
import de.derpeterson.browsertests.pages.NotificationInboxPage;
import de.derpeterson.browsertests.pages.RegistrationPage;
import de.derpeterson.browsertests.pages.RichEditorInput;
import de.derpeterson.browsertests.pages.UserMenu;
import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.zip.ZipOutputStream;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.stream.ImageOutputStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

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
  @Tag("editor-regression")
  @DisplayName("EDITOR-14: Tastatur-Upload und vier Anhänge im mobilen Vollbild")
  void keyboardUploadKeepsFourAttachmentsReachableInMobileFullscreen(@TempDir Path directory)
      throws IOException {
    admin();
    AdminConfigurationPage settings = new AdminConfigurationPage(browserPage);
    settings.open(AdminConfigGroup.IMAGE_UPLOADS);
    String count = uiTexts.getAdminConfigMessageImageCount();
    String size = uiTexts.getAdminConfigMessageFileLimit();
    String originalCount = settings.value(count);
    String originalSize = settings.value(size);
    settings.enter(count, "4");
    settings.enter(size, "25");
    settings.save();
    try {
      browserPage.setViewportSize(390, 900);
      NotificationComposePage compose = new NotificationComposePage(browserPage);
      compose.open();
      Locator field = compose.root().locator("#admin-notifications-body");
      RichEditorInput.selectMode(field, true);
      Locator markdown = RichEditorInput.markdown(field);
      markdown.fill("**Keep the draft**");
      RichEditorInput.toolbar(field, "cosmosfullscreen").click();
      Locator surface = field.locator("[data-editor-fullscreen]");
      assertThat(surface).isVisible();
      double writingHeight = markdown.boundingBox().height;
      Locator attachments = compose.root().locator(".cosmos-message-attachments");
      attachments.locator(".cosmos-message-attachments-summary").click();
      Locator picker = attachments.locator("vaadin-upload-drop-zone vaadin-upload-button");
      assertThat(picker).isVisible();
      assertEquals(writingHeight, markdown.boundingBox().height, 1.0);
      verifyConfiguredSizeLimitWithKeyboard(directory, attachments, picker);

      Locator list = RichEditorInput.openSavedAttachments(attachments);
      list.scrollIntoViewIfNeeded();
      assertThat(attachmentRow(list, "three.txt")).isVisible();
      assertEquals(writingHeight, markdown.boundingBox().height, 1.0);
      assertTrue(
          (Boolean)
              list.evaluate(
                  """
                  list => {
                    const rows = [...list.querySelectorAll('.cosmos-message-attachment-row')];
                    const bottom = list.getBoundingClientRect().bottom;
                    return rows.length === 4 && list.scrollHeight > list.clientHeight
                      && rows.slice(0, 3).every(row => row.getBoundingClientRect().bottom <= bottom + 1)
                      && rows[3].getBoundingClientRect().bottom > bottom;
                  }
                  """));
      Locator fourth = attachmentRow(list, "four.txt");
      fourth.scrollIntoViewIfNeeded();
      assertThat(attachmentMenuAction(fourth, uiTexts.getMessageImageDownload())).isVisible();
      Locator menu = browserPage.locator(".cosmos-message-attachment-menu:visible");
      assertThat(menu).isVisible();
      browserPage.keyboard().press("Escape");
      assertThat(menu).hasCount(0);
      assertThat(surface).isVisible();
      markdown.press("Escape");
      assertThat(surface).hasCount(0);
      assertEquals("**Keep the draft**", RichEditorInput.markdownValue(field));
    } finally {
      browserPage.setViewportSize(1280, 900);
      settings.open(AdminConfigGroup.IMAGE_UPLOADS);
      settings.enter(count, originalCount);
      settings.enter(size, originalSize);
      settings.save();
    }
  }

  private void verifyConfiguredSizeLimitWithKeyboard(
      Path directory, Locator attachments, Locator picker) throws IOException {
    byte[] content = new byte[25 * 1024 * 1024 + 1];
    Arrays.fill(content, (byte) 'a');
    Path oversized = Files.write(directory.resolve("oversized.txt"), content);
    browserPage.waitForFileChooser(() -> picker.press("Enter")).setFiles(oversized);
    new NotificationComposePage(browserPage)
        .notice(uiTexts.getBaseFailedTitle(), uiTexts.getMessageFileUploadSizeError(25));

    byte[] exactSize = Arrays.copyOf(content, content.length - 1);
    Path one = Files.write(directory.resolve("one.txt"), exactSize);
    Path two = Files.write(directory.resolve("two.txt"), exactSize);
    Path three = Files.write(directory.resolve("three.txt"), exactSize);
    Path four = Files.writeString(directory.resolve("four.txt"), "small");
    browserPage
        .waitForFileChooser(() -> picker.press("Enter"))
        .setFiles(new Path[] {one, two, three, four});
    assertThat(attachments.locator(".cosmos-message-attachments-summary > span").last())
        .hasText(
            uiTexts.getMessageImageAttachmentCount("4", "4"),
            new LocatorAssertions.HasTextOptions().setTimeout(30_000));
  }

  @Test
  @Tag("editor-regression")
  @DisplayName("EDITOR-13: Uploadgrenzen und Feldhilfen erklären gültige Werte und Standards")
  void uploadLimitsAndFieldHelpExplainTheConfiguredRanges() {
    admin();
    AdminConfigurationPage settings = new AdminConfigurationPage(browserPage);
    settings.open(AdminConfigGroup.IMAGE_UPLOADS);
    String imageLimit = uiTexts.getAdminConfigMessageImageLimit();
    String avatarLimit = uiTexts.getAdminConfigAvatarImageLimit();
    String fileLimit = uiTexts.getAdminConfigMessageFileLimit();
    String countLimit = uiTexts.getAdminConfigMessageImageCount();
    List<String> sizeLimits = List.of(imageLimit, avatarLimit, fileLimit);
    List<String> allLimits = List.of(imageLimit, avatarLimit, fileLimit, countLimit);
    List<String> originals = allLimits.stream().map(settings::value).toList();

    settings.explain(
        imageLimit,
        uiTexts.getAdminConfigMessageImageLimitHelp(),
        uiTexts.getAdminConfigUploadSizeRule(100),
        uiTexts.getAdminConfigRuleEmptyUsesDefault());
    settings.explain(
        avatarLimit,
        uiTexts.getAdminConfigAvatarImageLimitHelp(),
        uiTexts.getAdminConfigUploadSizeRule(100),
        uiTexts.getAdminConfigRuleEmptyUsesDefault());
    settings.explain(
        fileLimit,
        uiTexts.getAdminConfigMessageFileLimitHelp(),
        uiTexts.getAdminConfigUploadSizeRule(100),
        uiTexts.getAdminConfigRuleEmptyUsesDefault());
    settings.explain(
        countLimit,
        uiTexts.getAdminConfigMessageImageCountHelp(),
        uiTexts.getAdminConfigRuleInteger(1, 20),
        uiTexts.getAdminConfigRuleEmptyUsesDefault(),
        uiTexts.getAdminConfigAttachmentDraftBudget());
    settings.explain(
        uiTexts.getAdminConfigMessageDraftBudgetFactor(),
        uiTexts.getAdminConfigMessageDraftBudgetFactorHelp(),
        uiTexts.getAdminConfigRuleInteger(1, 10),
        uiTexts.getAdminConfigRuleEmptyUsesDefault(),
        uiTexts.getAdminConfigAttachmentAccountBudget());
    try {
      assertInvalidUploadLimits(settings, allLimits, "0", "0");
      assertInvalidUploadLimits(settings, allLimits, "101", "21");
      allLimits.forEach(label -> settings.enter(label, "1"));
      settings.save();
      settings.reload();
      allLimits.forEach(label -> assertThat(settings.input(label)).hasValue("1"));

      sizeLimits.forEach(label -> settings.enter(label, "100"));
      settings.enter(countLimit, "20");
      settings.save();
      settings.reload();
      sizeLimits.forEach(label -> assertThat(settings.input(label)).hasValue("100"));
      assertThat(settings.input(countLimit)).hasValue("20");

      allLimits.forEach(label -> settings.enter(label, ""));
      settings.save();
      settings.reload();
      sizeLimits.forEach(label -> assertThat(settings.input(label)).hasValue("5"));
      assertThat(settings.input(countLimit)).hasValue("3");
    } finally {
      settings.reload();
      for (int index = 0; index < allLimits.size(); index++) {
        settings.enter(allLimits.get(index), originals.get(index));
      }
      settings.save();
    }
  }

  @Test
  @Tag("editor-regression")
  @Description(
      "Ein geöffneter Entwurf übernimmt geänderte Datei- und Mengenlimits ohne Neuladen oder Aufklappen.")
  @DisplayName("EDITOR-15: Geöffnete Editoren übernehmen Uploadgrenzen aus einem anderen Tab")
  void uploadLimitsRefreshInAnAlreadyOpenDraft(@TempDir Path directory) throws IOException {
    admin();
    AdminConfigurationPage settings = new AdminConfigurationPage(browserPage);
    settings.open(AdminConfigGroup.IMAGE_UPLOADS);
    String fileSizeLabel = uiTexts.getAdminConfigMessageFileLimit();
    String countLabel = uiTexts.getAdminConfigMessageImageCount();
    String previousSize = settings.value(fileSizeLabel);
    String previousCount = settings.value(countLabel);
    settings.enter(fileSizeLabel, "20");
    settings.enter(countLabel, "2");
    settings.save();

    byte[] bytes = new byte[21_071_872];
    Arrays.fill(bytes, (byte) 'a');
    Path file = Files.write(directory.resolve("large.txt"), bytes);
    Path small = Files.writeString(directory.resolve("small.txt"), "another attachment");
    try (Page draft = browserContext.newPage()) {
      NotificationComposePage compose = new NotificationComposePage(draft);
      compose.open();
      Locator field = compose.root().locator("#admin-notifications-body");
      Locator upload = RichEditorInput.toolbar(field, "cosmosattachimage");
      Locator count = compose.root().locator(".cosmos-message-attachments-summary-meta").last();
      assertThat(count).hasText(uiTexts.getMessageImageAttachmentCount("0", "2"));
      draft.waitForFileChooser(upload::click).setFiles(file);
      compose.notice(uiTexts.getBaseFailedTitle(), uiTexts.getMessageFileUploadSizeError(20));

      settings.enter(fileSizeLabel, "22");
      settings.save();
      draft.waitForFileChooser(upload::click).setFiles(file);
      assertThat(count).hasText(uiTexts.getMessageImageAttachmentCount("1", "2"));

      settings.enter(fileSizeLabel, "20");
      settings.save();
      draft.waitForFileChooser(upload::click).setFiles(file);
      compose.notice(uiTexts.getBaseFailedTitle(), uiTexts.getMessageFileUploadSizeError(20));

      settings.enter(countLabel, "1");
      settings.save();
      assertThat(count).hasText(uiTexts.getMessageImageAttachmentCount("1", "1"));
      settings.enter(countLabel, "3");
      settings.save();
      assertThat(count).hasText(uiTexts.getMessageImageAttachmentCount("1", "3"));
      draft.waitForFileChooser(upload::click).setFiles(small);
      assertThat(count).hasText(uiTexts.getMessageImageAttachmentCount("2", "3"));

      Locator saved = RichEditorInput.openSavedAttachments(compose.root());
      for (String filename : List.of("large.txt", "small.txt")) {
        attachmentMenuAction(attachmentRow(saved, filename), uiTexts.getMessageFileDelete())
            .click();
        draft.locator("#message-image-delete-dialog-submit").click();
        assertThat(attachmentRow(saved, filename)).hasCount(0);
      }
      assertThat(count).hasText(uiTexts.getMessageImageAttachmentCount("0", "3"));
      assertThat(compose.root().getByText(uiTexts.getMessageFileSavedAttachmentsEmpty()))
          .isVisible();
    } finally {
      settings.enter(fileSizeLabel, previousSize);
      settings.enter(countLabel, previousCount);
      settings.save();
    }
  }

  @Test
  @Tag("editor-regression")
  @DisplayName("EDITOR-16: Bereinigung setzt die offene Versandvorschau zurück und erhält den Text")
  void attachmentCleanupReopensAnAlreadyReviewedNotificationDraft() throws IOException {
    admin();
    try (Page cleanup = browserContext.newPage()) {
      NotificationComposePage compose = new NotificationComposePage(browserPage);
      compose.open();
      compose.select(BrowserTestAccounts.SUPERADMIN_EMAIL);
      compose.title().fill("Draft before cleanup");
      compose.body().fill("Text to keep");
      compose.body().press("End");
      Locator field = compose.root().locator("#admin-notifications-body");
      browserPage
          .waitForFileChooser(RichEditorInput.toolbar(field, "cosmosattachimage")::click)
          .setFiles(attachmentImage(0x0066ff));
      Locator saved = RichEditorInput.openSavedAttachments(compose.root());
      attachmentRow(saved, "capture.png")
          .getByRole(
              AriaRole.BUTTON,
              new Locator.GetByRoleOptions()
                  .setName(uiTexts.getMessageImageInsert())
                  .setExact(true))
          .click();
      assertThat(compose.body().locator("img")).hasCount(1);
      compose.review().click();
      assertThat(compose.send()).isEnabled();

      cleanup.bringToFront();
      cleanup.navigate(path(ADMIN_ROUTE) + "?section=configuration&group=image_uploads");
      cleanup
          .locator("#admin-uploads-tabs")
          .getByRole(
              AriaRole.TAB,
              new Locator.GetByRoleOptions().setName(uiTexts.getAdminQueueCleanupAssistantsTab()))
          .click();
      cleanup.locator("#admin-attachment-cleanup-manual").click();
      Locator cleanupUsers = cleanup.locator("#admin-attachment-cleanup-users");
      Locator cleanupUserSearch = cleanupUsers.locator("input");
      for (String email :
          List.of(BrowserTestAccounts.SUPERADMIN_EMAIL, BrowserTestAccounts.ADMIN_EMAIL)) {
        cleanupUserSearch.fill(email);
        cleanup
            .getByRole(AriaRole.OPTION)
            .filter(new Locator.FilterOptions().setHasText(email))
            .click();
      }
      assertThat(cleanupUserSearch).hasAttribute("aria-expanded", "true");
      Locator cleanupTitle =
          cleanup
              .locator("#admin-attachment-cleanup-confirm")
              .getByText(uiTexts.getAdminQueueCleanupManualTitle());
      assertThat(cleanupTitle).isVisible();
      BoundingBox titleBounds = cleanupTitle.boundingBox();
      cleanup.mouse().click(titleBounds.x + titleBounds.width / 2, titleBounds.y + 6);
      assertThat(cleanupUserSearch).hasAttribute("aria-expanded", "false");
      assertThat(cleanup.locator("#admin-attachment-cleanup-confirm-submit")).isVisible();
      cleanup.waitForCondition(() ->
          ((Number) cleanupUsers.evaluate("field => field.selectedItems.length")).intValue() == 2);
      cleanup.locator("#admin-attachment-cleanup-force").click();
      cleanup.locator("#admin-attachment-cleanup-confirm-submit").click();

      assertThat(compose.send()).isHidden();
      assertThat(compose.title()).hasValue("Draft before cleanup");
      assertThat(compose.body()).hasText("Text to keep");
      assertThat(compose.body().locator("img")).hasCount(0);
      compose.review().click();
      assertThat(compose.send()).isEnabled();

      cleanup
          .locator(
              "#admin-attachment-cleanup .admin-queue-cleanup-history-details > vaadin-details-summary")
          .click();
      cleanup
          .locator(".admin-attachment-cleanup-scope-trigger")
          .filter(
              new Locator.FilterOptions().setHasText(uiTexts.getAdminAttachmentCleanupUserScope(2)))
          .click();
      Locator cleanupScope = cleanup.locator("vaadin-popover.cosmos-recipient-popover[opened]");
      assertThat(cleanupScope).containsText(BrowserTestAccounts.SUPERADMIN_EMAIL);
      assertThat(cleanupScope).containsText(BrowserTestAccounts.ADMIN_EMAIL);
    }
  }

  private void assertInvalidUploadLimits(
      AdminConfigurationPage settings, List<String> labels, String size, String count) {
    for (int index = 0; index < labels.size() - 1; index++) {
      settings.enter(labels.get(index), size);
    }
    settings.enter(labels.getLast(), count);
    settings.submit();
    for (String label : labels) {
      Locator field =
          browserPage
              .locator("vaadin-integer-field")
              .filter(new Locator.FilterOptions().setHas(settings.input(label)));
      assertThat(field).hasJSProperty("invalid", true);
    }
    Locator notice =
        browserPage
            .locator("vaadin-notification-card:not([closing])")
            .filter(
                new Locator.FilterOptions().setHasText(uiTexts.getAdminConfigRuleInteger(1, 100)));
    assertThat(notice).isVisible();
    notice.getByRole(AriaRole.BUTTON).click();
    assertThat(notice).isHidden();
  }

  @Test
  @Tag("editor-regression")
  @DisplayName("EDITOR-12: Großes JPEG folgt den getrennten Nachrichten- und Profilbildlimits")
  void largeJpegFollowsIndependentUploadLimits(@TempDir Path directory) throws IOException {
    AdminUsersPage users = admin();
    String email = "large-avatar-" + UUID.randomUUID() + "@example.test";
    users.createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);
    Path jpeg = writeLargeJpeg(directory);
    AdminConfigurationPage settings = new AdminConfigurationPage(browserPage);
    String imageLimit = uiTexts.getAdminConfigMessageImageLimit();
    String avatarLimit = uiTexts.getAdminConfigAvatarImageLimit();
    String fileLimit = uiTexts.getAdminConfigMessageFileLimit();
    settings.open(AdminConfigGroup.IMAGE_UPLOADS);
    String originalImageLimit = settings.value(imageLimit);
    String originalAvatarLimit = settings.value(avatarLimit);
    String originalFileLimit = settings.value(fileLimit);
    try (BrowserActor profile = new BrowserActor(testBrowser)) {
      profile.login(email, BrowserTestAccounts.USER_PASSWORD);
      new UserMenu(profile.browserPage).selectTestLanguage();
      settings.enter(imageLimit, "5");
      settings.enter(avatarLimit, "5");
      // Das größere Dateilimit lässt den Transfer bis zur serverseitigen Bildprüfung gelangen.
      settings.enter(fileLimit, "100");
      settings.save();
      NotificationComposePage compose = new NotificationComposePage(browserPage);
      compose.open();
      Locator editor = compose.root().locator("#admin-notifications-body");
      browserPage
          .waitForFileChooser(RichEditorInput.toolbar(editor, "cosmosattachimage")::click)
          .setFiles(jpeg);
      assertThat(
              browserPage
                  .locator("vaadin-notification-card")
                  .filter(new Locator.FilterOptions().setHasText(uiTexts.getBaseFailedTitle()))
                  .getByText(uiTexts.getMessageImageUploadSizeError(5)))
          .isVisible(new LocatorAssertions.IsVisibleOptions().setTimeout(20_000));
      chooseProfileJpeg(profile.browserPage, jpeg);
      assertThat(profile.browserPage.locator("[data-avatar='error']"))
          .hasText(uiTexts.getImageUploadSizeError(5));
      profile.browserPage.locator("#account-avatar-cancel").click();

      settings.open(AdminConfigGroup.IMAGE_UPLOADS);
      settings.enter(imageLimit, "100");
      settings.enter(avatarLimit, "100");
      settings.save();
      compose.open();
      compose.select(email);
      compose.title().fill("Large JPEG preview");
      Locator attachments = compose.root().locator(".cosmos-message-attachments");
      attachments.locator(".cosmos-message-attachments-summary").click();
      browserPage
          .waitForFileChooser(RichEditorInput.toolbar(editor, "cosmosattachimage")::click)
          .setFiles(jpeg);
      Locator attachment =
          attachmentRow(
              RichEditorInput.openSavedAttachments(attachments), jpeg.getFileName().toString());
      assertThat(attachment).isVisible(new LocatorAssertions.IsVisibleOptions().setTimeout(30_000));
      attachment
          .getByRole(
              AriaRole.BUTTON,
              new Locator.GetByRoleOptions()
                  .setName(uiTexts.getMessageImageInsert())
                  .setExact(true))
          .click();
      assertThat(RichEditorInput.body(editor).locator("img")).hasCount(1);
      compose.review().click();
      Locator previewImage =
          displayedImage(browserPage.locator(".cosmos-notification-compose-preview-content"));
      assertImageLoaded(browserPage, previewImage);
      chooseProfileJpeg(profile.browserPage, jpeg);
      assertThat(profile.browserPage.locator("account-avatar-editor"))
          .hasAttribute(
              "data-local-image",
              "true",
              new LocatorAssertions.HasAttributeOptions().setTimeout(20_000));
      profile.browserPage.locator("#account-avatar-save").click();
      new AccountPage(profile.browserPage).assertMessage(uiTexts.getAccountAvatarSaved());
    } finally {
      settings.open(AdminConfigGroup.IMAGE_UPLOADS);
      settings.enter(imageLimit, originalImageLimit);
      settings.enter(avatarLimit, originalAvatarLimit);
      settings.enter(fileLimit, originalFileLimit);
      settings.save();
    }
  }

  private void chooseProfileJpeg(Page page, Path jpeg) {
    page.navigate(path(ACCOUNT_ROUTE));
    new AccountPage(page).section("account-avatar-edit");
    page.locator("#account-avatar-custom-tab").click();
    page.waitForFileChooser(() -> page.locator("#account-avatar-choose").click()).setFiles(jpeg);
  }

  private static Path writeLargeJpeg(Path directory) throws IOException {
    int edge = 3300;
    BufferedImage raster = new BufferedImage(edge, edge, BufferedImage.TYPE_INT_RGB);
    Random colors = new Random(20261126);
    int[] pixels = new int[edge];
    for (int y = 0; y < edge; y++) {
      for (int x = 0; x < edge; x++) {
        pixels[x] = colors.nextInt(1 << 24);
      }
      raster.setRGB(0, y, edge, 1, pixels, 0, edge);
    }
    Path jpeg = directory.resolve("large-fixture.jpg");
    Iterator<ImageWriter> jpegWriters = ImageIO.getImageWritersByFormatName("jpeg");
    ImageWriter writer = jpegWriters.next();
    try (ImageOutputStream stream = ImageIO.createImageOutputStream(jpeg.toFile())) {
      writer.setOutput(stream);
      ImageWriteParam settings = writer.getDefaultWriteParam();
      settings.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
      settings.setCompressionQuality(1f);
      IIOMetadata metadata =
          writer.getDefaultImageMetadata(
              ImageTypeSpecifier.createFromRenderedImage(raster), settings);
      String format = metadata.getNativeMetadataFormatName();
      Element tree = (Element) metadata.getAsTree(format);
      // Volle Farbauflösung ergibt eine Datei über 20 MB bei weniger als 20 Megapixeln.
      NodeList components = tree.getElementsByTagName("componentSpec");
      for (int index = 0; index < components.getLength(); index++) {
        Element component = (Element) components.item(index);
        component.setAttribute("HsamplingFactor", "1");
        component.setAttribute("VsamplingFactor", "1");
      }
      metadata.setFromTree(format, tree);
      writer.write(null, new IIOImage(raster, null, metadata), settings);
    } finally {
      writer.dispose();
      raster.flush();
    }
    assertTrue(Files.size(jpeg) > 20_000_000 && Files.size(jpeg) < 100_000_000);
    return jpeg;
  }

  @Test
  @Tag("editor-regression")
  @DisplayName("EDITOR-11: Codeblock und Markdown-Werkzeuge arbeiten im jeweiligen Modus")
  void codeBlockToolbarAndMarkdownToolsPreserveTheEditableContent() {
    admin();
    NotificationComposePage compose = new NotificationComposePage(browserPage);
    compose.open();
    Locator field = compose.root().locator("#admin-notifications-body");
    Locator body = RichEditorInput.body(field);
    verifyMoreFormattingWithMouseAndKeyboard(field);
    String javaCode =
        """
        private static void restoreDateFilter(
            AdminDateTimeFilter filterField, LocalDateTime appliedValue) {
          if (appliedValue == null) {
            filterField.clear();
          } else {
            filterField.setValue(appliedValue);
          }
        }\
        """;
    browserContext.grantPermissions(List.of("clipboard-read", "clipboard-write"));
    browserPage.evaluate("text => navigator.clipboard.writeText(text)", javaCode);
    body.click();
    body.press("Control+v");
    assertThat(body.locator("pre")).hasCount(0);
    body.press("Control+a");
    RichEditorInput.moreFormatting(field, "cosmoscodeblock").click();
    assertThat(body.locator("pre.language-java")).isVisible();

    RichEditorInput.selectMode(field, true);
    Locator markdown = RichEditorInput.markdown(field);
    assertTrue(RichEditorInput.markdownValue(field).contains("```java\n" + javaCode + "\n```"));
    markdown.fill("Markdown label");
    markdown.press("Control+a");
    RichEditorInput.toolbar(field, "cosmosmarkdownbold").click();
    assertEquals("**Markdown label**", RichEditorInput.markdownValue(field));
    RichEditorInput.toolbar(field, "cosmosmarkdownundo").click();
    assertEquals("Markdown label", RichEditorInput.markdownValue(field));
    RichEditorInput.toolbar(field, "cosmosmarkdownredo").click();
    assertEquals("**Markdown label**", RichEditorInput.markdownValue(field));

    markdown.press("Control+End");
    markdown.press("Enter");
    markdown.press("Enter");
    RichEditorInput.moreFormatting(field, "cosmosmarkdowntable").click();
    RichEditorInput.menuItem(browserPage, "Insert table", "Tabelle einfügen").click();
    assertTrue(RichEditorInput.markdownValue(field).contains("---"));
    RichEditorInput.moreFormatting(field, "cosmosmarkdowntable").click();
    RichEditorInput.menuItem(browserPage, "Row", "Zeile").hover();
    RichEditorInput.menuItem(browserPage, "Insert row after", "Neue Zeile danach einfügen").click();
    RichEditorInput.moreFormatting(field, "cosmosmarkdowntable").click();
    RichEditorInput.menuItem(browserPage, "Column", "Spalte").hover();
    RichEditorInput.menuItem(browserPage, "Insert column after", "Neue Spalte danach einfügen")
        .click();
    RichEditorInput.selectMode(field, false);
    assertThat(body.locator("strong")).hasText("Markdown label");
    assertThat(body.locator("table thead th")).hasCount(3);
    assertThat(body.locator("table tbody tr")).hasCount(2);

    field.locator(".cosmos-rich-editor-clear").click();
    RichEditorInput.moreFormatting(field, "cosmoscodeblock").click();
    Locator emptyBlock = body.locator("pre");
    assertThat(emptyBlock).isVisible();
    assertThat(emptyBlock).not().hasClass(Pattern.compile("language-java"));
    emptyBlock.press("Control+v");
    assertThat(body.locator("pre.language-java")).hasText(javaCode);

    RichEditorInput.selectMode(field, true);
    markdown.fill("```python\n" + javaCode + "\n```");
    RichEditorInput.selectMode(field, false);
    assertThat(body.locator("pre.language-python")).hasText(javaCode);

    field.locator(".cosmos-rich-editor-clear").click();
    body.fill("count = 1");
    body.press("Control+a");
    RichEditorInput.moreFormatting(field, "cosmoscodeblock").click();
    assertThat(body.locator("pre")).hasText("count = 1");
    RichEditorInput.toolbar(field, "undo").click();
    assertThat(body.locator("pre")).hasCount(0);
    assertThat(body).hasText("count = 1");

    RichEditorInput.selectMode(field, true);
    markdown.fill("Caret");
    markdown.press("Control+End");
    markdown.press("Enter");
    markdown.press("Enter");
    RichEditorInput.toolbar(field, "cosmosmarkdownbold").click();
    assertEquals("Caret\n\n****", RichEditorInput.markdownValue(field));
    RichEditorInput.toolbar(field, "cosmosmarkdownundo").click();
    assertEquals("Caret\n\n", RichEditorInput.markdownValue(field));
    RichEditorInput.toolbar(field, "cosmosmarkdownbold").click();
    markdown.pressSequentially("nested");
    assertEquals("Caret\n\n**nested**", RichEditorInput.markdownValue(field));
  }

  private void verifyMoreFormattingWithMouseAndKeyboard(Locator field) {
    for (int viewportWidth : List.of(1280, 360)) {
      browserPage.setViewportSize(viewportWidth, 900);
      for (boolean markdown : List.of(false, true)) {
        RichEditorInput.selectMode(field, markdown);
        Locator moreFormattingButton = RichEditorInput.moreFormattingButton(field);
        Locator overflowToolbar = RichEditorInput.moreFormattingPopup(field);

        moreFormattingButton.click();
        assertThat(overflowToolbar).isVisible();
        assertThat(moreFormattingButton).isFocused();
        assertMoreFormattingFitsEditor(field, overflowToolbar);
        moreFormattingButton.click();
        assertThat(overflowToolbar).isHidden();

        moreFormattingButton.press("Enter");
        assertThat(overflowToolbar).isVisible();
        Locator focusedToolButton = overflowToolbar.locator("button:focus");
        assertThat(focusedToolButton).isVisible();
        assertMoreFormattingFitsEditor(field, overflowToolbar);
        focusedToolButton.press("Escape");
        assertThat(overflowToolbar).isHidden();
      }
    }
    browserPage.setViewportSize(1280, 900);
    RichEditorInput.selectMode(field, false);
  }

  private void assertMoreFormattingFitsEditor(Locator field, Locator overflowToolbar) {
    Locator editor = field.locator(".tox.tox-hugerte");
    browserPage.waitForCondition(() -> {
      BoundingBox editorBounds = editor.boundingBox();
      BoundingBox menuBounds = overflowToolbar.boundingBox();
      return editorBounds != null
          && menuBounds != null
          && menuBounds.x >= Math.max(0, editorBounds.x) - 1
          && menuBounds.x + menuBounds.width
              <= Math.min(browserPage.viewportSize().width, editorBounds.x + editorBounds.width)
                  + 1;
    });
  }

  @Test
  @Tag("editor-regression")
  @DisplayName("EDITOR-01: Eine formatierte Mitteilung über Markdown bearbeiten und senden")
  void formattedNotificationSurvivesMarkdownReviewAndDelivery() {
    AdminUsersPage users = admin();
    users.open();
    String recipient = "editor-" + UUID.randomUUID() + "@example.test";
    users.createActiveUser(recipient, BrowserTestAccounts.USER_PASSWORD);
    NotificationComposePage compose = new NotificationComposePage(browserPage);
    compose.open();
    compose.select(recipient);
    String subject = "Editor " + UUID.randomUUID();
    compose.title().fill(subject);
    Locator field = compose.root().locator("#admin-notifications-body");
    Locator body = RichEditorInput.body(field);
    writeFormattedTestMessage(field, body);

    compose.review().click();
    Locator preview = browserPage.locator(".cosmos-notification-compose-preview-content");
    assertMessageContent(preview, "Value");
    assertThat(preview.locator("pre .token.keyword").first()).hasText("int");
    assertThat(compose.send()).isEnabled();
    browserPage.reload();
    assertThat(compose.title()).hasValue(subject);
    assertMessageContent(body, "Value");
    assertThat(compose.send()).isHidden();
    RichEditorInput.selectMode(field, true);

    Locator markdown = RichEditorInput.markdown(field);
    assertThat(markdown).isVisible();
    String source = RichEditorInput.markdownValue(field);
    assertTrue(
        source.contains("<h2 class=\"center\"><strong>Editor heading</strong></h2>"), source);
    assertTrue(
        source.contains("|") && source.contains("Result") && source.contains("Value"), source);
    assertTrue(
        source.contains("[**Reference**](https://example.test/docs \"Editor docs\")"), source);
    assertTrue(source.contains("````java\nint count = 3;\n```\n  use(count);"), source);
    assertThat(markdown.locator(".cosmos-markdown-attribute").first()).hasText("class");
    assertThat(
            markdown
                .locator(".cosmos-markdown-tag")
                .filter(new Locator.FilterOptions().setHasText(Pattern.compile("^java$"))))
        .isVisible();
    markdown.fill(
        "## Source heading\n\n" + source.replace("Value", "Updated value") + "\n\n````\n```\n````");
    assertReadableSourceHeading(markdown);
    assertThat(
            markdown
                .locator(".cm-line")
                .filter(new Locator.FilterOptions().setHasText("use(count);"))
                .locator("[class^='cosmos-markdown-']"))
        .hasCount(0);
    RichEditorInput.selectMode(field, false);
    body.press("Control+End");
    body.press("Enter");
    body.pressSequentially("Code after the literal fence");
    Locator loadedCodeBlock = body.locator("pre").last();
    assertThat(loadedCodeBlock).containsText("Code after the literal fence");
    assertTrue(loadedCodeBlock.textContent().startsWith("```"));

    assertMessageContent(body, "Updated value");
    assertThat(compose.send()).isHidden();
    compose.review().click();
    assertMessageContent(preview, "Updated value");
    compose.send().click();
    compose.notice(uiTexts.getNotificationsSent());
    try (BrowserActor receiver = new BrowserActor(testBrowser)) {
      receiver.login(recipient, BrowserTestAccounts.USER_PASSWORD);
      new UserMenu(receiver.browserPage).selectTestLanguage();
      NotificationInboxPage inbox = new NotificationInboxPage(receiver.browserPage);
      inbox.open();
      inbox.row(inbox.inbox(), subject).locator(".cosmos-notification-row-open").click();
      assertMessageContent(inbox.dialog(), "Updated value");
      assertThat(inbox.dialog().locator("pre .token.keyword").first()).hasText("int");
    }
  }

  private void assertReadableSourceHeading(Locator markdown) {
    Locator heading =
        markdown
            .locator(".cosmos-markdown-heading")
            .filter(
                new Locator.FilterOptions()
                    .setHasText(Pattern.compile("^\\s*Source heading\\s*$")));
    assertThat(heading).isVisible();
    double contrast =
        ((Number)
                heading.evaluate(
                    """
                    heading => {
                      const canvas = document.createElement('canvas');
                      canvas.width = canvas.height = 1;
                      const context = canvas.getContext('2d');
                      function luminance(color) {
                        context.clearRect(0, 0, 1, 1);
                        context.fillStyle = color;
                        context.fillRect(0, 0, 1, 1);
                        const channels = [...context.getImageData(0, 0, 1, 1).data].slice(0, 3);
                        const [red, green, blue] = channels.map(channel => {
                          const value = channel / 255;
                          return value <= 0.04045 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4;
                        });
                        return 0.2126 * red + 0.7152 * green + 0.0722 * blue;
                      }
                      let panel = heading;
                      while (getComputedStyle(panel).backgroundColor === 'rgba(0, 0, 0, 0)') {
                        panel = panel.parentElement;
                      }
                      const text = luminance(getComputedStyle(heading).color);
                      const background = luminance(getComputedStyle(panel).backgroundColor);
                      return (Math.max(text, background) + 0.05) / (Math.min(text, background) + 0.05);
                    }
                    """))
            .doubleValue();
    assertTrue(contrast >= 4.5, "Kontrast der Markdown-Überschrift: " + contrast);
  }

  private void writeFormattedTestMessage(Locator field, Locator body) {
    body.fill("Editor heading");
    body.press("Home");
    body.press("Shift+End");
    RichEditorInput.toolbar(field, "blocks").click();
    RichEditorInput.menuItem(browserPage, "Heading 2", "Überschrift 2").click();
    RichEditorInput.toolbar(field, "bold").click();
    RichEditorInput.moreFormatting(field, "aligncenter").click();
    assertThat(body.locator("h2[style*='center'] strong, h2.cosmos-rich-align-center strong"))
        .hasText("Editor heading");

    body.press("Control+End");
    body.press("Enter");
    body.pressSequentially("Reference");
    body.press("Home");
    body.press("Shift+End");
    RichEditorInput.moreFormatting(field, "link").click();
    Locator linkDialog = browserPage.locator(".tox-hugerte-aux .tox-dialog");
    linkDialog.locator("input[type='url']").fill("https://example.test/docs");
    linkDialog.getByPlaceholder(uiTexts.getRichEditorLinkTitlePlaceholder()).fill("Editor docs");
    linkDialog.locator(".tox-dialog__footer .tox-button:not(.tox-button--secondary)").click();
    assertThat(body.locator("a")).hasText("Reference");

    body.press("Control+End");
    body.press("Enter");
    body.pressSequentially("Keep");
    body.press("Home");
    body.press("Shift+End");
    RichEditorInput.toolbar(field, "italic").click();
    RichEditorInput.toolbar(field, "removeformat").click();
    assertThat(body.locator("p em")).hasCount(0);
    RichEditorInput.toolbar(field, "undo").click();
    assertThat(body.locator("p em")).hasText("Keep");
    RichEditorInput.selectMode(field, true);
    assertTrue(RichEditorInput.markdownValue(field).contains("*Keep*"));
    RichEditorInput.selectMode(field, false);
    RichEditorInput.toolbar(field, "redo").click();
    assertThat(body.locator("p em")).hasCount(0);

    body.press("Control+End");
    body.press("Enter");
    body.pressSequentially("````java");
    body.press("Enter");
    RichEditorInput.toolbar(field, "undo").click();
    assertThat(body.locator("pre")).hasCount(0);
    RichEditorInput.toolbar(field, "redo").click();
    assertThat(body.locator("pre.language-java")).isVisible();
    body.pressSequentially("int count = 3;");
    body.press("Enter");
    body.pressSequentially("```");
    body.press("Enter");
    body.pressSequentially("  use(count);");
    body.press("Enter");
    body.pressSequentially("````");
    body.press("Enter");
    String codeText = body.locator("pre.language-java").textContent();
    assertTrue(codeText.contains("\n```\n  use(count);"), codeText);

    RichEditorInput.moreFormatting(field, "table").click();
    RichEditorInput.menuItem(browserPage, "Table", "Tabelle").hover();
    RichEditorInput.tableGridCell(field, 2, 2).click();
    Locator cells = body.locator("table td");
    List<String> cellValues = List.of("Key", "Result", "Test", "Value");
    for (int index = 0; index < cellValues.size(); index++) {
      Locator cell = cells.nth(index);
      cell.click();
      assertThat(RichEditorInput.moreFormattingPopup(field)).isHidden();
      browserPage.keyboard().type(cellValues.get(index));
      assertThat(cell).hasText(cellValues.get(index));
    }
    cells.first().click();
    RichEditorInput.moreFormatting(field, "table").click();
    RichEditorInput.menuItem(browserPage, "Row", "Zeile").hover();
    RichEditorInput.menuItem(browserPage, "Row header", "Zeilenkopf").click();
    assertThat(body.locator("thead th")).hasText(new String[] {"Key", "Result"});
  }

  @Test
  @Tag("editor-regression")
  @DisplayName(
      "EDITOR-04: Bild- und Dateianhänge bleiben getrennt und lassen sich intern verlinken")
  void multipleAttachmentsRemainDistinctInTheEditorAndPreview() throws IOException {
    admin();
    NotificationComposePage compose = new NotificationComposePage(browserPage);
    compose.open();
    compose.select(BrowserTestAccounts.SUPERADMIN_EMAIL);
    compose.title().fill("Attachment example");
    Locator editorField = compose.root().locator("#admin-notifications-body");
    Locator editorBody = RichEditorInput.body(editorField);

    Locator uploadButton = RichEditorInput.toolbar(editorField, "cosmosattachimage");
    RichEditorInput.toolbar(editorField, "cosmosfullscreen").click();
    browserPage
        .waitForFileChooser(uploadButton::click)
        .setFiles(
            new FilePayload[] {
              attachmentImage(0xDC4022, "jpeg"), attachmentImage(0x2240DC, "jpeg")
            });
    RichEditorInput.toolbar(editorField, "cosmosfullscreen").click();

    Locator attachmentList = RichEditorInput.openSavedAttachments(compose.root());
    Locator firstRow = attachmentRow(attachmentList, "capture.jpeg");
    Locator secondRow = attachmentRow(attachmentList, "capture (1).jpeg");
    assertThat(firstRow).isVisible();
    assertThat(secondRow).isVisible();
    assertThat(compose.root().locator(".cosmos-message-attachments-summary"))
        .containsText(uiTexts.getMessageImageAttachmentCount("2", "3"));
    String firstImage = firstRow.locator("img").getAttribute("src");
    String secondImage = secondRow.locator("img").getAttribute("src");
    assertNotEquals(firstImage, secondImage);
    assertAttachmentImageDialog(firstRow, firstImage);
    assertAttachmentImageDialog(secondRow, secondImage);

    verifyImageDescriptionAndEditing(firstRow, secondRow, editorField, editorBody);

    byte[] fileBytes = "First line\nSecond line".getBytes(StandardCharsets.UTF_8);
    browserPage
        .waitForFileChooser(uploadButton::click)
        .setFiles(new FilePayload("readme.txt", "text/plain", fileBytes));
    Locator fileRow = attachmentRow(attachmentList, "readme.txt");
    assertThat(fileRow).isVisible();
    assertThat(compose.root().locator(".cosmos-message-attachments-summary"))
        .containsText(uiTexts.getMessageImageAttachmentCount("3", "3"));

    assertThat(fileRow.locator(".cosmos-message-attachment-insert")).hasCount(0);
    editorBody.press("Control+End");
    attachmentMenuAction(fileRow, uiTexts.getMessageImageInsertLink()).click();
    Locator linkDialog = browserPage.locator(".cosmos-message-attachment-link-dialog[opened]");
    linkDialog
        .getByRole(
            AriaRole.TEXTBOX,
            new Locator.GetByRoleOptions().setName(uiTexts.getMessageImageLinkText()))
        .fill("Read the notes");
    linkDialog
        .getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions()
                .setName(uiTexts.getMessageImageInsertLink())
                .setExact(true))
        .click();
    Locator insertedLink = editorBody.getByRole(AriaRole.LINK);
    assertThat(insertedLink).hasText("Read the notes");
    browserPage.keyboard().type(" More details");
    assertThat(editorBody).containsText("More details");
    assertThat(insertedLink).hasText("Read the notes");

    compose.review().click();
    verifyAttachmentPreviewAndDownloads();
  }

  private void verifyAttachmentPreviewAndDownloads() throws IOException {
    Locator preview = browserPage.locator(".cosmos-notification-compose-preview-content");
    assertThat(preview.locator(".cosmos-formatted-text img[alt='New Second screenshot']"))
        .hasAttribute("data-size", "37.4");
    Locator previewAttachments = preview.locator(".cosmos-message-read-attachments");
    Locator previewSummary = previewAttachments.locator(".cosmos-message-attachments-summary");
    assertThat(previewSummary).containsText(uiTexts.getMessageImageAttachments());
    assertThat(preview.locator(".cosmos-notification-attachment-count"))
        .hasAttribute("aria-label", uiTexts.getNotificationsAttachmentCount(3, "3"));
    assertThat(previewSummary.locator(".cosmos-message-attachments-summary-meta")).hasCount(0);
    assertThat(previewAttachments).hasJSProperty("opened", false);
    if (previewAttachments.getAttribute("opened") == null) {
      previewSummary.click();
    }
    Locator previewFileRow = attachmentRow(previewAttachments, "readme.txt");
    assertThat(previewFileRow).isVisible();
    previewFileRow
        .getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions()
                .setName(uiTexts.getMessageAttachmentOpen() + " · readme.txt"))
        .click();
    Locator attachmentViewer =
        browserPage.locator("vaadin-dialog.cosmos-message-image-dialog[opened]");
    assertThat(attachmentViewer.locator(".cosmos-message-file-lightbox"))
        .containsText("readme.txt");
    Locator infoButton =
        attachmentViewer.getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName(uiTexts.getMessageAttachmentInfo()));
    infoButton.click();
    assertThat(browserPage.locator("vaadin-popover.cosmos-message-attachment-info[opened]"))
        .containsText("readme.txt");
    infoButton.click();
    Download viewerDownload =
        browserPage.waitForDownload(() ->
            attachmentViewer
                .getByRole(
                    AriaRole.BUTTON,
                    new Locator.GetByRoleOptions().setName(uiTexts.getMessageImageDownload()))
                .click());
    assertEquals("readme.txt", viewerDownload.suggestedFilename());
    assertThat(attachmentViewer.locator(".cosmos-message-file-lightbox")).isVisible();
    attachmentViewer
        .getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName(uiTexts.getNotificationsClose()))
        .click();
    Download fileDownload =
        browserPage.waitForDownload(() ->
            preview
                .getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Read the notes"))
                .click());
    assertEquals("readme.txt", fileDownload.suggestedFilename());
    assertEquals("First line\nSecond line", Files.readString(fileDownload.path()));
  }

  private void verifyImageDescriptionAndEditing(
      Locator firstRow, Locator secondRow, Locator editorField, Locator editorBody) {
    attachmentMenuAction(secondRow, uiTexts.getMessageFileEdit()).click();
    Locator descriptionDialog =
        browserPage.locator(".cosmos-message-image-description-dialog[opened]");
    Locator descriptionField =
        descriptionDialog.getByRole(
            AriaRole.TEXTBOX,
            new Locator.GetByRoleOptions().setName(uiTexts.getMessageImageDescription()));
    descriptionField.pressSequentially("Second screenshot");
    assertThat(descriptionField).hasValue("Second screenshot");
    descriptionDialog
        .getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName(uiTexts.getAccountSettingsSave()))
        .click();
    assertThat(descriptionDialog).hasCount(0);

    Download downloadedImage =
        browserPage.waitForDownload(
            () -> attachmentMenuAction(firstRow, uiTexts.getMessageImageDownload()).click());
    assertEquals("capture.jpeg", downloadedImage.suggestedFilename());

    secondRow
        .getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName(uiTexts.getMessageImageInsert()).setExact(true))
        .click();
    Locator insertedImage = editorBody.locator("img[alt='Second screenshot']");
    assertThat(insertedImage).isVisible();
    RichEditorInput.selectMode(editorField, true);
    String markdownWithImage = RichEditorInput.markdownValue(editorField);
    assertTrue(markdownWithImage.contains("![Second screenshot]("), markdownWithImage);
    Locator markdown = RichEditorInput.markdown(editorField);
    markdown.press("Control+Home");
    markdown.press("ArrowRight");
    markdown.press("ArrowRight");
    markdown.pressSequentially("New ");
    assertTrue(RichEditorInput.markdownValue(editorField).startsWith("![New Second screenshot]("));
    markdown.press("Control+z");
    assertTrue(RichEditorInput.markdownValue(editorField).startsWith("![Second screenshot]("));
    markdown.press("Control+Shift+KeyZ");
    assertTrue(RichEditorInput.markdownValue(editorField).startsWith("![New Second screenshot]("));
    RichEditorInput.selectMode(editorField, false);
    Locator sizedImage = editorBody.locator("img[alt='New Second screenshot']");
    assertThat(sizedImage).isVisible();
    verifyImageSizeOnNarrowEditor(sizedImage);
  }

  private void verifyImageSizeOnNarrowEditor(Locator sizedImage) {
    browserPage.setViewportSize(360, 900);
    sizedImage.click();
    Locator sizePopup =
        browserPage.locator(".tox-pop__dialog:has([data-mce-name='cosmosimagesizecustom'])");
    Locator smallButton =
        verifyImageSizeLabel(sizePopup, "small", uiTexts.getMessageImageSizeSmall());
    Locator mediumButton =
        verifyImageSizeLabel(sizePopup, "medium", uiTexts.getMessageImageSizeMedium());
    verifyImageSizeLabel(sizePopup, "large", uiTexts.getMessageImageSizeLarge());
    Locator customButton =
        verifyImageSizeLabel(sizePopup, "custom", uiTexts.getMessageImageSizeCustom());
    Locator sizeField =
        sizePopup.getByRole(
            AriaRole.SPINBUTTON,
            new Locator.GetByRoleOptions().setName(uiTexts.getMessageImageSizeValue()));

    customButton.press("Enter");
    assertThat(sizeField).isFocused();
    sizeField.fill("25");
    sizeField.press("Tab");
    assertThat(sizedImage).hasAttribute("data-size", "small");
    assertThat(smallButton).hasAttribute("aria-pressed", "true");
    double smallWidth = sizedImage.boundingBox().width;

    sizeField.fill("37.4");
    sizeField.press("Enter");
    assertThat(sizedImage).hasAttribute("data-size", "37.4");
    assertThat(customButton).hasAttribute("aria-pressed", "true");
    browserPage.waitForCondition(() -> sizedImage.boundingBox().width > smallWidth);

    sizeField.fill("50.0");
    sizeField.press("Enter");
    assertThat(sizedImage).hasAttribute("data-size", "medium");
    assertThat(mediumButton).hasAttribute("aria-pressed", "true");
    sizeField.fill("37.4");
    sizeField.press("Enter");
    assertThat(sizedImage).hasAttribute("data-size", "37.4");
    browserPage.setViewportSize(1280, 900);
  }

  private Locator verifyImageSizeLabel(Locator sizePopup, String size, String expectedLabel) {
    Locator presetButton = sizePopup.locator("[data-mce-name='cosmosimagesize" + size + "']");
    Locator label = presetButton.locator(".tox-tbtn__select-label");
    assertThat(label).hasText(expectedLabel);
    assertThat(label).isInViewport();
    assertTrue(
        (Boolean)
            label.evaluate(
                "label => label.scrollWidth <= label.clientWidth && label.scrollHeight <= label.clientHeight"),
        "Die Beschriftung der Bildgröße muss vollständig lesbar sein.");
    return presetButton;
  }

  @Test
  @Tag("editor-regression")
  @DisplayName("EDITOR-05: Mehrfach-Upload mit konfigurierter Grenze und gleichnamigen Dateien")
  void attachmentBatchKeepsFileVersionsAtTheConfiguredLimit() {
    admin();
    AdminConfigurationPage configuration = new AdminConfigurationPage(browserPage);
    String limitLabel = uiTexts.getAdminConfigMessageImageCount();
    String fileLimitLabel = uiTexts.getAdminConfigMessageFileLimit();
    configuration.open(AdminConfigGroup.IMAGE_UPLOADS);
    String originalLimit = configuration.value(limitLabel);
    String originalFileLimit = configuration.value(fileLimitLabel);
    configuration.enter(limitLabel, "5");
    configuration.enter(fileLimitLabel, "22");
    configuration.save();
    try {
      NotificationComposePage compose = new NotificationComposePage(browserPage);
      compose.open();
      Locator editor = compose.root().locator("#admin-notifications-body");
      Locator attach = RichEditorInput.toolbar(editor, "cosmosattachimage");
      Locator attachmentList = RichEditorInput.openSavedAttachments(compose.root());
      browserPage
          .waitForFileChooser(attach::click)
          .setFiles(
              new FilePayload[] {
                new FilePayload("discard.bin", "application/octet-stream", new byte[] {1}),
                new FilePayload("report.txt", "text/plain", new byte[] {'1'}),
                new FilePayload("report.txt", "text/plain", new byte[] {'2'}),
                new FilePayload("context.txt", "text/plain", new byte[] {'3'}),
                new FilePayload("appendix.txt", "text/plain", new byte[] {'4'})
              });
      assertThat(attachmentRow(attachmentList, "report.txt")).isVisible();
      Locator secondVersion = attachmentRow(attachmentList, "report (1).txt");
      assertThat(secondVersion).isVisible();
      assertThat(attachmentRow(attachmentList, "appendix.txt")).isVisible();
      assertThat(compose.root().locator(".cosmos-message-attachments-summary > span").last())
          .hasText(uiTexts.getMessageImageAttachmentCount("4", "5"));
      Locator uploadFeedback =
          compose.root().locator(".cosmos-message-attachments [role='status']");
      assertThat(uploadFeedback).containsText(uiTexts.getMessageImageUploadFailed());
      assertThat(uploadFeedback).not().containsText("5 MB");
      attachmentMenuAction(secondVersion, uiTexts.getMessageImageInsertLink()).click();
      Locator dialog = browserPage.locator(".cosmos-message-attachment-link-dialog[opened]");
      assertThat(dialog.getByRole(AriaRole.TEXTBOX)).hasValue("report (1).txt");
      dialog
          .getByRole(
              AriaRole.BUTTON,
              new Locator.GetByRoleOptions()
                  .setName(uiTexts.getNotificationsClose())
                  .setExact(true))
          .last()
          .click();
    } finally {
      configuration.open(AdminConfigGroup.IMAGE_UPLOADS);
      configuration.enter(limitLabel, originalLimit);
      configuration.enter(fileLimitLabel, originalFileLimit);
      configuration.save();
    }
  }

  @Test
  @Tag("editor-regression")
  @DisplayName(
      "EDITOR-08: Dateianhänge lassen sich ablegen, erneut laden und nach dem Limit entfernen")
  void remainingFileUploadsCanBeRetriedAndRespectTheAttachmentLimit() throws IOException {
    admin();
    AdminConfigurationPage configuration = new AdminConfigurationPage(browserPage);
    String limitLabel = uiTexts.getAdminConfigMessageImageCount();
    configuration.open(AdminConfigGroup.IMAGE_UPLOADS);
    String originalLimit = configuration.value(limitLabel);
    configuration.enter(limitLabel, "6");
    configuration.save();
    try {
      NotificationComposePage compose = new NotificationComposePage(browserPage);
      compose.open();
      Locator editor = compose.root().locator("#admin-notifications-body");
      Locator attach = RichEditorInput.toolbar(editor, "cosmosattachimage");
      Locator attachments = compose.root().locator(".cosmos-message-attachments");
      attachments.locator(".cosmos-message-attachments-summary").click();
      Locator queue = attachments.locator(".cosmos-message-upload-queue");
      Locator emptyQueue = queue.getByText(uiTexts.getMessageFileUploadQueueEmpty());
      assertThat(queue.locator(".cosmos-message-upload-queue-count")).hasText("(0)");
      assertThat(attachments.locator(".cosmos-message-upload-queue-separator")).isVisible();
      assertThat(emptyQueue).isHidden();
      queue.locator("vaadin-details-summary").click();
      assertThat(emptyQueue).isVisible();
      queue.locator("vaadin-details-summary").click();

      Locator savedAttachments = attachments.locator(".cosmos-message-saved-attachments");
      Locator savedSummary = savedAttachments.locator("vaadin-details-summary");
      Locator savedCount = savedSummary.locator(".cosmos-message-saved-attachments-count");
      Locator emptySaved =
          savedAttachments.getByText(uiTexts.getMessageFileSavedAttachmentsEmpty());
      assertThat(savedSummary.getByText(uiTexts.getMessageFileSavedAttachments())).isVisible();
      assertThat(savedCount).hasText("(0)");
      assertThat(savedAttachments).hasJSProperty("opened", true);
      assertThat(emptySaved).isVisible();
      savedSummary.click();

      try (ByteArrayOutputStream zipBytes = new ByteArrayOutputStream()) {
        try (ZipOutputStream zip = new ZipOutputStream(zipBytes)) {
          zip.finish();
        }
        RichEditorInput.dropFiles(
            attachments.locator("vaadin-upload-drop-zone"),
            List.of(
                new FilePayload(
                    "scan.pdf",
                    "application/pdf",
                    "%PDF-1.7\n".getBytes(StandardCharsets.US_ASCII)),
                new FilePayload("files.zip", "application/zip", zipBytes.toByteArray())));
      }
      assertThat(savedCount).hasText("(2)");
      assertThat(savedAttachments).hasJSProperty("opened", false);
      Locator list = RichEditorInput.openSavedAttachments(attachments);
      assertThat(emptySaved).isHidden();
      assertThat(attachmentRow(list, "scan.pdf")).isVisible();
      assertThat(attachmentRow(list, "files.zip")).isVisible();
      Locator feedback = attachments.locator("[role=status]");
      verifyInterruptedFileTransfer(attach, attachments, list);

      int limit = 5 * 1024 * 1024;
      byte[] content = new byte[limit];
      Arrays.fill(content, (byte) 'A');
      FilePayload oversizedFile =
          new FilePayload("too-large.txt", "text/plain", Arrays.copyOf(content, limit + 1));
      browserPage.waitForFileChooser(attach::click).setFiles(oversizedFile);
      compose.notice(uiTexts.getBaseFailedTitle(), uiTexts.getMessageFileUploadSizeError(5));
      RichEditorInput.dropFiles(
          attachments.locator("vaadin-upload-drop-zone"), List.of(oversizedFile));
      compose.notice(uiTexts.getBaseFailedTitle(), uiTexts.getMessageFileUploadSizeError(5));
      assertThat(feedback).isHidden();
      assertThat(attachments.locator("vaadin-upload-file[error]")).hasCount(0);
      assertThat(attachmentRow(list, "too-large.txt")).hasCount(0);
      browserPage
          .waitForFileChooser(attach::click)
          .setFiles(
              new FilePayload[] {
                new FilePayload("five-a.txt", "text/plain", content),
                new FilePayload("five-b.txt", "text/plain", content),
                new FilePayload("five-c.txt", "text/plain", content),
                new FilePayload("five-d.txt", "text/plain", content)
              });
      assertThat(attachments.locator(".cosmos-message-attachments-summary > span").last())
          .hasText(uiTexts.getMessageImageAttachmentCount("6", "6"));
      Locator largeAttachment =
          list.locator(".cosmos-message-attachment-row")
              .filter(new Locator.FilterOptions().setHasText(Pattern.compile("five-[abc]\\.txt")))
              .first();
      attachmentMenuAction(largeAttachment, uiTexts.getMessageFileDelete()).click();
      browserPage.locator("#message-image-delete-dialog-submit").click();
      assertThat(attachments.locator(".cosmos-message-attachments-summary > span").last())
          .hasText(uiTexts.getMessageImageAttachmentCount("5", "6"));
      assertThat(browserPage.locator("vaadin-notification-card:not([closing])")).hasCount(0);
      browserPage
          .waitForFileChooser(attach::click)
          .setFiles(new FilePayload("five-d.txt", "text/plain", content));
      assertThat(attachments.locator(".cosmos-message-attachments-summary > span").last())
          .hasText(uiTexts.getMessageImageAttachmentCount("6", "6"));
      compose.notice(uiTexts.getBaseSuccessTitle(), uiTexts.getMessageFileUploadSuccess());
      assertThat(feedback).isHidden();
      assertThat(queue.locator(".cosmos-message-upload-queue-count")).hasText("(0)");
      assertThat(emptyQueue).isHidden();
      verifyFullEditorRejectsAnImage(compose, editor);
    } finally {
      configuration.open(AdminConfigGroup.IMAGE_UPLOADS);
      configuration.enter(limitLabel, originalLimit);
      configuration.save();
    }
  }

  private void verifyFullEditorRejectsAnImage(NotificationComposePage compose, Locator editor)
      throws IOException {
    assertThat(editor).hasAttribute("data-attachment-limit-reached", "");
    FilePayload image = attachmentImage(0x2266ff);
    String clipboardImage = Base64.getEncoder().encodeToString(image.buffer);
    String limitMessage = uiTexts.getMessageImageTooMany(6);
    Locator body = RichEditorInput.body(editor);
    pasteClipboardImage(body, clipboardImage);
    compose.notice(uiTexts.getBaseFailedTitle(), limitMessage);
    RichEditorInput.dropFiles(body, List.of(image));
    compose.notice(uiTexts.getBaseFailedTitle(), limitMessage);
    assertThat(body.locator("img")).hasCount(0);

    RichEditorInput.selectMode(editor, true);
    String markdown = RichEditorInput.markdownValue(editor);
    pasteClipboardImage(RichEditorInput.markdown(editor), clipboardImage);
    compose.notice(uiTexts.getBaseFailedTitle(), limitMessage);
    assertEquals(markdown, RichEditorInput.markdownValue(editor));
  }

  private void verifyInterruptedFileTransfer(Locator attach, Locator attachments, Locator list) {
    Consumer<Route> interruptUpload =
        route -> {
          if (route.request().headers().containsKey("x-message-image-draft")) {
            route.abort("connectionreset");
          } else {
            route.resume();
          }
        };
    FilePayload retryFile = new FilePayload("retry.txt", "text/plain", new byte[] {'B'});
    Locator failedRow = attachments.locator("vaadin-upload-file[error]");
    Locator retryButton = failedRow.locator("[part=retry-button]");
    Locator attachmentDetails = attachments.locator(".cosmos-message-attachments-details");
    attachmentDetails.locator(".cosmos-message-attachments-summary").click();
    browserPage.route("**/*", interruptUpload);
    try {
      browserPage.waitForFileChooser(attach::click).setFiles(retryFile);
      Locator notification =
          browserPage
              .locator("vaadin-notification-card:not([closing])")
              .filter(
                  new Locator.FilterOptions().setHasText(uiTexts.getMessageFileTransferFailed()));
      assertThat(notification).isVisible();
      assertThat(attachmentDetails).hasJSProperty("opened", false);
      assertThat(retryButton).isHidden();
      notification
          .getByRole(
              AriaRole.BUTTON,
              new Locator.GetByRoleOptions()
                  .setName(uiTexts.getMessageFileOpenAttachments())
                  .setExact(true))
          .click();
      assertThat(attachmentDetails).hasJSProperty("opened", true);
      assertThat(failedRow.locator("[part=error]")).hasText(uiTexts.getMessageFileTransferFailed());
      assertThat(retryButton).isVisible();
      assertThat(attachments.getByText(uiTexts.getMessageFileUploadQueueEmpty())).isHidden();
      assertThat(attachmentRow(list, "retry.txt")).hasCount(0);
    } finally {
      browserPage.unroute("**/*", interruptUpload);
    }
    retryButton.click();
    assertThat(attachmentRow(list, "retry.txt")).isVisible();
    assertThat(failedRow).isHidden();
  }

  @Test
  @Tag("editor-regression")
  @DisplayName(
      "EDITOR-06: Verzögerter Bild-Upload behält Einfügeort und Schreibcursor beim Wechsel")
  void delayedClipboardImagePreservesItsPositionAndTheCurrentCaret() throws IOException {
    admin();
    String image = Base64.getEncoder().encodeToString(attachmentImage(0xff715da8).buffer);

    verifyDelayedClipboardImage(image, false, false);
    verifyDelayedClipboardImage(image, true, true);
    verifyDelayedClipboardImage(image, false, true);
    verifyDelayedClipboardImage(image, true, false);
  }

  private void verifyDelayedClipboardImage(String image, boolean fromMarkdown, boolean toMarkdown) {
    NotificationComposePage compose = new NotificationComposePage(browserPage);
    compose.open();
    Locator editorField = compose.root().locator("#admin-notifications-body");
    RichEditorInput.selectMode(editorField, true);
    Locator markdown = RichEditorInput.markdown(editorField);
    markdown.fill("First paragraph\n\nInsert image here\n\nKeep writing here");
    Locator formatted = RichEditorInput.body(editorField);
    Locator pasteInput = fromMarkdown ? markdown : formatted;
    if (fromMarkdown) {
      markdown.press("Control+Home");
      markdown.press("ArrowDown");
      markdown.press("ArrowDown");
    } else {
      RichEditorInput.selectMode(editorField, false);
      formatted.locator("p").nth(1).click();
    }
    pasteInput.press("End");
    Locator writingInput = toMarkdown ? markdown : formatted;
    int expectedImages = fromMarkdown == toMarkdown ? 1 : 2;
    pasteImageWhileWritingElsewhere(
        pasteInput,
        image,
        expectedImages,
        () -> {
          if (fromMarkdown != toMarkdown) {
            RichEditorInput.selectMode(editorField, toMarkdown);
            if (toMarkdown) {
              RichEditorInput.selectMode(editorField, false);
              RichEditorInput.selectMode(editorField, true);
            }
          }
          return writingInput;
        });

    if (toMarkdown) {
      browserPage.waitForCondition(() ->
          RichEditorInput.markdownValue(editorField).split("/editor-bilder/", -1).length - 1
              == expectedImages);
      browserPage.keyboard().type(" again");
      String source = RichEditorInput.markdownValue(editorField);
      assertTrue(source.endsWith("Keep writing here later again"), source);
      String middleParagraph = source.split("\n\n")[1];
      assertTrue(middleParagraph.startsWith("Insert image here![]("), source);
      assertEquals(expectedImages, middleParagraph.split("/editor-bilder/", -1).length - 1, source);
      assertEquals(
          expectedImages,
          Pattern.compile("/editor-bilder/[a-f0-9-]+")
              .matcher(middleParagraph)
              .results()
              .map(MatchResult::group)
              .distinct()
              .count(),
          source);
    } else {
      Locator images = formatted.locator("p").nth(1).locator("img");
      assertThat(images).hasCount(expectedImages);
      assertThat(formatted.locator("img")).hasCount(expectedImages);
      assertEquals(
          expectedImages,
          images.all().stream()
              .map(imageLocator -> imageLocator.getAttribute("src"))
              .distinct()
              .count());
      browserPage.keyboard().type(" again");
      assertThat(formatted.locator("p").last()).hasText("Keep writing here later again");
    }

    Locator rows =
        RichEditorInput.openSavedAttachments(compose.root())
            .locator(".cosmos-message-attachment-row:visible");
    for (int remaining = expectedImages; remaining > 0; remaining--) {
      assertThat(rows).hasCount(remaining);
      attachmentMenuAction(rows.first(), uiTexts.getMessageImageDelete()).click();
      browserPage.locator("#message-image-delete-dialog-submit").click();
    }
    assertThat(rows).hasCount(0);
    assertThat(compose.root().getByText(uiTexts.getMessageFileSavedAttachmentsEmpty())).isVisible();
  }

  private void pasteImageWhileWritingElsewhere(
      Locator pasteInput, String image, int imageCount, Supplier<Locator> nextInput) {
    AtomicReference<Route> pendingUpload = new AtomicReference<>();
    Consumer<Route> holdClipboardUpload =
        route -> {
          boolean clipboardRequest =
              "clipboard".equals(route.request().headers().get("x-message-image-inline"));
          if (!clipboardRequest || !pendingUpload.compareAndSet(null, route)) {
            route.resume();
          }
        };
    browserPage.route("**/*", holdClipboardUpload);
    try {
      pasteClipboardImage(pasteInput, image);
      browserPage.waitForCondition(() -> pendingUpload.get() != null);
      if (imageCount > 1) {
        pasteClipboardImage(pasteInput, image);
      }
      Locator writingInput = nextInput.get();
      writingInput.press("Control+End");
      writingInput.pressSequentially(" later");
    } finally {
      Route uploadRoute = pendingUpload.get();
      if (uploadRoute != null) {
        uploadRoute.resume();
      }
      browserPage.unroute("**/*", holdClipboardUpload);
    }
  }

  private static void pasteClipboardImage(Locator input, String image) {
    input.evaluate(
        """
        (input, image) => {
          const view = input.ownerDocument.defaultView;
          const bytes = Uint8Array.from(view.atob(image), character => character.charCodeAt(0));
          const clipboardData = new view.DataTransfer();
          clipboardData.items.add(new view.File([bytes], 'paste.png', {type: 'image/png'}));
          input.dispatchEvent(new view.ClipboardEvent('paste', {bubbles: true, cancelable: true, clipboardData}));
        }
        """,
        image);
  }

  private static FilePayload attachmentImage(int color) throws IOException {
    return attachmentImage(color, "png");
  }

  private static FilePayload attachmentImage(int color, String format) throws IOException {
    return RichEditorInput.attachmentImage("capture." + format, format, color);
  }

  private void assertAttachmentImageDialog(Locator row, String imagePath) {
    Locator thumbnailButton = row.locator(".cosmos-message-image-thumbnail-button");
    assertThat(thumbnailButton.locator("img")).isVisible();
    assertTrue(
        (Boolean)
            thumbnailButton.evaluate(
                """
                button => {
                  const buttonBounds = button.getBoundingClientRect();
                  const imageBounds = button.querySelector('img').getBoundingClientRect();
                  return ['left', 'right', 'top', 'bottom'].every(
                    edge => Math.abs(buttonBounds[edge] - imageBounds[edge]) < 1
                  );
                }
                """),
        "Die Bildminiatur füllt den Button bis an alle vier Kanten aus.");
    thumbnailButton.click();
    Locator dialog = browserPage.locator("vaadin-dialog.cosmos-message-image-dialog[opened]");
    assertThat(dialog.locator("img")).hasAttribute("src", imagePath);
    dialog
        .getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName(uiTexts.getNotificationsClose()).setExact(true))
        .last()
        .click();
    assertThat(dialog).hasCount(0);
  }

  @Test
  @Tag("editor-regression")
  @DisplayName("EDITOR-09: Bildmitteilung aus der Ablage senden und in Postfach und Archiv öffnen")
  void imageOnlyNotificationUsesSeparateLimitsAndKeepsItsAttachmentPrivate() throws IOException {
    AdminUsersPage users = admin();
    users.open();
    String recipient = "attachment-" + UUID.randomUUID() + "@example.test";
    String unrelated = "unrelated-" + UUID.randomUUID() + "@example.test";
    users.createActiveUser(recipient, BrowserTestAccounts.USER_PASSWORD);
    users.createActiveUser(unrelated, BrowserTestAccounts.USER_PASSWORD);
    AdminConfigurationPage configuration = new AdminConfigurationPage(browserPage);
    configuration.open(AdminConfigGroup.IMAGE_UPLOADS);
    String imageLimit = uiTexts.getAdminConfigMessageImageLimit();
    String avatarLimit = uiTexts.getAdminConfigAvatarImageLimit();
    String oldImageLimit = configuration.value(imageLimit);
    String oldAvatarLimit = configuration.value(avatarLimit);
    configuration.enter(imageLimit, "1");
    configuration.enter(avatarLimit, "2");
    configuration.save();
    try {
      FilePayload largerImage = sizeableImage();
      AccountPage account = new AccountPage(browserPage);
      account.open();
      account.section("account-avatar-edit");
      browserPage.locator("#account-avatar-custom-tab").click();
      browserPage
          .waitForFileChooser(() -> browserPage.locator("#account-avatar-choose").click())
          .setFiles(largerImage);
      assertThat(browserPage.locator("account-avatar-editor"))
          .hasAttribute("data-local-image", "true");
      browserPage.locator("#account-avatar-cancel").click();

      NotificationComposePage compose = new NotificationComposePage(browserPage);
      compose.open();
      compose.select(recipient);
      String subject = "Image only " + UUID.randomUUID();
      compose.title().fill(subject);
      Locator field = compose.root().locator("#admin-notifications-body");
      Locator body = RichEditorInput.body(field);
      Locator attachments = compose.root().locator(".cosmos-message-attachments");
      attachments.locator(".cosmos-message-attachments-summary").click();
      browserPage
          .waitForFileChooser(() -> RichEditorInput.toolbar(field, "cosmosattachimage").click())
          .setFiles(largerImage);
      compose.notice(uiTexts.getBaseFailedTitle(), uiTexts.getMessageImageUploadSizeError(1));

      body.click();
      RichEditorInput.dropFiles(
          body, List.of(attachmentImage(0x0066ff), attachmentImage(0xdd2288)));
      assertThat(body.locator("img")).hasCount(2);
      String imagePath = body.locator("img").first().getAttribute("src");
      Locator list = RichEditorInput.openSavedAttachments(attachments);
      attachmentMenuAction(attachmentRow(list, "capture (1).png"), uiTexts.getMessageImageDelete())
          .click();
      browserPage.locator("#message-image-delete-dialog-submit").click();
      assertThat(body.locator("img")).hasCount(1);
      assertThat(body.locator("img")).hasAttribute("src", imagePath);

      compose.review().click();
      Locator preview = browserPage.locator(".cosmos-notification-compose-preview-content");
      assertThat(displayedImage(preview)).hasAttribute("src", imagePath);
      assertImageLoaded(browserPage, displayedImage(preview));
      compose.send().click();
      compose.notice(uiTexts.getNotificationsSent());
      Locator archive =
          browserPage
              .locator(".cosmos-notification-sent-row")
              .filter(new Locator.FilterOptions().setHasText(subject));
      archive.locator(".cosmos-notification-sent-toggle").click();
      assertThat(displayedImage(archive)).hasAttribute("src", imagePath);
      assertImageLoaded(browserPage, displayedImage(archive));
      verifyImageAsRecipientAndUnrelatedUser(subject, imagePath, recipient, unrelated);
    } finally {
      browserPage.navigate(path(ADMIN_ROUTE));
      configuration.open(AdminConfigGroup.IMAGE_UPLOADS);
      configuration.enter(imageLimit, oldImageLimit);
      configuration.enter(avatarLimit, oldAvatarLimit);
      configuration.save();
    }
  }

  private static FilePayload sizeableImage() throws IOException {
    BufferedImage image = new BufferedImage(768, 768, BufferedImage.TYPE_INT_RGB);
    Random colors = new Random(287L);
    for (int y = 0; y < image.getHeight(); y++) {
      for (int x = 0; x < image.getWidth(); x++) {
        image.setRGB(x, y, colors.nextInt());
      }
    }
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    ImageIO.write(image, "png", bytes);
    assertTrue(bytes.size() > 1_000_000 && bytes.size() < 2_000_000);
    return new FilePayload("larger.png", "image/png", bytes.toByteArray());
  }

  private static Locator displayedImage(Locator message) {
    return message.locator(".cosmos-formatted-text img[src^='/editor-bilder/']");
  }

  private static void assertImageLoaded(Page page, Locator image) {
    image.scrollIntoViewIfNeeded();
    page.waitForCondition(
        () -> Boolean.TRUE.equals(image.evaluate("img => img.complete && img.naturalWidth > 0")));
    assertThat(image).isVisible();
  }

  private void verifyImageAsRecipientAndUnrelatedUser(
      String subject, String imagePath, String recipient, String unrelated) {
    try (BrowserActor receiver = new BrowserActor(testBrowser)) {
      Page page = receiver.browserPage;
      receiver.login(recipient, BrowserTestAccounts.USER_PASSWORD);
      NotificationInboxPage inbox = new NotificationInboxPage(page);
      inbox.open();
      Locator inboxRow = inbox.row(inbox.inbox(), subject);
      String attachmentCount = uiTexts.getNotificationsAttachmentCount(1, "1");
      assertThat(inboxRow.locator(".cosmos-notification-inline-attachment")).isVisible();
      assertThat(inboxRow.locator(".cosmos-notification-inbox-message img")).hasCount(0);
      assertThat(inboxRow.locator(".cosmos-notification-attachment-count"))
          .hasAttribute("aria-label", attachmentCount);
      page.setViewportSize(320, 850);
      inbox.openPreview();
      Locator previewRow = inbox.row(inbox.preview(), subject);
      assertThat(previewRow.locator(".cosmos-notification-inline-attachment")).isVisible();
      assertThat(previewRow.locator(".cosmos-notification-attachment-count"))
          .hasAttribute("aria-label", attachmentCount);
      assertMetadataSeparatorsStayWithValues(previewRow);
      page.keyboard().press("Escape");
      page.setViewportSize(1280, 900);
      Locator entry = inboxRow.locator(".cosmos-notification-row-open");
      entry.click();
      assertThat(inbox.dialog().locator(".cosmos-notification-attachment-count"))
          .hasAttribute("aria-label", attachmentCount);
      Locator image = displayedImage(inbox.dialog());
      assertThat(image).hasAttribute("role", "button");
      assertThat(image).hasAttribute("src", imagePath);
      assertImageLoaded(page, image);
      image.click();
      Locator largeImage = page.locator("vaadin-dialog.cosmos-message-image-dialog[opened]");
      assertThat(largeImage.locator("img")).hasAttribute("src", imagePath);
      assertImageLoaded(page, largeImage.locator("img"));
      largeImage
          .getByRole(
              AriaRole.BUTTON,
              new Locator.GetByRoleOptions()
                  .setName(uiTexts.getNotificationsClose())
                  .setExact(true))
          .last()
          .click();
      inbox
          .dialog()
          .getByRole(
              AriaRole.BUTTON,
              new Locator.GetByRoleOptions()
                  .setName(uiTexts.getNotificationsClose())
                  .setExact(true))
          .last()
          .click();
      page.route("**" + imagePath, Route::abort);
      try {
        entry.click();
        assertThat(inbox.dialog().locator(".cosmos-message-image-unavailable").first())
            .containsText(uiTexts.getMessageImageUnavailable());
      } finally {
        page.unroute("**" + imagePath);
      }
    }
    try (BrowserActor foreign = new BrowserActor(testBrowser)) {
      foreign.login(unrelated, BrowserTestAccounts.USER_PASSWORD);
      assertEquals(404, RichEditorInput.attachmentStatus(foreign.browserPage, imagePath));
    }
  }

  private static void assertMetadataSeparatorsStayWithValues(Locator previewRow) {
    Locator separators = previewRow.locator(".cosmos-notification-meta-separator");
    assertThat(separators).hasCount(3);
    assertEquals(
        Boolean.TRUE,
        separators.evaluateAll(
            """
            separators => separators.every(separator => {
              const value = separator.nextElementSibling;
              if (!value) return false;
              const dot = separator.getBoundingClientRect();
              const field = value.getBoundingClientRect();
              return Math.abs((dot.top + dot.bottom - field.top - field.bottom) / 2) <= 1;
            })
            """),
        "Auf schmalen Bildschirmen muss der Trennpunkt beim zugehörigen Wert bleiben");
  }

  @Test
  @Tag("editor-regression")
  @DisplayName("EDITOR-07: Vorschau und Anhänge behalten beim Sprachwechsel die Sprache ihres Tabs")
  void draftPreviewRetainsItsTabLanguage() {
    admin();
    UiTexts other = new UiTexts(uiTexts.language().equals("de") ? "en" : "de");
    try (Page draftTab = browserContext.newPage()) {
      NotificationComposePage compose = new NotificationComposePage(draftTab);
      compose.open();
      compose.select(BrowserTestAccounts.SUPERADMIN_EMAIL);
      compose.title().fill("Separate tab");
      compose.body().fill("Draft opened before the language change");
      Locator editor = compose.root().locator("#admin-notifications-body");
      draftTab
          .waitForFileChooser(() -> RichEditorInput.toolbar(editor, "cosmosattachimage").click())
          .setFiles(new FilePayload("note.txt", "text/plain", new byte[] {'A'}));
      assertThat(attachmentRow(RichEditorInput.openSavedAttachments(compose.root()), "note.txt"))
          .isVisible();

      new UserMenu(browserPage).selectLanguage(other.language());
      assertThat(browserPage.locator("html")).hasAttribute("lang", other.language());
      try (Page newTab = browserContext.newPage()) {
        NotificationComposePage newCompose = new NotificationComposePage(newTab);
        newCompose.open();
        assertThat(newTab.locator("html")).hasAttribute("lang", other.language());
        assertThat(newCompose.review()).hasText(other.getNotificationsPreview());
      }

      compose.review().click();
      assertThat(draftTab.locator("html")).hasAttribute("lang", uiTexts.language());
      assertThat(compose.previewHeading()).hasText(uiTexts.getNotificationsPreviewTitle());
      assertThat(compose.status()).hasText(uiTexts.getNotificationsPreviewUpdated());
      Locator preview = draftTab.locator(".cosmos-notification-compose-preview-content");
      assertThat(preview.locator(".cosmos-notification-attachment-count"))
          .hasAttribute("aria-label", uiTexts.getNotificationsAttachmentCount(1, "1"));
      assertThat(preview.locator(".cosmos-message-attachments-summary"))
          .hasText(uiTexts.getMessageImageAttachments());
    } finally {
      new UserMenu(browserPage).selectTestLanguage();
    }
  }

  private static Locator attachmentRow(Locator attachmentList, String filename) {
    return attachmentList
        .locator(".cosmos-message-attachment-row:visible")
        .filter(
            new Locator.FilterOptions()
                .setHas(
                    attachmentList
                        .page()
                        .getByText(filename, new Page.GetByTextOptions().setExact(true))));
  }

  private Locator attachmentMenuAction(Locator row, String actionLabel) {
    row.getByRole(
            AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName(uiTexts.getNotificationsMoreActions() + " · "))
        .click();
    return row.page()
        .locator(".cosmos-message-attachment-menu:visible")
        .getByRole(
            AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(actionLabel).setExact(true));
  }

  private void assertMessageContent(Locator message, String value) {
    assertThat(message.locator("h2.cosmos-rich-align-center strong, h2[style*='center'] strong"))
        .hasText("Editor heading");
    assertThat(message.locator("thead th")).hasText(new String[] {"Key", "Result"});
    assertThat(message.locator("tbody td")).hasText(new String[] {"Test", value});
    Locator link = message.locator("a[href='https://example.test/docs']");
    assertThat(link).hasText("Reference");
    assertThat(link).hasAttribute("title", "Editor docs");
    assertThat(message.locator("pre.language-java"))
        .containsText("int count = 3;\n```\n  use(count);");
  }

  @Test
  @Tag("editor-regression")
  @DisplayName("EDITOR-03: Ziehhöhe, Panelgrenzen, Feldhilfe und Löschen in beiden Editoransichten")
  void modesShareHeightFullscreenBoundsAndClearAction() {
    browserPage.setViewportSize(1520, 900);
    admin();
    NotificationComposePage compose = new NotificationComposePage(browserPage);
    compose.open();
    String recipient = BrowserTestAccounts.SUPERADMIN_EMAIL;
    compose.select(recipient);
    compose.title().fill("Resize fixture");
    Locator field = compose.root().locator("#admin-notifications-body");
    Locator body = RichEditorInput.body(field);
    Locator surface = field.locator(".cosmos-rich-editor-control");
    Locator clear = field.locator(".cosmos-rich-editor-clear");
    Locator resize = field.locator(".tox-statusbar__resize-handle");
    Locator fullscreen = RichEditorInput.toolbar(field, "cosmosfullscreen");
    Locator markdown = RichEditorInput.markdown(field);
    assertThat(clear).isHidden();

    RichEditorInput.selectMode(field, true);
    markdown.fill(
        "| Minimum | Second | Third |\n| --- | --- | --- |\n| " + "wide".repeat(60) + " | B | C |");
    RichEditorInput.selectMode(field, false);
    assertThat(body.locator("table tbody td")).hasCount(3);
    double initialHeight = surface.boundingBox().height;
    dragEditorGrip(resize, 110);
    browserPage.waitForCondition(() -> surface.boundingBox().height > initialHeight + 80);
    double normalHeight = surface.boundingBox().height;
    ClearInsets initialClear = assertClearInWritingArea(field, clear);

    fullscreen.click();
    assertFullscreenPanel(surface);
    assertThat(resize).isHidden();
    assertClearNearSameCorner(initialClear, assertClearInWritingArea(field, clear));
    verifyFullscreenMarkdownAndHelp(field, surface, clear, markdown, initialClear);
    markdown.press("Escape");
    assertThat(surface).not().hasAttribute("data-editor-fullscreen", "");
    assertEquals(normalHeight, surface.boundingBox().height, 2);
    assertThat(resize).isVisible();
    assertClearNearSameCorner(initialClear, assertClearInWritingArea(field, clear));
    clear.click();
    assertThat(field.locator("cosmos-markdown-source")).hasJSProperty("value", "");
    assertThat(clear).isHidden();

    RichEditorInput.selectMode(field, false);
    assertEquals(normalHeight, surface.boundingBox().height, 2);
    assertThat(body).hasText("");
    dragEditorGrip(resize, -320);
    browserPage.waitForCondition(() -> surface.boundingBox().height < normalHeight - 50);
    assertTrue(surface.boundingBox().height >= initialHeight - 2);
    body.fill("Clear formatted text");
    clear.click();
    assertThat(body).hasText("");
    assertThat(clear).isHidden();
    assertThat(compose.root().locator(".cosmos-notification-compose-counter").nth(1))
        .hasText("0 / 4000");
    assertThat(compose.title()).hasValue("Resize fixture");
    compose.assertSelectedRecipients(1);

    verifyResizeAndClearOnPhone(field, surface, clear, resize, markdown);
  }

  private void verifyResizeAndClearOnPhone(
      Locator field, Locator surface, Locator clear, Locator resize, Locator markdown) {
    browserPage.setViewportSize(390, 844);
    RichEditorInput.selectMode(field, true);
    assertThat(markdown).isFocused();
    markdown.fill("Small screen draft");
    double phoneHeight = surface.boundingBox().height;
    dragEditorGrip(resize, 90);
    browserPage.waitForCondition(() -> surface.boundingBox().height > phoneHeight + 60);
    assertClearInWritingArea(field, clear);
    clear.click();
    assertThat(markdown).isFocused();
    assertThat(field.locator("cosmos-markdown-source")).hasJSProperty("value", "");
    assertThat(clear).isHidden();
  }

  private void verifyFullscreenMarkdownAndHelp(
      Locator field, Locator surface, Locator clear, Locator markdown, ClearInsets initialClear) {
    RichEditorInput.toolbar(field, "cosmosformathelp").click();
    Locator fieldHelp = browserPage.locator("vaadin-dialog.cosmos-editor-field-help[opened]");
    assertThat(fieldHelp.locator(".admin-help-field-title")).isInViewport();
    fieldHelp.locator("vaadin-button").last().click();
    assertThat(fieldHelp).isHidden();

    RichEditorInput.selectMode(field, true);
    assertFullscreenPanel(surface);
    assertThat(markdown).containsText(Pattern.compile("\\|\\s*B\\s*\\|\\s*C\\s*\\|"));
    assertClearNearSameCorner(initialClear, assertClearInWritingArea(field, clear));
    markdown.press("Alt+0");
    assertThat(fieldHelp.locator(".cosmos-editor-help-keyboard")).isInViewport();
    fieldHelp.locator("vaadin-button").last().click();
  }

  private void dragEditorGrip(Locator grip, int verticalDistance) {
    grip.evaluate("handle => handle.scrollIntoView({block: 'center', inline: 'nearest'})");
    BoundingBox bounds = grip.boundingBox();
    double x = bounds.x + bounds.width / 2;
    double y = bounds.y + bounds.height / 2;
    browserPage.mouse().move(x, y);
    browserPage.mouse().down();
    browserPage.mouse().move(x, y + verticalDistance, new Mouse.MoveOptions().setSteps(10));
    browserPage.mouse().up();
  }

  private void assertFullscreenPanel(Locator surface) {
    assertThat(surface).hasAttribute("data-editor-fullscreen", "");
    Locator panel = browserPage.locator("[data-editor-fullscreen-panel]");
    BoundingBox panelBounds = panel.boundingBox();
    BoundingBox editorBounds = surface.boundingBox();
    Number scrollbarWidth =
        (Number)
            surface.evaluate(
                """
                editor => {
                  const workspace = editor.closest('[data-editor-fullscreen-workspace]');
                  return workspace ? workspace.offsetWidth - workspace.clientWidth : 0;
                }
                """);
    assertEquals(panelBounds.x, editorBounds.x, 2);
    assertEquals(
        panelBounds.x + panelBounds.width - scrollbarWidth.doubleValue(),
        editorBounds.x + editorBounds.width,
        2);
    BoundingBox header = browserPage.locator(".cosmos-frame-header:visible").first().boundingBox();
    assertTrue(editorBounds.y >= header.y + header.height - 2);
    assertThat(surface.locator("[data-mce-name='cosmosfullscreen']")).isInViewport();
    assertThat(surface.locator(".cosmos-rich-editor-mode")).isInViewport();
  }

  private static ClearInsets assertClearInWritingArea(Locator field, Locator clear) {
    assertThat(clear).isInViewport();
    BoundingBox input = field.locator(".tox-edit-area").boundingBox();
    BoundingBox action = clear.boundingBox();
    double rightInset = input.x + input.width - action.x - action.width;
    double topInset = action.y - input.y;
    assertTrue(rightInset >= -1 && rightInset <= 35, "Lösch-X rechts in der Eingabe");
    assertTrue(topInset >= -1 && topInset <= 35, "Lösch-X oben in der Eingabe");
    return new ClearInsets(rightInset, topInset);
  }

  private static void assertClearNearSameCorner(ClearInsets expected, ClearInsets actual) {
    assertEquals(expected.right(), actual.right(), 2);
    assertEquals(expected.top(), actual.top(), 2);
  }

  private record ClearInsets(double right, double top) {}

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
    return recipientPopover.locator(".cosmos-recipient-row:visible");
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
