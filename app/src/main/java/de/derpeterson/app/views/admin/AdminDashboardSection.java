package de.derpeterson.app.views.admin;

import static de.derpeterson.app.ui.components.CosmosCssClasses.PANEL_ICON;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.card.Card;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.UnorderedList;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.function.SerializableRunnable;
import com.vaadin.flow.function.SerializableSupplier;
import com.vaadin.flow.router.QueryParameters;
import de.derpeterson.app.config.AdminConfigGroup;
import de.derpeterson.app.helper.logging.LogSafety;
import de.derpeterson.app.i18n.CustomI18NProvider;
import de.derpeterson.app.i18n.MessageProperties;
import de.derpeterson.app.service.AdminDashboardService;
import de.derpeterson.app.service.AdminDashboardService.Activity;
import de.derpeterson.app.service.AdminDashboardService.ActivityBucket;
import de.derpeterson.app.service.AdminDashboardService.Current;
import de.derpeterson.app.service.AdminDashboardService.Overview;
import de.derpeterson.app.service.AdminDashboardService.Period;
import de.derpeterson.app.ui.components.AppIcon;
import de.derpeterson.app.ui.components.ConfigGroupIcons;
import de.derpeterson.app.ui.components.CosmosBreadcrumbsComponent.ParentPath;
import de.derpeterson.app.ui.components.CosmosSectionHeaderComponent;
import de.derpeterson.app.ui.components.CosmosSegmentedTabs;
import de.derpeterson.app.views.AdminView;
import jakarta.servlet.http.HttpServletRequest;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.ToLongFunction;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.TransactionException;

/** Aktueller Verwaltungsstand, zeitbezogene Aktivität und Direkteinstiege. */
@Slf4j
public class AdminDashboardSection extends VerticalLayout {
  private static final String SECTION_QUERY_PARAMETER = "section";
  private static final String DASHBOARD_GRID_CLASS = "admin-dashboard-grid";
  private static final String NO_VALUE = "—";

  private final MessageProperties messageProperties;
  private final transient AdminDashboardService dashboardService;
  private final transient HttpServletRequest request;
  private final List<SerializableRunnable> textRefreshActions = new ArrayList<>();
  private final CosmosSegmentedTabs<Period> activityPeriodTabs = new CosmosSegmentedTabs<>();

  private final Span accountValueSpan = createValueSpan();
  private final Span ticketValueSpan = createValueSpan();
  private final Span queueValueSpan = createValueSpan();
  private final Span pendingVerificationSpan = new Span();
  private final Span ticketStatusSpan = new Span();
  private final Span queueStatusSpan = new Span();
  private final Span unknownEmailSpan = new Span();

  private final Span incomingTicketValueSpan = createValueSpan();
  private final Span sentMessageValueSpan = createValueSpan();
  private final UnorderedList incomingTicketChartList = createChartList();
  private final UnorderedList sentMessageChartList = createChartList();
  private final Card sentMessagesCard;
  private final Paragraph loadFailureParagraph = new Paragraph();

  private @Nullable Current current;
  private @Nullable Activity activity;

