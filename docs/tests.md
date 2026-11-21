# Tests

| Ich möchte … | Abschnitt |
| --- | --- |
| die passende Testebene wählen | [Testarten](#testarten) |
| einen konkreten Fehler absichern | [JUnit-Regressionsprüfungen](#junit-regressionsprüfungen) |
| lokale Tests ausführen | [Java und Frontend](#java-und-frontend) |
| die vollständige Oberfläche prüfen | [Browserrunde](#vollständige-browserrunde) |
| offene Prüfungen übergeben | [Testbedarf](#übergabe-offener-testaufgaben) |
| echte Mailprogramme oder Geräte beurteilen | [Manueller Katalog](manual-tests/README.md) |

## Testarten

| Ebene | Prüft |
| --- | --- |
| JUnit / isoliertes H2 | Fachregeln, Transaktionen, Rollback, Rechte, Zeitgrenzen und Konkurrenz |
| Browser DE und EN | Sichtbare Abläufe über echte UI und eigene Mailpit-Mails |
| Browser-Helfertests | Auswahl, Reporter, Sprachkatalog und Runner ohne App-Container |
| JavaScript-Offlinetests | Frontendparser, Bildeditor und geschützter PDF-Download |
| Manuelle Abnahme | Menschliche Wahrnehmung, echte Geräte, Hilfsmittel und Mailclients |

Aktuelle Ergebnisse stehen nur im [Prüfstand](status.md), nicht in einer Kette alter
Laufberichte. Vorhandene Testfälle sind kein Nachweis eines erfolgreich ausgeführten Laufs.

Für unbeaufsichtigte HTTPS-Browserläufe die separate Test-CA einmalig bewusst mit
`browser-tests-zertifikat-einrichten.bat` im Projektroot einrichten. Normale Läufe
lesen Windows-Vertrauen nur und scheitern bei fehlender/ungültiger Einrichtung vor
Appstart. Einrichtung, Rückbau, Schlüsselisolation und der gezielte TLS-Negativtest
stehen in der [Browseranleitung](../browser-tests/README.md#isolation).

## Große Testrunde mit Codex

Auftrag, Umfang, Sonar-Abgrenzung und Wiederaufnahme stehen gemeinsam bei den
[Codex-Skills](codex-skills.md#große-testrunde). Diese Testanleitung beschreibt die
technischen Prüfungen und ihre Ausführung.

## Übergabe offener Testaufgaben

[docs/testbedarf.md](testbedarf.md) ist die einzige gemeinsame Liste offener
Ergänzungen oder Anpassungen automatisierter Tests, getrennt nach Browser- und
JUnit-Tests. Umsetzungen, Sonar-Pakete, Reviews und QA tragen dort sinnvolle erkannte
Lücken ein, sofern sie diese nicht im selben Auftrag bereits schließen und prüfen. Keine parallelen Listen in TODO,
Abschlussberichten oder Paketplänen als alleinige Übergabe führen.

Ein Eintrag enthält kurz: betroffene Funktion, Testart (JUnit/Browser), Szenario,
erwartetes Verhalten sowie Zustand offen oder wartend mit Grund. Geeignete vorhandene
Tests berücksichtigen, ähnliche Aufgaben zusammenführen und bestehende Einträge erhalten.
Eine Testaufgabe darf auch älter als der letzte Git-Vergleichsstand sein.

Bei der großen Testrunde ist diese Liste die Arbeitsliste. Vor dem Gesamtlauf
jeden Eintrag mit den vorhandenen Tests und Ergebnissen abgleichen. Bekannte
Fehlschläge gezielt reproduzieren, die Ursache in Anwendung oder Test beheben
und nachprüfen. Geeignete vorhandene Tests wiederverwenden und fehlende
Abdeckung in den passenden Suiten ergänzen.

Beim Abschlussreview jeden Eintrag erneut mit den tatsächlichen Ergebnissen
abgleichen. Vollständig belegte Punkte streichen, teilweise belegte auf die
fehlenden Prüfschritte kürzen und bei blockierten Fällen Befund und nötigen
Nachtest festhalten. Für Browserfälle gehören DE und EN zum Nachweis.

Erfordert eine Aufgabe zuvor eine neue Fachentscheidung oder einen grundlegenden
Umbau, gezielt fragen. Ohne Antwort bleibt sie mit Grund wartend; unabhängige Arbeiten
gehen weiter. Offener Bedarf wird weder durch einen grünen Teiltest noch beim Löschen
eines erledigten Paketplans entfernt. Im Bericht die verbleibende Lücke nennen.

Menschliche Sonderprüfungen stehen im [manuellen Katalog](manual-tests/README.md).
Die Properties-Vorlage bleibt minimal; keine zusätzlichen Protokollvorlagen oder
fiktiven Ergebnisarchive anlegen. Nach Automatisierung entfallene manuelle Doppelungen
entfernen, Abnahmen mit menschlichem Urteil erhalten.

Die Datei bleibt bei leerer Liste mit einer kurzen Leermeldung bestehen. Keine
Erledigt-Historie anhängen und die Liste nicht blind überschreiben. Der aktuelle
Ergebnisbericht steht in `docs/status.md`, menschliche Sonderprüfungen bleiben im
manuellen Katalog. Der Git-/Codevergleich ergänzt die Liste und erkennt nicht notierte Lücken.

## JUnit-Regressionsprüfungen

Anwendungstests liegen unter `app/src/test/java/`; vorhandene JUnit-Muster verwenden.
`ImageHelperTest` ist ein Beispiel ohne Anwendungsstart oder Datenbank.
Technische Regeln, Rollback und Konkurrenz bevorzugt hier prüfen, sichtbare Journeys
im Browser. Konkurrenz mit kontrollierter Synchronisierung statt allein mit Wartezeiten
prüfen. Benötigte UI-/Sessionfixtures stark referenzieren; Listener und Kontexte nach
jedem Test bereinigen. Nur isolierte Testdatenbanken verwenden.

Build-Erfolg, ausgeführte Tests und menschliche Abnahme unterscheiden: Ein Build ohne
Testklassen ist kein bestandener Funktionstest. Schon die Compile-Phase kann
Frontenddateien erzeugen; das Maven-Profil `it` startet und stoppt die Anwendung.

## Java und Frontend

Reactor-Builds bauen Shared vor den Verbrauchern. Java25 und
die [Stilprüfungen](entwicklung.md#codestil) gehören vor den Testlauf.

```powershell
# Anwendungstests ohne vollständigen optimierten Build:
.\mvnw.cmd test
# Alternativ: optimierter Build einschließlich aller Anwendungstests:
.\mvnw.cmd clean verify -Pproduction -Dvaadin.productionMode=true
node --test app/src/test/frontend/*.test.mjs
```

Der Root-Build führt Anwendungstests und die normalen Browser-Helfertests aus,
keine mit `browser` markierten Journeys. Gezielte Anwendungsbuilds verwenden
`-pl app -am`; Stilprüfungen laufen mit `-N` zentral im Root. Docker,
Browserstarter und geschützter Sonar-Ablauf verwenden ebenfalls den Reactor.
Ausgeführte Funktionsprüfungen, geprüfter Quellstand und die Zuordnung der
verfügbaren Sonar-Analyse stehen im [Prüfstand](status.md).

Die gemeinsame Java-Coverage wird gezielt mit dem Profil `coverage` gebaut und
gegen das wirksame Maven-Modell geprüft; Befehle und Grenzen stehen unter
[gemeinsamer Java-Coverage](entwicklung.md#gemeinsame-java-coverage). Das Profil
startet keine Browserjourneys. Es aggregiert die Messdaten der Anwendungstests
und der normalen Browser-Helfertests für App und Shared; Browsercode wird nicht
zu Anwendungscode umklassifiziert. Die optionale serverseitige Browsermessung
aus dem Runner bleibt separat.

### Release-Helfer

Die Offline-Regressionen für Versionierung, Artefaktbindung und lokale Release-Tags
gehören ebenfalls zur gepflegten Gesamtprüfung, ohne Browser oder Anwendung zu starten:

```powershell
.\.venv\Scripts\python.exe -m unittest discover -s scripts/release -p 'test_*.py' -v
```

### Coverage-Prüfer

Die Offline-Regressionen des Coverage-Prüfers gehören zu den gepflegten Helfern:

```powershell
.\.venv\Scripts\python.exe -m unittest discover -s scripts/coverage -p 'test_*.py' -v
```

Sie prüfen vollständige Module, Quell-/Testtrennung, Bytecode, Messsitzungen,
Berichtspfad und Aktualität sowie den Unterschied zwischen fehlendem Bericht und
gemessener Null. Ein neuer Bericht darf keine vor der Neukompilierung erhobenen
Messdaten verdecken; beide Testmodule benötigen Messdaten passend zu Shared.
Sie starten weder Maven noch Anwendung, Docker oder Sonar.

### Browser-Helfer ohne Journeys

`BrowserBootstrapTest` prüft unter Windows den echten PowerShell-Einstieg mit einem
eigenen Maven-Ersatz: abhängige Modulauswahl, Abbruch bei Buildfehlern und Ablehnung
eines falschen JDK vor dem Build. `BrowserCoverageTest` prüft App-/Shared-Extraktion
aus den Imagearchiven, zugehörige Quellen, fehlende Module/Archive, Pfadgrenzen und
die Ablehnung vorhandener Extraktionsstände. Die Helfer starten keine Journeys,
Anwendungscontainer oder Windows-Trustimporte. Der frische Docker-Build samt eigener
Start-/Coverageprüfung ist ein gesonderter, ausdrücklich freizugebender Nachweis.

### Abgrenzung und gezielte Auswahl

Der eingefrorene OpenCode-Workflow einschließlich seiner Python-/JavaScript-
Werkzeugtests gehört nicht zum gepflegten Standardprüflauf. Keine Anpassungen für
OpenCode vornehmen. Seine Provider-Smokes können echte Anfragen auslösen und werden
ebenfalls nicht ausgeführt. Eine gezielte Wiederaufnahme braucht einen eigenen Auftrag.

Gezielte Regressionen verwenden `-Dtest=KlasseA,KlasseB`; in PowerShell das ganze
Argument zitieren. Datenbanktests verwenden ausschließlich eigene isolierte H2-Datenbanken.
Frisches Schema und Wiederanlauf desselben Schemas werden separat geprüft.

### Optionaler echter HTTPS-Startertest

`IdeHttpsProxyTest` prüft den IDE-Starter mit eigenen kurzlebigen Prozessen,
einschließlich hartem Besitzerabbruch mit aktiviertem Java-Debugger. Der optionale
echte Caddy- und Anwendungsstart wird mit `-Dhttps.test.caddy=<absoluter Pfad zur caddy.exe>`
zugeschaltet: eigene temporäre CA, vollständige HTTPS-Zertifikatsprüfung und
frische In-Memory-Datenbank ohne `.env`-Import. Die vollständigen Starterfälle
benötigen freie IDE-Ports 8080/8081/8443 und verwenden ausschließlich eigene
Prozesse; ein belegter Port führt zum Fehler, vorhandene Dienste bleiben erhalten.
Der Anwendungsprozess startet ohne Testklassen und ohne Windows-Trustimport.
Die zusätzliche menschliche Abnahme des IDE-Komfortstarts ist bestätigt:
Start, Stop, harter Reset, Debug mit Breakpoint und HotSwap wurden vom Benutzer
in IntelliJ erfolgreich geprüft.
Nach dem Multi-Modul-Umbau sind außerdem Start/Stop, Debug und Breakpoint mit dem
richtigen Anwendungsmodul erneut vom Benutzer bestätigt.

Für die vollständigen Starterfälle zuvor den optimierten Vaadin-Frontendbuild
erstellen. Die Fälle starten sowohl im Produktions- als auch im Entwicklungsmodus
mit aktiviertem Java-Debugger. Das isolierte Laufzeitverzeichnis enthält eigene
Proxy-/CA-Ressourcen; der Vaadin-Projektpfad zeigt auf das echte `app`-Modul.
Eine bereinigte Kindprozessumgebung verhindert die Übernahme lokaler
Anwendungskonfiguration. Die HTTPS-Prüfung vergleicht die ausgelieferte CSS-Ressource
mit der gebauten Classpathressource und kontrolliert den anschließenden Prozessabbau.
Im Entwicklungsmodus kann Vaadin sein versioniertes `app/src/main/bundles/dev.bundle`
automatisch erneuern; Änderungen daran prüfen und benennen. Der Lauf startet keinen
Browser und importiert kein Zertifikat in den Windows-Truststore.

## Sonar-Helfertests

```powershell
.\.venv\Scripts\python.exe -m unittest discover -s scripts/sonar -p test_sonar.py -v
```

Die Offline-Regressionen prüfen Zugangsbehandlung, Pagination, Quellenzuordnung,
Branch-/Parallelitätsschutz und Serverabschluss ohne echten Sonar-/Docker-/Mavenzugriff.
Sie prüfen außerdem den vollständigen Reactor-Install, gleiche Profile bei Build,
Maven-Modell und Scanner, die gemeinsame Coverage-Vorprüfung sowie genau einen Upload.
Stil-/Modul-/Modellfehler, fehlgeschlagene Coverage-Prüfung, ein neuer Serverauftrag
oder geänderte Revision verhindern den Upload; alte Task-Metadaten gelten nicht als
neuer Scan. Die getrennten Coverage-Regressionen prüfen die konkreten fehlenden
Module, Quellen, Klassen und Messdaten. Der manuelle Findings-Export prüft
Analysezuordnung, vollständige Kategorien und den Erhalt vorhandener Exporte bei
Analysewechsel oder Schreibfehler; Tests arbeiten ausschließlich mit künstlichen
Serverantworten und temporären Dateien. Beide Helfersuiten zusammen ausführen.
Sie gehören als gepflegte Python-Helfer zur großen Testrunde. Unter Windows wird
auch DPAPI mit künstlichen Testwerten geprüft; echte Zugangsdaten werden nicht gelesen.
Die tatsächliche MCP-Verbindung und der main-Projektscan bleiben separate Abnahmen:
[Einrichtung und Bedienung](entwicklung.md#sonarqube-und-codex).

## Vollständige Browserrunde

Vor dem Start den [lokalen Ablageort](../browser-tests/README.md#ablageort-lokal-konfigurieren)
prüfen. Der in `browser-tests/local.properties` gesetzte Wert `runs.directory`
gilt für beide Sprachläufe.

```powershell
.\browser-tests\run.ps1 -ReportingTests
.\browser-tests\run.ps1 -Suite all -Workers 2 -Language de
.\browser-tests\run.ps1 -Suite all -Workers 2 -Language en -NoBuild
```

DE baut das optimierte Image einmal; EN verwendet denselben unveränderten Image-Stand.
Der Runner legt pro Worker eigene Datenbank, Mailpit und Ports an und räumt seine
Umgebung wieder ab. Bestehende Entwicklungscontainer werden nicht als Testfixture benutzt.
Keine zweite unabhängige Testausführung gegen dieselben Ausgaben starten, während
der eigene Runner noch arbeitet. Seine getrennten Worker laufen ausdrücklich parallel;
innerhalb jedes Workers bleibt JUnit sequenziell.

Schritte und erwartete Ergebnisse stehen pro Fall in `@Description`, die ID in
`@DisplayName`. Gemeinsame UI-Aktionen gehören in `pages/`, technische Regeln in JUnit.
Neue Fälle nicht als Kopie vorhandener Journeys hinzufügen; konkrete Lücken schließen.

Vor dem Schreiben, Ändern oder Ausführen von Browserfällen die
[Browseranleitung](../browser-tests/README.md) lesen und anwenden. Sie beschreibt
Auswahl, [Worker-Parallelisierung](../browser-tests/README.md#parallelisierung),
Isolation, Fallgestaltung, Reports und Fehlerdiagnose. Lokale Screenshots/Traces
im konfigurierten Laufverzeichnis sind temporäre Diagnosedaten. Wichtige aktuelle
Ergebnisse werden knapp im Prüfstand festgehalten.
Browserläufe durch Agenten benötigen eine ausdrückliche Freigabe pro Auftrag.

## Mailansicht mit eigenem Postfach

Der ausdrücklich aktivierte `ManualEmailPreviewIT` sendet Beispiele zur menschlichen
Sichtprüfung. Er gehört nicht zum normalen Testlauf. Einrichtung und Sprachwahl:
[Mailbeispiele zur Sichtprüfung](manual-tests/README.md#mailbeispiele-zur-sichtprüfung).
`MailVisualPreviewTest` prüft Katalog, Empfängergrenzen und MIME-Versand offline mit
gemocktem Transport; dort werden keine echten E-Mails versendet.

## Grenzen

Mailpit prüft tatsächlichen SMTP-Versand im Testnetz, keine reale Internetzustellung.
Headless-Viewporttests ersetzen kein Mobilgerät oder Screenreader. Lokal getestete
Sperr- und Transaktionsverträge sind kein Nachweis eines Mehrinstanzbetriebs.
Coverage ist eine zusätzliche Sonar-Sicht, kein Ersatz für beobachtete Journeys.
