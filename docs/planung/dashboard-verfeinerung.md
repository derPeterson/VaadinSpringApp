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

## Bereinigungsverlauf der E-Mail-Queue

Der Bereinigungsverlauf und die Smartphone-Anordnung der Benutzerverwaltung
sind abgenommen. Die Bedienung des Verlaufs ist in der [Mailqueue](../mailqueue.md)
beschrieben. Der gezielte Browsernachtest auf Deutsch und Englisch steht aus.
[Testbedarf](../testbedarf.md#browser-tests)
