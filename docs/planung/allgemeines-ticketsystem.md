# Allgemeines Ticketsystem

Die Umsetzung beginnt auf Basis von `0.3.1-SNAPSHOT` im Branch
`feature/allgemeines-ticketsystem`. Das bestehende Ticketsystem für die
2FA-Wiederherstellung bleibt erhalten.

Abgeschlossene Arbeitspakete reviewen, passend prüfen und mit einer
aussagekräftigen deutschen Nachricht committen.

## Formatierte Mitteilungen und Tickettexte

- Das kostenlose [HugeRTE for Flow](https://vaadin.com/directory/component/hugerte-for-flow)
  auf Kompatibilität mit Vaadin 25.3.5 prüfen. Bei nachgewiesener
  Inkompatibilität die freie Tiptap-Integration als Ausweichlösung prüfen.
- Den Editor als gemeinsamen Baustein in bestehende Admin-Mitteilungen,
  Anfragetexte und Ticketantworten integrieren. Die Formatierung soll direkt im
  Text sichtbar sein. Eingabefläche, Werkzeugleiste sowie Link- und Tabellenmenüs
  mit vorhandenen Cosmos-Farben, Typografie, Abständen und Fokusstilen gestalten.
  Die Werkzeugleiste bietet Absatz und
  Überschriften, Fett, Kursiv, Unterstreichen, Durchstreichen, Aufzählungen und
  nummerierte Listen, Ausrichtung links, mittig und rechts, Links, einfache
  Tabellen, Rückgängig, Wiederholen und Formatierung entfernen. Tabellen sollen
  sich einfügen und in Zeilen und Spalten bearbeiten lassen.
- Einen Verweis auf ein bestehendes Ticket über seine Vorgangsnummer einfügen
  können. Anzeige und Öffnen halten die bestehenden Rechte ein. HTML und
  Linkziele serverseitig auf die erlaubten Elemente, Formatierungen und
  Protokolle begrenzen. Die Bedienung auf schmalen Bildschirmen prüfen.
- Zur Abnahme kurz auflisten, welche Funktionen enthalten sind, wo Grenzen
  liegen und welche Extras später möglich sind, etwa Zitate, Codeblöcke oder
  Anhänge.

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
