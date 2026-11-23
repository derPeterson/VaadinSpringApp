package de.derpeterson.browsertests.suites;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.microsoft.playwright.BrowserContext;
import de.derpeterson.app.config.AdminConfigGroup;
import de.derpeterson.browsertests.BrowserActor;
import de.derpeterson.browsertests.BrowserFixture;
import de.derpeterson.browsertests.BrowserTestAccounts;
import de.derpeterson.browsertests.BrowserTestRunner;
import de.derpeterson.browsertests.mail.MailpitInbox;
import de.derpeterson.browsertests.pages.AdminConfigurationPage;
import de.derpeterson.browsertests.pages.AdminMailPage;
import de.derpeterson.browsertests.pages.AdminUsersPage;
import de.derpeterson.browsertests.pages.LoginPage;
import de.derpeterson.browsertests.pages.RegistrationPage;
import de.derpeterson.browsertests.pages.UserMenu;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@Tag("browser")
@Tag(BrowserFixture.COMPACT_BROWSER_EVIDENCE)
@Feature("Isolierter Wiederanlauf und SMTP-Betrieb")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class RestartAndSmtpBrowserTest extends BrowserFixture {
  private static final Duration RETRY_DELAY = Duration.ofSeconds(20);
  private static final Duration RETRY_OBSERVATION = RETRY_DELAY.plusSeconds(6);
  private static final String CLOSED_MAILPIT_PORT = "1";

  @Order(1)
  @Test
  @Tag("configuration-follow-up")
  @DisplayName("OPS-01: SMTP-Wechsel ohne Neustart und gespeicherte Daten ohne Bootstrap")
  @Description(
      """
      1. Über UI eigenes Konto anlegen; Testmail erreicht das eigene Default-SMTP-Ziel A.
      2. SMTP-Ziel B und Dienstname speichern. Die nächste Mail erreicht B ohne Neustart.
      3. Nur eigene Anwendung mit gleicher Datenbank und ohne Bootstrap neu starten.
      4. Adminrolle, Kontoanmeldung und gespeicherte Werte bleiben erhalten; neue Mail erreicht B.
      5. Originalwerte speichern.
      **Erwartet:** Neue SMTP-Verbindungen greifen auf den gespeicherten Stand zu. Konten und Einstellungen bleiben nach einem Neustart erhalten.
      """)
  void persistedConfigurationAndAccountsSurviveRestartWithoutBootstrap() throws Exception {
    AdminConfigurationPage settings = admin();
    AdminUsersPage users = new AdminUsersPage(browserPage);
    users.open();
    String email = "restart-" + UUID.randomUUID() + "@example.test";
    users.createActiveUser(email, BrowserTestAccounts.USER_PASSWORD);
    settings.open(AdminConfigGroup.GENERAL);
    String nameLabel = uiTexts.getAdminConfigEntryServiceName();
    String originalName = settings.value(nameLabel);
    settings.open(AdminConfigGroup.SMTP);
    String hostLabel = uiTexts.getAdminConfigEntryMailHost();
    String originalHost = settings.value(hostLabel);
    try {
      sendAndAssertTarget(false);
      settings.open(AdminConfigGroup.SMTP);
      settings.enter(hostLabel, "mailpit-secondary");
      settings.save();
      sendAndAssertTarget(true);
      settings.open(AdminConfigGroup.GENERAL);
      settings.enter(nameLabel, "Restart proof");
      settings.save();
      BrowserTestRunner.restartTestApplication();
      browserPage.navigate(
          de.derpeterson.browsertests.BrowserRoutes.path(
              de.derpeterson.app.config.AppRouteConstants.ADMIN_ROUTE));
      new LoginPage(browserPage).assertAdminSignedIn(BrowserTestAccounts.ADMIN_EMAIL);
      settings.open(AdminConfigGroup.GENERAL);

      assertThat(settings.input(nameLabel)).hasValue("Restart proof");
      settings.open(AdminConfigGroup.SMTP);

      assertThat(settings.input(hostLabel)).hasValue("mailpit-secondary");
      sendAndAssertTarget(true);
      try (BrowserActor browserActor = new BrowserActor(testBrowser)) {
        browserActor.login(email, BrowserTestAccounts.USER_PASSWORD, false);
        new UserMenu(browserActor.browserPage).assertUserSignedInWithoutAdminAction(email);
      }
    } finally {
      settings.open(AdminConfigGroup.GENERAL);
      settings.enter(nameLabel, originalName);
      settings.save();
      settings.open(AdminConfigGroup.SMTP);
      settings.enter(hostLabel, originalHost);
      settings.save();
    }
  }

  @ParameterizedTest
  @Order(2)
  @ValueSource(booleans = {true, false})
  @DisplayName("OPS-02/03: Echter SMTP-Verbindungsfehler mit Wiederanlauf oder terminalem Ende")
  @Description(
      """
      1. Im eigenen Worker genau eine Wiederholung mit 20 Sekunden Abstand einstellen und einen geschlossenen Mailpit-Port auswählen.
      2. Konto über Registrierung anlegen; Verbindungsfehler und Queue-ID im eigenen Log nachweisen.
      3. Wiederanlaufvariante: regulären Mailpit-Port wiederherstellen, Versand abwarten und Aktivierungslink benutzen.
      4. Ausfallvariante: zweiten Versuch und terminalen Status nachweisen, dann Mailpit-Port wiederherstellen und die Anwendung neu starten.
      5. Einen weiteren vollen Retryzeitraum beobachten: eine Zustellung bzw. keine terminale Mail.
      **Erwartet:** Begrenzte echte Transportversuche, keine doppelte oder terminal erneuerte Zustellung.
      """)
  void realConnectionFailureRecoversOnceOrRemainsTerminal(boolean recover) throws Exception {
    AdminConfigurationPage settings = admin();
    settings.open(AdminConfigGroup.QUEUE);
    String retryLimitLabel = uiTexts.getAdminConfigEntryEmailQueueMaxRetry();
    String retryDelayLabel = uiTexts.getAdminConfigEntryEmailQueueRetryDelay();
    String originalRetryLimit = settings.value(retryLimitLabel);
    BigDecimal originalRetryDelay = settings.seconds(retryDelayLabel);
    settings.enter(retryLimitLabel, "1");
    settings.enterSeconds(retryDelayLabel, BigDecimal.valueOf(RETRY_DELAY.toSeconds()));
    settings.save();
    settings.open(AdminConfigGroup.SMTP);
    String portLabel = uiTexts.getAdminConfigEntryMailPort();
    String originalPort = settings.value(portLabel);
    String email = "smtp-outage-" + UUID.randomUUID() + "@example.test";
    // Gruppe 1 enthält ausschließlich die numerische Queue-ID der festen Retry-Logzeile.
    Pattern retry = Pattern.compile("Email retry scheduled: queueId=(\\d+), attempt=1 of 2");
    Set<String> earlierQueues = new HashSet<>();
    Matcher earlier = retry.matcher(BrowserTestRunner.testApplicationLogs());
    while (earlier.find()) {
      earlierQueues.add(earlier.group(1));
    }
    boolean restartAttempted = false;
    try {
      saveSmtpPort(settings, portLabel, CLOSED_MAILPIT_PORT);
      try (BrowserActor registeringActor = new BrowserActor(testBrowser)) {
        RegistrationPage registration = new RegistrationPage(registeringActor.browserPage);
        registration.open();
        registration.fillValid(email, BrowserTestAccounts.USER_PASSWORD);
        registration.submit();
        registration.assertSubmitted(email);
      }
      AtomicReference<String> queue = new AtomicReference<>();
      awaitCondition(
          () -> {
            Matcher match = retry.matcher(BrowserTestRunner.testApplicationLogs());
            while (match.find()) {
              if (!earlierQueues.contains(match.group(1))) {
                queue.set(match.group(1));
              }
            }
            return queue.get() != null;
          },
          30_000);
      String queueId = queue.get();
      if (!recover) {
        awaitCondition(
            () ->
                BrowserTestRunner.testApplicationLogs()
                    .contains("Email permanently failed: queueId=" + queueId + ", attempts=2"),
            90_000);
      }
      saveSmtpPort(settings, portLabel, originalPort);
      if (recover) {
        awaitCondition(() -> countMessages(email, false) == 1, 90_000);
        try (BrowserActor activatingActor = new BrowserActor(testBrowser)) {
          MailpitInbox inbox = new MailpitInbox(activatingActor.browserContext);
          try (com.microsoft.playwright.Page activation =
              inbox.openVerificationLink(inbox.awaitVerificationMail(email))) {
            assertTrue(activation.url().startsWith(System.getProperty("browser.tests.baseUrl")));
          }
        }
      } else {
        new UserMenu(browserPage).requestSignOut();
        restartAttempted = true;
        BrowserTestRunner.restartTestApplication();
      }
      // Ein eingestelltes Wiederholungsintervall plus ein vollständiger Queue-Takt.
      Instant retryPeriodEnds = Instant.now().plus(RETRY_OBSERVATION);
      browserContext.waitForCondition(
          () -> Instant.now().isAfter(retryPeriodEnds),
          new BrowserContext.WaitForConditionOptions()
              .setTimeout((double) RETRY_OBSERVATION.plusSeconds(9).toMillis()));

      assertEquals(recover ? 1 : 0, countMessages(email, false));
    } finally {
      if (restartAttempted) {
        settings = admin();
      }
      settings.open(AdminConfigGroup.SMTP);
      if (!originalPort.equals(settings.value(portLabel))) {
        saveSmtpPort(settings, portLabel, originalPort);
      }
      settings.open(AdminConfigGroup.QUEUE);
      settings.enter(retryLimitLabel, originalRetryLimit);
      settings.enterSeconds(retryDelayLabel, originalRetryDelay);
      settings.save();
    }
  }

  private void saveSmtpPort(AdminConfigurationPage settings, String label, String port) {
    settings.enter(label, port);
    settings.save();
    assertThat(settings.input(label)).hasValue(port);
  }

  private void sendAndAssertTarget(boolean secondary) throws Exception {
    String email = "smtp-target-" + UUID.randomUUID() + "@example.test";
    String subject = "SMTP target " + UUID.randomUUID();
    AdminMailPage mail = new AdminMailPage(browserPage);
    mail.open();
    mail.input(uiTexts.getAdminMailRecipient()).fill(email);
    mail.input(uiTexts.getAdminMailSubject()).fill(subject);
    mail.input(uiTexts.getAdminMailBody()).fill("Own SMTP target proof");
    mail.send();
    mail.notice(uiTexts.getAdminMailSuccess());
    awaitCondition(() -> countMessages(email, secondary) == 1, 15_000);

    assertEquals(0, countMessages(email, !secondary));
  }

  private int countMessages(String email, boolean secondary) throws Exception {
    int count = 0;
    for (JsonNode message : BrowserTestRunner.testMailpitMessages(secondary).path("messages")) {
      for (JsonNode recipient : message.path("To")) {
        if (email.equals(recipient.path("Address").asText())) {
          count++;
        }
      }
    }
    return count;
  }

  @FunctionalInterface
  private interface CheckedCondition {
    boolean ready() throws Exception;
  }

  private void awaitCondition(CheckedCondition condition, double timeout) {
    Instant[] nextCheck = {Instant.MIN};
    browserContext.waitForCondition(
        () -> {
          if (Instant.now().isBefore(nextCheck[0])) {
            return false;
          }
          nextCheck[0] = Instant.now().plusSeconds(1);
          try {
            return condition.ready();
          } catch (Exception error) {
            throw new IllegalStateException("Owned fixture check failed", error);
          }
        },
        new BrowserContext.WaitForConditionOptions().setTimeout(timeout));
  }

  private AdminConfigurationPage admin() {
    LoginPage login = new LoginPage(browserPage);
    login.open();
    login.signIn(BrowserTestAccounts.ADMIN_EMAIL, BrowserTestAccounts.ADMIN_PASSWORD);
    new UserMenu(browserPage).selectTestLanguage();
    login.assertAdminSignedIn(BrowserTestAccounts.ADMIN_EMAIL);
    return new AdminConfigurationPage(browserPage);
  }
}
