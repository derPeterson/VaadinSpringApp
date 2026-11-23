package de.derpeterson.app.service;

import de.derpeterson.app.helper.logging.LogSafety;
import de.derpeterson.app.model.enums.RoleType;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

/** Liest den beim Build übernommenen Changelog einmal und hält die Portaltexte im Speicher. */
@Service
@Slf4j
public class PortalReleaseNotes {
  private static final String SNAPSHOT_SUFFIX = "-SNAPSHOT";
  private static final Pattern RELEASE_START = Pattern.compile("(?m)(?=^## \\[)");
  // Nur die datierten Versionsüberschriften des Release-Helfers beginnen eine Ausgabe.
  private static final Pattern RELEASE_HEADING =
      Pattern.compile("^## \\[(\\d+\\.\\d+\\.\\d+)] - (\\d{4}-\\d{2}-\\d{2})\\h*\\R");
  // Innerhalb eines Releases trennen nur Deutsch und Englisch die Sprachabschnitte.
  private static final Pattern LANGUAGE_HEADING = Pattern.compile("(?m)^### (DE|EN)\\h*$");
  private static final String TITLE_PREFIX = "#### ";
  // Der abschließende Technikabschnitt gehört ausschließlich zum Changelog.
  private static final Pattern TECHNICAL_CHANGES_HEADING =
      Pattern.compile(
          "(?m)^#### (?:Technische Änderungen|Technical changes)\\h*$", Pattern.CANON_EQ);
  // Die beiden Überschriften bilden die redaktionelle Struktur einer hervorgehobenen Ausgabe.
  private static final Pattern HIGHLIGHTS_HEADING = Pattern.compile("(?m)^##### (Highlights)\\h*$");
  private static final Pattern IMPROVEMENTS_HEADING =
      Pattern.compile("(?m)^##### (Weitere Verbesserungen|Further improvements)\\h*$");
  // Die redaktionellen Überschriften beginnen jeweils auf einer eigenen Zeile.
  private static final Pattern OPERATIONS_HEADING =
      Pattern.compile("(?m)^##### (Hinweise zum Betrieb|Operational notes)\\h*$");
  private static final Pattern FEATURED_HEADING =
      Pattern.compile(
          "(?m)^##### (Highlights|Weitere Verbesserungen|Further improvements|Hinweise zum Betrieb|Operational notes)\\h*$");
  private static final String ADMIN_AUDIENCE_COMMENT = "<!-- audience: admin -->";
  // Ein Bindestrich mit folgendem Leerraum am Zeilenanfang eröffnet einen Listenpunkt.
  private static final Pattern BULLET_ITEM = Pattern.compile("(?m)^-\\h+");
  // Die Zuordnung im Kommentar ist der Name einer AppIcon-Konstante.
  private static final String NAV_ICON_COMMENT = "<!-- nav-icon: ([A-Z][A-Z_0-9]*) -->";
  // Die fett gesetzte Kartenüberschrift kann das SideNav-Icon als Markdown-Kommentar angeben.
  private static final Pattern HIGHLIGHT_TITLE =
      Pattern.compile("^\\*\\*([^\\r\\n]+?)\\*\\*(?:\\h+" + NAV_ICON_COMMENT + ")?\\h*\\R");
  // Im Download bleibt der Listentitel erhalten, der Kommentar zur Icon-Zuordnung entfällt.
  private static final Pattern HIGHLIGHT_ICON_COMMENT =
      Pattern.compile("(?m)^(-\\h+\\*\\*[^\\r\\n]+?\\*\\*)\\h+" + NAV_ICON_COMMENT + "\\h*$");

  private final Optional<AudienceReleases> releases;

  public PortalReleaseNotes(@Value("${app.portal-news.build-version:}") String buildVersion) {
    releases = readBundledReleases(buildVersion);
  }

  public Optional<List<Release>> getReleases() {
    return getReleases(false);
  }

