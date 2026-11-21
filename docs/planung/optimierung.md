# Optimierung

## Ziel

Allgemeine Optimierungspunkte im Portal und im Entwicklungsablauf sammeln.
Jeder Punkt hält das beobachtete Verhalten, den erwarteten Nutzen, den Aufwand
und eine passende Prüfung fest. Die Umsetzung einzelner Punkte wird nach der
Sichtung gemeinsam festgelegt.

## „Was ist neu?“ – Abstände im Release-Archiv

Status: geplant. Umsetzung und Screenshots folgen erst nach Freigabe.

- [ ] Zwischen Aufklapppfeil und Titel einer früheren Version testweise
  `Space M` (12 px) einsetzen.
- [ ] Im geöffneten Archiveintrag Innenabstand und Abstand zwischen den
  Inhaltsbereichen von 16 px auf `Space XL` (20 px) erhöhen.
- [ ] Den vertikalen Abstand zwischen den nummerierten Listeneinträgen im
  geöffneten Archiv testweise auf `Space XL` (20 px) setzen.
- [ ] Für die Sichtabnahme einen Vorher-Screenshot vor der Änderung aufnehmen
  und danach denselben geöffneten Eintrag bei gleicher Fensterbreite, Sprache
  und Zoomstufe erneut aufnehmen. Beide Screenshots zusammen vorlegen.

## Lombok – Bestandsanalyse und Umsetzung

Status: geplant. Nach dem Startsignal zuerst den Bestand analysieren und daraus
Arbeitspakete ableiten. Die klar begründeten Pakete anschließend umsetzen.
Maßstab sind die bestehenden Projektkonventionen.

- [ ] Die versionierten Java-Produktiv- und Testquellen aller Module sichten.
  Vergleichbare Klassen auf uneinheitlichen Lombok-Einsatz prüfen und
  ausgeschriebenen Standardcode mit konkretem Vereinfachungspotenzial erfassen.
  Die Lombok-Einrichtung der jeweiligen Module berücksichtigen.
- [ ] Bei bestehendem Lombok prüfen, welche Annotationen weiterhin passen
  und welche enger gefasst oder durch expliziten Code ersetzt werden sollten.
  Insbesondere bei JPA-Entitäten und sensiblen Feldern die Auswirkungen auf
  `equals`, `hashCode`, `toString`, Konstruktoren und Setter berücksichtigen.
- [ ] Die Befunde in fachlich zusammenhängende Arbeitspakete bündeln. Pro
  Paket Fundstellen, geplante Änderung, konkreten Nutzen, Risiken und
  passende gezielte Prüfungen festhalten. Kleine, verhaltensneutrale Pakete
  zuerst bearbeiten.
- [ ] Die Pakete einzeln umsetzen und prüfen. Bestehende Verträge, Sichtbarkeit
  und fachliche Logik erhalten. Befunde mit offenen Fachentscheidungen samt
  Entscheidungsbedarf im Plan lassen und unabhängige Pakete weiterbearbeiten.

## Vorrangig: Browserläufe wieder alltagstauglich machen

