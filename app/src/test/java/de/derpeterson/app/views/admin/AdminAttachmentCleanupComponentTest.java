package de.derpeterson.app.views.admin;

import static de.derpeterson.app.ConfirmDialogTestActions.click;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Switch;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.server.VaadinSession;
import de.derpeterson.app.helper.ui.NotificationHelper;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.model.AttachmentCleanupRun;
import de.derpeterson.app.model.AttachmentCleanupRun.Outcome;
import de.derpeterson.app.model.AttachmentCleanupRun.Trigger;
import de.derpeterson.app.repository.UserRepository.NotificationTargetRow;
import de.derpeterson.app.service.AttachmentCleanupService;
import de.derpeterson.app.ui.components.PortalConfirmationDialog;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.util.ReflectionTestUtils;

class AdminAttachmentCleanupComponentTest {
  private final AttachmentCleanupService cleanup = mock(AttachmentCleanupService.class);
  private final MessageProperties texts = new MessageProperties(new CustomI18NProvider());
  private final UI ui = new UI();
  private AdminAttachmentCleanupComponent view;
  private PortalConfirmationDialog confirmation;
  private NotificationTargetRow ada;
  private NotificationTargetRow ben;

  @BeforeEach
  void attachAssistant() {
    VaadinSession session = mock(VaadinSession.class);
    when(session.hasLock()).thenReturn(true);
    when(session.getLocale()).thenReturn(Locale.GERMANY);
    VaadinSession.setCurrent(session);
    ui.getInternals().setSession(session);
    UI.setCurrent(ui);
    ada = account(20L, "Ada", "Meyer", "ada@example.test");
    ben = account(21L, "Ben", "Klein", "ben@example.test");
    when(cleanup.listAccounts()).thenReturn(List.of(ada, ben));
    when(cleanup.history(anyInt(), anyInt())).thenReturn(Page.empty());
    view = new AdminAttachmentCleanupComponent(texts, cleanup);
    ui.add(view);
    confirmation = (PortalConfirmationDialog) ReflectionTestUtils.getField(view, "confirmation");
  }

  @AfterEach
  void detachAssistant() {
    ui.remove(view);
    NotificationHelper.getInstance().closeAndClearAllNotifications();
    UI.setCurrent(null);
    VaadinSession.setCurrent(null);
  }

  @Test
  void defaultManualRunPassesAllAccountsAndRetainsTheAgeLimit() {
    when(cleanup.requestManual(null, false)).thenReturn(true);
    clickManual();
    MultiSelectComboBox<?> users = selection();

    assertEquals(List.of(texts.getAdminAttachmentCleanupAllUsers()), selectedLabels(users));
    assertFalse(forceSwitch().getValue());
    assertFalse(warning().isVisible());

    submit();

    assertFalse(confirmation.isOpened());
    verify(cleanup).requestManual(null, false);
  }

  @ParameterizedTest
  @ValueSource(ints = {1, 2})
  void immediateRunWarnsAboutItsScopeAndSubmitsOnlySelectedAccounts(int accountCount) {
    clickManual();
    selectAccounts(selection(), accountCount);
    forceSwitch().setValue(true);

    String scope =
        accountCount == 1 ? "Ada Meyer" : texts.getAdminAttachmentCleanupUserScope(accountCount);
    assertTrue(warning().isVisible());
    assertTrue(
        warning()
            .getElement()
            .getTextRecursively()
            .contains(texts.getAdminAttachmentCleanupForceWarning(scope)));

    submit();

    verify(cleanup).requestManual(accountCount == 1 ? Set.of(20L) : Set.of(20L, 21L), true);
  }

  @Test
  void dismissedConfirmationLeavesNoCleanupAction() {
    clickManual();
    Button cancel = (Button) ReflectionTestUtils.getField(confirmation, "cancelButton");
    click(cancel);
    submit();

    assertFalse(confirmation.isOpened());
    verify(cleanup).listAccounts();
    verify(cleanup, never()).requestManual(any(), anyBoolean());
  }

  @Test
  void runningAssistantRestoresTheExistingPollIntervalWhenItFinishes() {
    ui.setPollInterval(5000);
    Button refresh = find(view, "admin-attachment-cleanup-refresh", Button.class);
    Button run = find(view, "admin-attachment-cleanup-manual", Button.class);
    Badge status = find(view, "admin-attachment-cleanup-status", Badge.class);
    when(cleanup.isRunning()).thenReturn(true);

    refresh.click();

    assertFalse(run.isEnabled());
    assertEquals(1000, ui.getPollInterval());
    assertEquals(texts.getAdminQueueCleanupStatusRunning(), status.getText());
    AttachmentCleanupRun finished =
        new AttachmentCleanupRun(
            Instant.EPOCH, Trigger.AUTOMATIC, null, null, false, new Outcome(true, 1, 2048));
    when(cleanup.isRunning()).thenReturn(false);
    when(cleanup.history(0, 1)).thenReturn(new PageImpl<>(List.of(finished)));
    refresh.click();

    assertTrue(run.isEnabled());
    assertEquals(5000, ui.getPollInterval());
    assertEquals(texts.getAdminQueueCleanupStatusCompleted(), status.getText());
  }

