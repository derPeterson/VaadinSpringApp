package de.derpeterson.app.views.admin;

import static de.derpeterson.app.helper.logging.LogSafety.safeFailure;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.badge.BadgeVariant;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Switch;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.popover.Popover;
import com.vaadin.flow.component.popover.PopoverPosition;
import com.vaadin.flow.component.shared.Tooltip;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.shared.Registration;
import de.derpeterson.app.config.AppRouteConstants;
import de.derpeterson.app.helper.ui.CompactText;
import de.derpeterson.app.helper.ui.FileSizeText;
import de.derpeterson.app.helper.ui.NotificationHelper;
import de.derpeterson.app.helper.ui.NotificationHelper.NotificationType;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.i18n.UserNotificationTexts;
import de.derpeterson.app.model.AttachmentCleanupRun;
import de.derpeterson.app.model.AttachmentCleanupRun.Trigger;
import de.derpeterson.app.repository.UserRepository.NotificationTargetRow;
import de.derpeterson.app.service.AttachmentCleanupService;
import de.derpeterson.app.service.SupportTicketService;
import de.derpeterson.app.service.UserNotificationService.Target;
import de.derpeterson.app.ui.components.AppIcon;
import de.derpeterson.app.ui.components.CosmosCardComponent;
import de.derpeterson.app.ui.components.CosmosComboBoxStyling;
import de.derpeterson.app.ui.components.CosmosCssClasses;
import de.derpeterson.app.ui.components.CosmosPagination;
import de.derpeterson.app.ui.components.NotificationRecipientPopover;
import de.derpeterson.app.ui.components.PortalConfirmationDialog;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;

@Slf4j
public final class AdminAttachmentCleanupComponent extends CosmosCardComponent {
  private record Account(Long id, String name, String email) implements Serializable {}

  private final MessageProperties texts;
  private final transient AttachmentCleanupService cleanup;
  private final H3 title = new H3();
  private final Span description = new Span();
  private final FormLayout settings = new FormLayout();
  private final Span warningTitle = new Span();
  private final Span warningText = new Span();
  private final Span statusTitle = new Span();
  private final Badge status = new Badge();
  private final Span lastRun = new Span();
  private final Span manualHint = new Span();
  private final Button refresh = new Button(AppIcon.REFRESH.create());
  private final Button run = new Button(AppIcon.BRUSH_CLEANING.create());
  private final Details history = new Details();
  private final Span historyTitle = new Span();
  private final Span historyEmpty = new Span();
  private final Grid<AttachmentCleanupRun> grid = new Grid<>();
  private final Grid.Column<AttachmentCleanupRun> timeColumn;
  private final Grid.Column<AttachmentCleanupRun> sourceColumn;
  private final Grid.Column<AttachmentCleanupRun> outcomeColumn;
  private final Grid.Column<AttachmentCleanupRun> scopeColumn;
  private final Grid.Column<AttachmentCleanupRun> resultColumn;
  private final CosmosPagination pagination;
  private final Div paginationFooter;
  private final PortalConfirmationDialog confirmation;
  private transient Registration pollRegistration;
  private int previousPollInterval;
  private int pageIndex;
  private Map<Long, Account> historyAccounts = Map.of();
  private List<Target> allHistoryAccounts = List.of();
  private MultiSelectComboBox<Account> cleanupUserSelection;

