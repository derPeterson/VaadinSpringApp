package de.derpeterson.app.security;

import lombok.Getter;
import org.springframework.security.core.AuthenticationException;

/** Erst nach gültigem Passwort; enthält weder Passwort noch Portalberechtigungen. */
public final class EmailVerificationRequiredException extends AuthenticationException {
  @Getter private final Long userId;
  @Getter private final String credentialVersion;
  @Getter private final String email;

  public EmailVerificationRequiredException(PortalUserDetails portalUserDetails) {
    super("Email verification required");
    userId = portalUserDetails.getPendingVerificationUserId();
    credentialVersion = portalUserDetails.credentialVersion();
    email = portalUserDetails.getUsername();
  }
}