  public AdminDashboardSection(
      MessageProperties messageProperties,
      AdminDashboardService dashboardService,
      HttpServletRequest request) {
    this.messageProperties = messageProperties;
    this.dashboardService = dashboardService;
    this.request = request;

    setPadding(false);
    setSpacing(false);
    setWidthFull();
    addClassNames("cosmos-admin-section", "cosmos-admin-section--dashboard");

    Span ownMessagesCaptionSpan =
        createTranslatedSpan(messageProperties::getAdminDashboardOwnMessages);
    ownMessagesCaptionSpan.addClassName("admin-dashboard-caption");
    sentMessagesCard =
        buildActivityCard(
            AppIcon.BELL,
            messageProperties::getAdminDashboardMessagesSent,
            sentMessageValueSpan,
            sentMessageChartList,
            ownMessagesCaptionSpan);
    sentMessagesCard.addClassName("admin-dashboard-messages-card");
    sentMessagesCard.addToFooter(
        createCardFooterDiv(
            createOpenButton(
                messageProperties::getNotificationsTitle,
                Map.of(SECTION_QUERY_PARAMETER, "notifications"))));
    sentMessagesCard.setVisible(false);

    loadFailureParagraph.addClassName("admin-dashboard-load-failure");
    loadFailureParagraph.getElement().setAttribute("role", "status");
    loadFailureParagraph.setVisible(false);
    add(
        new CosmosSectionHeaderComponent(
            messageProperties,
            ParentPath.ADMINISTRATION,
            createTranslatedSpan(messageProperties::getAdminDashboardTitle),
            createTranslatedSpan(messageProperties::getAdminDashboardDescription)),
        loadFailureParagraph,
        buildCurrentSectionDiv(),
        buildActivitySectionDiv(),
        buildShortcutsSectionDiv());
    refreshTexts();
  }

  public void activate() {
    try {
      Overview dashboardOverview =
          dashboardService.loadOverview(request.getSession(false), activityPeriodTabs.getValue());
      current = dashboardOverview.current();
      activity = dashboardOverview.activity();
      loadFailureParagraph.setVisible(false);
    } catch (DataAccessException | TransactionException failure) {
      current = null;
      activity = null;
      showLoadFailure(failure);
    }
    refreshCurrentMetrics();
    refreshActivityCharts();
  }

  private Div buildCurrentSectionDiv() {
    Card accountsCard =
        buildCurrentCard(
            AppIcon.USERS,
            messageProperties::getAdminDashboardAccounts,
            accountValueSpan,
            pendingVerificationSpan);
    accountsCard.addToFooter(
        createCardFooterDiv(
            createOpenButton(
                messageProperties::getAdminUsersTitle,
                Map.of(SECTION_QUERY_PARAMETER, "user_management"))));

    Card activeTicketsCard =
        buildCurrentCard(
            AppIcon.MESSAGES,
            messageProperties::getAdminDashboardActiveTickets,
            ticketValueSpan,
            ticketStatusSpan);
    activeTicketsCard.addToFooter(
        createCardFooterDiv(
            createOpenButton(
                messageProperties::getSupportTitle, Map.of(SECTION_QUERY_PARAMETER, "support"))));

    Card queueCard =
        buildCurrentCard(
            ConfigGroupIcons.forGroup(AdminConfigGroup.QUEUE),
            messageProperties::getAdminConfigGroupQueue,
            queueValueSpan,
            queueStatusSpan);
    unknownEmailSpan.addClassName("admin-dashboard-queue-warning");
    unknownEmailSpan.setVisible(false);
    queueCard.addToFooter(
        createCardFooterDiv(
            unknownEmailSpan,
            createOpenButton(
                messageProperties::getAdminConfigGroupQueue,
                Map.of(
                    SECTION_QUERY_PARAMETER,
                    "configuration",
                    "group",
                    AdminConfigGroup.QUEUE.name().toLowerCase(Locale.ROOT)))));

    Div currentGridDiv = new Div(accountsCard, activeTicketsCard, queueCard);
    currentGridDiv.addClassNames(DASHBOARD_GRID_CLASS, "admin-dashboard-current");
    return buildSectionDiv(messageProperties::getAdminDashboardCurrent, currentGridDiv);
  }

  private Div buildActivitySectionDiv() {
    activityPeriodTabs.setItems(Period.values());
    activityPeriodTabs.setItemLabelGenerator(
        period -> messageProperties.getAdminDashboardDays(formatCount(period.days())));
    activityPeriodTabs.setValue(Period.THIRTY_DAYS);
    activityPeriodTabs.addValueChangeListener(event -> {
      if (event.isFromClient() && event.getValue() != null) {
        loadActivity(event.getValue());
      }
    });

    Card incomingTicketsCard =
        buildActivityCard(
            AppIcon.MESSAGES,
            messageProperties::getAdminDashboardTicketsReceived,
            incomingTicketValueSpan,
            incomingTicketChartList);
    Div activityGridDiv = new Div(incomingTicketsCard, sentMessagesCard);
    activityGridDiv.addClassNames(DASHBOARD_GRID_CLASS, "admin-dashboard-activity");
    return buildSectionDiv(
        messageProperties::getAdminDashboardActivity, activityGridDiv, activityPeriodTabs);
  }