  public AdminAttachmentCleanupComponent(
      MessageProperties texts, AttachmentCleanupService cleanup) {
    this.texts = texts;
    this.cleanup = cleanup;
    setId("admin-attachment-cleanup");
    addClassNames("admin-mail-queue-resolution", CosmosCssClasses.PANEL_CARD);
    setWidth(null);
    title.addClassName(CosmosCssClasses.PANEL_TITLE);
    description.addClassName(CosmosCssClasses.PANEL_DESCRIPTION);
    VerticalLayout heading = vertical(title, description);
    heading.addClassName(CosmosCssClasses.PANEL_HEADING);
    Span icon = new Span(AppIcon.BRUSH_CLEANING.create());
    icon.addClassName(CosmosCssClasses.PANEL_ICON);
    HorizontalLayout header = new HorizontalLayout(icon, heading);
    header.setAlignItems(Alignment.CENTER);
    header.addClassName(CosmosCssClasses.PANEL_HEADER);

    settings.setWidthFull();
    settings.setResponsiveSteps(
        new FormLayout.ResponsiveStep("0", 1), new FormLayout.ResponsiveStep("700px", 2));
    settings.addClassName("admin-queue-cleanup-fields");
    warningTitle.addClassName("cosmos-security-warning-label");
    VerticalLayout content =
        vertical(settings, warning(new Span(warningTitle, warningText)), createStatus());
    content.addClassName("admin-queue-cleanup-content");

    timeColumn =
        grid.addColumn(item ->
                UserNotificationTexts.formatNotificationTimestamp(
                    item.getStartedAt(), CustomI18NProvider.getCurrentLocale()))
            .setAutoWidth(true);
    sourceColumn = grid.addComponentColumn(this::triggerBadge).setAutoWidth(true);
    outcomeColumn = grid.addComponentColumn(this::outcomeBadge).setAutoWidth(true);
    scopeColumn = grid.addComponentColumn(this::scopeCell).setAutoWidth(true);
    resultColumn = grid.addColumn(this::resultLabel).setAutoWidth(true);
    grid.setSelectionMode(Grid.SelectionMode.NONE);
    grid.addThemeVariants(GridVariant.ROW_STRIPES);
    grid.addClassName(CosmosCssClasses.ADMIN_GRID);
    grid.setAllRowsVisible(true);
    historyEmpty.addClassName("admin-grid-empty-title");
    Div emptyState = new Div(AppIcon.BRUSH_CLEANING.create(), historyEmpty);
    emptyState.addClassName("admin-grid-empty");
    grid.setEmptyStateComponent(emptyState);
    pagination = new CosmosPagination(texts, this::loadHistory, _ -> loadHistory(0));
    paginationFooter = new Div(pagination);
    paginationFooter.addClassName("cosmos-panel-footer");
    paginationFooter.setVisible(false);
    VerticalLayout historyContent = vertical(grid, paginationFooter);
    historyContent.addClassName("admin-queue-cleanup-history-content");
    history.setSummary(historyTitle);
    history.setWidthFull();
    history.addClassName("admin-queue-cleanup-history-details");
    history.add(historyContent);
    history.addOpenedChangeListener(event -> {
      if (event.isOpened()) {
        loadHistory(pageIndex);
      }
    });
    VerticalLayout historyContainer = vertical(history);
    historyContainer.addClassName("admin-queue-cleanup-history");
    content.add(info(manualHint), historyContainer);

    confirmation = new PortalConfirmationDialog(texts, "admin-attachment-cleanup-confirm");
    // Die offene Mehrfachauswahl kann einen Klick im Dialog an das Backdrop weiterreichen.
    confirmation.setCloseOnBackdropClick(false);
    confirmation
        .getElement()
        .addEventListener(
            "pointerdown",
            _ -> {
              if (cleanupUserSelection != null) {
                cleanupUserSelection.setOpened(false);
              }
            })
        .setFilter(
            """
            !event.composedPath().some(node => node.localName?.startsWith('vaadin-multi-select-combo-box'))
            """);
    confirmation.addClosedListener(_ -> cleanupUserSelection = null);
    confirmation.addClassName("admin-queue-cleanup-confirmation");
    add(header, content, confirmation);
    addAttachListener(_ -> refreshStatus());
    addDetachListener(event -> {
      stopPolling(event.getUI());
      confirmation.close();
    });
    refreshTexts();
  }

  private HorizontalLayout createStatus() {
    statusTitle.addClassName("admin-queue-cleanup-status-title");
    status.setId("admin-attachment-cleanup-status");
    HorizontalLayout statusHeading = new HorizontalLayout(statusTitle, status);
    statusHeading.setAlignItems(Alignment.CENTER);
    statusHeading.addClassName("admin-queue-cleanup-status-heading");
    lastRun.addClassName("admin-queue-cleanup-output");
    VerticalLayout statusCopy = vertical(statusHeading, lastRun);
    statusCopy.setWidthFull();
    run.setId("admin-attachment-cleanup-manual");
    run.addClassName(CosmosCssClasses.DELETE_BUTTON);
    run.addClickListener(_ -> openConfirmation());
    refresh.setId("admin-attachment-cleanup-refresh");
    refresh.addClickListener(_ -> {
      if (refreshStatus()) {
        NotificationHelper.getInstance()
            .showTextNotification(
                texts::getBaseSuccessTitle,
                texts::getAdminQueueCleanupRefreshSuccess,
                NotificationType.SUCCESS);
      }
    });
    HorizontalLayout actions = new HorizontalLayout(refresh, run);
    actions.addClassName("admin-queue-cleanup-actions");
    HorizontalLayout statusRow =
        new HorizontalLayout(AppIcon.TERMINAL.create(), statusCopy, actions);
    statusRow.setAlignItems(Alignment.CENTER);
    statusRow.addClassName("admin-queue-cleanup-status");
    return statusRow;
  }

