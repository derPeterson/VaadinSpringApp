package de.derpeterson.app.model;

import de.derpeterson.app.model.enums.EmailVerificationStatus;
import de.derpeterson.app.model.enums.Gender;
import de.derpeterson.app.model.enums.RegistrationChannel;
import de.derpeterson.app.model.enums.RoleType;
import de.derpeterson.app.model.enums.UserStatus;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OptimisticLock;
import org.hibernate.type.SqlTypes;

@Entity
@DynamicUpdate
@Table(
    name = "users",
    uniqueConstraints = @UniqueConstraint(name = "uk_users_email", columnNames = "email"),
    check =
        @CheckConstraint(
            name = "ck_users_canonical_email",
            constraint =
                "email = lower(trim(email)) and length(email) > 0 and ascii(left(email, 1)) > 32 and ascii(right(email, 1)) > 32"),
    indexes = {@Index(name = "idx_user_lastactivity_status", columnList = "lastActivity, status")})
@Getter
@Setter
@EqualsAndHashCode
@ToString(onlyExplicitlyIncluded = true, doNotUseGetters = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @ToString.Include
  private Long id;

  @Version
  @Column(nullable = false)
  private Long version;

  @Column(nullable = false)
  @NotNull(message = "Der Vorname darf nicht leer sein.")
  private String firstName;

  @Column(nullable = false)
  @NotNull(message = "Der Nachname darf nicht leer sein.")
  private String lastName;

  @Column private String password;

  @Enumerated(EnumType.STRING)
  @Column(updatable = false)
  private RegistrationChannel registrationChannel;

  @Column(name = "development_account", nullable = false, updatable = false)
  @Builder.Default
  private boolean developmentAccount = false;

  @Column(nullable = false, length = 36)
  @Builder.Default
  private String accessVersion = UUID.randomUUID().toString();

  public void setPassword(String encodedPassword) {
    if (!Objects.equals(this.password, encodedPassword)) {
      accessVersion = UUID.randomUUID().toString();
    }

    this.password = encodedPassword;
  }

  public void rotateAccessVersion() {
    accessVersion = UUID.randomUUID().toString();
  }

  @Column(nullable = false)
  @NotBlank(message = "Die E-Mail-Adresse darf nicht leer sein.")
  @Email(message = "Bitte geben Sie eine gültige E-Mail-Adresse ein.")
  private String email;

  @Enumerated(EnumType.STRING)
  @Column
  private Gender gender;

  @Column
  @Past(message = "Das Geburtsdatum muss in der Vergangenheit liegen.")
  private LocalDate birthDate;

  @Column(nullable = false)
  @Builder.Default
  private boolean enabled = false;

  @Column(name = "administratively_blocked", nullable = false)
  @Builder.Default
  private boolean administrativelyBlocked = false;

  @Enumerated(EnumType.STRING)
  @Column(name = "email_verification_status", nullable = false)
  @Builder.Default
  private EmailVerificationStatus emailVerificationStatus = EmailVerificationStatus.NOT_CHECKED;

  /** Only a new, still-pending registration may be activated by an email link. */
  @Column(name = "verification_pending", nullable = false)
  @Builder.Default
  @Setter(AccessLevel.NONE)
  private boolean verificationPending = true;

  @Column private Instant verificationMailRequestedAt;

  @Column private Instant passwordResetMailRequestedAt;

  @Embedded private AccountDeactivation accountDeactivation;

  @Column(nullable = false)
  @Builder.Default
  // JPA erzeugt Instanzen auch bei Uploads ohne UI-Sperre. Die UI setzt die gewählte Sprache
  // explizit.
  private Locale preferredLocale = Locale.ENGLISH;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  @Builder.Default
  private UserStatus status = UserStatus.getDefaultStatus();

  @Column(nullable = false)
  @Builder.Default
  private boolean statusManuallySet = false;

  @Column(nullable = false)
  @Builder.Default
  @OptimisticLock(excluded = true)
  @JdbcTypeCode(SqlTypes.TIMESTAMP_UTC)
  private Instant lastActivity = Instant.now();

  @ManyToMany
  @JoinTable(
      name = "users_roles",
      joinColumns = @JoinColumn(name = "user_id", referencedColumnName = "id"),
      inverseJoinColumns = @JoinColumn(name = "role_id", referencedColumnName = "id"))
  private Collection<RoleEntity> roleEntities;

  public void setEmail(String email) {
    String canonicalEmailAddress = EmailIdentity.canonicalize(email);
    if (this.email != null && !this.email.equals(canonicalEmailAddress)) {
      emailVerificationStatus = EmailVerificationStatus.PENDING;
    }
    this.email = canonicalEmailAddress;
  }

  public boolean requiresEmailVerification() {
    return !administrativelyBlocked
        && accountDeactivation == null
        && (!enabled && verificationPending
            || enabled && emailVerificationStatus == EmailVerificationStatus.PENDING);
  }

  /** Der technische Kontozugang berücksichtigt Freigabe, Sperre und Selbstdeaktivierung. */
  public boolean isEnabled() {
    return enabled && !administrativelyBlocked && accountDeactivation == null;
  }

  public void markEmailVerified() {
    emailVerificationStatus = EmailVerificationStatus.VERIFIED;
  }

  /** Bestätigung der Kontoanlage verändert weder die administrative Sperre noch Löschtermine. */
  public void setEnabled(boolean enabled) {
    this.enabled = enabled;
    this.verificationPending = false;
  }

  @PrePersist
  @PreUpdate
  private void canonicalizeEmail() {
    // Lombok builders and JPA field access do not invoke the setter.
    email = EmailIdentity.canonicalize(email);
    if (enabled) {
      verificationPending = false;
    }
  }

  public void setAutomaticStatus(UserStatus newStatus) {
    if (!this.statusManuallySet
        || this.status == UserStatus.AVAILABLE
        || this.status == UserStatus.ABSENT) {
      this.status = newStatus;
      this.statusManuallySet = false;
    }
  }

  public void setManualStatus(UserStatus newStatus) {
    this.status = newStatus;
    this.statusManuallySet = true;
  }

  public boolean hasAdministrativeRole() {
    return roleEntities != null
        && roleEntities.stream()
            .anyMatch(role -> role.getName() != null && role.getName().isAdministrative());
  }

  public boolean hasRole(RoleType roleType) {
    return roleEntities != null
        && roleEntities.stream().anyMatch(role -> role.getName() == roleType);
  }
}
