package de.derpeterson.app.views.admin;

import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.badge.BadgeVariant;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.checkbox.CheckboxGroup;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import de.derpeterson.app.helper.logging.LogSafety;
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
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;

/** Verlauf abgeschlossener Bereinigungen mit von der Konfiguration unabhängigen Filtern. */
@Slf4j
final class AdminMailQueueCleanupHistory extends VerticalLayout {
  private final MessageProperties messages;
  private final transient EmailQueueCleanupService cleanupService;
  private final H4 title = new H4();
  private final Paragraph resultMessage = new Paragraph();
  private final CosmosSegmentedTabs<HistoryPeriod> period = new CosmosSegmentedTabs<>();
  private final Button openFiltersButton = new Button(AppIcon.FILTER.create());
  private final AdminSidePanelDialog filterPanel;
  private final CheckboxGroup<EmailQueueCleanupStatus> outcomeField = new CheckboxGroup<>();
  private final Checkbox changedOnlyField = new Checkbox();
  private final Button resetFiltersButton = new Button(AppIcon.ROTATE_LEFT.create());
  private final Button cancelFiltersButton = new Button(AppIcon.CLOSE.create());
  private final Button applyFiltersButton = new Button(AppIcon.CHECK.create());
  private final Grid<CleanupResult> historyGrid = new Grid<>();
  private final Grid.Column<CleanupResult> timeColumn;
  private final Grid.Column<CleanupResult> triggerColumn;
  private final Grid.Column<CleanupResult> outcomeColumn;
  private final Grid.Column<CleanupResult> countColumn;
  private final CosmosPagination pagination;

  private Set<EmailQueueCleanupStatus> appliedOutcomes = Set.of();
  private boolean appliedChangedOnly;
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
            .addColumn(result ->
                result
                    .finishedAt()
                    .format(
                        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
                            .withLocale(CustomI18NProvider.getCurrentLocale())))
            .setAutoWidth(true);
    triggerColumn =
        historyGrid
            .addColumn(result ->
                result.automatic()
                    ? messages.getAdminQueueHistoryAutomatic()
                    : messages.getAdminQueueHistoryManual())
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
    historyGrid.addClassName("admin-users-grid");
    historyGrid.setAllRowsVisible(true);
    historyGrid.setWidthFull();
    historyGrid.setVisible(false);
    resultMessage.setVisible(false);
    resultMessage.getElement().setAttribute("role", "status");
    pagination =
        new CosmosPagination(
            messages,
            this::loadPage,
            pageSize -> loadPage(0),
            List.of(10, 20, 50),
            CosmosPagination.Mode.PREVIOUS_NEXT);
    pagination.setVisible(false);

    period.setItems(HistoryPeriod.values());
    period.setItemLabelGenerator(this::periodLabel);
    period.setValue(HistoryPeriod.LAST_TEN_DAYS);
    period.addValueChangeListener(event -> {
      if (event.isFromClient() && event.getValue() != null) {
        loadPage(0);
      }
    });

