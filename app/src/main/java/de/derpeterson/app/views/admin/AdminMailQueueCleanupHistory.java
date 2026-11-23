package de.derpeterson.app.views.admin;

import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.badge.BadgeVariant;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.CheckboxGroup;
import com.vaadin.flow.component.checkbox.Switch;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import de.derpeterson.app.helper.logging.LogSafety;
import de.derpeterson.app.helper.ui.CompactText;
import de.derpeterson.app.helper.ui.NotificationHelper;
import de.derpeterson.app.helper.ui.NotificationHelper.NotificationType;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.model.enums.EmailQueueCleanupStatus;
import de.derpeterson.app.service.EmailQueueCleanupService;
import de.derpeterson.app.service.EmailQueueCleanupService.CleanupResult;
import de.derpeterson.app.service.EmailQueueCleanupService.HistoryFilter;
import de.derpeterson.app.service.EmailQueueCleanupService.HistoryPeriod;
import de.derpeterson.app.ui.components.AdminSidePanelDialog;
import de.derpeterson.app.ui.components.AppIcon;
import de.derpeterson.app.ui.components.CosmosCssClasses;
import de.derpeterson.app.ui.components.CosmosPagination;
import de.derpeterson.app.ui.components.CosmosSegmentedTabs;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.security.access.AccessDeniedException;

/** Verlauf abgeschlossener Bereinigungen mit von der Konfiguration unabhängigen Filtern. */
@Slf4j
final class AdminMailQueueCleanupHistory extends VerticalLayout {
  private final MessageProperties messages;
  private final transient EmailQueueCleanupService cleanupService;
  private final Span title = new Span();
  private final Details historyDetails = new Details();
  private final Span emptyTitle = new Span();
  private final Span emptyHint = new Span();
  private final CosmosSegmentedTabs<HistoryPeriod> period = new CosmosSegmentedTabs<>();
  private final Button openFiltersButton = new Button(AppIcon.FILTER.create());
  private final Button refreshHistoryButton = new Button(AppIcon.REFRESH.create());
  private final AdminSidePanelDialog filterPanel;
  private final CheckboxGroup<EmailQueueCleanupStatus> outcomeField = new CheckboxGroup<>();
  private final Switch changedOnlyField = new Switch();
  private final AdminDateTimeFilter fromField = new AdminDateTimeFilter(LocalTime.MIDNIGHT);
  private final AdminDateTimeFilter untilField = new AdminDateTimeFilter(LocalTime.of(23, 59));
  private final Paragraph dateRangeError = new Paragraph();
  private final Div dateRangeHintText = new Div();
  private final Badge activeFilterCount = new Badge();
  private final Button resetFiltersButton = new Button(AppIcon.ROTATE_LEFT.create());
  private final Button cancelFiltersButton = new Button(AppIcon.CLOSE.create());
  private final Button applyFiltersButton = new Button(AppIcon.CHECK.create());
  private final Grid<CleanupResult> historyGrid = new Grid<>();
  private final Grid.Column<CleanupResult> timeColumn;
  private final Grid.Column<CleanupResult> triggerColumn;
  private final Grid.Column<CleanupResult> outcomeColumn;
  private final Grid.Column<CleanupResult> countColumn;
  private final CosmosPagination pagination;
  private final Div paginationFooterDiv;

  private Set<EmailQueueCleanupStatus> appliedOutcomes = Set.of();
  private boolean appliedChangedOnly;
  private LocalDateTime appliedFrom;
  private LocalDateTime appliedUntil;
  private HistoryPeriod selectedQuickPeriod = HistoryPeriod.LAST_TEN_DAYS;
  private boolean loadFailed;
  private int pageIndex;