  public Optional<List<Release>> getReleases(boolean administrative) {
    return releases.map(notes -> administrative ? notes.administration() : notes.portal());
  }

  public static boolean canReadAdministrativeNotes(UserDetails user) {
    return user.getAuthorities().stream()
        .anyMatch(authority ->
            RoleType.ROLE_ADMIN.getLongName().equals(authority.getAuthority())
                || RoleType.ROLE_SUPERADMIN.getLongName().equals(authority.getAuthority()));
  }

  private static Optional<AudienceReleases> readBundledReleases(String buildVersion) {
    if (buildVersion.isBlank()) {
      log.warn("Portal release notes unavailable: missing build version");
      return Optional.empty();
    }

    ClassPathResource changelogResource = new ClassPathResource("portal-news/CHANGELOG.md");
    try (InputStream changelogStream = changelogResource.getInputStream()) {
      String changelog = new String(changelogStream.readAllBytes(), StandardCharsets.UTF_8);
      return Optional.of(
          new AudienceReleases(
              parse(changelog, buildVersion, false), parse(changelog, buildVersion, true)));
    } catch (IOException | IllegalArgumentException | DateTimeParseException failure) {
      log.warn("Portal release notes unavailable", LogSafety.safeFailure(failure));
      return Optional.empty();
    }
  }

  static List<Release> parse(String changelog, String buildVersion) {
    return parse(changelog, buildVersion, false);
  }

  static List<Release> parse(String changelog, String buildVersion, boolean administrative) {
    boolean snapshotBuild = buildVersion.endsWith(SNAPSHOT_SUFFIX);
    String versionText =
        snapshotBuild
            ? buildVersion.substring(0, buildVersion.length() - SNAPSHOT_SUFFIX.length())
            : buildVersion;
    Version applicationVersion = Version.parse(versionText);
    List<Release> visibleReleases = new ArrayList<>();
    Set<Version> includedVersions = new HashSet<>();

    for (String releaseSection : RELEASE_START.split(changelog)) {
      if (!releaseSection.startsWith("## [") || releaseSection.startsWith("## [Unreleased]")) {
        continue;
      }

      Matcher releaseHeadingMatcher = RELEASE_HEADING.matcher(releaseSection);
      if (!releaseHeadingMatcher.lookingAt()) {
        throw new IllegalArgumentException("Invalid release heading");
      }

      Version releaseVersion = Version.parse(releaseHeadingMatcher.group(1));
      // Der geprüfte Release-Build zeigt seine eigene Ausgabe bereits vor dem Tag.
      int versionComparison = releaseVersion.compareTo(applicationVersion);
      if (versionComparison < 0 || (!snapshotBuild && versionComparison == 0)) {
        if (!includedVersions.add(releaseVersion)) {
          throw new IllegalArgumentException("Duplicate release version");
        }

        LocalDate releasedOn = LocalDate.parse(releaseHeadingMatcher.group(2));
        String releaseBody = releaseSection.substring(releaseHeadingMatcher.end());
        parseRelease(releaseVersion, releasedOn, releaseBody, administrative)
            .ifPresent(visibleReleases::add);
      }
    }

    visibleReleases.sort(
        Comparator.comparing(Release::releasedOn)
            .thenComparing(release -> Version.parse(release.version()))
            .reversed());
    return List.copyOf(visibleReleases);
  }

