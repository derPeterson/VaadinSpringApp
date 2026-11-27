package de.derpeterson.app.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.derpeterson.app.model.enums.ConfigEntry;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class UploadLimitsTest {
  @ParameterizedTest
  @CsvSource({
    "1,1048576",
    "12,12582912",
    "20,20971520",
    "21,22020096",
    "100,104857600",
    "0,5242880",
    "101,5242880",
    "abc,5242880",
    "'',5242880"
  })
  void configuredLimitsUseWindowsMegabytesWithinTheAvailableRange(
      String setting, int expectedBytes) {
    assertEquals(expectedBytes, UploadLimits.bytes(setting, ConfigEntry.MESSAGE_IMAGE_UPLOAD_MIB));
    assertEquals(expectedBytes, UploadLimits.bytes(setting, ConfigEntry.AVATAR_IMAGE_UPLOAD_MIB));
    assertEquals(expectedBytes, UploadLimits.bytes(setting, ConfigEntry.MESSAGE_FILE_UPLOAD_MB));
  }

  @ParameterizedTest
  @CsvSource({"1,1", "20,20", "0,3", "21,3", "'',3"})
  void attachmentCountUsesTheConfiguredRangeAndDefault(String setting, int expectedCount) {
    assertEquals(expectedCount, UploadLimits.attachmentCount(setting));
  }

  @ParameterizedTest
  @CsvSource({"1,1", "10,10", "0,3", "11,3", "1000,3", "'',3"})
  void draftBudgetFactorUsesTheConfiguredRangeAndDefault(String setting, int expectedCount) {
    assertEquals(expectedCount, UploadLimits.draftBudgetFactor(setting));
  }
}
