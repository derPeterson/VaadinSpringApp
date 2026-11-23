# Nachtauftrag für Release 0.3.0 und allgemeines Ticketsystem

Der Auftrag beginnt nach dem Startsignal. Zuerst wird die Dashboard-Verfeinerung
lokal integriert und als `0.3.0` freigegeben. Danach beginnt die Umsetzung
„Allgemeines Ticketsystem“ auf Basis von `0.3.1-SNAPSHOT`.

Nach jedem abgeschlossenen, prüfbaren Arbeitspaket den Diff reviewen und
eigene Änderungen mit einer aussagekräftigen deutschen Nachricht committen.
Die nötigen Zwischencommits sind Teil des Nachtauftrags. Vor jedem Commit
den aktuellen Arbeitsstand prüfen und fremde Änderungen erhalten.

## 1. Dashboard-Verfeinerung integrieren und prüfen

- Auf `feature/dashboard-verfeinerung` den aktuellen Stand und die offene
  Cosmos-Fehlernotiz prüfen. Eigene vorbereitende Änderungen nach Review
  separat auf Deutsch committen. Den Branch lokal nach `main` mergen. Dort
  Build, JUnit und isolierten Anwendungsstart nach dem Merge prüfen.
- Auf `main` die drei offenen Browserfälle aus dem
  [Testbedarf](../testbedarf.md#browser-tests) abarbeiten. Die Rollenfilterung
  von „Was ist neu?“ einschließlich Archiv und Download, die mobile
  Wiederherstellungsanfrage und den Mailqueue-Bereinigungsverlauf gezielt auf
  DE und EN prüfen. Vorhandene Tests ergänzen, soweit Abdeckung fehlt. Fehler
  beheben und betroffene Fälle wiederholen. Bestandene Punkte aus dem Testbedarf
  entfernen. Den mobilen Fehler aus der Fehlerliste erst nach bestandenem
  Nachtest streichen.
- Die [Dashboard-Planung](dashboard-verfeinerung.md) und ihre Verweise nach
  erfolgreichem Abschluss bereinigen. Die Cosmos-Diagnose bleibt für Abschnitt 3
  auf der [Fehlerliste](../../BUGS.md).

## 2. Release 0.3.0 auf main erstellen

1. Die fünf Projekt-POMs gemeinsam auf `0.3.0-SNAPSHOT` stellen und separat
   committen. Vor `prepare` die DE-/EN-Notizen, gegebenenfalls Highlight-Icons,
   Rollenkennzeichnungen und Hinweise zum Betrieb prüfen. `0.3.0` vorbereiten,
   den Kandidaten-Diff reviewen und committen.
2. Sonar auf dem Kandidaten ausführen. Berechtigte Findings beheben, gezielt
   nachtesten und am finalen Kandidaten ein grünes Quality Gate nachweisen.
3. Den Kandidaten vollständig prüfen. Dazu gehören JUnit, Frontend- und
   Offline-Prüfungen, Coverage und vollständige Browserläufe auf DE und EN.
   Beide Sprachläufe verwenden dasselbe Image mit isolierten Testdaten.
   Vor jedem Browserlauf den Ablageort aus `browser-tests/local.properties`
   lesen und `runs.directory` unverändert verwenden. Zusätzlich prüfen, dass
   `0.3.0` im Kandidaten unter „Was ist neu?“ erscheint. Falls eine Korrektur
   den Kandidaten ändert, müssen Sonar und Release-Prüfungen zum neuen Stand
   passen. Geeignete unveränderte Nachweise weiterverwenden.
4. Nach erfolgreicher [Release-Qualifikation](../releases.md#qa-freigabe)
   das geprüfte JAR verifizieren, lokal archivieren und `v0.3.0` setzen.
   Danach `main` separat auf `0.3.1-SNAPSHOT` weiterstellen und den tatsächlichen
   Prüfstand dokumentieren. Der Release und der Merge bleiben lokal.

## 3. Neue Umsetzung „Allgemeines Ticketsystem“

Vom neuen Snapshot einen Feature-Branch im bestehenden Hauptcheckout anlegen.

### Cosmos-Hintergrund diagnostizieren

- Die fehlenden Sternschnuppen und wandernden Lichtpunkte am Anmeldebildschirm
  in Chrome und Edge auf dem Rechner untersuchen. Browser-Einstellung für
  reduzierte Bewegung, laufende Animationen und sichtbare Bereiche prüfen.
  Die Untersuchung am Rechner gehört zum Auftrag.
- Wenn der Zugriff scheitert, wenige gezielte neue Versuche mit den verfügbaren
  Browsern unternehmen. Scheitert der Zugriff weiterhin oder bleibt die Ursache
  unklar, die Szene in einer isolierten Testumgebung mit frischem Browserprofil
  prüfen. Mit und ohne reduzierte Bewegung vergleichen, ob die bewegten Elemente
  dort sichtbar werden. Für den isolierten Browserlauf gilt ebenfalls
  `runs.directory`.
- Ergebnis pro Umgebung festhalten. Bleibt die Ursache offen, den Fehlerpunkt
  für die gemeinsame Diagnose erhalten und mit dem nächsten Arbeitspaket
  weiterarbeiten.

### Backend für allgemeine Tickets

- `support_tickets`, `support_replies` und die vorhandene Lesestatus-Struktur
  für den Typ „Allgemeiner Support“ nutzen. Glockenhinweise bleiben im
  bestehenden Benachrichtigungssystem. Mehrere allgemeine Tickets pro
  Benutzer dürfen gleichzeitig offen sein.
- Anlegen, Lesen, Antworten und Schließen mit den passenden Eigentümer- und
  Administrationsrechten umsetzen. Allgemeine Tickets zunächst für angemeldete
  Benutzer vorsehen. 2FA-Wiederherstellung behält ihre fachlichen Regeln und
  Berechtigungen. Backend und aktuelles H2-Schema gemeinsam prüfen, mit
  gezielten Tests für parallele Tickets, Rechte und den Wiederherstellungsablauf.
  Die neue Oberfläche für allgemeine Tickets bleibt eine spätere Aufgabe.

### Formatierte Mitteilungen und Tickettexte

- Das kostenlose [HugeRTE for Flow](https://vaadin.com/directory/component/hugerte-for-flow)
  auf Kompatibilität mit Vaadin 25.3.5 prüfen. Bei nachgewiesener
  Inkompatibilität die freie Tiptap-Integration als Ausweichlösung prüfen.
- Den Editor als gemeinsamen Baustein in bestehende Admin-Mitteilungen,
  Anfragetexte und Ticketantworten integrieren. Die Formatierung soll direkt im
  Text sichtbar sein. Die Werkzeugleiste im Cosmos-Stil bietet Absatz und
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

### Tooltips für die gemeinsame Sichtung vorbereiten

Eine neue Bestandsaufnahme nach Ansicht erstellen. Je relevante Stelle auf
einem Smartphone-Screenshot zeigen, welche Information fehlt oder schwer
erreichbar ist. Eine Empfehlung pro Fund festhalten und vorhandene Muster
wie Footer-Hinweise, Benachrichtigungen und ergänzende Desktop-Tooltips
berücksichtigen. Die Vorschläge gemeinsam sichten. Vorher-Nachher-Bilder
folgen bei freigegebenen Änderungen.

### Agenten-Anleitungen lesbarer gliedern

`AGENTS.md` und die Projekt-Skills unter `.agents/skills/` eigenständig
durchgehen. Lange Abschnitte mit passenden Zwischenüberschriften, Listen und
klaren Bedingungen gliedern. Im Review je Datei prüfen, dass die fachlichen
Regeln, Freigaben und Prüfpflichten erhalten bleiben. Umfang sind die
Agenten-Anleitungen und ihre skillinternen Referenzen.