  AdminMailQueueCleanupHistory(
      MessageProperties messages, EmailQueueCleanupService cleanupService) {
    this.messages = messages;
    this.cleanupService = cleanupService;
    setId("admin-queue-cleanup-history");
    addClassName("admin-queue-cleanup-history");
    setPadding(false);
    setWidthFull();

    timeColumn =
        historyGrid
            .addColumn(result -> formatCompletionTime(result.finishedAt()))
            .setAutoWidth(true);
    triggerColumn =
        historyGrid
            .addComponentColumn(result -> triggerBadge(result.automatic()))
            .setAutoWidth(true);
    outcomeColumn =
        historyGrid.addComponentColumn(result -> outcomeBadge(result.status())).setAutoWidth(true);
    countColumn =
        historyGrid
            .addColumn(result ->
                NumberFormat.getIntegerInstance(CustomI18NProvider.getCurrentLocale())
                    .format(result.resolvedCount()))
            .setAutoWidth(true);
    historyGrid.setSelectionMode(Grid.SelectionMode.NONE);
    historyGrid.addThemeVariants(GridVariant.ROW_STRIPES);
    historyGrid.addClassName(CosmosCssClasses.ADMIN_GRID);
    historyGrid.setAllRowsVisible(true);
    historyGrid.setWidthFull();
    emptyTitle.addClassName("admin-grid-empty-title");
    Div emptyState = new Div(AppIcon.BRUSH_CLEANING.create(), emptyTitle, emptyHint);
    emptyState.addClassName("admin-grid-empty");
    emptyState.getElement().setAttribute("role", "status");
    historyGrid.setEmptyStateComponent(emptyState);
    pagination = new CosmosPagination(messages, this::loadPage, _ -> loadPage(0));
    paginationFooterDiv = new Div(pagination);
    paginationFooterDiv.addClassName("cosmos-panel-footer");
    paginationFooterDiv.setVisible(false);

    period.setItems(HistoryPeriod.values());
    period.setItemLabelGenerator(this::periodLabel);
    period.setValue(selectedQuickPeriod);
    period.addValueChangeListener(event -> {
      if (event.isFromClient() && event.getValue() != null) {
        selectedQuickPeriod = event.getValue();
        appliedFrom = null;
        appliedUntil = null;
        loadPage(0);
      }
    });

    filterPanel = new AdminSidePanelDialog(messages, AppIcon.FILTER);
    configureFilterPanel();
    refreshHistoryButton.setId("admin-queue-cleanup-history-refresh");
    refreshHistoryButton.addClassName("admin-user-refresh");
    refreshHistoryButton.addClickListener(_ -> loadPage(pageIndex, true));
    HorizontalLayout toolbarActions = new HorizontalLayout(openFiltersButton, refreshHistoryButton);
    toolbarActions.setAlignItems(Alignment.CENTER);
    toolbarActions.setSpacing(false);
    toolbarActions.addClassName("admin-queue-cleanup-history-actions");
    HorizontalLayout toolbar = new HorizontalLayout(toolbarActions, period);
    toolbar.addClassName("admin-queue-cleanup-history-toolbar");
    toolbar.setWidthFull();
    toolbar.setAlignItems(Alignment.CENTER);
    VerticalLayout historyContent = new VerticalLayout(toolbar, historyGrid, paginationFooterDiv);
    historyContent.setPadding(false);
    historyContent.setSpacing(false);
    historyContent.addClassName("admin-queue-cleanup-history-content");
    historyDetails.setSummary(title);
    historyDetails.setWidthFull();
    historyDetails.addClassName("admin-queue-cleanup-history-details");
    historyDetails.add(historyContent);
    historyDetails.addOpenedChangeListener(event -> {
      if (event.isOpened()) {
        reload();
      }
    });
    add(historyDetails, filterPanel);
    refreshTexts();
  }