  public void setSettingsFields(Component... fields) {
    settings.add(fields);
  }

  public void refreshTexts() {
    title.setText(texts.getAdminAttachmentCleanupTitle());
    description.setText(texts.getAdminAttachmentCleanupDescription());
    warningTitle.setText(texts.getSupportSecurityNoticeLabel() + " ");
    warningText.setText(texts.getAdminAttachmentCleanupWarning());
    statusTitle.setText(texts.getAdminQueueCleanupStatusTitle());
    manualHint.setText(texts.getAdminAttachmentCleanupManualHint());
    run.setText(texts.getAdminQueueCleanupManualTitle());
    refresh.setTooltipText(texts.getAdminQueueHistoryRefreshTooltip());
    refresh.setAriaLabel(texts.getAdminQueueHistoryRefreshTooltip());
    historyTitle.setText(texts.getAdminQueueHistoryTitle());
    historyEmpty.setText(texts.getAdminQueueHistoryEmpty());
    timeColumn.setHeader(texts.getAdminAttachmentCleanupRunTime());
    sourceColumn.setHeader(texts.getAdminQueueHistoryTrigger());
    outcomeColumn.setHeader(texts.getAdminQueueHistoryOutcome());
    scopeColumn.setHeader(texts.getAdminAttachmentCleanupScopeColumn());
    resultColumn.setHeader(texts.getAdminAttachmentCleanupResultColumn());
    if (isAttached()) {
      refreshStatus();
    }
  }

  private boolean refreshStatus() {
    try {
      boolean running = cleanup.isRunning();
      AttachmentCleanupRun latest = cleanup.history(0, 1).stream().findFirst().orElse(null);
      if (running) {
        setStatus(status, texts.getAdminQueueCleanupStatusRunning(), BadgeVariant.WARNING);
      } else if (latest != null) {
        setOutcome(status, latest);
      } else {
        status.removeThemeVariants(BadgeVariant.WARNING, BadgeVariant.SUCCESS, BadgeVariant.ERROR);
        status.setText(texts.getAdminQueueCleanupNeverRun());
      }
      String timestamp =
          latest == null
              ? "—"
              : UserNotificationTexts.formatNotificationTimestamp(
                  latest.getStartedAt(), CustomI18NProvider.getCurrentLocale());
      CompactText.setText(
          lastRun,
          texts.getAdminAttachmentCleanupLastRun(timestamp)
              + "\n"
              + (latest == null ? "—" : resultLabel(latest)));
      run.setEnabled(!running);
      updatePolling(running);
      if (!running && history.isOpened()) {
        return loadHistory(pageIndex);
      }
      return true;
    } catch (RuntimeException failure) {
      showFailure(failure, texts::getAdminQueueHistoryRefreshFailed);
      return false;
    }
  }

  private boolean loadHistory(int requestedPage) {
    try {
      int pageSize = pagination.getPageSize();
      Page<AttachmentCleanupRun> results = cleanup.history(requestedPage, pageSize);
      if (requestedPage > 0 && !results.hasContent()) {
        results = cleanup.history(Math.max(0, results.getTotalPages() - 1), pageSize);
      }
      pageIndex = results.getNumber();
      Set<Long> requestedAccountIds =
          results.stream()
              .flatMap(item -> item.selectedAccountIds().stream())
              .collect(Collectors.toSet());
      historyAccounts =
          cleanup.listHistoryAccounts(requestedAccountIds).stream()
              .map(AdminAttachmentCleanupComponent::account)
              .collect(Collectors.toMap(Account::id, item -> item));
      allHistoryAccounts =
          results.stream().anyMatch(item -> item.getSelectedAccounts() == null)
              ? cleanup.listAccounts().stream()
                  .map(AdminAttachmentCleanupComponent::account)
                  .map(AdminAttachmentCleanupComponent::target)
                  .toList()
              : List.of();
      historyEmpty.setText(texts.getAdminQueueHistoryEmpty());
      grid.setItems(results.getContent());
      paginationFooter.setVisible(results.hasContent());
      pagination.showPage(
          pageIndex, results.getTotalElements(), pageSize, results.getNumberOfElements());
      return true;
    } catch (RuntimeException failure) {
      historyEmpty.setText(texts.getAdminQueueHistoryUnavailable());
      grid.setItems(List.of());
      paginationFooter.setVisible(false);
      showFailure(failure, texts::getAdminQueueHistoryRefreshFailed);
      return false;
    }
  }

