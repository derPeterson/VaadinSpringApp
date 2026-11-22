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

### Verfeinerungen nach der Sichtung

1. **Abstände an B annähern.** Die vorhandenen Cosmos-Abstände der Anwendung
   für Kartenabstand, Innenpadding und Abstände zwischen Titel, Zahl und
   Statuszeile verwenden. Die 20 px zwischen den Karten in B sind der
   Ausgangspunkt für die Sichtung.
2. **Balken für gesendete Mitteilungen.** Die Balken deutlich im vorhandenen
   System-Violett darstellen.
3. **E-Mail-Queue hervorheben.** Bei ungeklärten Aufträgen den Kartenrahmen in
   derselben orangegelben Warnfarbe wie die vorhandene Statuszeile darstellen.
   Die Statuszeile benennt den Grund für die Hervorhebung.
4. **Übrige Statuszeilen ruhig halten.** Ausstehende E-Mail-Bestätigungen sowie
   offene und laufende Tickets in der üblichen Textfarbe darstellen. Warnfarben
   bleiben konkretem Handlungsbedarf vorbehalten.
5. **SMTP-Verbindung im Hintergrund prüfen.** Alle fünf Minuten mit den zuletzt
   gespeicherten SMTP-Einstellungen eine Verbindung zum konfigurierten Server
   aufbauen und, falls konfiguriert, TLS und Anmeldung prüfen. Die Prüfung sendet
   keine E-Mail. Ob eine Mail tatsächlich ankommt, lässt sich weiterhin mit einem
   gesonderten Versandtest beurteilen.
   - Das letzte Prüfergebnis sowohl an der **Mail-Test-Karte im Dashboard** als
     auch am **SMTP-Test-Badge im Bereich Mail-Test** anzeigen. Bei einem
     bestätigten Verbindungs- oder Authentifizierungsfehler die Karte rot umranden
     und das Badge rot markieren. Ein kurzer Text nennt den Fehlerzustand.
   - Nach erfolgreicher Prüfung den Fehlerzustand zurücknehmen und das Badge
     grün anzeigen. Bis zur ersten Prüfung und nach einer Änderung der
     SMTP-Einstellungen ist der Prüfstatus neutral. Wartung als eigenen Zustand
     behandeln, damit eine Wartungssperre von einem SMTP-Fehler unterscheidbar ist.

Die Umsetzung beginnt nach der gemeinsamen Abstimmung und dem Startschuss.

## Offene Entscheidung zum Dashboard

Beim ersten gemeinsamen Blick klären, ob vor allem offene Tickets und
auffällige E-Mail-Aufträge schneller erkennbar sein sollen oder ob
Anordnung und Lesbarkeit insgesamt im Vordergrund stehen.

## „Was ist neu?“ abschließen

Rollenfilter, Kennzeichnung, Archiv und Download sind umgesetzt und mit den
gezielten JUnit-Tests geprüft. Der vorhandene Stand ist gesichtet. Zum Abschluss
stehen die visuelle Nacharbeit und eine letzte gemeinsame Sichtung von Badge
und Icon aus.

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

Für die visuelle Nacharbeit das Badge „Administration“ wie das Versionsbadge
mit den üblichen eckigen Cosmos-Badge-Kanten gestalten. Größe S (22 px) und
System-Violett verwenden. In nummerierten Einträgen der aktuellen Ausgabe und
im Archiv folgt das Badge mit kleinem Abstand auf den letzten Satz in derselben
Zeile. Bei wenig Platz bricht es als Ganzes in die nächste Zeile um.

Vorschlag für die Highlight-Karten ist, das Badge linksbündig unter die
Beschreibung zu setzen, mit Space S (8 px) Abstand zum Text. Die Umsetzung
folgt nach der gemeinsamen Abstimmung.

Für die Überschrift „Hinweise zum Betrieb“ das freigegebene
Schraubenschlüssel-Icon (`AppIcon.WRENCH`) in Primärfarbe einsetzen. Das gilt
für die aktuelle Ausgabe und das Archiv.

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
- Nach der visuellen Nacharbeit das kompakte Badge in Karten und Listen sowie
  den Schraubenschlüssel noch einmal gemeinsam ansehen. Die betroffenen
  JUnit-Tests und die offene Browserprüfung auf Deutsch und Englisch für den
  Abschluss berücksichtigen.

## Ticketauswahl in der Wiederherstellungsanfrage aufheben

Die Rückkehr zur Liste und das Verhalten beim Browser-Reload sind fachlich
abgenommen. Bei der Sichtung auf einem schmalen Smartphone wurde
„Aktualisieren“ rechts abgeschnitten. Der kompakte Zurück-Pfeil soll der
Aktionsleiste den nötigen Platz geben. Beim nächsten Browserlauf prüfen, ob
alle Aktionen vollständig erreichbar sind.

Die Liste der eigenen Anfragen öffnet den Ticketverlauf und bei einem
antwortfähigen Ticket den Antworteditor. Strg+Klick auf die ausgewählte Zeile
hebt die Auswahl auf und erhält den Antwortentwurf.

- Wie im Admin-Ticketsystem nur den Zurück-Pfeil anzeigen. „Zur Vorgangsliste“
  als zugängliche Beschriftung für Screenreader und als Tooltip verwenden.
- Bei der Abnahme prüfen, dass die Aktion mit Touch und Tastatur erreichbar
  ist, der Fokus zur Liste zurückkehrt und der Entwurf beim erneuten Öffnen
  erhalten bleibt. Nach der Abwahl bleibt die Liste beim Aktualisieren über
  „Aktualisieren“ in derselben Ansicht geöffnet. Bei einem kompletten
  Browser-Reload wird die Ansicht neu aufgebaut und die Standardauswahl
  greift wieder. Strg+Klick bleibt als Desktop-Kürzel verfügbar.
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

