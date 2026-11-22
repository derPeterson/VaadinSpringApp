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

### Kennzahlen und Ist-Zustand

| Heute sichtbar | Was die Zahl bedeutet |
| --- | --- |
| Benutzerkonten und ausstehende E-Mail-Bestätigungen | Konten insgesamt und noch ausstehende Bestätigungen. |
| Aktive Tickets | Summe aus offenen Tickets und Tickets in Bearbeitung, mit Aufschlüsselung. |
| E-Mail-Queue | Wartende und laufende Aufträge als Summe. Ungeklärte Aufträge erscheinen separat, wenn welche vorliegen. |
| Eingegangene Tickets | Anzahl und zeitlicher Verlauf für 7, 30 oder 90 Tage. |
| Eigene gesendete Mitteilungen | Nur für Superadmins mit Versandberechtigung. Gezählt werden die eigenen Mitteilungen im sichtbaren Zeitraum der Historie. |

Aus den vorhandenen Daten wären **offene Tickets ohne Zuständigkeit**, das
**Alter des ältesten offenen Tickets** und **jüngste SMTP-Fehler** sinnvoll.
Sie helfen beim nächsten Arbeitsschritt. Bei der Queue wären zudem Zeitpunkt
und Ergebnis der letzten Bereinigung ein möglicher Einstieg zum Verlauf,
soweit die Rolle den Zugriff erlaubt.

Kontaktdaten einzelner Benutzer, Inhalte von Tickets oder Mails und
personenbezogene Ranglisten gehören in die zuständigen Fachansichten. Eine
vermeintliche Zustellquote wäre irreführend, weil SMTP-Annahme und tatsächliche
Zustellung unterschiedliche Dinge sind. Neuregistrierungen sind für diese
Verfeinerung zurückgestellt.

Der Ist-Zustand wurde mit isolierten synthetischen Daten erfasst: 248 Konten,
14 ausstehende Bestätigungen, 12 aktive Tickets, 22 wartende oder laufende
Mailaufträge und 2 ungeklärte Aufträge. Im 30-Tage-Zeitraum zeigt die Ansicht
57 eingegangene Tickets und 12 eigene gesendete Mitteilungen. Die Belege
für Desktop, Tablet und Smartphone liegen in der konfigurierten lokalen Ablage.

### Stitch-Entwürfe zur Sichtung

Die drei Entwürfe verwenden ausschließlich den freigestellten Dashboard-Inhalt.
Stitch lieferte gerenderte Entwürfe. Die folgende Kritik stammt aus unserer
Sichtung der Bilder.

| Entwurf | Was er verbessert | Was vor einer Übernahme zu korrigieren wäre |
| --- | --- | --- |
| [A – Handlungsorientiert](https://stitch.google.com/projects/1890738950983431555?node-id=17162148266867050991) | Zeigt Tickets und Queue zuerst und hebt ungeklärte Aufträge hervor. | Der pauschale Alarm und die vermeintliche Live-Aktualisierung gehen über das bestehende Verhalten hinaus. |
| [B – Ruhige Übersicht](https://stitch.google.com/projects/1890738950983431555?node-id=10661226680649057137) | Zeigt drei gleichwertige Karten und lässt die Queue-Warnung lokal. | Der Leerraum in den Karten und einige Fußzeilen könnten kompakter sein. |
| [C – Diagrammfokus](https://stitch.google.com/projects/1890738950983431555?node-id=14627657943873758470) | Ordnet Statuszeilen und Diagramme klar und gibt der Aktivität mehr Gewicht. | Der Unterschied zu B ist gering. Farbe sollte in der Statuszeile eine Bedeutung haben, etwa bei ungeklärten Aufträgen. |

Vorschlag für die gemeinsame Auswahl ist B als Grundlage mit der Reihenfolge
aus A, falls offene Tickets und ungeklärte Mailaufträge Vorrang bekommen.
Die Zahlen und die vergleichbare Skala der Diagramme bleiben fachlich maßgeblich.

## Offene Entscheidung zum Dashboard

Beim ersten gemeinsamen Blick klären, ob vor allem offene Tickets und
auffällige E-Mail-Aufträge schneller erkennbar sein sollen oder ob
Anordnung und Lesbarkeit insgesamt im Vordergrund stehen.

## „Was ist neu?“ abschließen

Rollenfilter, Kennzeichnung, Archiv und Download sind umgesetzt und mit den
gezielten JUnit-Tests geprüft. Die gemeinsame Sichtung steht aus.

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

„Zur Vorgangsliste“ ist im Verlauf der eigenen Anfragen eingebaut. Die
gemeinsame Sichtung von Platzierung und Beschriftung steht aus.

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

| Muster | Bewertung für dieselbe Vaadin-Oberfläche |
| --- | --- |
| Sichtbare Feldhilfe | Für notwendige Erklärungen am Feld oder bei einer gesperrten Aktion. Kein zusätzlicher Klick. [Atlassian Design](https://atlassian.design/components/tooltip/usage) |
| Aufklappbare Hilfe | Für längere ergänzende Informationen. Ein beschriftetes `Details` lässt sich mit Touch und Tastatur öffnen. [GOV.UK Design System](https://design-system.service.gov.uk/components/details/) |
| Antippbarer Info-Button | Für einzelne kompakte Stellen mit wenig Platz. Vaadin bietet dafür einen manuell auslösbaren Tooltip. Ein sprechender Name und eine erkennbare Hilfeaktion bleiben nötig. [Vaadin Tooltip](https://vaadin.com/docs/latest/components/tooltip#triggering-manually) |
| Nativer Tooltip | Weiter für ergänzende Kurzinfos und erkennbare Icon-Aktionen. GitHubs Primer weist auf die eingeschränkte Auffindbarkeit bei Touch hin. [GitHub Primer](https://primer.style/product/components/tooltip/accessibility/) |
| Langes Drücken | Android Compose bietet es für native Tooltips an. Für die Webanwendung wäre die versteckte Geste als einziger Zugang zu Feldhilfe schlecht auffindbar. [Android Developers](https://developer.android.com/develop/ui/compose/components/tooltip) |

**Vorschlag:** Wichtige Hinweise als kurzen sichtbaren Text an Feld oder Aktion
setzen. Längere Ergänzungen bei Bedarf aufklappbar machen. Für den vorhandenen
Aktivitätsfilter gibt es eine klickbare Vorschau mit sichtbarer Feldhilfe und
einer zweiten Variante zum Aufklappen. Die sichtbare Feldhilfe ist hier der
Favorit, weil beide Sätze beim Anwenden oder Aufheben des Filters helfen.
Zur gemeinsamen Sichtung steht aus, welche Variante in die Anwendung übernommen
wird. Grundlage bleibt eine gemeinsame Anwendung für alle Geräte.

## Verlauf der Mailqueue-Bereinigung als Prototyp anzeigen

Die erste Fassung des Verlaufs mit Zeitraum, Trefferfilter und mehrfacher
Ergebnisauswahl steht zur gemeinsamen Sichtung bereit. Auf dem Smartphone ist
das Grid horizontal scrollbar. Die geöffnete Filterleiste und die Kombination
aus Teilergebnis und mindestens einem bereinigten Auftrag wurden mit isolierten
Beispieldaten in der laufenden Vaadin-Ansicht geprüft.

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

Bei der Sichtung entscheiden wir, ob die Spalten, die Zeiträume und der Filter
für den Alltag genügen oder die Darstellung separat verfeinert werden soll.