  private Div buildShortcutsSectionDiv() {
    Card configurationCard =
        buildShortcutCard(
            AppIcon.COGS, messageProperties::getAdminNavConfiguration, "configuration");
    Card mailTestCard =
        buildShortcutCard(AppIcon.ENVELOPE, messageProperties::getAdminMailTitle, "mail_test");
    Div shortcutsGridDiv = new Div(configurationCard, mailTestCard);
    shortcutsGridDiv.addClassNames(DASHBOARD_GRID_CLASS, "admin-dashboard-shortcuts");
    return buildSectionDiv(messageProperties::getAdminDashboardShortcuts, shortcutsGridDiv);
  }

  private Div buildSectionDiv(
      SerializableSupplier<String> titleSupplier, Div gridDiv, Component... headingActions) {
    H2 sectionHeading = new H2();
    textRefreshActions.add(() -> sectionHeading.setText(titleSupplier.get()));
    Div sectionHeaderDiv = new Div(sectionHeading);
    sectionHeaderDiv.addClassName("admin-dashboard-section-heading");
    sectionHeaderDiv.add(headingActions);
    Div sectionDiv = new Div(sectionHeaderDiv, gridDiv);
    sectionDiv.addClassName("admin-dashboard-block");
    return sectionDiv;
  }

  private Card buildCurrentCard(
      AppIcon appIcon,
      SerializableSupplier<String> titleSupplier,
      Span valueSpan,
      Span captionSpan) {
    captionSpan.addClassName("admin-dashboard-caption");
    Div cardBodyDiv = new Div(createCardTitleDiv(appIcon, titleSupplier), valueSpan, captionSpan);
    cardBodyDiv.addClassName("admin-dashboard-card-body");
    return createCard(cardBodyDiv);
  }

  private Card buildActivityCard(
      AppIcon appIcon,
      SerializableSupplier<String> titleSupplier,
      Span valueSpan,
      UnorderedList chartList,
      Component... titleDetails) {
    chartList.getElement().setAttribute("aria-live", "polite");
    textRefreshActions.add(
        () -> chartList.getElement().setAttribute("aria-label", titleSupplier.get()));
    Div titleDiv = createCardTitleDiv(appIcon, titleSupplier, titleDetails);
    Div chartHeaderDiv = new Div(titleDiv, valueSpan);
    chartHeaderDiv.addClassName("admin-dashboard-chart-heading");
    Div cardBodyDiv = new Div(chartHeaderDiv, chartList);
    cardBodyDiv.addClassName("admin-dashboard-card-body");
    return createCard(cardBodyDiv);
  }

  private Card buildShortcutCard(
      AppIcon appIcon, SerializableSupplier<String> titleSupplier, String section) {
    Div shortcutDiv =
        new Div(
            createCardTitleDiv(appIcon, titleSupplier),
            createOpenButton(titleSupplier, Map.of(SECTION_QUERY_PARAMETER, section)));
    shortcutDiv.addClassName("admin-dashboard-shortcut");
    return createCard(shortcutDiv);
  }

  private Div createCardTitleDiv(
      AppIcon appIcon, SerializableSupplier<String> titleSupplier, Component... titleDetails) {
    Div iconDiv = new Div(appIcon.create());
    iconDiv.addClassName(PANEL_ICON);
    iconDiv.getElement().setAttribute("aria-hidden", "true");
    H3 cardTitleHeading = new H3();
    textRefreshActions.add(() -> cardTitleHeading.setText(titleSupplier.get()));
    Div titleTextDiv = new Div(cardTitleHeading);
    titleTextDiv.add(titleDetails);
    Div cardTitleDiv = new Div(iconDiv, titleTextDiv);
    cardTitleDiv.addClassName("admin-dashboard-card-title");
    return cardTitleDiv;
  }

