# Projektregeln für Coding-Agenten

## 1. Orientierung und Arbeitsweise

- Für dieses Projekt den bestehenden lokalen Hauptcheckout verwenden. Zusätzliche
  Codex-Worktrees nur auf ausdrücklichen Benutzerauftrag anlegen.
- Zuerst `README.md` lesen, danach gezielt die für die Aufgabe relevanten Dateien,
  Aufrufer und Abhängigkeiten untersuchen. Eine umfassende Projektanalyse nur
  durchführen, wenn die Aufgabe und das Verständnis ihrer Zusammenhänge sie erfordern.
- Aussagen der Dokumentation mit dem aktuellen Code abgleichen, soweit die Aufgabe
  davon abhängt. Abhängigkeiten (`node_modules/`), generierte Dateien, `data/` und
  `logs/` nicht pauschal durchsuchen.

### Beobachtungen zur Zusammenarbeit

- Wenn im Auftrag ein für unsere Arbeitsabläufe relevantes Missverständnis, eine
  übersehene Regel, eine Skill-Lücke oder ein zusätzlicher Wunsch eine Klärung
  erfordert, am Ende einen kurzen Eintrag pro Vorfall festhalten. Ausdrückliche
  Auftragsgrenzen gelten auch für diese Notiz.
- Bei der ersten Beobachtung `.codex/skill-beobachtungen.jsonl` anlegen. Einträge
  als UTF-8 anhängen, je Zeile ein JSON-Objekt mit `datum` (JJJJ-MM-TT), `skill`
  (Name oder `uebergreifend`), `kategorie` (`auftrag-mehrdeutig`, `regel-uebersehen`,
  `skill-luecke` oder `zusatzwunsch`), `beobachtung` und `klaerung`. Die letzten
  beiden Felder knapp und abstrahiert formulieren. Gesprächszitate, persönliche
  Daten und vertrauliche Inhalte auslassen.
- Die Datei bleibt lokal und wird nur auf ausdrücklichen Auswertungsauftrag gelesen.
  Bei der Auswertung ähnliche Vorfälle gruppieren, beobachtete Wiederholungen
  zählen und begründete Vorschläge machen. Skills auf entsprechenden Auftrag ändern.

### Dokumentation, Diagnose und geschützte Daten