  private static Optional<Release> parseRelease(
      Version version, LocalDate releasedOn, String releaseBody, boolean administrative) {
    Matcher languageHeadingMatcher = LANGUAGE_HEADING.matcher(releaseBody);
    if (!languageHeadingMatcher.find()
        || !"DE".equals(languageHeadingMatcher.group(1))
        || !releaseBody.substring(0, languageHeadingMatcher.start()).isBlank()) {
      throw new IllegalArgumentException("Missing German release notes");
    }
    int germanBodyStart = languageHeadingMatcher.end();
    if (!languageHeadingMatcher.find() || !"EN".equals(languageHeadingMatcher.group(1))) {
      throw new IllegalArgumentException("Missing English release notes");
    }
    String germanBody = releaseBody.substring(germanBodyStart, languageHeadingMatcher.start());
    String englishBody = releaseBody.substring(languageHeadingMatcher.end());
    if (languageHeadingMatcher.find()) {
      throw new IllegalArgumentException("Duplicate release language");
    }

    Optional<ReleaseText> germanText = parsePortalText(germanBody, administrative);
    Optional<ReleaseText> englishText = parsePortalText(englishBody, administrative);
    if (germanText.isPresent() != englishText.isPresent()) {
      throw new IllegalArgumentException("Portal release notes must be present in both languages");
    }
    return germanText.map(releaseText ->
        new Release(version.toString(), releasedOn, releaseText, englishText.orElseThrow()));
  }

  private static Optional<ReleaseText> parsePortalText(String releaseBody, boolean administrative) {
    Matcher technicalChangesMatcher = TECHNICAL_CHANGES_HEADING.matcher(releaseBody);
    boolean includesTechnicalChanges = technicalChangesMatcher.find();
    String portalMarkdown =
        includesTechnicalChanges
            ? releaseBody.substring(0, technicalChangesMatcher.start())
            : releaseBody;
    if (portalMarkdown.isBlank()) {
      if (!includesTechnicalChanges) {
        throw new IllegalArgumentException("Empty release notes");
      }
      return Optional.empty();
    }
    return selectVisibleSections(portalMarkdown, administrative).map(PortalReleaseNotes::parseText);
  }

  private static Optional<String> selectVisibleSections(String markdown, boolean administrative) {
    Matcher headings = FEATURED_HEADING.matcher(markdown);
    if (!headings.find()) {
      if (markdown.contains(ADMIN_AUDIENCE_COMMENT)) {
        throw new IllegalArgumentException("Administrative entry outside a release notes section");
      }
      return Optional.of(markdown);
    }

    String introduction = markdown.substring(0, headings.start()).strip();
    if (introduction.contains(ADMIN_AUDIENCE_COMMENT)) {
      throw new IllegalArgumentException("Administrative entry outside a release notes section");
    }
    List<String> visibleSections = new ArrayList<>();
    do {
      String heading = headings.group();
      boolean operations = OPERATIONS_HEADING.matcher(heading).matches();
      if (operations && !administrative) {
        continue;
      }
      String sectionMarkdown = sectionBody(markdown, headings.end());
      String visibleBody = administrative ? sectionMarkdown : selectPublicItems(sectionMarkdown);
      if (!visibleBody.isBlank()) {
        visibleSections.add(heading.stripTrailing() + "\n\n" + visibleBody);
      }
    } while (headings.find());
    if (visibleSections.isEmpty()) {
      return Optional.empty();
    }
    String sectionsMarkdown = String.join("\n\n", visibleSections);
    return Optional.of(
        introduction.isEmpty() ? sectionsMarkdown : introduction + "\n\n" + sectionsMarkdown);
  }

  private static String sectionBody(String markdown, int start) {
    Matcher nextHeading = FEATURED_HEADING.matcher(markdown);
    int end = nextHeading.find(start) ? nextHeading.start() : markdown.length();
    return markdown.substring(start, end).strip();
  }

  private static String selectPublicItems(String markdown) {
    if (!markdown.contains(ADMIN_AUDIENCE_COMMENT)) {
      return markdown;
    }
    String[] items = BULLET_ITEM.split(markdown, -1);
    if (items.length < 2 || !items[0].isEmpty()) {
      throw new IllegalArgumentException("Administrative notes must be list items");
    }
    List<String> visibleItems = new ArrayList<>();
    for (int index = 1; index < items.length; index++) {
      if (!items[index].contains(ADMIN_AUDIENCE_COMMENT)) {
        visibleItems.add("- " + items[index].stripTrailing());
      }
    }
    return String.join("\n", visibleItems);
  }

