# Allgemeines Ticketsystem

Die Umsetzung beginnt auf Basis von `0.3.1-SNAPSHOT` im Branch
`feature/allgemeines-ticketsystem`. Das bestehende Ticketsystem für die
2FA-Wiederherstellung bleibt erhalten.

Abgeschlossene Arbeitspakete reviewen, passend prüfen und mit einer
aussagekräftigen deutschen Nachricht committen.

## Stand des Nachtauftrags

- [x] **Release 0.3.0** lokal getaggt. JUnit, Browser-Vollrunde
  in DE und EN sowie Sonar abgeschlossen. `main` steht auf `0.3.1-SNAPSHOT`.
  Ergebnisse im [Prüfstand](../status.md).
- [x] Den **Cosmos-Hintergrund** untersucht. Die Animationen liefen in frischen
  Chrome- und Edge-Profilen. Die offene Diagnose für das persönliche Profil
  steht in [BUGS.md](../../BUGS.md).
- [x] Im **Backend für allgemeine Tickets** mehrere offene Tickets pro Konto
  sowie Anlegen, Lesen, Antworten und Schließen mit Eigentümer- und Adminrechten
  umgesetzt. Gezielte JUnit-Tests bestanden. Die spätere Oberfläche steht im
  [TODO](../../TODO.md#künftige-anwendungsfunktionen).
- [x] Den **Cosmos-Editor** für Mitteilungen, Wiederherstellungsanfragen und
  Ticketantworten eingebunden. Gezielte JUnit-Tests sowie Browserprüfungen in
  DE und EN bestanden. Details stehen beim
  [Funktionsumfang](../anwendung.md#formatierte-mitteilungen-und-tickettexte).
- [x] Die **Agenten-Anleitungen** in `AGENTS.md` und sechs Projekt-Skills mit
  Zwischenüberschriften gegliedert. Betroffen waren `aenderungen-pruefen`,
  `branch-lokal-mergen` samt `references/nachpruefung.md`, `grosse-testrunde`,
  `release-erstellen`, `sonar-bereinigen` und `umsetzung-starten`.
  Commit `95593544` enthält die Gliederung.
- [x] In der **Tooltip-Bestandsaufnahme** 49 Stellen bewertet und für drei
  Empfehlungen Smartphone-Screenshots mit Entwürfen erstellt.

## Gemeinsame Sichtung und Folgearbeiten

- [ ] Bedienung und Gestaltung des **Cosmos-Editors** gemeinsam abnehmen,
  insbesondere Werkzeugleiste und Linkdialog auf dem Smartphone.
- [ ] Mehrere offene **allgemeine Tickets** und die zugehörigen Zugriffsrechte
  gemeinsam durchgehen.
- [x] Bei **Punkt 7** wechseln die Kontodaten in Profilmenü und Seitennavigation
  bei Überlauf in die zentrierte Ansicht. Auf Desktop, Tablet und Smartphone
  abgenommen.
  Automatisierte Nachprüfung siehe [Testbedarf](../testbedarf.md).
- [x] In **„Was ist neu?“** steht das Administrationsbadge mit dem Abstand der
  Highlights in einer eigenen Zeile unter dem Eintrag.
- [x] Bei **Punkt 35** öffnet der relative Aktivitätswert ein Popover mit
  Datum und Uhrzeit. Der Desktop-Tooltip zeigt denselben Text und pausiert bei
  geöffnetem Popover.
- [x] Das Aktivitäts-Popover ist auf Desktop und Smartphone abgenommen.
  Automatisierte Nachprüfung siehe [Testbedarf](../testbedarf.md).
- [x] Bei **Punkt 40** zeigen das SMTP-Badge im Mailtest und die Karte im
  Dashboard den gleichen Status direkt an. Die bisherigen Statusfarben bleiben.
- [ ] Die SMTP-Anzeige in Mailtest und Dashboard gemeinsam sichten.

Die Empfehlungen gemeinsam anhand der Screenshots sichten. Freigegebene
Änderungen mit Vorher-Nachher-Bildern prüfen.
