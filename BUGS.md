# Offene Fehler

- **Ansichtswechsel während eines Bild-Uploads verliert den Einfügeort.**
  In einem von drei Absätzen ein Zwischenablagebild einfügen, dessen
  Übertragung noch läuft. Zwischen „Formatiert“ und „Markdown“ wechseln
  und im letzten Absatz weiterschreiben. Das Bild erscheint genau einmal,
  aber am neuen Cursor im letzten Absatz. Es soll am ursprünglichen Ort
  eingefügt werden, während der Schreibcursor im letzten Absatz bleibt.
  Beide Wechselrichtungen sind im Browser reproduziert.
- **Sprachwechsel in einem Tab kann die Vorschau in einem anderen Tab mischen.**
  Zwei Tabs in derselben angemeldeten Sitzung öffnen. Im zweiten Tab
  auf Deutsch eine Mitteilung mit Anhang vorbereiten. Im ersten Tab
  Englisch wählen und im zweiten die Vorschau öffnen. Dort bleiben
  Seitenüberschrift und `lang` deutsch, der neue Anhangszähler erscheint
  als „Attachments · 1“. Die Vorschau soll zur Sprache ihrer Seite passen.

Die bewussten Grenzen der Google-Ersteinrichtung stehen in der
[Sicherheitsdokumentation](docs/externe-anmeldung.md#google-bestätigung-und-geschützte-ersteinrichtung).
Prüfergebnisse stehen im [aktuellen Prüfstand](docs/status.md);
offene automatisierte Ergänzungen im [Testbedarf](docs/testbedarf.md).