  private void configureFilterPanel() {
    filterPanel.setId("admin-queue-cleanup-history-filters");
    filterPanel.addClassName("admin-user-filter-drawer");
    openFiltersButton.addClassName("admin-user-filter-button");
    openFiltersButton
        .getElement()
        .setAttribute("aria-controls", "admin-queue-cleanup-history-filters");
    openFiltersButton.addClickListener(event -> {
      outcomeField.setValue(appliedOutcomes);
      changedOnlyField.setValue(appliedChangedOnly);
      restoreDateFilter(fromField, appliedFrom);
      restoreDateFilter(untilField, appliedUntil);
      fromField.refreshTimePlaceholder();
      untilField.refreshTimePlaceholder();
      dateRangeError.setVisible(false);
      refreshFilterCount();
      filterPanel.open();
    });
    filterPanel.addOpenedChangeListener(event ->
        openFiltersButton
            .getElement()
            .setAttribute("aria-expanded", Boolean.toString(event.isOpened())));
    outcomeField.setItems(HistoryFilter.COMPLETED_RESULTS);
    outcomeField.setItemLabelGenerator(this::outcomeLabel);
    outcomeField.setRenderer(new ComponentRenderer<>(this::outcomeFilterLabel));
    outcomeField.addClassName("admin-filter-choices");
    fromField.setWidthFull();
    untilField.setWidthFull();
    activeFilterCount.addClassName("admin-user-active-filter-count");
    dateRangeError.addClassName("admin-queue-cleanup-range-error");
    dateRangeError.getElement().setAttribute("role", "alert");
    dateRangeError.setVisible(false);
    outcomeField.addValueChangeListener(_ -> refreshFilterCount());
    changedOnlyField.addValueChangeListener(_ -> refreshFilterCount());
    fromField.addValueChangeListener(_ -> refreshDateRangeDraft());
    untilField.addValueChangeListener(_ -> refreshDateRangeDraft());
    resetFiltersButton.addClassNames(CosmosCssClasses.DELETE_BUTTON, "admin-user-filter-reset");
    resetFiltersButton.addClickListener(event -> {
      outcomeField.clear();
      changedOnlyField.setValue(false);
      fromField.clear();
      untilField.clear();
      dateRangeError.setVisible(false);
    });
    cancelFiltersButton.addClickListener(event -> filterPanel.close());
    applyFiltersButton.addThemeVariants(ButtonVariant.PRIMARY);
    applyFiltersButton.addClickListener(event -> applyFilterDraft());
    Div tools = new Div(activeFilterCount, resetFiltersButton);
    tools.addClassName("admin-filter-tools");
    Div fields = new Div(changedOnlyField, outcomeField, fromField, untilField, dateRangeError);
    fields.addClassName("admin-user-filters");
    Div dateRangeHint = new Div(AppIcon.INFO_CIRCLE.create(), dateRangeHintText);
    dateRangeHint.addClassName("admin-filter-hint");
    Div actions = new Div(cancelFiltersButton, applyFiltersButton);
    actions.addClassName("admin-drawer-actions");
    filterPanel.add(tools, fields, dateRangeHint);
    filterPanel.getFooter().add(actions);
  }

  private static void restoreDateFilter(
      AdminDateTimeFilter filterField, LocalDateTime appliedValue) {
    if (appliedValue == null) {
      filterField.clear();
    } else {
      filterField.setValue(appliedValue);
    }
  }

  private void applyFilterDraft() {
    LocalDateTime from = fromField.getValue();
    LocalDateTime until = untilField.getValue();
    if (fromField.isInvalid() || untilField.isInvalid()) {
      return;
    }
    if (from != null && until != null && from.isAfter(until)) {
      dateRangeError.setVisible(true);
      return;
    }
    appliedFrom = from;
    appliedUntil = until;
    appliedOutcomes = Set.copyOf(outcomeField.getValue());
    appliedChangedOnly = changedOnlyField.getValue();
    period.setValue(from == null && until == null ? selectedQuickPeriod : null);
    filterPanel.close();
    loadPage(0);
  }

  private void refreshDateRangeDraft() {
    dateRangeError.setVisible(false);
    refreshFilterCount();
  }

