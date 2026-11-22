package de.derpeterson.app.helper.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.derpeterson.app.validation.UserInputRules;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class ValidationHelperTest {
  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"  ", "Hello", " USER+tag@example.test ", "not-an-address", " Abcdefg! "})
  void formRulesUseTheSharedTextEmailAndPasswordValidation(String input) {
    assertEquals(
        UserInputRules.isRequiredTextValid(input), ValidationHelper.isRequiredTextValid(input));
    assertEquals(UserInputRules.isEmailValid(input), ValidationHelper.isEmailValid(input));
    assertEquals(UserInputRules.isPasswordSecure(input), ValidationHelper.isPasswordSecure(input));
    assertEquals(
        UserInputRules.isPasswordSecure(input, true),
        ValidationHelper.isPasswordSecure(input, true));
    assertEquals(
        UserInputRules.isPasswordSecure(input, false),
        ValidationHelper.isPasswordSecure(input, false));
    assertEquals(UserInputRules.normalize(input), ValidationHelper.normalize(input));
  }

  @Test
  void formsUseTheSharedRuleForAnOptionalBirthDate() {
    LocalDate today = LocalDate.now();

    assertEquals(UserInputRules.isBirthDateValid(null), ValidationHelper.isBirthDateValid(null));
    assertEquals(UserInputRules.isBirthDateValid(today), ValidationHelper.isBirthDateValid(today));
    LocalDate yesterday = today.minusDays(1);
    assertEquals(
        UserInputRules.isBirthDateValid(yesterday), ValidationHelper.isBirthDateValid(yesterday));
  }
}
