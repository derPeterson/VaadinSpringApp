package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import de.derpeterson.app.config.AdminConfigGroup;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.i18n.UiTexts;
import de.derpeterson.browsertests.mail.MailpitInbox;
import de.derpeterson.browsertests.mail.MailpitInbox.CapturedMail;
import de.derpeterson.browsertests.pages.AdminConfigurationPage;
import de.derpeterson.browsertests.pages.AdminMailPage;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.UiActions;
import de.derpeterson.browsertests.pages.UserMenu;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
@Feature("Admin-Testmail")
public class AdminMailBrowserTest extends BrowserFixture {
  @Tag("fast")
  @Test
  @DisplayName("MAIL-01: Eingabefehler korrigieren und echte Unicode-Testmail in Mailpit empfangen")
  @Description(
      """
      1. Als Admin Mailtest öffnen; ungültigen Empfänger und anschließend leeren Betreff/Text einzeln absenden.
      2. Lokalisierte Hinweise und markierte Felder prüfen; über deren echte Eingabe korrigieren.
      3. Unicode-Betreff und zwei Zeilen eingeben. Enter im Text ergänzt einen Umbruch und löst keinen Versand aus.
      4. Bewusst mit Enter im Betreff versenden. Die tatsächlich empfangene Mail samt Zeilenumbruch prüfen.
      **Erwartet:** Unicode bleibt erhalten, genau eine eigene Mail; regulärer SMTP-Zeilenabschluss berücksichtigt.
      """)
  void validationThenActualUnicodeMail() {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    AdminConfigurationPage adminConfigurationPage = new AdminConfigurationPage(browserPage);
    adminConfigurationPage.open(AdminConfigGroup.EMAIL_SENDER);
    String sender = adminConfigurationPage.value(uiTexts.getAdminConfigEntryEmailFrom());
    AdminMailPage mail = new AdminMailPage(browserPage);
    mail.open();
    String email = "mail-" + UUID.randomUUID() + "@example.test";
    Locator mailForm = browserPage.locator(".cosmos-mail-card");
    Locator recipientInput = mail.input(uiTexts.getAdminMailRecipient());
    Locator subjectInput = mail.input(uiTexts.getAdminMailSubject());
    Locator bodyInput = mail.input(uiTexts.getAdminMailBody());
    for (Locator input : List.of(recipientInput, subjectInput, bodyInput)) {
      input.clear();
      input.press("Tab");
    }
    assertThat(mailForm.locator("[invalid]")).hasCount(0);
    mail.send();
    mail.notice(uiTexts.getAdminMailValidationRecipient());
    assertThat(mailForm.locator("vaadin-email-field[invalid]")).hasCount(1);
    assertThat(mailForm.locator("vaadin-text-field[invalid]")).hasCount(1);
    assertThat(mailForm.locator("vaadin-text-area[invalid]")).hasCount(1);
    assertThat(mailForm.locator("[part=error-message]:visible")).hasCount(0);

    mail.input(uiTexts.getAdminMailRecipient()).fill("invalid");
    mail.send();
    mail.notice(uiTexts.getAdminMailValidationRecipient());

    assertThat(browserPage.locator("vaadin-email-field[invalid]")).hasCount(1);
    mail.input(uiTexts.getAdminMailRecipient()).fill(email);
    assertThat(mailForm.locator("vaadin-email-field[invalid]")).hasCount(0);
    assertThat(mailForm.locator("vaadin-text-field[invalid]")).hasCount(1);
    assertThat(mailForm.locator("vaadin-text-area[invalid]")).hasCount(1);
    mail.input(uiTexts.getAdminMailSubject()).fill("");
    mail.send();
    mail.notice(uiTexts.getAdminMailValidationSubject());

    assertThat(browserPage.locator("vaadin-text-field[invalid]")).hasCount(1);
    String subject = "Browser SMTP ÄÖÜ ß 中文 " + UUID.randomUUID();
    mail.input(uiTexts.getAdminMailSubject()).fill(subject);
    mail.input(uiTexts.getAdminMailBody()).fill("");
    mail.send();
    mail.notice(uiTexts.getAdminMailValidationBody());

    assertThat(browserPage.locator("vaadin-text-area[invalid]")).hasCount(1);
    String firstLine = "Unicode ÄÖÜ ß 中文";
    String secondLine = "Zweite Zeile ÄÖÜ";
    UiActions.completeValueChange(
        browserPage,
        () -> {
          bodyInput.fill(firstLine);
          bodyInput.press("End");
          bodyInput.press("Enter");
          bodyInput.pressSequentially(secondLine);
          bodyInput.press("Tab");
        });

    String body = firstLine + "\n" + secondLine;
    assertThat(bodyInput).hasValue(body);
    assertThat(browserPage.locator("vaadin-notification-card:not([closing])")).hasCount(0);
    mail.input(uiTexts.getAdminMailSubject()).focus();
    mail.sendFromSubject();
    mail.notice(uiTexts.getAdminMailSuccess());

    assertThat(
            browserPage.locator(
                "vaadin-email-field[invalid],vaadin-text-field[invalid],vaadin-text-area[invalid]"))
        .hasCount(0);
    MailpitInbox inbox = new MailpitInbox(browserContext);
    CapturedMail captured = inbox.awaitAdminMail(email, subject);
    inbox.assertPlainContent(captured, body);
    inbox.assertSender(captured, sender);
  }