    filterPanel = new AdminSidePanelDialog(messages, AppIcon.FILTER);
    configureFilterPanel();
    HorizontalLayout toolbar = new HorizontalLayout(title, period, openFiltersButton);
    toolbar.addClassName("admin-queue-cleanup-history-toolbar");
    toolbar.setWidthFull();
    toolbar.setAlignItems(Alignment.CENTER);
    add(toolbar, resultMessage, historyGrid, pagination, filterPanel);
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
      filterPanel.open();
    });
    filterPanel.addOpenedChangeListener(event ->
        openFiltersButton
            .getElement()
            .setAttribute("aria-expanded", Boolean.toString(event.isOpened())));
    outcomeField.setItems(HistoryFilter.COMPLETED_RESULTS);
    outcomeField.setItemLabelGenerator(this::outcomeLabel);
    outcomeField.addClassName("admin-filter-choices");
    resetFiltersButton.addClassNames(CosmosCssClasses.DELETE_BUTTON, "admin-user-filter-reset");
    resetFiltersButton.addClickListener(event -> {
      outcomeField.clear();
      changedOnlyField.setValue(false);
    });
    cancelFiltersButton.addClickListener(event -> filterPanel.close());
    applyFiltersButton.addThemeVariants(ButtonVariant.PRIMARY);
    applyFiltersButton.addClickListener(event -> {
      appliedOutcomes = Set.copyOf(outcomeField.getValue());
      appliedChangedOnly = changedOnlyField.getValue();
      filterPanel.close();
      loadPage(0);
    });
    VerticalLayout fields = new VerticalLayout(resetFiltersButton, outcomeField, changedOnlyField);
    fields.setPadding(false);
    fields.addClassName("admin-user-filters");
    filterPanel.add(fields);
    filterPanel.getFooter().add(cancelFiltersButton, applyFiltersButton);
  }

  void reload() {
    loadPage(pageIndex);
  }

  private void loadPage(int requestedPage) {
    int pageSize = pagination.getPageSize();
    HistoryFilter filter =
        new HistoryFilter(period.getValue(), appliedOutcomes, appliedChangedOnly);
    try {
      Page<CleanupResult> runs = cleanupService.history(filter, requestedPage, pageSize);
      if (requestedPage > 0 && !runs.hasContent()) {
        int lastPage = Math.max(0, runs.getTotalPages() - 1);
        runs = cleanupService.history(filter, lastPage, pageSize);
      }
      pageIndex = runs.getNumber();
      loadFailed = false;
      historyGrid.setItems(runs.getContent());
      historyGrid.setVisible(runs.hasContent());
      pagination.setVisible(runs.hasContent());
      pagination.showPage(pageIndex, runs.getTotalElements(), pageSize, runs.getNumberOfElements());
      resultMessage.setVisible(!runs.hasContent());
      resultMessage.setText(messages.getAdminQueueHistoryEmpty());
    } catch (RuntimeException failure) {
      log.warn("Mail queue cleanup history unavailable", LogSafety.safeFailure(failure));
      loadFailed = true;
      historyGrid.setItems(List.of());
      historyGrid.setVisible(false);
      pagination.setVisible(false);
      resultMessage.setVisible(true);
      resultMessage.setText(messages.getAdminQueueHistoryUnavailable());
    }
  }

  void refreshTexts() {
    title.setText(messages.getAdminQueueHistoryTitle());
    period.setAriaLabel(messages.getAdminQueueHistoryPeriod());
    period.refreshItems();
    openFiltersButton.setText(messages.getAdminUsersAddFilter());
    filterPanel.setHeading(messages.getAdminUsersFilterPanelTitle());
    filterPanel.refreshCloseText(messages);
    outcomeField.setLabel(messages.getAdminQueueHistoryOutcome());
    outcomeField.getDataProvider().refreshAll();
    changedOnlyField.setLabel(messages.getAdminQueueHistoryChangedOnly());
    resetFiltersButton.setText(messages.getAdminUsersClearFilters());
    cancelFiltersButton.setText(messages.getAdminUsersCancel());
    applyFiltersButton.setText(messages.getAdminUsersApplyFilters());
    timeColumn.setHeader(messages.getAdminQueueHistoryFinishedAt());
    triggerColumn.setHeader(messages.getAdminQueueHistoryTrigger());
    outcomeColumn.setHeader(messages.getAdminQueueHistoryOutcome());
    countColumn.setHeader(messages.getAdminQueueHistoryResolvedCount());
    resultMessage.setText(
        loadFailed
            ? messages.getAdminQueueHistoryUnavailable()
            : messages.getAdminQueueHistoryEmpty());
    historyGrid.getDataProvider().refreshAll();
    pagination.refreshTexts();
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

  private Badge outcomeBadge(EmailQueueCleanupStatus status) {
    Badge badge = new Badge(outcomeLabel(status));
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
