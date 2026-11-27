package de.derpeterson.app.views;

import static de.derpeterson.app.ConfirmDialogTestActions.click;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyBoolean;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.argThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Switch;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.server.VaadinSession;
import de.derpeterson.app.events.LanguageChangeEvent;
import de.derpeterson.app.helper.ui.NotificationHelper;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.model.AccountDeactivation;
import de.derpeterson.app.model.RoleEntity;
import de.derpeterson.app.model.UserEntity;
import de.derpeterson.app.model.enums.Gender;
import de.derpeterson.app.model.enums.RoleType;
import de.derpeterson.app.security.SecurityService;
import de.derpeterson.app.service.ExternalIdentityService;
import de.derpeterson.app.service.RoleService;
import de.derpeterson.app.service.UserAvatarService;
import de.derpeterson.app.service.UserService;
import de.derpeterson.app.ui.base.TrackedUserAppLayout;
import de.derpeterson.app.views.admin.AdminUserManagementSection;
import de.derpeterson.app.websocket.UserStatusBroadcaster;
import jakarta.servlet.http.HttpServletRequest;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.util.ReflectionTestUtils;

/** Real dialog/button callbacks and language events; no application, DB or SMTP. */
class AdminUserManagementSectionTest {
  private UI testUi;
  private VaadinSession vaadinSession;
  private TrackedUserAppLayout layout;
  private AdminUserManagementSection userManagementSection;
  private UserService userService;
  private SecurityService securityService;
  private RoleService roles;
  private final CustomI18NProvider i18nProvider = new CustomI18NProvider();
  private final MessageProperties messageProperties = new MessageProperties(i18nProvider);
  private ListAppender<ILoggingEvent> logs;
  private Logger logger;

  @BeforeEach
  void setup() {
    testUi = new UI();
    vaadinSession = mock(VaadinSession.class);
    AtomicReference<Locale> localeReference = new AtomicReference<>(Locale.ENGLISH);
    when(vaadinSession.getLocale()).thenAnswer(call -> localeReference.get());
    when(vaadinSession.hasLock()).thenReturn(true);
    doAnswer(
            call -> {
              localeReference.set(call.getArgument(0));
              return null;
            })
        .when(vaadinSession)
        .setLocale(any());
    UI.setCurrent(testUi);
    VaadinSession.setCurrent(vaadinSession);
    testUi.getInternals().setSession(vaadinSession);
    userService = mock(UserService.class);
    securityService = mock(SecurityService.class);
    roles = mock(RoleService.class);
    when(roles.findByName(any()))
        .thenAnswer(call -> Optional.of(RoleEntity.builder().name(call.getArgument(0)).build()));
    when(userService.canDeleteUser(any())).thenReturn(true);
    layout =
        new TrackedUserAppLayout(
            messageProperties,
            securityService,
            userService,
            new UserStatusBroadcaster(),
            mock(HttpServletRequest.class),
            mock(UserAvatarService.class)) {};
    userManagementSection =
        new AdminUserManagementSection(messageProperties, userService, roles, securityService);
    // Same section refresh path used by AdminView.onTrackedUserLanguageChanged.
    ComponentUtil.addListener(
        testUi, LanguageChangeEvent.class, event -> userManagementSection.refreshTexts());
    logger = (Logger) LoggerFactory.getLogger(AdminUserManagementSection.class);
    logs = new ListAppender<>();
    logs.start();
    logger.addAppender(logs);
  }

  @AfterEach
  void cleanup() {
    logger.detachAppender(logs);
    logs.stop();
    descendants(testUi)
        .filter(Dialog.class::isInstance)
        .map(Dialog.class::cast)
        .toList()
        .forEach(Dialog::close);
    descendants(testUi)
        .filter(ConfirmDialog.class::isInstance)
        .map(ConfirmDialog.class::cast)
        .toList()
        .forEach(ConfirmDialog::close);
    NotificationHelper.getInstance().closeAndClearAllNotifications();
    UI.setCurrent(null);
    VaadinSession.setCurrent(null);
    userManagementSection = null;
    layout = null;
    testUi = null;
    vaadinSession = null;
  }