  private void refreshFilterCount() {
    int count = 0;
    if (!outcomeField.isEmpty()) {
      count++;
    }
    if (Boolean.TRUE.equals(changedOnlyField.getValue())) {
      count++;
    }
    if (!fromField.isEmpty() || !untilField.isEmpty()) {
      count++;
    }
    activeFilterCount.setText(messages.getAdminUsersActiveFilterCount(count));
  }

  private void refreshEmptyState() {
    boolean appliedFilters =
        !appliedOutcomes.isEmpty()
            || appliedChangedOnly
            || appliedFrom != null
            || appliedUntil != null;
    if (loadFailed) {
      emptyTitle.setText(messages.getAdminQueueHistoryUnavailable());
    } else {
      emptyTitle.setText(
          appliedFilters
              ? messages.getAdminQueueHistoryEmpty()
              : messages.getAdminQueueHistoryPeriodEmpty());
    }
    emptyHint.setText(messages.getAdminQueueHistoryAdjustFilters());
    emptyHint.setVisible(!loadFailed && appliedFilters);
  }

  void reload() {
    if (historyDetails.isOpened()) {
      loadPage(pageIndex);
    }
  }

  private void loadPage(int requestedPage) {
    loadPage(requestedPage, false);
  }

  private void loadPage(int requestedPage, boolean announceRefresh) {
    int pageSize = pagination.getPageSize();
    HistoryFilter filter =
        new HistoryFilter(
            selectedQuickPeriod, appliedOutcomes, appliedChangedOnly, appliedFrom, appliedUntil);
    try {
      Page<CleanupResult> runs = cleanupService.history(filter, requestedPage, pageSize);
      if (requestedPage > 0 && !runs.hasContent()) {
        int lastPage = Math.max(0, runs.getTotalPages() - 1);
        runs = cleanupService.history(filter, lastPage, pageSize);
      }
      pageIndex = runs.getNumber();
      loadFailed = false;
      historyGrid.setItems(runs.getContent());
      paginationFooterDiv.setVisible(runs.hasContent());
      pagination.showPage(pageIndex, runs.getTotalElements(), pageSize, runs.getNumberOfElements());
    } catch (RuntimeException failure) {
      log.warn("Mail queue cleanup history unavailable", LogSafety.safeFailure(failure));
      if (!announceRefresh || failure instanceof AccessDeniedException) {
        loadFailed = true;
        historyGrid.setItems(List.of());
        paginationFooterDiv.setVisible(false);
        refreshEmptyState();
      }
      if (announceRefresh) {
        NotificationHelper.getInstance()
            .showTextNotification(
                messages::getBaseFailedTitle,
                messages::getAdminQueueHistoryRefreshFailed,
                NotificationType.ERROR);
      }
      return;
    }
    refreshEmptyState();
    if (announceRefresh) {
      NotificationHelper.getInstance()
          .showTextNotification(
              messages::getAdminQueueHistoryRefreshSuccess, null, NotificationType.SUCCESS);
    }
  }

