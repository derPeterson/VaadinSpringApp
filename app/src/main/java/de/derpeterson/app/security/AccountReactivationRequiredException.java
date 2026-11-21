package de.derpeterson.app.security;

import lombok.Getter;
import org.springframework.security.core.AuthenticationException;

/** Wird erst nach gültigem Portalpasswort ausgelöst, ohne Portalrechte zu erteilen. */
public final class AccountReactivationRequiredException extends AuthenticationException {
  @Getter private final Long userId;
  @Getter private final String credentialVersion;

  public AccountReactivationRequiredException(PortalUserDetails portalUserDetails) {
    super("Account reactivation required");
    userId = portalUserDetails.getPendingReactivationUserId();
    credentialVersion = portalUserDetails.credentialVersion();
  }
}
