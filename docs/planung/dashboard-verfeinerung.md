# Dashboard-Verfeinerung und offene To-dos

Basis ist der lokale Entwicklungsstand `14acb4a7` auf `main`
(`0.2.4-SNAPSHOT`). Die Planung liegt auf `feature/dashboard-verfeinerung`.
Die Gestaltung und der genaue Umfang stehen zur gemeinsamen Abstimmung.

## Ziel und Ausgangslage des Dashboards

Das Admin-Dashboard soll schneller erkennen lassen, wo Handlungsbedarf
besteht und welche Verwaltungsansicht dorthin führt. Es zeigt bereits
Benutzerkonten und ausstehende E-Mail-Bestätigungen, aktive Tickets und
den Zustand der E-Mail-Queue. Kleine Balkendiagramme zeigen eingegangene
Tickets und, bei entsprechender Berechtigung, eigene gesendete Mitteilungen
für 7, 30 oder 90 Tage. Konfiguration und Mailtest sind als Schnellzugriffe
verfügbar. Die bestehenden Kennzahlen, Rollen und Datenquellen bilden die
Grundlage. Neuregistrierungen bleiben gemäß der bisherigen Entscheidung
außerhalb dieses Umfangs.

## Arbeitspakete für das Dashboard

1. **Bestand sichten und Prioritäten festlegen.**
   - **Kennzahlen bewerten.** Auflisten, welche Kennzahlen das Dashboard
     bereits anzeigt, welche weiteren Kennzahlen mit vorhandenen Daten sinnvoll
     wären und welche dort bewusst weggelassen werden sollten. Die Auswahl
     jeweils kurz begründen.
   - **Ist-Zustand mit realistischen Zahlen festhalten.** Das vorhandene
     Dashboard in einer isolierten Umgebung mit repräsentativen Testdaten füllen.
     Die Darstellung auf Desktop, Tablet und Smartphone sichten und einen
     Screenshot des Dashboard-Inhalts für den Entwurf festhalten.
   - **Drei Stitch-Varianten entwerfen lassen.** Den Screenshot als Vorlage
     verwenden und ausschließlich den Dashboard-Inhalt gestalten lassen.
     Seitennavigation und übriger Rahmen bleiben außen vor. Zu jeder Variante
     Kritik am Ist-Zustand und Verbesserungsvorschläge für Anordnung und
     Hervorhebung einzelner Zeilen oder Kennzahlen einholen.
   Auf dieser Grundlage gemeinsam entscheiden, welche Kennzahlen oben stehen,
   wann eine Auffälligkeit hervorgehoben wird und wo die Schnellzugriffe stehen.
2. **Darstellung und Bedienung verfeinern.** Die abgestimmte Reihenfolge,
   Beschriftung und Anordnung mit den vorhandenen Vaadin- und Cosmos-Bausteinen
   umsetzen. Zeitraumauswahl, Diagrammwerte sowie leere und fehlerhafte
   Zustände berücksichtigen. Die vorhandenen Bereichslinks und fachlichen
   Zugriffskontrollen bleiben maßgeblich.
3. **Gezielt prüfen und gemeinsam abnehmen.** Deutsch und Englisch sowie
   Desktop, Tablet und Smartphone mit Vorher-Nachher-Bildern vergleichen.
   Kennzahlen, Rollen und Zeiträume bei Verhaltensänderungen in den
   vorhandenen JUnit-Tests absichern. Bestehende Browserfälle für wichtige
   Bedienabläufe nutzen und bei Bedarf gezielt erweitern.

## Offene Entscheidung zum Dashboard

Beim ersten gemeinsamen Blick klären, ob vor allem offene Tickets und
auffällige E-Mail-Aufträge schneller erkennbar sein sollen oder ob
Anordnung und Lesbarkeit insgesamt im Vordergrund stehen.

## „Was ist neu?“ abschließen

### Vereinbarter Umfang

„Was ist neu?“ bleibt eine gemeinsame Seite im eingeloggten Portal. Ohne
Administrationsrechte sind dort die allgemeinen Release-Notizen sichtbar.
Admins und Superadmins sehen zusätzlich die Einträge zur Administration.