  private Button createOpenButton(
      SerializableSupplier<String> titleSupplier, Map<String, String> queryParameters) {
    Button openSectionButton =
        new Button(
            "",
            AppIcon.OPEN_SECTION.create(),
            _ ->
                UI.getCurrent().navigate(AdminView.class, QueryParameters.simple(queryParameters)));
    textRefreshActions.add(() -> {
      String openButtonText = messageProperties.getBaseOpenButton();
      openSectionButton.setText(openButtonText);
      openSectionButton.setAriaLabel(titleSupplier.get() + ": " + openButtonText);
    });
    return openSectionButton;
  }

  private static Card createCard(Div cardBodyDiv) {
    Card dashboardCard = new Card();
    dashboardCard.addClassName("admin-dashboard-card");
    dashboardCard.add(cardBodyDiv);
    return dashboardCard;
  }

  private static Div createCardFooterDiv(Component... footerContents) {
    Div cardFooterDiv = new Div(footerContents);
    cardFooterDiv.addClassName("admin-dashboard-card-footer");
    return cardFooterDiv;
  }

  private Span createTranslatedSpan(SerializableSupplier<String> textSupplier) {
    Span translatedSpan = new Span();
    textRefreshActions.add(() -> translatedSpan.setText(textSupplier.get()));
    return translatedSpan;
  }

  private static Span createValueSpan() {
    Span valueSpan = new Span(NO_VALUE);
    valueSpan.addClassName("admin-dashboard-value");
    return valueSpan;
  }

  private static UnorderedList createChartList() {
    UnorderedList chartList = new UnorderedList();
    chartList.addClassName("admin-dashboard-chart");
    chartList.getElement().setAttribute("role", "list");
    return chartList;
  }

  private void loadActivity(Period period) {
    try {
      activity = dashboardService.loadActivity(request.getSession(false), period);
      loadFailureParagraph.setVisible(current == null);
    } catch (DataAccessException | TransactionException failure) {
      activity = null;
      showLoadFailure(failure);
    }
    refreshActivityCharts();
  }

  private void showLoadFailure(RuntimeException failure) {
    log.warn("Dashboard statistics unavailable", LogSafety.safeFailure(failure));
    loadFailureParagraph.setVisible(true);
  }

  private void refreshCurrentMetrics() {
    if (current == null) {
      accountValueSpan.setText(NO_VALUE);
      ticketValueSpan.setText(NO_VALUE);
      queueValueSpan.setText(NO_VALUE);
      pendingVerificationSpan.setText("");
      ticketStatusSpan.setText("");
      queueStatusSpan.setText("");
      unknownEmailSpan.setVisible(false);
      return;
    }

    accountValueSpan.setText(formatCount(current.userCount()));
    pendingVerificationSpan.setText(
        messageProperties.getAdminDashboardPendingVerification(
            formatCount(current.pendingVerificationCount())));
    ticketValueSpan.setText(
        formatCount(current.openTicketCount() + current.inProgressTicketCount()));
    ticketStatusSpan.setText(
        messageProperties.getAdminDashboardTicketState(
            formatCount(current.openTicketCount()), formatCount(current.inProgressTicketCount())));
    queueValueSpan.setText(
        formatCount(current.waitingEmailCount() + current.inProgressEmailCount()));
    queueStatusSpan.setText(
        messageProperties.getAdminDashboardQueueState(
            formatCount(current.waitingEmailCount()), formatCount(current.inProgressEmailCount())));
    unknownEmailSpan.setVisible(current.unknownEmailCount() > 0);
    unknownEmailSpan.setText(
        messageProperties.getAdminDashboardUnknownEmail(formatCount(current.unknownEmailCount())));
  }

