package de.derpeterson.app.views;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.page.History;
import com.vaadin.flow.component.page.Page;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.function.DeploymentConfiguration;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.Location;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Router;
import com.vaadin.flow.server.RouteRegistry;
import com.vaadin.flow.server.VaadinContext;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinServletService;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.startup.ApplicationRouteRegistry;
import de.derpeterson.app.config.AdminConfigGroup;
import de.derpeterson.app.config.AppRouteConstants;
import de.derpeterson.app.config.MailConfig;
import de.derpeterson.app.config.UploadLimits;
import de.derpeterson.app.helper.ui.NotificationHelper;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.model.SupportTicketEntity.Status;
import de.derpeterson.app.model.SupportTicketEntity.Type;
import de.derpeterson.app.model.UserEntity;
import de.derpeterson.app.model.enums.ConfigEntry;
import de.derpeterson.app.security.ExternalProviderSettings;
import de.derpeterson.app.security.MaintenanceService;
import de.derpeterson.app.security.SecurityService;
import de.derpeterson.app.service.AdminAccountMailService;
import de.derpeterson.app.service.AdminDashboardService;
import de.derpeterson.app.service.AdminDashboardService.Activity;
import de.derpeterson.app.service.AdminDashboardService.ActivityBucket;
import de.derpeterson.app.service.AdminDashboardService.Current;
import de.derpeterson.app.service.AdminDashboardService.Overview;
import de.derpeterson.app.service.AdminDashboardService.Period;
import de.derpeterson.app.service.ConfigService;
import de.derpeterson.app.service.EmailQueueCleanupService;
import de.derpeterson.app.service.EmailService;
import de.derpeterson.app.service.ExternalIdentityService;
import de.derpeterson.app.service.MessageAttachmentService;
import de.derpeterson.app.service.RoleService;
import de.derpeterson.app.service.SmtpHealthService;
import de.derpeterson.app.service.SupportTicketService;
import de.derpeterson.app.service.SupportTicketService.InstructionDelivery;
import de.derpeterson.app.service.SupportTicketService.Ticket;
import de.derpeterson.app.service.UserAvatarService;
import de.derpeterson.app.service.UserNotificationService;
import de.derpeterson.app.service.UserService;
import de.derpeterson.app.ui.components.PageContentLayout;
import de.derpeterson.app.ui.components.PageFrameComponent;
import de.derpeterson.app.ui.components.PageNavigationComponent;
import de.derpeterson.app.views.admin.AdminConfigurationSection;
import de.derpeterson.app.views.admin.AdminConfigurationSection.QueueTab;
import de.derpeterson.app.websocket.UserProfileBroadcaster;
import de.derpeterson.app.websocket.UserStatusBroadcaster;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.util.ReflectionTestUtils;

class AdminViewNavigationTest {
  private UI testUi;
  private SecurityService securityService;
  private HttpServletRequest mockHttpRequest;
  private AdminView adminView;
  private ConfigService configService;
  private UserAvatarService userAvatarService;
  private ExternalProviderSettings externalProviderSettings;

  @BeforeEach
  void setup() {
    // Der Konstruktor bindet die Vaadin-Interna direkt an dieselbe UI wie der Test.
    testUi = mock(UI.class, withSettings().useConstructor().defaultAnswer(CALLS_REAL_METHODS));
    UI.setCurrent(testUi);
    VaadinSession vaadinSession = mock(VaadinSession.class);
    when(vaadinSession.hasLock()).thenReturn(true);
    when(vaadinSession.getLocale()).thenReturn(Locale.GERMAN);
    VaadinSession.setCurrent(vaadinSession);
    testUi.getInternals().setSession(vaadinSession);
    var registry = new ApplicationRouteRegistry(mock(VaadinContext.class)) {};
    registry.setRoute(AppRouteConstants.ADMIN_ROUTE, AdminView.class, List.of());
    TestService service = mock(TestService.class);
    DeploymentConfiguration deploymentConfiguration = mock(DeploymentConfiguration.class);
    when(service.getDeploymentConfiguration()).thenReturn(deploymentConfiguration);
    when(service.getRouter()).thenReturn(new Router(registry));
    when(service.getRouteRegistry()).thenReturn(registry);
    when(vaadinSession.getService()).thenReturn(service);
    VaadinService.setCurrent(service);
    securityService = mock(SecurityService.class);
    mockHttpRequest = mock(HttpServletRequest.class);
    when(securityService.getAuthenticatedUser(mockHttpRequest))
        .thenReturn(
            Optional.of(
                User.withUsername("admin@example.test")
                    .password("unused")
                    .roles("SUPERADMIN", "ADMIN")
                    .build()));
    when(securityService.getCurrentUser(mockHttpRequest))
        .thenReturn(
            Optional.of(
                UserEntity.builder()
                    .id(1L)
                    .firstName("Admin")
                    .lastName("Test")
                    .email("admin@example.test")
                    .enabled(true)
                    .build()));
    configService = mock(ConfigService.class);
    when(configService.getString(any(ConfigEntry.class)))
        .thenAnswer(call -> ((ConfigEntry) call.getArgument(0)).getDefaultValueString());
    when(configService.getForAdministration(any(ConfigEntry.class)))
        .thenAnswer(call -> ((ConfigEntry) call.getArgument(0)).getDefaultValueString());
    userAvatarService = mock(UserAvatarService.class);
    when(userAvatarService.events()).thenReturn(new UserProfileBroadcaster());
    adminView = createView();
  }

