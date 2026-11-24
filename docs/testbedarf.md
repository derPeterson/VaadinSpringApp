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
- **Offen · Postfachabläufe:** `NOTIFY-03` und `NOTIFY-04` auf DE und EN
  nachprüfen. Im DE-Vorlauf blockierte die offene Empfängerliste den Klick des
  gemeinsamen Testhelfers auf das Titelfeld. Der Helfer schließt jetzt die Liste.

### Cosmos-Editor

Drei dauerhafte Playwright-Abläufe am selben aktuellen Anwendungsimage in DE
und EN prüfen. Vorhandene Abläufe und Page Objects für Mitteilungen, Postfach
und Tickets erweitern, soweit sie dieselbe Aufgabe bereits abbilden.
Die Fälle vergleichen Inhalt, Zustand und Erreichbarkeit der Aktionen.

1. **Offen · Mitteilung am Desktop verfassen und senden.** Über die
   Werkzeugleiste eine fette, zentrierte Überschrift und einen Link anlegen.
   Eine Tabelle im Raster einfügen und im Tabellenmenü die Kopfzeile setzen.
   Selektives Entformatieren und Rückgängig/Wiederholen an einer Textstelle
   prüfen. Einen eingerückten Codeblock über Backticks hinzufügen und die
   Vorschau prüfen.
   Über „Zurück“ in Markdown wechseln. Für die Überschrift den HTML-Quelltext
   mit `class="center"` und für die einfache Tabelle ihre Markdown-Syntax
   prüfen. Dort einen Text ändern und nach dem Rückwechsel Ausrichtung,
   Zellinhalte, Linkziel und Code prüfen. Die Änderung erfordert eine neue
   Vorschau. Die gesendete Mitteilung beim Empfänger öffnen und Text,
   Tabellenstruktur, Linkziel und Code mit der letzten Vorschau vergleichen.
2. **Offen · Ticketantwort auf dem Smartphone.** Eine eigene
   Wiederherstellungsanfrage im Portal öffnen. Eine Antwort mit Liste,
   Zeilenumbruch und beschriftetem Ticketlink verfassen und eine kleine Tabelle
   per Touch im Raster einfügen. Den Linkdialog mit lokalisierten Platzhaltern
   und die Feldhilfe bedienen. Im Vollbild zwischen „Formatiert“ und
   „Markdown“ wechseln, den Entwurf bearbeiten und verkleinern. Modusleiste,
   Feldhilfe und Verkleinern bleiben erreichbar.
   Der Entwurf und das Linkziel bleiben beim Rückwechsel erhalten. Die
   gesendete Antwort im richtigen Nachrichtenverlauf prüfen.
3. **Offen · Ziehhöhe, Vollbild und Lösch-X im Verfassenpanel.** Mit einem
   gefüllten Entwurf und breiter Tabelle die Schreibfläche per Ziehgriff
   vergrößern. Zwischen den Ansichten wechseln und in beiden Modi jeweils
   maximieren und wieder verkleinern. Die gewählte Normalhöhe bleibt beim
   Moduswechsel und nach dem Verkleinern erhalten. Im Vollbild füllt der
   Editor den sichtbaren Panelbereich bis an dessen Seitenkanten und bleibt
   auch beim Scrollen unter der Serviceleiste. Die Tabelle und alle Aktionen
   bleiben erreichbar. In Normalgröße ist der Ziehgriff verfügbar und hält
   die Mindesthöhe beim Verkleinern ein. Das Lösch-X sitzt in allen vier
   Zuständen oben rechts in der Schreibfläche, mit derselben relativen
   Position. Bei leerem Text ist es ausgeblendet. Das X in beiden
   Schreibansichten betätigen und prüfen, dass Nachricht und Zähler geleert
   werden, während Titel und Empfänger erhalten bleiben. Die Vollbildaktion
   per Symbol und Escape prüfen. `Alt + 0` öffnet die Tastaturhilfe unten,
   das Info-Symbol öffnet die Feldhilfe oben. Dieser Fall ist der
   [Nachtest für den Vollbildfehler](../BUGS.md).

## JUnit-Tests

