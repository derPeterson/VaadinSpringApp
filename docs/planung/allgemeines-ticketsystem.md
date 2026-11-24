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
  Chrome- und Edge-Profilen. Die offene Diagnose für das persönliche Profil
  steht in [BUGS.md](../../BUGS.md).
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

## Offene Abnahmen und Folgearbeiten

- [ ] **Allgemeine Tickets sichten.** Mehrere offene Tickets und die
  Zugriffsrechte für Eigentümer und Administration gemeinsam durchgehen.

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
- [x] Links mit eigener Beschriftung lassen sich mit `[Text](#10001)` oder
  `[Text](https://example.org)` eingeben. Die Feldhilfe erklärt Linkdialog und
  Ticketkurzform `[#10001]`.
- [x] Zitatblöcke über die Werkzeugleiste und `>` mit Leerzeichen ergänzt. Zitate
  bleiben in der Vorschau und im gespeicherten Text formatiert.
- [x] Die Tastaturhilfe steht am Ende der Formatierungshilfe und wird mit
  `Alt + 0` direkt angesprungen. Sie zeigt die Kürzel des Editors für das
  verwendete System. Kurzformen, Werkzeuge und Tastenkürzel verwenden die
  Originalsymbole aus der Werkzeugleiste, wenn die Aktion dort ein Symbol hat.
- [x] Vollbild über die obere Werkzeugleiste ergänzt. Der Entwurf bleibt beim
  Wechsel erhalten. `Esc` beendet den Vollbildmodus in der Schreibfläche.
- [x] Die Feldhilfe in das Cosmos-Seitenpanel verlegt. Die Werkzeugfläche
  behält bei Hover und aktiven Symbolen ihre Hintergrundfarbe. Absatzmenü und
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
- [x] Die blaue Markierung an Linkgrenzen entfernt und die Kurzschreibweise
  `[#10001]` zum Einfügen eines Ticketverweises ergänzt.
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

Status **Für die Umsetzung vorbereitet**. Start nach Freigabe. Die folgenden
Beobachtungen bilden den Ausgangspunkt für die Playwright-Prüfungen.

**Ziel** ist ein gemeinsamer Cosmos-Editor mit einem Entwurf und zwei
bearbeitbaren Ansichten. „Formatiert“ verwendet weiterhin HugeRTE. Beim
Umschalten wechselt nur die Schreibfläche. Kopfzeile, Fußleiste und die
eingestellte Höhe bleiben beim Wechsel im jeweiligen Normal- oder Vollbildmodus
erhalten.

1. **Zeilenumbrüche und Leerzeilen.** Beim Wechsel in die Markdown-TextArea
   erscheinen Absatz-Tags und leere Absätze wie `<p>&nbsp;</p>`. Prüfen, wie sich
   Absatzwechsel, Umbrüche innerhalb eines Absatzes und Leerzeilen verständlich
   darstellen lassen. Erste Konvertierungsfälle sind in JUnit abgedeckt.
   Die Prüfung im Browser steht aus.
2. **Textausrichtung.** Mittig oder rechts ausgerichtete Absätze erscheinen als
   HTML mit Cosmos-Klassen. Prüfen, welche Darstellung in der Markdown-Ansicht
   lesbar ist und wie die Ausrichtung beim Zurückwechseln erhalten bleibt.
3. **Gemeinsame Fußleiste.** Beide Modi zeigen links die Textauswahl „Formatiert“
   und „Markdown“ mit Trennlinie und blauem Aktivzustand. Auch die Markdown-Ansicht
   hat rechts unten einen Ziehgriff. Beim Wechsel springen Höhe und Position
   der Schreibfläche. Das Lösch-X sitzt in den beiden Modi unterschiedlich.
   Im Vollbild fehlt die Fußleiste.
4. **Gemeinsame Kopfzeile.** Auch in Markdown gibt es oben eine Leiste mit
   Feldhilfe sowie Maximieren oder Verkleinern. Weitere Werkzeuge sind dort
   optional. Das Lösch-X sitzt bei vorhandenem Inhalt oben rechts in der
   Schreibfläche. Kopf- und Fußleiste bleiben auch im Vollbild benutzbar.
5. **Hover-Farbe der Schreibfläche.** Aktuell hellt die Fußleiste zusammen
   mit der Schreibfläche auf. Die Hover-Farbe soll nur auf der Schreibfläche
   erscheinen. Kopf- und Fußleiste behalten beim Überfahren ihren Hintergrund.

### Entwicklung mit temporären Playwright-Tests

Die [Playwright-Checkliste für den Editor](editor-markdown-pruefplan.md) enthält
die Reihenfolge, Eingaben und erwarteten Ergebnisse jedes Prüfschritts. Dort den
Fortschritt bis zur Abnahme festhalten. Die Checkliste legt die Kennzeichnung
und Entfernung der temporären Fälle fest und beschreibt die Auswahl weniger
repräsentativer Abläufe für den zentralen Testbedarf.

## Bedingter Folgeauftrag „Bilder im Editor“

Wenn der Markdown-Auftrag am Morgen fertig ist und bis dahin keine neue
Rückmeldung vorliegt, zuerst den Umfang und Aufwand konkretisieren und einen
Umsetzungsplan schreiben. Danach die Bildfunktion als eigenes Arbeitspaket
umsetzen, prüfen und getrennt vom Markdown-Editor committen.

Als Einstieg einen lokalen Upload von PNG und JPEG mit Alternativtext prüfen.
HugeRTE bietet eine Bildaktion, der vorhandene Avatar-Upload liefert ein
Beispiel für serverseitige Dateiprüfung und begrenzte Uploadentwürfe. Bilder
im Editor brauchen eine eigene Zuordnung zum Entwurf und später zur Mitteilung
oder Ticketnachricht. Die Anwendung muss sie nach denselben Zugriffsregeln
ausliefern wie die zugehörige Nachricht. Das Verhalten beim Entfernen eines
Bildes, beim Verwerfen eines Entwurfs und beim Löschen der Nachricht gehört
zum Plan. Bildverweise und Alternativtext müssen beim Wechsel zwischen
„Formatiert“ und „Markdown“ erhalten bleiben. Die Vorschau und die gesendete
Nachricht sollen das Bild auch auf schmalen Bildschirmen lesbar anzeigen.