  private AdminView createView() {
    AdminDashboardService adminDashboardService = mock(AdminDashboardService.class);
    LocalDate sampleDate = LocalDate.of(2026, 11, 22);
    when(adminDashboardService.loadOverview(any(), eq(Period.THIRTY_DAYS)))
        .thenReturn(
            new Overview(
                new Current(2, 0, 1, 0, 0, 0, 0),
                new Activity(List.of(new ActivityBucket(sampleDate, sampleDate, 1, 0)), false)));
    AdminView created =
        new AdminView(
            new MessageProperties(new CustomI18NProvider()),
            securityService,
            configService,
            new MaintenanceService(configService),
            mock(EmailService.class),
            mock(UserService.class),
            mock(RoleService.class),
            mockHttpRequest,
            new UserStatusBroadcaster(),
            userAvatarService,
            mock(ExternalIdentityService.class),
            adminDashboardService,
            new SmtpHealthService(
                mock(MailConfig.class),
                configService,
                new MaintenanceService(configService),
                mock(TaskScheduler.class)));
    externalProviderSettings = mock(ExternalProviderSettings.class);
    when(externalProviderSettings.load(any()))
        .thenAnswer(call ->
            new ExternalProviderSettings.Settings(
                call.getArgument(0), "", false, false, "own-version"));
    de.derpeterson.app.security.mfa.TwoFactorAuthorization factor =
        mock(de.derpeterson.app.security.mfa.TwoFactorAuthorization.class);
    created.configureExternalProviders(externalProviderSettings, factor);
    de.derpeterson.app.security.mfa.TwoFactorPolicies policies =
        mock(de.derpeterson.app.security.mfa.TwoFactorPolicies.class);
    when(policies.load())
        .thenReturn(
            new de.derpeterson.app.security.mfa.TwoFactorPolicies.Snapshot(
                -1, de.derpeterson.app.security.mfa.TwoFactorPolicy.defaults()));
    created.configureTwoFactor(policies, factor);
    return created;
  }

  @AfterEach
  void cleanup() {
    if (adminView.isAttached()) {
      testUi.remove(adminView);
    }
    NotificationHelper.getInstance().closeAndClearAllNotifications();
    UI.setCurrent(null);
    VaadinSession.setCurrent(null);
    VaadinService.setCurrent(null);
  }