Für den Cosmos-Editor die vorhandenen `RichTextMarkdownTest`,
`RichTextContentTest` und bei Formularverhalten die passenden UI-Tests
erweitern. Für jede unterstützte Formatierung den erwarteten Markdown- oder
HTML-Quelltext und den erhaltenen Inhalt nach dem Rückwechsel prüfen.
Vorhandene Fälle für Überschriften 1 bis 6, einfache Zeichenformate,
Absätze, Umbrüche, Ausrichtung, Links, Codeblöcke und eine gemischte
Mitteilung gegen die folgenden Lücken abgleichen.

- **Offen · Absätze, Zeichen und Formatgrenzen.** Klartext mit sichtbaren
  Markdown-Sonderzeichen, mehrzeiligen Eingaben und Windows-Zeilenenden
  prüfen. Harte Umbrüche, normale Absatztrennung und bewusst freie Zeilen
  bleiben unterscheidbar. Fett, Kursiv, Durchstreichen, Unterstreichen und
  Monospace einzeln und verschachtelt vergleichen. Eng aneinanderliegende
  Formatierungen und eine gezielt entformatierte Passage behalten ihre
  Grenzen. Eine in einen Absatz zurückverwandelte Überschrift erscheint
  im Markdown als Absatz.
- **Offen · Listen, Zitate und Ausrichtung.** Gemischte und verschachtelte
  Nummerierungen und Aufzählungen, mehrzeilige Einträge und Zitate mit
  formatiertem Inhalt abbilden. Die Ordnung und die Verschachtelung bleiben
  erhalten. Ausgerichtete Absätze, Überschriften und unterstützte
  Verschachtelungen mit links, mittig und rechts vergleichen. Der
  Markdown-Quelltext bewahrt die Ausrichtung als kurze HTML-Klasse.
- **Offen · Tabellenstruktur.** Eine einfache Tabelle mit Kopfzeile und
  maskiertem `|` in einer Zelle als Markdown prüfen. Für Tabellen ohne
  Kopfzeile sowie mit verbundenen Zellen, Kopfspalte oder Fußzeile den
  erforderlichen HTML-Quelltext und die erhaltene Struktur nachweisen.
  Zeilenfolge, Spaltenfolge, Zellrollen und Zellinhalte über den
  Rückwechsel vergleichen, auch nach einem Strukturwechsel wie dem
  Auflösen einer Zellverbindung.
- **Offen · Links und Code.** Eigene Linkbeschriftungen und Titel,
  Ticketverweise, Webadressen und Text direkt nach dem Link getrennt
  vergleichen. Die entfernte Kurzform `[#10001]` bleibt Klartext.
  Bei Codeblöcken Sprachangaben, unterstützte Aliasnamen, unbekannte
  Sprachangaben, Einrückung, Leerzeilen und literale Markdown-Zeichen
  weiter absichern. Codeblock und Monospace im Fließtext behalten ihre
  jeweilige Struktur.
- **Offen · Kombinierter Entwurf mit gezielter Änderung.** Ein ausgerichtetes
  Zitat mit Web- und Ticketlink in einer Tabellenzelle, daneben verbundene
  Zellen, einen eingerückten Codeblock und eine verschachtelte Liste in
  einem Entwurf prüfen. Nach jeder gezielten Änderung, etwa am Listentext,
  an einem Linkziel oder an der Ausrichtung, den erwarteten Quelltext
  und die Struktur nach dem Rückwechsel vergleichen. Die übrigen Stellen
  behalten Inhalt, Formatierung und Position in der Dokumentstruktur.
- **Offen · Längen, ungültiger Entwurf und Vorschaufreigabe.** Die Grenzen
  des sichtbaren Texts in Mitteilungen und Tickets jeweils direkt an
  der Grenze und darüber im formatierten Modus und in Markdown prüfen.
  Zu großer Markdown-Quelltext darf den letzten gültigen Entwurf nicht
  überschreiben. Beim Wechsel zwischen zwei Tickets bleiben die jeweiligen
  Entwürfe auch bei gleichem gerendertem Text getrennt. Ein unveränderter
  Inhalt behält seine Vorschaufreigabe auch bei anders serialisiertem
  Tabellen-HTML. Änderungen an Text, Formatierung, Tabellenstruktur oder
  Linkziel erfordern eine neue Vorschau.

Menschliche Sonderprüfungen und Abnahmen stehen im
[manuellen Katalog](manual-tests/README.md#hum-01).
