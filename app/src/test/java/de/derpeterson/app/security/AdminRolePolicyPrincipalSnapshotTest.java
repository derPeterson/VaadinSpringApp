package de.derpeterson.app.security;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import de.derpeterson.app.model.enums.RoleType;
import de.derpeterson.app.repository.UserRepository;
import de.derpeterson.app.repository.UserRepository.SecurityUserRow;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

class AdminRolePolicyPrincipalSnapshotTest {
  private final UserRepository userRepository = mock(UserRepository.class);
  private final AdminRolePolicy adminRolePolicy = new AdminRolePolicy(userRepository);

  @AfterEach
  void cleanup() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void backgroundAuthorizationReadsTheStoredActorAgainWithoutAThreadPrincipal() {
    SecurityContextHolder.clearContext();
    when(userRepository.hasActiveSuperadminRole(42L)).thenReturn(true, false);
    assertDoesNotThrow(() -> adminRolePolicy.requireSuperadmin(42L));
    assertThrows(AccessDeniedException.class, () -> adminRolePolicy.requireSuperadmin(42L));
    verify(userRepository, times(2)).hasActiveSuperadminRole(42L);
  }

  @Test
  void deletedActorCannotAuthorizeBackgroundCleanup() {
    assertThrows(AccessDeniedException.class, () -> adminRolePolicy.requireSuperadmin((Long) null));
    verifyNoInteractions(userRepository);
  }

  @Test
  void authorizationUsesThePrincipalThatWasActuallyChecked() {
    Authentication authentication = mock(Authentication.class);
    UserDetails principal =
        User.withUsername("policy@example.test").password("fixture").roles("SUPERADMIN").build();
    when(authentication.isAuthenticated()).thenReturn(true);
    when(authentication.getPrincipal()).thenReturn(principal, null);
    SecurityUserRow row = mock(SecurityUserRow.class);
    org.mockito.Mockito.lenient().when(row.getAccessVersion()).thenReturn("fixture-access-version");
    when(row.isEnabled()).thenReturn(true);
    when(row.getRole()).thenReturn(RoleType.ROLE_SUPERADMIN);
    when(userRepository.findSecurityUser(principal.getUsername())).thenReturn(List.of(row));
    SecurityContextHolder.getContext().setAuthentication(authentication);

    assertDoesNotThrow(() -> adminRolePolicy.authorizeMutation(null, Set.of(RoleType.ROLE_USER)));

    verify(authentication, times(1)).getPrincipal();
  }

  @Test
  void missingAuthenticationIsDeniedBeforeTheRoleLookup() {
    SecurityContextHolder.clearContext();

    assertRoleLookupIsDenied();
  }

  @ParameterizedTest
  @EnumSource(InvalidAuthentication.class)
  void invalidAuthenticationIsDeniedBeforeTheRoleLookup(
      InvalidAuthentication invalidAuthentication) {
    Authentication authentication = mock(Authentication.class);
    when(authentication.isAuthenticated()).thenReturn(invalidAuthentication.authenticated);
    when(authentication.getPrincipal()).thenReturn(invalidAuthentication.principal);
    SecurityContextHolder.getContext().setAuthentication(authentication);

    assertRoleLookupIsDenied();
  }

  private void assertRoleLookupIsDenied() {
    Set<RoleType> desiredRoles = Set.of(RoleType.ROLE_USER);

    assertThrows(
        AccessDeniedException.class, () -> adminRolePolicy.authorizeMutation(null, desiredRoles));

    verifyNoInteractions(userRepository);
  }

  private enum InvalidAuthentication {
    NOT_AUTHENTICATED(false, null),
    NO_PRINCIPAL(true, null),
    UNRECOGNIZED_PRINCIPAL(true, "anonymous");

    private final boolean authenticated;
    private final Object principal;

    InvalidAuthentication(boolean authenticated, Object principal) {
      this.authenticated = authenticated;
      this.principal = principal;
    }
  }
}