Die Reihenfolge lautet **Highlights**, **Weitere Verbesserungen** und optional
**Hinweise zum Betrieb**. In gemischten Abschnitten kennzeichnet ein kleines
Badge „Administration“ die betroffenen Einträge. Die Beschriftung kommt aus
dem Textkatalog und die Farbe aus den vorhandenen System-Violett-Tokens.
Titel und Text behalten ihren normalen Stil. Bei den Betriebshinweisen genügt
die Abschnittsüberschrift.

Betriebshinweise beschreiben für Admins relevante Auswirkungen, etwa ein
geändertes Verhalten bei der Bereinigung der E-Mail-Queue. Interne Arbeitspakete
wie die Browser-Testoptimierung gehören in „Technische Änderungen“ und
„Technical changes“ im Changelog. Diese Abschnitte bleiben im Repository.

### Umsetzung

1. **Changelog vorbereiten.** Administrative Highlights und Verbesserungen
   in beiden Sprachen mit `<!-- audience: admin -->` markieren. Die vorhandenen
   Nav-Icon-Angaben beibehalten. Den Abschnitt „Hinweise zum Betrieb“
   beziehungsweise „Operational notes“ für Admins im Release-Format ergänzen.
   Vorhandene Notizen einschließlich Archiv durchsehen. Bei 0.2.3 das Highlight
   zum Admin-Dashboard kennzeichnen und die gemischte Einleitung so formulieren,
   dass sie auch mit den allgemeinen Notizen allein verständlich ist.
2. **Sichtbarkeit serverseitig anwenden.** Die vorhandene Rollenprüfung für
   Admin und Superadmin verwenden. `PortalReleaseNotes` wählt die sichtbaren
   Inhalte pro Rolle und Sprache aus, bevor Einträge an die Portalansicht
   gelangen. Eine Ausgabe ohne sichtbare Notizen für dieses Konto überspringen.
   Die jüngste sichtbare Ausgabe steht oben, die weiteren finden sich im Archiv.
3. **Darstellung und Download anbinden.** Dieselbe Auswahl für aktuelle Ausgabe,
   Archiv und Markdown-Download verwenden. Leere Abschnitte weglassen. In den
   gemischten Abschnitten das vorhandene Badge-Styling in System-Violett nutzen.
   Beim Download die Berechtigung serverseitig berücksichtigen, auch bei einem
   direkten Aufruf. Redaktionelle Markierungen bleiben im Changelog.
4. **Release-Ablauf ergänzen.** Format, Beispiele und Sichtbarkeit in der
   Release-Anleitung dokumentieren. Vor `prepare` die deutsch-englischen
   Zielgruppenmarkierungen und Nav-Icons der Highlights abgleichen.

### Abnahme

- Mit normalen Portal-, Admin- und Superadmin-Konten prüfen, welche Inhalte
  in der aktuellen Ausgabe, im Archiv und im Markdown-Download auf Deutsch
  und Englisch erscheinen. Auch direkten Download und Sprachwechsel abdecken.
- Bestehende JUnit-Tests um gemischte, rein administrative und rein technische
  Ausgaben ergänzen. Prüfen, dass die jüngste sichtbare Ausgabe korrekt gewählt
  wird und leere Abschnitte entfallen. Den bestehenden Browserablauf `NEWS-01`
  bei Freigabe gezielt für die sichtbare Rollenunterscheidung nutzen.
- Badge und dritten Abschnitt gemeinsam sichten. Die Änderung als
  abgeschlossen kennzeichnen, sobald Sichtbarkeit und Download abgenommen sind.

## Ticketauswahl in der Wiederherstellungsanfrage aufheben

Die Liste der eigenen Anfragen öffnet den Ticketverlauf und bei einem
antwortfähigen Ticket den Antworteditor. Strg+Klick auf die ausgewählte Zeile
hebt die Auswahl auf und erhält den Antwortentwurf. Für Touch-Geräte fehlt
eine entsprechend erreichbare Aktion.

- Die Admin-Tickets als Vorlage für die Bedienung nutzen. „Zur Vorgangsliste“
  schließt dort das Detail, hebt die Auswahl auf und setzt den Fokus zurück.
  Für die eigene Anfrageliste eine vergleichbare sichtbare Aktion am Verlauf
  sichten. Die vorhandene `VirtualList` und die bestehende Abwahlfunktion
  bilden die Grundlage.
