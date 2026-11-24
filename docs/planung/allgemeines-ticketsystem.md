# Allgemeines Ticketsystem

Die Umsetzung beginnt auf Basis von `0.3.1-SNAPSHOT` im Branch
`feature/allgemeines-ticketsystem`. Das bestehende Ticketsystem für die
2FA-Wiederherstellung bleibt erhalten.

Abgeschlossene Arbeitspakete reviewen, passend prüfen und mit einer
aussagekräftigen deutschen Nachricht einzeln committen. Beim Markdown-Editor
abgrenzbare Änderungen an Rahmen und Bedienung, Konvertierung und Abschluss
als Zwischenstände sichern. Temporäre Playwright-Dateien und ihre Helfer für
die Entwicklungsprüfung lokal halten.

## Stand des Nachtauftrags

- [x] **Release 0.3.0** lokal getaggt. JUnit, Browser-Vollrunde
  in DE und EN sowie Sonar abgeschlossen. `main` steht auf `0.3.1-SNAPSHOT`.
  Ergebnisse im [Prüfstand](../status.md).
- [x] Den **Cosmos-Hintergrund** untersucht. Die Animationen liefen in frischen
  Chrome- und Edge-Profilen. Im persönlichen Profil waren sie nach einem
  Chrome-Neustart wieder sichtbar. Der Benutzer hat den Fehlerpunkt geschlossen.
