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
- **Offen · Editor:** Formatierte Ticketantworten auf DE und EN prüfen.
  Werkzeuge und Löschaktion bleiben bei schmaler Breite erreichbar. Der
  Linkdialog zeigt lokalisierte Platzhalter. Das Lösch-X leert nur das
  zugehörige Feld.
  Nach Linkdialog sowie nach getippter Ticket-Kurzform und Markdown-Link mit
  eigener Beschriftung lässt sich normal weiterschreiben. Das Info-Symbol öffnet
  die lokalisierte Formatierungshilfe per Tipp und per Tastatur. Die dokumentierten
  Kurzformen funktionieren im Editor und bleiben in der Vorschau formatiert.
  `Alt + 0` öffnet das Seitenpanel und scrollt zur Tastaturhilfe am Ende.
  Über das Info-Symbol beginnt die Feldhilfe oben. Codeblöcke lassen sich
  durch Eingabe der Backticks und durch Einfügen eines vollständigen Blocks
  erstellen. Sprache, Zeilenumbrüche und Einrückung bleiben
  nach der Vorschau erhalten und der Block ist erneut bearbeitbar.
  Zwischen formatiertem Entwurf und Markdown wechseln und in beiden Modi
  bearbeiten. Der synchronisierte Entwurf bleibt beim Vorschauwechsel erhalten,
  einschließlich Ausrichtung, Unterstreichungen und Tabellen mit verbundenen Zellen.
  Wechsel in Vollbild und zurück per Werkzeug sowie per Escape aus der
  Schreibfläche prüfen. Der Entwurf bleibt erhalten. Linkdialog und Hilfe
  bleiben im Vollbild erreichbar. Das X leert den Text auch im Vollbild.
  Eine dreispaltige Tabelle und die Werkzeuge rechts bleiben im Panel ganz sichtbar.
  Der Editor deckt den Formularinhalt bis zum rechten Kartenrand ab.
  Die gemeinsame Fußleiste bleibt beim Moduswechsel bedienbar. Der Ziehgriff
  ändert in beiden Modi die Höhe und erhält den Entwurf am Desktop sowie auf
  einem Touchgerät mit unterstützter nativer Größenänderung.
- **Offen · Postfachabläufe:** `NOTIFY-03` und `NOTIFY-04` auf DE und EN
  nachprüfen. Im DE-Vorlauf blockierte die offene Empfängerliste den Klick des
  gemeinsamen Testhelfers auf das Titelfeld. Der Helfer schließt jetzt die Liste.

## JUnit-Tests

Kein gesonderter offener JUnit-Testbedarf.

Menschliche Sonderprüfungen und Abnahmen stehen im
[manuellen Katalog](manual-tests/README.md#hum-01).
