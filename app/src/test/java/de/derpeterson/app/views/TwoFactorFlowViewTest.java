package de.derpeterson.app.views;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.flowingcode.vaadin.addons.otpfield.OtpCompleteEvent;
import com.flowingcode.vaadin.addons.otpfield.OtpField;
import com.vaadin.flow.component.AbstractField.ComponentValueChangeEvent;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.PollEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.CheckboxGroup;
import com.vaadin.flow.component.checkbox.Switch;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.SvgIcon;
import com.vaadin.flow.component.masterdetaillayout.MasterDetailLayout;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.shared.Tooltip;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.virtuallist.VirtualList;
import com.vaadin.flow.data.provider.Query;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.function.DeploymentConfiguration;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.Location;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinSession;
import de.derpeterson.app.ComponentTestTree;
import de.derpeterson.app.helper.ui.NotificationHelper;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.model.SupportReplyEntity;
import de.derpeterson.app.model.SupportTicketEntity.Status;
import de.derpeterson.app.model.SupportTicketEntity.Type;
import de.derpeterson.app.model.TwoFactorChallengeEntity.Kind;
import de.derpeterson.app.model.TwoFactorChallengeEntity.SetupProof;
import de.derpeterson.app.model.UserEntity;
import de.derpeterson.app.model.enums.ConfigEntry;
import de.derpeterson.app.model.enums.RoleType;
import de.derpeterson.app.security.ExternalLoginFlow;
import de.derpeterson.app.security.ExternalProviderSettings;
import de.derpeterson.app.security.SecurityService;
import de.derpeterson.app.security.TwoFactorFlow;
import de.derpeterson.app.security.mfa.TwoFactorAuthorization;
import de.derpeterson.app.security.mfa.TwoFactorEnrollment;
import de.derpeterson.app.service.ConfigService;
import de.derpeterson.app.service.ExternalIdentityService;
import de.derpeterson.app.service.MessageAttachmentService;
import de.derpeterson.app.service.SupportTicketFilter.Assignment;
import de.derpeterson.app.service.SupportTicketFilter.Reading;
import de.derpeterson.app.service.SupportTicketService;
import de.derpeterson.app.service.SupportTicketService.InstructionDelivery;
import de.derpeterson.app.service.SupportTicketService.Reply;
import de.derpeterson.app.service.SupportTicketService.ReplyAuthor;
import de.derpeterson.app.service.SupportTicketService.Ticket;
import de.derpeterson.app.service.SupportTicketService.UserIdentity;
import de.derpeterson.app.ui.components.AccountPanelComponent;
import de.derpeterson.app.ui.components.AppIcon;
import de.derpeterson.app.ui.components.CosmosCssClasses;
import de.derpeterson.app.ui.components.CosmosRichTextEditor;
import de.derpeterson.app.ui.components.CosmosSegmentedTabs;
import de.derpeterson.app.ui.components.MessageAttachmentEditor;
import de.derpeterson.app.ui.components.OverlayUserIcon;
import de.derpeterson.app.ui.components.RecoveryCodeDownload;
import de.derpeterson.app.ui.components.RecoveryInstructionsComponent;
import de.derpeterson.app.ui.components.SupportTicketFilterPanel;
import de.derpeterson.app.ui.components.SupportTicketsComponent;
import de.derpeterson.app.ui.components.SupportTicketsComponent.Category;
import de.derpeterson.app.ui.components.SupportTicketsComponent.NavigationState;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.util.ReflectionTestUtils;

class TwoFactorFlowViewTest {
  @ParameterizedTest
  @CsvSource({"de,false", "en,false", "de,true", "en,true"})
  void watchingShowsADismissibleNoticeAndSwitchingOffClosesOnlyThatNotice(
      String language, boolean dismissBeforeSwitchingOff) {
    openTwoFactorPage(language, false);
    SupportTicketService ticketService = mock(SupportTicketService.class);
    List<Ticket> visibleTickets = new ArrayList<>(List.of(watchableTicket(false)));
    stubInbox(ticketService, visibleTickets);
    when(ticketService.administratorId(mockHttpRequest)).thenReturn(9L);
    doAnswer(
            call -> {
              visibleTickets.set(0, watchableTicket(call.getArgument(2)));
              return null;
            })
        .when(ticketService)
        .setSubscription(eq(mockHttpRequest), eq(1L), anyBoolean());
    SupportTicketsComponent ticketsComponent =
        new SupportTicketsComponent(messageProperties, ticketService, mockHttpRequest, true);
    ticketsComponent.openTicket("10001");

    Switch watchSwitch =
        assertInstanceOf(Switch.class, find(ticketsComponent, "support-subscription"));
    assertTrue(watchSwitch.isVisible());
    NotificationHelper notificationHelper = NotificationHelper.getInstance();
    changeWatchSwitchFromClient(watchSwitch, true);
    Notification watchNotice =
        assertInstanceOf(
            Notification.class,
            ReflectionTestUtils.getField(notificationHelper, "currentNotification"));

    verify(ticketService).setSubscription(mockHttpRequest, 1L, true);
    assertTrue(watchSwitch.getValue());
    assertTrue(watchNotice.isOpened());
    assertEquals(0, watchNotice.getDuration());
    assertTrue(
        watchNotice
            .getElement()
            .getTextRecursively()
            .contains(messageProperties.getSupportSubscriptionEnabled()));
    assertTicketValidationMessage(messageProperties.getSupportSubscriptionEnabledInfo());
    assertEquals(
        messageProperties.getSupportSubscriptionHint(),
        Tooltip.forComponent(watchSwitch).getText());

    Notification otherNotice = null;
    if (dismissBeforeSwitchingOff) {
      Button closeButton =
          assertInstanceOf(
              Button.class, ReflectionTestUtils.getField(notificationHelper, "closeButton"));
      closeButton.click();

      assertFalse(watchNotice.isOpened());
      assertTrue(watchSwitch.getValue());
      verify(ticketService, never()).setSubscription(mockHttpRequest, 1L, false);
      otherNotice =
          notificationHelper.showTextNotification(
              null,
              messageProperties::getSupportRefreshed,
              0,
              NotificationHelper.NotificationType.NORMAL);
    }

    changeWatchSwitchFromClient(watchSwitch, false);

    verify(ticketService).setSubscription(mockHttpRequest, 1L, false);
    assertFalse(watchSwitch.getValue());
    assertFalse(watchNotice.isOpened());
    if (otherNotice != null) {
      assertTrue(otherNotice.isOpened());
    }
  }

  private void changeWatchSwitchFromClient(Switch watchSwitch, boolean watching) {
    boolean previouslyWatching = watchSwitch.getValue();
    watchSwitch.setValue(watching);
    ComponentUtil.fireEvent(
        watchSwitch,
        new ComponentValueChangeEvent<>(watchSwitch, watchSwitch, previouslyWatching, true));
  }

  private Ticket watchableTicket(boolean subscribed) {
    return new Ticket(
        1L,
        0L,
        "Request",
        Type.RECOVERY,
        Status.IN_PROGRESS,
        Instant.EPOCH,
        Instant.EPOCH,
        9L,
        new UserIdentity("Alex", "Beispiel", "alex@example.test"),
        new InstructionDelivery(null, false),
        false,
        0,
        subscribed,
        true,
        null,
        false);
  }

  @ParameterizedTest
  @CsvSource({
    "de,false,false,false", "en,false,false,false",
    "de,true,false,false", "en,true,false,false",
    "de,false,true,false", "en,false,true,false",
    "de,true,true,false", "en,true,true,false",
    "de,false,false,true", "en,false,false,true",
    "de,true,false,true", "en,true,false,true"
  })
  @SuppressWarnings("unchecked")
  void instructionsExplainTemporaryMailAndCooldownBlocks(
      String language, boolean cooldownActive, boolean developmentAccount, boolean emailPending) {
    openTwoFactorPage(language, false);
    SupportTicketService ticketService = mock(SupportTicketService.class);
    Ticket baseTicket = filterTicket(1L, Status.IN_PROGRESS, 9L);
    Ticket ticket =
        new Ticket(
            baseTicket.id(),
            baseTicket.version(),
            baseTicket.subject(),
            baseTicket.type(),
            baseTicket.status(),
            baseTicket.updatedAt(),
            baseTicket.createdAt(),
            baseTicket.assignee(),
            baseTicket.assigneeIdentity(),
            new InstructionDelivery(
                cooldownActive ? Instant.now().plusSeconds(60) : null, emailPending),
            developmentAccount,
            baseTicket.unreadMessages(),
            baseTicket.subscribed(),
            baseTicket.subscriptionAllowed(),
            baseTicket.requesterIdentity(),
            false);
    stubInbox(ticketService, List.of(ticket));
    when(ticketService.administratorId(mockHttpRequest)).thenReturn(9L);
    SupportTicketsComponent ticketsComponent =
        new SupportTicketsComponent(
            new MessageProperties(new CustomI18NProvider()), ticketService, mockHttpRequest, true);
    ((Grid<Ticket>) find(ticketsComponent, "support-ticket-grid"))
        .asSingleSelect()
        .setValue(ticket);
    ticketsComponent.refreshTicketWorkspace();
    Button instructionsButton = (Button) find(ticketsComponent, "support-instructions");
    assertTrue(instructionsButton.isVisible());
    assertEquals(!cooldownActive && !emailPending, instructionsButton.isEnabled());
    assertEquals(
        emailPending
            ? messageProperties.getSupportInstructionsPending()
            : cooldownActive ? messageProperties.getSupportInstructionsCooldown() : "",
        Tooltip.forComponent(find(ticketsComponent, "support-instructions-target")).getText());
    assertTrue(find(ticketsComponent, "support-add-reply").isVisible());
    if (!cooldownActive && !emailPending) {
      instructionsButton.click();
      ConfirmDialog previewDialog =
          (ConfirmDialog) find(ticketsComponent, "support-instruction-preview");
      assertTrue(previewDialog.isOpened());
      assertTrue(
          previewDialog
              .getElement()
              .getTextRecursively()
              .contains(
                  developmentAccount
                      ? messageProperties.getSupportInstructionsTicketDescription()
                      : messageProperties.getSupportInstructionsEmailDescription()));
      assertEquals(
          messageProperties.getSupportInstructions(),
          ((Button) find(previewDialog, "support-instruction-preview-submit")).getText());
      verify(ticketService, never()).sendTicketRecoveryInstructions(any(), any(), any());
      assertEquals(
          developmentAccount,
          tree(previewDialog)
              .anyMatch(component ->
                  component.getId().orElse("").equals("support-instructions-development-warning")));
      if (developmentAccount) {
        String previewText = previewDialog.getElement().getTextRecursively();
        assertTrue(
            previewText.contains(messageProperties.getSupportInstructionsDevelopmentNotice()));
        assertTrue(
            previewText.indexOf(messageProperties.getSupportInstructionsDevelopmentNotice())
                < previewText.indexOf(
                    messageProperties.getSupportRecoveryInstructions().split("\n")[0]));
      }
      Locale switchedLocale = Locale.forLanguageTag("de".equals(language) ? "en" : "de");
      when(vaadinSession.getLocale()).thenReturn(switchedLocale);
      ticketsComponent.refreshTexts();
      MessageProperties switchedTexts =
          MessageProperties.forLocale(new CustomI18NProvider(), switchedLocale);
      assertTrue(
          previewDialog
              .getElement()
              .getTextRecursively()
              .contains(
                  developmentAccount
                      ? switchedTexts.getSupportInstructionsTicketDescription()
                      : switchedTexts.getSupportInstructionsEmailDescription()));
      assertEquals(
          switchedTexts.getSupportInstructions(),
          ((Button) find(previewDialog, "support-instruction-preview-submit")).getText());
      if (developmentAccount) {
        String previewText = previewDialog.getElement().getTextRecursively();
        assertTrue(previewText.contains(switchedTexts.getSupportInstructionsDevelopmentNotice()));
        assertTrue(
            previewText.indexOf(switchedTexts.getSupportInstructionsDevelopmentNotice())
                < previewText.indexOf(
                    switchedTexts.getSupportRecoveryInstructions().split("\n")[0]));
      }
      when(ticketService.sendTicketRecoveryInstructions(
              mockHttpRequest, ticket.id(), ticket.version()))
          .thenReturn(ticket);
      ComponentUtil.fireEvent(previewDialog, new ConfirmDialog.ConfirmEvent(previewDialog, true));
      verify(ticketService)
          .sendTicketRecoveryInstructions(mockHttpRequest, ticket.id(), ticket.version());
      assertTicketValidationMessage(
          developmentAccount
              ? switchedTexts.getSupportInstructionsRetryAfter(60)
              : switchedTexts.getSupportInstructionsMailRetryAfter(60));
      NotificationHelper notificationHelper = NotificationHelper.getInstance();
      Span deliveryTitleSpan =
          assertInstanceOf(
              Span.class, ReflectionTestUtils.getField(notificationHelper, "titleText"));
      assertEquals(
          developmentAccount
              ? switchedTexts.getSupportInstructionsRecorded()
              : switchedTexts.getSupportQueued(),
          deliveryTitleSpan.getText());
      Notification deliveryNotification =
          assertInstanceOf(
              Notification.class,
              ReflectionTestUtils.getField(notificationHelper, "currentNotification"));
      assertEquals(60_000, deliveryNotification.getDuration());
    }
  }