- Für Spring- und andere Bibliotheksfragen Context7 gezielt als Dokumentationszugang
  nutzen und Quellen samt Version mit unseren Abhängigkeiten abgleichen. Die lokalen
  Spring Tools ergänzen bei Bedarf Projekt-, Bean- und Konfigurationsdiagnosen;
  Hinweise sind keine Freigabe für Quickfixes oder Versionsänderungen. Einrichtung
  und Grenzen: [Spring-Dokumentation und lokale Diagnose](docs/codex-skills.md#spring-dokumentation-und-lokale-diagnose).
- Zugangsdaten, `.env`, Datenbanken und Logs nicht ungefragt lesen.
- Auf Deutsch kommunizieren.

## 2. Entwicklungsstand und Daten

- Ausschließlich lokale Entwicklung mit austauschbaren Testdaten, kein produktiver
  Einsatz. Der gemeinsam beschlossene aktuelle Stand gilt; historische Schemata,
  Migrationen, Backfills und vorsorgliche Kompatibilitätswege nicht unterstützen.
- Datenmodell und aktuelles H2-Schema gemeinsam ändern; JPA validiert das Schema aus
  `app/src/main/resources/db/application-schema-h2.sql`. Änderungen mit frischen isolierten
  Testdaten prüfen. Alte Mechaniken nicht zur Unterstützung überholter Stände behalten.

### Bestehende Verträge

- Aktuelle Sicherheits-, Eingabe-, Rechte-, Widerrufs- und Konsistenzprüfungen bleiben
  erhalten und sind keine Altlasten.
- Mit einer stabilen Version und tatsächlichem Livebetrieb Datenerhalt und Migrationen
  ausdrücklich neu bewerten; sie jetzt nicht vorsorglich einbauen.
- Abgestimmte Entscheidungen und geltende Funktionsverträge gelten, bis sie bewusst
  geändert werden. Nur konkrete neue Widersprüche erneut ansprechen.

## 3. Dokumentation und Aufgabenlisten

- Dokumentation beschreibt den aktuell gültigen Zustand und wesentliche Entscheidungen
  mit Vorteilen/Grenzen. Keine Triage-CSV, Nachscan-/Updatechroniken oder QA-Berichtsserien.
- `TODO.md` enthält nur offene Arbeiten; erledigte Aufgaben entfernen.

### Changelog und Abnahme

- Bei fachlicher Abnahme die wesentlichen nutzbaren Änderungen in `CHANGELOG.md`
  unter `Unreleased` auf Deutsch und Englisch ergänzen. Größere abgeschlossene
  technische Arbeitspakete in den separaten Technikabschnitten dokumentieren.
  Reine Kosmetik und kleine Wartungsarbeiten bleiben in der Git-Historie. Ein
  Zwischencommit erstellt weder automatisch eine neue Version noch einen Release.
  Format und Sichtbarkeit: [Release-Notizen](docs/releases.md#notizen-und-artefakt).

### Bugs, Testbedarf und laufende Pläne

- Vor der Planung neuer Arbeiten `BUGS.md` lesen. Die Datei enthält bestätigte offene
  Anwendungsfehler, kurz nach Dringlichkeit sortiert
  mit Verweis auf Fehlerdetails. Diese Bugs haben Vorrang vor allen anderen Aufgaben.
  Erst nach Behebung und passendem erfolgreichen Nachtest entfernen.
- `docs/testbedarf.md` sammelt offene automatisierte Prüfungen, getrennt nach Browser-
  und JUnit-Tests: Szenario, Erwartung und Zustand offen oder wartend mit Grund,
  beispielsweise einer ausstehenden Benutzerentscheidung. Auch größere zurückgestellte
  Testaufgaben erhalten. Erst nach passender Abdeckung und erfolgreicher Prüfung entfernen;
  keine parallelen Übergabelisten. Menschliche Abnahmen stehen im manuellen Katalog.
- `docs/status.md` beschreibt die letzte große Testrunde samt Ergebnissen und offenen
  Fehlerdetails. Einzelprüfungen ersetzen diesen Gesamtstand nicht. Ungelöste Fehler
  beim Ersetzen übernehmen, auch wenn sie nicht erneut aufgetreten oder geprüft worden
  sind; Reproduktion, Erwartung/Ist und nötigen Nachtest erhalten. Kein Berichtsbackup
  oder automatisches Archiv erforderlich; Git enthält die Entwicklungsgeschichte.
- Während einer laufenden Umsetzung bleiben Arbeitspakete und vereinbarte Prüfschritte
  unter `docs/planung/` sichtbar, auch wenn sie erledigt oder abgenommen sind.
  Pro Paket knapp festhalten, was geändert und geprüft wurde und ob eine Benutzerabnahme
  offen ist. Bei Änderungen an Agenten-Anleitungen die betroffenen Skills benennen.
  Für offene automatisierte Prüfungen auf `docs/testbedarf.md` verweisen.
- Erst beim Abschluss der gesamten Umsetzung die aktuelle Fachdokumentation pflegen
  und den erledigten Plan samt TODO-/Dokumentationsverweisen entfernen, außer der
  Benutzer wünscht ausdrücklich etwas anderes. Leere Planordner entfernen.
  Im Entwicklungsstadium kein automatisches Planarchiv anlegen.

## 4. Architektur und technische Grundlage

- Java 25, Spring Boot und Vaadin mit Vaadin Flow verwenden. Maßgeblich für die
  konkreten Bibliotheksversionen ist `pom.xml`; keine zweite Versionsliste pflegen.
- Oberflächen mit den vorhandenen Vaadin-Java-Komponenten aufbauen; keinen Wechsel
  zu HTML-Templates, React oder einem anderen Frontend vornehmen.
- Bestehende Paketaufteilung, Konstruktorinjektion, Lombok- und Namenskonventionen
  beachten. Anwendungsquellen: `app/src/main/java/de/derpeterson/app/`.
  Paketübersicht und Zuständigkeiten: [Entwicklung](docs/entwicklung.md).

### Fachlogik, Modulgrenzen und Änderungsumfang

- Fachlogik und Berechtigungsprüfungen gehören in die zuständigen Dienste; sichtbare
  oder ausgeblendete UI-Aktionen ersetzen keine fachliche Zugriffskontrolle.
- Shared bleibt ein unabhängiges Maven-Modul (`shared/pom.xml`) für gemeinsame Texte,
  Konstanten und Regeln ohne Spring-/Vaadin-/Anwendungsabhängigkeit. Anwendung und
  Browsertests verwenden sein JAR; Shared-Quellen nicht als weiteren Quellordner einhängen.
- Änderungen auf den beauftragten Umfang begrenzen. Keine ungefragten Architekturwechsel,
  Refactorings oder Abhängigkeits-/Versionsänderungen.

## 5. Lesbarkeit und Codestil

- Vor Codearbeiten den passenden Codestil samt Beispielen lesen und bei Umsetzung,
  Review und Abschluss anwenden:
  [Java](docs/entwicklung.md#codestil),
  [JavaScript](docs/entwicklung.md#javascript-lesbar-schreiben) und
  [CSS](docs/entwicklung.md#css-lesbar-schreiben). Die Beispiele zeigen Schreibprinzipien,
  keine neuen Fachverträge.
- Bei jedem Änderungsreview und vor Abschluss die geänderten Java-Klassen sowie
  eigenen JavaScript- und CSS-Dateien einzeln auf Lesbarkeit prüfen. Namen,
  Zuständigkeiten, Gliederung und Kommentare mit dem passenden Codestil abgleichen
  und Befunde im beauftragten Umfang korrigieren. Ausdrückliche weitergehende
  Lesbarkeitsaufträge folgen dem [Lesbarkeitsskill](.agents/skills/lesbarkeit-pruefen/SKILL.md).

### Schreibprinzipien

- Für Menschen schreiben: verständliche Namen, klar abgegrenzte Zuständigkeiten,
  wenig Verschachtelung und Kommentare zu Gründen oder Verträgen. Bei reinen
  Lesbarkeitsänderungen Reihenfolge, Verhalten und Seiteneffekte erhalten. Keine
  bedeutungslosen Hilfsmethoden oder starren Zeilenlimits einführen.
- Java: Kontrollblöcke immer mit geschweiften Klammern; `try`/`catch`/`finally` übersichtlich
  gliedern. Explizite lokale Typen sowie normale/statische Einzelimporte sind Standard.
  `var` nur mit konkretem Lesbarkeitsvorteil; bei Service-/Factory-Rückgaben Typ ausschreiben.
- Kommentare/Javadoc erklären nötige Verträge, Gründe und Besonderheiten. Regex direkt
  auf Deutsch erläutern; vorhandene zentrale Validierungsregeln wiederverwenden.
- Bestehende Transaktions-, Sperr- und Fehlergrenzen beim Gliedern erhalten.

### Formatierung und Stilprüfungen

- Java: Google Java Format mit zwei Leerzeichen. Nach jeder eigenen Java-Änderungsrunde
  vor Tests und Abschluss verbindlich `spotless:apply`, `spotless:check` und
  `checkstyle:check` über den Maven Wrapper mit `-N` im Projektroot ausführen;
  die Root-Konfiguration erfasst alle Module einmal. Nach Korrekturen wiederholen.
- Python: Ruff aus der Projektumgebung. Nach jeder eigenen Python-Änderungsrunde vor
  Tests und Abschluss `ruff format` und `ruff format --check` für die eigenen Dateien
  ausführen; nach Korrekturen wiederholen. Befehle und Grenzen stehen in der Anleitung.
- CSS: Prettier formatiert, Stylelint prüft die Theme-Dateien. Nach jeder eigenen
  CSS-Änderungsrunde vor Tests und Abschluss im Verzeichnis `app` verbindlich
  `npm.cmd run format:css`, `npm.cmd run format:css:check` und `npm.cmd run lint:css`
  ausführen; nach Korrekturen wiederholen. Konfiguration, Geltungsbereich und Grenzen:
  [CSS prüfen und formatieren](docs/entwicklung.md#css-prüfen-und-formatieren).
- Fremde Änderungen erhalten. Formatierung auf eigene Dateien begrenzen, wenn fremde
  Änderungen vorliegen; kein Abschalten des Spotless-Ratchets und keine ungefragte
  projektweite Umformatierung.

## 6. Übersetzungen und Ressourcen

- Bei Arbeiten an Übersetzungen oder Ressourcen den Abschnitt
  [Übersetzungen und Ressourcen](docs/entwicklung.md#übersetzungen-und-ressourcen)
  lesen und anwenden.
- Den gemeinsamen typisierten Textkatalog verwenden; keine parallelen Schlüssel-/
  Getterkataloge anlegen. Sprachwechsel auch bei dynamischen UI-Meldungen berücksichtigen.
- Gemeinsame typisierte Konfigurations-/Statusbezeichner verwenden; übersetzte Texte
  nicht als fachliche Identität benutzen.

### Ressourcen und Builds

- Serverseitige Ressourcen über Classpath-Streams laden. Sie müssen auch im gepackten
  JAR funktionieren; keine Abhängigkeit von lokalen `src/`-Dateipfaden einführen.
- Generierte Frontenddateien, `vite.generated.ts` und Buildausgaben nicht manuell
  bearbeiten. Eigene Vite-Anpassungen gehören in `app/vite.config.ts`.

## 7. Logging

- Bei Loggingarbeiten den [Logging-Vertrag](docs/logging.md) einschließlich der
  Beispiele lesen und anwenden.
- Eigene Logmeldungen einheitlich auf Englisch schreiben; Dokumentation und
  Kommunikation bleiben Deutsch. Logs nicht über den UI-Textkatalog übersetzen.
- Normalbetrieb INFO, DEBUG gezielt für hilfreiche Diagnose. Nur wichtige fachliche
  Ereignisse, behandelbare Störungen und Fehler protokollieren; keine Methoden-,
  Zweig-, Polling- oder Aktivitätsflut und keine mehrfachen Logs desselben Fehlers.

### Daten und Transaktionen

- Nur freigegebene Metadaten verwenden, keine sensiblen Inhalte. Fehler über
  `LogSafety.safeFailure` protokollieren; die Originalexception unverändert behandeln.
- Transaktionalen Erfolg erst nach Commit über `AfterCommitLog` melden. Queueaufnahme,
  SMTP-Annahme und bestätigtes Ergebnis unterscheiden; unklaren Ausgang nicht als
  Erfolg oder sicheren Fehlschlag ausgeben. Security-Logger gemäß Vertrag auf INFO lassen.

## 8. Build und Fehlerbehandlung

- Bei Buildarbeiten die [Entwicklungsanleitung](docs/entwicklung.md) beachten.
  Unter Windows PowerShell und den Maven Wrapper aus dem Projektroot verwenden
  (`.\mvnw.cmd`, unter Linux/macOS `./mvnw`), kein globales Maven.
- Vor Builds mit `.\mvnw.cmd --version` prüfen, dass tatsächlich JDK 25 verwendet wird.
  Bei Abweichungen nicht weiterbauen oder stillschweigend Systemsoftware ändern.
- Anwendungsbuilds über den Reactor mit `-pl app -am` oder als vollständigen
  Root-Build ausführen; Shared wird vor seinen Verbrauchern gebaut. Direkte
  Modulaufrufe ohne Reactor benötigen zuvor installierte Abhängigkeiten.
- Maven immer mit ausdrücklichem Ziel aufrufen. Root und Anwendungsmodul haben
  keinen automatischen Anwendungsstart als Defaultziel.

### Fehleranalyse und API-Änderungen

- Bei Fehlern den eigenen Diff und die erste relevante Ursache untersuchen, statt
  nur Folgefehler zu behandeln. Externe Blocker klar benennen.
- Keine Funktionen entfernen und Java nicht herunterstufen, um Fehler zu umgehen.
- Bei API-Änderungen die offizielle Dokumentation der verwendeten Version prüfen.
  Annahmen und ungeprüftes Verhalten ausdrücklich als solche kennzeichnen.

## 9. Tests und Ausführungsfreigaben

- Vor Testarbeiten die [Testanleitung](docs/tests.md) lesen und anwenden; beim Schreiben,
  Ändern oder Ausführen von Browserfällen zusätzlich die [Browser-Testanleitung](browser-tests/README.md).
- Bei Verhaltensänderungen sinnvolle gezielte Regressionen ergänzen. Bestehende Tests
  wiederverwenden; keine doppelten Implementierungen oder abgeschwächten Assertions.
- Gezielte JUnit-/Helpertests und Stil-/Ressourcenprüfungen gehören zum passenden
  Änderungsauftrag. Browserläufe benötigen eine ausdrückliche Freigabe pro Auftrag;
  frühere Freigaben gelten nicht pauschal für spätere Aufgaben.
- Der ausdrückliche Auftrag „große Testrunde“ umfasst Browser DE/EN und die nötigen
  Testergänzungen gemäß dem Skill; dafür nicht erneut fragen. Automatische Skillwahl,
  Skill-Erstellung oder Trockenprüfung allein erlaubt keinen Browserlauf.

### Isolierte Browserläufe und Ablage

- Vor jedem Browserlauf `runs.directory` aus `browser-tests/local.properties`
  prüfen. Ein eingetragener Pfad ist verbindlich, auch bei gezielten Läufen und
  Nachtests. Abweichende Startparameter, System- oder Umgebungsvariablen dürfen den
  Pfad nicht übersteuern. Fehlt der Eintrag oder ist das Ziel unbrauchbar, vor dem
  Start den Ablageort klären. Details zur [lokalen Ablage](browser-tests/README.md#ablageort-lokal-konfigurieren).
- Nur eigene isolierte Testdatenbanken und Testdienste verwenden; keine bestehenden
  Anwendungsdaten oder fremden Prozesse als Testfixture benutzen.
- Browser DE und EN am selben unveränderten aktuellen Image prüfen. Die bestehende
  klassenweise Worker-Parallelisierung verwenden; jeder Worker hat seine eigene Umgebung,
  innerhalb eines Workers bleibt JUnit sequenziell. Keine Parallelität mit gemeinsamen
  Fixtures und keine konkurrierenden Builds oder Imagewechsel während eines Laufs.
- Keine Anwendung starten, vorhandene Daten verändern oder echten Mailversand auslösen,
  sofern dies nicht vom Auftrag umfasst ist. Maven-Profil `it` startet/stoppt die
  Anwendung und benötigt eine entsprechende Freigabe.

### Nachweise und Abschlussprüfung

- Offenen automatisierten Testbedarf gemäß Punkt 3 zentral erhalten. Menschliche
  Sonderprüfungen bleiben im manuellen Katalog; Einzelheiten stehen in der Testanleitung.
- Testergebnisse nur für tatsächlich ausgeführte Prüfungen melden. Browserbelege sind
  temporäre Diagnosedaten, kein Dokumentationsarchiv; bestehende Runs nur auf Auftrag löschen.
- Vor Abschluss `git diff --check` ausführen und den Änderungsumfang prüfen.
  Durch Builds geänderte versionierte generierte Dateien prüfen und benennen;
  nur bei Aufgabenbezug übernehmen, nicht pauschal verwerfen.

## 10. Git und fremde Änderungen

- Vor Änderungen Branch und Arbeitsstand mit `git status --short --branch` prüfen.
  Vorhandene Änderungen erhalten; fremde Arbeit nicht überschreiben oder verwerfen.
- Commit, Merge und Push benötigen einen entsprechenden Benutzerauftrag. Ein
  ausdrücklich beauftragter Skill kann diese Freigabe für seine definierten Schritte
  bereits enthalten; dafür nicht erneut fragen. Automatische Skillwahl allein oder
  die Bitte um eine Commit-Message erteilt keine solche Freigabe.
- Den Branch-, Commit- und Abschlussablauf des beauftragten Skills oder Befehls
  beachten. Keine zusätzlichen Git-Aktionen außerhalb seines Umfangs erfinden.

### Aufräumen und Commit-Text

- Aufräumen und Löschen nur, soweit der Benutzerauftrag oder der ausdrücklich
  beauftragte Skill dies umfasst. Keine eigenmächtigen destruktiven Aktionen wie
  `git reset --hard`, `git checkout --` oder `git clean`; fremde Änderungen erhalten.
- Bei beauftragten Commits die abgeschlossene Änderung auf Deutsch in Vergangenheitsform
  beschreiben, keine erst geplanten Arbeiten.

## 11. Ergebnisberichte

- Ergebnis und wesentliche Änderungen kurz und ehrlich auf Deutsch berichten.
- Prüfungen nur mit tatsächlich ausgeführten und beobachteten Ergebnissen als bestanden
  melden; relevante Testzahlen nennen. Fehler, offene Arbeiten und nicht ausgeführte
  Prüfungen sichtbar machen. Ohne Ausführung ausdrücklich darauf hinweisen.
- Commit-Hashes nur aus tatsächlicher Git-Ausgabe übernehmen. Laufzeiten nur bei
  gemessenem Beginn und Ende nennen; keine Angaben erfinden oder ungeprüft behaupten.

## 12. Design und gemeinsame Theme-Bausteine

- Vor UI-/Designarbeiten die [Theme-Anleitung](docs/theme.md) lesen und anwenden.
  Dort stehen die bestehenden Bausteine, festen Gestaltungswerte und CSS-Zuständigkeiten.
- Neue Oberflächen auf vorhandenen Vaadin-/Cosmos-Komponenten, Klassen und Tokens
  aufbauen. Eingaben, Panels, Tabellen, Buttons und Dialoge übernehmen den bestehenden
  Standard; keine eigene parallele Gestaltung für bereits vorhandene Bausteine erfinden.
- Vor neuen UI-Bausteinen einschließlich Layouts die Komponenten und APIs der tatsächlich
  verwendeten Vaadin-Version prüfen. Passende native Flow-Komponenten bevorzugen
  und über deren öffentliche APIs, Theme-Varianten, Parts und vorhandene Cosmos-Tokens
  gestalten. Das gilt auch für Badges, Avatare, Karten und Auswahl-/Bestätigungsbausteine.
- Für Vaadin-API-, Komponenten- und Theme-Fragen den eingerichteten Vaadin-Dokumentations-MCP
  bevorzugen: Version aus `app/pom.xml` ermitteln, die passende stabile Minor-Reihe
  sowie Java/Flow und Aura verwenden. Offizielle Vaadin-Skills ergänzen die Projektregeln;
  ihre [Einordnung und Grenzen](docs/codex-skills.md#vaadin-dokumentationszugang-und-offizielle-skills)
  beachten. Bei fehlendem MCP offizielle Versionsdokumentation oder lokale API-Quellen
  verwenden und die Einschränkung benennen, keine API aus dem Gedächtnis erfinden.

### Layouts und Bedienelemente

- Einfache Zeilen, Spalten und Formanordnungen bevorzugt mit passenden Vaadin-Layouts
  wie `HorizontalLayout`, `VerticalLayout` und `FormLayout` aufbauen, damit Anordnung,
  Abstände und Ausrichtung im Java-Code gut lesbar bleiben. Div-Container mit CSS
  Grid/Flex gezielt verwenden, wenn konkrete responsive Anforderungen damit klarer
  und einfacher umzusetzen sind, etwa der Wechsel von mehreren Spalten auf breiten
  Bildschirmen zu untereinander angeordneten Bereichen auf schmalen Displays.
  Mehrere Bildschirmgrößen allein sind kein Grund, Vaadin-Layouts zu ersetzen.
- Wenn Vaadin keinen passenden Baustein bietet oder dessen Funktionsumfang nicht
  genügt, vor einem eigenen Ersatz aus Div/Span, HTML oder JavaScript beim Benutzer
  nachfragen: konkrete Lücke, geprüfte Alternative und benötigten Eigenanteil erläutern.
  Gewöhnliche Layoutcontainer und fachliche Zusammensetzungen nativer Komponenten
  sind kein solcher Ersatz. Bereits ausdrücklich freigegebene Sonderlösungen und
  Icons bleiben gültig; bestehende Ansichten nicht ungefragt nachträglich umbauen.
- Die Komponente muss auch fachlich passen: Aktionen, Bestätigungen und Downloads
  werden durch native Vaadin-`Button`-Komponenten ausgelöst. `Anchor` dient der
  Navigation; ihn als Aktionsbutton zu gestalten erfüllt diese Vorgabe nicht.
  Native Buttons verwenden die gemeinsamen Theme-Regeln. Keine lokalen Nachbauten
  ihrer Grund-, Hover-, Fokus- oder Disabled-Gestaltung anlegen. Vor einer technisch
  notwendigen Ausnahme die konkrete Lücke erläutern und die Zustimmung abwarten.
  Designaufgaben gehen von der laufenden Vaadin-Ansicht aus. Für Stitch können
  daraus temporäre HTML-Abzüge mit synthetischen Daten erstellt werden.

### Gemeinsamer Standard und Sichtprüfung

- Abgestimmtes gemeinsames Design nur mit Zustimmung des Benutzers ändern. Eine lokale
  Anpassung erlaubt keine globalen Änderungen oder unbeabsichtigte Änderungen an Icons,
  Größen und anderen Ansichten.
- Neue oder abweichende Gestaltung zunächst in der zuständigen lokalen Style-CSS
  eingrenzen. Erst nach ausdrücklicher Freigabe in gemeinsame Theme-Regeln/Tokens
  übernehmen, Provisorien bereinigen und die Theme-Dokumentation im selben Stand ergänzen.
  Vorhandene gemeinsame CSS-Quellen bilden das Template; Details stehen in der Anleitung.
- Die Theme-Anleitung aktuell halten: freigegebene neue Bausteine mit Einsatz,
  Klassen/Tokens und zuständiger Datei beschreiben, damit spätere UIs sie wiederverwenden.
  Feste Pixel-/Farbwerte nur dort und in ihren CSS-Quellen pflegen.
- Nach UI-/Designänderungen erklären, ob Browser-Refresh, Build und/oder Neustart nötig
  sind. Keine sichtbare Übernahme behaupten, solange nur Quellen geändert wurden.

## Projekt-Skills

Die konkreten Arbeitsabläufe liegen unter `.agents/skills/`.
Bedienung und Umfang: [Arbeiten mit Codex](docs/codex-skills.md).