  private void refreshActivityCharts() {
    boolean showSentMessages = activity != null && activity.includesSentMessages();
    sentMessagesCard.setVisible(showSentMessages);
    incomingTicketChartList.removeAll();
    sentMessageChartList.removeAll();
    if (activity == null) {
      incomingTicketValueSpan.setText(NO_VALUE);
      sentMessageValueSpan.setText(NO_VALUE);
      return;
    }

    List<ActivityBucket> activityBuckets = activity.buckets();
    long maximumCount =
        activityBuckets.stream()
            .mapToLong(bucket -> Math.max(bucket.ticketCount(), bucket.sentMessageCount()))
            .max()
            .orElse(0);
    long scaleMaximum = Math.max(1, maximumCount);
    renderChart(
        incomingTicketChartList,
        incomingTicketValueSpan,
        activityBuckets,
        ActivityBucket::ticketCount,
        scaleMaximum);
    if (showSentMessages) {
      renderChart(
          sentMessageChartList,
          sentMessageValueSpan,
          activityBuckets,
          ActivityBucket::sentMessageCount,
          scaleMaximum);
    } else {
      sentMessageValueSpan.setText(NO_VALUE);
    }
  }

  private void renderChart(
      UnorderedList chartList,
      Span totalValueSpan,
      List<ActivityBucket> activityBuckets,
      ToLongFunction<ActivityBucket> countExtractor,
      long scaleMaximum) {
    Locale locale = CustomI18NProvider.getCurrentLocale();
    DateTimeFormatter labelFormatter =
        activityPeriodTabs.getValue() == Period.SEVEN_DAYS
            ? DateTimeFormatter.ofPattern("EEE", locale)
            : DateTimeFormatter.ofLocalizedPattern("MMMd").withLocale(locale);
    DateTimeFormatter dateFormatter =
        DateTimeFormatter.ofLocalizedPattern("yMMMd").withLocale(locale);

    long totalCount = 0;
    for (ActivityBucket activityBucket : activityBuckets) {
      long bucketCount = countExtractor.applyAsLong(activityBucket);
      totalCount += bucketCount;
      Span barSpan = new Span();
      barSpan.addClassName("admin-dashboard-bar");
      barSpan.getElement().setAttribute("aria-hidden", "true");
      String countText = formatCount(bucketCount);
      Span countSpan = new Span(countText);
      countSpan.addClassName("admin-dashboard-bar-value");
      Div barColumnDiv = new Div(barSpan, countSpan);
      barColumnDiv.addClassName("admin-dashboard-bar-column");
      barColumnDiv
          .getStyle()
          .set("--dashboard-bar-height", (bucketCount * 80.0 / scaleMaximum) + "%");
      Span dateLabelSpan = new Span(labelFormatter.format(activityBucket.firstDay()));
      dateLabelSpan.addClassName("admin-dashboard-bar-label");
      String firstDateText = dateFormatter.format(activityBucket.firstDay());
      String lastDateText = dateFormatter.format(activityBucket.lastDay());
      String dateRangeText =
          firstDateText.equals(lastDateText) ? firstDateText : firstDateText + " – " + lastDateText;
      dateLabelSpan.getElement().setAttribute("title", dateRangeText);
      ListItem chartItem = new ListItem(barColumnDiv, dateLabelSpan);
      chartItem.getElement().setAttribute("aria-label", dateRangeText + " · " + countText);
      chartList.add(chartItem);
    }
    totalValueSpan.setText(formatCount(totalCount));
  }

  private String formatCount(long count) {
    return NumberFormat.getIntegerInstance(CustomI18NProvider.getCurrentLocale()).format(count);
  }

  public void refreshTexts() {
    textRefreshActions.forEach(SerializableRunnable::run);
    activityPeriodTabs.setAriaLabel(messageProperties.getAdminDashboardPeriod());
    activityPeriodTabs.refreshItems();
    loadFailureParagraph.setText(messageProperties.getAdminDashboardLoadFailure());
    refreshCurrentMetrics();
    refreshActivityCharts();
  }
}