  private void openConfirmation() {
    try {
      Account allAccounts = new Account(null, texts.getAdminAttachmentCleanupAllUsers(), "");
      List<Account> options = new ArrayList<>();
      options.add(allAccounts);
      cleanup.listAccounts().stream()
          .map(AdminAttachmentCleanupComponent::account)
          .forEach(options::add);
      MultiSelectComboBox<Account> users = accountSelection(options, allAccounts);
      cleanupUserSelection = users;
      Switch force = new Switch(texts.getAdminAttachmentCleanupForce());
      force.setId("admin-attachment-cleanup-force");
      force.addClassName("admin-attachment-cleanup-force");
      Span forceText = new Span();
      HorizontalLayout forceWarning = warning(forceText);
      forceWarning.setVisible(false);
      users.addValueChangeListener(event -> {
        if (event.isFromClient()) {
          Set<Account> selected = event.getValue();
          if (selected.isEmpty()
              || selected.contains(allAccounts) && !event.getOldValue().contains(allAccounts)) {
            users.setValue(Set.of(allAccounts));
            force.setValue(false);
          } else if (selected.contains(allAccounts) && selected.size() > 1) {
            users.deselect(allAccounts);
          }
        }
        updateForceWarning(users, allAccounts, force, forceText, forceWarning);
      });
      force.addValueChangeListener(
          _ -> updateForceWarning(users, allAccounts, force, forceText, forceWarning));
      VerticalLayout details =
          vertical(
              users,
              force,
              forceWarning,
              info(new Span(texts.getAdminAttachmentCleanupManualInfo())));
      details.addClassName("admin-queue-cleanup-confirmation-details");
      confirmation.open(
          new PortalConfirmationDialog.Prompt(
              texts::getAdminQueueCleanupManualTitle,
              texts::getAdminAttachmentCleanupTitle,
              texts::getAdminAttachmentCleanupQuestion,
              texts::getAdminAttachmentCleanupManualExplanation,
              () -> details,
              () -> "",
              texts::getAdminQueueCleanupRun,
              true,
              AppIcon.BRUSH_CLEANING::create),
          () -> runManual(users.getValue(), allAccounts, force.getValue()));
    } catch (RuntimeException failure) {
      showFailure(failure);
    }
  }

  private MultiSelectComboBox<Account> accountSelection(
      List<Account> options, Account allAccounts) {
    MultiSelectComboBox<Account> users =
        new MultiSelectComboBox<>(texts.getAdminAttachmentCleanupUsers());
    users.setId("admin-attachment-cleanup-users");
    users.setWidthFull();
    users.setItemLabelGenerator(Account::name);
    users.setRenderer(
        new ComponentRenderer<>(item -> {
          Div label = new Div(new Span(item.name()));
          label.addClassName("admin-notification-recipient-label");
          if (item.id() != null) {
            label.add(new Span(item.email()));
          }
          return label;
        }));
    users.setItems(
        (item, filter) ->
            (item.name() + " " + item.email())
                .toLowerCase(CustomI18NProvider.getCurrentLocale())
                .contains(filter.toLowerCase(CustomI18NProvider.getCurrentLocale())),
        options);
    CosmosComboBoxStyling.styleCompactMultiSelect(users);
    users.setValue(Set.of(allAccounts));
    return users;
  }

  private static Account account(NotificationTargetRow row) {
    String name = (row.getFirstName() + " " + row.getLastName()).strip();
    return new Account(row.getId(), name.isEmpty() ? row.getEmail() : name, row.getEmail());
  }

  private static Target target(Account account) {
    return new Target(account.id(), account.name(), account.email());
  }

