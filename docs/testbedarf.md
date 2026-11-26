# Offener Testbedarf

## Browser-Tests

- **Upload-Konfiguration und Entwürfe.** Bestehende Editor-Suite erneut ausführen.
  Die Feldhilfen nennen einheitliche MB-Regeln und 1 bis 10 offene Entwürfe
  (EDITOR-13). Die Zwischenablage-Fälle geben ihre Entwurfsplätze anschließend
  wieder frei (EDITOR-06). Gleichnamige Bilder und Dateien erhalten ab dem
  zweiten Upload Zusätze ab `(1)` (EDITOR-04, EDITOR-05 und EDITOR-09).
  Zu große Dateien melden sich bei Auswahl und Drag-and-drop mit „Fehlgeschlagen“
  und ihrem Dateilimit. Übertragungsfehler bleiben an der Upload-Zeile (EDITOR-08).
  Dieselbe Prüfung erfasst die leere Warteschlange vor und nach einem Upload
  sowie die Fehlermeldung bei vollem Entwurf für Strg+V in beiden Ansichten
  und Drag-and-drop im formatierten Editor.
  Serverseitig abgelehnte Bilder melden entsprechend ihr Bildlimit (EDITOR-09,
  EDITOR-12).
  Wartet auf den nächsten freigegebenen Browserlauf.

Menschliche Sonderprüfungen und Abnahmen stehen im
[manuellen Katalog](manual-tests/README.md#hum-01).

## JUnit-Tests

Derzeit sind keine JUnit-Ergänzungen offen.
