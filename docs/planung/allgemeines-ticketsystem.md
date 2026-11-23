# Allgemeines Ticketsystem

Die Umsetzung beginnt auf Basis von `0.3.1-SNAPSHOT` im Branch
`feature/allgemeines-ticketsystem`. Das bestehende Ticketsystem für die
2FA-Wiederherstellung bleibt erhalten.

Abgeschlossene Arbeitspakete reviewen, passend prüfen und mit einer
aussagekräftigen deutschen Nachricht committen.

## Cosmos-Editor gemeinsam abnehmen

Bedienung und Gestaltung des Editors in Mitteilungen,
Wiederherstellungsanfragen und Ticketantworten gemeinsam sichten. Besonders
die Werkzeugleiste und den Linkdialog im Smartphone-Layout prüfen.
Der [Funktionsumfang](../anwendung.md#formatierte-mitteilungen-und-tickettexte)
steht in der Anwendungsdokumentation.

## Tooltip-Vorschläge gemeinsam sichten

Die aktualisierte Bestandsaufnahme bewertet 49 Stellen nach Ansicht und
enthält für drei Empfehlungen echte Smartphone-Screenshots mit Vorschau:

- **7. Profilmenü:** Lange Namen und E-Mail-Adressen im geöffneten Menü
  umbrechen lassen, damit die angemeldete Identität vollständig lesbar ist.
- **35. Benutzerkonten:** Den relativen Aktivitätswert antippbar machen, damit
  sich Datum und Uhrzeit mit dem Aktivitätsfilter abgleichen lassen.
- **40. Mailtest:** Den aktuellen SMTP-Status beim Antippen des Badges als
  Klartext anzeigen, damit er unabhängig von Farbe und Hover lesbar ist.

Die Empfehlungen gemeinsam anhand der Screenshots sichten. Freigegebene
Änderungen mit Vorher-Nachher-Bildern prüfen.
