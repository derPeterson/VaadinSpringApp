# Offener Testbedarf

## Browser-Tests

Oberflächenprüfungen in DE und EN ausführen. Für jeden Ablauf eine passende
Breite wählen. Weitere Breiten prüfen, wenn sich dort die Bedienung ändert.
Typografie, Abstände und die Wirkung von Icons gehören zur
[visuellen Abnahme](manual-tests/README.md#hum-01).

- **Portalneuigkeiten nach Rolle:** `NEWS-01` um die Sichtbarkeit für normale
  Portalnutzer, Admins und Superadmins erweitern. Aktuelle Ausgabe, Archiv
  und Markdown-Download zeigen auch nach einem Sprachwechsel dieselbe Auswahl.
  Hinweise zum Betrieb bleiben Administrationskonten vorbehalten. Ein direkter
  Download berücksichtigt die aktuelle Berechtigung. Offen bis zur gezielten
  DE-/EN-Browserprüfung.
- **Eigene Wiederherstellungsanfragen:** Im vorhandenen Ablauf der
  Wiederherstellungsanleitung bei schmaler Smartphone-Breite prüfen, dass
  Zurück-Pfeil, „Anfrage schließen“ und „Aktualisieren“ bei einem offenen
  Ticket vollständig sichtbar und ohne horizontales Scrollen bedienbar sind.
  Der Zurück-Pfeil hebt die Auswahl auf, setzt den Fokus in die Liste und
  erhält den Antwortentwurf. Der vorhandene Ablauf ist um 320 px ergänzt
  und kompiliert. Der gezielte DE-/EN-Lauf steht aus.
- **Mailqueue-Bereinigungsverlauf:** Gezielt in DE und EN prüfen, dass nur
  Superadmins die Historie aufklappen und sich der genaue Von-bis-Zeitraum,
  mehrere Ergebnisse und der Treffer-Switch kombinieren lassen. Abbrechen
  erhält die bisherige Auswahl. Auch bei null Treffern bleiben Tabellenkopf
  und Filter bedienbar. Auf schmalem Bildschirm lassen sich der gesamte Zeitraum
  auswählen und der Verlauf mit den aktiven Filtern neu laden. Offen bis zur
  gezielten Browserprüfung.

## JUnit-Tests

Kein gesonderter offener JUnit-Testbedarf.

Menschliche Sonderprüfungen und Abnahmen stehen im
[manuellen Katalog](manual-tests/README.md#hum-01).
