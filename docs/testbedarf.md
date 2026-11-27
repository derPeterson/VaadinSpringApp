# Offener Testbedarf

## Browser-Tests

- **Entwurfsanhang bei raschem Neuladen** · In `EDITOR-10` prüfen, dass ein
  zweiter Seitenreload vor Abschluss der Wiederherstellung denselben Anhang
  erreicht. **Offen** · Nachweis in DE und EN. Der JavaScript-Test sichert
  bereits die Kennung über zwei unmittelbar aufeinanderfolgende Ladevorgänge.
- **Gemeinsames Entwurfsbudget** · Mit Faktor 1 zwei Entwürfe mit je einer
  rund 20 MB großen Datei bei insgesamt 50 MB Budget befüllen. Weitere
  Uploads bis zur Bytegrenze und nach Löschen oder Freigabe tab- und
  browserübergreifend prüfen. **Offen** · JUnit sichert die Byte- und
  Anhangsgrenzen. Browser-Nachtest des bestehenden Freigabefalls in DE und EN.
- **Stabile Schreibfläche im Vollbild** · Beim Aufklappen und nach weiteren
  Uploads dieselbe Schreibflächenhöhe erwarten. Die Anhangsliste muss dann
  durch Scrollen erreichbar bleiben. **Offen** · Nachtest von `EDITOR-14` in
  DE und EN sowie Ticket- und Anfrageabläufe bei der Erkundung.
- **Mehrfachauswahl der Upload-Bereinigung** · Einzel- und Mehrfachauswahl
  verifizieren. Ein Klick in den Dialog schließt die Auswahlliste und
  erhält Dialog und Auswahl. Der Verlauf zeigt einen Namen mit Kontodetails
  oder eine Liste für mehrere beziehungsweise alle Benutzer. **Offen** ·
  Nachweis im Browser in DE und EN.
- **Dateiansicht mit Info und Download** · Beim Öffnen von Bild oder Datei
  den Anhang und seine Metadaten erreichen. Der Download erfolgt über die
  eigene Aktion. **Offen** · Nachtest mit der Versandvorschau in DE und EN
  und Gegencheck der Ticketansichten.
- **Bildgröße im Editor** · Eine Vorgabe über die Prozentzahl aktivieren
  und eine eigene Größe in Markdown und in der Versandvorschau erhalten.
  **Offen** · Erweiterter Browserfall in DE und EN.
- **Vollständigen Entwurf nach F5 fortsetzen** · Titel, Text, Empfänger
  und Uploads in Benachrichtigungen sowie Text und Antwortmodus je Ticket
  wiederherstellen. Die Versandvorschau erfordert eine erneute Prüfung.
  **Offen** · Erweiterter Browserfall `EDITOR-01` und gezielte Ticketprüfung.

Menschliche Sonderprüfungen und Abnahmen stehen im
[manuellen Katalog](manual-tests/README.md#hum-01).

## JUnit-Tests

Derzeit sind keine JUnit-Ergänzungen offen.
