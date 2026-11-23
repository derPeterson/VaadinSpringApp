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
  und Zeitangabe wie das Popover und verschwindet beim Öffnen.

## JUnit-Tests

Kein gesonderter offener JUnit-Testbedarf.

Menschliche Sonderprüfungen und Abnahmen stehen im
[manuellen Katalog](manual-tests/README.md#hum-01).