- [x] Im **Backend für allgemeine Tickets** mehrere offene Tickets pro Konto
  sowie Anlegen, Lesen, Antworten und Schließen mit Eigentümer- und Adminrechten
  umgesetzt. Gezielte JUnit-Tests bestanden. Die spätere Oberfläche steht im
  [TODO](../../TODO.md#künftige-anwendungsfunktionen).
- [x] Den **Cosmos-Editor** für Mitteilungen, Wiederherstellungsanfragen und
  Ticketantworten eingebunden. Gezielte JUnit-Tests sowie Browserprüfungen in
  DE und EN bestanden. Details stehen beim
  [Funktionsumfang](../anwendung.md#formatierte-mitteilungen-und-tickettexte).
- [x] Die **Agenten-Anleitungen** in `AGENTS.md` und sechs Projekt-Skills mit
  Zwischenüberschriften gegliedert. Betroffen waren `aenderungen-pruefen`,
  `branch-lokal-mergen` samt `references/nachpruefung.md`, `grosse-testrunde`,
  `release-erstellen`, `sonar-bereinigen` und `umsetzung-starten`.
  Commit `95593544` enthält die Gliederung.
- [x] In der **Tooltip-Bestandsaufnahme** 49 Stellen bewertet und für drei
  Empfehlungen Smartphone-Screenshots mit Entwürfen erstellt.

## Abnahme des Ticket-Backends

- [x] **Backend für allgemeine Tickets abgenommen.** Der Benutzer hat den
  Stand gesichtet. Alle 29 JUnit-Tests des Ticketdienstes bestanden.
  Die Tests decken mehrere offene Tickets, Zugriffsrechte und Statuswechsel
  sowie konkurrierende Übernahmen, veraltete Änderungen und Rollbacks ab.

Die weitere Editor-Arbeit steht im
[Sammelticket für den Markdown-Modus](#sammelticket-für-den-markdown-modus).

## Umgesetzte Editor- und Tooltip-Anpassungen

- [x] Den formatierten Editor auf den Formularen abgenommen, einschließlich
  Linkdialog, Feldhilfe, Kurzschreibweisen und zusätzlicher Werkzeuge.
- [x] Entwurf mit grauen Werkzeug-Icons und blauem Hover-/Aktivzustand
  gesichtet und zur Umsetzung freigegeben. Die beiden Werkzeugreihen folgen
  Variante B.
- [x] Werkzeugfarben umgesetzt. Das Info-Symbol rechts oben öffnet die
  Formatierungshilfe mit Beispielen und Tastenkürzeln auf DE und EN.
- [x] Beide Schreibansichten verwenden die vollständige Markdown-Linksyntax.
  Die Feldhilfe zeigt die Ticketnummer und eigene Beschriftungen als Linktext
  sowie den Linkdialog. Der bestehende Browserfall verwendet jetzt dieselbe Syntax.
- [x] Zitatblöcke über die Werkzeugleiste und `>` mit Leerzeichen ergänzt. Zitate
  bleiben in der Vorschau und im gespeicherten Text formatiert.
- [x] Die Tastaturhilfe steht am Ende der Formatierungshilfe und wird mit
  `Alt + 0` direkt angesprungen. Sie zeigt die Kürzel des Editors für das
  verwendete System. Kurzformen, Werkzeuge und Tastenkürzel verwenden die
  Originalsymbole aus der Werkzeugleiste, wenn die Aktion dort ein Symbol hat.
- [x] Vollbild über die obere Werkzeugleiste ergänzt. Der Entwurf bleibt beim
  Wechsel erhalten. `Esc` beendet den Vollbildmodus in der Schreibfläche.
- [x] Die Feldhilfe in das Cosmos-Seitenpanel verlegt. Absatzmenü und
  Tabellenauswahl greifen auf die Cosmos-Overlaywerte zurück.
- [x] Die Ticketverweise in der Feldhilfe belassen und den Linkhinweis unter dem
  Editor entfernt. Der Benutzer hat den entfernten Linkhinweis und die
  Standardhöhe von fünf Zeilen abgenommen. Der Editor unterstützt Monospace
  ohne Hinterlegung im Fließtext und Codeblöcke per Markdown-Kurzform.
- [x] Aktive Werkzeuge blau und deaktivierte Menüeinträge grau dargestellt.
  Vollbild verwendet Symbole für Hin- und Rückweg und positioniert das Lösch-X
  rechts oben in der Schreibfläche.
- [x] Freigegebenen Stitch-Entwurf der Feldhilfe umgesetzt. Funktionsnamen,
  Syntaxbeispiele und Tastenkappen sind optisch getrennt. Das Codeblock-Beispiel
  steht kompakt rechts neben dem Titel, die Linksyntax unter ihrer Beschriftung.
  Kurzformen, Werkzeugzeilen und Tastenkürzel zeigen Symbole. Der Linkdialog
  steht bei den Werkzeugen. Die Abschnittsüberschriften folgen dem Stil der
  Konfigurationshilfe.
- [x] Die blaue Markierung an Linkgrenzen entfernt, damit die Eingabe auch
  nach einem eingefügten Ticketverweis außerhalb des Links fortgesetzt wird.
- [x] Beim Editor die volle Formularbreite genutzt und die doppelten Fokusrahmen
  korrigiert. Werkzeughinweise, Scrollleiste, X zum Leeren und Linkhinweis angepasst.
- [x] Das X in die Schreibfläche verschoben und den nativen Ziehgriff zur
  vertikalen Größenänderung aktiviert.
- [x] Den Linkdialog an Cosmos angeglichen, einschließlich Hintergrund,
  Formularfeldern und Symbolen für Schließen, Abbrechen und Speichern.
- [x] Die Buttons für Schließen, Abbrechen und Speichern im Dialog
  „Link einfügen/bearbeiten“ wurden vom Benutzer gesichtet und abgenommen.
- [x] Die Schreibfläche übernimmt die Hover-Farbe der TextArea. Das Lösch-X
  ist grau und wird beim Überfahren heller. Variante B zeigt die Werkzeugreihen
  direkt und liefert den Wortlaut für den Linkhinweis. In der leeren
  Mitteilungsnachricht steht ein Platzhalter.
  [Stitch-Entwurf B](https://stitch.google.com/projects/8558999063336259907?node-id=5858982876981900430)
- [x] Der Mitteilungsentwurf und die geprüfte Vorschau nutzen beide die volle
  Breite. Über „Zurück“ bleibt der Entwurf erhalten.
- [x] Den Wechsel zwischen Entwurf und Vorschau gesichtet und abgenommen.
- [x] Die weiteren Rückmeldungen zu Entwurf und Vorschau umgesetzt. Die
  einzelnen Änderungen und Abnahmen stehen im Sammelticket darunter.
- [x] Der Details-Schalter gesendeter Mitteilungen verwendet denselben
  rahmenlosen Button wie der Anmeldeblock der Benutzerverwaltung.
  Der Benutzer hat ihn im Browser gesichtet und abgenommen.
- [x] Bei **Punkt 7** wechseln die Kontodaten in Profilmenü und Seitennavigation
  bei Überlauf in die zentrierte Ansicht. Auf Desktop, Tablet und Smartphone
  abgenommen.
  Automatisierte Nachprüfung siehe [Testbedarf](../testbedarf.md).
- [x] In **„Was ist neu?“** steht das Administrationsbadge mit dem Abstand der
  Highlights in einer eigenen Zeile unter dem Eintrag.
- [x] Bei **Punkt 35** öffnet der relative Aktivitätswert ein Popover mit
  Datum und Uhrzeit. Der Desktop-Tooltip zeigt denselben Text und pausiert bei
  geöffnetem Popover.
- [x] Das Aktivitäts-Popover ist auf Desktop und Smartphone abgenommen.
  Automatisierte Nachprüfung siehe [Testbedarf](../testbedarf.md).
- [x] Bei **Punkt 40** zeigen das SMTP-Badge im Mailtest und die Karte im
  Dashboard den gleichen Status direkt an. Die bisherigen Statusfarben bleiben.
- [x] Die SMTP-Anzeige in Mailtest und Dashboard ist abgenommen.
  Automatisierte Nachprüfung siehe [Testbedarf](../testbedarf.md).

## Abgenommenes Sammelticket „Editor und Mitteilungen“

Alle acht Änderungen sind umgesetzt und abgenommen.

1. **Lösch-X im Linkdialog.** URL, Anzeigetext und Titel zeigen bei Inhalt ein X
   im Cosmos-Stil. Das X leert nur das zugehörige Feld. **Abgenommen.**
2. **Platzhalter im Linkdialog.** URL, Anzeigetext und Titel haben DE- und
   EN-Platzhalter. In DE lauten sie „https://… oder #10001“, „z. B. Ticketdetails“
   und „Optionaler Hinweis zum Link“. Die Beschriftungen bleiben sichtbar. **Abgenommen.**
3. **Titel-Platzhalter im Mitteilungsentwurf.** Das leere Feld „Titel“ zeigt
   „z. B. Wartungsarbeiten am Freitag“ auf Deutsch und „e.g. Maintenance on Friday“
   auf Englisch. Die Feldbeschriftung bleibt sichtbar. **Abgenommen.**
4. **Empfängerauswahl mit Chips.** Ohne Auswahl steht im Feld der Platzhalter
   „Benutzer auswählen“. Bei Auswahl bleibt höchstens der letzte Name sichtbar.
   Der quadratische, gestapelte Vaadin-Überlaufchip zählt die ausgeblendeten Namen.
   Der Namenschip nutzt die verfügbare Breite vor der Suche. Name und Zahl
   sind in Primary gefüllt. Hinter den Chips bleibt Platz für die Suche nach Name
   oder E-Mail-Adresse. Das X neben dem Pfeil leert die manuelle Auswahl. Das
   Schließen der Liste setzt die Suche zurück. Bei „Alle Benutzer“ zeigt das
   deaktivierte Feld die Gesamtzahl als quadratischen Stapel und nutzt die
   übrige Breite für den letzten Namen. Beim
   Ausschalten erscheint die manuelle Auswahl wieder. Die Rollenauswahl bei der
   Benutzeranlage und -bearbeitung nutzt dieselbe Darstellung und Bedienung.
   **Abgenommen.**
5. **Runder Editorrahmen.** Der Aura-Hintergrund hinter HugeRTE ist transparent.
   Der sichtbare Rahmen und der Fokusrahmen verwenden den Radius der Cosmos-Eingabefelder.
   Das Lösch-X sitzt oben rechts in der Schreibfläche an der Position der normalen Textarea.
   **Abgenommen.**
6. **Rückaktion in der Vorschau.** Der vorhandene Pfeil und „Zurück“ (EN „Back“)
   führen zum erhaltenen Entwurf. **Abgenommen.**
7. **Empfänger und Prüfhinweis in der Vorschau zusammenführen.** Umgesetzt im
   Inhaltsbereich direkt unter der Nachricht. Links stehen Empfängerzahl und
   Hinweis zum Prüfen der Empfänger vor dem Senden, rechts die klickbare Avatargruppe. Auf
   Smartphones stehen Text und Avatare untereinander. Die Fußzeile enthält
   die beiden Aktionen. Die HTML-Skizze zeigt diese Anordnung. **Abgenommen.**
8. **Zähler der Versandhistorie.** Auf Smartphones passt das Badge seine Breite
   an den Text an und steht rechtsbündig unter der Kopfzeile. **Abgenommen.**

## Sammelticket für den Markdown-Modus

Status **Vom Benutzer im Browser abgenommen**. Die Sichtung umfasste Vollbild
und den Wechsel zwischen den Schreibansichten an mehreren Beispielen. Die
früheren DE- und EN-Läufe und die einzeln belegten Prüfschritte stehen im
Prüfplan. Die drei dauerhaften Browserfälle der
[`editor-regression`-Suite](../../browser-tests/README.md) liefen auf demselben
Image mit je drei bestandenen Fällen in DE und EN. Die gezielten JUnit-Läufe
für Formatierung, Mitteilungen und Tickets bestanden mit 221 und 128 Fällen.
Bei der Prüfung wurden die Kopfzellen, verbundene Zellen, die Markdown-Ausgabe
von Links mit Titel und das Tabellenraster am Smartphone korrigiert.

**Ziel** ist ein gemeinsamer Cosmos-Editor mit einem Entwurf und zwei
bearbeitbaren Ansichten. „Formatiert“ verwendet weiterhin HugeRTE. Beim
Umschalten wechselt nur die Schreibfläche. Kopfzeile, Fußleiste und die
eingestellte Höhe bleiben beim Wechsel im jeweiligen Normal- oder Vollbildmodus
erhalten.

1. **Zeilenumbrüche und Leerzeilen.** Normale Absätze, harte Umbrüche und
   bewusst freie Zeilen erscheinen als Markdown. Ticketverweise verwenden
   auch mit der Ticketnummer als Linktext die Markdown-Linksyntax.
2. **Formatierung im Markdown-Quelltext.** Ausgerichtete Absätze und
   Überschriften bleiben als HTML-Abschnitt mit `left`, `center` oder `right`
   bearbeitbar. Beim Rückwechsel werden die Cosmos-Klassen wiederhergestellt.
   Alle sechs Überschriftenebenen sind im Absatzmenü und per Rauten verfügbar.
   JUnit prüft jede Ebene mit zusätzlichem Fettdruck in beiden Richtungen.
   Tabellen ohne Kopfzeile und komplexe Tabellenstrukturen behalten ihr HTML. Unterstrichene
   Wörter behalten `<u>` direkt im Text. Aus der Sichtung kam die Korrektur
   für Aufzählungen hinzu. Ein unterstrichener Eintrag lässt die Listenmarker
   und die Durchstreichung im nächsten Eintrag als Markdown stehen. Der
   kombinierte Entwurf ist in JUnit geprüft. Der Browser-Nachtest steht aus.
   Die Feldhilfe erklärt beide Schreibansichten, Umbrüche und Codeblöcke.
   Die Texte auf DE und EN nennen die in Markdown erreichbaren Werkzeuge
   und erklären, wann Kurzformen und direkt eingegebene Links greifen.
   Unterstreichen und Ausrichtung zeigen „HTML in Markdown“ samt Beispiel.
   Die Tabellenhilfe zeigt je ein kurzes Beispiel in Markdown und HTML.
   Sie erklärt, wie man die Kopfzeile im Tabellenmenü setzt.
   Das Tabellenmenü bietet Strukturaktionen und verwendet den Cosmos-Stil.
   Absatz- und Tabellenmenüs übernehmen die Optik der Cosmos-ComboBox.
   Das Raster füllt sein Untermenü bis zum Rahmen.
   Menüicons und die schwebende Tabellenleiste zeigen Grau im Ruhezustand und
   Blau beim Überfahren, Drücken oder Tastaturfokus.
   Die festen Werkzeugleisten markieren Hover und aktive Formatierungen
   zusätzlich mit der dezenten Cosmos-Hintergrundfläche.
   Menüeinträge und der Kopfzellenwechsel sind im JavaScript-Test geprüft.
   Der [automatisierte Browser-Nachtest](../testbedarf.md#browser-tests) steht aus.
3. **Gemeinsame Fußleiste.** Beide Modi zeigen links „Formatiert“ und
   „Markdown“ mit Trennlinie und blauem Aktivzustand. Die manuell
   eingestellte Höhe und die Position des Ziehgriffs bleiben erhalten.
   Im Vollbild steht die Modusauswahl ebenfalls in der Fußleiste.
4. **Gemeinsame Kopfzeile.** Feldhilfe und Vollbildaktion stehen in
   beiden Modi oben rechts. Das Lösch-X sitzt bei Inhalt oben rechts in
   der Schreibfläche. Die übrigen Werkzeuge sind in Markdown gedämpft
   und deaktiviert.
   Aus der Sichtung kam die Korrektur für die Panelgrenzen hinzu. Der
   maximierte Editor soll in beiden Modi das sichtbare Panel ausfüllen
   und die Serviceleiste freilassen. Die Geometrie ist im JavaScript-Test
   abgedeckt. Der gemeinsame Rahmen schließt im Vollbild an allen Ecken.
   „Vollbildmodus verlassen“ zeigt das Verkleinern-Symbol aus dem Ticketsystem.
   Der Ziehgriff bleibt im Vollbild ausgeblendet. Der Benutzer hat das Vollbild
   im Browser erfolgreich geprüft.
5. **Hover-Farbe der Schreibfläche.** Beim Überfahren hellt die
   Schreibfläche auf. Kopf- und Fußleiste behalten ihren Hintergrund.
6. **Vorschau.** Ein Moduswechsel mit unverändertem Entwurf erhält die
   Freigabe, auch wenn Tabellen intern unterschiedlich formatiert werden.
   Änderungen am Inhalt erfordern eine neue Vorschau.

### Entwicklung mit temporären Playwright-Tests

Die [Playwright-Checkliste für den Editor](editor-markdown-pruefplan.md) enthält
die Reihenfolge, Eingaben und erwarteten Ergebnisse jedes Prüfschritts. Dort den
Fortschritt bis zur Abnahme festhalten. Die Checkliste legt die Kennzeichnung
und Entfernung der temporären Fälle fest und beschreibt die Auswahl weniger
repräsentativer Abläufe für den zentralen Testbedarf.

## Sonar-Vorbereitung für Release 0.4.0

- [x] **Vor dem Merge den Analyseumfang erweitert.** Das eigene JavaScript
  unter `app/src/main/frontend` und das Cosmos-CSS unter
  `app/src/main/resources/META-INF/resources/custom-theme` in den bestehenden
  Sonar-Scan aufnehmen. Der Maven-Reactor behält seine Java-Module, die
  bestehende JaCoCo-Coverage und die bisherigen CSS-Prüfungen. Die vorhandenen
  JavaScript-Tests liefern LCOV. Die Offline-Prüfungen für Sonar, Coverage
  und Frontend sind bestanden. Der erste Server-Scan auf `main` steht aus.

Nach dem lokalen Merge auf sauberem `main` den ersten Sonar-Lauf mit dem
erweiterten Umfang ausführen. In der Analyse konkrete JavaScript- und
CSS-Dateien nachweisen. Berechtigte Findings aus JavaScript und CSS zusammen
mit den übrigen Findings beheben und erneut scannen. Ein grünes Quality Gate
und möglichst null offene Findings sind das Ziel. Für den Tag muss der
abschließende Sonar-Nachweis dieselbe Revision wie die große Testrunde des
[Release-Kandidaten](../releases.md#qa-freigabe) verwenden.

## Folgeauftrag „Editor und Cosmos-Folgearbeiten“

Der [gemeinsame Folgeplan](editor-und-cosmos-folgearbeiten.md) bündelt die
fünf Punkte für die nächste Sichtung. Der detaillierte Bildplan ist dort
als erstes Arbeitspaket verlinkt.

## Gezielte Nachtests vor dem Merge

- [x] Profilmenü und Profilkarte in `identity-overflow` mit je 2 von 2
  bestandenen Fällen auf Deutsch und Englisch geprüft.
- [x] Wartung einschließlich sichtbarem SMTP-Status in `maintenance`
  mit je 9 von 9 bestandenen Fällen auf Deutsch und Englisch geprüft.
- [x] Versand und Postfach einschließlich `NOTIFY-03` und `NOTIFY-04`
  in `notifications` mit je 10 von 10 Fällen auf Deutsch und Englisch geprüft.
- [x] Aktivitätsfilter in `user-filters` mit je 6 von 6 Fällen auf Deutsch
  und Englisch geprüft. Die Tests bedienen den nativen Auslöser und lesen den
  Zeitstempel am geöffneten Popover.
