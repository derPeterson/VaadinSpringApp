# Editor und Cosmos-Folgearbeiten

Stand **Pakete 1 bis 4 umgesetzt, gemeinsame Sichtung abgeschlossen**.
Die drei offenen automatisierten Browserprüfungen stehen im
[Testbedarf](../testbedarf.md#browser-tests). Die Designfrage zur
Glockenvorschau ist für eine spätere Besprechung vorgemerkt. Punkt 5
ist abgeschlossen. Die Projektskills werden im Alltag erprobt.
Arbeitsbranch ist `feature/editor-und-cosmos-folgearbeiten` auf Basis von
Release 0.4.0 mit anschließendem Snapshot.

## 1. Bilder im Editor

Der [detaillierte Bildplan](bilder-im-editor.md) hält Umfang und Prüfungen fest.
Er beschreibt Upload, Speicherung, Alternativtext, die Darstellung in beiden
Schreibansichten und die Rechte beim Abruf in Vorschau, Postfach und Ticket.
Dateiauswahl, Einfügen aus der Zwischenablage, Nachrichten ohne Text
sowie eine Großansicht gehören zur ersten Stufe.
Die abgenommenen Ergebnisse stehen in der
[Sammelliste für Bilder](bilder-im-editor.md#sammelliste-zur-sichtung).

## 2. Syntax-Highlighting im Cosmos-Stil

Der [Detailplan für Syntax-Highlighting](syntax-highlighting-im-editor.md)
beschreibt die Hervorhebung in Vorschau, Nachrichtenanzeige und Markdown.
In „Formatiert“ bleiben Codeblöcke direkt bearbeitbar. Syntaxfarben in
dieser Ansicht sind zurückgestellt, weil das HugeRTE-Plugin den Direktmodus
durch einen Dialog ersetzt.

## 3. Empfängerliste gesendeter Benachrichtigungen

Stand **Funktion und Gestaltung abgenommen**, einschließlich der
Schriftgröße des `+N`-Zählers am Desktop.
Die JUnit-Prüfungen decken die Metadaten und den wiederverwendeten Suchdialog
auf Deutsch und Englisch, die Zuordnung je Mitteilung und den Umgang mit
umbenannten, gelöschten und fremden Konten ab. Die gezielte UI-Testsuite
bestand mit 188 Fällen. Der Browserlauf für Vorschau und Versandhistorie
bestand auf demselben Image mit je zwei Fällen auf Deutsch und Englisch.
Die historische Empfängerzahl bleibt nach einer Kontolöschung erhalten.
Der Nachtest mit emuliertem Touch bestand auf Deutsch und Englisch.
Ein Tipp öffnete auf 390 px die Empfängersuche für die ausgewählte Mitteilung.

- In „Eigene gesendete Benachrichtigungen“ die bisherige Empfängerzahl
  durch eine kompakte Avatargruppe mit zwei oder drei Avataren und
  bei Bedarf `+N` ersetzen. Die gesamte Gruppe per Klick, Tipp oder
  Tastatur öffnen können.
- In der Versandzeile Datum, Uhrzeit und Empfänger mit Mittelpunkten trennen.
  Ein kleiner Abstand trennt die sekundäre Beschriftung „Empfänger“ von
  der Avatargruppe. Der
  Überlaufzähler übernimmt Farben, Rahmen und Schriftgewicht der Vorschau.
  Die Zahl ist bei unveränderter Avatargröße größer gesetzt.
- Die Empfängerliste aus der Vorschau wiederverwenden. Sie zeigt die
  ursprüngliche Gesamtzahl und bietet eine Suche nach Name und E-Mail.
  Der Zugriff folgt den bestehenden Rechten für die eigene Versandhistorie.
- Die beim Versand gespeicherten Kontozuordnungen verwenden. Bestehende
  Konten erscheinen mit aktuellem Namen und aktueller E-Mail-Adresse.
  Bei gelöschten Konten bleibt die ursprüngliche Gesamtzahl erhalten.
  Die Liste zeigt zusätzlich beispielsweise „1 Empfänger nicht mehr
  verfügbar“.
- Auf Desktop und Smartphone prüfen, dass die Gruppe in die Versandzeile
  passt und jede Mitteilung ihre eigene Empfängerliste öffnet. Die Suche
  und die Anzeige nach Umbenennung oder Löschung eines Kontos prüfen.

## 4. Buttons und Beschriftungen

Stand **Besprochene Hover- und Fokus-Anpassungen umgesetzt und abgenommen**.

- **Details-Schalter.** In der Zwei-Faktor-Anmeldung öffnet allein
  „Details“ den Bereich „Zugangsprobleme und Alternativen“. Wie bei den
  Ersatzcodes stehen Icon und Titel separat in der Zeile. Alle fünf
  beschrifteten Details-Schalter verwenden Blaugrau mit Weiß beim
  Überfahren. Dazu gehören auch „Anmeldung“ im Dialog „Benutzer bearbeiten“,
  gesendete Benachrichtigungen und die Wiederherstellungsanleitung im
  Ticketverlauf.
- **Aufklappzeilen.** In der E-Mail-Queue wird „Bereinigungsverlauf“ heller.
  Unter „Was ist neu?“ hellt beim Überfahren der Titel einer früheren
  Version vor dem ersten Trennpunkt auf. Version und Datum behalten dabei
  Farbe und Position.
- **Textaktionen in der Administration.** „SMTP-Einstellungen“ im
  E-Mail-Test, „Anbieter-Verwaltung öffnen“ bei Google und Microsoft sowie
  der Zeitpunkt unter „Letzte Aktivität“ wechseln von Blaugrau zu Weiß.
  Der Zeitpunkt behält seine gepunktete Unterstreichung.
- **Wiederherstellung und Authenticator.** „Hilfe zur Wiederherstellung“
  in der Sicherheitsbestätigung verwendet bereits den helleren Text-Hover.
  Die Links zu Google Authenticator, Microsoft Authenticator und 2fast
  verwenden ihn ebenfalls. Die gerahmten Zurück-Aktionen beim
  Wiederherstellen behalten ihren bestehenden Button-Stil.
- **Anmeldung und Registrierung.** „Jetzt registrieren“, „Passwort
  vergessen?“ und „Anmelden“ zeigen beim Überfahren eine Unterstreichung
  und den Handzeiger. Ihre Schrift bleibt blau.
- **Benutzermenü.** „Startseite“ wechselt von Blaugrau zu Weiß.
  „Abmelden“ wechselt von Hellrot zu einem kräftigeren Rot.
- **Panelrundung.** Die aktuelle Ausgabe und das Archiv unter „Was ist neu?“,
  der Bereinigungsverlauf, die Dashboardkarten und die Neuigkeitenkarte auf
  der Startseite verwenden die gemeinsame Rundung mit 16 px.

Die CSS-Prüfungen bestanden. Für den geänderten Aufbau der
Zwei-Faktor-Anmeldung bestanden 99 JUnit-Tests.

**Offen für eine spätere Designbesprechung.** In der Vorschau über die
Benachrichtigungsglocke öffnet ein Klick auf die Karte bereits die
Nachricht. Der Titel ist zusätzlich ein Button, wirkt aber wie ein Teil
der Karte. Gemeinsam festlegen, wie die Karte als durchgehende
Öffnen-Aktion erkennbar wird, der Titel optisch zur Karte gehört und
Tastaturfokus und Einzelaktionen verständlich bleiben. Der aktuelle Stand
dieser Vorschau bleibt bis zur Besprechung bestehen.

Bildanhänge und weitere Editor-Aktionen gehören zur Abnahme der
Editor-Pakete 1 und 2.

### Tastaturfokus

Stand **Umgesetzt, geprüft und anhand der Screenshots abgenommen**.
Eingabefelder und das Prozentfeld im Editor zeigen den Fokus bündig auf
der Feldkante. Der Tastaturrahmen kompakter Symbolbuttons liegt auf der
Buttonkante. Beim Klick auf den bereits fokussierten Button tritt er zurück
und erscheint bei Tastaturbedienung wieder.
Lesbare Profil- und Dialogangaben werden beim Tabben übersprungen.
Abgeschnittene Angaben behalten ihren Tastaturzugang zum Tooltip.
In Inbox und Glockenvorschau ist der Titel der Tabstopp zum Öffnen der
Nachricht. Textaktionen im Bereinigungsverlauf zeigen ihren Fokus mit
einer durchgehenden Unterstreichung.

Die letzte gezielte Browserprüfung bestand mit je sieben Fällen in Deutsch
und Englisch auf demselben Anwendungsstand. Die Sichtung erfolgte anhand
der Vorher-Nachher-Aufnahmen.

## 5. Projektskills

Stand **Abgeschlossen, für die Erprobung im Alltag freigegeben**.

Die [Analyse der acht Projektskills](projektskills-analyse.md) beschreibt
den Ausgangsstand und die Gründe für die Überarbeitung.

| Paket | Ergebnis und Prüfung | Abnahme |
| --- | --- | --- |
| 1. Review und Merge | `aenderungen-pruefen` und `branch-lokal-mergen` überarbeitet. Auftragsbeispiele und Übergang vom Bereinigungscommit zum Merge mit der Projektanleitung abgeglichen. | Freigegeben |
| 2. Lesbarkeit, Stitch und Umsetzungsplan | `lesbarkeit-pruefen` ersetzt `java-lesbarkeit`. Regeln und Beispiele für Java, JavaScript und CSS mit Review und Abschluss verknüpft. `stitch-entwurf` gegliedert und `umsetzung-starten` um ein Statusbeispiel ergänzt. Sprachabschnitte, Beispiele und Verweise geprüft. | Freigegeben |
| 3. Testrunde, Sonar und Release | In `grosse-testrunde` und der Merge-Nachprüfung die Wiederaufnahme bereinigt. In `sonar-bereinigen` Scanumfang und Ergebnis präzisiert. In `release-erstellen` Kandidatennachweise vorgezogen. Übergabe am Beispiel von 0.4.0 abgeglichen. | Freigegeben |

Abschlussprüfung: Alle acht Skill-Dateien, die lokalen Markdown-Verweise und
beide neuen Quellcodebeispiele geprüft. Aufträge zu Review, Commit, Merge,
Lesbarkeit, Wiederaufnahme und Release anhand der Anleitungen durchgegangen.

Im Abschlussreview die Auftragsgrenzen und den Commit des geprüften Indexstands
in `aenderungen-pruefen` präzisiert. Das Git-Verhalten mit teilweise gestagter
Datei im isolierten Test-Repository bestätigt. In `stitch-entwurf` den Abgleich
von Zielprojekt und Zielseite vor der Übergabe ergänzt.

Für die Alltagserprobung regelt [AGENTS.md](../../AGENTS.md#beobachtungen-zur-zusammenarbeit)
das Erfassen relevanter Vorfälle. Die lokale Beobachtungsliste ist von Git
ausgeschlossen. Eine gemeinsame Auswertung erfolgt auf Auftrag, sobald Erfahrungen
aus dem Alltag vorliegen.
