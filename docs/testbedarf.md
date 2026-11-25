# Offener Testbedarf

## Browser-Tests

### Nachtest nach der Editorerkundung

Der Nachtest gilt für den Stand ab `13b945ac`. Ausgangspunkt ist der
[letzte Lauf der Vormittagserkundung](planung/editor-anhang-browser-erkundung.md#fortsetzung-am-vormittag).
Die gezielten Fälle für Tab-Sprache und Einfügeposition waren anschließend
grün. Ihre Wiederholung auf dem Stand mit dezimalen Uploadlimits ist offen.
Beim nächsten beauftragten Lauf die vorhandene Suite `editor-regression` in
DE und EN auf demselben Image verwenden. Die Konfigurations- und Profilbildfälle
gezielt ergänzen oder über vorhandene Fälle prüfen.

- **Upload-Konfiguration und Feldhilfen (offen).** „Uploads“ mit Upload-Icon
  öffnen. Nachrichten- und Profilbilder auf 1 oder 100 MB einstellen und
  speichern. 0 und 101 MB bei Bildgrößen ablehnen. Bei leeren Feldern den in der
  Feldhilfe ausgewiesenen Standardwert übernehmen. Bei der Anhangsanzahl 0
  speichern und mehr als die voreingestellten drei Dateien anhängen. Die
  Dateigrößenlimits gelten dabei weiterhin. Feldhilfen und Meldungen in DE und
  EN mit der sichtbaren Einheit MB prüfen.
- **Bild-Uploads über 20 MB (offen).** Ein gültiges JPEG über 20 MB in einem
  Nachrichtenentwurf und im Profilbilddialog hochladen. Jeweils bei 100 MB
  annehmen und bei 5 MB ablehnen. Die beiden Bildlimits getrennt verstellen
  und nach der Änderung den nächsten Upload prüfen. Das Profilbild speichern
  und den Anhang in der Nachrichtenvorschau öffnen.
- **Dezimale Dateigrenze und Anhangsliste (offen).** `EDITOR-08` mit PDF, ZIP
  und TXT am Standardlimit von 5 MB wiederholen. Unter „Uploads“ ein
  abweichendes Dateilimit setzen. Genau das gewählte Limit annehmen, ein
  Byte darüber ablehnen. Beim Limit über 20 MB muss das Entwurfsbudget mit
  dem Dateilimit steigen. Nach Löschen wieder hochladen und die Größenangaben
  in B, kB und MB in der Liste prüfen.
  Die Ablagefläche per Tastatur und Drag-and-drop bedienen. Bei abweichender
  Bildgrenze müssen die beiden Dateigruppen mit ihren eigenen Limits erscheinen.
- **Sprache je Browser-Tab (Wiederholung offen).** In `EDITOR-07` die
  Kontosprache in einem Tab ändern. Vorschau, neu eingeblendete Meldungen,
  Anhangszähler und `lang` im bereits offenen Entwurf müssen weiter zur
  Sprache dieses Tabs passen. Ein neuer Tab übernimmt die Kontosprache.
- **Ansichtswechsel bei laufendem Bild-Upload (Wiederholung offen).**
  `EDITOR-06` für Formatiert → Markdown und Markdown → Formatiert
  wiederholen. Während des Transfers in einem anderen Absatz weiterschreiben.
  Das Bild erscheint genau einmal am ursprünglichen Ort und der Schreibcursor
  bleibt beim neuen Text. Mehrfach umschalten und zwei wartende Bilder am
  selben Ort auf die Reihenfolge prüfen.
- **Editor und Anhänge im Zusammenspiel (Wiederholung offen).** Während der
  Browserbedienung Desktop und schmales Fenster sowie Mitteilung und Ticket
  kombinieren. Listenstart, Codeblöcke mit Sprache, Codekopie, Rückgängig und
  Wiederholen vor und nach dem Wechsel prüfen. Ein Bild einfügen und seine
  Beschreibung ändern. In Normalansicht und Vollbild Feldhilfe, Schreibfokus,
  Fußleiste und Anhangsaktionen prüfen. Anschließend Vorschau und gespeicherten
  Beitrag prüfen, einschließlich Download und Abrufrechten.
- **Codeblock über die Werkzeugleiste (offen).** Rechts neben dem Zitat
  einen leeren Block einfügen und Code hineinkopieren. Markierten Text
  direkt umwandeln. Beide Wege auf Einrückung, Sprache in Markdown,
  Syntaxfarben in der Vorschau und Rückgängig prüfen. Beim ersten Laden
  die Java-Methode `restoreDateFilter` verwenden. Auch während laufender
  Erkennung den Block bearbeiten oder zu Markdown und zurück wechseln.
  Ein verspätetes Ergebnis darf den Block dann nicht ändern. Eine manuell
  gesetzte Sprache bleibt erhalten.
- **Markdown-Werkzeuge und maximierte Anhänge (offen).** Zeichenformate
  per Button mit und ohne Auswahl anwenden und als einzelnen Schritt
  rückgängig machen. Eine Markdown-Tabelle mit leeren Zellen einfügen,
  Zeilen und Spalten bearbeiten und nach „Formatiert“ wechseln. In der
  Benachrichtigung auf schmaler Breite maximieren, die Anhänge aufklappen,
  ein Bild einfügen und normal weiterarbeiten. Die drei ersten Listeneinträge
  bleiben vollständig sichtbar. Ein vierter Anhang ist durch Scrollen
  erreichbar. Escape schließt zuerst das Anhangsmenü und bei erneutem
  Drücken den maximierten Editor. Ein Hochformatbild aus einem frischen
  Entwurf passt vollständig in die Lightbox. Aus eingefügtem, eingerücktem
  Java-Text einen Codeblock erstellen und in Markdown die Sprachkennung
  und Einrückung im Backtick-Block prüfen. Gezielte Browserfälle können aus
  der [Erkundung](planung/editor-anhang-browser-erkundung.md#erkundung-nach-den-folgearbeiten)
  abgeleitet werden.

Bei der ergänzenden Erkundung auch eigene Kombinationen ausprobieren.
Beginn und Ende mit Zeitzone sowie Anzahl der ausprobierten Abläufe,
gefundenen Fehler und bestätigten Korrekturen festhalten.

Menschliche Sonderprüfungen und Abnahmen stehen im
[manuellen Katalog](manual-tests/README.md#hum-01).
