# Bilder im Editor

Teil der [nächsten Umsetzung](editor-und-cosmos-folgearbeiten.md#1-bilder-im-editor).
Stand **Umgesetzt, gemeinsame Sichtung offen**. Die
vorhandenen Editoransichten akzeptieren Bildanhänge und die Zwischenablage.
Vorschau, Posteingang, Versandhistorie und Ticketverlauf zeigen Bilder
entsprechend der Leserechte. Gezielte JUnit- und H2-Tests prüfen die
Bildgrenzen sowie Entwurfszuordnung, Veröffentlichung, Rollback, Zugriff
und Löschung. Unter „Uploads“ sind beide Bildgrößenlimits getrennt
von 1 bis 100 MB konfigurierbar. Der Standardwert beträgt jeweils 5 MB.
Dateigrößen erscheinen in B, kB oder MB. Die App rechnet wie der Windows-Explorer
in 1.024er-Schritten. Ein MB entspricht 1.048.576 Bytes.
Weitere Prüfungen stehen im [Prüfablauf](#prüfablauf-nach-der-umsetzung).
Basis ist der gemeinsame Editor für „Formatiert“ und „Markdown“.

## Sammelliste zur Sichtung

### Sammelticket aus der Sichtung am 27.11.2026

**Stand** · Umsetzung freigegeben. Die gemeinsame Sichtung der Ergebnisse steht aus.

1. **Bildgrößen-Overlay.** Der bisherige Stand vor der Prozenteingabe zeigte
   „Klein“, „Mittel“ und „Groß“ in einer Zeile. In der Skizze umrahmen ein
   sichtbarer Rand mit Rundung und eine Trennlinie die zweigeteilte Anordnung.
   Die Skizze zeigt das Prozentfeld rechts neben der Beschriftung und den
   Regler darunter. Im aktuellen Screenshot stehen Regler und Feld in
   derselben Zeile, die Ecken wirken kantig und die mittlere Trennlinie ist
   kaum erkennbar. Die Grundfläche hat in beiden Bildern die Cosmos-Farbe
   `#080E1B`.
   **Ausgewählt:** Die [überarbeitete Stitch-Variante A](https://stitch.google.com/projects/8558999063336259907?node-id=2f4e6542f3f84a4eaac19f65e94c066c)
   mit dezent gerundetem Außenrahmen und sichtbarer eingerückter Trennlinie
   umsetzen. Die obere Buttonreihe und der Bereich „Bildgröße“ sind gleich
   breit, mittig ausgerichtet und schließen links und rechts bündig ab.
   „Benutzerdefiniert“ passt vollständig in seinen Button. Unter der
   Trennlinie stehen „Bildgröße“ links und das Prozentfeld rechts. Der
   Regler läuft darunter über die volle innere Breite.
   Zum Vergleich stehen [Variante B](https://stitch.google.com/projects/8558999063336259907?node-id=215be831dc5143969c41fd348ac5858c)
   und [Variante C](https://stitch.google.com/projects/8558999063336259907?node-id=f7fa2e13661f432bb59139b52ef99e2a)
   weiterhin zur Sichtung bereit.
   **Stand** · Das Bildgrößen-Overlay verwendet vier voll lesbare Cosmos-Segmente.
   Auf sehr schmalen Bildschirmen stehen sie in zwei Reihen. Das Prozentfeld hat
   einen sichtbaren Eingaberahmen, eine verknüpfte Feldbeschriftung und einen
   eigenen Fokus. Die Breite des Editors begrenzt das Overlay. Die
   Browser-Sichtung in DE und EN hat bei 1440 und 360 px den Fokus am Prozentfeld,
   die vollständigen Beschriftungen und den Wechsel zwischen frei eingegebener
   Größe und Preset bestätigt. Gemeinsame Sichtung offen.
2. **Editorhöhe beim Scrollen im Vollbild.** Unter Admin → Benachrichtigungen
   den Editor maximieren und auf der Seite in Richtung „Eigene gesendete
   Benachrichtigungen“ scrollen. Dabei schrumpft laut Sichtung die Schreibfläche.
   Die Schreibfläche soll ihre Höhe beim Scrollen behalten, auch wenn die
   obere Werkzeugleiste mit „Minimieren“ aus dem sichtbaren Bereich scrollt.
   Das bereits geprüfte Verhalten beim Aufklappen der Anhänge als Vergleich
   mitführen.
   **Stand** · Die Höhe der Schreibfläche wird getrennt vom sichtbaren
   Ausschnitt gehalten. Ein Frontendtest prüft das Scrollen.
3. **Hinweis im Dialog „Freigabe beantragen“.** Den Hinweis zur Bearbeitung
   durch die Administration und zur späteren Benachrichtigung in die übliche
   gerahmte Cosmos-Infobox mit eigener Hintergrundfläche setzen. Als Referenz
   dient die Infobox der manuellen Bereinigung.
   **Stand** · Der Hinweis verwendet die gerahmte Cosmos-Infobox.
4. **Kürzere Benutzerzahl im Bereinigungsverlauf.** Bei zwei ausgewählten
   Konten „2 Benutzer“ anzeigen. Für andere Mehrfachauswahlen dieselbe kurze
   Form mit der jeweiligen Zahl verwenden. Die Darstellung des Badges
   „Sofortbereinigung“ auf dem Desktop bei üblichen Tabellenbreiten mitprüfen.
   **Stand** · Kurze Benutzerzahl umgesetzt. Sichtung des Badges offen.
5. **Benutzerauslöser bündig in der Tabelle.** In der Spalte „Benutzer“ den
   zusätzlichen linken Einzug des anklickbaren Textes für ein Konto, mehrere
   und alle Konten entfernen. Der Text beginnt bündig am üblichen Zellrand.
   Der Geltungsbereich ist die Tabelle des Upload-Bereinigungsverlaufs.
   **Stand** · Die drei Auslöser verwenden die bündige Tabellenregel.
6. **Nachrichtenverlauf im Ticketsystem harmonisieren.** Stitch anhand des
   Screenshots um eine Designkritik und drei unterscheidbare Vorschläge mit
   den bestehenden Cosmos-Farben bitten. Prüfen lassen, wie Sprechblasen,
   Sicherheitshinweis, Ticketverweis und Anhangsleiste bei weniger optischer
   Verschachtelung zusammenpassen. Öffentliche Antworten, interne Vermerke
   und Systemereignisse sollen auf Anhieb unterscheidbar bleiben. Die
   Vorschläge gemeinsam sichten.
   **Stand** · Variante A aus dem
   [Stitch-Vergleich](https://stitch.google.com/projects/8558999063336259907?node-id=5da2941054b44658a30d1697f407e71f)
   ist ausgewählt und im Verlauf für Administration und Antragsteller
   umgesetzt. Die Anhangszeile sitzt in der Sprechblase und zeigt „Anhänge“
   mit Mittelpunkt und weißer Zahl. Kompakte Dateizeilen öffnen die bestehende
   Ansicht mit Info und Download. Beide Rollen bei 1440 und 360 px in DE und EN
   geprüft. Beim anschließenden Feinschliff richtet sich die Breite der
   Sprechblase schon vor dem Öffnen nach dem Platzbedarf ihrer Dateizeilen, begrenzt
   durch den verfügbaren Raum im Verlauf. Die Breite setzt Space M zwischen
   dem Dateinamen und dem Download-Button an. Die Größenbegrenzung für
   Containerabfragen gilt nur im Editor. Passt der Name nicht in eine Zeile,
   stehen zwei Zeilen bereit, bei Überlänge mit Auslassungspunkten. Der volle
   Dateiname ist über die Bild- oder Dateiansicht unter „Info“ abrufbar.
   Gemeinsame Sichtung offen.
7. **Editor-Werkzeugleiste nach Variante A „Drei Punkte“.** Die ausgewählte
   Cosmos-Skizze für Desktop, Tablet und Smartphone umsetzen. Häufige
   Formatierungen und die Editoraktionen bleiben direkt erreichbar. Aufzählung,
   Nummerierung, Link, Tabelle, Code und Zitat stehen im Drei-Punkte-Menü
   „Weitere Formatierungen“. Werkzeugleiste und Schreibfläche nach der
   Skizze farblich voneinander absetzen.
   **Stand** · Das native Drei-Punkte-Menü enthält die zusätzlichen Werkzeuge
   für die formatierte und die Markdown-Ansicht. Die Werkzeugleiste hat eine
   eigene dunkle Cosmos-Fläche. Editor-Menüs, Untermenüs und die Fußleiste
   verwenden dieselbe Fläche. Die Browser-Sichtung in DE und EN hat die
   Flächenfarbe und vollständige Sichtbarkeit von Absatzmenü, Drei-Punkte-Menü,
   Tabellenmenü und Einfügeraster bei 1440 und 360 px bestätigt.
   Das Absatzmenü belegt in beiden Modi dieselbe Breite, damit die restlichen
   Werkzeuge beim Umschalten an ihrer Position bleiben. Das Drei-Punkte-Menü
   öffnet sich nach links innerhalb der Editorbreite. Bei Maus und Touch
   bleibt der Fokus am Auslöser. Gemeinsame Sichtung offen.
8. **Überschriften, Texte und Aktionen der Notifications abstimmen.** Die
   [appweite Übersicht](sichtung-meldungen-und-metadaten.md) der global
   eingeblendeten Meldungen als Grundlage verwenden. „Erfolgreich“
   und „Fehlgeschlagen“ dort verwenden, wo sie zur Meldung passen. In allen
   anderen Fällen bei der Umsetzung eigenständig eine kurze, aussagekräftige
   Überschrift wählen. Wo der Text fehlt oder unklar ist, eigenständig eine
   Erklärung formulieren, die die Überschrift ergänzt und den konkreten
   Vorgang oder einen hilfreichen nächsten Schritt nennt. Eine Aktion ergänzen,
   wenn sie diesen Schritt direkt ermöglicht. Auch bisher titellose Meldungen
   wie bei der Ticketübernahme berücksichtigen.
   Nach der Umsetzung alle globalen Meldungen erneut eigenständig analysieren
   und die Übersicht für die Sichtung aktualisieren. Je Meldung Auslöser, Typ,
   Überschrift, Text und vorhandene Aktion erfassen.
   **Stand** · Zentrale Standardüberschriften, konkrete Texte bei Ticketaktionen
   und eine Wiederholaktion für die Ticketliste umgesetzt. Die Übersicht
   enthält 128 Einträge.
9. **Werkzeugleisten im Vollbild · Entscheidung getroffen.** Die oberen
   Werkzeugleisten einschließlich „Minimieren“ dürfen beim Scrollen aus dem
   sichtbaren Bereich wandern und sind durch Hochscrollen wieder erreichbar.
   Die Schreibfläche behält dabei ihre Höhe gemäß Punkt 2.
10. **Dateisymbol bei geöffneter Info vollständig anzeigen.** In der
    Versandvorschau eine Datei öffnen und in einem schmalen Fenster „Info“
    aufklappen. Bei der Browser-Erkundung verdeckte die Info einen Teil des
    großen Dateisymbols. Das Symbol soll bei geöffneter Info vollständig
    sichtbar bleiben.
    **Stand** · Bei Dateien öffnet die begrenzte Info oberhalb der
    Werkzeugleiste. Die Darstellung auf schmalen Fenstern ist zur Sichtung offen.

    Beide Beobachtungen stammen aus dem [Prüfstand](../status.md).
11. **Codeblöcke in der echten Vorschau sichten.** Für jede unterstützte
    Code-Art einen realistischen, syntaktisch gültigen Ausschnitt vorbereiten
    und einen Screenshot aus der Versandvorschau der Anwendung zeigen.
    Berücksichtigen: HTML/XML, JavaScript, CSS, PHP, Ruby, Python, Java, C,
    C# und C++. Einen Codeblock ohne Sprachangabe als Vergleich aufnehmen.
    Pro Beispiel typische Syntax, Einrückungen und mehrere Zeilen verwenden.
    Anhand der Screenshots pro Sprache Lesbarkeit, Syntaxfarben und Darstellung
    vergleichen und festhalten, wo eine Anpassung sinnvoll wäre.
    **Stand** · Zwölf Screenshots aus der echten Versandvorschau liegen vor.
    Beide Sprachläufe bestanden auf demselben Anwendungsimage. Die Beispiele
    behalten ihre Einrückungen. Nach der ersten Sichtung wurden die neutralen
    Zeichen auf Weiß und Kommentare auf hellen Cosmos-Text umgestellt.
    CSS-Selektoren erhalten den blauen Akzent. Die Belegbilder zeigen alle
    zwölf Beispiele vor und nach der Farbänderung. Die Syntaxfarben sind abgenommen.

### Offene Punkte für die nächste Abarbeitung

Zusammengehörige Änderungen erhalten jeweils einen eigenen Zwischencommit mit
deutscher Beschreibung. So lassen sich einzelne Änderungen gezielt zurücknehmen.

- [ ] **Punkt 1 · Anhangsmetadaten in Benachrichtigungen vereinheitlichen.**
  Versandvorschau, Glocken-Overlay, „Alle Benachrichtigungen“, Lesedialog und
  Versandhistorie verwenden in ihren Metadaten eine blaue Büroklammer in
  passender Größe mit der Anzahl, abgesetzt durch einen Mittelpunkt. Bei
  null entfällt die Angabe. Wo Empfänger
  dargestellt werden, genügt die anklickbare Avatargruppe. Die Anhangsliste
  trägt „Anhänge“ als Titel und startet auch in der Versandhistorie eingeklappt.
  Die Anhangsanzahl mit Limit bleibt beim Erstellen im Uploadbereich.
  **Stand:** Metadaten und eingeklappte Versandhistorie umgesetzt. 263
  gezielte JUnit-Tests und CSS-Prüfungen bestanden. Browsertests in beiden
  Sprachen bestanden. Gemeinsame Sichtung offen.
- [ ] **Punkt 2 · Gemeinsames Entwurfsbudget pro Konto.** Die Einstellung für
  die Höchstzahl offener Entwürfe wird ein konfigurierbarer Budgetfaktor.
  Die Obergrenze ergibt sich aus dem größeren Einzeldateilimit, der Höchstzahl
  Anhänge je Beitrag und dem Faktor. Den Bereich 1 bis 10 und Standardwert 3
  für den Faktor verwenden. Die Zahl der Tabs begrenzt keine Uploads. Die
  Einzeldateigröße und die Anhangsanzahl je Beitrag werden weiter geprüft.
  Bei 25 MB, zwei Anhängen und Faktor 1 müssen zwei Dateien von rund 20 MB
  in verschiedenen Tabs in das gemeinsame Budget von 50 MB passen. Viele
  kleine Entwürfe, die tatsächliche Budgetgrenze und den nächsten Upload nach
  Löschung oder Freigabe tab- und browserübergreifend prüfen.
  **Stand:** Faktor und gemeinsames Bytebudget umgesetzt. 274 gezielte
  JUnit-Prüfungen und `EDITOR-10` in beiden Sprachen bestanden. Zwei Tabs
  mit je 20 MB bei 50 MB Budget sowie die genaue Bytegrenze in Chromium
  und Edge sind geprüft. Gemeinsame Sichtung offen.
- [ ] **Punkt 3 · Globale Meldungen vollständig erfassen.** Die vorhandene
  [Übersicht](sichtung-meldungen-und-metadaten.md) auf alle Meldungen erweitern.
  Je Stelle Auslöser, Typ, Überschrift und Text aufführen. Meldungen ohne
  Überschrift markieren, etwa bei der Ticketübernahme, und je Fall einen
  begründeten Vorschlag machen. Änderungen an Texten danach gemeinsam festlegen.
  **Stand:** Appweite Übersicht mit Quellstellen und Empfehlungen erstellt.
  Die Entscheidung zu Überschriften, Texten und Aktionen steht in der
  [Sammelliste zur Sichtung](#sammelliste-zur-sichtung).
- [ ] **Punkt 4 · Mehrfachauswahl und Benutzeranzeige im Bereinigungsverlauf.**
  Ein Klick außerhalb der Mehrfachauswahl innerhalb des Dialogs schließt nur
  die Liste und erhält die Auswahl. Im Verlauf erscheint bei einem Konto der
  unterstrichene Name bündig ohne reservierten Iconplatz. Der Klick öffnet
  die Kontoinfos und bei einem Antrag den zugehörigen Ticketlink. „Alle Benutzer“
  und „Mehrere Benutzer“ öffnen die passende Liste im Stil der Empfängervorschau.
  **Stand:** Dialog und Verlaufslisten umgesetzt. Die gezielte Persistenzsuite
  mit 94 Fällen und die CSS-Prüfungen bestanden. Die explizite Kontoauswahl wird
  im aktuellen H2-Schema gespeichert. Die Mehrfachauswahl ist in beiden
  Sprachen geprüft. Der Browser-Gegencheck für ein Konto und alle Konten
  zeigt jeweils die passenden Details. Gemeinsame Sichtung offen.
- [ ] **Punkt 5 · MB-Feldhilfen vereinheitlichen.** Die Größenumrechnung als
  eigenen kurzen Absatz im Erklärungstext formulieren. „1 MB entspricht hier
  1.048.576 Byte.“ Eingaberegeln und Wertebereich separat aufführen.
  **Stand:** In allen drei MB-Feldern umgesetzt. Die 75 Konfigurationstests
  bestanden. Sichtung offen.
- [ ] **Punkt 6 · Kompakte Anhangsansichten und gemeinsame Dateiansicht.**
  Die abgestimmte Variante C in den Ticketverlauf für Administration und
  Antragsteller übernehmen. Die kompakten Anhänge in den Lese- und
  Vorschauansichten der Benachrichtigungen darauf abstimmen. Im Ticket hebt sich
  der Anhangskopf in beiden Rollen von der Sprechblase und dem Chat-Hintergrund ab.
  Eine Bildminiatur öffnet das Bild groß. PDF, ZIP und TXT öffnen dieselbe
  rahmenlose Ansicht mit Dateityp-Icon und Dateinamen. Oben stehen Info,
  Download und Schließen. Info zeigt den Dateinamen, die vorhandene Beschreibung
  beziehungsweise den Alternativtext und den Uploadzeitpunkt. Die ausführlichen
  Anhangszeilen im Entwurf bleiben für die Bearbeitung erhalten.
  **Stand:** Kompakte Zeilen und gemeinsame Ansicht mit Info und Download
  umgesetzt. 196 gezielte JUnit-Tests und die CSS-Prüfungen bestanden.
  In der Versandvorschau ließ sich die Dateiansicht bei 320, 390 und 820 px
  per Tastatur öffnen. Escape schließt zuerst den Infobereich. Dieser
  überdeckt bei schmalem Fenster einen Teil des großen Dateisymbols.
  Der Download lässt die Dateiansicht geöffnet. Browser-Nachtests in
  beiden Sprachen bestanden. Gemeinsame Sichtung offen.
- [ ] **Punkt 7 · Bildgröße im Editor frei einstellen.** Im bestehenden
  Größen-Popover die Auswahl „Klein“, „Mittel“, „Groß“ und „Benutzerdefiniert“
  ausrichten. Darunter folgen eine eingerückte Trennlinie und der Regler mit
  Eingabefeld für 1,0 bis 100,0 %. Das Seitenverhältnis bleibt erhalten. Wenn
  der eingegebene Wert genau einer Vorgabe entspricht, wird diese aktiv.
  Bildgröße in beiden Schreibansichten sowie in Vorschau und gesendetem Text prüfen.
  **Stand:** Regler und Eingabefeld im bestehenden Overlay ergänzt. Klein,
  Mittel und Groß entsprechen 25, 50 und 100 %. 43 Text- und Markdown-Tests
  sowie die Browser-Nachtests in beiden Sprachen bestanden. Bei 320, 390
  und 1280 px waren Eingabefeld und Tastaturregler bedienbar. Die Probe
  umfasste 1, 25, 99,9 und 100 % sowie einen abgewiesenen Wert von 0 %.
- [ ] **Punkt 8 · Drei Stitch-Entwürfe für die Editor-Werkzeugleiste.**
  Von der aktuellen Ansicht und den vorhandenen Cosmos-Farben ausgehen.
  In drei Varianten Werkzeugleiste und Schreibfläche farblich absetzen und
  die Anordnung der Werkzeuge verbessern. Eine Variante zeigt häufige Aktionen
  direkt und bündelt seltenere unter „Weitere Formatierungen“. Desktop, Tablet
  und Smartphone in den Entwürfen abbilden. Die gemeinsame Sichtung erfolgt am PC.
  **Stand:** Drei Desktop-Varianten und Vergleichsentwürfe für Tablet und
  Smartphone liegen in Stitch. Die Skizzen zeigen die Anordnung der
  Werkzeuge. Zusätzlich lassen sich die drei Varianten auf einer lokalen
  HTML-Seite mit der originalen Cosmos-Palette und Inter vergleichen.
  Für die spätere Übernahme ist Variante A „Drei Punkte“ ausgewählt, siehe
  [Sammelliste zur Sichtung](#sammelliste-zur-sichtung).
  [Desktop A](https://stitch.google.com/projects/8558999063336259907?node-id=8217343231090434844)
  · [Desktop B](https://stitch.google.com/projects/8558999063336259907?node-id=5858982876981900430)
  · [Desktop C](https://stitch.google.com/projects/8558999063336259907?node-id=5222664265521205840)
  · [Tablet](https://stitch.google.com/projects/8558999063336259907?node-id=35801a53767840f08004ef7b470a3043)
  · [Smartphone](https://stitch.google.com/projects/8558999063336259907?node-id=3e2f3b2009ff44b2a8bd53fec636a534)
- [ ] **Punkt 9 · Entwurf nach Neuladen fortsetzen.** In derselben Anmeldung und im
  selben Tab eine Benachrichtigung mit Titel, formatiertem Text, Empfängern
  und Anhängen verfassen. Nach F5 soll der vollständige Entwurf wieder
  bearbeitbar sein. Eine zuvor geprüfte Vorschau wird vor dem Versand erneut
  geprüft. Bei Ticketantworten müssen Text, Anhänge und Antwortmodus dem
  richtigen Vorgang zugeordnet bleiben. Parallele Tabs dürfen sich dabei
  keine Entwürfe überschreiben. Fehlende Wiederherstellung gezielt ergänzen.
  **Stand:** Formulardaten bleiben in der Sitzung und sind über die Kennung
  des jeweiligen Tab-Entwurfs wieder erreichbar. Die 188 UI-Tests bestanden.
  Die Browserfälle für Benachrichtigung, Ticketantwort mit internem Vermerk
  und doppelten Reload sind in beiden Sprachen bestanden.
- [ ] **Punkt 10 · Zwischenablage aus OnlyOffice, PDF und Notepad++ prüfen.** Aus einem
  OnlyOffice-Beispieldokument eine nummerierte Liste mit Link und
  Hervorhebungen kopieren. Reihenfolge, Linkziel und unterstützte Formatierung
  sollen im Editor und in der Vorschau erhalten bleiben. Bei markiertem Text
  aus einer selbst erzeugten PDF auf Vollständigkeit und lesbare Umbrüche
  achten. Aus Notepad++ einen mehrzeiligen Text mit Einrückungen kopieren und
  seine Zeilenstruktur prüfen. Konkrete Abweichungen nachstellen und beheben.
  **Stand:** Im isolierten Chromium sind eine formatierte Liste mit Link,
  Text mit Umbrüchen aus einer erzeugten PDF und die Klartextvariante mit
  Einrückungen über das Zwischenablageereignis geprüft. Der Wechsel nach
  Markdown und die Vorschau funktionierten. Der Editor stellt Tabs im
  formatierten Text als Abstände dar. OnlyOffice und Notepad++ waren durch
  simulierte Zwischenablageinhalte vertreten.
- [ ] **Punkt 11 · Schreibfläche im Vollbild stabil halten.** Zur Umsetzung
  freigegeben. Die Änderung erhält einen eigenen Zwischencommit.
  Die eingeklappte Anhangszeile darf Platz unter dem Editor belegen. Beim
  Öffnen zieht die aktuelle Berechnung die gesamte Anhangshöhe ab und
  verkleinert dadurch die Schreibfläche. Als Lösung soll der ausgeklappte
  Inhalt unterhalb der unverändert großen Schreibfläche im selben
  Vollbildbereich per Scrollen erreichbar sein. Der Entwurf
  und die Schreibposition bleiben beim Wechsel zwischen Editor und Anhängen
  erhalten. In Benachrichtigungen, Admin-Tickets und Anfragen mit vorhandenen
  und währenddessen hinzugefügten Anhängen prüfen. Auf Desktop, Tablet und
  Smartphone die Höhe der Schreibfläche bei gleicher Fenstergröße vor und
  nach dem Aufklappen sowie nach einem weiteren Upload vergleichen. In beiden
  Schreibansichten und bei einer Liste ab vier Anhängen prüfen.
  **Stand:** Berechnung und Scrollbereich angepasst. Die Höhenprüfung ist in
  `EDITOR-14` ergänzt. CSS-, Stil- und Frontendtests und beide Sprachen im
  Browser bestanden. Direkte Messungen zeigten dieselbe Schreibflächenhöhe
  vor und nach dem Aufklappen. In Benachrichtigungen wurde das bei 320,
  390, 820 und 1280 px geprüft, in Anfrage und Administration bei 390,
  820 und 1280 px. Die Tests umfassten beide Schreibansichten und vier
  Anhänge. Gemeinsame Sichtung offen.
  **Bedienbarkeit:** Beim Scrollen bis zur Anhangsliste verschwindet
  „Minimieren“ in allen vier geprüften Breiten oberhalb des Ausschnitts.
  Escape beendet das Vollbild und erhält den Text. In der Sichtung wurde
  entschieden, dass die Werkzeugleisten mitscrollen dürfen. Die konstante
  Höhe der Schreibfläche wird in der Sammelliste weiterverfolgt.
- [x] **Punkt 12 · Testbedarf schließen, große Testrunde und Browser-Erkundung.**
  1. Nach der Umsetzung die Änderungen im gesamten Branch mit den bestehenden
     Tests und dem [offenen Testbedarf](../testbedarf.md) abgleichen. Jede
     sinnvolle neue oder offene Lücke im passenden Test ergänzen und ausführen.
     Beim doppelten Reload prüfen, dass der ursprüngliche Anhang im Browser
     nach dem zweiten Reload sichtbar und herunterladbar bleibt, auch wenn
     die Wiederherstellung beim ersten Reload noch nicht abgeschlossen war.
     Einen Eintrag nach erfolgreicher Abdeckung schließen. Falls ein eigener
     Test keinen zusätzlichen Nachweis liefert, den Grund festhalten.
  2. Die große Testrunde einschließlich vollständiger Browser-Suite auf
     Deutsch und Englisch am selben Anwendungsstand ausführen. Fehler
     nachstellen, korrigieren und am korrigierten Stand nachprüfen.
  3. Danach den gesamten Branch eigenständig im Browser erkunden. Die
     geänderten Funktionen, erreichbaren Zustände, Rollen und Aktionen
     erfassen und daraus weitere Bedienfolgen ableiten. Eingabegrenzen,
     unterschiedliche Reihenfolgen, Abbruch, Wiederholung, parallele Tabs
     und laufende Vorgänge kombinieren. Bei sichtbaren Aktionen auch die
     Wirkung im Entwurf und in der Empfänger- oder Gegenansicht prüfen.
     Beim Einfügen und Weiterbearbeiten von Links beispielsweise am Ende,
     in der Mitte und über einer Markierung schreiben. Zusätzlich prüfen,
     dass Text, Linkgrenze, Schreibposition und Formatierung nach dem
     Moduswechsel und in der Vorschau stimmen. Aus neu sichtbaren Zuständen
     weitere Fälle ableiten. Funde reduzieren, beheben und nachtesten.
     Die Bedienbarkeit gezielt mitprüfen, etwa unnötige Klickwege,
     unerwartete Fokuswechsel und schlecht erkennbare Zustände. Konkrete
     Befunde mit Ablauf, Auswirkung und Vorschlag festhalten. Die nächsten
     Fälle selbst auswählen und weiterarbeiten, solange die Beobachtungen
     oder die offenen Zustände sinnvolle neue Prüfungen ergeben oder bis der
     Benutzer die Erkundung beendet. Die gemessene aktive Zeit, geprüfte
     Kombinationen, verbleibende Fehler und ungeprüfte Abläufe am Ende benennen.
  **Zwischenstand:** Im deutschen Browserlauf akzeptierten zwei Tabs je
  20 MB bei 50 MB gemeinsamem Budget. Nach dem zweiten Reload war der
  ursprüngliche Anhang weiterhin verfügbar und herunterladbar. Chromium
  und Edge teilten beim Gegencheck dieselbe Bytegrenze. Ein zusätzliches
  Byte wurde abgewiesen und gelöschter Platz war sofort ohne F5 nutzbar.
  In zehn Kombinationen blieb Eingabe nach einem Dateilink außerhalb des
  Links. Geprüft wurden beide Editormodi sowie Anfang, Ende, Textmitte,
  markierter Text und der Wechsel in eine neue Zeile. Der Download im
  Dateibetrachter lässt die Ansicht geöffnet. Ein Klick außerhalb der
  Benutzerauswahl schließt im Bereinigungsdialog nur die Liste.
  **Abschlussprüfung:** Für alle 305 ausgewählten Browserfälle liegt je
  Sprache ein erfolgreicher Nachweis am selben Anwendungsimage vor. Die
  direkte Erkundung umfasste zusätzlich 90 Formatierungskombinationen und
  zwölf Höhenvergleiche in Anfrage und Admin-Ticket. Prüfzeiten, Befunde
  und Nachtests stehen im [Prüfstand](../status.md). Der
  [Testbedarf](../testbedarf.md) ist leer. Die gemeinsame Sichtung bleibt offen.

### Nacharbeit aus der gemeinsamen Sichtung

Das Drei-Punkte-Menü und die Löschdialoge sind abgenommen. Die Freigabe
des Entwurfsspeichers wurde beim Antrag, im Ticketvermerk und in der
Abschlussbenachrichtigung bestätigt. Die Nacharbeit prüft zusätzlich die
Belegung und den nächsten Upload über mehrere Ansichten hinweg.

| Punkt | Umfang | Stand |
| --- | --- | --- |
| 1 | Bildbeschreibung im Entwurf hinter dem Dateinamen anzeigen | Gemeinsame Metadaten der Anhangskarten übernommen |
| 2 | Auswahlmarkierung in Empfängervorschau und Versandhistorie entfernen | Beide Listen verwenden dieselben nicht auswählbaren Zeilen |
| 3, 19 | Versandvorschau und Lesedialog mit Metadaten über dem Titel, eingeklappten Anhängen und zwei getrennten Abschnitten für Anhänge und Leseaktion | Gemeinsamer Anhangskopf, Zähler in der Metadatenzeile und bestehende Beschreibungen übernommen |
| 4 | HTML für die Bildgröße „Klein“ und Markdown in Standardgröße gegenprüfen | Der Rundweg ist bereits mit JUnit abgedeckt |
| 5 | Nach Einfügen eines Dateilinks direkt außerhalb des Links weiterschreiben | Direktes Weitertippen im formatierten Editor geprüft |
| 7 | Entwurfsplatz bei F5, Löschen und Freigabe mit mehreren Tabs und Sitzungen prüfen. MB in 1.024er-Schritten berechnen | F5 in Versand und Anfrage geprüft. Edge akzeptierte die 20-MB-ZIP nach dem Löschen des letzten Anhangs im anderen Browser ohne F5. Das Größenlimit greift ab 1.048.577 Byte bei eingestelltem 1 MB |
| 8–11, 15–16 | Antragshinweis rahmen, Meldungen und Freigabeuntertitel präzisieren, Bereinigungsverlauf beim manuellen Aktualisieren bestätigen | Cosmos-Hinweis, Titel, Antragsteller mit Ticketnummer und Rückmeldungen umgesetzt |
| 12–13 | Meldungen mit einer Textzeile erfassen und Trennpunkte nach Platzbedarf ordnen | [Übersicht zur Sichtung](sichtung-meldungen-und-metadaten.md), 4 px in kompakten und 6 px in breiten Benachrichtigungsansichten umgesetzt |
| 14 | Offene Vorschau nach Freigabe beenden und ungültige Verweise bereinigen | Rückkehr aus der Vorschau, erhaltener Text und erneute Vorschau im Browser geprüft |
| 17–18 | Namen als Popover-Auslöser, Ticketlink und gestapelte Badges im Verlauf gestalten | Namenslink und separate Badges für manuellen Lauf und Sofortbereinigung umgesetzt |
| 20 | Drei kompakte Stitch-Varianten für Admin und Antragsteller mit Bildansicht, Download, Info und Schließen | Entwürfe für Desktop und Smartphone liegen zur Auswahl vor. [A · Anhangsleiste](https://stitch.google.com/projects/8558999063336259907?node-id=f2ceb2b00d7e497a995a2fae9467ac54) · [B · Karte unter der Sprechblase](https://stitch.google.com/projects/8558999063336259907?node-id=2366027168324d67a58d2cdbd8b7a01f) · [C · Dateizeilen und Miniatur](https://stitch.google.com/projects/8558999063336259907?node-id=986eea36f1b642b69c132112f9b454b2) |
| 21 | Funktionale Regressionen und kurze eigene Sichtung im Browser | 357 gezielte JUnit-Fälle und je sieben Browserfälle in DE und EN erfolgreich. Direkte Sichtung in isolierten Chromium- und Edge-Sitzungen umfasst Editor, Vorschau, Empfängerlisten und Antrag bis zur Benachrichtigung. [Testbedarf](../testbedarf.md) |

Die Entscheidung zur Länge der Kurzvorschau steht separat im [TODO](../../TODO.md).
Bei 390 px Breite kürzt die mobile Anhangsliste lange Namen und Beschreibungen
in der gemeinsamen Zeile. Die Darstellung bleibt Teil der gemeinsamen Sichtung.

### Abarbeitungsliste für die nächste Sichtung

**Stand** · Die Folgearbeiten zur Anhangsliste, zur Benachrichtigungsvorschau
und zur Entwurfsspeicher-Freigabe sind zur Umsetzung freigegeben.

- [x] **Punkt 1 · Abstand am Mittelpunkt.** In der oberen Zeile der gespeicherten
  Anhänge erhält der Mittelpunkt zwischen Dateiname und grauer Beschreibung
  links und rechts je 6 px festen Abstand. Der Abstand ist lokal, da die
  gemeinsamen Space-Tokens zwischen 4 und 8 px keinen 6-px-Wert haben.
- [x] **Punkt 2 · Drei-Punkte-Menü der Anhänge.** Der Popover erhält rundum
  mehr Innenabstand nach [Stitch-Variante B](#4-drei-punkte-menü-der-anhänge).
  Als Referenz für die rahmenlosen Textbuttons dienen „Startseite“ und
  „Abmelden“ im Benutzermenü. Die Beschriftung steht in 13 px. Reguläre
  Aktionen haben blaue Icons und graue Schrift, die beim Darüberfahren weiß
  wird. Die Fläche bleibt dabei transparent. Die Löschaktion übernimmt die
  rote Darstellung von „Abmelden“ und erhält einen eigenen horizontalen
  Trennstrich oberhalb.
- [x] **Punkt 3 · Anhänge in Vorschau und Lesedialog.** Die Vorschau beim
  Erstellen und der Lesedialog beim Öffnen einer Benachrichtigung verwenden
  dieselbe Anhangsdarstellung. Den Kopf aus dem Entwurf übernehmen, mit
  Büroklammer, „Anhänge · 2“ als Beispiel für die reine Anzahl und dem
  Aufklapppfeil rechts. Der äußere Kopf öffnet die gesamte Liste.
  Eingeklappt bleibt der Kopf kompakt. Bei vorhandenen Anhängen trennt eine
  eigene horizontale Linie mit Abstand zum Nachrichteninhalt und zum Anhangskopf
  die beiden Bereiche. Ohne Anhänge endet der Inhaltsbereich mit der Nachricht.
  Darunter erscheint je Anhang eine eigene Karte im Stil der gespeicherten
  Anhänge, mit Abstand zur nächsten Karte. Links stehen Dateityp-Icon oder
  Bildminiatur, daneben der Dateiname mit optionaler Beschreibung und darunter
  Größe, Datum und Uhrzeit. Rechts bleibt der Download-Button. Unter der letzten
  Karte den gleichen Innenabstand zur unteren Panelkante wie im Entwurf vorsehen.
  Wie im Entwurf sind bis zu drei Karten vollständig sichtbar. Ab dem vierten
  Anhang scrollt nur die Liste unter dem Kopf. Der Kopf bleibt sichtbar und
  zeigt die Gesamtzahl der Anhänge.
  Beide Ansichten bauen auf der vorhandenen gemeinsamen Anhangsanzeige auf.
- [x] **Punkt 4 · Bilder und Links im Vorschautext.** Die kompakte Vorschau im
  Glocken-Overlay und die größere Vorschau unter „Alle Benachrichtigungen“ zeigen
  an der Position eines eingebetteten Bildes oder Dateiverweises ein kleines
  Bild- oder Dateisymbol.
  Wenn vorhanden, steht der Alternativtext beziehungsweise die Beschreibung
  in Klammern dabei. Fehlt sie, genügt das Symbol. Vorhandener Linktext bleibt
  an seiner Stelle als normaler Text sichtbar. Beim Öffnen der Benachrichtigung
  zeigt der Lesedialog die eingebetteten Bilder, anklickbare Links und die
  vollständige Anhangsliste aus Punkt 3.
- [x] **Punkt 5 · Mittelpunkte in der Metadatenzeile.** Im Glocken-Overlay,
  unter „Alle Benachrichtigungen“ und im Lesedialog trennen Mittelpunkte Herkunfts-Badge,
  Datum, Uhrzeit, Anhangszahl und Status-Badge. Die Anhangszahl steht nach der
  Uhrzeit als normaler Text, etwa „1 Anhang“ oder „3 Anhänge“.
  Beispiel „Administration · 26.11.26 · 16:27 · 3 Anhänge · Ungelesen“.
  Ohne Anhänge folgt auf die Uhrzeit direkt der Status.
- [x] **Punkt 6 · Upload-Limits im laufenden Betrieb.** Nach dem Speichern
  gelten die neuen Größen- und Mengenlimits bei der nächsten Dateiauswahl,
  beim Ablegen und beim Einfügen aus der Zwischenablage im bereits offenen
  Editor. Anzeige und Prüfung im Browser müssen dieselben Werte verwenden wie
  der Server. Den Fall einer rund 21,07 MB großen Datei bei 22 MB Limit
  sowie Erhöhen und Senken in offenen und neu geöffneten Editoren nachstellen.
  Im ersten Nachtest blockiert der offene Editor nach der Erhöhung von 20 auf 22 MB
  die rund 21,07 MB große Datei noch vor dem Upload, meldet aber bereits
  ein Limit von 22 MB. Nach erneutem Aufklappen der Anhänge wird die Datei
  angenommen. Bei einer Erhöhung von einem auf drei Anhänge bleibt ein voller
  Entwurf auch nach dem Aufklappen bei „1 von 1“ und sperrt weitere Uploads.
  Offene Editoren übernehmen die neuen Werte jetzt per Server-Push. Gezielte
  JUnit-Prüfungen und der gezielte Browser-Nachtest in DE und EN sind erfolgreich.
- [x] **Punkt 7 · Textbutton „Freigabe beantragen“.** In der Fehlermeldung bei
  belegten Entwurfsplätzen oder ausgeschöpftem Speicherbudget den Stil von
  „Anhänge öffnen“ verwenden. Der Button ist rahmenlos, mit blauem Icon und
  hellgrauer Schrift, die beim Darüberfahren weiß wird. Als Icon ist das
  vorhandene Lucide-Symbol `message-square-plus` für den neuen Antrag vorgesehen.
- [x] **Punkt 8 · Eigener Tab für Entwurfsspeicher.** Im Ticketsystem neben
  „Wiederherstellung“ einen Tab „Entwurfsspeicher“ mit demselben Icon wie
  „Freigabe beantragen“ anbieten. Er zeigt die Freigabeanträge des eigenen
  Tickettyps. In der Ticketansicht steht „Beobachten“ links und der Button
  „Entwurfsspeicher freigeben“ rechtsbündig in derselben Aktionszeile.
- [x] **Punkt 9 · Freigabedialog und interner Vermerk.** Der Bestätigungsbutton
  im Dialog „Entwurfsspeicher freigeben“ heißt kurz „Freigeben“. Nach einer
  erfolgreichen Bereinigung erhält der Ticketverlauf automatisch einen
  internen Vermerk „Entwurfsspeicher freigegeben“ mit Zeitpunkt und Bearbeiter.
  Die erfolgreiche Freigabe wird bereits beim Bestätigen ausgeführt. Beim
  anschließenden Schließen des Tickets erhält der Antragsteller wie bisher
  seine Benachrichtigung.
- [x] **Punkt 10 · Benutzer und Ticket im Bereinigungsverlauf.** Für Läufe
  „Auf Antrag“ ist der Anzeigename mit Benutzer-Icon und gepunkteter
  Unterstreichung in der Benutzerspalte vorgesehen. Der Tooltip nennt den
  vollständigen Namen. Per Klick, Tastatur oder Antippen öffnet sich wie in der mobilen
  Benutzerverwaltung ein kleines Popover mit Name, E-Mail-Adresse und einem
  Link zum zugehörigen Ticket, etwa „Ticket #10002“. „Alle Benutzer“ bleibt
  einfacher Text. Bei einem nicht mehr vorhandenen Konto bleibt die Kontonummer
  als Rückfall sichtbar.
- [x] **Punkt 11 · Cosmos-Switch bei der manuellen Bereinigung.** Für „Alle
  ungesendeten Anhänge löschen“ die gemeinsame Switch-Darstellung aus „Benutzer
  anlegen“ und „Benachrichtigungen“ übernehmen. Schalter, Beschriftung und
  Abstand sollen dem vorhandenen Standard entsprechen.
- [x] **Punkt 12 · Karten in den Löschdialogen für Anhänge.** Die mittlere
  Karte in „Datei löschen“ und „Bild löschen“ übernimmt Hintergrund und Rahmen
  der Benutzerkarte aus „Benutzer löschen“. Die Karte zeigt Dateiname und
  Metadaten sowie die Beschreibung, sofern vorhanden. In „Bild löschen“
  übernimmt die Miniatur den gleichen Bildausschnitt wie unter „Gespeicherte
  Anhänge“. Ihre Größe darf an den Dialog angepasst werden.

Die Punkte 1 bis 12 sind umgesetzt. Die Anhangskarten und die Freigabeabläufe
bauen auf den vorhandenen Cosmos-Bausteinen auf. Die gemeinsame Sichtung
bleibt offen. Automatisierte Nachtests stehen im [Testbedarf](../testbedarf.md).

#### Prüfablauf nach der Umsetzung

- [x] **Punkt 13 · Offene Browsertests.** Die aktiven Editorfälle wurden an
  die neue Anhangsdarstellung angepasst. `EDITOR-15` prüft die Übernahme der
  Upload-Limits im offenen Entwurf. Jeweils 15 von 15 Fällen bestanden auf Deutsch
  und Englisch am selben Image für `63853a0f`. Der zugehörige Testbedarf ist erledigt.
- [x] **Punkt 14 · Große Testrunde.** Produktionsbuild und Java-Coverage
  bestanden. Die vollständigen Browser-Suiten liefen auf Deutsch und Englisch
  an demselben Anwendungsimage. Die in den Erstläufen fehlgeschlagenen Fälle
  bestanden in gezielten Nachläufen. Zahlen, geprüfter Stand und Korrekturen
  stehen im [Prüfstand](../status.md).
- [x] **Punkt 15 · Eigenständige Browser-Erkundung.** Die isolierte
  Erkundung in Chrome lief am 26.11.2026 von 22:01:57 bis 23:01:32 MEZ
  mit 101 verschiedenen Fällen. Dazu gehörten Uploads über verschiedene
  Eingabewege, Größenlimits während des Betriebs, mehrere Tabs, die
  Anhangskarten im Dialog und der vollständige Freigabeablauf. Die falsche
  feste Größenangabe bei einer abgewiesenen Dateiendung und der alleinstehende
  Trennpunkt in der mobilen Glockenvorschau wurden korrigiert und im
  Browser nachgeprüft. Die gezielte Editor-Suite bestand am korrigierten
  Stand erneut in beiden Sprachen. Die gemeinsame Sichtung bleibt offen.
  Beginn, Ergebnis und Teststand stehen im [Prüfstand](../status.md).

### Sammelticket für die Nachtarbeit

**Stand** · Die Nachtarbeit ist umgesetzt und nachgeprüft. Der Upload-Fortschritt
nach Variante B ist abgenommen. Die gemeinsame Sichtung des neuen
Bereinigungsassistenten und der Antragsmaske steht aus.

1. **Speicherbudget pro Entwurf berechnet (umgesetzt).** Es gilt das höhere
   der beiden Größenlimits für Bild- und Dateianhänge mal der
   Anzahl pro Beitrag. Bei 5 MB für Bilder, 25 MB für Dateien und drei Anhängen
   ergeben sich 75 MB pro Entwurf. Bei einem oberen Größenlimit von 50 MB sind
   es 150 MB. **Feste Obergrenzen (bestätigt).** Die im Code festgelegte
   Obergrenze bleibt 100 MB pro Datei. Die Größenlimits bleiben im Bereich
   von 1 bis 100 MB einstellbar. Die Anhangszahl pro Beitrag liegt zwischen
   1 und 20, mit Standardwert drei. Die bisherige Einstellung „0 = unbegrenzt“
   entfällt. Am oberen Rand beider Einstellungen ergibt die Formel 2 GB pro
   Entwurf. Konfiguration, Feldhilfe und Zähler anpassen.
   **Kontolimit.** Unter „Uploads“ ist die maximale Anzahl offener Entwürfe
   mit Anhängen pro Benutzer von 1 bis 10 einstellbar. Ohne Startvorgabe gilt
   der Standardwert drei.
   Ein Entwurf zählt ab dem ersten gültigen Anhang. Leere Editoren und reine
   Textentwürfe belegen keinen Platz in diesem Limit. Das Kontobudget ergibt
   sich aus dem Budget pro Entwurf mal der zulässigen Zahl der Entwürfe. Bei
   drei Entwürfen mit je 75 MB sind das 225 MB pro Konto. Beim Entfernen des
   letzten Anhangs, Verwerfen oder erfolgreichen Absenden wird ein Platz
   wieder frei. Beim Absenden werden die Anhänge dem Beitrag zugeordnet und
   fallen nach dem erfolgreichen Speichern aus dem Entwurfsbudget.
   Die gezielten JUnit-Prüfungen für Uploads, Konfiguration und Persistenz
   sind erfolgreich. Im Browser wurden drei Dateien à 25 MB im selben
   Entwurf angenommen. Der Upload im vierten Entwurf wurde abgewiesen.
   In diesem Entwurf konnte der Benutzer weiter schreiben.
2. **Entwurfsanhänge beim Anwendungsneustart aufräumen (umgesetzt).** Ein Neustart
   meint das Stoppen und erneute Starten der Spring-Anwendung. Die Oberfläche
   baut ihre Entwürfe dabei neu auf. Unveröffentlichte Anhänge aus dem vorherigen
   Lauf beim Start entfernen, bevor neue Uploads ihr Budget prüfen. Veröffentlichte
   Anhänge bleiben erhalten. Beim ausdrücklichen Verwerfen eines Entwurfs soll
   dessen Speicher sofort frei werden. Neuladen und parallele Tabs separat
   prüfen, damit weiter erreichbare Entwürfe ihre Anhänge behalten. Heute läuft
   jeder Anhang 24 Stunden nach dem Upload ab. Der stündliche Hintergrundjob
   entfernt abgelaufene Einträge. Die Persistenzprüfung bestätigt, dass der Start
   unveröffentlichte Anhänge entfernt und veröffentlichte Anhänge erhält.
   Ein isolierter Browser-Nachtest bestätigte nach dem Neustart einen neuen
   Upload und den bytegleichen Download des zuvor gesendeten Anhangs.
3. **Rückmeldungen bei Upload-Fehlern (umgesetzt).**
   - **Anhangszahl im Entwurf erreicht.** Ist die Liste voll, bleibt der
     Upload deaktiviert. Bei einer Mehrfachauswahl mit zu vielen Dateien oder
     einer serverseitig abgelehnten Anfrage eine rote Notification über
     `NotificationHelper` mit der tatsächlich eingestellten Anzahl anzeigen,
     etwa „Dieser Entwurf erlaubt höchstens 3 Anhänge.“ Die serverseitige
     Prüfung bleibt maßgeblich. Auch eingefügte Bilder aus der Zwischenablage
     und direkt in den formatierten Editor gezogene Bilder zeigen am Limit
     diese Meldung.
   - **Dateigröße überschritten.** Eine rote Notification mit dem Titel
     „Fehlgeschlagen“ nennt das konfigurierte Größenlimit für Bildanhänge oder
     Dateianhänge, sowohl bei der Vorauswahl als auch bei einer Ablehnung durch
     den Server.
   - **Übertragung fehlgeschlagen.** Bei Verbindungsabbruch, Zeitüberschreitung
     oder vorübergehender Serverstörung die rote Meldung „Versuchen Sie es
     erneut“ und den Wiederholen-Button an der betroffenen Dateizeile erhalten.
   - **Entwurfsspeicher oder Entwurfsplätze ausgeschöpft.** Die graue Meldung
     unter der Liste durch eine rote Notification ersetzen. Wenn drei offene
     Entwürfe bereits Anhänge enthalten, bleibt ein vierter Tab bedienbar.
     Dessen erster Anhang wird mit einer Meldung über die belegten
     Entwurfsplätze abgelehnt. Die Meldung erklärt, wie der Benutzer Speicher
     oder einen Platz freigeben kann.
   Mehrfachauswahl am Mengenlimit, erneuten Upload nach einer unterbrochenen
   Verbindung und den ersten Anhang im vierten Entwurf getrennt im Browser prüfen.
   Die 242 gezielten JUnit-Tests für Persistenz, Uploads und betroffene Ansichten
   sowie der Produktionsbuild sind erfolgreich.
4. **Editor und Anhänge im Browser erkundet.** Benachrichtigungen,
   Anfrageerstellung und Ticketantworten auf Desktop und Smartphone bedienen.
   Mehrfachauswahl, Warteschlange, Abbruch, Wiederholung, Moduswechsel und
   Vollbild kombinieren. Bildvorschau, Löschdialoge, Anhangsliste und
   Drei-Punkte-Menü im Browser aufnehmen und neben die freigegebenen Referenzen
   legen. Eindeutige Abweichungen im vereinbarten Stil korrigieren und offene
   Gestaltungsfragen für die gemeinsame Sichtung festhalten. Die Ergebnisse
   stehen im [Erkundungsprotokoll](editor-anhang-browser-erkundung.md).
5. **Grenzwerte und Neustart im Browser nachgeprüft.** Bei freigegebenen Budgetänderungen
   drei Dateien à 25 MB im selben Entwurf, Ablehnung der vierten Datei, parallele
   Entwürfe und einen Anwendungsneustart mit weiterhin abrufbaren gesendeten
   Anhängen prüfen. In der Konfiguration sind 100 MB und 20 Anhänge zulässig.
   Werte über 100 MB sowie null und 21 als Anhangszahl ablehnen. Bei 20
   vorhandenen Anhängen den nächsten Upload ablehnen. Bei Freigabe des
   Kontolimits zusätzlich den ersten Anhang im vierten Entwurf, einen leeren
   vierten Tab und die Freigabe eines Platzes nach Entfernen des letzten
   Anhangs oder nach dem Absenden prüfen.
   Für die [Browser-Erkundung](#8-browser-erkundung-nach-den-folgearbeiten)
   Beginn und Ende mit Zeitzone, geprüfte Abläufe, gefundene und behobene Fehler
   sowie offene Punkte erfassen. Offene automatisierte Prüfungen gehören in den
   [Testbedarf](../testbedarf.md).
   Konfigurationsgrenzen, ein JPEG über 20 MB, das Budget bei drei großen Dateien
   und den Neustart in isolierten Umgebungen nachgeprüft. Löschen des letzten
   Anhangs und Absenden gaben den belegten Platz im schon geöffneten anderen
   Tab wieder frei.
6. **Bereinigungsassistent unter „Konfiguration → Uploads“ (umgesetzt).** Die
   getrennte Registerkarte verwendet die gemeinsamen Cosmos-Bausteine. Die
   gezielten 142 JUnit-Tests und der Produktionsbuild sind erfolgreich.
   Assistent und Bestätigung wurden bei 1.440 und 390 px mit der E-Mail-Queue
   verglichen. Die Sofortbereinigung von drei Dateien à 25 MB und der Eintrag im
   Verlauf wurden direkt im Browser bestätigt. Die Benutzerabnahme steht aus.
   Die verbindliche Vorlage für
   Gestaltung und Ablauf ist
   [E-Mail-Queue → Assistenten](../theme.md#administrative-mailqueue-bereinigung).
   Vorhandene Cosmos-Bausteine, Reihenfolge, Abstände und responsive Anordnung
   übernehmen. Beschriftungen und Inhalte auf Entwurfsanhänge zuschneiden.
   - **Automatik.** Die vorhandenen Standardwerte für Uploads übernehmen.
     Der Lauf ist aktiv und prüft stündlich auf Anhänge, deren Aufbewahrungszeit
     von 24 Stunden abgelaufen ist. Einstellmöglichkeiten und Feldhilfen am
     vorhandenen Assistenten ausrichten.
   - **Manuell.** „Manuelle Bereinigung“ öffnet wie bei der E-Mail-Queue
     denselben Bestätigungsschritt mit Warnung und Informationen. Ein
     suchbares Mehrfachauswahlfeld „Benutzer“ bietet alle Konten, ein Konto
     oder mehrere Konten an, einschließlich des eigenen Superadmin-Kontos.
     Zu Beginn steht „Alle Benutzer“ im Feld. Bei mehreren einzeln gewählten
     Konten übernimmt die Darstellung den zuletzt ausgewählten Namen und
     den überlappenden Zähler aus der Empfängerauswahl.
     Der reguläre Lauf löscht die Anhänge, deren Aufbewahrungsfrist erreicht ist.
     „Jetzt bereinigen“ startet den Lauf. Abschicken und laufende Uploads vor
     konkurrierender Bereinigung schützen und die Auswahl beim Löschen erneut
     prüfen.
   - **Sofortbereinigung (bestätigt).** Der Schalter „Alle ungesendeten Anhänge
     löschen“ startet ausgeschaltet. Er lässt sich für ein Konto, mehrere
     Konten oder alle Benutzer bewusst einschalten. Die Warnung nennt den
     konkreten Umfang und erklärt, dass auch Anhänge aus noch offenen
     Entwürfen dauerhaft gelöscht werden, unabhängig von ihrem Alter.
     Gesendete Anhänge bleiben erhalten. Entfernt der Superadmin das letzte
     ausgewählte Konto oder leert die Auswahl, springt das Feld automatisch
     auf „Alle Benutzer“ zurück und schaltet die Sofortbereinigung aus.
     Im Verlauf den Auslöser „Manuell“ und die Sofortbereinigung kenntlich
     machen. Einzelauswahl, Mehrfachauswahl, alle Konten und den Rücksprung
     bei eingeschalteter Sofortbereinigung im Browser nachgeprüft. Die erzwungene
     Einzelauswahl ließ die Anhänge des zweiten Testkontos bestehen.
   - **Bereinigungsläufe.** Unter dem Assistenten denselben aufklappbaren Verlauf
     wie in der E-Mail-Queue verwenden. Manuelle und automatische Läufe mit
     Zeitpunkt, Ergebnis, Umfang, Anzahl gelöschter Anhänge und freigegebener
     Größe erfassen. Letzten Lauf und laufende Bereinigung wie in der Referenz
     anzeigen. Parallele Ausführungen verhindern. Ablauf und Fehlerzustände prüfen.
   - **Sichtprüfung.** E-Mail-Queue und Upload-Assistent bei gleicher
     Fensterbreite im Browser gegenüberstellen. Kartenkopf, Felder, Warnung,
     Bestätigung, Status und Verlauf auf Desktop und Smartphone aufnehmen.
     Abweichungen zum vorhandenen Design vor der Übergabe korrigieren und mit
     Vergleichsbildern belegen.
7. **Tickettyp „Freigabe des Entwurfsspeichers“ (umgesetzt).** Die
   Notification zum ausgeschöpften
   Entwurfslimit bleibt bis zum Schließen sichtbar. Die Aktion „Freigabe
   beantragen“ steht mit eigenem Abstand unter dem Hinweistext und bleibt auf
   schmalen Bildschirmen bedienbar. Vor dem Antrag erklären, dass die Freigabe
   alle ungesendeten Anhänge des Kontos umfasst, auch in noch geöffneten
   Entwürfen. Beim Bestätigen automatisch ein Ticket erstellen. Je Konto ist
   höchstens ein Antrag gleichzeitig offen.
   - **Rechte und Bereinigung.** Admins und Superadmins bearbeiten den Antrag.
     Die Aktion im Ticket ist auf das Konto des Antragstellers begrenzt und
     bereinigt dessen ungesendete Anhänge unabhängig von der Aufbewahrungsfrist.
     Die allgemeine manuelle Aktion unter „Uploads“ bleibt Superadmins
     vorbehalten. Beide Aktionen verwenden denselben Bereinigungsdienst.
   - **Ergebnis.** Den Lauf unter „Bereinigungsläufe“ mit dem Auslöser
     „Auf Antrag“, Zielkonto und Ticketnummer anzeigen. Offene Editoren
     aktualisieren und alte Anhangsverweise beim Absenden abweisen. Ein
     fehlgeschlagener Lauf lässt das Ticket offen. Nach erfolgreicher
     Bereinigung erhält der Antragsteller beim Schließen des Tickets eine
     Benachrichtigung, dass wieder Entwurfsspeicher zur Verfügung steht.
     Gezielte Tests bestätigen Antragssperre, Rollen, Rollback, Freigabe und
     Benachrichtigung. Der Produktionsbuild mit 592 gezielten JUnit-Prüfungen
     war erfolgreich. Der direkte Browserlauf bestätigte den Ablauf bis zum
     erneuten Upload und zur Nachricht im Postfach. Der neue automatisierte
     Browserfall prüft den Weg auch mit getrennten Benutzer- und Adminsitzungen.
8. **Offenen Testbedarf abgearbeitet.** Nach der Umsetzung und der
   Browser-Erkundung aus Punkt 4 die Änderungen und bestätigten Fehler mit den
   vorhandenen Tests und dem [zentralen Testbedarf](../testbedarf.md) abgleichen. Neu
   entstandenen Bedarf dort als konkreten Funktionsfall erfassen und mit
   bestehenden Einträgen zusammenführen.
   - Bestehende Fälle wiederverwenden und die verbleibenden Lücken abdecken.
     Geschäftsregeln, Rechte, Löschung, Transaktionen und HTML-Markdown-Wechsel
     mit JUnit prüfen. Für Bilddarstellung, Editorbedienung und die wesentlichen
     Upload-, Bereinigungs- und Ticketabläufe gezielte Browserfälle verwenden.
     Die Gestaltung anhand der Vergleichsbilder aus der Sichtprüfung abnehmen.
   - Betroffene JUnit-Fälle sowie die beauftragten Browserfälle in DE und EN
     auf demselben aktuellen App-Stand ausführen. Gefundene Fehler beheben und
     die betroffenen Fälle erneut prüfen.
   - Ziel ist eine leere Liste im Testbedarf. Einen Eintrag nach passender
     Abdeckung und erfolgreichem Nachtest entfernen. Einträge, die auf eine
     Entscheidung oder ein späteres Paket warten, mit Grund und dem noch
     nötigen Nachtest offen halten. Ergebnis für die Übergabe festhalten.
   Unter `editor-regression` waren 14 Fälle je Sprache auf demselben
   App-Image erfolgreich. Die JUnit- und JavaScript-Prüfungen decken die
   Speicherregeln, den HTML-Markdown-Wechsel und verspätete Ergebnisse der
   Spracherkennung ab. Der zentrale Testbedarf ist abgearbeitet.
9. **Editor, Uploads und Speicherfreigabe im Browser erkundet.** Den
   [Skill Browser-Erkundungen](../../.agents/skills/browser-erkundungen/SKILL.md)
   nach Umsetzung der Funktionspakete und den gezielten Nachtests anwenden.
   In der isolierten Anwendung Testkonten für Antragsteller, Admin und
   Superadmin verwenden. Die folgenden Bereiche liefern den fachlichen Rahmen
   für den Lauf. `browser-erkundungen` erzeugt Bedienfolgen aus den tatsächlich
   erreichbaren Zuständen und Aktionen. Konkrete Nachtests stehen im
   [Testbedarf](../testbedarf.md).
   - **Editor mit Upload.** In Mitteilungen, Anfrageerstellung und
     Ticketantworten Bilder und weitere Dateien per Auswahl, Ablage und für
     Bilder per Zwischenablage einfügen. Warteschlange, Abbruch, Wiederholen,
     erneute Auswahl und Mehrfachupload mit „Formatiert“, „Markdown“ und
     Vollbild kombinieren. Einfügeort, Bilddarstellung, Warnungen und Verhalten
     auf Desktop und Smartphone prüfen. Anhänge in der Vorschau und später
     im veröffentlichten Beitrag öffnen oder herunterladen.
   - **Konfiguration unter „Uploads“.** Bild- und Dateilimits getrennt ändern
     und die nächste Auswahl prüfen. Kleine und höhere zulässige Limits,
     Anhangszahl, Standardwerte und Feldhilfen variieren. Mit mehreren Tabs
     das Budget pro Entwurf und den vorgesehenen vierten Entwurf prüfen.
     Absenden, Entfernen des letzten Anhangs, Verwerfen und Neustart der
     isolierten Anwendung mit anschließendem Upload kombinieren.
   - **Manuelle Bereinigung.** Als Superadmin den Standard „Alle Benutzer“
     sowie einzelne und mehrere Konten durchspielen. Reguläre und sofortige
     Bereinigung vergleichen. Beim Rücksprung auf alle Benutzer den Schalter,
     in der Bestätigung den gewählten Umfang und danach den Lauf im Verlauf
     prüfen. Offene Editoren, laufende Uploads und veröffentlichte Anhänge in
     die Kombinationen einbeziehen. Karten, Bestätigung und Verlauf bei
     gleicher Fensterbreite mit der E-Mail-Queue vergleichen und Abweichungen
     bei Gestaltung oder Bedienung mit Aufnahmen festhalten.
   - **Antrag auf Freigabe des Entwurfsspeichers.** Als Antragsteller das
     Limit erreichen und prüfen, dass die Notification bis zum Schließen
     sichtbar bleibt. Antrag stellen und einen zweiten Versuch im anderen
     Tab prüfen. Als Admin die Bereinigung für den Antragsteller auslösen,
     als Superadmin Zielkonto und Ticketnummer im Verlauf kontrollieren.
     Ticket abschließen und als Antragsteller Benachrichtigung und erneuten
     Upload prüfen. Die appweite Browser-Erkundung vom 26. November bestätigte
     auch die beiden ausstehenden Varianten. Ein fremdes reguläres Konto
     konnte den Antrag nicht öffnen. Eine vorübergehende Datenbanksperre für
     das Testkonto ließ die Bereinigung fehlschlagen. Das Ticket blieb in
     Bearbeitung und der Anhang blieb erhalten. Freigabe, Abschlussmeldung
     und erneuter Upload gelangen im Nachtest.
   - **Zeitrahmen bestätigt.** Bis zur Rückmeldung des Benutzers weiterarbeiten.
     Ein früherer Abschluss ist möglich, wenn keine sinnvollen neuen Varianten
     mehr offen sind. Funde, Nachtests und offene Entscheidungen nach dem Skill
     festhalten. Eindeutige Fehler im vereinbarten Umfang beheben. Der zentrale
     Testbedarf erfasst daraus entstehende automatisierte Nachprüfungen.
   Der [Bericht zur Nacht-Erkundung](editor-anhang-browser-erkundung.md#ergebnis-der-nacht-erkundung)
   enthält 33 Prüfgruppen vom 26. November 2026 zwischen 03:37:50 und
   04:20:42 Uhr MEZ sowie die bestätigten Korrekturen und lokalen Nachweise.

### Nächste Wünsche aus der Sichtung

#### 1. Bildanhang öffnen

**Variante C umgesetzt, gemeinsame Sichtung offen.** Rund um das Bild
bleibt in der Großansicht ein sichtbarer Abstand.
Hoch- und Querformat sollen auch auf schmalen Bildschirmen vollständig
und unverzerrt sichtbar sein.

- **A · Klassischer Dialog.** Kopf- und Fußzeile mit gleichmäßigem
  Innenabstand um das Bild. [Entwurf A](https://stitch.google.com/projects/8558999063336259907?node-id=c2f46ca959194a49b804a36247af3ef5)
- **B · Kompakter Dialog.** Titel und Schließen-Icon in einer Kopfzeile,
  Bild mit Innenabstand, keine Fußzeile. [Entwurf B](https://stitch.google.com/projects/8558999063336259907?node-id=d31ca749ebf44427b2603b937d6e1eb7)
- **C · Lightbox (ausgewählt).** Das Bild steht mit transparenten Bereichen
  direkt vor der abgedunkelten Anwendung. Kopf- und Fußzeile entfallen.
  Oben rechts außerhalb des Motivs steht ein ovaler Cosmos-Button mit dem
  vorhandenen Schließen-Icon, der Beschriftung „Schließen“ und einem dezenten
  blauen Glow wie im Stitch-Entwurf. Escape und ein
  Tipp oder Klick neben dem Bild schließen die Ansicht. [Entwurf C](https://stitch.google.com/projects/8558999063336259907?node-id=28e6be2cfdc44365b0d779d8bc6f27d5)

Das Bild selbst bleibt zum Betrachten und für mögliche Zoomgesten frei
von einer Schließen-Aktion.
Die Großansicht kann weiterhin den modalen Vaadin-Dialog mit
Tastaturbedienung und Fokusrückgabe nutzen.

#### 2. Bild und Datei löschen

**Umgesetzt, gemeinsame Sichtung offen.** Die Bestätigungsdialoge „Bild
löschen“ und „Datei löschen“ orientieren sich an „Benutzer löschen“ in
der Benutzerverwaltung.

- **Datei löschen.** Dateisymbol, Dateiname und Metadaten in ein kompaktes
  Panel unter dem Erklärungstext setzen. Abstände, Oberfläche und Rahmen
  orientieren sich an der Benutzerkarte in der Referenz.
- **Bild löschen.** Im gleichen Panel links eine kleine Miniatur neben
  Dateiname und Metadaten zeigen. Die Miniatur in Breite und Höhe begrenzen
  und das Seitenverhältnis erhalten. Sie bleibt vollständig im Panel und
  überdeckt den Erklärungstext und den Footer nicht. Auch größere Fotos
  und quadratische Logos dürfen den Dialog nicht strecken oder eine
  Scrollleiste auslösen.
- **Footer.** Den Bestätigungsbutton „Löschen“ in beiden Dialogen an den
  Löschbutton aus „Benutzer löschen“ anpassen.

#### 3. Ablagefläche, Upload-Fortschritt und Editorhöhe

**Upload-Fortschritt nach Variante B abgenommen.** Zwei Dateien wurden in
der isolierten Benachrichtigungsansicht gleichzeitig zur Warteschlange
hinzugefügt. Geprüft wurden der aktive Upload, die wartende Datei, das
Aufklappen und die kompakte Fehleranzeige. **Editor A umgesetzt, gemeinsame
Sichtung offen.**

- **Ablage und Upload.** Die gesamte gestrichelte Fläche dient wie beim
  Profilbild der Dateiauswahl. Upload-Icon, „Datei auswählen oder hier
  ablegen“ und der Hinweis zu Formaten und Größenlimits stehen mittig.
  Drag-and-drop und Dateiauswahl erlauben weitere Dateien während eines
  laufenden Uploads, solange Platz im Anhangslimit ist. Die Warteschlange
  arbeitet die Dateien nacheinander ab. „Laufende Uploads“ zeigt die aktuelle
  Anzahl. Bei null Uploads bleibt der Kopf sichtbar und ist eingeklappt. Die
  Warteschlange öffnet sich bei einem Transfer und klappt nach dem letzten
  offenen Eintrag wieder zu. Erfolgreiche Uploads erhalten eine grüne
  Notification. Eine eingerückte Trennlinie folgt unter der Warteschlange.
  Der [Stitch-Entwurf für den Leerzustand](https://stitch.google.com/projects/8558999063336259907?node-id=487407ee84064131ac72b15e7838431b)
  ist als kompakte Statuszeile mit Upload-Symbol übernommen. Die aktiven
  Beispieldateien dienen der Orientierung im Entwurf. Sichtung in Vaadin offen.
  Das äußere Panel startet geschlossen. Es behält die manuell gewählte
  Stellung auch beim Einfügen aus der Zwischenablage und bei Uploads.
  Bei geschlossenem Panel führt die Fehler-Notification über den Cosmos-Textbutton
  „Anhänge öffnen“ mit Büroklammer zu der fehlgeschlagenen Datei. Im geöffneten
  Panel steht der Fehler an der Datei mit der Möglichkeit zum Wiederholen.
  „Gespeicherte Anhänge (n)“ steht als standardmäßig aufgeklappter Abschnitt
  unter der Trennlinie. Sein Leerzustand zeigt eine Büroklammer in der
  Statuszeile. Der Abschnitt behält die manuelle Stellung. Die
  Kapazitätsanzeige steht im äußeren Kopf „Anhänge“.
  Beide Unterabschnitte übernehmen die blaue Überschrift mit eingeklammerter
  Anzahl von „Aktive Sitzungen“ unter „Geräte und Sicherheit“.
  Die Zeilen laufender Uploads zeigen Dateityp,
  Größe und rechts den Fortschritt oder „Wartet“. Bei wartenden Dateien läuft der Balken
  ohne feste Prozentzahl. Für die Gestaltung zeigen, welche
  Datei gerade hochlädt, welche wartet und wo weitere Dateien abgelegt
  werden können. Den Fortschrittsbalken passend zur Ablage gestalten.
- **Editor und Anhangsliste.** Die Referenz zeigt formatierten Beispieltext
  und drei Anhänge. Auf Desktop rund zehn bis zwölf sichtbare Textzeilen
  und auf dem Smartphone rund sechs Zeilen vorsehen.
- **Listenhöhe (entschieden).** Bis zu drei Anhänge vollständig ohne
  Scrollleiste zeigen. Die Dateiliste wird ab dem vierten Anhang scrollbar.
  Desktop und Smartphone prüfen, insbesondere umgebrochene Metadaten und
  Aktionen. Die Zahl drei beschreibt die sichtbare Listenhöhe.

**Ablage und Upload in Stitch**

- **A · Gemeinsames Panel.** Zentrierte Dateiauswahl, Fortschritt und Warteschlange
  in einer zusammenhängenden Fläche. [Entwurf A](https://stitch.google.com/projects/8558999063336259907?node-id=93eed73d96304328b4120dd58e4d22f0)
- **B · Ablage über der Warteschlange (ausgewählt).** Die gestrichelte Ablage erinnert an
  den Profilbild-Upload. Übertragungen und vorhandene Anhänge sind getrennt
  erkennbar. [Entwurf B](https://stitch.google.com/projects/8558999063336259907?node-id=5e6ee18f62c34d709c703913cf8f8ec0)
- **C · Ablage neben der Warteschlange.** Beide Bereiche stehen auf breiten
  Ansichten nebeneinander. [Entwurf C](https://stitch.google.com/projects/8558999063336259907?node-id=8bec1a17735a4ef48baedd3446c65a6e)

Die Beschriftung und das Aussehen der Dateiauswahl orientieren sich am
Profilbild. Dateiformate, Limits und Fortschrittswerte in den Entwürfen
sind Beispieldaten.

**Editor und Anhangsliste in Stitch**

- **A · Untereinander (ausgewählt).** Der Editor nutzt die ganze Breite.
  Die Ablage aus Upload B und die Dateiliste stehen darunter. Gespeicherte
  Anhänge verwenden einzelne gerundete Karten in Cosmos-Farben mit Abstand.
  PDF, ZIP und TXT zeigen die passenden Tabler-Dateisymbole. Bilder füllen
  die anklickbare Miniaturfläche zentriert und ohne Rahmen aus.
  Größe, Datum und Uhrzeit stehen in Monospace und
  sind durch Mittelpunkte getrennt. Die gemeinsame Sichtung steht aus.
  [Entwurf A](https://stitch.google.com/projects/8558999063336259907?node-id=cf0c770a41c343ef8bb2a4c0e317d45b)
- **B · Ablage neben der Dateiliste.** Der Editor bleibt auf ganzer Breite.
  Unter ihm stehen Ablage und Anhänge auf breiten Bildschirmen nebeneinander.
  [Entwurf B](https://stitch.google.com/projects/8558999063336259907?node-id=0cf662aa43044370b1d67e6e6a014d08)
- **C · Anhänge neben dem Editor.** Die rechte Spalte hält die Dateien auf
  Desktop in Sichtweite, beansprucht aber Platz von der Schreibfläche.
  [Entwurf C](https://stitch.google.com/projects/8558999063336259907?node-id=c74b9539d540416a8096852c973a62d5)

Die volle Schreibbreite und die vertraute Reihenfolge passen auch auf
schmale Ansichten. Die kompakte Dateiliste und die Cosmos-Buttons bleiben
die Vorlage.

#### 4. Drei-Punkte-Menü der Anhänge

**Menü B mit bestehenden Cosmos-Farben umgesetzt, gemeinsame Sichtung
offen.** Als Vorlage diente das geöffnete Aktionsmenü der Bildzeile
aus der Browseransicht.
Die Dateizeile bleibt optisch ruhig. Das Menü hebt sich mit einer
eigenständigen Oberfläche, dezentem Schatten und klaren Innenabständen
ab. Als Menüeinträge erscheinen die vorhandenen Aktionen zum Verlinken,
Bearbeiten der Beschreibung, Herunterladen und Löschen. Die Löschaktion
bleibt rot und öffnet den Bestätigungsdialog.

- **A · Flaches Menü.** Kompakte, rahmenlose Aktionen und ein dezenter
  Trenner über „Bild löschen“. Der Entwurf betont die gesamte Dateizeile.
  [Entwurf A](https://stitch.google.com/projects/8558999063336259907?node-id=035691dd4478449ab91dd78be89bcf10)
- **B · Kontrastreiches Menü (ausgewählt).** Die Menüfläche ist heller als
  die Liste. Der Auslöser ist deutlich markiert. Eine dezente Trennlinie
  setzt die rote Löschaktion von den flachen, rahmenlosen Einträgen ab.
  [Entwurf B](https://stitch.google.com/projects/8558999063336259907?node-id=7e4ef348e469469c99d206171c3b611a)
- **C · Menü mit Dateiname.** Über den Aktionen stehen Dateiname und
  Dateigröße. Das Menü braucht dafür mehr Platz.
  [Entwurf C](https://stitch.google.com/projects/8558999063336259907?node-id=d4600cc1a3c04d87986e02ca7a33ec14)

Die Variante verwendet die bestehenden Cosmos-Flächen und Akzentfarben.
Das Anhangsmenü hat eine eigene Popover-Klasse mit einer helleren
Cosmos-Fläche. Der vorhandene Overlay-Schatten trennt sie von der Dateiliste.

#### 5. Rückgängig und Wiederholen

**Umgesetzt und gezielt bedient, gemeinsame Sichtung offen.** In
„Formatiert“ richtet sich jeder Button nach dem Verlauf des Editors. Ohne passenden Schritt
ist der Button tatsächlich deaktiviert und ebenso deutlich gedämpft wie
die deaktivierten Werkzeuge in „Markdown“. Sobald eine Aktion möglich
ist, erhält der Button wieder den normalen Cosmos-Stil für bedienbare
Werkzeuge. Leeren Verlauf, die erste Änderung, Rückgängig, Wiederholen
und eine neue Änderung nach Rückgängig bei der Sichtung durchspielen.

#### 6. Anhänge im maximierten Editor

**Umgesetzt, Browser-Nachtest für die Ticketansichten offen.** In
Benachrichtigungen, im Admin-Ticket und beim Erstellen einer Anfrage bilden
der Editor und die aufklappbare Anhangssektion die vergrößerte Arbeitsfläche.
Der Bereich um Editor und Anhänge verwendet die Inhaltsfarbe des Panels.
Die Schreibfläche nimmt den verfügbaren Platz ein. Unter „Formatiert“ und
„Markdown“ bleibt die Aufklappzeile „Anhänge“ samt Zähler erreichbar.
Ausgeklappt stehen Dateiauswahl, Ablage, Warteschlange und Dateiliste am
gewohnten Ort zur Verfügung. Auf kurzen Displays bei Bedarf die
Arbeitsfläche scrollen lassen, damit Schreibfläche und Anhänge erreichbar
bleiben. Die Bedienung in beiden Ansichten prüfen, einschließlich eines
Einfügevorgangs aus der Liste und der Rückkehr zur vorherigen Editorgröße.

#### 7. Markdown-Werkzeuge in der oberen Leiste

**Umgesetzt, gemeinsame Sichtung offen.** In „Markdown“ sind die Werkzeuge
für Markdown-Syntax verfügbar. Die Werkzeuge verwenden die Symbole und
Positionen aus „Formatiert“ und bearbeiten den Quelltext in CodeMirror.

- **Zeichenformate.** Fett, Kursiv, Durchgestrichen und Monospace umschließen
  markierten Text mit den jeweiligen Markdown-Zeichen. Ohne Auswahl setzen
  sie beide Begrenzungen und platzieren den Cursor dazwischen. Bei Fett
  entsteht zum Beispiel `**Text**` oder `****` mit dem Cursor in der Mitte.
- **Absatzformate.** Absatz, Überschriften der Ebenen 1 bis 6, Aufzählung,
  nummerierte Liste und Blockzitat an den betroffenen Zeilen anwenden.
- **Links und Codeblöcke.** Markdown-Vorlagen für Web- und Ticketlinks sowie
  Codeblöcke einfügen. Eine Auswahl dient als Linktext oder Codeinhalt.
- **Tabelle.** Als Einstieg eine Vorlage mit zwei Spalten, Kopfzeile,
  Trennzeile und einer Datenzeile einfügen. Der Cursor landet in der ersten
  Kopfzelle. Zeilen und Spalten einfacher Markdown-Tabellen bearbeiten,
  soweit die Tabelle dabei in Markdown ausdrückbar bleibt.
- **Bearbeitung.** Rückgängig und Wiederholen an den Markdown-Verlauf
  anbinden. „Formatierung entfernen“ entfernt erkannte Markdown-Zeichen
  aus der Auswahl und erhält wörtlich gemeinte Zeichen.

Die in der Feldhilfe als „HTML in Markdown“ gekennzeichneten Fälle gehören
in die formatierte Ansicht. Dazu zählen Unterstreichen, Absatz- und
Überschriftenausrichtung sowie Tabellen ohne Kopfzeile oder mit verbundenen
Zellen. Die Feldhilfe erklärt die Werkzeuge für beide Ansichten.

Die Bedienung mit und ohne Textmarkierung sowie per Tastatur prüfen.
Jeder Werkzeugeinsatz lässt sich in „Markdown“ als ein Schritt rückgängig
machen. Beim Wechsel zu „Formatiert“ erscheint die entsprechende Formatierung.

#### 8. Browser-Erkundung nach den Folgearbeiten

**Durchgeführt am 25.11.2026 von 19:04:06 bis 20:36:47 Uhr MEZ.**
Die isolierte Anwendung wurde in 29 Prüfgruppen eigenständig bedient.
Acht gefundene Befunde sind behoben und nachgeprüft. Die gemeinsame
Sichtung steht aus. Die Beobachtungen stehen in der
[Browsererkundung](editor-anhang-browser-erkundung.md#erkundung-nach-den-folgearbeiten).
Zuerst die seit der [Vormittagserkundung](editor-anhang-browser-erkundung.md#fortsetzung-am-vormittag)
geänderten Bereiche und die umgesetzten Punkte dieser Sammelliste prüfen.
Editoransichten, Vollbild, Anhänge, Upload und echte Schreibabläufe frei
kombinieren. Weitere Abläufe ausprobieren, wenn sich beim Bedienen ein
Anhaltspunkt ergibt.

Beginn und Ende mit Zeitzone sowie die Zahl der geprüften Abläufe,
bestätigten Fehler und erfolgreichen Nachprüfungen festhalten. Die Prüfung
erfolgt durch direkte Bedienung im Browser. Aus reproduzierbaren Funden
bei Bedarf später gezielte automatisierte Fälle ableiten. Der
[Testbedarf](../testbedarf.md#browser-tests) dokumentiert
offene Prüfszenarien und verweist auf vorhandene Fälle.

### Vorabaufgabe – Anhangsliste im Editor nach Variante B

**Gestaltung abgenommen, umgesetzt.** Die kompakte Dateiliste aus
Variante B ist die Vorlage für den gemeinsamen Editor in Mitteilungen und
Tickets. Die vorhandenen Cosmos-Komponenten, Icons und Farben verwenden.
Die gezielten Browsernachtests waren erfolgreich. Die gemeinsame
Sichtung steht aus.

- **Dateiauswahl.** Das vorhandene Bildsymbol ohne sichtbaren Text in der
  oberen Werkzeugleiste auch in Normalgröße anzeigen. Es öffnet die
  Systemdateiauswahl mit Mehrfachauswahl. Der bisherige Textbutton unter
  dem Editor entfällt.
- **Aufklappzeile und Ablagefläche.** Der Panelkopf folgt Variante B.
  Links stehen die blaue Büroklammer, „Anhänge“ in Größe L, ein Mittelpunkt
  und der Monospace-Zähler in Größe S. Der native Aufklapppfeil sitzt rechts.
  Die Ablagefläche „Datei auswählen oder hier ablegen“ übernimmt die
  Gestaltung und die Hervorhebung beim Ziehen vom Profilbilddialog. Sie
  nimmt mehrere Bilddateien auf und berücksichtigt das Limit pro Beitrag.
- **Dateiliste.** Eine kompakte Vaadin `VirtualList` mit einer Zeile pro
  Datei. Links öffnen anklickbare Miniaturen die Großansicht. Daneben
  steht der Originaldateiname mit optionaler grauer Beschreibung nach einem
  Mittelpunkt. Darunter folgen Dateigröße, Upload-Datum und Uhrzeit.
  Bei wenig Platz wird der Text gekürzt. Ein Doppelklick auf die Zeile
  außerhalb der Aktionsbuttons öffnet bei Bildern dieselbe Großansicht und
  startet bei weiteren Dateitypen den Download.
- **Aktionen.** Bei Bildern bleibt „In Text einfügen“ direkt sichtbar.
  „Als Link einfügen“ steht für alle Anhänge im Drei-Punkte-Menü. Dazu kommen
  „Beschreibung bearbeiten“, „Herunterladen“ und „Löschen“. Die Aktionen
  verwenden die gemeinsamen Cosmos-Buttons und -Icons. Die Bestätigung zum
  Löschen folgt Punkt 2.
  Die Miniatur und „Herunterladen“ sind auch per Tipp und Tastatur bedienbar.
  Downloads unterliegen denselben Zugriffsrechten wie die Bildansicht.
- **Gleichnamige Uploads.** Jeder Upload bleibt ein eigener Anhang mit
  eigenem Zeitpunkt und eigener Kennung. Ältere Dateien bleiben abrufbar,
  und vorhandene Verweise öffnen weiterhin den ausgewählten Anhang.
  Der Namenszusatz für weitere gleichnamige Einträge beginnt bei `(1)`, etwa
  `bericht.pdf`, `bericht (1).pdf` und `bericht (2).pdf`. JUnit prüft die
  Nummerierung und übersprungene Namen bei Kollisionen. Der Originaldateiname
  bleibt gespeichert.
  Erneutes Hochladen genügt für diesen Ablauf.
- **Späterer Ausbau.** Beschreibung und Download auch für PDF, ZIP und
  weitere Dateitypen vorsehen. Gleichnamige Uploads werden dort ebenfalls
  als eigenständige Anhänge behandelt.

### 1. Maximale Anhangsanzahl je Beitrag

**Umgesetzt.** Die maximale Anhangsanzahl je Mitteilung, erster Ticketnachricht
oder Ticketantwort ist unter „Uploads“ einstellbar. Sie gilt
gemeinsam für Bilder und andere Anhänge. Der Bereich reicht von 1 bis 20,
mit 3 Anhängen als Standard. Pro Konto zählen standardmäßig höchstens drei
Entwürfe ab dem ersten Anhang.

Die Feldhilfen zeigen den wirksamen Standard beim Leeren und erklären die
Wertebereiche einheitlich. Die Budgetregeln stehen bei der Anhangsanzahl und der
Zahl offener Entwürfe. JUnit deckt Startvorgaben, gespeicherte Werte und die
Entwurfsgrenze ab. Gemeinsame Sichtung offen.

Die Aufklappzeile zeigt auch im geschlossenen Zustand die aktuelle Anzahl
und das konfigurierte Limit, etwa „Anhänge · 2 von 3“.
Der Zähler aktualisiert sich nach jedem erfolgreichen Upload und Löschen.

Gezielte JUnit-Prüfungen mit isolierter H2-Datenbank decken die Limits und
getrennte Uploads mit demselben Dateinamen ab.

### 2. Dialoge für Bildanhänge im Cosmos-Stil

**Umgesetzt, gemeinsame Sichtung offen.** Die drei Dialoge verwenden die
vereinbarten Cosmos-Vorlagen.

- **Bild anzeigen.** Referenz ist der Dialog „Benachrichtigung“ mit einem
  eingebetteten Bild. Im Header das vorhandene Bild-Icon mit dem Titel
  „Bildanhang“ und rechts das gemeinsame Schließen-Icon verwenden. Farben
  und Hintergrund des Inhaltsbereichs aus der Referenz übernehmen. Eine
  Sekundärzeile ist bei einem sinnvollen Zusatz möglich. Im Footer steht
  allein „Schließen“.
- **Beschreibung bearbeiten.** Referenz ist „Passwort ändern“. Im Header
  das Icon der Aktion „Beschreibung bearbeiten“ und rechts das
  Schließen-Icon verwenden. Das Textfeld erhält einen sinnvollen Platzhalter
  und das gemeinsame X zum Leeren. Optional erklärt ein kurzer Hinweis
  unter dem Feld, dass die Beschreibung den Bildinhalt für Screenreader
  vermittelt. Im Footer stehen „Schließen“ und „Änderung speichern“ in
  gleicher Breite.
- **Bild löschen.** Den Standarddialog nach der Referenz „Benachrichtigung
  löschen“ verwenden und Titel und Bestätigungstext auf das Bild beziehen.
  Im Inhaltsbereich zeigen eine kompakte Miniatur, der Originaldateiname
  und das Upload-Datum, welches Bild entfernt wird. Im Footer stehen
  „Abbrechen“ und „Löschen“.
- **Metadaten.** Das Upload-Datum aus dem vorhandenen `created_at` verwenden.
  Den Originaldateinamen aus der Dateiauswahl als zusätzliches Anzeigefeld
  im Bildmodell und H2-Schema speichern. Bilder aus der Zwischenablage ohne
  Originaldateinamen im Dialog als „Bild aus der Zwischenablage“ bezeichnen.

### 3. Darstellungsgröße eingefügter Bilder

**Im Browser geprüft, gemeinsame Sichtung offen.** Die Werkzeugleiste am ausgewählten
Bild bietet „Klein“, „Mittel“ und „Groß“ je Platzierung. „Groß“ entspricht
der bisherigen Darstellung. Das Seitenverhältnis und die Größenwahl bleiben
beim Wechsel zwischen „Formatiert“ und „Markdown“ und beim Senden erhalten.
Ein Klick in der Nachrichtenanzeige öffnet die Großansicht des gespeicherten Bildes.

### 4. Anhänge in Benachrichtigungen und Tickets

**Umgesetzt, gemeinsame Sichtung offen.** In Vorschau, Postfach, Versandhistorie
und Ticketverlauf führt der aufklappbare Bereich „Anhänge“ die Bilder des Beitrags
auf, einschließlich der im Text platzierten Bilder. Die Liste bietet
Großansicht und Download. Beiträge mit ausschließlich einem Anhang zeigen die
Liste zunächst aufgeklappt.

### 5. Interne Bildverweise im Text

**Im Browser geprüft, gemeinsame Sichtung offen.** „Als Link einfügen“ im Aktionenmenü
verknüpft einen frei wählbaren Text wie „Siehe Anhang“ mit dem ausgewählten
Bild des Beitrags. Der Link öffnet denselben Bilddialog wie die Miniatur.
Server und Nachrichtenanzeige prüfen die Zuordnung zum jeweiligen Beitrag.
JUnit prüft die Bildgröße und den Anhangsverweis beim Markdown-Rundweg.

### 6. Weitere Dateitypen als Anhänge

**Browserabläufe geprüft, gemeinsame Sichtung offen.** Die Anhangsliste
unterstützt PDF, ZIP und UTF-8-Textdateien.
Unter „Uploads“ gilt für diese Dateien ein eigenes Größenlimit von
1 bis 100 MB pro Datei mit 5 MB als Standard. Die einstellbare Anzahl
gilt gemeinsam für Bilder und weitere Dateien pro Beitrag.
Dateiauswahl und Drag-and-drop in der Anhangsliste sollen auch für diese
Dateitypen funktionieren. Bilder bleiben die einzigen Anhänge, die direkt
in den formatierten Text gezogen und dort angezeigt werden können.
Für die übrigen Dateien soll ein Textlink auf den Anhang des jeweiligen
Beitrags verweisen und den Download öffnen. Die Leserechte der Mitteilung
oder Ticketnachricht gelten auch beim Download. Die Anhangsliste zeigt
gleichnamige Uploads als getrennte Einträge und ermöglicht eine freiwillige
Dateibeschreibung. Ein Doppelklick auf den Dateieintrag startet den Download.
Zusätzliche Bildformate bleiben ein eigener Ausbau.

### 7. Offenen Testbedarf gezielt abdecken

**Gezielt geprüft.** Auf demselben Anwendungsimage bestanden neun
Editorfälle auf Deutsch und neun auf Englisch. Sie sichern den
Ansichtswechsel, die Bedienung auf schmalen Bildschirmen, Syntaxfarben und
das Kopieren von Code ab. Dazu kommen Bildmitteilungen und Ticketanhänge,
getrennte Bildlimits, Dateigrenzen, erneute Uploads und die Abrufrechte.
Ein bereits geöffneter Entwurf behält seine Sprache, wenn die Kontosprache
in einem anderen Tab wechselt. Bei verzögerten Zwischenablagebildern bleiben
Einfügeort und Schreibcursor auch beim Wechsel zwischen „Formatiert“ und
„Markdown“ erhalten. Der Fall prüft beide Richtungen, mehrfaches Umschalten
und zwei wartende Bilder an derselben Stelle. Bei einer mehrdeutigen
Einfügeposition bleibt das Bild in der Anhangsliste.

### 8. Editor und Anhänge explorativ im Browser prüfen

**Erkundung und gezielte Korrekturen abgeschlossen.** Zwei Stunden für die
eigenständige Bedienung der Anwendung im Browser mit isolierten Testdaten
einplanen. Mitteilungen und Ticketbeiträge wie im Alltag schreiben. Dabei
Arbeitsabläufe variieren, etwa mehrere Bilder auswählen, einfügen, gleichnamige
Dateien erneut hochladen, Beschreibungen bearbeiten, zwischen „Formatiert“
und „Markdown“ wechseln, den Editor maximieren und anschließend in der
Vorschau oder im gesendeten Beitrag weiterarbeiten. Desktop- und schmale
Ansichten einbeziehen. Je nach Beobachtung weitere Kombinationen ausprobieren
und dabei Inhalt, Cursor, Fokus und die Bedienbarkeit der Aktionen prüfen.

Zwei gemeldete Beobachtungen gezielt reproduzieren und mit anderen Abläufen
kombinieren.

- Nach dem Einfügen eines Bildes und dem Wechsel zu „Formatiert“ kann bei
  der Eingabe der Bildbeschreibung nach dem ersten Zeichen der Cursor
  an eine andere Stelle springen.
- In der Markdown-Ansicht mit Syntaxfarben kann eine zusätzliche weiße
  Fläche das Layout verschieben, sodass sich die unteren Schalter überlagern.

Funde mit erwarteter und tatsächlicher Wirkung sowie kurzen Schritten
festhalten. Fehler im vereinbarten Umfang beheben, denselben Ablauf im
Browser erneut prüfen und betroffene Fälle aus Punkt 7 gezielt nachtesten.
Verbleibende bestätigte Fehler und offene automatisierte Nachprüfungen in
[BUGS.md](../../BUGS.md) beziehungsweise im [Testbedarf](../testbedarf.md)
festhalten.

Die Ergebnisse stehen im [Bericht zur Browsererkundung](editor-anhang-browser-erkundung.md).
Beginn und Ende der Browsererkundung mit Datum, Uhrzeit und Zeitzone
festhalten. Die gemessene Dauer der Erkundung und die Zeit für Korrekturen
und Nachtests getrennt angeben.

- **Kurzbilanz.** Anzahl der ausprobierten Abläufe und aussagekräftigen
  Kombinationen, der bestätigten Hinweise, der selbst gefundenen Fehler,
  der im Nachtest bestätigten Korrekturen und der offenen Fehler nennen.
  Wiederholungen desselben Ablaufs zur Bestätigung zählen als Nachtest.
- **Geprüfte Abläufe.** Pro Ablauf knapp den Ausgangszustand, die wesentlichen
  Schritte und das beobachtete Ergebnis erfassen. Relevante Unterschiede wie
  Ansicht, Fensterbreite, Editor-Modus und Eingabeart mitführen. So lässt sich
  ein später gemeldeter Fehler mit dem tatsächlich geprüften Ablauf abgleichen.
- **Auswirkungen.** Pro Fund beschreiben, woran er auffiel und was er für die
  Bedienung bedeutet, etwa eine überlappende Aktion, eine unterbrochene
  Eingabe oder ein falsches Ergebnis beim Speichern. Technische Ursache
  und Ergebnis der Korrektur angeben, soweit sie geprüft sind.
- **Ertrag.** Festhalten, welche Abläufe offen blieben und welchen Mehrwert
  die Erkundung gegenüber den gezielten Tests aus Punkt 7 hatte. Kurz
  einschätzen, ob sich ein weiteres solches Zeitfenster lohnt.

## Erste Ausbaustufe

- PNG und JPEG als Anhänge der konkreten Mitteilung oder Ticketnachricht
  behandeln. Die Dateiauswahl legt das Bild in die Anhangsliste unter dem
  Editor. Aus der Liste lässt es sich an der Cursorposition in den Text
  setzen. `Strg+V` aus der Zwischenablage hängt ein Bild an und platziert
  es direkt am Cursor.
- In „Formatiert“ erscheint das eingesetzte Bild, in Markdown ein
  Bildverweis wie `![Fehlermeldung beim Anmelden](/editor-bilder/<id>)`.
  Alternativtext, Position und Bildidentität bleiben beim Wechsel erhalten.
  Entfernen im Text lässt das Bild als Anhang verfügbar. Löschen in der
  Anhangsliste entfernt auch die Platzierungen im Entwurf.
- Eine Nachricht darf nur aus einem Bildanhang bestehen. Text oder
  mindestens ein gültiger Anhang genügen als Nachrichteninhalt.
  Die Bildbeschreibung ist freiwillig. „Bildanhang“ ist die neutrale
  Beschriftung. Bei einem Ladefehler erscheint „Bild konnte nicht geladen werden“.
- Dieselbe Funktion beim Verfassen von Admin-Mitteilungen, bei der bestehenden
  Anfrageerstellung und in Ticketantworten verwenden. Interne Admin-Notizen
  folgen den bestehenden Regeln für interne Nachrichten.
- Die Mitteilungsvorschau, den Posteingang, die Versandhistorie und den
  Ticketverlauf anbinden. Bilder skalieren bis zur Inhaltsbreite und behalten
  ihr Seitenverhältnis. Nicht im Text platzierte Bilder erscheinen unter
  der Nachricht. Ein Klick, Tipp oder eine Tastaturaktion öffnet aus der
  Vorschau oder Nachricht die Großansicht. Im Editor dient der Klick zur
  Auswahl. Der Editor bleibt im Normal- und Vollbild bedienbar.

Startwerte sind **drei Anhänge pro Beitrag**, **5 MB pro
Upload**, **höchstens 8192 Pixel pro Eingabekante und 20 Megapixel**,
**1920 Pixel auf der längsten gespeicherten Kante** sowie **2 MiB je
verarbeitetem Bild**. Detailreiche Bilder werden bei Bedarf weiter
proportional verkleinert. Das Speicherbudget je Entwurf ergibt sich aus dem
höheren Größenlimit für Bilder oder Dateien mal der erlaubten Anhangszahl.
Das Kontobudget ist das Entwurfsbudget mal der erlaubten Anzahl offener
Entwürfe mit Anhängen. Es zählt die gespeicherte Größe nach der
Bildverarbeitung.
Unveröffentlichte Anhänge laufen nach **24 Stunden** ab.
Beide Grenzen gelten auch bei mehreren Tabs.
Die Bildbeschreibung ist auf 160 Zeichen begrenzt. Bilddaten und
Bildbeschreibung zählen getrennt vom Nachrichtentext. In der bestehenden
Konfiguration gibt es einen Abschnitt „Uploads“ mit getrennten
Upload-Limits für Nachrichtenbilder, PDF-, ZIP- und TXT-Anhänge sowie Avatare.
Die bisherigen Avatar-Anforderungen an Dateitypen und Ausgabegröße bleiben
maßgeblich.

## Umsetzung

### 1. Bildprüfung und Speicherung

- Das vorhandene Profilbildverfahren auf gemeinsam nutzbare Bildprüfung
  untersuchen. Die Prüfung des tatsächlichen PNG-/JPEG-Formats und der Abmessungen
  vor dem vollständigen Dekodieren wiederverwenden, soweit der Vertrag passt.
  Nachrichtenbilder erhalten eigene Ausgabegrößen und dürfen transparent bleiben.
- Den Datenstrom serverseitig begrenzen. Bild beim Dekodieren prüfen und neu
  speichern, JPEG-Orientierung beim Verarbeiten berücksichtigen und
  Originaldatei sowie unnötige Metadaten verwerfen. Unlesbare oder zu große
  Ergebnisse mit einer verständlichen Meldung ablehnen.
- Eine eigene Bildtabelle im aktuellen H2-Schema und das passende JPA-Modell
  anlegen. Bild-ID, geprüfter Typ, Abmessungen, Erstellzeit und vorbereitete
  Bilddaten speichern. Im Nachrichtentext steht nur der kanonische Verweis.
  Die Bildbytes werden erst beim Bildabruf geladen.
- Jedes Bild ist genau einem Entwurf, einer Mitteilung oder einer einzelnen
  Ticketnachricht zugeordnet. Fremdschlüssel und passende Bedingungen für
  diese Zustände sichern die Zuordnung und das Löschen mit dem jeweiligen
  Nachrichtendatensatz. Ein Entwurf erhält eine serverseitig vergebene
  Kennung und ist an die Anmeldung und den konkreten Editorentwurf gebunden.
  Zwei Vorgänge oder Browser-Tabs dürfen einander keine Uploads zuordnen.

### 2. Upload im gemeinsamen Editor und Markdown

- Die Bildaktion liegt in beiden Editorgrößen in der Werkzeugleiste.
  Sie öffnet die Mehrfachauswahl des nativen Vaadin-Uploads.
  Die aufklappbare Anhangsliste unter dem Editor nimmt auch abgelegte
  Dateien entgegen. Sie zeigt eine
  Miniatur und bietet Einfügen am Cursor, Bearbeiten und Löschen.
  Bildbeschreibung und Großansicht verwenden Cosmos-Dialoge. Die
  Fachregeln liegen auf dem Server.
  [Vaadin Upload](https://vaadin.com/docs/latest/components/upload/file-handling)
  · [HugeRTE](https://hugerte.org/)
- Den Cursor beim Öffnen merken und nach Einfügen oder Abbrechen wieder
  in die Eingabe zurückkehren. Bilder aus der Zwischenablage an denselben
  geprüften Upload-Ablauf übergeben. Dialog und Upload auch bei maximiertem
  Editor erreichen. Ein fehlgeschlagener Upload lässt den bisherigen
  Entwurf weiterbearbeiten. Vorschau und Absenden warten bei einem laufenden Upload.
- `RichTextContent` und `RichTextMarkdown` gemeinsam erweitern. Nur
  kanonische Bildreferenzen der Anwendung und einen sicheren Alternativtext
  durchlassen. URLs außerhalb dieses Formats, eingebettete Bilddaten und
  fremde Bildattribute beim Einfügen und Anzeigen abweisen. Der Browser
  darf eingefügtes HTML mit fremden Bildquellen auch im Editor nicht vorab
  laden. Eigentum und Entwurfszuordnung bei der Servervalidierung prüfen.
- In Markdown den Alternativtext bearbeiten und den gesamten Bildverweis
  löschen können. In „Formatiert“ ein Bild auswählen, den Alternativtext
  ändern und das Bild entfernen können. Die Feldhilfe zeigt ein kurzes
  Beispiel in Deutsch und Englisch. Ein Moduswechsel lädt das Bild aus
  derselben Datei und löst keinen zweiten Upload aus.

### 3. Vorschau, Versand und Ticketverlauf

- Die vorhandenen Versand- und Ticketservices verwenden. Vor der Vorschau
  und erneut beim Speichern prüfen, ob alle Referenzen zum aktuellen Entwurf
  gehören. Anhangsliste, Bild und Alt-Text fließen in die Vorschauprüfung ein. Hinzufügen,
  Entfernen oder Austausch machen eine zuvor geprüfte Vorschau veraltet.
  Ein reiner Moduswechsel mit gleichem Inhalt erhält die Freigabe.
- Die Bilder erst beim erfolgreichen Senden, Anlegen oder Antworten in
  derselben Datenbanktransaktion an genau die entstandene Nachricht hängen.
  Ein Fehlschlag lässt den Entwurf samt Bildern zur Korrektur bestehen.
  Wiederholter Mitteilungsversand verwendet den bisherigen Anforderungsschlüssel
  und erzeugt keine zweite Nachricht oder Bildkopie. Gleichzeitige
  Übernahme, Löschung und Bereinigung müssen konsistent bleiben.
  Alle Bilder aus der aktuellen Anhangsliste übernehmen, einschließlich
  solcher ohne Platzierung im Text. Übrige Dateien mit dem abgeschlossenen
  Entwurf bereinigen.
- Die vorhandene formatierte Anzeige an allen genannten Stellen verwenden.
  Für einen im aktuellen Zusammenhang fehlenden Bildabruf den Alternativtext
  als Rückfall erhalten. Ein Bild erscheint erst im Detail der Nachricht,
  damit Listen, Glocke und Zähler weiterhin ohne Bilddaten arbeiten können.

### 4. Bildabruf, Rechte und Lebensdauer

| Zustand | Wer darf das Bild abrufen? | Wann wird es entfernt? |
| --- | --- | --- |
| Entwurf | Aktuell berechtigte Anmeldung für genau diesen Entwurf | Löschen aus der Anhangsliste, endgültiges Verwerfen oder Ablauf des Entwurfs. Entfernen im Text hebt nur die Platzierung auf. |
| Mitteilung | Empfänger mit aktuell sichtbarem Posteingangseintrag und Absender mit Zugriff auf seine Versandhistorie | Wenn die bestehende Bereinigung die Mitteilung endgültig löscht. Ausblenden im Posteingang wirkt nur für den betreffenden Empfänger. |
| Ticketnachricht | Personen, die diese konkrete Nachricht gemäß Ticketregeln lesen dürfen. Interne Notizen sind nur über den berechtigten Adminzugriff sichtbar. | Zusammen mit der Ticketnachricht. Das Schließen des Tickets erhält die Bilder im Verlauf. |

- Die Bildroute bleibt anwendungseigen. Jeder Abruf überprüft Anmeldung,
  aktuelle Rechte, Wartung und die Zuordnung anhand des Elternobjekts.
  Der Bildlink ist nur eine Kennung. Fehlende und fremde Bilder liefern
  dieselbe neutrale Antwort. Nur den geprüften Bildtyp ausliefern sowie
  privaten Cache-Schutz und `nosniff` setzen.
- Das Umschalten zwischen Ticketentwürfen verhält sich wie bei Textentwürfen.
  Abbrechen des Bilddialogs räumt dessen unbenutzten Upload auf. Die
  Ablaufbereinigung entfernt hängen gebliebene Entwürfe nach Fristablauf.
  Versand und Bereinigung prüfen den Entwurfszustand unmittelbar vor der
  Übernahme bzw. Löschung, damit veröffentlichte Bilder erhalten bleiben.
- Kontolöschung und die bestehende Mitteilungsbereinigung mitprüfen.
  Eine bereits gesendete Nachricht kann nach den bestehenden Regeln für
  Empfänger sichtbar bleiben. Die Bilddatei folgt dabei der Nachricht,
  während offene Bildentwürfe des gelöschten Kontos entfallen.

## Prüfungen und Abnahme

- **JUnit und isolierte Datenbank.** Format-, Byte-, Abmessungs- und
  Mengenlimits, korrekte Neucodierung, Markdown-Rundweg mit Alternativtext,
  Eigentums- und Zugriffsregeln, Abbruch, Fristablauf sowie fehlgeschlagener
  und wiederholter Versand. Fremde Entwürfe, fremde Nachrichten, interne
  Notizen aus Antragstellersicht und entzogene Zugriffe ausdrücklich prüfen.
- **Gezielte Browserfälle nach Freigabe.** PNG als Anhang hochladen und
  einen Screenshot aus der Zwischenablage einsetzen. Modus wechseln,
  Bildbeschreibung ändern, erneut prüfen und beim Empfänger vergrößern.
  Eine reine Bildnachricht und das Entfernen einer Platzierung prüfen.
  Im Ticket mit JPEG auf schmalem Bildschirm und im Vollbild
  arbeiten. Für Antragsteller sichtbare Antwort und interne Notiz getrennt prüfen,
  einschließlich Abruf mit dem falschen Konto. Abbruch und fehlerhaften
  Upload in einem der vorhandenen Abläufe abdecken. Dauerhafte Prüfungen bei
  der Umsetzung mit dem [Testbedarf](../testbedarf.md) abgleichen.
- **Gemeinsame Sichtung.** Dialog, Fokus, Rückmeldung und Bilddarstellung auf
  Desktop und Smartphone ansehen. Mitteilung, Anfrageerstellung, Antworten
  im Portal und in der Administration sowie interne Admin-Notizen bieten
  den gleichen Bildablauf. Die Zugriffsprüfung gilt auch bei einer direkt
  aufgerufenen Bildadresse.

## Reihenfolge und Aufwand der Folgearbeiten

Die Sammelliste baut auf der bereits umgesetzten ersten Ausbaustufe auf.
Die Folgearbeiten laufen auf `feature/editor-und-cosmos-folgearbeiten`.

1. Variante B mit Mehrfachupload, einstellbarem Limit und sichtbarem Zähler
   umsetzen. Metadaten, gleichnamige Uploads, Aktionen und die drei
   Cosmos-Dialoge ergänzen. Grober Aufwand **ein bis zwei Arbeitstage**.
2. Darstellungsgröße und interne Bildverweise ergänzen. Die Anhangsanzeige
   in Vorschau, Postfach, Versandhistorie und Ticketverlauf abstimmen.
   Grober Aufwand **weitere ein bis zwei Arbeitstage**.
3. PDF, ZIP und Textdateien mit dem bestätigten Größen- und Mengenlimit als
   eigenes Paket ergänzen. Grober Aufwand **weitere zwei bis drei Arbeitstage**.
4. Den offenen Testbedarf gezielt abdecken. Danach zwei Stunden für die
   Browsererkundung aus Punkt 8 einplanen und die Ergebnisse auswerten.

Die Schätzung hängt vor allem von der Bedienung des Editors im Vollbild,
den Upload- und Downloadregeln sowie den Funden bei den Browserprüfungen ab.