Die Erfahrungswerte am Entwicklungsrechner liegen bei rund 20–30 GB je
Sprachlauf und drei bis vier Stunden für eine grüne Runde in DE und EN.
Mit Korrekturen und Nachtests am offenen Testbedarf wurden rund 120 GB
zusätzliche Daten und 13 bis 15 Stunden beobachtet. Der letzte dokumentierte
Gesamtlauf umfasste 389 Browserfälle je Sprache. Die Ursachen für Zeit- und
Speicherverbrauch sind noch zu messen. Bis zur Verbesserung greift der dokumentierte
[Release-Übergangsweg](../releases.md#vorübergehend-ohne-browser-vollrunde).
Für den lokalen Release `0.2.1` wurde auf ausdrückliche Freigabe die
Gesamt-QA einschließlich Browser DE/EN und Sonar-Gate als Freigabebedingung
ausgesetzt. `0.2.2-SNAPSHOT` ist die Basis für die Optimierung.

Ziel sind höchstens 60 Minuten pro Sprache für einen grünen Lauf auf dem
Entwicklungsrechner. Den einmaligen Image-Bau separat ausweisen. Als Sparziel
60–80 % weniger Aufwand anstreben und Laufzeit sowie Speicher getrennt gegen
vergleichbare Läufe messen. Die Zahl der Testfälle ergibt sich aus der
benötigten Abdeckung.

- [ ] Jede Browser-Testklasse und darin jede Prüfung einzeln sichten. Pro Klasse
  die abgedeckten Abläufe, unverzichtbare Prüfungen und Kandidaten zum
  Zusammenlegen, Verschieben oder Streichen mit Begründung festhalten.
  Gemeinsame Browser- und Anwendungsfixtures, Page Objects und Testhelfer
  auf wiederholte Navigation, Anmeldung, Datenaufbau und Wartezeiten prüfen.
  Die Analyse klassenweise abschließen und daraus Arbeitspakete bilden.
- [ ] Kritische Abläufe in Browsern absichern, etwa Anmeldung, Rechte,
  Kontoverwaltung, Tickets, Benachrichtigungen und Konfiguration. Auf festen
  Desktop-, Tablet- und Smartphone-Größen repräsentative responsive Abläufe
  in DE/EN prüfen. Geeignete Kriterien sind erreichbare Aktionen, bedienbare
  Dialoge, verständliche Fehlerzustände, lesbare Inhalte, passende Umbrüche
  und ausbleibender störender Überlauf. Wiederholungen über Sprache und Größe
  auf ihren jeweiligen zusätzlichen Erkenntniswert prüfen.
- [ ] Rein kosmetische Detailprüfungen wie Icon-Varianten und genaue
  Innenabstände aus der regulären Runde herausnehmen. Funktionale Folgen
  wie verdeckte Aktionen und unbedienbare Layouts weiter absichern.
  Fachregeln und Zeitgrenzen nach Möglichkeit mit JUnit prüfen. Für
  notwendige zeitversetzte Browserabläufe kurze isolierte Testzeiten oder
  steuerbare Zeit prüfen, bei unverändertem Anwendungsverhalten. Gezielte
  Suites oder Einzelfälle für Nachtests nutzen.
- [ ] Laufzeit und Spitzenbelegung für Image-Bau, Worker-Aufbau, Tests,
  Nachtests und Berichtserstellung getrennt ermitteln. Vorhandene Berichte
  und Größenmetadaten zuerst nutzen. Laufverzeichnisse und temporäre
  Worker-Dateien getrennt von Maven-, Playwright- und Docker-Daten messen.
  Traces, Screenshots und Report-Anhänge erfolgreicher Fälle auf ihren
  Diagnosewert prüfen. Für erfolgreiche Läufe kompakte Ergebnisse und
  für Fehlschläge gezielte Diagnosebelege vorsehen.
- [ ] Nach der Optimierung Laufzeit, Spitzenbelegung und Abdeckung belegen.
  Danach den bisherigen Release-Ablauf mit verpflichtender Gesamt-QA
  wiederherstellen. Dazu gehören DE/EN am selben Image, Coverage und das
  grüne Sonar-Gate für den Kandidaten. Die Übergangsausnahme dann entfernen.

### Erster Umsetzungsschritt: Zehn-Prozent-Pilotversuch

Nach Abschluss der Planung und Startsignal den Pilotversuch tatsächlich
umsetzen und ausführen. Als Stichprobe rund zehn Prozent des aktuellen
Browserbestands aus mehreren Klassen selbst auswählen. Beim zuletzt
dokumentierten Stand von 389 Fällen entspricht das etwa 39 Fällen.
Fachliche Abläufe und responsive Prüfungen aufnehmen, damit die Stichprobe
sowohl Wiederholungen als auch umfangreiche Diagnosebelege enthält.

- [ ] Auswahl, Klassen und Fallzahl vorab festhalten. Die ursprünglichen
  Fälle gezielt als Vorher-Messung ausführen.
- [ ] Die ausgewählten Fälle umbauen. Funktions- und Bedienbarkeitsprüfungen
  erhalten, rein kosmetische Details und redundante Schritte reduzieren.
  Sinnvolle Zusammenlegungen festhalten, damit der Vergleich trotz einer
  möglicherweise geänderten Fallzahl nachvollziehbar bleibt.
- [ ] Die überarbeitete Auswahl gezielt erneut ausführen. Vorher und nachher
  dasselbe Anwendungsimage und dieselbe Workerzahl verwenden. DE mit DE
  und EN mit EN vergleichen. Den einmaligen Image-Bau getrennt ausweisen.
- [ ] Je Klasse Fallzahl, Laufzeit und Größe der zuordenbaren Artefakte
  vorher und nachher angeben. Gemeinsame Kosten wie Aufbau, Docker-/Build-Cache
  und Gesamtbericht gesondert messen. Für die Stichprobe die Einsparung
  und die erhaltene Funktionsabdeckung ausweisen.

## JUnit – Aussagekraft und Lesbarkeit

Nach dem Browser-Pilot eine vergleichbare Stichprobe von rund zehn Prozent
der JUnit-Fälle aus unterschiedlichen Klassen untersuchen. Vorrang haben
Verständlichkeit, sinnvoller Prüfgegenstand und Wartbarkeit. Die Laufzeit
ist bei diesem Punkt nachrangig.

- [ ] Repräsentative Fachregel-, Service-/Datenbank- und UI-nahe Tests auswählen.
  Pro Klasse klären, welches Verhalten oder welcher Fehler damit abgesichert
  wird, ob mehrere Fälle denselben Vertrag prüfen und ob die Aussage von
  Aufbau, Hilfsmethoden oder Mock-Details verdeckt wird.
- [ ] Prüfen, ob Ausgangslage, Aktion und erwartetes Ergebnis direkt im Test
  erkennbar sind. Aussagekräftige Namen und kleine Testdaten verwenden.
  Hilfsmethoden sollen technische Vorbereitung verkürzen und die fachlichen
  Voraussetzungen sichtbar lassen. Parametrisieren, wenn Fälle denselben
  Vertrag prüfen und die Tabelle die Beispiele leichter verständlich macht.
- [ ] Konkrete Fundstellen mit Empfehlung sammeln. Doppelte Abdeckung nur
  zusammenlegen, wenn Rechte, Fehlerfälle, Grenzwerte, Transaktionen und
  andere eigenständige Verhaltensverträge weiter geprüft werden.
- [ ] Die Analyse gemeinsam durchgehen. An ausgewählten Klassen anschließend
  einen Vorher-Nachher-Vergleich für Lesbarkeit und erhaltene Abdeckung
  erstellen. Die überarbeiteten Klassen gezielt mit JUnit prüfen.

## Erste Prüfpunkte

| Bereich | Ausgangspunkt | Zu prüfen |
| --- | --- | --- |
| Entwicklungsstart | Eine alte lokale Vorschau-Einstellung hat in IntelliJ die Build-Version der Release-Notizen überschrieben. | Prüfen, ob sich die wirksame Build-Version und die Herkunft einer abweichenden Einstellung bei der Diagnose schneller erkennen lassen. |
| Mobile Bedienung | Für Auswahlaufhebung und Hilfetexte auf Touch-Geräten gibt es bereits [offene Punkte](../../TODO.md#künftige-anwendungsfunktionen). | An konkreten Dialogen und Listen prüfen, welche Aktionen auf schmalen Geräten schwer erreichbar sind und welche bestehenden Komponenten helfen. |
| Ladezeiten | Ticketliste und Benachrichtigungseingang sind mögliche Messpunkte. | Zeiten mit isolierten Testdaten messen und erst anhand der Ergebnisse mögliche Engpässe bewerten. |

Bestätigte Fehler kommen mit ihrem Nachtest in [BUGS.md](../../BUGS.md).
Offene automatisierte Prüfungen bleiben im [Testbedarf](../testbedarf.md).

## Offene Arbeit

- [ ] Prüfpunkte mit konkreten Beobachtungen ergänzen und nach Nutzen und Aufwand einordnen.
- [ ] Die Ergebnisse gemeinsam sichten und die ersten Umsetzungspunkte auswählen.