  private BeforeEnterEvent enter(String query) {
    BeforeEnterEvent beforeEnterEvent = mock(BeforeEnterEvent.class);
    when(beforeEnterEvent.getLocation())
        .thenReturn(new Location(AppRouteConstants.ADMIN_ROUTE + query));
    adminView.beforeEnter(beforeEnterEvent);
    return beforeEnterEvent;
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "?section=support&ticket=10001",
        "?ticket=10001&section=support",
        "?section=support&tab=recovery&ticket=10001",
        "?ticket=10001&tab=recovery&section=support"
      })
  void ticketLinkSelectsOnlyItsMatchingVisibleTicketRegardlessOfParameterOrder(String query) {
    SupportTicketService mockSupportTicketService = mock(SupportTicketService.class);
    Ticket ticket =
        new Ticket(
            1L,
            0L,
            "Request",
            Type.RECOVERY,
            Status.OPEN,
            Instant.EPOCH,
            Instant.EPOCH,
            null,
            null,
            new InstructionDelivery(null, false),
            false,
            0L,
            false,
            false,
            null,
            false);
    when(mockSupportTicketService.findForAdministration(eq(mockHttpRequest), any()))
        .thenAnswer(call -> "10001".equals(call.getArgument(1)) ? ticket : null);
    when(mockSupportTicketService.loadTicketInbox(eq(mockHttpRequest), any(), any()))
        .thenAnswer(call -> {
          Long selected = call.getArgument(1);
          return new SupportTicketService.LiveView(
              1L,
              List.of(ticket),
              ticket.id().equals(selected) ? ticket : null,
              List.of(),
              null,
              1,
              0,
              10);
        });
    adminView.configureSupport(mockSupportTicketService, null);
    enter(query);
    Component support =
        (Component) ReflectionTestUtils.getField(adminView, "supportTicketsComponent");
    Grid<?> grid = (Grid<?>) ReflectionTestUtils.getField(support, "ticketGrid");

    assertEquals(List.of(ticket), List.copyOf(grid.getSelectedItems()));
    Tabs categories = (Tabs) ReflectionTestUtils.getField(support, "ticketCategories");

    assertEquals(query.contains("tab=recovery") ? 1 : 0, categories.getSelectedIndex());

    enter("?section=support&tab=recovery");

    assertTrue(grid.getSelectedItems().isEmpty());
    assertEquals(1, categories.getSelectedIndex());

    enter("?section=support&tab=unknown&ticket=10001");

    assertEquals(List.of(ticket), List.copyOf(grid.getSelectedItems()));
    assertEquals(0, categories.getSelectedIndex());

    enter("?section=support&ticket=99999");

    assertTrue(grid.getSelectedItems().isEmpty());
    assertEquals("SUPPORT", getActiveAdminSectionName());
  }

  @Test
  void sharedFrameKeepsHeadingAndNavigationInContentAndClosesMobileNavigationOnSelection() {
    assertInstanceOf(PageFrameComponent.class, adminView.getContent());
    PageContentLayout page =
        (PageContentLayout) ReflectionTestUtils.getField(adminView, "adminPageContentLayout");
    Component heading = (Component) ReflectionTestUtils.getField(adminView, "adminHeadingDiv");

    assertSame(page, heading.getParent().orElseThrow());
    assertFalse(heading.getElement().hasAttribute("slot"));
    Button toggle = (Button) ReflectionTestUtils.getField(adminView, "accountNavigationToggle");

    assertEquals("admin-sidebar", toggle.getElement().getAttribute("aria-controls"));
    toggle.click();

    assertTrue(page.hasClassName("account-navigation-open"));
    assertEquals("true", toggle.getElement().getAttribute("aria-expanded"));
    enter("?section=mail_test");

    assertFalse(page.hasClassName("account-navigation-open"));
    assertEquals("false", toggle.getElement().getAttribute("aria-expanded"));
  }

  @Test
  void notificationsNavigationIsHiddenAndDirectUrlFallsBackForOrdinaryAdmin() {
    UserNotificationService notifications =
        mock(de.derpeterson.app.service.UserNotificationService.class);
    adminView.configureAdminNotifications(notifications, null, null);
    enter("?section=notifications");

    assertFalse((getNotificationsNavItem()).isVisible());
    assertEquals("DASHBOARD", getActiveAdminSectionName());
    verify(notifications, never()).targets(any());
  }

  @Test
  void superadminCanOpenNotificationsAndRefreshUsesTheSameSection() {
    UserNotificationService notifications =
        mock(de.derpeterson.app.service.UserNotificationService.class);
    when(notifications.canSend(any())).thenReturn(true);
    when(notifications.targets(any())).thenReturn(List.of());
    when(notifications.sent(any(), eq(0), eq(5)))
        .thenReturn(org.springframework.data.domain.Page.empty());
    MessageAttachmentService images = mock(MessageAttachmentService.class);
    when(images.imageUploadLimit()).thenReturn(5 * UploadLimits.BYTES_PER_MB);
    when(images.fileUploadLimit()).thenReturn(5 * UploadLimits.BYTES_PER_MB);
    when(images.startDraft(any()))
        .thenReturn(
            new MessageAttachmentService.Draft(
                java.util.UUID.randomUUID(), 1L, java.util.UUID.randomUUID()));
    try (AnnotationConfigApplicationContext context =
        new org.springframework.context.annotation.AnnotationConfigApplicationContext()) {
      context.registerBean(
          de.derpeterson.app.service.UserNotificationService.class, () -> notifications);
      context.registerBean(MessageAttachmentService.class, () -> images);
      context.registerBean(
          de.derpeterson.app.service.AttachmentCleanupService.class,
          () -> mock(de.derpeterson.app.service.AttachmentCleanupService.class));
      context.registerBean(ExternalProviderSettings.class, () -> externalProviderSettings);
      context.registerBean(
          AdminAccountMailService.class, () -> mock(AdminAccountMailService.class));
      context.registerBean(
          de.derpeterson.app.service.EmailQueueCleanupService.class,
          () -> mock(de.derpeterson.app.service.EmailQueueCleanupService.class));
      context.registerBean(
          de.derpeterson.app.security.mfa.TwoFactorAuthorization.class,
          () -> mock(de.derpeterson.app.security.mfa.TwoFactorAuthorization.class));
      context.registerBean(
          de.derpeterson.app.security.mfa.TwoFactorPolicies.class,
          () -> mock(de.derpeterson.app.security.mfa.TwoFactorPolicies.class));
      context.registerBean(
          de.derpeterson.app.service.SupportTicketService.class,
          () -> mock(de.derpeterson.app.service.SupportTicketService.class));
      context.refresh();
      context.getAutowireCapableBeanFactory().autowireBean(adminView);
    }
    enter("?section=notifications");

    assertEquals("NOTIFICATIONS", getActiveAdminSectionName());
    assertTrue((getNotificationsNavItem()).isVisible());
    when(notifications.canSend(any())).thenReturn(false);
    enter("?section=notifications");

    assertEquals("DASHBOARD", getActiveAdminSectionName());
  }

  @ParameterizedTest
  @CsvSource({
    "'', dashboardSection, dashboardNavItem",
    "?section=dashboard, dashboardSection, dashboardNavItem",
    "?section=user_management, userManagementSection, userManagementNavItem",
    "?section=mail_test, mailTestSection, mailTestNavItem",
    "?section=unknown, dashboardSection, dashboardNavItem",
    "?section=, dashboardSection, dashboardNavItem",
    "?section=mail_test&section=user_management, dashboardSection, dashboardNavItem"
  })
  void urlsSelectExactlyOnePanelAndItsNavigationItem(String query, String section, String item) {
    enter(query);
    VerticalLayout layout = getAdminSectionContentLayout();

    assertEquals(1, layout.getComponentCount());
    assertSame(ReflectionTestUtils.getField(adminView, section), layout.getComponentAt(0));
    SideNavItem nav = (SideNavItem) ReflectionTestUtils.getField(adminView, item);

    assertEquals("page", nav.getElement().getAttribute("aria-current"));
  }

  @Test
  void dashboardKeepsItsPageTitleAndDescriptionOutsideTheMetricCards() {
    enter("?section=dashboard");
    Component pageHeading = (Component) ReflectionTestUtils.getField(adminView, "adminHeadingDiv");
    Component sectionHeader = pageHeading.getChildren().findFirst().orElseThrow();
    H1 titleHeading =
        sectionHeader
            .getChildren()
            .filter(H1.class::isInstance)
            .map(H1.class::cast)
            .findFirst()
            .orElseThrow();
    List<Component> titleParts = titleHeading.getChildren().toList();
    Span titleSpan = assertInstanceOf(Span.class, titleParts.getFirst());
    Span accentSpan = assertInstanceOf(Span.class, titleParts.getLast());
    Span descriptionSpan =
        sectionHeader
            .getChildren()
            .filter(Span.class::isInstance)
            .map(Span.class::cast)
            .findFirst()
            .orElseThrow();

    assertEquals("Dashboard", titleSpan.getText());
    assertFalse(titleSpan.hasClassName("admin-dashboard-caption"));
    assertEquals(".", accentSpan.getText());
    assertTrue(descriptionSpan.isVisible());
    assertEquals("Ihr Einstieg in die Administration.", descriptionSpan.getText());
  }

  @ParameterizedTest
  @EnumSource(AdminConfigGroup.class)
  void everyConfigurationGroupCanBeOpenedByDirectLink(AdminConfigGroup group) {
    enter("?section=configuration&group=" + group.name().toLowerCase(Locale.ROOT));

    assertEquals(group, ReflectionTestUtils.getField(adminView, "activeConfigurationGroup"));
    Object section = ReflectionTestUtils.getField(adminView, "configurationSection");
    if (group == AdminConfigGroup.EXTERNAL_LOGIN) {
      VerticalLayout layout = getAdminSectionContentLayout();

      assertSame(
          ReflectionTestUtils.getField(adminView, "externalProviderSettingsSection"),
          layout.getComponentAt(0));
      verify(externalProviderSettings).load("google");
      verify(externalProviderSettings).load("microsoft");
    } else if (group == AdminConfigGroup.TWO_FACTOR) {
      VerticalLayout layout = getAdminSectionContentLayout();

      assertSame(
          ReflectionTestUtils.getField(adminView, "twoFactorSection"), layout.getComponentAt(0));
    } else {
      assertEquals(group, ReflectionTestUtils.getField(section, "selectedGroup"));
    }
    SideNavItem parent =
        (SideNavItem) ReflectionTestUtils.getField(adminView, "configurationNavItem");

    assertTrue(parent.isExpanded());
    Map<?, ?> items =
        (Map<?, ?>) ReflectionTestUtils.getField(adminView, "configurationSubmenuNavItems");

    assertEquals(
        "page", ((SideNavItem) items.get(group)).getElement().getAttribute("aria-current"));
  }

  @Test
  void providerConfigurationAndGeneralConfigurationKeepTheirOwnHeadingsWhenSwitchingBack() {
    enter("?section=configuration&group=general");
    Component heading = (Component) ReflectionTestUtils.getField(adminView, "adminHeadingDiv");
    Component general = heading.getChildren().findFirst().orElseThrow();
    enter("?section=configuration&group=external_login");
    Component external = heading.getChildren().findFirst().orElseThrow();

    assertNotSame(general, external);
    enter("?section=configuration&group=general");

    assertSame(general, heading.getChildren().findFirst().orElseThrow());
    enter("?section=configuration&group=external_login");

    assertSame(external, heading.getChildren().findFirst().orElseThrow());

    enter("?section=configuration&group=account_management");
    assertSame(general, heading.getChildren().findFirst().orElseThrow());
    enter("?section=configuration&group=security");
    assertSame(general, heading.getChildren().findFirst().orElseThrow());
  }

  @Test
  void normalAdminCannotOpenAccountManagementByDirectLink() {
    when(securityService.getAuthenticatedUser(mockHttpRequest))
        .thenReturn(
            Optional.of(
                User.withUsername("admin@example.test").password("unused").roles("ADMIN").build()));

    enter("?section=configuration&group=account_management");

    assertEquals(
        AdminConfigGroup.GENERAL,
        ReflectionTestUtils.getField(adminView, "activeConfigurationGroup"));
    Map<?, ?> configurationNavItems =
        (Map<?, ?>) ReflectionTestUtils.getField(adminView, "configurationSubmenuNavItems");
    SideNavItem accountManagementNavItem =
        (SideNavItem) configurationNavItems.get(AdminConfigGroup.ACCOUNT_MANAGEMENT);
    assertFalse(accountManagementNavItem.isVisible());
  }

  @ParameterizedTest
  @CsvSource({"''", "&group=unknown", "&group=", "&group=security&group=smtp"})
  void missingOrInvalidGroupDoesNotReuseThePreviouslyOpenedGroup(String suffix) {
    enter("?section=configuration&group=security");
    enter("?section=configuration" + suffix);

    assertEquals(
        AdminConfigGroup.GENERAL,
        ReflectionTestUtils.getField(adminView, "activeConfigurationGroup"));
  }

  @ParameterizedTest
  @CsvSource({"general, GENERAL", "assistants, ASSISTANTS", "ASSISTANTS, ASSISTANTS"})
  void queueDirectLinksRestoreTheRequestedTab(String tabParameter, QueueTab expectedQueueTab) {
    configureQueueCleanup(true);
    String queueQuery = "?section=configuration&group=queue&tab=" + tabParameter;
    enter(queueQuery);

    assertEquals(expectedQueueTab, getConfigurationSection().getSelectedQueueTab());
    enter("?section=configuration&group=security");
    enter(queueQuery);

    assertEquals(expectedQueueTab, getConfigurationSection().getSelectedQueueTab());
  }

  @ParameterizedTest
  @ValueSource(strings = {"general", "assistants"})
  void freshQueueViewSynchronizesTheUrlAfterBeingAttached(String tabParameter) {
    configureQueueCleanup(true);
    enter("?section=configuration&group=queue&tab=" + tabParameter);

    // Bei einem frischen Seitenaufruf läuft beforeEnter vor dem Einhängen in die UI.
    History browserHistory = attachViewWithMockHistory();

    assertQueueTabLocation(browserHistory, tabParameter);
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "&tab=", "&tab=unknown", "&tab=assistants&tab=general"})
  void invalidQueueTabDoesNotReuseThePreviouslySelectedAssistantsTab(String tabSuffix) {
    configureQueueCleanup(true);
    enter("?section=configuration&group=queue&tab=assistants");

    enter("?section=configuration&group=queue" + tabSuffix);

    assertEquals(QueueTab.GENERAL, getConfigurationSection().getSelectedQueueTab());
  }

  @Test
  void ordinaryAdminCannotRestoreTheAssistantsTabAndReceivesTheGeneralTabUrl() {
    when(securityService.getAuthenticatedUser(mockHttpRequest))
        .thenReturn(
            Optional.of(
                User.withUsername("admin@example.test").password("unused").roles("ADMIN").build()));
    configureQueueCleanup(false);
    History browserHistory = attachViewWithMockHistory();

    enter("?section=configuration&group=queue&tab=assistants");

    assertEquals(QueueTab.GENERAL, getConfigurationSection().getSelectedQueueTab());
    assertQueueTabLocation(browserHistory, "general");
  }

  @Test
  void changingQueueTabsUpdatesTheUrlWithoutNavigationOrReloadingDrafts() {
    configureQueueCleanup(true);
    History browserHistory = attachViewWithMockHistory();
    enter("?section=configuration&group=queue&tab=general");
    clearInvocations(browserHistory, configService);
    Map<?, ?> configInputs =
        (Map<?, ?>) ReflectionTestUtils.getField(getConfigurationSection(), "configInputs");
    IntegerField queueCapacityIntegerField =
        (IntegerField) configInputs.get(ConfigEntry.EMAIL_QUEUE_CAPACITY);
    queueCapacityIntegerField.setValue(73);
    TabSheet queueTabSheet =
        (TabSheet) ReflectionTestUtils.getField(getConfigurationSection(), "queueTabSheet");

    queueTabSheet.setSelectedIndex(1);

    assertQueueTabLocation(browserHistory, "assistants");
    assertEquals(73, queueCapacityIntegerField.getValue());
    assertTrue(getConfigurationSection().hasUnsavedChanges());
    verify(configService, never()).getForAdministration(any(ConfigEntry.class));
    verify(testUi, never()).navigate(eq(AdminView.class), any(QueryParameters.class));

    clearInvocations(browserHistory);
    queueTabSheet.setSelectedIndex(0);

    assertQueueTabLocation(browserHistory, "general");
    assertEquals(73, queueCapacityIntegerField.getValue());
  }

  @Test
  void restoringQueueTabDoesNotTemporarilyReplaceTheUrlWithThePreviousTab() {
    configureQueueCleanup(true);
    History browserHistory = attachViewWithMockHistory();
    enter("?section=configuration&group=queue&tab=assistants");

    assertQueueTabLocation(browserHistory, "assistants");
    clearInvocations(browserHistory);
    enter("?section=configuration&group=queue&tab=general");

    assertQueueTabLocation(browserHistory, "general");
  }

  @Test
  void queueTabChangesDoNotRewriteOtherConfigurationGroupUrls() {
    configureQueueCleanup(true);
    History browserHistory = attachViewWithMockHistory();
    enter("?section=configuration&group=security");

    getConfigurationSection().selectQueueTab(QueueTab.ASSISTANTS);

    verify(browserHistory, never()).replaceState(isNull(), any(Location.class));
    assertEquals(
        AdminConfigGroup.SECURITY,
        ReflectionTestUtils.getField(adminView, "activeConfigurationGroup"));
  }

  private void configureQueueCleanup(boolean canManageCleanup) {
    EmailQueueCleanupService emailQueueCleanupService = mock(EmailQueueCleanupService.class);
    when(emailQueueCleanupService.canManageCleanup()).thenReturn(canManageCleanup);
    adminView.configureMailQueueCleanup(emailQueueCleanupService);
  }

  private AdminConfigurationSection getConfigurationSection() {
    return (AdminConfigurationSection)
        ReflectionTestUtils.getField(adminView, "configurationSection");
  }

  private History attachViewWithMockHistory() {
    History browserHistory = mock(History.class);
    Page browserPage = spy(testUi.getPage());
    doReturn(browserHistory).when(browserPage).getHistory();
    doReturn(browserPage).when(testUi).getPage();
    testUi.add(adminView);
    return browserHistory;
  }

  private void assertQueueTabLocation(History browserHistory, String expectedTabParameter) {
    ArgumentCaptor<Location> queueLocationCaptor = ArgumentCaptor.forClass(Location.class);
    verify(browserHistory).replaceState(isNull(), queueLocationCaptor.capture());
    Location queueLocation = queueLocationCaptor.getValue();

    assertEquals(AppRouteConstants.ADMIN_ROUTE, queueLocation.getPath());
    assertEquals(
        Map.of(
            "section", List.of("configuration"),
            "group", List.of("queue"),
            "tab", List.of(expectedTabParameter)),
        queueLocation.getQueryParameters().getParameters());
  }

  @Test
  void menuSelectionUsesFlowNavigationWithTheSameParametersAsTheLink() {
    doReturn(Optional.of(adminView))
        .when(testUi)
        .navigate(eq(AdminView.class), any(QueryParameters.class));
    PageNavigationComponent navigation =
        (PageNavigationComponent)
            ReflectionTestUtils.getField(adminView, "adminPageNavigationComponent");
    Map<?, ?> items =
        (Map<?, ?>) ReflectionTestUtils.getField(adminView, "configurationSubmenuNavItems");
    SideNavItem item = (SideNavItem) items.get(AdminConfigGroup.SECURITY);
    navigation.activate(item);

    verify(testUi)
        .navigate(
            AdminView.class,
            QueryParameters.simple(Map.of("section", "configuration", "group", "security")));
  }

  @Test
  void restoringTheUrlDoesNotBypassTheExistingAccessCheck() {
    when(securityService.getAuthenticatedUser(mockHttpRequest)).thenReturn(Optional.empty());
    BeforeEnterEvent beforeEnterEvent = mock(BeforeEnterEvent.class);
    when(beforeEnterEvent.hasForwardTarget()).thenReturn(true);
    adminView.beforeEnter(beforeEnterEvent);

    verify(beforeEnterEvent).forwardTo(LoginView.class);
    verify(beforeEnterEvent, never()).getLocation();
  }

  @Test
  void requestWithoutCurrentUserIsForwardedWithoutBuildingAnAnonymousUserMenu() {
    when(securityService.getCurrentUser(mockHttpRequest)).thenReturn(Optional.empty());
    when(securityService.getAuthenticatedUser(mockHttpRequest)).thenReturn(Optional.empty());
    AdminView anonymous = createView();

    assertNull(ReflectionTestUtils.getField(anonymous, "userPopoverMenu"));
    assertNull(ReflectionTestUtils.getField(anonymous, "userIconButton"));
    BeforeEnterEvent beforeEnterEvent = mock(BeforeEnterEvent.class);
    when(beforeEnterEvent.hasForwardTarget()).thenReturn(true);
    anonymous.beforeEnter(beforeEnterEvent);

    verify(beforeEnterEvent).forwardTo(LoginView.class);
  }

  public static class TestService extends VaadinServletService {
    @Override
    public RouteRegistry getRouteRegistry() {
      return super.getRouteRegistry();
    }
  }

  private String getActiveAdminSectionName() {
    return ReflectionTestUtils.getField(adminView, "activeAdminSection").toString();
  }

  private VerticalLayout getAdminSectionContentLayout() {
    return (VerticalLayout) ReflectionTestUtils.getField(adminView, "adminSectionContentLayout");
  }

  private SideNavItem getNotificationsNavItem() {
    return (SideNavItem) ReflectionTestUtils.getField(adminView, "notificationsNavItem");
  }
}