  private void updateForceWarning(
      MultiSelectComboBox<Account> users,
      Account allAccounts,
      Switch force,
      Span text,
      HorizontalLayout warning) {
    Set<Account> selected = users.getValue();
    String scope;
    if (selected.contains(allAccounts) || selected.isEmpty()) {
      scope = allAccounts.name();
    } else if (selected.size() == 1) {
      scope = selected.iterator().next().name();
    } else {
      scope = texts.getAdminAttachmentCleanupUserScope(selected.size());
    }
    text.setText(texts.getAdminAttachmentCleanupForceWarning(scope));
    warning.setVisible(force.getValue());
  }

  private void runManual(Set<Account> selected, Account allAccounts, boolean force) {
    try {
      Set<Long> scope =
          selected.contains(allAccounts)
              ? null
              : selected.stream().map(Account::id).collect(Collectors.toUnmodifiableSet());
      if (cleanup.requestManual(scope, force)) {
        NotificationHelper.getInstance()
            .showTextNotification(
                texts::getBaseSuccessTitle,
                texts::getAdminAttachmentCleanupStarted,
                NotificationType.SUCCESS);
      }
      refreshStatus();
    } catch (RuntimeException failure) {
      showFailure(failure);
    }
  }

  private void updatePolling(boolean running) {
    getUI()
        .ifPresent(ui -> {
          if (running && pollRegistration == null) {
            previousPollInterval = ui.getPollInterval();
            if (previousPollInterval <= 0 || previousPollInterval > 1000) {
              ui.setPollInterval(1000);
            }
            pollRegistration = ui.addPollListener(_ -> refreshStatus());
          } else if (!running) {
            stopPolling(ui);
          }
        });
  }

  private void stopPolling(UI ui) {
    if (pollRegistration != null) {
      pollRegistration.remove();
      pollRegistration = null;
      if (ui.getPollInterval() == 1000) {
        ui.setPollInterval(previousPollInterval);
      }
    }
  }

  private Component triggerBadge(AttachmentCleanupRun item) {
    Badge badge = new Badge();
    badge.addClassName(CosmosCssClasses.TABLE_STATUS_BADGE);
    if (item.getTriggerType() == Trigger.AUTOMATIC) {
      badge.setText(texts.getAdminQueueHistoryAutomatic());
      badge.addClassName("admin-queue-cleanup-automatic-badge");
    } else if (item.getTriggerType() == Trigger.REQUEST) {
      badge.setText(texts.getDraftStorageRunOnRequest());
    } else {
      badge.setText(texts.getAdminQueueHistoryManual());
      badge.addThemeVariants(BadgeVariant.WARNING);
      if (item.isForced()) {
        Badge immediate = new Badge(texts.getAdminAttachmentCleanupForced());
        immediate.addClassName(CosmosCssClasses.TABLE_STATUS_BADGE);
        immediate.addThemeVariants(BadgeVariant.ERROR);
        VerticalLayout badges = vertical(badge, immediate);
        badges.addClassName("admin-attachment-cleanup-trigger-badges");
        return badges;
      }
    }
    return badge;
  }

  private Badge outcomeBadge(AttachmentCleanupRun item) {
    Badge badge = new Badge();
    badge.addClassName(CosmosCssClasses.TABLE_STATUS_BADGE);
    setOutcome(badge, item);
    return badge;
  }

  private void setOutcome(Badge badge, AttachmentCleanupRun item) {
    if (item.isSuccessful()) {
      setStatus(badge, texts.getAdminQueueCleanupStatusCompleted(), BadgeVariant.SUCCESS);
    } else {
      setStatus(badge, texts.getAdminQueueCleanupStatusFailed(), BadgeVariant.ERROR);
    }
  }

  private static void setStatus(Badge badge, String label, BadgeVariant variant) {
    badge.removeThemeVariants(BadgeVariant.WARNING, BadgeVariant.SUCCESS, BadgeVariant.ERROR);
    badge.addThemeVariants(variant);
    badge.setText(label);
  }