**Entscheidung für den Aktivitätsfilter:** In der Benutzerverwaltung den
bestehenden Infohinweis unter „Letzte Aktivität ab“ auf Deutsch und Englisch
erweitern. Die Hinweise aus dem Tooltip dort aufnehmen: Angezeigt werden
Benutzer, deren letzte Aktivität am oder nach dem gewählten Zeitpunkt lag.
Leeren von Datum und Uhrzeit hebt den Filter auf. Der Hinweis bleibt auf allen
Geräten direkt sichtbar. Der separate Tooltip am Filter kann damit entfallen.
Die Anpassung steht noch aus.

### Bestandsaufnahme und Vorschauen zur Entscheidung

Bestandsaufnahme, Tabelle, Screenshots und HTML-Vorschauen für die gemeinsame
Sichtung auf Deutsch erstellen.

- Alle öffentlichen, Portal- und Admin-Ansichten durchgehen. Auch Tooltips in
  Dialogen, an Icon-Buttons und in bedingten Zuständen erfassen. Gemeinsame
  Komponenten anhand des Codes abgleichen und gleiche Fälle bündeln, dabei
  die betroffenen Ansichten auflisten.
- Die Funde in einer Tabelle nach Ansicht dokumentieren. Pro Fundstelle
  Bedienelement, Tooltiptext, Auslöser, Erreichbarkeit per Touch und den
  konkreten Vorschlag mit kurzer Begründung festhalten. Vorhandene Infos an
  derselben Stelle berücksichtigen. Screenshots der aktuellen Ansicht ergänzen,
  wenn die Platzierung oder der Zustand entscheidend ist.
- Empfohlene Änderungen in einer klickbaren HTML-Vorschau im Kontext der
  jeweiligen Ansicht zeigen. Die aktuelle und die vorgeschlagene Darstellung
  bei Smartphone- und Desktop-Breite vergleichbar machen. Wiederkehrende
  Lösungen einmal anschaulich zeigen und in der Tabelle darauf verweisen.
  Beim Aktivitätsfilter die vereinbarte Erweiterung des vorhandenen Hinweises
  zeigen.
- Tabelle und Vorschauen gemeinsam sichten und erst danach die ausgewählten
  Änderungen in die Vaadin-Ansichten übernehmen.

## Verlauf der Mailqueue-Bereinigung als Prototyp anzeigen

Die erste Fassung der schreibgeschützten Historie für Superadmins unter
**Konfiguration → E-Mail-Queue → Assistenten** wurde gesichtet. Für die zweite
Sichtung sind folgende Änderungen vereinbart:

- Den Verlauf anfangs einklappen. Beim Aufbau und beim Aufklapp-Pfeil die
  Karten unter „Frühere Versionen“ als Vorlage verwenden.
- Im geöffneten Verlauf den Filterbutton oberhalb der Tabelle linksbündig
  platzieren. Die Schnellzeiträume **Letzte 24 Stunden**, **Letzte 10 Tage**
  und **Gesamter Verlauf** stehen rechtsbündig. Zwischen Filterbutton und
  Schnellzeiträumen bleibt flexibler Platz. Bei Umbruch bleiben beide Gruppen
  an ihrer jeweiligen Seite ausgerichtet.
- Benutzerverwaltung und Bereinigungsverlauf auf denselben gemeinsamen
  Cosmos-Tabellenstil stützen. Die bestehende Gestaltung der Benutzerverwaltung
  ist die Vorlage für Zeilenhöhe, Zeilenhintergründe im Wechsel, Kopfzeilenfarbe
  und -schrift sowie Sortierpfeile. Beide Tabellen verwenden dafür dieselben
  CSS-Regeln. Spaltenbreiten und fachlich bedingte Abstände einzelner Zellen
  bleiben an der jeweiligen Tabelle.
- Die Tabelle auch bei null Treffern anzeigen. Die vorhandene Seitennavigation
  beibehalten. Datum und Uhrzeit wie im Ticketsystem mit einem Punkt trennen.
  Für die Ergebnisse die Standard-Badges verwenden.
- Bei null Treffern den Leerzustand wie in der Empfängersuche mittig im
  Tabellenbereich mit einem Verlaufs- oder Besen-Icon zeigen. Wie im
  Admin-Ticketsystem den Text nach aktiven Filtern unterscheiden:
  - Ohne angewendeten Filter aus dem Seitenpanel: „Für diesen Zeitraum sind
    keine Bereinigungsläufe vorhanden.“
  - Mit mindestens einem angewendeten Filter aus dem Seitenpanel: „Für diese
    Auswahl sind keine Bereinigungsläufe vorhanden.“ Darunter „Bitte passen
    Sie Ihre Filter an.“
- Im Filterseitenpanel **Von** und **Bis** mit jeweils Datum und Uhrzeit
  ergänzen. Die Mehrfachauswahl für Ergebnisse an der Benutzerverwaltung
  ausrichten. **Abgeschlossen** ist grün, **Teilweise abgeschlossen** gelb
  und **Fehlgeschlagen** rot.
- **Nur Läufe mit Bereinigungen** als Switch umsetzen. Die aktiven Filter
  einschließlich Ergebnisauswahl und Switch wie in der Benutzerverwaltung
  zählen. Im Filterseitenpanel die Zahl links und den kompakten Button
  **Alle zurücksetzen** rechts anzeigen.

Die Historie berücksichtigt weiterhin die konfigurierte Aufbewahrungsfrist.
