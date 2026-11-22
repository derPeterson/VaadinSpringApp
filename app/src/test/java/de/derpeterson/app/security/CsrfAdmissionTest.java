package de.derpeterson.app.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.derpeterson.app.model.enums.ConfigEntry;
import de.derpeterson.app.service.ConfigService;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.RememberMeAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;

class CsrfAdmissionTest {
  private final ConfigService configService = mock(ConfigService.class);
  private final SessionRegistryImpl sessionRegistry = new SessionRegistryImpl();
  private final SessionAdmissionService sessionAdmissionService =
      new SessionAdmissionService(configService, sessionRegistry);
  private final HttpSessionCsrfTokenRepository csrf = new HttpSessionCsrfTokenRepository();
  private final MockHttpServletResponse mockHttpResponse = new MockHttpServletResponse();

  CsrfAdmissionTest() {
    when(configService.getInteger(ConfigEntry.MAX_SESSIONS_PER_USER)).thenReturn(3);
  }

  @ParameterizedTest
  @EnumSource(LoginEntry.class)
  void loginRotatesSessionAndTokenOnceBeforeTheNextRequest(LoginEntry loginEntry) {
    AtomicInteger sessionIdChanges = new AtomicInteger();
    MockHttpServletRequest loginRequest =
        new MockHttpServletRequest() {
          @Override
          public String changeSessionId() {
            sessionIdChanges.incrementAndGet();
            return super.changeSessionId();
          }
        };
    CsrfToken initialToken = csrf.generateToken(loginRequest);
    csrf.saveToken(initialToken, loginRequest, mockHttpResponse);
    String initialSessionId = loginRequest.getSession().getId();
    loginRequest.setRequestedSessionId(initialSessionId);
    Authentication authentication = authentication(loginEntry == LoginEntry.REMEMBER_ME);

    if (loginEntry == LoginEntry.VAADIN_FLOW) {
      sessionAdmissionService.completeLogin(
          authentication,
          loginRequest,
          mockHttpResponse,
          () -> {
            assertEquals(1, sessionRegistry.getAllSessions(authentication.getName(), false).size());
            assertNotEquals(initialToken.getToken(), currentToken(loginRequest));
          });
    } else {
      sessionAdmissionService.onAuthentication(authentication, loginRequest, mockHttpResponse);
    }

    String admittedToken = currentToken(loginRequest);
    String admittedSessionId = loginRequest.getSession().getId();
    assertNotEquals(initialToken.getToken(), admittedToken);
    assertNotEquals(initialSessionId, admittedSessionId);
    assertEquals(1, sessionIdChanges.get());

    MockHttpServletRequest nextRequest = new MockHttpServletRequest();
    nextRequest.setSession(loginRequest.getSession());
    nextRequest.setRequestedSessionId(admittedSessionId);
    sessionAdmissionService.complete(authentication, nextRequest, mockHttpResponse, () -> {});

    assertEquals(admittedToken, csrf.loadToken(nextRequest).getToken());
    assertEquals(admittedSessionId, nextRequest.getSession().getId());
    assertEquals(1, sessionRegistry.getAllSessions(authentication.getName(), true).size());
  }

  private enum LoginEntry {
    HTTP_FORM,
    REMEMBER_ME,
    VAADIN_FLOW
  }

  @Test
  void failedCompletionAfterRotationReleasesOnlyNewSessionAndPreservesOtherToken() {
    Authentication authentication = authentication(false);
    MockHttpServletRequest existing = new MockHttpServletRequest();
    csrf.saveToken(csrf.generateToken(existing), existing, mockHttpResponse);
    sessionAdmissionService.onAuthentication(authentication, existing, mockHttpResponse);
    String existingToken = currentToken(existing);
    MockHttpSession previous = (MockHttpSession) existing.getSession();
    MockHttpServletRequest failing = new MockHttpServletRequest();
    csrf.saveToken(csrf.generateToken(failing), failing, mockHttpResponse);
    MockHttpSession attempted = (MockHttpSession) failing.getSession();

    assertThrows(
        IllegalStateException.class,
        () ->
            sessionAdmissionService.completeLogin(
                authentication,
                failing,
                mockHttpResponse,
                () -> {
                  assertNotNull(currentToken(failing));
                  throw new IllegalStateException("isolated completion failure");
                }));
    assertTrue(attempted.isInvalid());
    assertFalse(previous.isInvalid());
    assertEquals(existingToken, csrf.loadToken(existing).getToken());
    assertEquals(1, sessionRegistry.getAllSessions(authentication.getName(), true).size());
  }

  @Test
  void rejectedAdmissionNeverRotatesAnonymousTokenOrPublishesCompletion() {
    when(configService.getInteger(ConfigEntry.MAX_SESSIONS_PER_USER)).thenReturn(1);
    Authentication authentication = authentication(false);
    sessionAdmissionService.onAuthentication(
        authentication, new MockHttpServletRequest(), mockHttpResponse);
    MockHttpServletRequest rejected = new MockHttpServletRequest();
    CsrfToken before = csrf.generateToken(rejected);
    csrf.saveToken(before, rejected, mockHttpResponse);
    AtomicInteger published = new AtomicInteger();

    assertThrows(
        SessionLimitException.class,
        () ->
            sessionAdmissionService.completeLogin(
                authentication, rejected, mockHttpResponse, published::incrementAndGet));
    assertEquals(0, published.get());
    assertEquals(before.getToken(), csrf.loadToken(rejected).getToken());
    assertEquals(1, sessionRegistry.getAllSessions(authentication.getName(), false).size());
  }

  private String currentToken(MockHttpServletRequest mockHttpRequest) {
    CsrfToken masked = (CsrfToken) mockHttpRequest.getAttribute(CsrfToken.class.getName());

    assertNotNull(masked);
    masked.getToken();
    return csrf.loadToken(mockHttpRequest).getToken();
  }

  private Authentication authentication(boolean remember) {
    UserDetails user =
        User.withUsername("csrf-admission@example.test").password("unused").roles("USER").build();
    if (remember) {
      return new RememberMeAuthenticationToken("isolated", user, user.getAuthorities());
    }
    return UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities());
  }
}