  private Component scopeCell(AttachmentCleanupRun item) {
    Long targetAccountId = item.getTargetAccountId();
    if (targetAccountId != null) {
      return accountDetails(
          historyAccounts.get(targetAccountId),
          texts.getAdminAttachmentCleanupAccountScope(targetAccountId),
          item.getTicketId());
    }
    boolean allAccounts = item.getSelectedAccounts() == null;
    String label =
        allAccounts
            ? texts.getAdminAttachmentCleanupAllUsers()
            : texts.getAdminAttachmentCleanupUserScope(item.getSelectedAccounts());
    List<Target> accounts =
        allAccounts
            ? allHistoryAccounts
            : item.selectedAccountIds().stream()
                .map(historyAccounts::get)
                .filter(Objects::nonNull)
                .map(AdminAttachmentCleanupComponent::target)
                .toList();
    Button detailsButton = scopeButton(label);
    NotificationRecipientPopover popover =
        new NotificationRecipientPopover(
            detailsButton,
            accounts,
            texts,
            "admin-attachment-cleanup-accounts-" + item.getId(),
            label,
            "");
    return new Div(detailsButton, popover);
  }

  private static Button scopeButton(String label) {
    Button trigger = new Button(label);
    trigger.addThemeVariants(ButtonVariant.TERTIARY);
    trigger.addClassNames(
        CosmosCssClasses.INLINE_BUTTON,
        "admin-user-activity-trigger",
        "admin-attachment-cleanup-scope-trigger");
    return trigger;
  }

  private Component accountDetails(Account account, String accountLabel, Long ticketId) {
    String name = account == null ? accountLabel : account.name();
    Button requestDetails = scopeButton(name);
    Tooltip nameTooltip = Tooltip.forComponent(requestDetails).withText(name);

    Span heading = new Span(name);
    heading.addClassName("admin-user-activity-timestamp");
    VerticalLayout details = vertical(heading);
    details.addClassName("admin-user-activity-content");
    if (account != null) {
      Span email = new Span(account.email());
      email.addClassName("admin-user-activity-label");
      details.add(email);
    }
    if (ticketId != null) {
      String number = SupportTicketService.ticketNumber(ticketId);
      requestDetails.getElement().setAttribute("data-cleanup-ticket", number);
      Anchor ticketLink =
          new Anchor(
              "/"
                  + AppRouteConstants.ADMIN_ROUTE
                  + "?section=support&tab=draft_storage&ticket="
                  + number.substring(1),
              texts.getSupportTicketNumber(number));
      ticketLink.addClassName("admin-attachment-cleanup-ticket-link");
      details.add(ticketLink);
    }

    Popover popover = new Popover();
    popover.addClassName("admin-user-activity-popover");
    popover.addThemeName("cosmos");
    popover.setTarget(requestDetails);
    popover.setPosition(PopoverPosition.BOTTOM_END);
    popover.setAriaLabel(name);
    popover.add(details);
    popover.addOpenedChangeListener(event -> {
      nameTooltip.setManual(event.isOpened());
      if (event.isOpened()) {
        nameTooltip.setOpened(false);
      }
    });
    return new Div(requestDetails, popover);
  }

  private String resultLabel(AttachmentCleanupRun item) {
    return item.isSuccessful()
        ? texts.getAdminAttachmentCleanupResult(
            item.getRemovedCount(),
            FileSizeText.format(item.getReleasedBytes(), CustomI18NProvider.getCurrentLocale()))
        : texts.getAdminAttachmentCleanupFailed();
  }

  private void showFailure(RuntimeException failure) {
    showFailure(failure, texts::getAdminAttachmentCleanupFailed);
  }

  private void showFailure(RuntimeException failure, Supplier<String> message) {
    log.warn("Draft attachment cleanup view unavailable", safeFailure(failure));
    NotificationHelper.getInstance()
        .showTextNotification(texts::getBaseFailedTitle, message, NotificationType.ERROR);
  }

  private static VerticalLayout vertical(Component... children) {
    VerticalLayout layout = new VerticalLayout(children);
    layout.setPadding(false);
    layout.setSpacing(false);
    return layout;
  }

  private static HorizontalLayout warning(Span text) {
    return notice(AppIcon.WARNING_TRIANGLE, text, "cosmos-security-warning");
  }

  private static HorizontalLayout info(Span text) {
    return notice(AppIcon.INFO_CIRCLE, text, "admin-queue-cleanup-info");
  }

  private static HorizontalLayout notice(AppIcon icon, Span text, String className) {
    HorizontalLayout layout = new HorizontalLayout(icon.create(), text);
    layout.setPadding(false);
    layout.setSpacing(false);
    layout.setAlignItems(Alignment.START);
    layout.addClassName(className);
    return layout;
  }
}
