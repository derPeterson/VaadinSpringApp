# Dashboard-Verfeinerung und offene To-dos

Basis ist der lokale Entwicklungsstand `14acb4a7` auf `main`
(`0.2.4-SNAPSHOT`). Die Planung liegt auf `feature/dashboard-verfeinerung`.
Die Dashboard-Verfeinerung ist fachlich abgenommen. Der aktuelle Stand steht
in [Anwendung](../anwendung.md#administration).

## „Was ist neu?“ abschließen

Rollenfilter, Kennzeichnung, Archiv und Download sind umgesetzt und mit den
gezielten JUnit-Tests geprüft. Das kompakte Badge und das Schraubenschlüssel-Icon
sind umgesetzt und stehen zur gemeinsamen Sichtung.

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

In den Highlight-Karten steht das Badge linksbündig mit Space S (8 px)
Abstand unter der Beschreibung.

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
abgenommen. Die Aktionsleiste hat jetzt den kompakten Zurück-Pfeil und kann
bei wenig Platz umbrechen. Beim nächsten Browserlauf prüfen, ob alle
Aktionen vollständig erreichbar sind.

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

Die Bestandsaufnahme enthält 48 nach Ansicht gruppierte Fundstellen und neun
klickbare Vorher-Nachher-Vorschauen samt Empfehlungen auf Deutsch. Sie liegt als
`tooltip-bestandsaufnahme.html` in der konfigurierten lokalen Browserablage.
Die Vorschauen sind aus den Quellen erstellte Beispiele. Tabelle und Vorschauen
gemeinsam sichten und die ausgewählten Änderungen in die Vaadin-Ansichten
übernehmen. Bei langen Benutzerangaben bleiben vorerst Kürzung und normale
Tooltips wie abgestimmt.

## Verlauf der Mailqueue-Bereinigung als Prototyp anzeigen

Die zweite Fassung der schreibgeschützten Historie für Superadmins unter
**Konfiguration → E-Mail-Queue → Assistenten** ist umgesetzt und steht zur
gemeinsamen Sichtung bereit:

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