- Bei der Abnahme prüfen, dass die Aktion mit Touch und Tastatur erreichbar
  ist, der Fokus zur Liste zurückkehrt und der Entwurf beim erneuten Öffnen
  erhalten bleibt. Nachladen darf eine bewusst geleerte Auswahl nicht wieder
  setzen. Strg+Klick bleibt als Desktop-Kürzel verfügbar.
- Die Empfängervorschau für diesen Punkt ausklammern. Die Auswahl markiert
  dort nur eine Zeile. Sie öffnet kein Detail und ändert keine Versandempfänger.
  Ob die Markierung selbst entfallen soll, bleibt eine separate Entscheidung.

## Tooltips auf Smartphones analysieren

- Recherchieren, wie größere Webanwendungen und mobile Apps mit Tooltips
  umgehen. An konkreten Beispielen vergleichen, wie Hilfe auf Touch-Geräten
  erreichbar wird und ob sie dieselbe Oberfläche nutzen oder anders darstellen.
- Wenige geeignete Möglichkeiten für unsere bestehende Vaadin-Oberfläche
  gegenüberstellen. Dabei prüfen, welche Hinweise für die Bedienung nötig sind,
  wie gut sich die Hilfe auf Touch-Geräten finden lässt und welcher Pflegeaufwand
  entsteht. Grundlage bleibt eine gemeinsame Oberfläche für alle Geräte.
- Die sinnvollste Möglichkeit an einer bestehenden Stelle veranschaulichen,
  zum Beispiel am Datums- und Zeitfilter in der Benutzerverwaltung. Eine
  kleine Vorschau für die gemeinsame Entscheidung vorbereiten.

Recherche und Vorschau beginnen nach dem Startschuss. Die Entscheidung über
eine Änderung an der Anwendung folgt nach der gemeinsamen Sichtung.

## Verlauf der Mailqueue-Bereinigung als Prototyp anzeigen

- Im vorhandenen Bereinigungspanel unter **Konfiguration → E-Mail-Queue →
  Assistenten** eine erste schreibgeschützte Verlaufsliste für Superadmins
  einbauen. Abgeschlossene manuelle und automatische Läufe aus der bestehenden
  Historie lesen und den neuesten Lauf zuerst anzeigen.
- Für die erste Sichtung Zeitpunkt, Auslöser, Ergebnis und Zahl der bereinigten
  Aufträge zeigen. Vorhandene Vaadin-Komponenten und Cosmos-Stile für Panel,
  Liste, Status und Leerzustand wiederverwenden.
- Die Zeitraumauswahl aus dem Dashboard für **Letzte 24 Stunden**, **Letzte
  10 Tage** und **Gesamter Verlauf** verwenden. Voreinstellung sind die letzten
  10 Tage. Ob ein genauer Von-bis-Filter ergänzt wird, nach der Sichtung klären.
- Den optionalen Filter **Nur Läufe mit Bereinigungen** mit der Zeitraumauswahl
  kombinieren. Bei aktivem Filter erscheinen Läufe mit mindestens einem
  tatsächlich bereinigten Auftrag. Standardmäßig sind alle Läufe des
  gewählten Zeitraums sichtbar.
- Den Ergebnisfilter bereits im ersten Prototyp einbauen. Wie in der
  Benutzerverwaltung öffnet der Filterbutton das bestehende Seitenpanel.
  Unter **Ergebnis** stehen die Checkboxen **Abgeschlossen**, **Teilweise
  abgeschlossen** und **Fehlgeschlagen**. Mehrere Ergebnisse sind gleichzeitig
  auswählbar. Ohne Auswahl erscheinen alle Ergebnisse. Anwenden, Zurücksetzen
  und Abbrechen folgen der Bedienung in der Benutzerverwaltung. Der Filter
  lässt sich mit Zeitraum und **Nur Läufe mit Bereinigungen** kombinieren.
- Die bestehende Aufbewahrung berücksichtigen. Die Vorgabe sind 30 Tage,
  maßgeblich ist die konfigurierte Frist für die gespeicherten Läufe. Umfang
  und Bedienung der Anzeige nach der gemeinsamen Sichtung separat verfeinern.

Der Prototyp beginnt nach dem Startschuss. Die fachlichen Regeln der
Bereinigung bleiben Grundlage für die Darstellung.