  @Test
  void historyLoadsSelectedAccountIdentitiesAndRefreshesTheTable() {
    AttachmentCleanupRun requested =
        new AttachmentCleanupRun(
            Instant.EPOCH, Trigger.REQUEST, Set.of(20L), 31L, true, new Outcome(true, 2, 1024));
    AttachmentCleanupRun allAccounts =
        new AttachmentCleanupRun(
            Instant.EPOCH, Trigger.AUTOMATIC, null, null, false, new Outcome(false, 0, 0));
    when(cleanup.history(anyInt(), anyInt()))
        .thenReturn(new PageImpl<>(List.of(requested, allAccounts)));
    when(cleanup.listHistoryAccounts(Set.of(20L))).thenReturn(List.of(ada));
    Details history = (Details) ReflectionTestUtils.getField(view, "history");

    history.setOpened(true);

    Grid<?> grid = (Grid<?>) ReflectionTestUtils.getField(view, "grid");
    assertEquals(List.of(requested, allAccounts), grid.getListDataView().getItems().toList());
    verify(cleanup).listHistoryAccounts(Set.of(20L));
    verify(cleanup).listAccounts();
    Component renderedRequest = historyCell("scopeCell", requested);
    assertEquals(
        "Ada Meyer",
        children(renderedRequest)
            .filter(Button.class::isInstance)
            .map(Button.class::cast)
            .findFirst()
            .orElseThrow()
            .getText());
    Anchor ticket =
        children(renderedRequest)
            .filter(Anchor.class::isInstance)
            .map(Anchor.class::cast)
            .findFirst()
            .orElseThrow();
    assertTrue(ticket.getHref().contains("section=support&tab=draft_storage&ticket="));
    assertTrue(renderedRequest.getElement().getTextRecursively().contains("ada@example.test"));
    Component renderedAll = historyCell("scopeCell", allAccounts);
    assertTrue(
        renderedAll
            .getElement()
            .getTextRecursively()
            .contains(texts.getAdminAttachmentCleanupAllUsers()));
  }

  @Test
  void anImmediateManualRunShowsTwoBadgesAndTheNumberOfSelectedAccounts() {
    AttachmentCleanupRun selected =
        new AttachmentCleanupRun(
            Instant.EPOCH,
            Trigger.MANUAL,
            Set.of(20L, 21L),
            null,
            true,
            new Outcome(true, 2, 1024));
    when(cleanup.history(anyInt(), anyInt())).thenReturn(new PageImpl<>(List.of(selected)));
    when(cleanup.listHistoryAccounts(Set.of(20L, 21L))).thenReturn(List.of(ada, ben));
    Details history = (Details) ReflectionTestUtils.getField(view, "history");
    history.setOpened(true);

    Component triggers = historyCell("triggerBadge", selected);
    assertEquals(
        List.of(texts.getAdminQueueHistoryManual(), texts.getAdminAttachmentCleanupForced()),
        children(triggers)
            .filter(Badge.class::isInstance)
            .map(Badge.class::cast)
            .map(Badge::getText)
            .toList());
    Component scope = historyCell("scopeCell", selected);
    assertTrue(
        scope
            .getElement()
            .getTextRecursively()
            .contains(texts.getAdminAttachmentCleanupUserScope(2)));
  }

  private Component historyCell(String factory, AttachmentCleanupRun run) {
    return ReflectionTestUtils.invokeMethod(view, factory, run);
  }

  private void clickManual() {
    find(view, "admin-attachment-cleanup-manual", Button.class).click();
    assertTrue(confirmation.isOpened());
  }

  private void submit() {
    Button confirm = (Button) ReflectionTestUtils.getField(confirmation, "confirmButton");
    click(confirm);
  }

  private MultiSelectComboBox<?> selection() {
    return (MultiSelectComboBox<?>) ReflectionTestUtils.getField(view, "cleanupUserSelection");
  }

  private Switch forceSwitch() {
    return find(context(), "admin-attachment-cleanup-force", Switch.class);
  }

  private Component warning() {
    return children(context())
        .filter(component -> component.getClassNames().contains("cosmos-security-warning"))
        .findFirst()
        .orElseThrow();
  }

  private Div context() {
    return (Div) ReflectionTestUtils.getField(confirmation, "confirmationContextDiv");
  }

  private static <T> void selectAccounts(MultiSelectComboBox<T> comboBox, int accountCount) {
    comboBox.setValue(
        Set.copyOf(comboBox.getListDataView().getItems().skip(1).limit(accountCount).toList()));
  }

  private static <T> List<String> selectedLabels(MultiSelectComboBox<T> comboBox) {
    return comboBox.getValue().stream().map(comboBox.getItemLabelGenerator()).toList();
  }

  private static <T> T find(Component root, String id, Class<T> type) {
    return children(root)
        .filter(child -> child.getId().orElse("").equals(id))
        .map(type::cast)
        .findFirst()
        .orElseThrow();
  }

  private static Stream<Component> children(Component root) {
    return Stream.concat(
        Stream.of(root), root.getChildren().flatMap(AdminAttachmentCleanupComponentTest::children));
  }

  private static NotificationTargetRow account(
      Long id, String firstName, String lastName, String email) {
    NotificationTargetRow row = mock(NotificationTargetRow.class);
    when(row.getId()).thenReturn(id);
    when(row.getFirstName()).thenReturn(firstName);
    when(row.getLastName()).thenReturn(lastName);
    when(row.getEmail()).thenReturn(email);
    return row;
  }
}