  @Test
  @DisplayName("MAIL-02: Seitliche Feldhilfen und Sprachwechsel erhalten die ungesendete Nachricht")
  @Description(
      """
      1. Mail Test öffnen und einen eigenen Empfänger, Betreff und Text eingeben, ohne zu senden.
      2. Am Smartphone die Feldhilfen per Tastatur öffnen und über die Schließen-Schaltfläche schließen.
      3. Sprache wechseln und die Feldhilfe erneut öffnen. Die Übersetzung und alle Eingaben prüfen.
      4. Sprache wiederherstellen und die weiterhin ungesendete Eingabe prüfen.
      **Erwartet:** Feldhilfen und Sprachwechsel verändern keine Nachrichteneingaben und lösen keinen Versand aus.
      """)
  void fieldInfosAndLanguagePreserveUnsentMessage() {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    AdminMailPage mail = new AdminMailPage(browserPage);
    mail.open();
    browserPage.setViewportSize(390, 900);
    String email = "info-" + UUID.randomUUID() + "@example.test",
        subject = "Unsent subject",
        body = "Unsent message ÄÖÜ";
    mail.input(uiTexts.getAdminMailRecipient()).fill(email);
    mail.input(uiTexts.getAdminMailSubject()).fill(subject);
    mail.input(uiTexts.getAdminMailBody()).fill(body);
    mail.input(uiTexts.getAdminMailBody()).press("Tab");
    String[][] infos = {
      {
        uiTexts.getAdminMailRecipient(),
        uiTexts.getAdminMailRecipientHint(),
        uiTexts.getAdminMailValidationRecipient()
      },
      {
        uiTexts.getAdminMailSubject(),
        uiTexts.getAdminMailSubjectHint(),
        uiTexts.getAdminMailValidationSubject()
      },
      {
        uiTexts.getAdminMailBody(),
        uiTexts.getAdminMailBodyHint(),
        uiTexts.getAdminMailValidationBody()
      }
    };
    for (String[] info : infos) {
      Locator help = openFieldHelp(info[0]);
      assertHelpContentAndClose(help, info[1], info[2]);
    }
    UiTexts other =
        new de.derpeterson.browsertests.i18n.UiTexts(uiTexts.language().equals("de") ? "en" : "de");
    try {
      new UserMenu(browserPage).selectLanguage(other.language());
      Locator localizedBody = mail.input(other.getAdminMailBody());

      assertThat(mail.input(other.getAdminMailRecipient())).hasValue(email);
      assertThat(mail.input(other.getAdminMailSubject())).hasValue(subject);
      assertThat(localizedBody).hasValue(body);
      // Der Sprachwechsel gibt den Fokus an den Menübutton mit eigenem Tooltip zurück.
      localizedBody.focus();
      Locator help = openFieldHelp(other.getAdminMailBody());

      assertThat(help.locator(".admin-help-description")).hasText(other.getAdminMailBodyHint());
      assertThat(help.locator(".admin-help-rules li")).hasText(other.getAdminMailValidationBody());
      browserPage.keyboard().press("Escape");

      assertThat(help).hasCount(0);
    } finally {
      new UserMenu(browserPage).selectTestLanguage();
    }
    assertThat(mail.input(uiTexts.getAdminMailRecipient())).hasValue(email);
    assertThat(mail.input(uiTexts.getAdminMailSubject())).hasValue(subject);
    assertThat(mail.input(uiTexts.getAdminMailBody())).hasValue(body);
    assertThat(browserPage.locator("vaadin-notification-card:not([closing])")).hasCount(0);
  }

  private Locator fieldHelpButton(String fieldLabel) {
    return browserPage.getByRole(
        AriaRole.BUTTON, new Page.GetByRoleOptions().setName(fieldLabel).setExact(true));
  }

  private Locator openFieldHelp(String fieldLabel) {
    Locator button = fieldHelpButton(fieldLabel);
    button.focus();
    UiActions.complete(browserPage, () -> browserPage.keyboard().press("Enter"));
    return assertOpenFieldHelp(fieldLabel);
  }

  private Locator assertOpenFieldHelp(String fieldLabel) {
    Locator help = browserPage.locator("#admin-mail-field-help[opened]");

    assertThat(help.locator("vaadin-dialog-overlay > [part~=overlay]")).isVisible();
    assertThat(help.locator(".admin-help-field-title")).hasText(fieldLabel);
    return help;
  }

  private void assertHelpContentAndClose(Locator help, String hint, String rule) {
    assertThat(help.locator(".admin-help-description")).hasText(hint);
    assertThat(help.locator(".admin-help-rules h4")).hasText(uiTexts.getAdminConfigInputRules());
    assertThat(help.locator(".admin-help-rules li")).hasText(rule);
    Locator closeButton = help.locator(".cosmos-overlay-close");
    assertThat(closeButton).hasAttribute("aria-label", uiTexts.getNotificationsClose());
    closeButton.focus();
    assertThat(closeButton).isFocused();
    closeButton.press("Enter");
    assertThat(help).hasCount(0);
  }
}
