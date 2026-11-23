package de.derpeterson.app.views.admin;

import com.vaadin.flow.component.Component;
import de.derpeterson.app.helper.time.UserActivityTime;
import de.derpeterson.app.i18n.MessageProperties;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Interpretiert den Aktivitätsfilter in Berliner Ortszeit und weist Zeitumstellungslücken ab. */
final class AdminUserActivityFilter extends AdminDateTimeFilter {
  AdminUserActivityFilter() {
    this(Clock.systemUTC());
  }

  AdminUserActivityFilter(Clock activityClock) {
    super(activityClock, UserActivityTime.DISPLAY_ZONE, LocalTime.MIDNIGHT);
  }

  void refreshTexts(MessageProperties messageProperties) {
    refreshTexts(
        messageProperties,
        messageProperties.getAdminUsersFilterActiveSince(),
        messageProperties.getAdminUsersActivityTimeOptional());
    datePicker.setAriaLabel(messageProperties.getAdminUsersActivityDate());
  }

  void describeFieldsWith(Component activityFilterHelpComponent) {
    datePicker.setAriaDescribedBy(activityFilterHelpComponent);
    timePicker.setAriaDescribedBy(activityFilterHelpComponent);
  }

  @Override
  protected boolean acceptsDateTime(LocalDateTime activityDateTime) {
    try {
      UserActivityTime.inclusiveCutoff(activityDateTime);
      return true;
    } catch (DateTimeException _) {
      return false;
    }
  }
}
