package de.derpeterson.app.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class EntityLogSummaryTest {
  @Test
  void accountAndRoleSummariesOmitCredentialsAndBidirectionalRelationships() {
    UserEntity account = new UserEntity();
    account.setId(7L);
    account.setEmail("fixture-user@example.test");
    account.setPassword("fixture-password-digest");

    RoleEntity role = new RoleEntity();
    role.setId(2L);
    account.setRoleEntities(List.of(role));
    role.setUserEntities(List.of(account));

    assertThat(account.toString()).isEqualTo("UserEntity(id=7)");
    assertThat(role.toString()).isEqualTo("RoleEntity(id=2)");
  }

  @Test
  void verificationAndResetSummariesOmitTokenValues() {
    VerificationTokenEntity verification = new VerificationTokenEntity();
    verification.setId(3L);
    verification.setToken("fixture-verification-token");
    PasswordResetTokenEntity reset = new PasswordResetTokenEntity();
    reset.setId(4L);
    reset.setToken("fixture-password-reset-token");
    EmailChangeTokenEntity emailChange = new EmailChangeTokenEntity();
    emailChange.setId(5L);
    emailChange.setDigest("fixture-email-change-digest");
    emailChange.setCredentialDigest("fixture-credential-digest");
    emailChange.setNewEmail("fixture-new-email@example.test");

    assertThat(verification.toString()).isEqualTo("VerificationTokenEntity(id=3)");
    assertThat(reset.toString()).isEqualTo("PasswordResetTokenEntity(id=4)");
    assertThat(emailChange.toString()).isEqualTo("EmailChangeTokenEntity(id=5)");
  }

  @Test
  void mailAndConfigurationSummariesOmitTheirContents() {
    EmailQueueEntity queuedMail = new EmailQueueEntity();
    queuedMail.setId(6L);
    queuedMail.setSubject("fixture-subject");
    queuedMail.setBody("fixture-mail-content");
    ConfigEntity configuration = new ConfigEntity();
    configuration.setId(8L);
    configuration.setKey("fixture-key");
    configuration.setValue("fixture-value");

    assertThat(queuedMail.toString()).isEqualTo("EmailQueueEntity(id=6)");
    assertThat(configuration.toString()).isEqualTo("ConfigEntity(id=8)");
  }
}
