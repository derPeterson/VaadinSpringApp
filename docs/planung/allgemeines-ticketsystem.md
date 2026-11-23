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

## Tooltips für die gemeinsame Sichtung vorbereiten

Eine neue Bestandsaufnahme nach Ansicht erstellen. Je relevante Stelle auf
einem Smartphone-Screenshot zeigen, welche Information fehlt oder schwer
erreichbar ist. Pro Fund den konkreten Mehrwert für die Bedienung begründen,
auf Touch und bei Bedarf auch am Desktop. Festhalten, welche Entscheidung
oder Aktion der Hinweis erleichtert und ob ein vorhandener Hinweis dafür
bereits ausreicht. Die Empfehlung an bekannten Mustern wie Footer-Hinweisen,
Benachrichtigungen und ergänzenden Desktop-Tooltips ausrichten. Die Vorschläge
gemeinsam sichten. Vorher-Nachher-Bilder folgen bei freigegebenen Änderungen.

## Agenten-Anleitungen lesbarer gliedern

`AGENTS.md` und die Projekt-Skills unter `.agents/skills/` eigenständig
durchgehen. Lange Abschnitte mit passenden Zwischenüberschriften, Listen und
klaren Bedingungen gliedern. Im Review je Datei prüfen, dass die fachlichen
Regeln, Freigaben und Prüfpflichten erhalten bleiben. Umfang sind die
Agenten-Anleitungen und ihre skillinternen Referenzen.
