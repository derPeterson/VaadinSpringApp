package de.derpeterson.app.model;

import de.derpeterson.app.model.enums.TokenStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/** Einmaliger Nachweis für eine konkrete neue Adresse; gespeichert wird nur der Tokenhash. */
@Entity
@Table(
    name = "email_change_token",
    indexes = @Index(name = "idx_email_change_expiry", columnList = "expiryDate"))
@Getter
@Setter
@EqualsAndHashCode
@ToString(onlyExplicitlyIncluded = true, doNotUseGetters = true)
@NoArgsConstructor
public class EmailChangeTokenEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @ToString.Include
  private Long id;

  @Column(nullable = false, unique = true, length = 64)
  private String digest;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id", nullable = false)
  @OnDelete(action = OnDeleteAction.CASCADE)
  private UserEntity userEntity;

  @Column(nullable = false)
  private String oldEmail;

  @Column(nullable = false)
  private String newEmail;

  @Column(nullable = false, length = 64)
  private String credentialDigest;

  @Column(nullable = false)
  private LocalDateTime createdAt;

  @Column(nullable = false)
  private LocalDateTime expiryDate;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private TokenStatus status = TokenStatus.ACTIVE;
}
