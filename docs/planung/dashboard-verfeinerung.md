# Dashboard-Verfeinerung und offene To-dos

Basis ist der lokale Entwicklungsstand `14acb4a7` auf `main`
(`0.2.4-SNAPSHOT`). Die Planung liegt auf `feature/dashboard-verfeinerung`.
Die Dashboard-Verfeinerung ist fachlich abgenommen. Der aktuelle Stand steht
in [Anwendung](../anwendung.md#administration).

## „Was ist neu?“ abschließen

„Was ist neu?“ ist fachlich und visuell abgenommen. Die Rollenfilterung für
Ansicht, Archiv und Download ist in der [Anwendung](../anwendung.md#was-ist-neu)
beschrieben. Der gezielte DE-/EN-Browsernachtest steht noch aus.
[Testbedarf](../testbedarf.md#browser-tests)

## Ticketauswahl in der Wiederherstellungsanfrage aufheben

Die Rückkehr zur Liste und die Darstellung der Footer-Buttons auf dem
Smartphone sind fachlich abgenommen. Bedienung und Layout sind im
[Theme](../theme.md#zwei-faktor-bereiche) beschrieben. Für die kompakte
Aktionsleiste im Nachrichtenverlauf steht noch der gezielte Browsernachtest
auf Deutsch und Englisch aus. [Testbedarf](../testbedarf.md#browser-tests)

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
