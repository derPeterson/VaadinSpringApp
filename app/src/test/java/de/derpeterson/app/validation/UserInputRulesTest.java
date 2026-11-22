package de.derpeterson.app.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.data.validator.EmailValidator;
import java.time.Duration;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class UserInputRulesTest {
  @Test
  void passwordNeedsEightTrimmedCharactersAnUppercaseLetterAndASpecialCharacter() {
    assertTrue(UserInputRules.isPasswordSecure(" Password! "));
    assertTrue(UserInputRules.isPasswordSecure("Abcdefg!"));
    assertTrue(UserInputRules.isPasswordSecure("ABCDEF!G"));
    assertTrue(UserInputRules.isPasswordSecure("Abc defg"));
    assertFalse(UserInputRules.isPasswordSecure(" Abcdef! "));
    assertFalse(UserInputRules.isPasswordSecure("password!"));
    assertFalse(UserInputRules.isPasswordSecure("Password1"));
  }

  @Test
  void theCallerDecidesWhetherLeavingThePasswordBlankIsAllowed() {
    assertTrue(UserInputRules.isPasswordSecure(null, true));
    assertFalse(UserInputRules.isPasswordSecure(null, false));
    assertTrue(UserInputRules.isPasswordSecure("", true));
    assertFalse(UserInputRules.isPasswordSecure("", false));
    assertTrue(UserInputRules.isPasswordSecure("  ", true));
    assertFalse(UserInputRules.isPasswordSecure("  ", false));
    assertFalse(UserInputRules.isPasswordSecure("Abcdef!", true));
    assertTrue(UserInputRules.isPasswordSecure(" Abcdefg! ", true));
  }

  @Test
  void birthdayMayBeOmittedAndMustOtherwiseBeInThePast() {
    LocalDate today = LocalDate.now();

    assertTrue(UserInputRules.isBirthDateValid(today.minusDays(1)));
    assertFalse(UserInputRules.isBirthDateValid(today));
    assertFalse(UserInputRules.isBirthDateValid(today.plusDays(1)));
    assertTrue(UserInputRules.isBirthDateValid(null));
  }

  @Test
  void requiredTextMustContainANonWhitespaceCharacter() {
    assertTrue(UserInputRules.isRequiredTextValid("  Hello  "));
    assertTrue(UserInputRules.isRequiredTextValid("a"));
    assertFalse(UserInputRules.isRequiredTextValid(null));
    assertFalse(UserInputRules.isRequiredTextValid(""));
    assertFalse(UserInputRules.isRequiredTextValid("  "));
    assertFalse(UserInputRules.isRequiredTextValid("\t\n"));
  }

  @Test
  void normalizationTrimsLowercasesAndUsesAnEmptyStringForMissingValues() {
    assertEquals("", UserInputRules.normalize(null));
    assertEquals("", UserInputRules.normalize(""));
    assertEquals("", UserInputRules.normalize("  "));
    assertEquals("hello", UserInputRules.normalize("Hello"));
    assertEquals("hello world", UserInputRules.normalize("  Hello World  "));
    assertEquals("test@example.com", UserInputRules.normalize("TEST@EXAMPLE.COM"));
  }

  @Test
  void shortEmailAddressesKeepTheExistingFlowPolicy() {
    assertFalse(UserInputRules.isEmailValid(null));
    assertFalse(UserInputRules.isEmailValid(""));
    assertFalse(UserInputRules.isEmailValid("   "));
    assertFalse(UserInputRules.isEmailValid("missing.example.test"));
    String[] localParts = {
      "a", "A_1.+-", "a.b", ".a", "a.", ".a.", "a..b", "ümlaut", "a b", "a@b", "a!b", "a\tb", ""
    };
    String[] domains = {
      "example.test",
      "EXAMPLE.TEST",
      "-b-.co",
      "b.12",
      "b.c",
      "b..co",
      ".b.co",
      "b.co.",
      "b.co.test",
      "b.ümlaut",
      "b@c.test",
      "b c.test",
      "b.\nco",
      "b",
      ""
    };
    for (String localPart : localParts) {
      for (String domain : domains) {
        String email = localPart + "@" + domain;
        boolean expected = email.matches(EmailValidator.PATTERN);

        assertEquals(expected, UserInputRules.isEmailValid(email), () -> "Address: " + email);
        assertEquals(expected, UserInputRules.isEmailValid(" \t" + email + "\r\n"));
      }
    }
  }

  @ParameterizedTest
  @ValueSource(ints = {2048, 8192, 32768})
  void longDomainChainsAreValidatedWithoutStackOverflowOrExcessiveBacktracking(int segments) {
    String domain = "b.".repeat(segments);

    assertTimeout(
        Duration.ofSeconds(3),
        () -> {
          assertTrue(UserInputRules.isEmailValid("a@" + domain + "test"));
          assertFalse(UserInputRules.isEmailValid("a@" + domain + "t"));
          assertFalse(UserInputRules.isEmailValid("a@" + domain + ".test"));
          assertFalse(UserInputRules.isEmailValid("a@" + domain + "test x"));
          assertFalse(UserInputRules.isEmailValid("a@" + domain + "test@other.test"));
        });
  }

  @Test
  void longLocalPartsAndMissingSeparatorsKeepTheirPreviousMeaning() {
    String localPart = "a".repeat(100_000);

    assertTimeout(
        Duration.ofSeconds(3),
        () -> {
          assertTrue(UserInputRules.isEmailValid(localPart + "@example.test"));
          assertFalse(UserInputRules.isEmailValid(localPart));
          assertFalse(UserInputRules.isEmailValid(localPart + "!@example.test"));
          assertFalse(UserInputRules.isEmailValid("a@" + localPart));
        });
  }

  @Test
  void sharedPatternAlsoProtectsEmailFieldsAutomaticValidator() {
    EmailField field = new EmailField();
    field.setPattern(UserInputRules.EMAIL_REGEX);
    String domain = "b.".repeat(32_768);

    assertTimeout(
        Duration.ofSeconds(3),
        () -> {
          field.setValue("a@" + domain + "test");

          assertFalse(field.isInvalid());
          field.setValue("a@" + domain + "test x");

          assertTrue(field.isInvalid());
          field.setValue("a@" + domain + ".test");

          assertTrue(field.isInvalid());
        });
  }
}
