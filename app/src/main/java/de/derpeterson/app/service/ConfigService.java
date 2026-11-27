package de.derpeterson.app.service;

import de.derpeterson.app.config.AdminConfigGroup;
import de.derpeterson.app.config.ConfigurationCatalog;
import de.derpeterson.app.config.UploadLimits;
import de.derpeterson.app.events.MessageUploadLimitsChanged;
import de.derpeterson.app.events.SmtpSettingsChanged;
import de.derpeterson.app.model.ConfigEntity;
import de.derpeterson.app.model.enums.ConfigEntry;
import de.derpeterson.app.repository.ConfigRepository;
import de.derpeterson.app.security.AdminRolePolicy;
import java.time.Duration;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.env.Environment;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Missing values use the requested default. Without an explicit default, configured application
 * defaults take precedence over the enum default, including before database initialization. Stored
 * values win. Strings are preserved verbatim; typed getters reject malformed values rather than
 * silently falling back. Every method requires a non-null ConfigEntry.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ConfigService {
  private static final String CONFIG_ENTRY_PARAMETER_NAME = "configEntry";

  private final ConfigRepository configRepository;
  private final PlatformTransactionManager transactionManager;
  private final Environment springEnvironment;
  private final AdminRolePolicy adminRolePolicy;
  private final ApplicationEventPublisher eventPublisher;
  private final AtomicLong smtpRevision = new AtomicLong();

  /**
   * UI-Zugriff auf geschützte Konfiguration; interne Laufzeitleser benötigen keine Benutzerrolle.
   */
  public String getForAdministration(ConfigEntry configEntry) {
    requireAdministrativeAccess(configEntry);

    return getString(configEntry);
  }

  private void requireAdministrativeAccess(ConfigEntry configEntry) {
    if (ConfigurationCatalog.isSuperadminOnly(configEntry)) {
      adminRolePolicy.requireSuperadmin();
    }
  }

  public boolean canAdminister(ConfigEntry configEntry) {
    return !ConfigurationCatalog.isSuperadminOnly(configEntry)
        || adminRolePolicy.canManageSuperadmins();
  }

  /** Nur die einmalige Startanlage: existierende Werte werden niemals verändert. */
  public void initializeIfMissing(ConfigEntry configEntry, String initialConfigValue) {
    Objects.requireNonNull(configEntry, CONFIG_ENTRY_PARAMETER_NAME);
    Objects.requireNonNull(initialConfigValue, "initialConfigValue");

    TransactionTemplate initialConfigTransaction = new TransactionTemplate(transactionManager);
    initialConfigTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    initialConfigTransaction.executeWithoutResult(transactionStatus -> {
      if (!configRepository.existsByKey(configEntry.getKey())) {
        configRepository.saveAndFlush(
            new ConfigEntity(null, configEntry.getKey(), initialConfigValue));
      }
    });
  }

  public boolean exists(ConfigEntry configEntry) {
    return configRepository.existsByKey(configEntry.getKey());
  }

  public String getString(ConfigEntry configEntry) {
    return configRepository
        .findByKey(configEntry.getKey())
        .map(ConfigEntity::getValue)
        .filter(value -> isValidUploadConfigValue(configEntry, value))
        .orElseGet(() -> getDefaultValue(configEntry));
  }

  /** Liest zusammengehörige Einstellungen mit einer einzigen Datenbankabfrage. */
  public Map<ConfigEntry, String> snapshot(List<ConfigEntry> configEntries) {
    Map<String, String> storedValuesByConfigKey =
        configRepository
            .findByKeyIn(configEntries.stream().map(ConfigEntry::getKey).toList())
            .stream()
            .collect(Collectors.toMap(ConfigEntity::getKey, ConfigEntity::getValue));
    Map<ConfigEntry, String> configSnapshot = new EnumMap<>(ConfigEntry.class);
    for (ConfigEntry configEntry : configEntries) {
      String configValue = storedValuesByConfigKey.get(configEntry.getKey());
      configSnapshot.put(
          configEntry,
          configValue != null && isValidUploadConfigValue(configEntry, configValue)
              ? configValue
              : getDefaultValue(configEntry));
    }
    return configSnapshot;
  }

  /** SMTP darf neue Zugangsdaten und Transportoptionen nur als vollständigen Stand sehen. */
  public void saveSmtpSettings(Map<ConfigEntry, String> smtpConfigValues) {
    if (smtpConfigValues.keySet().stream()
        .anyMatch(
            configEntry -> ConfigurationCatalog.group(configEntry) != AdminConfigGroup.SMTP)) {
      throw new IllegalArgumentException("Only SMTP settings can be saved together");
    }
    TransactionTemplate configWriteTransaction = new TransactionTemplate(transactionManager);
    configWriteTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    boolean[] changed = {false};
    configWriteTransaction.executeWithoutResult(transactionStatus -> {
      for (Map.Entry<ConfigEntry, String> smtpSetting : smtpConfigValues.entrySet()) {
        String configKey = smtpSetting.getKey().getKey();
        String configValue = smtpSetting.getValue();
        ConfigEntity configEntity =
            configRepository
                .findByKey(configKey)
                .orElseGet(() -> new ConfigEntity(null, configKey, configValue));
        changed[0] |=
            configEntity.getId() == null || !Objects.equals(configEntity.getValue(), configValue);
        persistConfigEntity(configEntity, configValue);
      }
    });
    if (changed[0]) {
      publishSmtpSettingsChanged();
    }
  }

  private void publishSmtpSettingsChanged() {
    eventPublisher.publishEvent(new SmtpSettingsChanged(smtpRevision.incrementAndGet()));
  }

  /** Stand der gespeicherten SMTP-Konfiguration für kurzlebige Prüfergebnisse. */
  public long smtpRevision() {
    return smtpRevision.get();
  }

  /** Backend-Standard aus app.config.defaults.* mit gültigen Grenzen für Uploads. */
  public String getDefaultValue(ConfigEntry configEntry) {
    Objects.requireNonNull(configEntry, CONFIG_ENTRY_PARAMETER_NAME);
    String builtInDefault = configEntry.getDefaultValueString();
    String startupDefault =
        springEnvironment.getProperty(ConfigurationCatalog.property(configEntry), builtInDefault);
    return isValidUploadConfigValue(configEntry, startupDefault) ? startupDefault : builtInDefault;
  }

  public String getString(ConfigEntry configEntry, String defaultValue) {
    return configRepository
        .findByKey(configEntry.getKey())
        .map(ConfigEntity::getValue)
        .orElse(defaultValue);
  }

  public int getInteger(ConfigEntry configEntry) {
    return Integer.parseInt(getString(configEntry));
  }

  public int getInteger(ConfigEntry configEntry, int defaultValue) {
    return configRepository
        .findByKey(configEntry.getKey())
        .map(ConfigEntity::getValue)
        .map(Integer::parseInt)
        .orElse(defaultValue);
  }

  public boolean getBoolean(ConfigEntry configEntry) {
    return parseConfigBoolean(configEntry, getString(configEntry));
  }

  public boolean getBoolean(ConfigEntry configEntry, boolean defaultValue) {
    return configRepository
        .findByKey(configEntry.getKey())
        .map(ConfigEntity::getValue)
        .map(configValue -> parseConfigBoolean(configEntry, configValue))
        .orElse(defaultValue);
  }

  /** Accepts only true/false, case-insensitively, without trimming. */
  private boolean parseConfigBoolean(ConfigEntry configEntry, String configValue) {
    if ("true".equalsIgnoreCase(configValue)) {
      return true;
    }
    if ("false".equalsIgnoreCase(configValue)) {
      return false;
    }
    throw new IllegalArgumentException(
        "Invalid boolean for configuration key " + configEntry.getKey());
  }

  /**
   * Stores a non-null, otherwise unmodified value (empty strings are generally allowed). Account
   * retention settings require whole days and a current superadmin role. Each call commits
   * independently of an ambient transaction. On concurrent creation the unique key constraint
   * chooses the insert winner; the loser updates that row in a fresh transaction. The last
   * committed write wins.
   */
  public void set(ConfigEntry configEntry, String configValue) {
    Objects.requireNonNull(configEntry, CONFIG_ENTRY_PARAMETER_NAME);
    Objects.requireNonNull(configValue, "value");
    requireAdministrativeAccess(configEntry);
    validateCleanupConfigValue(configEntry, configValue);
    validateAccountRetentionConfigValue(configEntry, configValue);
    validateUploadConfigValue(configEntry, configValue);

    TransactionTemplate configWriteTransaction = new TransactionTemplate(transactionManager);
    configWriteTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    boolean[] insertingConfigEntry = {false};
    boolean[] configValueChanged = {false};
    try {
      configWriteTransaction.executeWithoutResult(transactionStatus -> {
        ConfigEntity configEntity =
            configRepository
                .findByKey(configEntry.getKey())
                .orElseGet(() -> {
                  insertingConfigEntry[0] = true;
                  return new ConfigEntity(null, configEntry.getKey(), configValue);
                });
        configValueChanged[0] =
            insertingConfigEntry[0] || !Objects.equals(configEntity.getValue(), configValue);
        persistConfigEntity(configEntity, configValue);
      });
    } catch (DataIntegrityViolationException concurrentInsertFailure) {
      if (!insertingConfigEntry[0]) {
        throw concurrentInsertFailure;
      }
      // The failed insert has rolled back before starting this retry.
      configWriteTransaction.executeWithoutResult(transactionStatus -> {
        ConfigEntity configEntity =
            configRepository
                .findByKey(configEntry.getKey())
                .orElseThrow(() -> concurrentInsertFailure);
        configValueChanged[0] =
            insertingConfigEntry[0] || !Objects.equals(configEntity.getValue(), configValue);
        persistConfigEntity(configEntity, configValue);
      });
    }
    if (configValueChanged[0]) {
      if (ConfigurationCatalog.group(configEntry) == AdminConfigGroup.SMTP) {
        publishSmtpSettingsChanged();
      }
      switch (configEntry) {
        case MESSAGE_IMAGE_UPLOAD_MIB,
            MESSAGE_FILE_UPLOAD_MB,
            MESSAGE_IMAGE_MAX_COUNT,
            MESSAGE_ATTACHMENT_DRAFT_BUDGET_FACTOR ->
            eventPublisher.publishEvent(MessageUploadLimitsChanged.INSTANCE);
        default -> {
          // Nur Upload-Grenzen mÃ¼ssen an geÃ¶ffnete Editoren gemeldet werden.
        }
      }
      if (configEntry == ConfigEntry.MAINTENANCE_MODE
          && ("true".equalsIgnoreCase(configValue) || "false".equalsIgnoreCase(configValue))) {
        log.info(
            "Maintenance configuration committed: enabled={}", Boolean.parseBoolean(configValue));
      } else {
        log.debug("Configuration entry committed: key={}", configEntry.name());
      }
    }
  }

  private static void validateUploadConfigValue(ConfigEntry configEntry, String configuredValue) {
    if (!isValidUploadConfigValue(configEntry, configuredValue)) {
      throw new IllegalArgumentException("Invalid upload configuration: " + configEntry.getKey());
    }
  }

  private static boolean isValidUploadConfigValue(ConfigEntry configEntry, String configuredValue) {
    return switch (configEntry) {
      case MESSAGE_IMAGE_UPLOAD_MIB, MESSAGE_FILE_UPLOAD_MB, AVATAR_IMAGE_UPLOAD_MIB ->
          UploadLimits.valid(configuredValue);
      case MESSAGE_IMAGE_MAX_COUNT -> UploadLimits.validCount(configuredValue);
      case MESSAGE_ATTACHMENT_DRAFT_BUDGET_FACTOR ->
          UploadLimits.validDraftBudgetFactor(configuredValue);
      default -> true;
    };
  }

  private void validateCleanupConfigValue(ConfigEntry configEntry, String configValue) {
    if (ConfigurationCatalog.isMailCleanupSetting(configEntry)
        || ConfigurationCatalog.isAttachmentCleanupSetting(configEntry)) {
      if (configEntry == ConfigEntry.EMAIL_QUEUE_CLEANUP_ENABLED
          || configEntry == ConfigEntry.ATTACHMENT_CLEANUP_ENABLED) {
        parseConfigBoolean(configEntry, configValue);
      } else if (configEntry == ConfigEntry.EMAIL_QUEUE_CLEANUP_HISTORY_DAYS
          || configEntry == ConfigEntry.ATTACHMENT_CLEANUP_HISTORY_DAYS) {
        if (Integer.parseInt(configValue) < 1) {
          throw new IllegalArgumentException("Cleanup history retention must be positive");
        }
      } else if (Duration.parse(configValue).compareTo(Duration.ofMinutes(1)) < 0) {
        throw new IllegalArgumentException("Cleanup durations must be at least one minute");
      } else if (ConfigurationCatalog.isAttachmentCleanupSetting(configEntry)
          && Duration.parse(configValue).compareTo(Duration.ofDays(365)) > 0) {
        throw new IllegalArgumentException("Attachment cleanup durations must not exceed 365 days");
      }
    }
  }

  private void validateAccountRetentionConfigValue(ConfigEntry configEntry, String configValue) {
    if (ConfigurationCatalog.group(configEntry) == AdminConfigGroup.ACCOUNT_MANAGEMENT) {
      int configuredDays = Integer.parseInt(configValue);
      int minimumDays = configEntry == ConfigEntry.SELF_DEACTIVATION_REMINDER_DAYS ? 0 : 1;
      if (configuredDays < minimumDays) {
        throw new IllegalArgumentException("Invalid account retention period");
      }
    }
  }

  private void persistConfigEntity(ConfigEntity configEntity, String configValue) {
    configEntity.setValue(configValue);

    configRepository.saveAndFlush(configEntity);
  }
}
