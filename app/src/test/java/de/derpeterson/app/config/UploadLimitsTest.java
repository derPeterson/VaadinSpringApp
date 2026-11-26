package de.derpeterson.app.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.derpeterson.app.model.enums.ConfigEntry;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class UploadLimitsTest {
  @ParameterizedTest
  @CsvSource({
    "1,1000000",
    "12,12000000",
    "20,20000000",
    "21,21000000",
    "100,100000000",
    "0,5000000",
    "101,5000000",
    "abc,5000000",
    "'',5000000"
  })
  void configuredLimitsUseDecimalMegabytesWithinTheAvailableRange(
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
  void openDraftCountUsesTheConfiguredRangeAndDefault(String setting, int expectedCount) {
    assertEquals(expectedCount, UploadLimits.openDraftCount(setting));
  }
}