  @ParameterizedTest
  @ValueSource(ints = {-1, 250, 2000})
  @SuppressWarnings("unchecked")
  void waitingInstructionsRestorePollingAfterReleaseDenialOrDetach(int previousInterval) {
    openTwoFactorPage("de", false);
    SupportTicketService ticketService = mock(SupportTicketService.class);
    Ticket available = filterTicket(1L, Status.IN_PROGRESS, 9L);
    Ticket waiting =
        new Ticket(
            available.id(),
            available.version(),
            available.subject(),
            available.type(),
            available.status(),
            available.updatedAt(),
            available.createdAt(),
            available.assignee(),
            available.assigneeIdentity(),
            new InstructionDelivery(Instant.now().plusSeconds(60), false),
            available.developmentAccount(),
            available.unreadMessages(),
            available.subscribed(),
            available.subscriptionAllowed(),
            available.requesterIdentity(),
            false);
    List<Ticket> visibleTickets = new ArrayList<>(List.of(waiting));
    stubInbox(ticketService, visibleTickets);
    when(ticketService.administratorId(mockHttpRequest)).thenReturn(9L);
    when(ticketService.liveView(any(), eq(true), any(), any()))
        .thenAnswer(call ->
            ticketService.loadTicketInbox(
                mockHttpRequest, call.getArgument(2), call.getArgument(3)));
    SupportTicketsComponent tickets =
        new SupportTicketsComponent(messageProperties, ticketService, mockHttpRequest, true);
    ((Grid<Ticket>) find(tickets, "support-ticket-grid")).asSingleSelect().setValue(waiting);
    UI ui = UI.getCurrent();
    ui.setPollInterval(previousInterval);
    ui.add(tickets);
    ReflectionTestUtils.setField(tickets, "liveSession", mock(HttpSession.class));
    tickets.refreshTicketWorkspace();
    Button instructions = (Button) find(tickets, "support-instructions");
    assertFalse(instructions.isEnabled());
    assertEquals(
        previousInterval > 0 ? Math.min(previousInterval, 1000) : 1000, ui.getPollInterval());
    assertEquals(
        "0", find(tickets, "support-instructions-target").getElement().getAttribute("tabindex"));

    visibleTickets.set(0, available);
    ComponentUtil.fireEvent(ui, new PollEvent(ui, true));
    assertTrue(instructions.isEnabled());
    assertEquals(previousInterval, ui.getPollInterval());
    assertEquals("", Tooltip.forComponent(find(tickets, "support-instructions-target")).getText());

    visibleTickets.set(0, waiting);
    tickets.refreshTicketWorkspace();
    assertFalse(instructions.isEnabled());
    doThrow(new AccessDeniedException("Ticket access revoked"))
        .when(ticketService)
        .liveView(any(), eq(true), any(), any());
    ComponentUtil.fireEvent(ui, new PollEvent(ui, true));
    assertEquals(previousInterval, ui.getPollInterval());

    tickets.refreshTicketWorkspace();
    ui.remove(tickets);
    assertEquals(previousInterval, ui.getPollInterval());
    ComponentUtil.fireEvent(ui, new PollEvent(ui, true));
    verify(ticketService, times(2)).liveView(any(), eq(true), any(), any());
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  @SuppressWarnings("unchecked")
  void ticketRepliesValidateOnlyOnSendingAndExplainTheSelectedMessageType(String language) {
    openTwoFactorPage(language, false);
    SupportTicketService ticketService = mock(SupportTicketService.class);
    Ticket ticket = filterTicket(1L, Status.IN_PROGRESS, 9L);
    stubInbox(ticketService, List.of(ticket));
    when(ticketService.administratorId(mockHttpRequest)).thenReturn(9L);
    SupportTicketsComponent ticketsComponent =
        new SupportTicketsComponent(messageProperties, ticketService, mockHttpRequest, true);
    ((Grid<Ticket>) find(ticketsComponent, "support-ticket-grid"))
        .asSingleSelect()
        .setValue(ticket);
    ticketsComponent.refreshTicketWorkspace();
    CosmosRichTextEditor messageInput =
        (CosmosRichTextEditor) find(ticketsComponent, "support-reply");
    Button replyButton = (Button) find(ticketsComponent, "support-add-reply");
    messageInput.setValue(" ");
    assertFalse(messageInput.isInvalid());
    replyButton.click();
    assertTrue(messageInput.isInvalid());
    assertTicketValidationMessage(messageProperties.getSupportReplyRequired());
    messageInput.setValue("Draft reply");
    assertFalse(messageInput.isInvalid());
    ((Tabs) find(ticketsComponent, "support-reply-mode"))
        .setSelectedTab((Tab) find(ticketsComponent, "support-internal-note"));
    messageInput.clear();
    assertFalse(messageInput.isInvalid());
    replyButton.click();
    assertTicketValidationMessage(messageProperties.getSupportInternalRequired());
    int limit = SupportTicketService.MESSAGE_LIMIT;
    String atLimit = "x".repeat(limit);
    messageInput.setValue("<p><strong>" + atLimit + "</strong></p>");
    assertEquals(limit, messageInput.textLength());
    assertTrue(messageInput.hasValidText());
    messageInput.setValue(atLimit + "x");
    replyButton.click();
    assertTicketValidationMessage(messageProperties.getSupportMessageTooLong(limit));

    ReflectionTestUtils.invokeMethod(messageInput, "switchWritingMode", true);
    ReflectionTestUtils.invokeMethod(messageInput, "updateMarkdownDraft", "**" + atLimit + "**");
    assertEquals(limit, messageInput.textLength());
    assertTrue(messageInput.hasValidText());
    ReflectionTestUtils.invokeMethod(messageInput, "updateMarkdownDraft", "**" + atLimit + "x**");
    assertEquals(limit + 1, messageInput.textLength());
    replyButton.click();
    assertTicketValidationMessage(messageProperties.getSupportMessageTooLong(limit));
    verify(ticketService, never())
        .replyWithFormattedText(
            any(), anyLong(), anyLong(), anyString(), anyBoolean(), anyBoolean());
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void ticketEditorAndAttachmentsShareTheMaximizableWorkspace(boolean administration) {
    openTwoFactorPage("de", false);
    SupportTicketService ticketService = mock(SupportTicketService.class);
    if (administration) {
      stubInbox(ticketService, List.of(filterTicket(1L, Status.IN_PROGRESS, 9L)));
      when(ticketService.administratorId(mockHttpRequest)).thenReturn(9L);
    }
    MessageAttachmentService attachmentService = mock(MessageAttachmentService.class);
    when(attachmentService.startDraft(mockHttpRequest))
        .thenReturn(new MessageAttachmentService.Draft(UUID.randomUUID(), 9L, UUID.randomUUID()));
    SupportTicketsComponent tickets =
        new SupportTicketsComponent(
            messageProperties, ticketService, mockHttpRequest, administration);
    tickets.configureImageAttachments(attachmentService);
    if (administration) {
      tickets.openTicket("10001");
    }

    Component editor = find(tickets, "support-reply");
    Component workspace = editor.getParent().orElseThrow();
    Component anchor = workspace.getParent().orElseThrow();

    assertTrue(workspace.getElement().getClassList().contains(CosmosCssClasses.EDITOR_WORKSPACE));
    assertTrue(workspace.getChildren().anyMatch(MessageAttachmentEditor.class::isInstance));
    assertTrue(
        anchor.getElement().getClassList().contains(CosmosCssClasses.EDITOR_WORKSPACE_ANCHOR));
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void aBlankRecoveryRequestIsRejectedOnSubmitAndClearsOnCorrection(String language) {
    openTwoFactorPage(language, false);
    SupportTicketService ticketService = mock(SupportTicketService.class);
    when(ticketService.listTicketsForViewer(mockHttpRequest, false)).thenReturn(List.of());
    SupportTicketsComponent ticketsComponent =
        new SupportTicketsComponent(messageProperties, ticketService, mockHttpRequest, false);
    CosmosRichTextEditor messageInput =
        (CosmosRichTextEditor) find(ticketsComponent, "support-reply");
    Button createRequestButton = (Button) find(ticketsComponent, "support-create");
    assertTrue(createRequestButton.isVisible());
    messageInput.setValue(" ");
    assertFalse(messageInput.isInvalid());

    createRequestButton.click();

    assertTrue(messageInput.isInvalid());
    assertTicketValidationMessage(messageProperties.getSupportRequestRequired());
    verify(ticketService, never()).createFormattedRecovery(any(), anyString());

    messageInput.setValue("Bitte um Unterstützung.");
    assertFalse(messageInput.isInvalid());
  }

  @ParameterizedTest
  @CsvSource({
    "de,ACCESS_REVOKED", "en,ACCESS_REVOKED",
    "de,TICKET_CLOSED", "en,TICKET_CLOSED",
    "de,VERSION_CHANGED", "en,VERSION_CHANGED"
  })
  @SuppressWarnings("unchecked")
  void aRejectedTicketReplyExplainsTheFailureAndKeepsItsDraft(
      String language, ReplyRejection replyRejection) {
    openTwoFactorPage(language, false);
    SupportTicketService ticketService = mock(SupportTicketService.class);
    Ticket ticket = filterTicket(1L, Status.IN_PROGRESS, 9L);
    stubInbox(ticketService, List.of(ticket));
    when(ticketService.administratorId(mockHttpRequest)).thenReturn(9L);
    SupportTicketsComponent ticketsComponent =
        new SupportTicketsComponent(messageProperties, ticketService, mockHttpRequest, true);
    ((Grid<Ticket>) find(ticketsComponent, "support-ticket-grid"))
        .asSingleSelect()
        .setValue(ticket);
    ticketsComponent.refreshTicketWorkspace();
    CosmosRichTextEditor messageInput =
        (CosmosRichTextEditor) find(ticketsComponent, "support-reply");
    Button sendReplyButton = (Button) find(ticketsComponent, "support-add-reply");
    String draft = "Prepared reply";
    messageInput.setValue(draft);
    RuntimeException rejection =
        switch (replyRejection) {
          case ACCESS_REVOKED -> new AccessDeniedException("Role revoked");
          case TICKET_CLOSED -> new IllegalStateException("Ticket has been closed");
          case VERSION_CHANGED -> new OptimisticLockingFailureException("Ticket has changed");
        };
    when(ticketService.replyWithFormattedText(
            mockHttpRequest, ticket.id(), ticket.version(), draft, false, true))
        .thenThrow(rejection);

    sendReplyButton.click();

    String expectedMessage =
        replyRejection == ReplyRejection.VERSION_CHANGED
            ? messageProperties.getSupportConflict()
            : messageProperties.getSupportFailed();
    assertTicketValidationMessage(expectedMessage);
    assertEquals(draft, messageInput.getValue());
    assertFalse(messageInput.isInvalid());
    verify(ticketService)
        .replyWithFormattedText(mockHttpRequest, ticket.id(), ticket.version(), draft, false, true);
  }

  private enum ReplyRejection {
    ACCESS_REVOKED,
    TICKET_CLOSED,
    VERSION_CHANGED
  }

  private void assertTicketValidationMessage(String expectedMessage) {
    assertEquals(
        expectedMessage,
        ((Paragraph) ReflectionTestUtils.getField(NotificationHelper.getInstance(), "messageText"))
            .getElement()
            .getTextRecursively());
  }

  private final HttpServletRequest mockHttpRequest = mock(HttpServletRequest.class);
  private final SecurityService securityService = mock(SecurityService.class);
  private final TwoFactorAuthorization twoFactorAuthorization = mock(TwoFactorAuthorization.class);
  private final TwoFactorEnrollment twoFactorEnrollment = mock(TwoFactorEnrollment.class);
  private final ConfigService configService = mock(ConfigService.class);
  private final ExternalLoginFlow externalLoginFlow = mock(ExternalLoginFlow.class);
  private final ExternalIdentityService externalIdentityService =
      mock(ExternalIdentityService.class);
  private MessageProperties messageProperties;
  private UI testUi;
  private VaadinSession vaadinSession;
  private VaadinService vaadinService;

  private TwoFactorView openTwoFactorPage(String language, boolean recovering) {
    setUpLocalizedVaadinUi(language);
    stubAuthenticatedTwoFactorOwner();
    return enterTwoFactorPage(recovering);
  }

  private TwoFactorView enterTwoFactorPage(boolean recovering) {
    TwoFactorView twoFactorView =
        new TwoFactorView(
            configService,
            messageProperties,
            securityService,
            twoFactorAuthorization,
            twoFactorEnrollment,
            externalLoginFlow,
            externalIdentityService,
            mock(RecoveryCodeDownload.class),
            mockHttpRequest);
    BeforeEnterEvent beforeEnterEvent = mock(BeforeEnterEvent.class);
    when(beforeEnterEvent.getLocation())
        .thenReturn(new Location("two-factor" + (recovering ? "?recover" : "")));
    twoFactorView.beforeEnter(beforeEnterEvent);
    return twoFactorView;
  }

  private void setUpLocalizedVaadinUi(String language) {
    testUi = new UI();
    UI.setCurrent(testUi);
    vaadinSession = mock(VaadinSession.class);
    vaadinService = mock(VaadinService.class);
    DeploymentConfiguration deploymentConfiguration = mock(DeploymentConfiguration.class);
    when(deploymentConfiguration.getUrlSafeSchemes()).thenCallRealMethod();
    when(vaadinService.getDeploymentConfiguration()).thenReturn(deploymentConfiguration);
    when(vaadinSession.getService()).thenReturn(vaadinService);
    when(vaadinSession.hasLock()).thenReturn(true);
    when(vaadinSession.getLocale()).thenReturn(Locale.forLanguageTag(language));
    VaadinSession.setCurrent(vaadinSession);
    VaadinService.setCurrent(vaadinService);
    testUi.getInternals().setSession(vaadinSession);
    messageProperties =
        MessageProperties.forLocale(new CustomI18NProvider(), Locale.forLanguageTag(language));
  }

  private void stubAuthenticatedTwoFactorOwner() {
    when(configService.getString(any(ConfigEntry.class))).thenReturn("Testportal");
    when(mockHttpRequest.getContextPath()).thenReturn("");
    org.springframework.mock.web.MockHttpSession httpSession =
        new org.springframework.mock.web.MockHttpSession();
    when(mockHttpRequest.getSession()).thenReturn(httpSession);
    when(mockHttpRequest.getSession(false)).thenReturn(httpSession);
    when(securityService.getAuthenticatedUser(mockHttpRequest))
        .thenReturn(
            Optional.of(
                User.withUsername("flow@example.test").password("unused").roles("USER").build()));
    TwoFactorAuthorization.Owner owner =
        new TwoFactorAuthorization.Owner(
            1L, "flow@example.test", "current", true, true, List.of(RoleType.ROLE_USER));
    when(twoFactorAuthorization.owner(mockHttpRequest)).thenReturn(owner);
    when(twoFactorAuthorization.state(owner))
        .thenReturn(
            new TwoFactorAuthorization.State(true, false, false, UUID.randomUUID(), Instant.now()));
    when(twoFactorEnrollment.available()).thenReturn(true);
  }

  @AfterEach
  void cleanup() {
    UI.setCurrent(null);
    VaadinSession.setCurrent(null);
    VaadinService.setCurrent(null);
  }

  @Test
  void restrictedHeaderShowsTheSessionAccountBeforeSecondFactorConfirmation() {
    UserEntity testAccountEntity =
        UserEntity.builder()
            .id(1L)
            .firstName("Portal")
            .lastName("User")
            .email("flow@example.test")
            .build();
    when(securityService.getCurrentUser(mockHttpRequest))
        .thenReturn(Optional.of(testAccountEntity));
    TwoFactorView twoFactorView = openTwoFactorPage("de", false);
    Component headerIdentityComponent = find(twoFactorView, "public-security-identity");

    assertTrue(headerIdentityComponent.isVisible());
    assertTrue(headerIdentityComponent.getElement().getTextRecursively().contains("Portal User"));
    assertTrue(
        headerIdentityComponent.getElement().getTextRecursively().contains("flow@example.test"));
    assertFalse(tree(headerIdentityComponent).anyMatch(Button.class::isInstance));
    Avatar headerAvatar =
        tree(headerIdentityComponent)
            .filter(Avatar.class::isInstance)
            .map(Avatar.class::cast)
            .findFirst()
            .orElseThrow();
    assertEquals("Portal User", headerAvatar.getName());
    assertEquals("PU", headerAvatar.getAbbreviation());

    TwoFactorFlow.LOGIN_HELP.enter(mockHttpRequest);
    RecoveryHelpView recoveryHelpView =
        new RecoveryHelpView(
            configService,
            messageProperties,
            mock(SupportTicketService.class),
            securityService,
            twoFactorAuthorization,
            mockHttpRequest);
    recoveryHelpView.beforeEnter(mock(BeforeEnterEvent.class));
    Component helpIdentityComponent = find(recoveryHelpView, "public-security-identity");

    assertTrue(helpIdentityComponent.isVisible());
    Component headerDetailsComponent =
        tree(headerIdentityComponent)
            .filter(candidateComponent -> candidateComponent.hasClassName("cosmos-header-identity"))
            .findFirst()
            .orElseThrow();
    Component helpDetailsComponent =
        tree(helpIdentityComponent)
            .filter(candidateComponent -> candidateComponent.hasClassName("cosmos-header-identity"))
            .findFirst()
            .orElseThrow();
    assertEquals(
        "Portal Userflow@example.test", headerDetailsComponent.getElement().getTextRecursively());
    assertEquals(
        headerDetailsComponent.getElement().getTextRecursively(),
        helpDetailsComponent.getElement().getTextRecursively());
    Avatar helpHeaderAvatar =
        tree(helpIdentityComponent)
            .filter(Avatar.class::isInstance)
            .map(Avatar.class::cast)
            .findFirst()
            .orElseThrow();
    assertEquals("PU", helpHeaderAvatar.getAbbreviation());

    when(securityService.getCurrentUser(mockHttpRequest)).thenReturn(Optional.empty());
    recoveryHelpView.beforeEnter(mock(BeforeEnterEvent.class));

    assertFalse(helpIdentityComponent.isVisible());
    assertEquals("", helpIdentityComponent.getElement().getTextRecursively());
  }

  @ParameterizedTest
  @CsvSource({"de,true", "en,true", "de,false", "en,false"})
  void googleSetupExplainsTheRestrictionOnlyForDevelopmentAccounts(
      String language, boolean developmentAccount) {
    setUpLocalizedVaadinUi(language);
    stubAuthenticatedTwoFactorOwner();
    TwoFactorAuthorization.Owner owner = twoFactorAuthorization.owner(mockHttpRequest);
    when(twoFactorAuthorization.state(owner))
        .thenReturn(new TwoFactorAuthorization.State(false, false, false, null, null));
    UserEntity setupUserEntity =
        UserEntity.builder().password("unused").developmentAccount(developmentAccount).build();
    when(externalLoginFlow.owner(mockHttpRequest)).thenReturn(setupUserEntity);
    when(externalLoginFlow.providers()).thenReturn(List.of(ExternalProviderSettings.GOOGLE));
    when(externalIdentityService.connected(owner.id()))
        .thenReturn(List.of(ExternalProviderSettings.GOOGLE));

    TwoFactorView twoFactorView = enterTwoFactorPage(false);
    Button googleProofButton =
        assertInstanceOf(Button.class, find(twoFactorView, "two-factor-confirm-google"));
    boolean googleNoticeVisible =
        googleProofButton
            .getParent()
            .orElseThrow()
            .getChildren()
            .filter(Component::isVisible)
            .anyMatch(component ->
                component
                    .getElement()
                    .getTextRecursively()
                    .equals(messageProperties.getTwoFactorGoogleDevelopmentNotice()));

    assertEquals(!developmentAccount, googleProofButton.isEnabled());
    assertEquals(developmentAccount, googleNoticeVisible);
    assertTrue(find(twoFactorView, "two-factor-password").isVisible());
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void confirmationUsesNativeOtpAndKeepsTheRecoveryCodeWhole(String language) {
    TwoFactorView twoFactorView = openTwoFactorPage(language, false);
    OtpField otp = assertInstanceOf(OtpField.class, find(twoFactorView, "two-factor-code"));

    assertTrue(otp.isAutofocus());
    Details alternatives =
        assertInstanceOf(Details.class, find(twoFactorView, "two-factor-login-help"));

    assertFalse(alternatives.isOpened());
    assertEquals(2, alternatives.getContent().findFirst().orElseThrow().getChildren().count());
    Button toggle =
        assertInstanceOf(Button.class, find(twoFactorView, "two-factor-login-help-toggle"));
    Span topic = assertInstanceOf(Span.class, find(twoFactorView, "two-factor-login-help-topic"));

    assertSame(toggle.getParent().orElseThrow(), topic.getParent().orElseThrow());
    assertEquals(
        topic.getId().orElseThrow(), alternatives.getElement().getAttribute("aria-labelledby"));
    assertEquals(AppIcon.ANGLE_RIGHT.getSource(), ((SvgIcon) toggle.getIcon()).getSrc());
    toggle.click();

    assertTrue(alternatives.isOpened());
    assertEquals("true", toggle.getElement().getAttribute("aria-expanded"));
    assertEquals(AppIcon.ANGLE_DOWN.getSource(), ((SvgIcon) toggle.getIcon()).getSrc());
    toggle.click();

    assertFalse(alternatives.isOpened());
    assertEquals("false", toggle.getElement().getAttribute("aria-expanded"));
    assertEquals(AppIcon.ANGLE_RIGHT.getSource(), ((SvgIcon) toggle.getIcon()).getSrc());
    Tabs methods =
        find(twoFactorView, "two-factor-authenticator-tab")
            .getParent()
            .map(Tabs.class::cast)
            .orElseThrow();
    AccountPanelComponent confirmationPanel =
        assertInstanceOf(AccountPanelComponent.class, find(twoFactorView, "two-factor-panel"));

    assertSame(confirmationPanel.getHeader(), methods.getParent().orElseThrow());
    methods.setSelectedIndex(1);

    assertEquals(
        "two-factor-recovery-tab",
        find(twoFactorView, "two-factor-confirmation-input")
            .getElement()
            .getAttribute("aria-labelledby"));

    TextField recovery = (TextField) find(twoFactorView, "two-factor-code");
    String value = "12345678-12345678-12345678-12345678";
    recovery.setValue(value);
    ((Button) find(twoFactorView, "two-factor-submit")).click();

    verify(twoFactorAuthorization).confirmSession(mockHttpRequest, value);
    verify(twoFactorEnrollment, never()).beginRecovery(eq(mockHttpRequest), anyString());
    assertEquals("", recovery.getValue());
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void authenticatorMethodConfirmsTheSessionWithTheOtp(String language) {
    TwoFactorView twoFactorView = openTwoFactorPage(language, false);
    ((OtpField) find(twoFactorView, "two-factor-code")).setValue("123456");
    ((Button) find(twoFactorView, "two-factor-submit")).click();

    verify(twoFactorAuthorization).confirmSession(mockHttpRequest, "123456");
    verify(twoFactorEnrollment, never()).beginRecovery(eq(mockHttpRequest), anyString());
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void completedAuthenticatorCodeConfirmsOnceWithoutClickingTheButton(String language) {
    TwoFactorView twoFactorView = openTwoFactorPage(language, false);
    testUi.add(twoFactorView);
    OtpField otp = (OtpField) find(twoFactorView, "two-factor-code");
    for (String partial : List.of("1", "12", "123", "1234", "12345")) {
      otp.setValue(partial);
    }
    verify(twoFactorAuthorization, never()).confirmSession(eq(mockHttpRequest), anyString());
    otp.setValue("123456");

    verify(twoFactorAuthorization, never()).confirmSession(eq(mockHttpRequest), anyString());
    ComponentUtil.fireEvent(otp, new OtpCompleteEvent(otp, true, "123456"));
    ComponentUtil.fireEvent(otp, new OtpCompleteEvent(otp, true, "123456"));

    verify(twoFactorAuthorization).confirmSession(mockHttpRequest, "123456");
    assertTrue(otp.isEmpty());
    assertTrue(find(twoFactorView, "two-factor-submit").isVisible());
  }

  @ParameterizedTest
  @CsvSource({
    "de,PASSWORD", "en,PASSWORD",
    "de,FACTOR", "en,FACTOR",
    "de,RECOVERY_CODE", "en,RECOVERY_CODE",
    "de,MICROSOFT", "en,MICROSOFT",
    "de,GOOGLE_EMAIL", "en,GOOGLE_EMAIL",
    "de,OPERATOR", "en,OPERATOR"
  })
  void completedEnrollmentCodeActivatesOnceWithoutClickingTheButton(
      String language, SetupProof proof) {
    UUID enrollmentId = UUID.randomUUID();
    when(twoFactorEnrollment.pending(mockHttpRequest))
        .thenReturn(new TwoFactorEnrollment.Pending(enrollmentId, Kind.ENROLLMENT, proof));
    TwoFactorView twoFactorView = openTwoFactorPage(language, false);
    testUi.add(twoFactorView);
    OtpField otp = (OtpField) find(twoFactorView, "two-factor-enrollment-code");

    assertTrue(otp.isAutofocus());
    otp.setValue("12345");

    verify(twoFactorEnrollment, never())
        .complete(eq(mockHttpRequest), eq(enrollmentId), anyString());
    otp.setValue("123456");
    ComponentUtil.fireEvent(otp, new OtpCompleteEvent(otp, true, "123456"));
    ComponentUtil.fireEvent(otp, new OtpCompleteEvent(otp, true, "123456"));

    verify(twoFactorEnrollment).complete(mockHttpRequest, enrollmentId, "123456");
    assertTrue(otp.isEmpty());
    assertTrue(find(twoFactorView, "two-factor-submit").isVisible());
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void incorrectCodeCanBeReenteredAndConfirmedAutomatically(String language) {
    TwoFactorView twoFactorView = openTwoFactorPage(language, false);
    testUi.add(twoFactorView);
    OtpField otp = (OtpField) find(twoFactorView, "two-factor-code");
    doThrow(new BadCredentialsException("Invalid test code"))
        .when(twoFactorAuthorization)
        .confirmSession(mockHttpRequest, "123456");
    otp.setValue("123456");
    ComponentUtil.fireEvent(otp, new OtpCompleteEvent(otp, true, "123456"));

    assertTrue(otp.isInvalid());
    assertTrue(otp.isEmpty());
    otp.setValue("654321");
    ComponentUtil.fireEvent(otp, new OtpCompleteEvent(otp, true, "654321"));

    verify(twoFactorAuthorization).confirmSession(mockHttpRequest, "123456");
    verify(twoFactorAuthorization).confirmSession(mockHttpRequest, "654321");
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void automaticConfirmationIgnoresDisabledActionsAndStaleCodes(String language) {
    TwoFactorView twoFactorView = openTwoFactorPage(language, false);
    testUi.add(twoFactorView);
    OtpField otp = (OtpField) find(twoFactorView, "two-factor-code");
    Button button = (Button) find(twoFactorView, "two-factor-submit");
    button.setEnabled(false);
    otp.setValue("123456");
    ComponentUtil.fireEvent(otp, new OtpCompleteEvent(otp, true, "123456"));
    button.setEnabled(true);
    ComponentUtil.fireEvent(otp, new OtpCompleteEvent(otp, false, "123456"));
    ComponentUtil.fireEvent(otp, new OtpCompleteEvent(otp, true, "654321"));
    otp.setValue("12345");
    ComponentUtil.fireEvent(otp, new OtpCompleteEvent(otp, true, "12345"));

    verify(twoFactorAuthorization, never()).confirmSession(eq(mockHttpRequest), anyString());
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void replacementUsesItsOwnProofAndKeepsTheBackActionInTheFooter(String language) {
    TwoFactorView twoFactorView = openTwoFactorPage(language, true);
    String value = "12345678-12345678-12345678-12345678";
    ((TextField) find(twoFactorView, "two-factor-code")).setValue(value);

    assertInstanceOf(
        HorizontalLayout.class,
        find(twoFactorView, "two-factor-recovery-back").getParent().orElseThrow());
    ((Button) find(twoFactorView, "two-factor-submit")).click();

    verify(twoFactorEnrollment).beginRecovery(mockHttpRequest, value);
    verify(twoFactorAuthorization, never()).confirmSession(eq(mockHttpRequest), anyString());
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void helpKeepsTheExistingTicketListAndUsesNativeFooterActions(String language) {
    openTwoFactorPage(language, false);
    SupportTicketService mockSupportTicketService = mock(SupportTicketService.class);
    when(mockSupportTicketService.listTicketsForViewer(mockHttpRequest, false))
        .thenReturn(List.of());
    RecoveryHelpView help =
        new RecoveryHelpView(
            configService,
            messageProperties,
            mockSupportTicketService,
            securityService,
            twoFactorAuthorization,
            mockHttpRequest);

    assertTrue(find(help, "support-no-unlock").isVisible());
    assertInstanceOf(HorizontalLayout.class, find(help, "support-back").getParent().orElseThrow());
    assertTrue(find(help, "support-create") instanceof Button);
    assertTrue(find(help, "support-reply").getElement().getProperty("required", false));
    assertEquals(
        language.equals("de") ? "1 Nachricht" : "1 message",
        messageProperties.getSupportMessageCount(1));
    assertEquals(
        language.equals("de") ? "2 Nachrichten" : "2 messages",
        messageProperties.getSupportMessageCount(2));
    assertEquals(
        language.equals("de") ? "1 Anfrage" : "1 request",
        messageProperties.getSupportRequestCount(1));
    assertEquals(
        language.equals("de") ? "2 Anfragen" : "2 requests",
        messageProperties.getSupportRequestCount(2));
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void helpSelectsTheOpenRequestWhenAnOlderRequestIsListedFirst(String language) {
    openTwoFactorPage(language, false);
    SupportTicketService mockSupportTicketService = mock(SupportTicketService.class);
    Ticket closed =
        new Ticket(
            1L,
            0L,
            "Earlier request",
            Type.RECOVERY,
            Status.CLOSED,
            Instant.EPOCH,
            Instant.EPOCH,
            null,
            null,
            new InstructionDelivery(null, false),
            false,
            0,
            false,
            false,
            null,
            false);
    Ticket active =
        new Ticket(
            2L,
            0L,
            "Current request",
            Type.RECOVERY,
            Status.OPEN,
            Instant.EPOCH,
            Instant.EPOCH,
            null,
            null,
            new InstructionDelivery(null, false),
            false,
            0,
            false,
            false,
            null,
            false);
    when(mockSupportTicketService.listTicketsForViewer(mockHttpRequest, false))
        .thenReturn(List.of(closed, active));

    RecoveryHelpView help =
        new RecoveryHelpView(
            configService,
            messageProperties,
            mockSupportTicketService,
            securityService,
            twoFactorAuthorization,
            mockHttpRequest);

    assertInstanceOf(VirtualList.class, find(help, "support-ticket-grid"));

    assertEquals(
        messageProperties.getSupportRequestCount(2),
        find(help, "support-request-count").getElement().getText());
    @SuppressWarnings("unchecked")
    ComponentRenderer<Button, Ticket> renderer =
        (ComponentRenderer<Button, Ticket>)
            ReflectionTestUtils.getField(find(help, "account-support"), "userTicketRenderer");
    assertEquals(
        "true", renderer.createComponent(active).getElement().getAttribute("aria-pressed"));
    assertEquals(
        "false", renderer.createComponent(closed).getElement().getAttribute("aria-pressed"));

    assertTrue(
        renderer
            .createComponent(active)
            .getElement()
            .getTextRecursively()
            .contains(
                language.equals("de")
                    ? "Hilfe beim Authenticator-Zugriff"
                    : "Help accessing your authenticator"));
    assertTrue(find(help, "support-add-reply").isVisible());
    assertFalse(find(help, "support-create").isVisible());
    verify(mockSupportTicketService, never())
        .loadTicketConversation(mockHttpRequest, closed.id(), false);
  }

  @ParameterizedTest
  @CsvSource({
    "de,0,1", "en,0,1", "de,1,1", "en,1,1", "de,2,2", "en,2,2", "de,5,5", "en,5,5", "de,6,5",
    "en,6,5", "de,20,5", "en,20,5"
  })
  void recoveryRequestListShowsAtMostFiveRowsWithoutDroppingTickets(
      String language, int ticketCount, int expectedVisibleRows) {
    openTwoFactorPage(language, false);
    SupportTicketService ticketService = mock(SupportTicketService.class);
    List<Ticket> ownTickets = new ArrayList<>();
    for (int ticketIndex = 0; ticketIndex < ticketCount; ticketIndex++) {
      ownTickets.add(filterTicket(1L + ticketIndex, Status.OPEN, null));
    }
    when(ticketService.listTicketsForViewer(mockHttpRequest, false)).thenReturn(ownTickets);
    SupportTicketsComponent ticketComponent =
        new SupportTicketsComponent(messageProperties, ticketService, mockHttpRequest, false);
    VirtualList<?> ticketList =
        assertInstanceOf(VirtualList.class, find(ticketComponent, "support-ticket-grid"));

    assertEquals(ownTickets, ticketList.getDataProvider().fetch(new Query<>()).toList());
    assertEquals(ticketCount > 0, ticketList.isVisible());
    assertEquals(
        "calc("
            + expectedVisibleRows
            + " * var(--support-user-ticket-row-height) + 2 * var(--cosmos-border-width))",
        ticketList.getHeight());
    assertEquals(
        messageProperties.getSupportExistingRequests(),
        ticketList.getElement().getAttribute("aria-label"));
    verify(ticketService, never()).loadTicketInbox(any(), any(), any());
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void recoveryTicketButtonOpensTheSelectedConversationAndKeepsItsIdentity(String language) {
    openTwoFactorPage(language, false);
    SupportTicketService ticketService = mock(SupportTicketService.class);
    Ticket activeTicket = filterTicket(1L, Status.OPEN, null);
    Ticket closedTicket = filterTicket(2L, Status.CLOSED_BY_REQUESTER, null);
    when(ticketService.listTicketsForViewer(mockHttpRequest, false))
        .thenReturn(List.of(activeTicket, closedTicket));
    SupportTicketsComponent ticketComponent =
        new SupportTicketsComponent(messageProperties, ticketService, mockHttpRequest, false);
    assertInstanceOf(VirtualList.class, find(ticketComponent, "support-ticket-grid"));
    @SuppressWarnings("unchecked")
    ComponentRenderer<Button, Ticket> ticketRenderer =
        (ComponentRenderer<Button, Ticket>)
            ReflectionTestUtils.getField(ticketComponent, "userTicketRenderer");
    Button closedTicketButton = ticketRenderer.createComponent(closedTicket);
    closedTicketButton.click();

    verify(ticketService).loadTicketConversation(mockHttpRequest, closedTicket.id(), false);
    assertFalse(find(ticketComponent, "support-add-reply").isVisible());
    assertSame(
        closedTicketButton, ticketRenderer.updateComponent(closedTicketButton, closedTicket));
    assertEquals("true", closedTicketButton.getElement().getAttribute("aria-pressed"));

    ticketRenderer.createComponent(activeTicket).click();

    verify(ticketService, atLeastOnce())
        .loadTicketConversation(mockHttpRequest, activeTicket.id(), false);
    assertTrue(find(ticketComponent, "support-add-reply").isVisible());
    ticketRenderer.updateComponent(closedTicketButton, closedTicket);
    assertEquals("false", closedTicketButton.getElement().getAttribute("aria-pressed"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void clearingRecoveryTicketSelectionKeepsTheReplyDraftAndSurvivesRefresh(String language) {
    openTwoFactorPage(language, false);
    SupportTicketService ticketService = mock(SupportTicketService.class);
    Ticket activeTicket = filterTicket(1L, Status.OPEN, null);
    when(ticketService.listTicketsForViewer(mockHttpRequest, false))
        .thenReturn(List.of(activeTicket));
    SupportTicketsComponent ticketComponent =
        new SupportTicketsComponent(messageProperties, ticketService, mockHttpRequest, false);
    @SuppressWarnings("unchecked")
    ComponentRenderer<Button, Ticket> ticketRenderer =
        (ComponentRenderer<Button, Ticket>)
            ReflectionTestUtils.getField(ticketComponent, "userTicketRenderer");
    Button ticketButton = ticketRenderer.createComponent(activeTicket);
    CosmosRichTextEditor replyDraft = (CosmosRichTextEditor) find(ticketComponent, "support-reply");
    replyDraft.setValue("Meine noch nicht gesendete Antwort.");

    ticketButton.click();
    assertEquals("Meine noch nicht gesendete Antwort.", replyDraft.getValue());
    ComponentUtil.fireEvent(
        ticketButton,
        new ClickEvent<>(ticketButton, true, 0, 0, 0, 0, 1, 0, true, false, false, false));
    ticketRenderer.updateComponent(ticketButton, activeTicket);

    assertEquals("false", ticketButton.getElement().getAttribute("aria-pressed"));
    assertFalse(find(ticketComponent, "support-add-reply").isVisible());
    assertFalse(find(ticketComponent, "support-create").isVisible());
    assertTrue(replyDraft.isEmpty());

    ticketComponent.refreshTicketWorkspace();
    ticketComponent.refreshTexts();
    Reply existingReply =
        new Reply(
            41L,
            "Bereits vorhandene Antwort",
            false,
            Instant.EPOCH,
            ReplyAuthor.SUPPORT,
            SupportReplyEntity.Kind.MESSAGE,
            null,
            null,
            null);
    when(ticketService.liveView(any(), eq(false), any(), any()))
        .thenReturn(
            new SupportTicketService.LiveView(
                9L, List.of(activeTicket), activeTicket, List.of(existingReply), null, 1, 0, 20));
    ReflectionTestUtils.invokeMethod(
        ticketComponent, "refreshLive", new org.springframework.mock.web.MockHttpSession());
    ticketRenderer.updateComponent(ticketButton, activeTicket);
    assertEquals("false", ticketButton.getElement().getAttribute("aria-pressed"));
    assertFalse(find(ticketComponent, "support-add-reply").isVisible());
    assertFalse(
        ((Component) ReflectionTestUtils.getField(ticketComponent, "ticketConversationLayout"))
            .isVisible());

    when(ticketService.loadTicketConversation(mockHttpRequest, activeTicket.id(), false))
        .thenReturn(List.of(existingReply));
    ticketButton.click();
    ticketRenderer.updateComponent(ticketButton, activeTicket);
    assertEquals("true", ticketButton.getElement().getAttribute("aria-pressed"));
    assertTrue(find(ticketComponent, "support-add-reply").isVisible());
    assertEquals("Meine noch nicht gesendete Antwort.", replyDraft.getValue());

    Button backToList = (Button) find(ticketComponent, "support-return-to-own-list");
    assertEquals("", backToList.getText());
    assertEquals(
        messageProperties.getSupportReturnToTicketList(),
        backToList.getElement().getAttribute("aria-label"));
    backToList.click();
    ticketRenderer.updateComponent(ticketButton, activeTicket);
    assertEquals("false", ticketButton.getElement().getAttribute("aria-pressed"));
    assertFalse(find(ticketComponent, "support-add-reply").isVisible());
    ticketButton.click();
    assertEquals("Meine noch nicht gesendete Antwort.", replyDraft.getValue());
  }

  @Test
  void closingAnOpenRequestElsewhereDoesNotTurnItsReplyDraftIntoANewRequest() {
    openTwoFactorPage("de", false);
    SupportTicketService mockSupportTicketService = mock(SupportTicketService.class);
    Ticket active =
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
            0,
            false,
            false,
            null,
            false);
    Ticket closed =
        new Ticket(
            1L,
            1L,
            "Request",
            Type.RECOVERY,
            Status.CLOSED,
            Instant.EPOCH,
            Instant.EPOCH,
            null,
            null,
            new InstructionDelivery(null, false),
            false,
            0,
            false,
            false,
            null,
            false);
    when(mockSupportTicketService.listTicketsForViewer(mockHttpRequest, false))
        .thenReturn(List.of(active));
    RecoveryHelpView help =
        new RecoveryHelpView(
            configService,
            messageProperties,
            mockSupportTicketService,
            securityService,
            twoFactorAuthorization,
            mockHttpRequest);
    CosmosRichTextEditor draft = (CosmosRichTextEditor) find(help, "support-reply");
    draft.setValue("Entwurf für die offene Anfrage.");

    Button refresh = (Button) find(help, "support-reload");
    refresh.click();

    assertEquals("Entwurf für die offene Anfrage.", draft.getValue());

    when(mockSupportTicketService.listTicketsForViewer(mockHttpRequest, false))
        .thenReturn(List.of(closed));
    refresh.click();

    assertTrue(find(help, "support-create").isVisible());
    assertTrue(draft.isEmpty());
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void ticketSelectionHintUsesThePointerIconAndTheSharedEmptyStyle(String language) {
    openTwoFactorPage(language, false);
    SupportTicketService mockSupportTicketService = mock(SupportTicketService.class);
    stubInbox(mockSupportTicketService, List.of());
    SupportTicketsComponent component =
        new SupportTicketsComponent(
            messageProperties, mockSupportTicketService, mockHttpRequest, true);
    VerticalLayout hint =
        assertInstanceOf(VerticalLayout.class, find(component, "support-select-ticket"));
    MasterDetailLayout ticketLayout =
        assertInstanceOf(MasterDetailLayout.class, find(component, "support-master-detail"));

    assertSame(hint, ticketLayout.getDetailPlaceholder());
    assertNull(ticketLayout.getDetail());
    assertTrue(hint.hasClassName("cosmos-notification-empty"));
    assertTrue(hint.isVisible());
    assertEquals(
        messageProperties.getSupportNoTicketSelected() + messageProperties.getSupportSelectTicket(),
        hint.getElement().getTextRecursively());
    SvgIcon icon = assertInstanceOf(SvgIcon.class, hint.getComponentAt(0));

    assertEquals(AppIcon.MOUSE_POINTER_CLICK.getSource(), icon.getSrc());
    assertEquals(
        messageProperties.getSupportCases(),
        find(component, "support-ticket-grid").getElement().getAttribute("aria-label"));
    Tabs categories = (Tabs) find(component, "support-ticket-categories");
    categories.setSelectedIndex(1);

    assertSame(icon, hint.getComponentAt(0));
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  @SuppressWarnings("unchecked")
  void ticketFiltersApplyTogetherAndDiscardCancelledDrafts(String language) {
    openTwoFactorPage(language, false);
    SupportTicketService mockSupportTicketService = mock(SupportTicketService.class);
    List<Ticket> values =
        List.of(
            filterTicket(1L, Status.IN_PROGRESS, 9L),
            filterTicket(2L, Status.OPEN, null),
            filterTicket(3L, Status.CLOSED, 10L));
    stubInbox(mockSupportTicketService, values);
    when(mockSupportTicketService.administratorId(mockHttpRequest)).thenReturn(9L);
    SupportTicketsComponent component =
        new SupportTicketsComponent(
            messageProperties, mockSupportTicketService, mockHttpRequest, true);
    Grid<Ticket> grid = (Grid<Ticket>) find(component, "support-ticket-grid");
    SupportTicketFilterPanel filters =
        (SupportTicketFilterPanel) find(component, "support-filter-panel");
    CheckboxGroup<Status> statuses = (CheckboxGroup<Status>) find(filters, "support-filter-status");
    RadioButtonGroup<Assignment> assignment =
        (RadioButtonGroup<Assignment>) find(filters, "support-filter-assignment");
    Button button = (Button) find(component, "support-filter");
    button.click();
    statuses.setValue(Set.of(Status.IN_PROGRESS, Status.CLOSED));
    assignment.setValue(Assignment.MINE);

    assertEquals(3, grid.getListDataView().getItemCount());
    filterAction(filters, "support-filter-cancel").click();
    button.click();

    assertTrue(statuses.isEmpty());
    assertEquals(Assignment.ALL, assignment.getValue());
    statuses.setValue(Set.of(Status.IN_PROGRESS, Status.CLOSED));
    assignment.setValue(Assignment.MINE);
    filterAction(filters, "support-filter-apply").click();

    assertEquals(List.of(1L), grid.getListDataView().getItems().map(Ticket::id).toList());
    assertEquals(
        "2", find(component, "support-active-filter-count").getElement().getTextRecursively());
    ((Button) find(component, "support-reload")).click();

    assertEquals(List.of(1L), grid.getListDataView().getItems().map(Ticket::id).toList());
    button.click();
    ((Button) find(filters, "support-filter-reset")).click();

    assertEquals(1, grid.getListDataView().getItemCount());
    filterAction(filters, "support-filter-apply").click();

    assertEquals(3, grid.getListDataView().getItemCount());
    assertFalse(find(component, "support-active-filter-count").isVisible());
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  @SuppressWarnings("unchecked")
  void unassignedFilterUpdatesOnRefreshAndTicketLinksCanOpenHiddenCases(String language) {
    openTwoFactorPage(language, false);
    SupportTicketService mockSupportTicketService = mock(SupportTicketService.class);
    Ticket mine = filterTicket(1L, Status.IN_PROGRESS, 9L);
    Ticket unassigned = filterTicket(2L, Status.OPEN, null);
    stubInbox(mockSupportTicketService, List.of(mine, unassigned));
    when(mockSupportTicketService.administratorId(mockHttpRequest)).thenReturn(9L);
    SupportTicketsComponent component =
        new SupportTicketsComponent(
            messageProperties, mockSupportTicketService, mockHttpRequest, true);
    Grid<Ticket> grid = (Grid<Ticket>) find(component, "support-ticket-grid");
    SupportTicketFilterPanel filters =
        (SupportTicketFilterPanel) find(component, "support-filter-panel");
    ((Button) find(component, "support-filter")).click();
    ((CheckboxGroup<Status>) find(filters, "support-filter-status")).setValue(Set.of(Status.OPEN));
    ((RadioButtonGroup<Assignment>) find(filters, "support-filter-assignment"))
        .setValue(Assignment.UNASSIGNED);
    filterAction(filters, "support-filter-apply").click();

    assertEquals(List.of(2L), grid.getListDataView().getItems().map(Ticket::id).toList());
    stubInbox(mockSupportTicketService, List.of(mine, filterTicket(2L, Status.IN_PROGRESS, 10L)));
    component.refreshTicketWorkspace();

    assertEquals(0, grid.getListDataView().getItemCount());
    Component emptyQueue = find(component, "support-queue-empty");

    assertTrue(emptyQueue.isVisible());
    assertTrue(
        emptyQueue
            .getElement()
            .getTextRecursively()
            .contains(messageProperties.getSupportQueueEmptyTitle()));
    assertTrue(
        emptyQueue
            .getElement()
            .getTextRecursively()
            .contains(messageProperties.getSupportFilterEmpty()));
    component.openTicket("10001");

    assertEquals(mine, grid.asSingleSelect().getValue());
    assertEquals(2, grid.getListDataView().getItemCount());
    assertFalse(emptyQueue.isVisible());
    assertFalse(find(component, "support-active-filter-count").isVisible());
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  @SuppressWarnings("unchecked")
  void filteringAnOpenTicketPreservesItsReplyDraft(String language) {
    openTwoFactorPage(language, false);
    SupportTicketService mockSupportTicketService = mock(SupportTicketService.class);
    Ticket mine = filterTicket(1L, Status.IN_PROGRESS, 9L);
    stubInbox(mockSupportTicketService, List.of(mine, filterTicket(2L, Status.OPEN, null)));
    when(mockSupportTicketService.administratorId(mockHttpRequest)).thenReturn(9L);
    SupportTicketsComponent component =
        new SupportTicketsComponent(
            messageProperties, mockSupportTicketService, mockHttpRequest, true);
    Grid<Ticket> grid = (Grid<Ticket>) find(component, "support-ticket-grid");
    grid.asSingleSelect().setValue(mine);
    component.refreshTicketWorkspace();
    MasterDetailLayout ticketLayout =
        assertInstanceOf(MasterDetailLayout.class, find(component, "support-master-detail"));
    Component ticketPanel = find(component, "support-ticket-panel");
    assertSame(ticketPanel, ticketLayout.getDetail());

    CosmosRichTextEditor draft = (CosmosRichTextEditor) find(component, "support-reply");
    draft.setValue("Diese Antwort ist noch ein Entwurf.");
    Button focus = (Button) find(component, "support-focus-toggle");
    Component queue = find(component, "support-queue-panel").getParent().orElseThrow();
    focus.click();

    assertFalse(queue.isVisible());
    assertEquals("true", focus.getElement().getAttribute("aria-pressed"));
    assertEquals(
        messageProperties.getSupportRestoreSplitView(), focus.getAriaLabel().orElseThrow());
    component.refreshTexts();

    assertFalse(queue.isVisible());
    assertEquals(mine, grid.asSingleSelect().getValue());
    assertEquals("Diese Antwort ist noch ein Entwurf.", draft.getValue());
    focus.click();

    assertTrue(queue.isVisible());
    assertEquals(messageProperties.getSupportFocusTicket(), focus.getAriaLabel().orElseThrow());
    focus.click();
    SupportTicketFilterPanel filters =
        (SupportTicketFilterPanel) find(component, "support-filter-panel");
    ((Button) find(component, "support-filter")).click();
    ((CheckboxGroup<Status>) find(filters, "support-filter-status")).setValue(Set.of(Status.OPEN));
    filterAction(filters, "support-filter-apply").click();

    assertTrue(find(component, "support-select-ticket").isVisible());
    assertTrue(queue.isVisible());
    assertEquals("false", focus.getElement().getAttribute("aria-pressed"));
    component.openTicket("10001");

    assertEquals("Diese Antwort ist noch ein Entwurf.", draft.getValue());

    List<NavigationState> navigationChanges = new ArrayList<>();
    component.setNavigationListener(navigationChanges::add);
    Tabs replyTabs = (Tabs) find(component, "support-reply-mode");
    replyTabs.setSelectedIndex(1);
    Button returnToListButton = (Button) find(component, "support-return-to-list");
    assertEquals(
        messageProperties.getSupportReturnToTicketList(),
        returnToListButton.getAriaLabel().orElseThrow());

    focus.click();
    returnToListButton.click();

    assertNull(ticketLayout.getDetail());
    assertNull(grid.asSingleSelect().getValue());
    assertTrue(queue.isVisible());
    assertEquals(List.of(new NavigationState(Category.ALL, null)), navigationChanges);

    component.refreshTicketWorkspace();
    assertNull(ticketLayout.getDetail());
    component.openTicket("10001");

    assertSame(ticketPanel, ticketLayout.getDetail());
    assertEquals("Diese Antwort ist noch ein Entwurf.", draft.getValue());
    assertEquals(1, replyTabs.getSelectedIndex());
    assertEquals("false", focus.getElement().getAttribute("aria-pressed"));
  }

  private Ticket filterTicket(Long id, Status status, Long assignee) {
    return filterTicket(id, status, assignee, 0);
  }

  /** UI-Antworten des Dienstes; die echten Datenbankfilter werden im H2-Diensttest geprüft. */
  private void stubInbox(SupportTicketService mockSupportTicketService, List<Ticket> values) {
    when(mockSupportTicketService.findForAdministration(eq(mockHttpRequest), anyString()))
        .thenAnswer(call -> {
          String number = call.getArgument(1);
          return values.stream()
              .filter(ticket -> SupportTicketService.ticketNumber(ticket.id()).equals("#" + number))
              .findFirst()
              .orElse(null);
        });
    when(mockSupportTicketService.loadTicketInbox(eq(mockHttpRequest), any(), any()))
        .thenAnswer(call -> {
          Long selectedId = call.getArgument(1);
          SupportTicketService.InboxQuery query = call.getArgument(2);
          Long viewer = mockSupportTicketService.administratorId(mockHttpRequest);
          List<Ticket> matches =
              values.stream()
                  .filter(ticket -> query.filter().matchesMetadata(ticket, viewer))
                  .filter(ticket ->
                      query.filter().reading() == Reading.ALL || ticket.unreadMessages() > 0)
                  .toList();
          int page = Math.min(query.page(), Math.max(0, (matches.size() - 1) / query.size()));
          List<Ticket> rows =
              matches.stream().skip((long) page * query.size()).limit(query.size()).toList();
          Ticket selected =
              values.stream()
                  .filter(ticket -> ticket.id().equals(selectedId))
                  .filter(ticket -> query.filter().matchesMetadata(ticket, viewer))
                  .findFirst()
                  .orElse(null);
          return new SupportTicketService.LiveView(
              viewer,
              rows,
              selected,
              selected == null
                  ? List.of()
                  : mockSupportTicketService.loadTicketConversation(
                      mockHttpRequest, selectedId, true),
              null,
              matches.size(),
              page,
              query.size());
        });
  }

  private Ticket filterTicket(Long id, Status status, Long assignee, long unread) {
    UserIdentity identity =
        assignee == null ? null : new UserIdentity("Alex", "Beispiel", "alex@example.test");
    return new Ticket(
        id,
        0L,
        "Request",
        Type.RECOVERY,
        status,
        Instant.EPOCH,
        Instant.EPOCH,
        assignee,
        identity,
        new InstructionDelivery(null, false),
        false,
        unread,
        false,
        false,
        null,
        false);
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  @SuppressWarnings("unchecked")
  void unreadFilterAndDirectJumpKeepAppliedStateAndExistingDrafts(String language) {
    openTwoFactorPage(language, false);
    SupportTicketService mockSupportTicketService = mock(SupportTicketService.class);
    Ticket unread = filterTicket(1L, Status.IN_PROGRESS, 9L, 2);
    Ticket read = filterTicket(2L, Status.OPEN, null);
    Ticket older = filterTicket(3L, Status.CLOSED, null);
    stubInbox(mockSupportTicketService, List.of(unread, read));
    when(mockSupportTicketService.findForAdministration(mockHttpRequest, "10003"))
        .thenReturn(older);
    when(mockSupportTicketService.administratorId(mockHttpRequest)).thenReturn(9L);
    SupportTicketsComponent component =
        new SupportTicketsComponent(
            messageProperties, mockSupportTicketService, mockHttpRequest, true);
    Grid<Ticket> grid = (Grid<Ticket>) find(component, "support-ticket-grid");
    SupportTicketFilterPanel filters =
        (SupportTicketFilterPanel) find(component, "support-filter-panel");
    ((Button) find(component, "support-filter")).click();
    CosmosSegmentedTabs<Reading> readingFilterTabs =
        (CosmosSegmentedTabs<Reading>) find(filters, "support-filter-reading");
    readingFilterTabs.setValue(Reading.UNREAD);
    filterAction(filters, "support-filter-apply").click();

    assertEquals(List.of(unread), grid.getListDataView().getItems().toList());
    assertEquals(1, filters.activeCount());
    grid.asSingleSelect().setValue(unread);
    component.refreshTicketWorkspace();
    stubInbox(mockSupportTicketService, List.of(filterTicket(1L, Status.IN_PROGRESS, 9L), read));
    component.refreshTicketWorkspace();

    assertEquals(0, grid.getListDataView().getItemCount());
    assertTrue(find(component, "support-ticket-panel").isVisible());
    ((Button) find(component, "support-filter")).click();
    TextField number = (TextField) find(filters, "support-jump-number");

    assertEquals(
        messageProperties.getSupportJumpTicketNumberPlaceholder(), number.getPlaceholder());
    assertEquals(
        messageProperties.getSupportJumpTicketNumberHint(),
        find(filters, "support-jump-info").getElement().getTextRecursively());
    number.setValue("10002");
    ((Button) find(filters, "support-jump")).click();

    assertEquals(read, grid.asSingleSelect().getValue());
    assertEquals(0, filters.activeCount());
    ((Button) find(component, "support-filter")).click();
    stubInbox(mockSupportTicketService, List.of(older));
    number.setValue("#10003");
    ((Button) find(filters, "support-jump")).click();

    assertEquals(older, grid.asSingleSelect().getValue());
    component.refreshTicketWorkspace();

    assertEquals(older, grid.asSingleSelect().getValue());
    ((Button) find(component, "support-filter")).click();
    number.setValue("99999");
    ((Button) find(filters, "support-jump")).click();

    assertEquals(older, grid.asSingleSelect().getValue());
    assertTrue(filters.isOpened());
    filterAction(filters, "support-filter-cancel").click();
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  @SuppressWarnings("unchecked")
  void restoredTicketNavigationDoesNotEchoAndSelectionChangesAreReportedOnce(String language) {
    openTwoFactorPage(language, false);
    SupportTicketService mockSupportTicketService = mock(SupportTicketService.class);
    Ticket ticket = filterTicket(1L, Status.OPEN, null);
    stubInbox(mockSupportTicketService, List.of(ticket));
    when(mockSupportTicketService.administratorId(mockHttpRequest)).thenReturn(9L);
    SupportTicketsComponent component =
        new SupportTicketsComponent(
            messageProperties, mockSupportTicketService, mockHttpRequest, true);
    List<NavigationState> changes = new ArrayList<>();
    component.setNavigationListener(changes::add);

    component.restoreNavigation(Category.RECOVERY, "10001");
    Grid<Ticket> grid = (Grid<Ticket>) find(component, "support-ticket-grid");
    Tabs categories = (Tabs) find(component, "support-ticket-categories");

    assertEquals(1, categories.getSelectedIndex());
    assertEquals(ticket, grid.asSingleSelect().getValue());
    assertTrue(changes.isEmpty());
    assertTrue(find(component, "support-ticket-status-note").isVisible());
    assertEquals(
        messageProperties.getSupportUnassignedHint(),
        find(component, "support-ticket-status-note").getElement().getText());
    assertTrue(
        find(component, "support-ticket-policy")
            .getElement()
            .getTextRecursively()
            .contains(messageProperties.getSupportSecurityPolicy()));

    categories.setSelectedIndex(0);
    component.refreshTicketWorkspace();

    assertEquals(List.of(new NavigationState(Category.ALL, "10001")), changes);

    SupportTicketFilterPanel filters =
        (SupportTicketFilterPanel) find(component, "support-filter-panel");
    ((Button) find(component, "support-filter")).click();
    ((CheckboxGroup<Status>) find(filters, "support-filter-status"))
        .setValue(Set.of(Status.CLOSED));
    filterAction(filters, "support-filter-apply").click();

    assertEquals(new NavigationState(Category.ALL, null), changes.getLast());
    assertEquals(2, changes.size());
    assertTrue(grid.getSelectedItems().isEmpty());

    component.restoreNavigation(Category.RECOVERY, null);

    assertEquals(1, categories.getSelectedIndex());
    assertEquals(2, changes.size());
    assertTrue(grid.getSelectedItems().isEmpty());
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void administrativeStatusHintFollowsTicketTransitionsWithoutEnablingClosedReplies(
      String language) {
    openTwoFactorPage(language, false);
    SupportTicketService mockSupportTicketService = mock(SupportTicketService.class);
    when(mockSupportTicketService.administratorId(mockHttpRequest)).thenReturn(9L);
    stubInbox(mockSupportTicketService, List.of(filterTicket(1L, Status.OPEN, null)));
    SupportTicketsComponent component =
        new SupportTicketsComponent(
            messageProperties, mockSupportTicketService, mockHttpRequest, true);
    component.openTicket("10001");
    Component hint = find(component, "support-ticket-status-note");

    assertTrue(hint.isVisible());
    assertEquals(messageProperties.getSupportUnassignedHint(), hint.getElement().getText());

    stubInbox(mockSupportTicketService, List.of(filterTicket(1L, Status.IN_PROGRESS, 9L)));
    component.refreshTicketWorkspace();

    assertFalse(hint.isVisible());
    assertTrue(find(component, "support-add-reply").isVisible());

    stubInbox(mockSupportTicketService, List.of(filterTicket(1L, Status.CLOSED_BY_REQUESTER, 9L)));
    component.refreshTicketWorkspace();

    assertTrue(hint.isVisible());
    assertEquals(messageProperties.getSupportRequesterClosedHint(), hint.getElement().getText());
    assertFalse(find(component, "support-add-reply").isVisible());
    assertTrue(find(component, "support-close").isVisible());

    stubInbox(mockSupportTicketService, List.of(filterTicket(1L, Status.CLOSED, 9L)));
    component.refreshTexts();

    assertTrue(hint.isVisible());
    assertEquals(messageProperties.getSupportClosedHint(), hint.getElement().getText());
    assertFalse(find(component, "support-add-reply").isVisible());
    assertFalse(find(component, "support-close").isVisible());
  }

  private Button filterAction(SupportTicketFilterPanel panel, String id) {
    Component actions = panel.getFooter().getElement().getChild(0).getComponent().orElseThrow();
    return (Button) find(actions, id);
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void administrationShowsOwnAssignmentOrTheAssignedAdministratorsName(String language) {
    openTwoFactorPage(language, false);
    SupportTicketService mockSupportTicketService = mock(SupportTicketService.class);
    Ticket assigned =
        new Ticket(
            1L,
            0L,
            "Request",
            Type.RECOVERY,
            Status.IN_PROGRESS,
            Instant.EPOCH,
            Instant.EPOCH,
            9L,
            new UserIdentity("Alex", "Beispiel", "alex@example.test"),
            new InstructionDelivery(null, false),
            false,
            0,
            false,
            false,
            new UserIdentity("Riley", "Antrag", "riley@example.test"),
            false);
    stubInbox(mockSupportTicketService, List.of(assigned));
    when(mockSupportTicketService.loadTicketConversation(mockHttpRequest, assigned.id(), true))
        .thenReturn(
            List.of(
                new Reply(
                    42L,
                    "Testanfrage",
                    false,
                    Instant.EPOCH,
                    ReplyAuthor.REQUESTER,
                    SupportReplyEntity.Kind.MESSAGE,
                    null,
                    null,
                    null)));
    when(mockSupportTicketService.administratorId(mockHttpRequest)).thenReturn(9L);
    SupportTicketsComponent component =
        new SupportTicketsComponent(
            messageProperties, mockSupportTicketService, mockHttpRequest, true);
    Component pageHeader = find(component, "support-page-header");

    assertTrue(pageHeader.hasClassName("cosmos-section-header"));
    String headingText = pageHeader.getElement().getTextRecursively();

    assertTrue(headingText.contains(messageProperties.getSupportTitle()));
    assertTrue(headingText.contains(messageProperties.getAdminHeaderTitle()));
    assertTrue(headingText.contains(messageProperties.getSupportPageDescription()));
    assertFalse(headingText.contains(messageProperties.getSupportInboxDescription()));
    @SuppressWarnings("unchecked")
    Grid<Ticket> grid = (Grid<Ticket>) find(component, "support-ticket-grid");
    grid.asSingleSelect().setValue(assigned);
    component.refreshTicketWorkspace();
    @SuppressWarnings("unchecked")
    ComponentRenderer<Component, Ticket> renderer =
        (ComponentRenderer<Component, Ticket>) grid.getColumns().getFirst().getRenderer();

    assertTrue(
        renderer
            .createComponent(assigned)
            .getElement()
            .getTextRecursively()
            .contains(messageProperties.getSupportYou()));
    Component detailAssignee = find(component, "support-detail-assignee");
    Component detailRequester = find(component, "support-detail-requester");

    assertTrue(detailRequester.getElement().getTextRecursively().contains("Riley Antrag"));
    assertTrue(detailRequester.getElement().getTextRecursively().contains("riley@example.test"));
    Component requesterMessage =
        tree(component)
            .filter(part -> part.hasClassName("support-message"))
            .findFirst()
            .orElseThrow();

    assertTrue(requesterMessage.getElement().getTextRecursively().contains("Riley Antrag"));
    assertEquals(1, tree(requesterMessage).filter(OverlayUserIcon.class::isInstance).count());
    assertTrue(
        detailAssignee
            .getElement()
            .getTextRecursively()
            .contains(messageProperties.getSupportYou()));
    assertFalse(detailAssignee.getElement().getTextRecursively().contains("alex@example.test"));
    assertTrue(find(component, "support-ticket-tools").isVisible());
    assertTrue(find(component, "support-instructions").isVisible());
    assertTrue(find(component, "support-ticket-footer").isVisible());
    assertTrue(find(component, "support-add-reply").isVisible());

    assertSupportEditorWarnings(component);

    when(mockSupportTicketService.administratorId(mockHttpRequest)).thenReturn(10L);
    component.refreshTicketWorkspace();
    Component otherAssignee = renderer.createComponent(assigned);

    assertFalse(find(component, "support-ticket-tools").isVisible());
    assertFalse(find(component, "support-ticket-footer").isVisible());
    assertFalse(
        otherAssignee
            .getElement()
            .getTextRecursively()
            .contains(messageProperties.getSupportYou()));
    OverlayUserIcon avatar =
        tree(otherAssignee)
            .filter(OverlayUserIcon.class::isInstance)
            .map(OverlayUserIcon.class::cast)
            .findFirst()
            .orElseThrow();

    assertEquals("Alex Beispiel", avatar.getElement().getAttribute("aria-label"));
    assertFalse(
        detailAssignee
            .getElement()
            .getTextRecursively()
            .contains(messageProperties.getSupportYou()));
    assertTrue(detailAssignee.getElement().getTextRecursively().contains("Alex Beispiel"));
    assertTrue(detailAssignee.getElement().getTextRecursively().contains("alex@example.test"));
    assertEquals(
        1,
        tree(detailAssignee)
            .filter(OverlayUserIcon.class::isInstance)
            .filter(part -> "Alex Beispiel".equals(part.getElement().getAttribute("aria-label")))
            .count());
  }

  private void assertSupportEditorWarnings(SupportTicketsComponent component) {
    Component editor =
        tree(component)
            .filter(part -> part.hasClassName("support-admin-editor"))
            .findFirst()
            .orElseThrow();
    List<Component> notices =
        tree(editor).filter(part -> part.hasClassName("cosmos-security-warning")).toList();

    assertEquals(1, notices.size());
    assertEquals(0, tree(editor).filter(part -> part.hasClassName("support-help-notice")).count());
    Component notice = notices.getFirst();

    assertTrue(
        notice
            .getElement()
            .getTextRecursively()
            .contains(messageProperties.getSupportSecurityNotice()));
    Tabs replyModes = (Tabs) find(component, "support-reply-mode");
    replyModes.setSelectedIndex(1);

    assertTrue(
        notice
            .getElement()
            .getTextRecursively()
            .contains(messageProperties.getSupportInternalSecurityNotice()));
    component.refreshTexts();

    assertTrue(
        notice
            .getElement()
            .getTextRecursively()
            .contains(messageProperties.getSupportInternalSecurityNotice()));
    replyModes.setSelectedIndex(0);

    assertTrue(
        notice
            .getElement()
            .getTextRecursively()
            .contains(messageProperties.getSupportSecurityNotice()));
    assertFalse(
        notice
            .getElement()
            .getTextRecursively()
            .contains(messageProperties.getSupportInternalSecurityNotice()));
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void instructionPreviewUsesCurrentInterfaceLanguageAndUpdatesWhileOpen(String language) {
    openTwoFactorPage(language, false);
    MessageProperties liveTexts = new MessageProperties(new CustomI18NProvider());
    SupportTicketService mockSupportTicketService = mock(SupportTicketService.class);
    Ticket assigned = filterTicket(1L, Status.IN_PROGRESS, 9L);
    stubInbox(mockSupportTicketService, List.of(assigned));
    when(mockSupportTicketService.administratorId(mockHttpRequest)).thenReturn(9L);
    SupportTicketsComponent component =
        new SupportTicketsComponent(liveTexts, mockSupportTicketService, mockHttpRequest, true);
    @SuppressWarnings("unchecked")
    Grid<Ticket> grid = (Grid<Ticket>) find(component, "support-ticket-grid");
    grid.asSingleSelect().setValue(assigned);
    component.refreshTicketWorkspace();
    ((Button) find(component, "support-instructions")).click();

    verify(mockSupportTicketService).validateInstructionPreview(mockHttpRequest, assigned.id());
    Component dialog = find(component, "support-instruction-preview");
    for (String current : List.of(language, "de".equals(language) ? "en" : "de")) {
      Locale locale = Locale.forLanguageTag(current);
      when(vaadinSession.getLocale()).thenReturn(locale);
      component.refreshTexts();
      String expected =
          MessageProperties.forLocale(new CustomI18NProvider(), locale)
              .getSupportRecoveryInstructions();
      RecoveryInstructionsComponent guide =
          tree(dialog)
              .filter(RecoveryInstructionsComponent.class::isInstance)
              .map(RecoveryInstructionsComponent.class::cast)
              .findFirst()
              .orElseThrow();

      assertEquals(expected.substring(0, expected.indexOf('\n')), guide.getHeading());
      assertTrue(dialog.getElement().getTextRecursively().contains(guide.getHeading()));
      String content = guide.getElement().getTextRecursively();
      for (String section : expected.split("\n\n")) {
        for (String line : section.split("\n")) {
          assertTrue(dialog.getElement().getTextRecursively().contains(line), line);
        }
      }
      assertTrue(content.contains(expected.split("\n\n")[6]));
      assertEquals(6, guide.getChildren().count());
    }
    verify(mockSupportTicketService, never()).sendTicketRecoveryInstructions(any(), any(), any());
  }

  @ParameterizedTest
  @ValueSource(strings = {"de", "en"})
  void supportSenderIdentityIsVisibleOnlyInAdministration(String language) {
    openTwoFactorPage(language, false);
    SupportTicketService mockSupportTicketService = mock(SupportTicketService.class);
    Ticket assigned = filterTicket(1L, Status.IN_PROGRESS, 9L);
    UserIdentity author = new UserIdentity("Morgan", "Autor", "morgan@example.test");
    Reply publicReply =
        new Reply(
            41L,
            "Public reply",
            false,
            Instant.EPOCH,
            ReplyAuthor.SUPPORT,
            SupportReplyEntity.Kind.MESSAGE,
            null,
            null,
            author);
    Reply internalNote =
        new Reply(
            42L,
            "Internal note",
            true,
            Instant.EPOCH,
            ReplyAuthor.SUPPORT,
            SupportReplyEntity.Kind.MESSAGE,
            null,
            null,
            author);
    Reply deletedAuthor =
        new Reply(
            43L,
            "Former administrator",
            false,
            Instant.EPOCH,
            ReplyAuthor.SUPPORT,
            SupportReplyEntity.Kind.MESSAGE,
            null,
            null,
            null);
    when(mockSupportTicketService.administratorId(mockHttpRequest)).thenReturn(9L);
    for (boolean administration : List.of(true, false)) {
      List<Reply> messages =
          administration
              ? List.of(publicReply, internalNote, deletedAuthor)
              : List.of(publicReply, deletedAuthor);
      if (administration) {
        stubInbox(mockSupportTicketService, List.of(assigned));
      } else {
        when(mockSupportTicketService.listTicketsForViewer(mockHttpRequest, false))
            .thenReturn(List.of(assigned));
      }
      when(mockSupportTicketService.loadTicketConversation(
              mockHttpRequest, assigned.id(), administration))
          .thenReturn(messages);
      SupportTicketsComponent component =
          new SupportTicketsComponent(
              messageProperties, mockSupportTicketService, mockHttpRequest, administration);
      component.openTicket("10001");
      List<Component> entries =
          tree(component).filter(part -> part.hasClassName("support-message")).toList();

      assertEquals(messages.size(), entries.size());
      for (int index = 0; index < entries.size(); index++) {
        Component entry = entries.get(index);
        boolean identified = administration && messages.get(index).actor() != null;
        Component sender =
            tree(entry)
                .filter(part -> part.hasClassName("support-message-sender"))
                .findFirst()
                .orElseThrow();

        assertEquals(
            identified ? "Morgan Autor" : messageProperties.getSupportMessageSupport(),
            sender.getElement().getText());
        assertEquals(
            identified ? 1 : 0, tree(entry).filter(OverlayUserIcon.class::isInstance).count());
        if (!administration) {
          assertFalse(entry.getElement().getTextRecursively().contains("Morgan"));
          assertFalse(entry.getElement().getTextRecursively().contains(author.email()));
        }
      }
    }
  }

  private Component find(Component root, String id) {
    if (root.getId().filter(id::equals).isPresent()) {
      return root;
    }
    return ComponentTestTree.streamChildComponents(root)
        .map(child -> findOrNull(child, id))
        .filter(java.util.Objects::nonNull)
        .findFirst()
        .orElseThrow();
  }

  private Stream<Component> tree(Component root) {
    return ComponentTestTree.streamComponentTree(root);
  }

  private Component findOrNull(Component root, String id) {
    if (root.getId().filter(id::equals).isPresent()) {
      return root;
    }
    return ComponentTestTree.streamChildComponents(root)
        .map(child -> findOrNull(child, id))
        .filter(java.util.Objects::nonNull)
        .findFirst()
        .orElse(null);
  }
}