  void refreshTexts() {
    title.setText(messages.getAdminQueueHistoryTitle());
    period.setAriaLabel(messages.getAdminQueueHistoryPeriod());
    period.refreshItems();
    openFiltersButton.setText(messages.getAdminUsersAddFilter());
    refreshHistoryButton.setTooltipText(messages.getAdminQueueHistoryRefreshTooltip());
    refreshHistoryButton.setAriaLabel(messages.getAdminQueueHistoryRefreshTooltip());
    filterPanel.setHeading(messages.getAdminUsersFilterPanelTitle());
    filterPanel.refreshCloseText(messages);
    outcomeField.setLabel(messages.getAdminQueueHistoryOutcome());
    outcomeField.getDataProvider().refreshAll();
    changedOnlyField.setLabel(messages.getAdminQueueHistoryChangedOnly());
    Locale locale = CustomI18NProvider.getCurrentLocale();
    fromField.setLocale(locale);
    untilField.setLocale(locale);
    fromField.refreshTexts(
        messages, messages.getAdminQueueHistoryFrom(), messages.getAdminQueueHistoryFromTime());
    untilField.refreshTexts(
        messages, messages.getAdminQueueHistoryUntil(), messages.getAdminQueueHistoryUntilTime());
    CompactText.setText(
        dateRangeHintText,
        messages.getAdminUsersFilterTimeHint()
            + "\n"
            + messages.getAdminQueueHistoryDateRangeHint());
    dateRangeError.setText(messages.getAdminQueueHistoryInvalidRange());
    resetFiltersButton.setText(messages.getAdminUsersClearFilters());
    cancelFiltersButton.setText(messages.getAdminUsersCancel());
    applyFiltersButton.setText(messages.getAdminUsersApplyFilters());
    timeColumn.setHeader(messages.getAdminQueueHistoryFinishedAt());
    triggerColumn.setHeader(messages.getAdminQueueHistoryTrigger());
    outcomeColumn.setHeader(messages.getAdminQueueHistoryOutcome());
    countColumn.setHeader(messages.getAdminQueueHistoryResolvedCount());
    refreshEmptyState();
    refreshFilterCount();
    historyGrid.getDataProvider().refreshAll();
    pagination.refreshTexts();
  }

  private static String formatCompletionTime(LocalDateTime completion) {
    Locale locale = CustomI18NProvider.getCurrentLocale();
    DateTimeFormatter day = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withLocale(locale);
    DateTimeFormatter time =
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale);
    return completion.format(day) + " · " + completion.format(time);
  }

  private Span outcomeFilterLabel(EmailQueueCleanupStatus status) {
    Span label = new Span(outcomeLabel(status));
    label.addClassName("admin-filter-status-label");
    label.getElement().setAttribute("data-status", status.name().toLowerCase(Locale.ROOT));
    return label;
  }

  private String periodLabel(HistoryPeriod value) {
    return switch (value) {
      case LAST_DAY -> messages.getAdminQueueHistoryLastDay();
      case LAST_TEN_DAYS -> messages.getAdminQueueHistoryLastTenDays();
      case ALL -> messages.getAdminQueueHistoryEntire();
    };
  }

  private String outcomeLabel(EmailQueueCleanupStatus status) {
    return switch (status) {
      case COMPLETED -> messages.getAdminQueueCleanupStatusCompleted();
      case PARTIAL -> messages.getAdminQueueCleanupStatusPartial();
      case FAILED -> messages.getAdminQueueCleanupStatusFailed();
      case WAITING, RUNNING -> throw new IllegalArgumentException("Cleanup has not finished");
    };
  }

  private Badge triggerBadge(boolean isAutomatic) {
    Badge triggerBadge =
        new Badge(
            isAutomatic
                ? messages.getAdminQueueHistoryAutomatic()
                : messages.getAdminQueueHistoryManual());
    triggerBadge.addClassName(CosmosCssClasses.TABLE_STATUS_BADGE);
    if (isAutomatic) {
      triggerBadge.addClassName("admin-queue-cleanup-automatic-badge");
    } else {
      triggerBadge.addThemeVariants(BadgeVariant.WARNING);
    }
    return triggerBadge;
  }

  private Badge outcomeBadge(EmailQueueCleanupStatus status) {
    Badge badge = new Badge(outcomeLabel(status));
    badge.addClassName(CosmosCssClasses.TABLE_STATUS_BADGE);
    badge.addThemeVariants(
        switch (status) {
          case COMPLETED -> BadgeVariant.SUCCESS;
          case PARTIAL -> BadgeVariant.WARNING;
          case FAILED -> BadgeVariant.ERROR;
          case WAITING, RUNNING -> throw new IllegalArgumentException("Cleanup has not finished");
        });
    return badge;
  }
}