  private static Stream<Component> descendants(Component root) {
    Stream<Component> children = root.getChildren();
    if (root instanceof Dialog dialog) {
      // Dialog.getChildren() excludes the native footer's slotted wrapper.
      // Traverse it explicitly so error tests exercise the real save/delete button.
      children =
          Stream.concat(
              children,
              dialog
                  .getFooter()
                  .getElement()
                  .getChildren()
                  .flatMap(element -> element.getComponent().stream()));
    }
    return Stream.concat(
        Stream.of(root), children.flatMap(AdminUserManagementSectionTest::descendants));
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void birthdayInputInCreateAndEditFollowsTheLocaleWithoutLosingTheDate(boolean create) {
    LanguageChangeEvent.fire(testUi, Locale.GERMAN);
    ReflectionTestUtils.invokeMethod(userManagementSection, "openDialog", user(create));
    DatePicker picker =
        descendants(dialog())
            .filter(DatePicker.class::isInstance)
            .map(DatePicker.class::cast)
            .findFirst()
            .orElseThrow();

    assertFalse(picker.isAutoOpen());
    assertEquals(Locale.GERMAN, picker.getLocale());
    assertEquals(messageProperties.getRegistrationBirthDatePlaceholder(), picker.getPlaceholder());
    LocalDate selected = picker.getValue();
    LanguageChangeEvent.fire(testUi, Locale.ENGLISH);

    assertEquals(Locale.ENGLISH, picker.getLocale());
    assertEquals(messageProperties.getRegistrationBirthDatePlaceholder(), picker.getPlaceholder());
    assertEquals(selected, picker.getValue());
    LanguageChangeEvent.fire(testUi, Locale.GERMAN);

    assertEquals(Locale.GERMAN, picker.getLocale());
    assertEquals(messageProperties.getRegistrationBirthDatePlaceholder(), picker.getPlaceholder());
    assertEquals(selected, picker.getValue());
  }

  private UserEntity user(boolean create) {
    return UserEntity.builder()
        .id(create ? null : 2L)
        .version(create ? null : 3L)
        .firstName("Test")
        .lastName("User")
        .email("test@example.com")
        .password("hash")
        .birthDate(LocalDate.of(1990, 1, 1))
        .gender(Gender.OTHER)
        .enabled(true)
        .roleEntities(List.of(RoleEntity.builder().name(RoleType.ROLE_ADMIN).build()))
        .build();
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void signInDetailsStartCollapsedAndShowSelfDeactivationWithoutChangingTheForm(
      String languageTag) {
    LanguageChangeEvent.fire(testUi, Locale.forLanguageTag(languageTag));
    UserEntity deactivatedUserEntity = user(false);
    deactivatedUserEntity.setAccountDeactivation(
        new AccountDeactivation(
            Instant.now().plusSeconds(3600), null, "test-digest", null, null, null));
    ExternalIdentityService externalIdentityService = mock(ExternalIdentityService.class);
    when(externalIdentityService.adminSignInSummary(deactivatedUserEntity.getId()))
        .thenReturn(Optional.of(new ExternalIdentityService.SignInSummary(null, Set.of())));
    userManagementSection.configureSignInDetails(externalIdentityService);
    ReflectionTestUtils.invokeMethod(userManagementSection, "openDialog", deactivatedUserEntity);
    Dialog editorDialog = dialog();
    Details signInDetails =
        descendants(editorDialog)
            .filter(Details.class::isInstance)
            .map(Details.class::cast)
            .filter(details -> details.getId().orElse("").equals("admin-user-sign-in-details"))
            .findFirst()
            .orElseThrow();

    assertFalse(signInDetails.isOpened());
    assertTrue(
        signInDetails
            .getElement()
            .getTextRecursively()
            .contains(messageProperties.getAdminUserSelfDeactivated()));
    assertTrue(signInDetails.getElement().getTextRecursively().contains("UTC"));
    Span selfDeactivationLabelSpan =
        descendants(signInDetails)
            .filter(Span.class::isInstance)
            .map(Span.class::cast)
            .filter(span -> span.getId().orElse("").equals("admin-user-self-deactivation"))
            .findFirst()
            .orElseThrow();
    assertEquals(
        messageProperties.getAdminUserSelfDeactivated() + ": ",
        selfDeactivationLabelSpan.getText());
    assertTrue(selfDeactivationLabelSpan.hasClassName("cosmos-security-warning-label"));
    assertEquals(
        1,
        descendants(signInDetails)
            .filter(component -> component.hasClassName("cosmos-security-warning"))
            .count());
    Switch administrativeBlockSwitch =
        descendants(editorDialog)
            .filter(Switch.class::isInstance)
            .map(Switch.class::cast)
            .filter(checkbox -> checkbox.hasClassName("admin-user-blocked-switch"))
            .findFirst()
            .orElseThrow();
    assertFalse(administrativeBlockSwitch.getValue());

    Button signInDetailsToggleButton =
        descendants(editorDialog)
            .filter(Button.class::isInstance)
            .map(Button.class::cast)
            .filter(button -> button.getId().orElse("").equals("admin-user-sign-in-toggle"))
            .findFirst()
            .orElseThrow();
    assertEquals(messageProperties.getBaseDetailsButton(), signInDetailsToggleButton.getText());
    signInDetailsToggleButton.click();
    assertTrue(signInDetails.isOpened());
    signInDetailsToggleButton.click();
    assertFalse(signInDetails.isOpened());
    ComponentUtil.fireEvent(editorDialog, new Dialog.DialogCloseActionEvent(editorDialog, true));

    assertFalse(editorDialog.isOpened());
    verify(userService, never()).updateAdminUser(any(), any(), any());
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void passwordHelpFollowsFormStateAndLanguage(boolean create) {
    LanguageChangeEvent.fire(testUi, Locale.GERMAN);
    ReflectionTestUtils.invokeMethod(userManagementSection, "openDialog", user(create));
    Dialog editor = dialog();
    List<PasswordField> passwords =
        descendants(editor)
            .filter(PasswordField.class::isInstance)
            .map(PasswordField.class::cast)
            .toList();
    Span hint =
        descendants(editor)
            .filter(Span.class::isInstance)
            .map(Span.class::cast)
            .filter(span -> span.hasClassName("admin-user-password-hint"))
            .findFirst()
            .orElseThrow();

    assertEquals(
        create
            ? messageProperties.getAdminUsersPasswordHelperCreate()
            : messageProperties.getAdminUsersPasswordHelperEdit(),
        hint.getElement().getTextRecursively());
    assertFalse(passwords.get(1).isEnabled());
    assertTrue(
        hint.getElement()
            .getTextRecursively()
            .contains(messageProperties.getAdminUsersPasswordHelperCreate()));

    passwords.getFirst().setValue("Password!");

    assertEquals(
        messageProperties.getAdminUsersPasswordHelperCreate(),
        hint.getElement().getTextRecursively());
    assertTrue(passwords.get(1).isEnabled());
    LanguageChangeEvent.fire(testUi, Locale.ENGLISH);

    assertEquals(
        messageProperties.getAdminUsersPasswordHelperCreate(),
        hint.getElement().getTextRecursively());

    passwords.getFirst().clear();

    assertEquals(
        create
            ? messageProperties.getAdminUsersPasswordHelperCreate()
            : messageProperties.getAdminUsersPasswordHelperEdit(),
        hint.getElement().getTextRecursively());
    assertFalse(passwords.get(1).isEnabled());
    assertTrue(
        hint.getElement()
            .getTextRecursively()
            .contains(messageProperties.getAdminUsersPasswordHelperCreate()));
    LanguageChangeEvent.fire(testUi, Locale.GERMAN);

    assertEquals(
        create
            ? messageProperties.getAdminUsersPasswordHelperCreate()
            : messageProperties.getAdminUsersPasswordHelperEdit(),
        hint.getElement().getTextRecursively());
  }

  private Dialog dialog() {
    testUi.getInternals().getStateTree().runExecutionsBeforeClientResponse();
    return descendants(testUi)
        .filter(Dialog.class::isInstance)
        .map(Dialog.class::cast)
        .filter(Dialog::isOpened)
        .findFirst()
        .orElseThrow();
  }

  private ConfirmDialog confirmationDialog() {
    testUi.getInternals().getStateTree().runExecutionsBeforeClientResponse();
    return descendants(testUi)
        .filter(ConfirmDialog.class::isInstance)
        .map(ConfirmDialog.class::cast)
        .filter(ConfirmDialog::isOpened)
        .findFirst()
        .orElseThrow();
  }

  @Test
  void failedNativeDeletionKeepsItsContextAndRequiresAnotherExplicitConfirmation() {
    UserEntity deletedUserEntity = user(false);
    doThrow(new IllegalStateException("Test failure"))
        .doNothing()
        .when(userService)
        .deleteUser(any());
    ReflectionTestUtils.invokeMethod(userManagementSection, "deleteUser", deletedUserEntity);
    ConfirmDialog deletionDialog = confirmationDialog();
    Button deleteButton =
        descendants(deletionDialog)
            .filter(Button.class::isInstance)
            .map(Button.class::cast)
            .filter(button -> button.getText().equals(messageProperties.getPortalDeleteAction()))
            .findFirst()
            .orElseThrow();

    click(deleteButton);
    assertTrue(deletionDialog.isOpened());
    ComponentUtil.fireEvent(deletionDialog, new ConfirmDialog.ClosedEvent(deletionDialog, true));
    assertTrue(deletionDialog.isOpened());
    click(deleteButton);
    assertFalse(deletionDialog.isOpened());
    ComponentUtil.fireEvent(deletionDialog, new ConfirmDialog.ConfirmEvent(deletionDialog, true));
    verify(userService, times(2)).deleteUser(deletedUserEntity);
  }

  private void submit(UserMutation mutation, UserEntity testUserEntity) {
    boolean deleting = mutation == UserMutation.DELETE;
    ReflectionTestUtils.invokeMethod(
        userManagementSection, deleting ? "deleteUser" : "openDialog", testUserEntity);
    Component mutationDialog = deleting ? confirmationDialog() : dialog();
    if (mutation == UserMutation.CREATE) {
      descendants(mutationDialog)
          .filter(PasswordField.class::isInstance)
          .map(PasswordField.class::cast)
          .forEach(passwordField -> passwordField.setValue("Password!"));
    }
    String submitLabel =
        deleting
            ? messageProperties.getPortalDeleteAction()
            : messageProperties.getAdminUsersSave();
    Button submitButton =
        descendants(mutationDialog)
            .filter(Button.class::isInstance)
            .map(Button.class::cast)
            .filter(button -> button.getText().equals(submitLabel))
            .findFirst()
            .orElseThrow();
    click(submitButton);
  }

  private enum UserMutation {
    CREATE,
    EDIT,
    DELETE
  }

  private enum MutationFailure {
    VERSION,
    DUPLICATE_EMAIL,
    LAST_SUPERADMIN,
    INVALID_FIELDS,
    UNRECOGNIZED_ARGUMENT,
    UNKNOWN_FAILURE,
    UNKNOWN_CONSTRAINT,
    NO_MESSAGE
  }

  static Stream<Arguments> mutationFailures() {
    return Stream.of(Locale.ENGLISH, Locale.GERMAN)
        .flatMap(locale ->
            Stream.of(UserMutation.values())
                .flatMap(mutation ->
                    Stream.of(MutationFailure.values())
                        .map(failure -> Arguments.of(locale, mutation, failure))));
  }

  private RuntimeException failure(MutationFailure failure) {
    return switch (failure) {
      case VERSION -> new OptimisticLockingFailureException("secret SELECT password FROM users");
      case DUPLICATE_EMAIL ->
          new DataIntegrityViolationException(
              "secret SQL",
              new ConstraintViolationException(
                  "secret SQL",
                  new SQLException("secret SQL", "23505"),
                  "INSERT secret SQL",
                  "uk_users_email"));
      case LAST_SUPERADMIN ->
          new IllegalStateException("Der letzte aktive Superadmin muss erhalten bleiben.");
      case INVALID_FIELDS -> new IllegalArgumentException("Invalid password");
      case UNRECOGNIZED_ARGUMENT -> new IllegalArgumentException("secret configuration argument");
      case UNKNOWN_CONSTRAINT ->
          new DataIntegrityViolationException(
              "secret FK SQL",
              new ConstraintViolationException(
                  "secret FK SQL",
                  new SQLException("secret FK SQL", "23503"),
                  "DELETE secret SQL",
                  "unknown_fk"));
      case NO_MESSAGE -> new RuntimeException();
      case UNKNOWN_FAILURE -> new IllegalStateException("secret SQL configuration failure");
    };
  }

  @ParameterizedTest(name = "{1}: {2} ({0})")
  @MethodSource("mutationFailures")
  void mutationCallbacksMapErrorsLogDetailsAndTranslateTheSameVisibleNotification(
      Locale initialLocale, UserMutation mutation, MutationFailure mutationFailure) {
    LanguageChangeEvent.fire(testUi, initialLocale);
    RuntimeException failure = failure(mutationFailure);
    switch (mutation) {
      case CREATE -> doThrow(failure).when(userService).createAdminUser(any(), any());
      case EDIT -> doThrow(failure).when(userService).updateAdminUser(any(), any(), any());
      case DELETE -> doThrow(failure).when(userService).deleteUser(any());
    }

    submit(mutation, user(mutation == UserMutation.CREATE));

    String initialMessage = expectedMutationMessage(mutation, mutationFailure);
    Object visibleNotification =
        ReflectionTestUtils.getField(NotificationHelper.getInstance(), "currentNotification");
    assertNotification(initialMessage);
    assertTrue(
        logs.list.stream()
            .anyMatch(event ->
                event.getThrowableProxy() != null
                    && Objects.equals(
                        event.getThrowableProxy().getMessage(), failure.getClass().getName())));

    Locale otherLocale = Locale.GERMAN.equals(initialLocale) ? Locale.ENGLISH : Locale.GERMAN;
    LanguageChangeEvent.fire(testUi, otherLocale);

    String translatedMessage = expectedMutationMessage(mutation, mutationFailure);
    assertSame(
        visibleNotification,
        ReflectionTestUtils.getField(NotificationHelper.getInstance(), "currentNotification"));
    assertNotEquals(initialMessage, translatedMessage);
    assertNotification(translatedMessage);
    switch (mutation) {
      case CREATE -> verify(userService).createAdminUser(any(), any());
      case EDIT -> verify(userService).updateAdminUser(any(), eq(3L), any());
      case DELETE -> verify(userService).deleteUser(any());
    }
  }

  private String expectedMutationMessage(UserMutation mutation, MutationFailure mutationFailure) {
    boolean deleting = mutation == UserMutation.DELETE;
    return switch (mutationFailure) {
      case VERSION -> messageProperties.getBaseUserUpdateConflict();
      case DUPLICATE_EMAIL ->
          deleting
              ? messageProperties.getAdminUsersErrorDeleteFailed()
              : messageProperties.getBaseValidationEmailExistsMessage();
      case LAST_SUPERADMIN ->
          deleting
              ? messageProperties.getAdminUsersErrorDeleteLastSuperadmin()
              : messageProperties.getAdminUsersErrorLastActiveSuperadmin();
      case INVALID_FIELDS ->
          deleting
              ? messageProperties.getAdminUsersErrorDeleteFailed()
              : messageProperties.getAdminUsersValidationCheckFields();
      case UNRECOGNIZED_ARGUMENT, UNKNOWN_FAILURE, UNKNOWN_CONSTRAINT, NO_MESSAGE ->
          deleting
              ? messageProperties.getAdminUsersErrorDeleteFailed()
              : messageProperties.getAdminUsersErrorSaveFailed();
    };
  }

  private void assertNotification(String expected) {
    NotificationHelper helper = NotificationHelper.getInstance();

    assertEquals(
        messageProperties.getBaseFailedTitle(),
        ((Span) ReflectionTestUtils.getField(helper, "titleText")).getText());
    String actual = ((Paragraph) ReflectionTestUtils.getField(helper, "messageText")).getText();

    assertEquals(expected, actual);
    assertFalse(actual.contains("secret"));
    assertFalse(actual.contains("SELECT"));
    assertFalse(actual.contains("SQLException"));
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void manualRefreshReportsSuccessAndFollowsLanguage(boolean german) {
    LanguageChangeEvent.fire(testUi, german ? Locale.GERMAN : Locale.ENGLISH);
    NotificationHelper helper = NotificationHelper.getInstance();

    assertNull(ReflectionTestUtils.getField(helper, "titleText"));
    clearInvocations(userService);

    Button refresh = (Button) ReflectionTestUtils.getField(userManagementSection, "refreshButton");
    refresh.click();

    verify(userService).findAllUsers();
    Span notificationTitle = (Span) ReflectionTestUtils.getField(helper, "titleText");

    assertEquals(messageProperties.getBaseSuccessTitle(), notificationTitle.getText());
    assertEquals(
        messageProperties.getAdminUsersRefreshSuccess(),
        ((Paragraph) ReflectionTestUtils.getField(helper, "messageText")).getText());
    assertTrue(notificationTitle.hasClassName("cosmos-text-success"));
    Object notification = ReflectionTestUtils.getField(helper, "currentNotification");
    LanguageChangeEvent.fire(testUi, german ? Locale.ENGLISH : Locale.GERMAN);

    assertSame(notification, ReflectionTestUtils.getField(helper, "currentNotification"));
    assertEquals(messageProperties.getBaseSuccessTitle(), notificationTitle.getText());
    assertEquals(
        messageProperties.getAdminUsersRefreshSuccess(),
        ((Paragraph) ReflectionTestUtils.getField(helper, "messageText")).getText());
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void manualRefreshReportsFailureAndCanBeRetried(boolean german) {
    LanguageChangeEvent.fire(testUi, german ? Locale.GERMAN : Locale.ENGLISH);
    Object previousUsers = ReflectionTestUtils.getField(userManagementSection, "users");
    DataAccessResourceFailureException failure =
        new DataAccessResourceFailureException("secret SELECT account data");
    when(userService.findAllUsers()).thenThrow(failure);

    Button refresh = (Button) ReflectionTestUtils.getField(userManagementSection, "refreshButton");
    refresh.click();

    assertNotification(messageProperties.getAdminUsersRefreshFailed());

    assertSame(previousUsers, ReflectionTestUtils.getField(userManagementSection, "users"));
    assertTrue(
        logs.list.stream()
            .anyMatch(event ->
                event.getThrowableProxy() != null
                    && event
                        .getThrowableProxy()
                        .getMessage()
                        .equals(failure.getClass().getName())));
    LanguageChangeEvent.fire(testUi, german ? Locale.ENGLISH : Locale.GERMAN);
    assertNotification(messageProperties.getAdminUsersRefreshFailed());

    doReturn(List.of()).when(userService).findAllUsers();
    refresh.click();
    Span notificationTitle =
        (Span) ReflectionTestUtils.getField(NotificationHelper.getInstance(), "titleText");

    assertEquals(messageProperties.getBaseSuccessTitle(), notificationTitle.getText());
    assertEquals(
        messageProperties.getAdminUsersRefreshSuccess(),
        ((Paragraph) ReflectionTestUtils.getField(NotificationHelper.getInstance(), "messageText"))
            .getText());
  }

  static Stream<Arguments> guards() {
    return Stream.of(false, true)
        .flatMap(german ->
            Stream.of("own-delete", "last-delete", "role", "disable", "remove-admin", "last-save")
                .map(guard -> Arguments.of(german, guard)));
  }

  @ParameterizedTest
  @MethodSource("guards")
  void preflightHintsAreDynamicInBothDirections(boolean german, String guard) {
    LanguageChangeEvent.fire(testUi, german ? Locale.GERMAN : Locale.ENGLISH);
    UserEntity testUserEntity = user(false);
    if (guard.equals("own-delete") || guard.equals("disable") || guard.equals("remove-admin")) {
      when(securityService.getCurrentUser()).thenReturn(Optional.of(testUserEntity));
    }
    if (guard.equals("last-delete")) {
      when(userService.canDeleteUser(any())).thenReturn(false);
    }
    if (guard.equals("role")) {
      when(roles.findByName(any())).thenReturn(Optional.empty());
    }
    if (guard.equals("disable")) {
      testUserEntity.setAdministrativelyBlocked(true);
    }
    if (guard.equals("remove-admin")) {
      testUserEntity.setRoleEntities(
          List.of(RoleEntity.builder().name(RoleType.ROLE_USER).build()));
    }
    if (guard.equals("last-save")) {
      when(userService.wouldRemoveLastEnabledSuperadmin(any(), anyBoolean(), any()))
          .thenReturn(true);
    }
    if (guard.endsWith("delete")) {
      ReflectionTestUtils.invokeMethod(userManagementSection, "deleteUser", testUserEntity);
    } else {
      submit(UserMutation.EDIT, testUserEntity);
    }
    String expected = guardText(guard);
    assertNotification(expected);
    LanguageChangeEvent.fire(testUi, german ? Locale.ENGLISH : Locale.GERMAN);

    assertNotEquals(expected, guardText(guard));
    assertNotification(guardText(guard));

    verify(userService, never()).updateAdminUser(any(), any(), any());
    verify(userService, never()).deleteUser(any());
  }

  private String guardText(String guard) {
    return switch (guard) {
      case "own-delete" -> messageProperties.getAdminUsersErrorDeleteOwnUser();
      case "last-delete" -> messageProperties.getAdminUsersErrorDeleteLastSuperadmin();
      case "role" -> messageProperties.getAdminUsersErrorRoleMissing();
      case "disable" -> messageProperties.getAdminUsersErrorDisableOwnUser();
      case "remove-admin" -> messageProperties.getAdminUsersErrorRemoveOwnAdminRole();
      default -> messageProperties.getAdminUsersErrorLastActiveSuperadmin();
    };
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void fieldMarkersSurviveLanguageChangesWithoutInlineTextAndClosedDialogsReleaseRefreshers(
      boolean german) {
    LanguageChangeEvent.fire(testUi, german ? Locale.GERMAN : Locale.ENGLISH);
    ReflectionTestUtils.invokeMethod(userManagementSection, "openDialog", user(false));
    Dialog dialog = dialog();
    TextField firstName =
        descendants(dialog)
            .filter(TextField.class::isInstance)
            .map(TextField.class::cast)
            .filter(
                field -> field.getLabel().equals(messageProperties.getAdminUsersFieldFirstName()))
            .findFirst()
            .orElseThrow();
    firstName.setValue(" ");
    assertFalse(firstName.isInvalid());
    Button save =
        descendants(dialog)
            .filter(Button.class::isInstance)
            .map(Button.class::cast)
            .filter(button -> button.getText().equals(messageProperties.getAdminUsersSave()))
            .findFirst()
            .orElseThrow();
    save.click();

    assertTrue(firstName.isInvalid());
    assertNull(firstName.getErrorMessage());
    assertNotification(messageProperties.getBaseValidationRequiredMessage());
    LanguageChangeEvent.fire(testUi, german ? Locale.ENGLISH : Locale.GERMAN);

    assertTrue(firstName.isInvalid());
    assertNull(firstName.getErrorMessage());
    assertNotification(messageProperties.getBaseValidationRequiredMessage());
    verify(userService, never()).updateAdminUser(any(), any(), any());
    dialog.close();

    assertTrue(
        ((List<?>) ReflectionTestUtils.getField(userManagementSection, "dialogTextRefreshActions"))
            .isEmpty());
  }

  static Stream<Arguments> preflightFailures() {
    return Stream.of(false, true)
        .flatMap(german -> Stream.of(false, true).map(deleting -> Arguments.of(german, deleting)));
  }

  @ParameterizedTest
  @MethodSource("preflightFailures")
  void unexpectedPreflightDatabaseFailuresAlsoUseGenericDynamicHints(
      boolean german, boolean deleting) {
    LanguageChangeEvent.fire(testUi, german ? Locale.GERMAN : Locale.ENGLISH);
    DataAccessResourceFailureException failure =
        new DataAccessResourceFailureException("secret SQL connection failure");
    if (deleting) {
      when(userService.canDeleteUser(any())).thenThrow(failure);
      ReflectionTestUtils.invokeMethod(userManagementSection, "deleteUser", user(false));
    } else {
      when(userService.wouldRemoveLastEnabledSuperadmin(any(), anyBoolean(), any()))
          .thenThrow(failure);
      submit(UserMutation.EDIT, user(false));
    }
    assertNotification(
        deleting
            ? messageProperties.getAdminUsersErrorDeleteFailed()
            : messageProperties.getAdminUsersErrorSaveFailed());
    LanguageChangeEvent.fire(testUi, german ? Locale.ENGLISH : Locale.GERMAN);
    assertNotification(
        deleting
            ? messageProperties.getAdminUsersErrorDeleteFailed()
            : messageProperties.getAdminUsersErrorSaveFailed());

    assertTrue(
        logs.list.stream()
            .anyMatch(event ->
                event.getThrowableProxy() != null
                    && event
                        .getThrowableProxy()
                        .getMessage()
                        .equals(failure.getClass().getName())));
  }

  static Stream<Arguments> emailChecks() {
    return Stream.of(false, true)
        .flatMap(german ->
            Stream.of(false, true)
                .flatMap(create ->
                    Stream.of("duplicate", "connection", "integrity", "unexpected")
                        .map(kind -> Arguments.of(german, create, kind))));
  }

  @ParameterizedTest
  @MethodSource("emailChecks")
  void emailValidationSeparatesDuplicatesFromTechnicalFailuresAndBlocksSaveInBothLanguages(
      boolean german, boolean create, String kind) {
    LanguageChangeEvent.fire(testUi, german ? Locale.GERMAN : Locale.ENGLISH);
    ReflectionTestUtils.invokeMethod(userManagementSection, "openDialog", user(create));
    Dialog dialog = dialog();
    if (create) {
      descendants(dialog)
          .filter(PasswordField.class::isInstance)
          .map(PasswordField.class::cast)
          .forEach(field -> field.setValue("Password!"));
    }
    EmailField email =
        descendants(dialog)
            .filter(EmailField.class::isInstance)
            .map(EmailField.class::cast)
            .findFirst()
            .orElseThrow();
    Button save =
        descendants(dialog)
            .filter(Button.class::isInstance)
            .map(Button.class::cast)
            .filter(button -> button.getText().equals(messageProperties.getAdminUsersSave()))
            .findFirst()
            .orElseThrow();
    boolean technical = !kind.equals("duplicate");
    RuntimeException failure =
        switch (kind) {
          case "connection" ->
              new DataAccessResourceFailureException("secret SELECT connection failure");
          case "integrity" -> new DataIntegrityViolationException("secret SQL integrity failure");
          default -> new IllegalStateException("secret SQL unexpected failure");
        };
    if (technical) {
      when(userService.emailExistsForOtherUser(anyString(), any())).thenThrow(failure);
    } else {
      when(userService.emailExistsForOtherUser(anyString(), any())).thenReturn(true);
    }
    email.setValue("other@example.com");

    assertFalse(email.isInvalid());
    assertTrue(save.isEnabled());
    verify(userService, never()).emailExistsForOtherUser(anyString(), any());
    save.click();

    assertTrue(email.isInvalid());
    assertNull(email.getErrorMessage());
    assertTrue(save.isEnabled());
    verify(userService, atLeastOnce())
        .emailExistsForOtherUser("other@example.com", create ? null : 2L);
    assertNotification(
        technical
            ? messageProperties.getAdminUsersErrorSaveFailed()
            : messageProperties.getBaseValidationEmailExistsMessage());
    Object notification =
        ReflectionTestUtils.getField(NotificationHelper.getInstance(), "currentNotification");
    LanguageChangeEvent.fire(testUi, german ? Locale.ENGLISH : Locale.GERMAN);

    assertSame(
        notification,
        ReflectionTestUtils.getField(NotificationHelper.getInstance(), "currentNotification"));
    assertNotification(
        technical
            ? messageProperties.getAdminUsersErrorSaveFailed()
            : messageProperties.getBaseValidationEmailExistsMessage());

    assertNull(email.getErrorMessage());
    assertTrue(email.isInvalid());
    assertTrue(save.isEnabled());
    verify(userService, never()).updatePassword(any(), any());
    verify(userService, never()).createAdminUser(any(), any());
    verify(userService, never()).updateAdminUser(any(), any(), any());
    if (technical) {
      assertTrue(
          logs.list.stream()
              .anyMatch(event ->
                  event.getThrowableProxy() != null
                      && event
                          .getThrowableProxy()
                          .getMessage()
                          .equals(failure.getClass().getName())));
    } else {
      assertTrue(logs.list.isEmpty());
    }
  }

  @ParameterizedTest
  @MethodSource("preflightFailures")
  void successfulRetryClearsTechnicalFieldErrorAndAllowsCreateOrEdit(
      boolean german, boolean create) {
    LanguageChangeEvent.fire(testUi, german ? Locale.GERMAN : Locale.ENGLISH);
    ReflectionTestUtils.invokeMethod(userManagementSection, "openDialog", user(create));
    Dialog dialog = dialog();
    if (create) {
      descendants(dialog)
          .filter(PasswordField.class::isInstance)
          .map(PasswordField.class::cast)
          .forEach(field -> field.setValue("Password!"));
    }
    EmailField email =
        descendants(dialog)
            .filter(EmailField.class::isInstance)
            .map(EmailField.class::cast)
            .findFirst()
            .orElseThrow();
    Button save =
        descendants(dialog)
            .filter(Button.class::isInstance)
            .map(Button.class::cast)
            .filter(button -> button.getText().equals(messageProperties.getAdminUsersSave()))
            .findFirst()
            .orElseThrow();
    when(userService.emailExistsForOtherUser(anyString(), any()))
        .thenThrow(new DataAccessResourceFailureException("secret SQL"));
    email.setValue("unavailable@example.com");
    save.click();

    assertTrue(email.isInvalid());
    assertTrue(save.isEnabled());
    doReturn(false).when(userService).emailExistsForOtherUser(anyString(), any());
    email.setValue("available@example.com");

    assertFalse(email.isInvalid());
    assertTrue(save.isEnabled());
    save.click();
    if (create) {
      verify(userService)
          .createAdminUser(
              argThat(edited -> edited.getEmail().equals("available@example.com")), any());
    } else {
      verify(userService)
          .updateAdminUser(
              argThat(edited -> edited.getEmail().equals("available@example.com")), eq(3L), any());
    }
    assertFalse(dialog.isOpened());
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void adminCreatedDisabledAccountIsNotEligibleForSelfVerification(boolean german) {
    LanguageChangeEvent.fire(testUi, german ? Locale.GERMAN : Locale.ENGLISH);
    ReflectionTestUtils.invokeMethod(userManagementSection, "openDialog", user(true));
    Dialog dialog = dialog();
    descendants(dialog)
        .filter(PasswordField.class::isInstance)
        .map(PasswordField.class::cast)
        .forEach(field -> field.setValue("Password!"));
    descendants(dialog)
        .filter(Switch.class::isInstance)
        .map(Switch.class::cast)
        .filter(field -> field.hasClassName("admin-user-blocked-switch"))
        .findFirst()
        .orElseThrow()
        .setValue(true);
    Button save =
        descendants(dialog)
            .filter(Button.class::isInstance)
            .map(Button.class::cast)
            .filter(button -> button.getText().equals(messageProperties.getAdminUsersSave()))
            .findFirst()
            .orElseThrow();

    assertTrue(save.isEnabled());
    save.click();

    verify(userService)
        .createAdminUser(
            argThat(edited -> !edited.isEnabled() && !edited.isVerificationPending()), any());
    assertFalse(dialog.isOpened());
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void invalidEmailFormatStillSkipsTheTechnicalCheckAfterAnEarlierFailure(boolean german) {
    LanguageChangeEvent.fire(testUi, german ? Locale.GERMAN : Locale.ENGLISH);
    ReflectionTestUtils.invokeMethod(userManagementSection, "openDialog", user(false));
    Dialog dialog = dialog();
    EmailField email =
        descendants(dialog)
            .filter(EmailField.class::isInstance)
            .map(EmailField.class::cast)
            .findFirst()
            .orElseThrow();
    when(userService.emailExistsForOtherUser(anyString(), any()))
        .thenThrow(new DataAccessResourceFailureException("secret SQL"));
    email.setValue("unavailable@example.com");
    Button save =
        descendants(dialog)
            .filter(Button.class::isInstance)
            .map(Button.class::cast)
            .filter(button -> button.getText().equals(messageProperties.getAdminUsersSave()))
            .findFirst()
            .orElseThrow();
    save.click();
    assertTrue(email.isInvalid());
    clearInvocations(userService);
    email.setValue("invalid");

    assertFalse(email.isInvalid());
    assertNull(email.getErrorMessage());
    verify(userService, never()).emailExistsForOtherUser(anyString(), any());
    save.click();
    assertTrue(email.isInvalid());
    assertNotification(messageProperties.getBaseValidationEmailInvalidMessage());
    verify(userService, never()).emailExistsForOtherUser(anyString(), any());

    verify(userService, never()).updateAdminUser(any(), any(), any());
  }

  @ParameterizedTest
  @MethodSource("preflightFailures")
  void technicalFailureFirstEncounteredOnSaveBlocksAnInitiallyValidForm(
      boolean german, boolean create) {
    LanguageChangeEvent.fire(testUi, german ? Locale.GERMAN : Locale.ENGLISH);
    ReflectionTestUtils.invokeMethod(userManagementSection, "openDialog", user(create));
    Dialog dialog = dialog();
    if (create) {
      descendants(dialog)
          .filter(PasswordField.class::isInstance)
          .map(PasswordField.class::cast)
          .forEach(field -> field.setValue("Password!"));
    }
    Button save =
        descendants(dialog)
            .filter(Button.class::isInstance)
            .map(Button.class::cast)
            .filter(button -> button.getText().equals(messageProperties.getAdminUsersSave()))
            .findFirst()
            .orElseThrow();

    assertTrue(save.isEnabled());
    when(userService.emailExistsForOtherUser(anyString(), any()))
        .thenThrow(new DataAccessResourceFailureException("secret SQL on save"));
    save.click();
    assertNotification(messageProperties.getAdminUsersErrorSaveFailed());

    assertTrue(save.isEnabled());
    assertTrue(dialog.isOpened());
    LanguageChangeEvent.fire(testUi, german ? Locale.ENGLISH : Locale.GERMAN);
    assertNotification(messageProperties.getAdminUsersErrorSaveFailed());
    EmailField email =
        descendants(dialog)
            .filter(EmailField.class::isInstance)
            .map(EmailField.class::cast)
            .findFirst()
            .orElseThrow();

    assertTrue(email.isInvalid());
    assertNull(email.getErrorMessage());
    verify(userService, never()).updatePassword(any(), any());
    verify(userService, never()).createAdminUser(any(), any());
    verify(userService, never()).updateAdminUser(any(), any(), any());
  }
}
