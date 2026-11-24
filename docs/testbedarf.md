# Offener Testbedarf

## Browser-Tests

Oberflächenprüfungen in DE und EN ausführen. Für jeden Ablauf eine passende
Breite wählen. Weitere Breiten prüfen, wenn sich dort die Bedienung ändert.
Typografie, Abstände und die Wirkung von Icons gehören zur
[visuellen Abnahme](manual-tests/README.md#hum-01).

- **Offen · Profilmenü und Profilkarte:** `identity-overflow` auf DE und EN
  ausführen. Lange Kontodaten sind in beiden Ansichten vollständig lesbar.
  Nach einer Namensverkürzung zeigen beide wieder die kompakte Zeile,
  sobald Name und E-Mail darin Platz haben.
- **Offen · Letzte Aktivität:** `user-filters` auf DE und EN ausführen. Der
  Zeitwert bleibt auf schmalen Bildschirmen vollständig lesbar und öffnet das
  Popover per Tipp oder Tastatur. Der Desktop-Tooltip zeigt dieselbe Überschrift
  und Zeitangabe wie das Popover und verschwindet beim Öffnen. Im gezielten
  DE-Lauf blieb das Popover in `USER-05B` geschlossen.
- **Offen · SMTP-Status:** `maintenance` auf DE und EN ausführen. Das
  Mailtest-Badge zeigt den aktuellen Status im Normalbetrieb und während der
  Wartung direkt als Text.
- **Offen · Editor, einfacher Moduswechsel:** Beim Verfassen einer Mitteilung
  einen Satz fett formatieren, den exakten Markdown-Text prüfen und ein Wort
  ändern. Der Rückwechsel erhält Wortlaut und Fettdruck. Rahmen, Textbeginn,
  Bedienelemente und gezogene Höhe bleiben beim Wechsel an ihrer Stelle. Das X
  leert nur die Nachricht und der Zähler steht wieder auf null. Am Desktop und,
  sofern nativ unterstützt, auf Touch die Größenänderung prüfen.
- **Offen · Editor, Ticketantwort auf dem Smartphone:** Eine Antwort mit Liste,
  Umbruch und beschriftetem Ticketlink verfassen. Der Linkdialog zeigt
  lokalisierte Platzhalter. Nach dem Linkdialog und nach einem getippten
  Markdown-Ticketlink lässt sich normal weiterschreiben. Im Vollbild bleiben
  Modusleiste, Hilfe und Lösch-X im sichtbaren Ticketpanel erreichbar.
  Beim Scrollen bleibt der Editor unterhalb der Serviceleiste.
  Das Info-Symbol öffnet die Hilfe
  oben. `Alt + 0` zeigt die Tastaturhilfe am Ende. Verkleinern per Symbol
  und Escape erhält den Entwurf. Die gesendete Antwort im Verlauf prüfen.
- **Offen · Editor, Mitteilung mit komplexer Formatierung:** Einen Entwurf mit
  dreispaltiger Tabelle, verbundenen Zellen, ausgerichtetem Zitat, Link,
  Unterstreichung und eingerücktem Java-Codeblock in beiden Modi bearbeiten.
  Tabellenraster per Maus und Touch bedienen. Werkzeug- und Kontextmenü
  zeigen Strukturaktionen ohne Farb-, Rahmen- oder Größenoptionen. Kopfzellen
  und Zeilentypen bleiben in Vorschau und Verlauf erhalten. Die Feldhilfe
  zeigt in beiden Sprachen „HTML in Markdown“ und lesbare Beispiele und
  erklärt den Moduswechsel, Kurzformen, direkte Links und Tabellenkopfzeilen.
  Den Markdown-Quelltext einer Aufzählung mit unterstrichenem und
  durchgestrichenem Eintrag direkt vergleichen. Die Listenmarker und
  Durchstreichung verwenden Markdown-Syntax, die Unterstreichung `<u>`.
  Eine zentrierte Überschrift verwendet `class="center"`. Beim Rückwechsel
  bleiben ihre Ausrichtung und die Struktur einer Tabelle ohne Kopfzeile erhalten.
  Die Überschriften 1, 5 und 6 über das Absatzmenü und per Rauten anlegen und
  die Ebenen beim Hin- und Rückwechsel prüfen.
  Einen Block per Backticks eingeben und einen vollständigen Block einfügen.
  Sprache, Zeilenumbrüche und Einrückung bleiben erhalten. Im Vollbild füllt
  der Editor auf breiten und schmalen Ansichten das sichtbare Verfassenpanel.
  Die Serviceleiste bleibt sichtbar, die rechte Tabellenkante und die
  Werkzeuge bleiben erreichbar. In beiden Modi hat der Vollbildrahmen
  durchgehende runde Ecken. Die Vollbildaktion zeigt das Verkleinern-Symbol
  aus dem Ticketsystem. Der Ziehgriff ist nur in Normalgröße sichtbar.
  Vorschau direkt
  nach der Markdown-Änderung öffnen, zum Entwurf zurückkehren, erneut prüfen
  und die gesendete Mitteilung beim Empfänger öffnen. Struktur, Text und
  Linkziele stimmen mit dem zuletzt geprüften Entwurf überein.
- **Offen · Postfachabläufe:** `NOTIFY-03` und `NOTIFY-04` auf DE und EN
  nachprüfen. Im DE-Vorlauf blockierte die offene Empfängerliste den Klick des
  gemeinsamen Testhelfers auf das Titelfeld. Der Helfer schließt jetzt die Liste.

## JUnit-Tests

Kein gesonderter offener JUnit-Testbedarf.

Menschliche Sonderprüfungen und Abnahmen stehen im
[manuellen Katalog](manual-tests/README.md#hum-01).