  private static ReleaseText parseText(String releaseBody) {
    String releaseText = releaseBody.strip();
    if (releaseText.isEmpty()) {
      throw new IllegalArgumentException("Empty release notes");
    }
    if (!releaseText.startsWith(TITLE_PREFIX)) {
      return releaseText("", releaseText);
    }

    int titleEnd = releaseText.indexOf('\n');
    if (titleEnd < 0 || releaseText.substring(titleEnd).isBlank()) {
      throw new IllegalArgumentException("Missing text below release title");
    }
    String editorialTitle = releaseText.substring(TITLE_PREFIX.length(), titleEnd).strip();
    String markdown = releaseText.substring(titleEnd).strip();
    return releaseText(editorialTitle, markdown);
  }

  private static ReleaseText releaseText(String title, String markdown) {
    return new ReleaseText(
        title, markdown.replace(ADMIN_AUDIENCE_COMMENT, ""), parseFeaturedRelease(markdown));
  }

  private static Optional<FeaturedRelease> parseFeaturedRelease(String markdown) {
    Matcher firstSection = FEATURED_HEADING.matcher(markdown);
    if (!firstSection.find()) {
      return Optional.empty();
    }

    Matcher highlights = HIGHLIGHTS_HEADING.matcher(markdown);
    Matcher improvements = IMPROVEMENTS_HEADING.matcher(markdown);
    Matcher operations = OPERATIONS_HEADING.matcher(markdown);
    boolean hasHighlights = highlights.find();
    boolean hasImprovements = improvements.find();
    boolean hasOperations = operations.find();
    return Optional.of(
        new FeaturedRelease(
            markdown.substring(0, firstSection.start()).strip(),
            hasHighlights ? highlights.group(1) : "",
            hasHighlights ? parseHighlights(sectionBody(markdown, highlights.end())) : List.of(),
            hasImprovements ? improvements.group(1) : "",
            hasImprovements ? sectionBody(markdown, improvements.end()) : "",
            hasOperations ? operations.group(1) : "",
            hasOperations ? sectionBody(markdown, operations.end()) : ""));
  }

  private static List<Highlight> parseHighlights(String markdown) {
    String[] items = BULLET_ITEM.split(markdown, -1);
    if (items.length < 2 || !items[0].isEmpty()) {
      return List.of(new Highlight("", markdown, Optional.empty(), false));
    }
    List<Highlight> highlights = new ArrayList<>();
    for (int index = 1; index < items.length; index++) {
      boolean administrative = items[index].contains(ADMIN_AUDIENCE_COMMENT);
      // Der Listeneinzug wird entfernt, verschachtelte Listen bleiben erhalten.
      String item = items[index].replace(ADMIN_AUDIENCE_COMMENT, "").indent(-2).strip();
      Matcher title = HIGHLIGHT_TITLE.matcher(item);
      if (title.lookingAt()) {
        highlights.add(
            new Highlight(
                title.group(1).strip(),
                item.substring(title.end()).strip(),
                Optional.ofNullable(title.group(2)),
                administrative));
      } else {
        highlights.add(new Highlight("", item, Optional.empty(), administrative));
      }
    }
    return List.copyOf(highlights);
  }

  private record AudienceReleases(List<Release> portal, List<Release> administration) {}

