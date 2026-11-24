# Playwright-Prüfplan für den Editor

Teil des [Sammeltickets für den Markdown-Modus](allgemeines-ticketsystem.md#sammelticket-für-den-markdown-modus).
**Stand** · Haupt- und Nachläufe bestanden, temporäre Prüffälle entfernt.
**Nächster offener Schritt** · 09, gezogene Höhe nach Verkleinern direkt
aus „Formatiert“. Die offenen Kästchen zeigen die übrigen Einzelprüfungen.

Der vollständige Editor-Prüfsatz hat in Deutsch und Englisch jeweils 28 von
28 Fällen bestanden. Beide Läufe nutzten dasselbe Anwendungsimage von
`9e348158`. Die Berichtskennungen lauten `2026-11-24T04-17-34_UTC__9e348158__cb3d658f`
und `2026-11-24T04-28-53_UTC__9e348158__b6a8bded`.
Im Admin-Vorgangsdetail blieben Feldhilfe und Modusleiste im Vollbild
bei 1280 und 390 Pixeln bedienbar. Anschließend erschien die formatierte
Antwort im Verlauf.
Die sechs zusätzlichen Fälle für Linkdialog, Formatierungswerkzeuge und
Tabellen bestanden pro Sprache. Die Berichtskennungen lauten
`2026-11-24T04-40-32_UTC__9e348158__4ebefe70` und
`2026-11-24T04-42-32_UTC__9e348158__b2b46ddc`.
Der zusätzliche Fall für Tastatur und Touch bestand ebenfalls in beiden
Sprachen. Escape schloss das Vollbild direkt aus Markdown. Der native
Ziehgriff änderte die Höhe im emulierten Chromium-Touchbetrieb. Die
Berichtskennungen lauten `2026-11-24T04-48-13_UTC__9e348158__b70df332`
und `2026-11-24T04-48-58_UTC__9e348158__86332487`.
Alle sechs Läufe nutzten dieselbe Image-ID.

- Bei 390, 480, 481, 767, 768, 834 und 1280 Pixeln blieben Umschalter,
  gemeinsamer Rahmen, Feldhilfe und Lösch-X beim Wechsel an ihrer Stelle.
  Die Feldhilfe war per Klick und `Alt + 0` erreichbar.
- In beiden Modi behielt der Rahmen die gezogene Höhe nach dem Vollbild.
  Nur die Schreibfläche hellte beim Überfahren auf.
- Die geprüften Markdown-Beispiele umfassten Absätze, harte Umbrüche,
  Leerzeilen, Zeichenformate, Überschriften, Listen, Zitat, Weblink und
  Java-Code sowie ein ausgerichtetes Zitat mit Ticketlink in einer Tabelle.
- Getippte Java-Codeblöcke ließen sich schließen und danach ging die Eingabe
  im Text weiter. Zeilen und Spalten blieben nach Einfügen, Kopieren,
  Ausschneiden, Löschen und Moduswechsel bearbeitbar. Eine im Tabellenmenü
  gesetzte Breite blieb auf die formatierte Ansicht beschränkt.
- Codeblöcke ohne Sprache verwendeten Backticks. Blöcke mit Sprachangabe,
  `js` und eingefügter Code behielten im gezielten Nachlauf Inhalt,
  Einrückung und Leerzeilen.
- Die Vorschau übernahm die letzte Markdown-Eingabe. Die formatierte
  Mitteilung kam beim isolierten Empfängerkonto an. Der Versand blieb nach
  dem erneuten Prüfen eines unveränderten Tabellenentwurfs freigegeben.
- Lange Markdown-Entwürfe ließen sich scrollen und per Tastatur bearbeiten.
  Die Feldhilfe öffnete über `Alt + 0` am Ende der Tastaturübersicht.
- Anfrageerstellung und Antworten im Portal und in der Administration
  übernahmen die geprüfte Formatierung. Der Sprachwechsel erhielt den Entwurf
  und lokalisierte die Tabs.
- Absatzmenü, Listen, Zitat, Ausrichtung, Linkdialog sowie Verbinden und
  Teilen von Tabellenzellen wurden in beiden Editorgrößen bedient. Die
  Dialoge für Zeilen und Zellen ließen sich öffnen. Kopfzellen blieben
  beim Moduswechsel erhalten.

Die temporäre Klasse `TemporaryEditorBrowserTest`, die Auswahl im Runner
und die Tagfilter wurden nach den erfolgreichen Nachläufen entfernt.
Die Browserberichte bleiben im konfigurierten Ablageordner. Die drei
repräsentativen Abläufe stehen zur dauerhaften Abdeckung im
[Testbedarf](../testbedarf.md#browser-tests).

Der Editor hat einen gemeinsamen Rahmen und einen Entwurf. „Formatiert“ mit
HugeRTE und „Markdown“ bearbeiten denselben Entwurf. Beim Umschalten wechselt
nur die Schreibfläche innerhalb des Rahmens.

## Prüfumgebung und Fortschritt

- Nach dem Startsignal in der echten Vaadin-Anwendung mit isolierter Datenbank,
  Testkonten und einem bekannten Testticket prüfen. Als Ausgangspunkt dient
  „Benachrichtigungen“ in der Administration. Den bestehenden Playwright-Runner
  mit dem konfigurierten Ablageort und einem Headless-Browser verwenden.
  Die [Browser-Testanleitung](../../browser-tests/README.md) gilt auch für
  temporäre Fälle. DE und EN am selben Stand der Anwendung prüfen.
- Entwicklungstests und ihre eigenen Helfer beim Anlegen separat halten und
  im Dateikopf mit „Temporärer Editor-Prüffall – nach dem Nachtest entfernen“
  kennzeichnen. Die Dateien und etwaige Runner-Einträge im Plan vermerken
  und über eine gezielte lokale Auswahl ausführen. Schritt 93 prüft ihre
  vollständige Entfernung.
- Jeden Schritt mit der angegebenen Eingabe und beobachtbarem Soll aufbauen.
  Einzelfälle beginnen mit einem leeren Entwurf. Kombinationsfälle bauen
  jeweils auf dem angegebenen Schritt auf. Für separat wiederholbare Fälle
  den jeweiligen Ausgangszustand im Test herstellen.
- Jeden Funktionsfall normal und maximiert ausführen, soweit er in beiden
  Zuständen vorgesehen ist. Grundabläufe zusätzlich bei Desktop-, Tablet- und
  Smartphone-Breite prüfen. Übergänge an den im Theme verwendeten Grenzen
  mitprüfen. Schritte zum Ziehen und zum Wechsel zwischen Größen haben ihren
  eigenen Ausgangszustand.
- Auf einen stabilen sichtbaren Zustand warten. Einen beobachteten Fehler im
  passenden Fall festhalten, korrigieren und die bisherigen Fälle erneut
  ausführen. Bei Abweichungen bei Bedarf Screenshots oder Traces im Testlauf
  sichern. Für Layoutfehler bevorzugt dasselbe Beispiel vor und nach dem
  Wechsel beziehungsweise der Korrektur aufnehmen.
- Ein Häkchen erst nach erfolgreicher Prüfung der vorgesehenen Zustände
  setzen. Bei Teilprüfung am Schritt kurz vermerken, was bereits geprüft ist
  und was fehlt. Bei einer Unterbrechung oben die nächste offene Nummer
  aktualisieren. Am betroffenen Schritt Ist, Soll und den nächsten Versuch
  notieren. Die Nummern und abgehakten Schritte bis zur Abnahme stehen lassen.

## Verbindliche Sollvergleiche beim Umschalten

- **Position und Größe messen.** Vor und nach dem Moduswechsel bei gleicher
  Fenstergröße und gleichem Scrollstand die Lage und Größe des Editorrahmens,
  der Kopf- und Fußleiste und den Beginn der Texteingabe vergleichen. Für die
  gemeinsamen Bedienelemente einzeln die horizontale und vertikale Position
  am jeweiligen Rand messen. Dazu gehören Feldhilfe, Maximieren und
  Verkleinern im jeweiligen Zustand, beide Modus-Tabs, das Lösch-X bei Inhalt
  und der Ziehgriff, wo er vorgesehen ist. Die Positionen müssen in beiden
  Ansichten übereinstimmen. Abweichungen durch einen Layoutsprung gelten auch
  dann als Fehler, wenn das Element sichtbar und klickbar bleibt.
- **Markdown-Quelltext direkt vergleichen.** Für jede Eingabe in „Formatiert“
  vor dem Lauf den erwarteten Markdown-Quelltext festlegen. Nach dem Wechsel
  den tatsächlichen Feldinhalt damit vergleichen, einschließlich Wortlaut,
  Reihenfolge, Syntax, Linkziel, Zeilenumbrüchen und bedeutenden Leerzeichen.
  Für Standardformate die Markdown-Syntax erwarten, etwa `**Wichtig**` für
  Fettdruck und `[Details](#10001)` für den beschrifteten Ticketlink mit der
  Nummer des Testtickets. Unnötige HTML-Absätze, zusätzliche Leerzeilen und
  fehlende Syntax gelten auch dann als Fehler, wenn der Text lesbar bleibt.
  Für Formate ohne Standard-Syntax je Fall die vereinbarte verlustfreie
  Darstellung dokumentieren und ebenfalls direkt vergleichen.
- **Rückwechsel getrennt prüfen.** Nach „Markdown → Formatiert“ sowohl den
  sichtbaren Text als auch die betroffene Formatierung und Struktur prüfen.
  In Markdown zusätzlich eine gezielte Änderung vornehmen und kontrollieren,
  dass sie im formatierten Entwurf an der richtigen Stelle ankommt. Den
  Zeichenzähler mit dem erwarteten sichtbaren Text vergleichen.

## 01–17 · Grundzustand, Kopfzeile und Größe

- [x] **01 · Startpunkt.** Editor für Benachrichtigungen in der isolierten
  Umgebung öffnen. Leerer Entwurf, Platzhalter und Zähler `0 / 4000` sind sichtbar.
- [x] **02 · Leer umschalten.** „Formatiert → Markdown → Formatiert“ wählen.
  Beide Ansichten sind leer und der aktive Tab ist erkennbar. Höhe und
  Position der Schreibfläche, Kopfzeile und Fußleiste bleiben stabil.
- [x] **03 · Markdown-Kopfzeile.** Im normalen Markdown-Modus oben rechts
  Feldhilfe und Maximieren finden und bedienen. Formatierungswerkzeuge können
  dort entfallen. Angezeigte Formatierungswerkzeuge sind funktionslos.
- [x] **04 · Vollbild aus „Formatiert“.** Maximieren, „Markdown“ und zurück wählen.
  Kopf- und Fußleiste reichen bis zum rechten Rand des sichtbaren Panels.
  Feldhilfe und Verkleinern bleiben erreichbar.
- [x] **05 · Vollbild aus „Markdown“.** Im normalen Markdown-Modus maximieren,
  zu „Formatiert“ und zurück wechseln und per Symbol verkleinern. Markdown-Tab
  und Entwurf bleiben erhalten.
- [x] **06 · Escape im Vollbild.** In jede Schreibfläche Text eingeben und
  Escape drücken. Erwartet ist der normale Editor mit demselben Entwurf.
- [x] **07 · Formatierte Ansicht vergrößern.** Den Ziehgriff nach unten bewegen,
  zu Markdown und zurück wechseln. Beide Ansichten übernehmen die Höhe.
- [x] **08 · Markdown-Ansicht vergrößern.** Den Ziehgriff in Markdown bewegen,
  zu „Formatiert“ und zurück wechseln. Beide Ansichten übernehmen die neue Höhe.
- [ ] **09 · Höhe nach dem Vollbild.** Nach 07 und nach 08 jeweils maximieren und
  wieder verkleinern. Anschließend ist die zuletzt gezogene Höhe wieder da.
  Der Rückweg in Markdown ist gemessen. Die separate Wiederholung direkt
  aus „Formatiert“ steht aus.
- [ ] **10 · Ziehgriff bedienen.** Im normalen Editor per Maus vergrößern,
  verkleinern und die Mindesthöhe prüfen. Die vorhandene Tastaturbedienung des
  formatierten Griffs prüfen. Auf Touch die native Größenänderung prüfen, wenn
  der Browser sie unterstützt. Eine Emulationsgrenze am Schritt vermerken.
  Maus, Pfeiltasten und der native Griff im emulierten Chromium-Touchbetrieb
  wurden bedient. Die separate Prüfung der Mindesthöhe steht aus.
- [x] **11 · Lösch-X erscheint.** In beide Modi Text eingeben. Das X sitzt oben
  rechts in der Schreibfläche, auch maximiert. Platzhalter und Zähler folgen
  dem Inhalt.
- [ ] **12 · Lösch-X leert den Entwurf.** Das X in beiden Modi betätigen.
  Der andere Modus ist danach ebenfalls leer. Titel und Empfängerauswahl bleiben
  erhalten, der Zähler steht auf null und der Platzhalter erscheint wieder.
- [ ] **13 · Langer Inhalt scrollt.** Mehr Zeilen als sichtbar einfügen und
  zu Textanfang und -ende scrollen. Beide Enden sind erreichbar. Umschalter,
  Feldhilfe und Verkleinern bleiben bedienbar.
- [ ] **14 · Tastaturfokus.** Tab-Reihenfolge, fokussierten Zustand und
  Bedienung der Modusauswahl prüfen. Nach dem Wechsel lässt sich in der gewählten
  Ansicht unmittelbar weiterschreiben.
  Enter und Leertaste wechselten den Modus. Der Fokus lag danach in der
  Markdown-Schreibfläche. Die vollständige Tab-Reihenfolge steht aus.
- [ ] **15 · Desktop und Tablet.** Die beiden Breiten normal und maximiert
  prüfen. Beim Wechsel bleiben beide Werkzeugbereiche und die Aktionen am
  rechten Rand vollständig bedienbar, auch neben einer breiten Tabelle.
- [x] **16 · Smartphone und Breakpoints.** Bei Smartphone-Breite sowie
  unmittelbar ober- und unterhalb der Editor-Grenzen von 480 und 767 CSS-Pixeln
  prüfen. Werkzeuggruppen dürfen umbrechen. Kopfaktionen, Fußleiste und X
  bleiben erreichbar. Der Editor erzeugt keinen horizontalen Seitenüberlauf.
- [ ] **17 · Feldhilfe vom Kopf aus.** In beiden Modi normal und maximiert per
  Klick oder Tipp öffnen. Das Seitenpanel beginnt oben. Über X und
  „Schließen“ jeweils zur gewählten Ansicht und zum Entwurf zurückkehren.
- [x] **17a · Hover auf die Schreibfläche begrenzen.** In „Formatiert“ und
  „Markdown“ normal und maximiert den Mauszeiger nacheinander über die
  Schreibfläche, auf die Fußleiste, auf die Kopfzeile und aus dem Editor
  bewegen. Die sichtbaren Hintergrundfarben mit dem Ruhezustand vergleichen.
  Nur die Schreibfläche hellt beim Überfahren auf und kehrt beim Verlassen
  zur Grundfarbe zurück. Kopf- und Fußleiste behalten durchgehend ihre
  Grundfarbe. Der aktive Modus-Tab bleibt an seiner blauen Schrift erkennbar.

## 18–26 · Text, Absätze und Grenzen

- [ ] **18 · Klartext aus „Formatiert“.** `Heute ist es sonnig.` eingeben.
  Markdown zeigt denselben Satz. Nach dem Zurückwechseln stimmen Satz und Zähler.
- [ ] **19 · Klartext aus Markdown.** In Markdown denselben Satz schreiben,
  in „Formatiert“ um ` Morgen regnet es.` ergänzen und erneut wechseln. Beide
  Sätze sind in beiden Ansichten genau einmal vorhanden.
- [x] **20 · Zwei Absätze.** In „Formatiert“ `Erster Absatz`, Enter und
  `Zweiter Absatz` schreiben. In Markdown trennt genau eine leere Zeile
  die beiden Textzeilen.
  Der Rückwechsel ergibt wieder zwei Absätze.
- [x] **21 · Harter Zeilenumbruch.** Zwischen `Zeile eins` und `Zeile zwei`
  Umschalt+Enter verwenden. Der Text bleibt beim Rückwechsel in einem Absatz
  mit sichtbarem Zeilenumbruch. Auch die vereinbarte Markdown-Schreibweise
  für den harten Umbruch von Hand eingeben und zurückwechseln.
- [x] **22 · Mehrere Leerzeilen.** Zwei bewusst leere Zeilen zwischen
  `Oben` und `Unten` einfügen. Markdown zeigt die Trennung ohne leere
  HTML-Absatzblöcke. Mehrfaches Umschalten vervielfacht oder entfernt die
  Leerzeilen nicht.
- [ ] **23 · Leeres Ende.** Mehrfach Enter am Textende, zurückwechseln und
  wieder mit Text fortsetzen. Bewusste Leerzeilen bleiben beim Bearbeiten
  erhalten. Ein allein aus Leerzeichen und Umbrüchen bestehender Entwurf
  gilt weiterhin als leer.
- [ ] **24 · Mehrzeilig einfügen.** Als Klartext mehrere Zeilen mit Leerzeile
  einfügen, inklusive Windows-Zeilenenden. Reihenfolge und sichtbare Absätze
  bleiben nach dem Wechsel erhalten.
- [ ] **25 · Zeichen im Fließtext.** `Änderung: 3 < 4 & 5 > 2` und sichtbare
  Sternchen oder Backticks als Klartext schreiben. Nach mehreren Wechseln
  stimmen Zeichen und Bedeutung. Markdown maskiert Sonderzeichen, wo sie
  sonst als Formatierung gelesen würden.
- [ ] **26 · Zähler und Längenprüfung.** Die Grenze für Mitteilungen in
  beiden Modi erreichen und einmal überschreiten. Formatierungssyntax zählt
  nicht als sichtbarer Text. Vorschau und Validierung reagieren in beiden
  Modi nach derselben Regel. Auf dem Ticketformular die dortige Grenze in 88 prüfen.

## 27–49 · Formatierungen und Tastatur einzeln

Bei vorhandener Kurzform jeweils Werkzeug und getippte Kurzform getrennt prüfen.
Danach die Markdown-Darstellung kontrollieren, den Inhalt dort bearbeiten und
das Soll nach dem Rückwechsel erneut prüfen. Bei Unterstreichung und Ausrichtung
zuerst die lesbare Darstellung festlegen und den Erhalt der Formatierung prüfen.
Diese Formate haben keine Standard-Markdown-Syntax.

- [x] **27 · Absatz.** Im Absatzmenü eine formatierte Überschrift auf
  „Absatz“ zurückstellen. Ihr Text bleibt erhalten und die Überschrift
  verschwindet auch aus Markdown.
- [x] **28 · Überschrift 2.** „Status“ als Überschrift 2 wählen und getrennt
  `## Status` eingeben. Beide Wege ergeben dieselbe Ebene.
- [x] **29 · Überschrift 3.** Mit „Details“ und `### Details` dasselbe für
  Überschrift 3 prüfen.
- [x] **30 · Überschrift 4.** Mit „Nächster Schritt“ und
  `#### Nächster Schritt` dasselbe für Überschrift 4 prüfen.
- [x] **31 · Fett.** „Wichtig“ markieren und Fett wählen. Markdown zeigt
  `**Wichtig**`. Einen Buchstaben darin bearbeiten und Fett nach dem
  Rückwechsel prüfen.
- [x] **32 · Kursiv.** „Optional“ markieren und Kursiv wählen. Markdown
  zeigt `*Optional*`, der Rückwechsel erhält das Format.
- [ ] **33 · Unterstreichen.** Nur „Frist“ in `Frist prüfen` unterstreichen.
  In Markdown den Wortlaut bearbeiten. Nach dem Rückwechsel ist nur das
  bearbeitete Wort unterstrichen.
- [x] **34 · Durchstreichen.** „Alt“ markieren und durchstreichen. Markdown
  zeigt `~~Alt~~` und der Rückwechsel erhält die Durchstreichung.
- [x] **35 · Monospace.** `run()` über das Werkzeug und getrennt per
  Backticks formatieren. Beim Rückwechsel steht der Ausdruck in
  Festbreitenschrift und bleibt Teil des Fließtexts.
- [ ] **36 · Formatierung entfernen.** `Eins Zwei Drei` gemeinsam formatieren,
  nur „Zwei“ markieren und „Formatierung entfernen“ wählen.
  Nur „Zwei“ verliert die Zeichenformatierung. Markdown und Vorschau zeigen
  dieselbe Auswahlgrenze.
- [ ] **37 · Rückgängig.** In „Formatiert“ ein Wort ergänzen und den
  letzten Schritt per Werkzeug zurücknehmen. Das frühere Ergebnis und der
  Zähler stimmen. Danach separat per Tastatur wiederholen.
- [ ] **38 · Wiederholen.** Die rückgängig gemachte Eingabe per Werkzeug
  und separat per Tastatur wiederherstellen. Der Text erscheint einmal.
- [x] **39 · Markdown-Undo.** In Markdown einen Text ändern und mit den
  gewohnten Tastaturbefehlen der TextArea rückgängig machen und wiederholen.
  Beim Wechsel zeigt „Formatiert“ den jeweils aktuellen Entwurf.
- [x] **40 · Aufzählung.** Zwei Einträge mit dem Werkzeug und getrennt
  mit `- ` und `* ` erzeugen. Inhalte und Listenart bleiben erhalten.
- [x] **41 · Nummerierung.** Zwei Einträge mit dem Werkzeug und getrennt
  mit `1. ` erzeugen. Reihenfolge und Nummerierung bleiben erhalten.
- [ ] **42 · Verschachtelte Liste.** Einen Eintrag innerhalb einer Liste
  einrücken und wieder ausrücken. In Markdown und nach dem Rückwechsel stimmt
  die Verschachtelung. Nebenstehende Einträge sind unverändert.
- [x] **43 · Blockzitat.** „Antwort des Supports“ per Zitatwerkzeug und
  getrennt mit `> ` als Zitat setzen. Unterhalb einen normalen Absatz ergänzen.
  Zitat und Folgeabsatz bleiben getrennt.
- [x] **44 · Linksbündig.** Den mittig ausgerichteten Absatz „Status“ über
  das Werkzeug links ausrichten. Nach zweimaligem Wechsel bleibt er links.
- [ ] **45 · Zentriert.** Nur „Status“ aus zwei Absätzen zentrieren.
  In Markdown bearbeiten und prüfen, dass seine Ausrichtung erhalten bleibt.
- [ ] **46 · Rechtsbündig.** Den zweiten Absatz rechts ausrichten und
  anschließend in Markdown ändern. Beide Absatzgrenzen und die rechte
  Ausrichtung bleiben nach dem Wechsel erhalten.
- [ ] **47 · Bearbeitung per Tastatur.** Strg+B, Strg+I und Strg+U je
  einzeln auf eine Auswahl anwenden. Strg+A wählt den Editorinhalt.
  Alt+F10 fokussiert die Werkzeugleiste. Die Tastenfolgen mit der
  lokalisierten Hilfe abgleichen.
- [ ] **48 · Tastaturhilfe am Ende.** Alt+0 in beiden Schreibansichten
  auslösen. Dasselbe Seitenpanel öffnet und scrollt zur Tastaturhilfe am Ende.
  Ein späteres Öffnen über das Info-Symbol beginnt wieder oben.
- [x] **49 · Weitere Tastaturwege.** Strg+K öffnet in „Formatiert“ den
  Linkdialog. Strg+Umschalt+F maximiert und verkleinert gemäß Feldhilfe.
  Das Verkleinern lässt Entwurf und aktiven Modus bestehen.

## 50–73 · Links, Code und Tabellen einzeln

- [x] **50 · Weblink im Dialog.** `https://example.org` und den Anzeigetext
  „Dokumentation“ eintragen. Der sichtbare Text und das Linkziel stimmen auch
  nach einem Wechsel und in der Vorschau überein.
- [ ] **51 · Linkdialog bedienen.** Platzhalter, feldweises Löschen, Speichern,
  Abbrechen und Schließen prüfen. Löschen betrifft das jeweilige Eingabefeld.
  Abbrechen und Schließen übernehmen keine Änderungen.
- [x] **52 · Link bearbeiten und entfernen.** Den Weblink erneut öffnen,
  Ziel und Text ändern, wechseln und den Link entfernen. Der geänderte
  Anzeigetext bleibt danach als Klartext stehen.
- [x] **53 · Ticketlink im Dialog.** Die Nummer des Testtickets mit
  vorangestellter Raute eingeben. Das Ziel bleibt nach dem Wechsel der
  erwartete Ticketverweis.
- [x] **54 · Ticket-Kurzform.** Die Form `[#10001]` mit der tatsächlichen
  Testticketnummer tippen. Die schließende Klammer vervollständigt den Link.
  Der Text hinter dem Link lässt sich ohne Linkformatierung fortsetzen.
- [ ] **55 · Ticketlink mit eigener Beschriftung.** `[Details](#10001)`
  mit der Testticketnummer in beide Ansichten eingeben. „Details“ und
  das Ticketziel bleiben nach dem Wechsel erhalten.
- [x] **56 · Weblink mit eigener Beschriftung.** `[Website](https://example.org)`
  in beide Ansichten eingeben. Direkt nach dem Link weiterschreiben. Nur
  „Website“ ist verlinkt. Die Texteingabe bleibt normal bedienbar.
- [ ] **57 · Link aus der Vorschau.** Das Ziel eines Links in der Vorschau
  prüfen. Ein entsprechend berechtigtes Testkonto kann im geprüften
  Ticketkontext zum vorgesehenen Testticket navigieren.
- [ ] **58 · Codeblock ohne Sprache tippen.** Drei Backticks und Enter,
  zwei Codezeilen sowie drei Backticks auf einer neuen Zeile und Enter
  eingeben. Der Code bleibt im Block und der Cursor landet im Folgeabsatz.
- [x] **59 · Codeblock mit Sprache tippen.** Drei Backticks mit `java`
  und Enter eingeben. Eine eingerückte Zeile ergänzen und den Block
  schließen. Markdown zeigt den Block mit Sprachkennung. Nach dem
  Rückwechsel stimmen Sprache, Umbrüche und Einrückung.
- [x] **60 · Sprachalias und unbekannte Sprache.** Einen Block mit `js`
  und getrennt mit einer unbekannten Kennung eingeben. Der Alias wird
  entsprechend der Anwendung aufgelöst. Unbekannte Kennungen verlieren
  keinen Code und erzeugen einen lesbaren Block.
- [ ] **61 · Vollständigen Codeblock einfügen.** Einen Block mit Start-
  und Schlusszeile, zwei eingerückten Zeilen und einer Leerzeile einfügen.
  Auch nach Vorschau und Rückkehr lassen sich Zeilen und Einrückung bearbeiten.
- [ ] **62 · Code in Markdown bearbeiten.** Einen Block von Hand schreiben,
  im formatierten Modus öffnen, in Markdown eine Zeile ergänzen und zurück
  wechseln. Codezeichen wie Sternchen, Raute und spitze Klammern bleiben
  wörtlicher Code.
- [ ] **63 · Unvollständigen Block weiterbearbeiten.** In „Formatiert“ einen
  unvollständigen Block aus der Zwischenablage einsetzen und in Markdown
  einen Entwurf mit geöffnetem Codeblock bearbeiten. Das jeweilige
  Parser-Verhalten festhalten. Inhalt darf beim Wechsel nicht verschwinden.
- [ ] **64 · Tabelle im Raster einfügen.** Eine Tabelle mit zwei Zeilen
  und drei Spalten erstellen und alle Zellen beschriften. Reihenfolge und
  Anzahl bleiben nach Wechsel und Rückwechsel erhalten.
- [ ] **65 · Einfache Tabelle in Markdown.** Eine Markdown-Tabelle mit
  Kopfzeile, drei Spalten und dem Zeichen `|` in einem Zelltext eingeben.
  Das Zeichen bleibt im Zelltext. Der Rückwechsel erhält Kopf und Zellen.
- [ ] **66 · Zeilen einfügen und löschen.** Vor und nach einer beschrifteten
  Tabellenzeile eine Zeile einsetzen. Anschließend eine der neuen Zeilen
  löschen und die Reihenfolge der restlichen Zeilen prüfen.
- [ ] **67 · Spalten einfügen und löschen.** Vor und nach einer beschrifteten
  Spalte je eine Spalte einsetzen. Eine neue Spalte löschen. Nach dem
  Wechsel stimmen Positionen und verbleibende Zelltexte.
- [x] **68 · Zellen verbinden und teilen.** Zwei Zellen verbinden, wechseln
  und die Verbindung prüfen. Danach teilen und erneut wechseln. Struktur
  und verbleibende Zellinhalte entsprechen dem jeweiligen Zustand.
- [ ] **69 · Tabellen- und Zeileneigenschaften.** Die im Menü verfügbaren
  Eigenschaften an einer bekannten Tabelle einzeln durchgehen. Pro
  angebotenem Wert prüfen, ob er übernommen und beim Wechsel erhalten
  wird. Reine Editor-Darstellung und nachweisbare Konvertierungsgrenzen
  am Schritt dokumentieren.
  - [ ] 69a · Tabelleneigenschaften öffnen, einen angebotenen Wert ändern,
    übernehmen und nach dem Rückwechsel prüfen. Verfügbare Felder einzeln
    am Schritt vermerken.
  - [ ] 69b · Zeileneigenschaften auf dieselbe Weise prüfen. Die Änderung
    der ausgewählten Zeile zuordnen.
- [ ] **70 · Zelleigenschaften.** Die angebotenen Zelltypen und
  Zelleigenschaften prüfen, einschließlich Kopfzelle, soweit verfügbar.
  Zellrollen, Zelltexte und beibehaltene Eigenschaften anschließend
  in der formatierten Ansicht und Vorschau kontrollieren.
- [ ] **71 · Zeilen und Spalten kopieren oder verschieben.** Alle angebotenen
  Ausschneiden-, Kopieren- und Einfügen-Aktionen für Zeilen und Spalten
  nacheinander mit beschrifteten Zellen prüfen. Die betroffenen Werte stehen
  danach in der erwarteten Reihenfolge.
  - [ ] 71a · Zeile kopieren und vor einer anderen Zeile einfügen.
  - [ ] 71b · Zeile kopieren und nach einer anderen Zeile einfügen.
  - [ ] 71c · Zeile ausschneiden und an anderer Stelle einfügen.
  - [ ] 71d · Spalte kopieren und vor einer anderen Spalte einfügen.
  - [ ] 71e · Spalte kopieren und nach einer anderen Spalte einfügen.
  - [ ] 71f · Spalte ausschneiden und an anderer Stelle einfügen.
- [x] **72 · Tabelle löschen.** Eine Tabelle zwischen zwei Absätzen über
  das Tabellenmenü löschen. Beide Absätze bleiben erhalten. Beim Wechsel
  erscheint keine leere Tabellenstruktur.
- [ ] **73 · Menüs in ihrem jeweiligen Zustand.** Absatzmenü, Tabellenraster
  sowie die Untermenüs für Zelle, Zeile und Spalte öffnen. Innerhalb und
  außerhalb einer Tabelle prüfen, welche Aktionen verfügbar sind.
  Deaktivierte Aktionen sind erkennbar und bleiben ohne Wirkung.

## 74–86 · Einen Entwurf schrittweise erweitern

Den Entwurf aus dem jeweils vorherigen Schritt übernehmen. Nach jeder
Erweiterung in beide Richtungen wechseln. Den erwarteten Markdown-Quelltext
um die neue Änderung fortschreiben und vollständig vergleichen. Auch die
bisherigen Inhalte, Formatierungen und Positionen erneut prüfen. Die Reihe
normal und maximiert durchgehen.

- [ ] **74 · Grundentwurf.** Überschrift 2 „Wartung“, darunter zwei Absätze
  mit einem harten Umbruch und einer bewusst freien Zeile anlegen.
- [ ] **75 · Zeichenformate ergänzen.** Im ersten Absatz einzelne Wörter
  fett, kursiv, unterstrichen und durchgestrichen setzen. Ein Wort
  in Markdown editieren und alle Formatgrenzen vergleichen.
- [ ] **76 · Monospace ergänzen.** `run()` im ersten Absatz als Monospace
  einfügen. Der Ausdruck und die benachbarten Zeichenformate bleiben erhalten.
- [ ] **77 · Liste ergänzen.** Eine nummerierte Liste mit eingerückter
  Aufzählung anhängen. Einen Listeneintrag in Markdown ergänzen. Die neue
  Position und die beiden Listenebenen stimmen.
- [ ] **78 · Tabelle ergänzen.** Eine Tabelle mit drei beschrifteten
  Spalten anhängen. Alle Spalten sind erreichbar, ebenso die rechten
  Kopfaktionen und das Lösch-X.
- [ ] **79 · Zitat in der Tabelle ergänzen.** In einer Zelle ein Zitat mit
  zwei Zeilen einfügen. Nach dem Wechsel bleibt das Zitat in derselben Zelle.
  Falls das verwendete Werkzeug diese Verschachtelung begrenzt, die konkrete
  Grenze und den möglichen Eingabeweg am Schritt festhalten.
- [ ] **80 · Zitat ausrichten.** Das Zitat der Reihe nach links, mittig
  und rechts ausrichten. Nach jeder Ausrichtung hin- und zurückwechseln.
  Benachbarte Zellen und ihre Ausrichtung bleiben erhalten.
- [ ] **81 · Links im Zitat ergänzen.** Im Zitat einen Weblink sowie einen
  beschrifteten Ticketverweis einfügen. Texte, Ziele, Zitat, Zellzuordnung
  und Ausrichtung nach dem Rückwechsel prüfen.
- [ ] **82 · Verbundene Zellen ergänzen.** Zwei andere Zellen verbinden.
  Die Verbindung bleibt erhalten, ebenso der Inhalt der Zelle mit dem Zitat.
- [ ] **83 · Codeblock ergänzen.** Unter der Tabelle einen Java-Codeblock
  mit Leerzeile und Einrückung hinzufügen. Zwischen Block und Tabelle
  einen Klartextsatz schreiben. Markdown und Rückwechsel trennen die Inhalte.
- [ ] **84 · Selektiv entformatieren.** Im ersten Absatz ein formatiertes
  Wort entformatieren, in Markdown den Listentext ändern und in
  „Formatiert“ einen neuen Satz ergänzen. Nur die gewählten Stellen ändern sich.
- [ ] **85 · Vollbild und Rückweg im langen Entwurf.** Normal vergrößern,
  maximieren, in Markdown am Ende eine Zeile ergänzen, zum Anfang scrollen,
  die Feldhilfe öffnen und schließen, zurückwechseln und verkleinern.
  Die manuelle Höhe und der gesamte Entwurf bleiben erhalten.
- [ ] **86 · Vorschau und Rückkehr.** Die Vorschau direkt nach einer
  Markdown-Änderung öffnen. Formatierung, Tabellenstruktur, Links und
  Codeblock kontrollieren. Zu „Zurück“ wechseln, in „Formatiert“ weiter
  bearbeiten und erneut prüfen. Die Vorschau zeigt den jüngsten Stand.

## 87–95 · Weitere Eingabestellen und Abschluss

- [ ] **87 · Mitteilung in der Anwendung.** Eine Testmitteilung an das
  isolierte Empfängerkonto senden. Sie dort öffnen und den zusammengesetzten
  Inhalt prüfen, einschließlich auswählbarer Linktexte und lesbarer Tabelle.
- [x] **88 · Anfrage erstellen.** Im Wiederherstellungsdialog in beiden
  Ansichten schreiben, einen Ausschnitt mit Formatierung und Code übernehmen
  und die Grenze von 2000 Zeichen prüfen. Die gültige Testanfrage öffnen
  und den gespeicherten Text ansehen.
- [ ] **89 · Anfrage im Portal beantworten.** Eine Antwort mit Zitat,
  Zeilenumbruch und Ticketverweis schreiben. Modi und Vollbild wechseln
  und die Antwort im Verlauf prüfen. Zwischen zwei Anfragen mit gleichem
  gespeicherten Entwurf wechseln. Abweichende Markdown-Schreibweisen
  oder ein ungültiger Eingabestand dürfen dabei nicht in die andere
  Anfrage übernommen werden.
- [x] **90 · Ticket in der Administration beantworten.** Im Admin-Ticketsystem
  eine Antwort mit eigenem Linktext und Tabelleninhalt schreiben, den Entwurf
  nach Moduswechsel und Verkleinern senden und im Verlauf kontrollieren.
- [ ] **91 · Sprachwechsel mit Entwurf.** Einen begonnenen Entwurf bei
  Sprachwechsel auf DE und EN prüfen. Entwurf und angebotene Aktionen bleiben
  nutzbar. Tabs, Feldhilfe, Linkdialog, Platzhalter und zugängliche Namen
  passen zur Sprache.
- [x] **92 · Abschließender Playwright-Lauf.** Die temporären Fälle in DE
  und EN am selben Anwendungsstand ausführen. Offene oder reproduzierbar
  fehlerhafte Schritte am jeweiligen Häkchen dokumentieren. Erst bei
  erfolgreichem Nachtest weiter zur Bereinigung.
- [x] **93 · Temporäre Playwright-Fälle entfernen.** Nur die für diese Arbeit
  angelegten Testdateien, Helfer und Runner-Einträge nach dem erfolgreichen
  Nachtest entfernen. Den endgültigen Stand anhand der markierten Dateien
  und des Git-Diffs auf temporäre Testreste prüfen.
- [x] **94 · Dauerhafte Browserabdeckung auswählen.** Nach dem Nachtest mit
  der vorhandenen Abdeckung abgleichen und im
  [Editor-Eintrag im Testbedarf](../testbedarf.md#browser-tests) wenige
  repräsentative Abläufe vormerken. Richtwert sind drei Fälle. Bestehende
  Fälle bei passender Abdeckung bevorzugt erweitern.
  - **Einfach.** Einen kurzen Satz formatieren, den erwarteten Markdown-Text
    prüfen, dort ändern und die Änderung nach dem Rückwechsel kontrollieren.
  - **Mittel.** Eine Ticketantwort mit Link, Liste und Umbruch in beiden
    Ansichten bearbeiten. Auf schmalem Bildschirm Feldhilfe und Moduswechsel
    im Vollbild prüfen. Die Antwort senden und im Verlauf kontrollieren.
  - **Umfassend.** Eine Mitteilung mit Tabelle, Zitat, Link und Codeblock
    beginnen, in Markdown bearbeiten, im Vollbild weiterführen und wieder
    verkleinern. In der Vorschau Struktur, Inhalt und Linkziele prüfen.
- [x] **95 · Zur Abnahme übergeben.** Ergebnisse, überprüfte Breiten,
  verbleibende technische Grenzen und relevante Belege im aktiven Plan
  kurz festhalten. Bei einer Unterbrechung den nächsten offenen Schritt
  und den Grund im Status oben eintragen.