  public record Release(
      String version, LocalDate releasedOn, ReleaseText german, ReleaseText english) {
    public ReleaseText textFor(Locale locale) {
      return isGerman(locale) ? german : english;
    }

    public MarkdownDownload markdownDownload(Locale locale) {
      ReleaseText releaseText = textFor(locale);
      String fileName = "release-notes-%s-%s.md".formatted(version, isGerman(locale) ? "de" : "en");
      String versionLabel = "Version " + version;
      String heading =
          releaseText.title().isBlank()
              ? "# " + versionLabel + "\n\n" + releasedOn
              : "# " + releaseText.title() + "\n\n" + versionLabel + " · " + releasedOn;
      String markdown = HIGHLIGHT_ICON_COMMENT.matcher(releaseText.markdown()).replaceAll("$1");
      return new MarkdownDownload(
          fileName,
          heading + "\n\n" + markdown + "\n",
          releaseText.featured().map(FeaturedRelease::requiresAdministration).orElse(false));
    }

    private static boolean isGerman(Locale locale) {
      return Locale.GERMAN.getLanguage().equals(locale.getLanguage());
    }
  }

  public record MarkdownDownload(String fileName, String markdown, boolean requiresAdministration) {
    public MarkdownDownload(String fileName, String markdown) {
      this(fileName, markdown, false);
    }
  }

  public record ReleaseText(String title, String markdown, Optional<FeaturedRelease> featured) {}

  public record FeaturedRelease(
      String introduction,
      String highlightsHeading,
      List<Highlight> highlights,
      String improvementsHeading,
      String improvementsMarkdown,
      String operationsHeading,
      String operationsMarkdown) {
    public FeaturedRelease(
        String introduction,
        String highlightsHeading,
        List<Highlight> highlights,
        String improvementsHeading,
        String improvementsMarkdown) {
      this(
          introduction,
          highlightsHeading,
          highlights,
          improvementsHeading,
          improvementsMarkdown,
          "",
          "");
    }

    public List<String> improvementItems() {
      return improvementNotes().stream().map(ReleaseItem::markdown).toList();
    }

    public List<ReleaseItem> improvementNotes() {
      return readNotes(improvementsMarkdown);
    }

    public List<ReleaseItem> operatingNotes() {
      return readNotes(operationsMarkdown);
    }

    public boolean requiresAdministration() {
      return !operationsHeading.isEmpty()
          || highlights.stream().anyMatch(Highlight::administrative)
          || improvementsMarkdown.contains(ADMIN_AUDIENCE_COMMENT);
    }

    private static List<ReleaseItem> readNotes(String markdown) {
      String[] items = BULLET_ITEM.split(markdown, -1);
      if (items.length < 2 || !items[0].isEmpty()) {
        return List.of();
      }

      List<ReleaseItem> notes = new ArrayList<>();
      for (int index = 1; index < items.length; index++) {
        String item = items[index];
        // Nicht zur Liste gehörende Blöcke bleiben im vollständigen Markdown-Abschnitt.
        if (item.isBlank()
            || item.lines().skip(1).anyMatch(line -> !line.isBlank() && !line.startsWith("  "))) {
          return List.of();
        }
        notes.add(
            new ReleaseItem(
                item.replace(ADMIN_AUDIENCE_COMMENT, "").indent(-2).strip(),
                item.contains(ADMIN_AUDIENCE_COMMENT)));
      }
      return List.copyOf(notes);
    }
  }

  public record ReleaseItem(String markdown, boolean administrative) {}

  public record Highlight(
      String title, String markdown, Optional<String> navigationIconName, boolean administrative) {}

  private record Version(int major, int minor, int patch) implements Comparable<Version> {
    private static final Comparator<Version> ORDER =
        Comparator.comparingInt(Version::major)
            .thenComparingInt(Version::minor)
            .thenComparingInt(Version::patch);

    private static Version parse(String version) {
      // Der Punkt trennt exakt die drei numerischen Teile der Projektversion.
      String[] parts = version.split("\\.", -1);
      if (parts.length != 3) {
        throw new IllegalArgumentException("Invalid version");
      }
      return new Version(
          Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
    }

    @Override
    public int compareTo(Version other) {
      return ORDER.compare(this, other);
    }

    @Override
    public String toString() {
      return major + "." + minor + "." + patch;
    }
  }
}
