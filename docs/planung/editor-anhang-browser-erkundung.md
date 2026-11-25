# Browsererkundung zu Editor und Anhängen

| Zeitpunkt | Ortszeit am 25. November 2026 |
| --- | --- |
| Beginn | 04:14:02 Uhr MEZ |
| Ende | 06:14:16 Uhr MEZ |
| Dauer | 2 Stunden und 14 Sekunden |

Die Zeiten gelten für Europe/Berlin (UTC+01:00). Die Anwendung und die
Konten waren isoliert. Geprüft wurde mit Playwright Chromium sowie
separaten Profilen in installiertem Chrome und Edge. Einrichtung,
Korrekturen und gezielte Nachtests gehören zur jeweils eigenen Phase.

Die Erkundung ergab 123 unterschiedliche Abläufe mit auswertbaren
Beobachtungen. Das lokale Journal enthält 189 Versuche, davon
147 mit auswertbarem Ergebnis. Darin sind auch Wiederholungen zur
Eingrenzung enthalten. Nicht auswertbare Versuche fließen in die
123 Abläufe nicht ein.

15 Befunde wurden bestätigt. Zwei davon kamen aus deinen Hinweisen,
13 fielen in der Erkundung auf. Für 14 Befunde waren die Korrekturen
im ersten Nachtest nachgewiesen. Die Sprachkennzeichnung blieb zu diesem
Zeitpunkt offen. Ihr Nachtest steht in der Fortsetzung. Cursor und
Quellflächengröße teilten eine Ursache.

## Beobachtungen während der Erkundung

- **Cursor beim Alternativtext.** In der Markdown-Quelle nach dem Wechsel
  auf die erste Zeile eines eingefügten Bildes klicken. Hinter `![`
  mehrere Zeichen tippen. Das erste Zeichen blieb im Alternativtext,
  der Cursor sprang vor den Bildverweis und der restliche Text landete
  dort. Im Dialog „Bildbeschreibung bearbeiten“ blieben dieselben
  Eingaben an der richtigen Position.
- **Quelltext über der Fußleiste.** Langes Markdown mit Titel, HTML und
  Java-Code auf 390 px öffnen. Normal und maximiert ragte der Text über
  die Schreibfläche und die beiden Modusschalter. Beim Fokus erschien
  am Markdown-Text eine helle Umrandung. CodeMirror hatte seine
  Grundstile und die Auswahlbehandlung dem Shadow DOM des
  Vaadin-Feldes zugeordnet. Der Editor selbst liegt im Dokument.
  Die testweise korrigierte Zuordnung hielt den Cursor im Alternativtext
  und begrenzte den Scrollbereich oberhalb der Fußleiste. Der korrigierte
  Stand verwendet dieselbe Zuordnung.
- **Breite der Anhangsleiste.** In der Verwaltung endete die Liste am
  Desktop und Tablet rund 52 px vor der rechten Editorkante. Sie nutzte
  nur die erste Spalte des Rasters für Eingabe und Zeichenzähler.
  Bei 320 px brach ein langer Dateiname so oft um, dass die ersten
  sichtbaren Teile der Zeile weder den Namen noch beide Aktionen zeigten.
  Mit voller Breite und einer kompakteren Zeile waren beide Aktionen
  in der ersten Ansicht erreichbar.
- **Verweigerter Abruf eines Ticketanhangs.** Der Dateiabruf aus einem
  fremden Testkonto lieferte für den ZIP-Anhang im Wiederherstellungsticket
  HTTP 500 ohne Dateidaten. Die Antragstellerin und die Verwaltung konnten
  dieselbe Datei herunterladen. Ein nicht freigegebenes PDF einer
  Benachrichtigung lieferte wie erwartet HTTP 404. Dieselbe Abweichung
  trat bei einer internen Notiz auf. Der PDF-Download funktionierte für
  den berechtigten Bearbeiter. Die anfragende Person sah die Notiz
  regulär nicht und erhielt beim direkten Abruf ebenso wie das dritte
  Konto HTTP 500 ohne Dateidaten.
- **Linktext für Dateiversionen.** Die Liste unterscheidet gleichnamige
  Dateien einschließlich tatsächlich vergebener Dateinamen mit Nummer.
  Die Downloads enthielten die jeweils ausgewählten Daten. Für
  `Protokoll.txt` und `Protokoll (3).txt` schlug der Linkdialog jedoch
  denselben Linktext `Protokoll.txt` vor.
- **Unbegrenzte Anhangsanzahl.** Nach dem Speichern von null scheiterten in
  einem neuen Entwurf die ersten beiden Dateien mit HTTP 500, auch bei
  drei Einzelauswahlen mit Abstand. Ab dem dritten Upload wurden gültige
  Dateien übernommen. Die Oberfläche zeigte die fehlgeschlagenen Uploads
  nicht an. Dieselbe Viererauswahl war bei einem festen Limit von vier
  vollständig erfolgreich. Die Browsersteuerung auf ein festes Limit
  zu setzen, während der Serverwert null blieb, änderte den Befund nicht.
  In Vaadin 25.3.5 lehnt die native serverseitige Upload-Komponente den
  eingetragenen Wert −1 als Obergrenze ab, obwohl die Browserkomponente
  ihn für unbegrenzte Uploads verwendet.
- **Rückfall bei einem fehlenden Bild.** Ein Inline-Bild ließ sich per
  Eingabetaste öffnen und als Original betrachten. Bei einem gezielt
  ausgelösten HTTP 404 verschwand das Bild wie vorgesehen. Der weiterhin
  in der Vorschau hinterlegte Alternativtext fehlte in der Ersatzanzeige.
- **Sichtbarkeit eines Uploadfehlers.** Wird über das Werkzeugleistensymbol
  nur eine ungültige Datei ausgewählt, bleibt die Fehlermeldung hinter der
  geschlossenen Anhangsleiste. Eine gültige Datei aus derselben Auswahl
  verdeckt die Fehlermeldung zu der anderen Datei, weil ihr Uploadstart
  den Status löscht. Das betraf auch den Serverfehler zu einer Datei
  mit ungültigem PDF-Inhalt neben einer gültigen ZIP-Datei. Ein
  simuliertes HTTP 503 für eine gültige Datei blieb ebenfalls ohne
  Meldung. Der Entwurf blieb erhalten und derselbe Upload war nach
  Wiederherstellung der Verbindung möglich.
- **Dateiaktion bei vollem Anhangslimit.** Die deaktivierte Upload-Komponente
  verhinderte weitere Anhänge wie vorgesehen. Im Vollbild sah die
  Dateiaktion trotzdem verfügbar aus und reagierte beim Antippen nicht.
- **Meldung zum Speicherbudget.** Nachdem das Konto mit offenen Entwürfen
  das Budget erreicht hatte, zeigte die Anwendung den allgemeinen Hinweis
  zu erlaubten Dateiformaten und Einzelgrößen. Der Grund der Ablehnung
  war damit für die gültige Textdatei nicht erkennbar.
- **Anhangsmenü schließt sich beim Warten.** Auf dem Smartphone öffnete
  sich das Drei-Punkte-Menü, verschwand aber nach kurzer Zeit ohne eine
  weitere Eingabe. Im 15-Sekunden-Lauf wurde die zugehörige Listenzeile
  im Abstand von fünf Sekunden ausgetauscht. Die Mitteilungsverwaltung
  prüft in diesem Takt den Wartungszustand und setzt bei jeder Abfrage
  den Aktivzustand des Formulars. Vaadin 25.3.5 baut den Renderer der
  `VirtualList` bei diesem Aufruf neu auf.
- **Tastaturfokus nach der Feldhilfe.** Nach `Alt+0` und „Schließen“
  gelangten Tastendrücke zum formatierten Editor, erzeugten aber keinen
  Text. Auch nach Ende der Schließanimation war ein erneuter Fokus
  nötig. Mit der öffentlichen Fokusfunktion des Editors ließ sich an
  derselben Stelle weiterschreiben. Die Markdown-Ansicht nahm den Text
  bereits direkt wieder an.
- **Wiederholen in Markdown unter Windows.** `Strg+Umschalt+Z` stellte
  einen rückgängig gemachten Schritt nicht wieder her. `Strg+Y` wirkte.
  CodeMirror belegt die beiden Kürzel je nach System. Die Feldhilfe
  zeigt `Strg+Umschalt+Z` an.
- **Rückmeldung zu einem übernommenen Bildverweis.** Ein Bildverweis aus
  einem anderen Entwurf stoppte die Vorschau wie vorgesehen. Die Meldung
  erklärte eine vermeintlich nicht verfügbare Benachrichtigungsfunktion
  und empfahl Neuladen. Ein Hinweis zu dem unzulässigen Verweis hätte die
  Korrektur erklärt. Nach Entfernen des Verweises war die Vorschau mitsamt
  der eigenen PDF-Datei ohne Neuladen nutzbar.

### Sprachkennzeichnung der Wiederherstellungshilfe

„Deutsch“ und „Englisch“ übersetzen die Seite, den Editor und die
Bedienelemente. In der deutschen Auswahl bleibt das nächste wirksame
`lang`-Attribut für die Überschrift `en`. Das blieb nach DE → EN → DE
reproduzierbar. Hilfsmittel erhalten dadurch für deutschen Text die
falsche Sprachangabe. Der Befund ist im Fehlerregister erfasst.

## Geprüfte Kombinationen

- PNG und JPEG gemeinsam direkt im
  formatierten Editor abgelegt und in derselben Reihenfolge angezeigt.
  Beim Ablegen von PDF und ZIP über der Liste wurde der letzte freie
  Platz belegt und das Limit erklärt. Das Löschen eines platzierten
  JPEG entfernte seine Markdown-Referenz. Die Feldhilfe blieb auf 320 px
  im Vollbild erreichbar.
- Ein PDF ohne Nachrichtentext war in Vorschau, Posteingang und
  Versanddetails herunterladbar. Auf dem Smartphone öffnete ein Tipp auf
  die Avatargruppe die Suche für die zugehörige Mitteilung.
- Im eingeschränkten Wiederherstellungsflow ging ein Zwischenablagebild
  als alleiniger Anfrageinhalt durch. Eine Antwort mit ZIP-Verweis und
  Java-Code blieb im Ticket sichtbar. Mit der im Browser korrigierten
  Dokumentwurzel blieben vier eingegebene Leerzeichen im Code erhalten.
- Die Verwaltung speicherte das gemeinsame Mengenlimit eins. Im neuen
  Entwurf befüllte eine Textdatei den einzigen Platz. Ein bereits
  geöffneter Entwurf zeigte zuvor noch seine vorherige Einstellung.
  Eine Textdatei mit genau 5 MiB war hoch- und herunterladbar. Bei einem
  Bildlimit von 6 MiB lehnte der Server dieselbe Datei mit einem weiteren
  Byte ab. Nach Löschen der großen Datei war der Upload wieder verfügbar.
- Die Eingabe im Bildbeschreibungsdialog blieb auch nach einem Wechsel
  zurück zu „Formatiert“ stabil. Das Löschsymbol leerte den Wert, die
  erneute Eingabe blieb vollständig erhalten. Der gespeicherte Text
  erschien anschließend an der Platzierung und in der Markdown-Quelle.
- Der Download per Doppelklick lieferte das PDF mit Originalnamen und
  den erwarteten Daten. Doppelklick auf das JPEG zeigte das Original
  in der Großansicht. Eine Tabelle mit Bild sowie Dateiverweise im
  Blockzitat und der nummerierten Liste überstanden den Moduswechsel
  und waren in der Vorschau nutzbar.
- Beim Wechsel zwischen zwei Vorgängen blieben die Anhänge beim
  jeweiligen Entwurf. Ein interner Vermerk blieb auch nach der Rückkehr
  intern. Eine neue öffentliche Antwort wurde während der eigenen Eingabe
  angezeigt, ohne Text und Datei des anfragenden Kontos zu verlieren.
  Nach dem Schließen des Vorgangs blieb die gesendete Datei abrufbar.
- Die Wiederherstellungshilfe erhielt Text und Anhang beim Wechsel zwischen
  Deutsch und Englisch. Ein synthetisches PNG mit 2,1 MB Eingabedaten
  wurde jeweils bei 3 MiB akzeptiert und bei 1 MiB abgelehnt, unabhängig
  von der Einstellung für die jeweils andere Bildart.
- Nach dem Löschen einer Mitteilung aus dem persönlichen Postfach lieferte
  ihr ehemaliger Anhang dem Empfänger HTTP 404. Die Versandhistorie des
  Absenders lieferte weiterhin dasselbe PDF. Beim Wechsel des Vorgangs
  während eines verzögerten Uploads gelangte die Datei in keinen anderen
  Entwurf. Ein neuer Versuch im ursprünglichen Vorgang gelang.
- Per emulierter Fingergeste ließ sich der native Ziehgriff auf 390 px in
  „Formatiert“ und „Markdown“ benutzen. Beide Änderungen um je 90 px
  blieben beim Moduswechsel erhalten. Im Vollbild passten sich die
  Schreibfläche und die rechten Werkzeuge an eine Vergrößerung bis 130 % an.
- Java-Code war im Ticket farbig, in der Markdown-Quelle blieb der
  Codeinhalt neutral. Bei der simulierten Kopieraktion blieben die vier
  Leerzeichen sowie Umlaute, spitze Klammern und kaufmännisches Und
  unverändert. Ein Block mit unbekannter Sprache blieb im Ticket neutral.
- Nach 30 Minuten und 19 Sekunden ohne offene Tabs war die normale
  Testsitzung abgelaufen. Die Hilfe führte zur Anmeldung, der alte
  Dateilink zur Startseite. Es wurde keine Datei ausgeliefert. Bei einem
  getrennten offenen Entwurf blieb die Eingabe über 20 Minuten und
  19 Sekunden erhalten. Nach einer Änderung war die Vorschau mit beiden
  ursprünglichen Anhängen nutzbar.
- In der Wartungsphase blieb der offene Mitteilungsentwurf erhalten und
  die Vorschauaktion war gesperrt. Die anfragende Person konnte den
  Ticketanhang nach Ende der Wartung wieder abrufen. Die Verwaltung
  behielt ihren Zugriff.
- Bei zwölf Anhängen ließ sich bis zum letzten Eintrag scrollen und
  genau diese Datei entfernen. Das während eines anderen Stapels auf
  zwei gesenkte Limit ließ nur die ersten zwei Dateien zu und erklärte
  die Ablehnung der übrigen.
- Nach Abbruch einer langsam übertragenen Datei waren Text und
  Dateiauswahl weiter nutzbar. Ein Bild aus einem verzögerten
  Zwischenablage-Upload wurde auch nach einem Moduswechsel genau einmal
  eingefügt. In einer veröffentlichten Mitteilung erhielten beide
  ausgewählten Testkonten das Inline-Bild und die zwei Anhänge.
- Beim Löschen einer mehrfach verlinkten Datei blieben die beiden
  Linktexte als normaler Text stehen. Die gespeicherte Adresse lieferte
  danach HTTP 404. Ein begrenzender Speicherstand gab nach dem Löschen
  eines anderen Anhangs den Upload im zweiten Entwurf wieder frei.
- Ein gedrosselter Download von 4 MiB dauerte 31 Sekunden. Die Antwort
  ließ sich währenddessen weiterschreiben und die Datei war vollständig.
  Der Wechsel zwischen Hoch- und Querformat ließ Quelle und Anhang im
  maximierten Editor erhalten.

## Nachprüfungen der Korrekturen

Korrekturen und gezielte Nachprüfungen liefen von 06:14:36 bis 06:38:20 Uhr
MEZ. Die neun interaktiven Browsernachprüfungen verwendeten das neu gebaute Image
`sha256:4c9776c896eaaec24d0f095875df027bb8fac3ef991ad416244a34b54aa9f660`.
Der automatisierte Editorlauf lief auf diesem Image mit **5 von 5 Fällen
auf Deutsch und 5 von 5 auf Englisch** durch.
Die Avatargruppe bestand auf demselben Image mit **2 von 2 Fällen je Sprache**.
Der Fall im Versandarchiv tippte die Gruppe in einem Browserkontext mit
emuliertem Touch an und prüfte die Suche für die ausgewählte Mitteilung.

| Prüffall | Beobachtetes Ergebnis am neuen Stand |
| --- | --- |
| Markdown auf 320 px | Alle Zeichen blieben im Alternativtext. Die normal große und die maximierte Schreibfläche scrollten vollständig oberhalb der Fußleiste. „Formatiert“ übernahm den Text. |
| Tastaturhilfe und Wiederholen | Nach `Alt+0` und Schließen war sofortiges Weiterschreiben möglich. Der dauerhafte Editorfall prüfte `Strg+Umschalt+Z` nach einer Änderung im Alternativtext. |
| Breite und Menü | Die Anhangsleiste reichte bis zur rechten Editorkante. Ein langer Dateiname ließ beide Aktionen erreichbar. Das Menü blieb über ein Wartungsintervall hinaus offen und öffnete anschließend den Beschreibungsdialog. |
| Unbegrenzte Anzahl und Dateinamen | Der dauerhafte Browserfall lud vier gültige Dateien zusammen hoch und erhielt bei der zweiten gleichnamigen Datei den nummerierten Linktext. |
| Ablehnung und Transfer | Die ungültige Datei öffnete den Anhangsbereich mit einer Meldung. Die Meldung blieb mit einer gültigen Datei aus derselben Auswahl sichtbar. Nach simuliertem HTTP 503 erschien eine Transfermeldung. Der erneute Upload gelang. |
| Dateiaktion und Speicherbudget | Bei voller Anzahl war die Dateiaktion auch im Vollbild deaktiviert. Löschen schaltete sie wieder frei. Vier Dateien mit je 5 MiB erreichten das Entwurfsbudget. Die nächste Datei erhielt einen konkreten Speicherhinweis und ließ sich nach Löschen hochladen. |
| Bildersatz und fremder Entwurfsverweis | Die Ersatzanzeige zeigte den Alternativtext. Ein Verweis aus einem anderen Entwurf stoppte die Vorschau mit einem Hinweis zu Anhängen. Die eigene PDF-Datei blieb nach der Korrektur in der Vorschau verfügbar. |
| Ticketrechte | GET und HEAD lieferten für berechtigte Sitzungen HTTP 200. Das fremde Konto erhielt HTTP 404 für die öffentliche ZIP-Datei. Bei internen PDF- und Bildanhängen erhielten auch Antragsteller HTTP 404, während der Verwaltungszugriff funktionierte. |

Im ersten Aufbau des Browser-Images fiel ein bestehender 2FA-Test aus,
weil seine Test-UI vor dem Ende verloren ging. Die Testinstanz hält
die UI jetzt bis zum Abbau. Die vier gezielten Fälle und der folgende
Imageaufbau liefen erfolgreich.

Der Produktionsbuild mit den 212 gezielten JUnit-Prüfungen der Anwendung
und die 51 Prüfungen der Browserauswahl waren erfolgreich. Die noch offenen
automatisierten Varianten stehen im [Testbedarf](../testbedarf.md#browser-tests).

Das lokale Journal liegt unter `D:/VaadinSpringApp/browser-runs/editor-erkundung-2f4d9187/observations.json`.
Die Einzelnachweise für den korrigierten Stand stehen unter
`D:/VaadinSpringApp/browser-runs/editor-erkundung-6e71f0c4/observations.json`.

## Ertrag der Erkundung

Die schnelle Standardabfolge beim Upload und in der Vorschau hatte im
gezielten Browserlauf funktioniert. Im längeren Gebrauch schloss eine
Statusabfrage das Aktionsmenü. Ein schneller Test konnte noch vor dem
Schließen klicken. Mehrere Zeichen pro Eingabe, längere Dateinamen und
schmale Browserfenster machten weitere sichtbare Probleme erkennbar.
Die Fälle mit einem geänderten Limit und einem Wechsel in einen anderen
Vorgang zeigten, welche Entwurfsdaten in solchen Zwischenzuständen erhalten
blieben. Das war sowohl für die Bedienung als auch für die Datenzuordnung
aussagekräftig.

Ein vergleichbares Prüffenster lohnt sich bei Änderungen, die Eingabe,
Fokus, Upload und mehrere Ansichten verbinden. Gezielte Browserfälle
halten die wichtigsten dieser Verträge nach der Korrektur dauerhaft fest.
Die Touch-Gesten wurden im Browser emuliert. Die Dateiauswahl und
Zwischenablageaktionen verwendeten synthetische Dateien. Ein physisches
Smartphone und dessen Systemdialoge waren nicht Teil dieses Laufs.

## Fortsetzung am Vormittag

Die Fortsetzung begann um **09:32:38 Uhr MEZ** und endete um
**11:17:05 Uhr MEZ**. Die sechs Browserabschnitte dauerten insgesamt
**1 Stunde, 11 Minuten und 11 Sekunden**, einschließlich der beobachteten
Pausen im offenen Editor. Build- und Korrekturzeiten zwischen den Abschnitten
zählen nicht dazu. 151 von 176 protokollierten Versuchen ergaben
auswertbare Beobachtungen. Die Zahl umfasst Nachprüfungen und Wiederholungen.

Vier neue Befunde wurden korrigiert und nachgeprüft. Sie betrafen Codeblöcke,
verzögerte Zwischenablagebilder innerhalb derselben Ansicht, nummerierte
Listen und Rückgängig/Wiederholen beim Wechsel zu Markdown. Auch die zuvor
offene Sprachkennzeichnung einer einzelnen Seite ist korrigiert. Zwei
Befunde bleiben offen. Sie betreffen einen laufenden Upload beim
Ansichtswechsel und den Sprachwechsel zwischen zwei Tabs derselben Sitzung.

Die erste Browserphase der Fortsetzung lief von **09:32:38 bis 09:44:19 Uhr MEZ**
mit neu angelegten, isolierten Testkonten. Von 70 protokollierten Versuchen
ergaben 59 Beobachtungen. Darunter sind Wiederholungen, die einen anderen
Browserzustand oder den Auslöser geprüft haben.

- Alle sechs Überschriften, Grundformatierungen, Ausrichtungen, Listen,
  Zitate und Linkziele blieben im Rundweg zwischen „Formatiert“ und Markdown
  erhalten. Eine Tabelle mit einfacher Kopfzeile wurde als Markdown exportiert.
  Verbundene Kopfzellen mit Zitat und Link blieben als HTML erhalten.
- HTML, JavaScript, CSS, PHP, Ruby, Python, Java, C, C# und C++ wurden in
  der Vorschau eingefärbt. Zwei Blöcke ohne bekannte Sprache blieben
  einfarbig in Monospace. Die Quelle färbte Überschriften, HTML und Links.
  Der Java-Inhalt in der Quelle blieb einfarbig.
- Bei 320 px blieben Fußleiste, Vollbild und Feldhilfe bedienbar. Nach
  `Alt+0` war Weiterschreiben möglich. Escape führte zum kleineren Feld
  zurück und behielt den Entwurf.
- PDF, ZIP und JPEG ließen sich gemeinsam aus Markdown anhängen. Der
  Zähler ging nach bestätigtem Löschen von drei auf zwei zurück. Die
  Bildbeschreibung und die Größenwahl erreichten den Posteingang.
  Der PDF-Download aus der Nachricht hatte den Originaldateinamen und
  stimmte bytegenau. Im Wiederherstellungsticket blieb ein TXT-Anhang
  neben farbigem Code und einer Tabelle erhalten.
- Zwei Befunde wurden reproduziert. Die öffentliche Startseite und
  die Wiederherstellungshilfe behielten `lang=en` auch mit deutscher
  Überschrift. Ein mit vier Backticks begonnener Codeblock verlor bei
  der Eingabe von drei Backticks die Zeichen und beendete den Block.
  Nachtests am korrigierten Stand laufen.

Die Messung und das Journal liegen unter
`D:/VaadinSpringApp/browser-runs/editor-erkundung-8e1be0fb/continuation-timing.json`
und `D:/VaadinSpringApp/browser-runs/editor-erkundung-8e1be0fb/continuation.json`.

Die zweite Browserphase lief von **09:50:42 bis 10:01:24 Uhr MEZ**.
21 der 22 protokollierten Versuche ergaben auswertbare Beobachtungen.

- Die Seitensprache folgte auf der Startseite und in der eingeschränkten
  Wiederherstellungshilfe beiden Sprachwechseln und blieb nach Neuladen korrekt.
  Der 2FA-Browserfall mit Wechsel in beide Richtungen bestand auf Deutsch
  und Englisch. Der Fehler ist im Fehlerregister geschlossen.
- Vier öffnende Backticks ließen drei Backticks im Inhalt stehen. Nach
  Rückgängig und Wiederholen war die gemerkte Länge noch verloren. Die
  Korrektur wurde auf den Zustand in der Rückgängig-Historie erweitert.
- Getrennt geprüft wurden das Einfügen und Löschen von Zeilen und Spalten,
  Zeilen- und Zellüberschriften, eine Fußzeile, Kopieren und Einfügen einer
  Zeile sowie das Verbinden und erneute Aufteilen einer Zelle nach dem
  Markdown-Rundweg. Escape schloss Menüs und Linkdialog im Vollbild, und
  ein zweites Escape kehrte zum normal großen Editor zurück.
- `Alt+F10` und Tab erreichten die Werkzeuggruppen. Nach Escape ging die
  Texteingabe am vorherigen Cursor weiter. Strg+B, Strg+I und Strg+U ließen
  sich kombinieren und anschließend mit „Formatierung entfernen“ lösen.
  Die Vorschau akzeptierte 4.000 Zeichen. Bei 4.001 war das Feld ungültig
  und die Sendeaktion blieb geschlossen.
- Ein 1.200 px breites Bild wurde mit 240, 480 und 832 px dargestellt.
  Die mittlere Größe blieb im Markdown und in der Vorschau erhalten.
- Ein verzögerter Upload aus der Zwischenablage offenbarte eine Lücke
  in beiden Schreibansichten. Wer nach dem Einfügen weiter unten schrieb,
  fand das Bild in Markdown an der neuen Stelle. „Formatiert“ setzte das
  Bild an die ursprüngliche Stelle, versetzte aber den aktuellen Cursor
  zurück. Die Korrektur markiert den Einfügeort pro Upload und hält den
  aktuellen Schreibcursor. Der Nachtest folgt am nächsten Build.

Nachweise stehen unter `D:/VaadinSpringApp/browser-runs/editor-erkundung-5a5d28df/continuation.json`.

Die dritte Browserphase lief von **10:08:22 bis 10:14:30 Uhr MEZ**.
12 der 19 protokollierten Versuche ergaben auswertbare Beobachtungen.

- Nach dem verzögerten Upload blieb das Bild in beiden Ansichten am
  ursprünglichen Ort. Weiterschreiben erfolgte in der neuen Zeile. Bereits
  ersetzter Auswahltext blieb erhalten. Auch beim Wechsel ins Titelfeld
  blieb dessen Eingabefokus erhalten. Der neue gezielte Browserfall bestand
  auf Deutsch und Englisch.
- Nach Rückgängig und Wiederholen blieben die kürzeren Backticks und die
  Einrückung im Code. Im aus Markdown geladenen Block konnte eine letzte
  Zeile mit wörtlichen Backticks beim nächsten Enter noch verschwinden.
  Die Korrektur berücksichtigt die Zeile am Cursor und die im geladenen
  Code vorhandenen Backticks.
- Zwei Bilddateien erreichten per Drag-and-drop den Text in derselben
  Reihenfolge. Ein PDF landete in der Anhangsliste. Zwei nacheinander
  eingefügte Zwischenablagebilder am selben Punkt behielten ihre Reihenfolge
  in Markdown. Im formatierten Editor war sie nach der Cursor-Korrektur
  vertauscht. Die verbliebene Einfügeposition wird dort jetzt nach dem
  ersten Bild fortgeschrieben. Der Nachtest folgt.
- Im installierten Chrome und Edge blieb die lange Markdown-Quelle bei
  320 px bis zur letzten Zeile scrollbar. Die Fußleiste blieb frei.

Nachweise stehen unter `D:/VaadinSpringApp/browser-runs/editor-erkundung-86793928/continuation.json`.

Die vierte Browserphase lief von **10:20:43 bis 10:35:21 Uhr MEZ**.
28 der 30 protokollierten Versuche ergaben auswertbare Beobachtungen.
Der nach den Upload- und Codekorrekturen gebaute Stand bestand den
Editorlauf mit **6 von 6 Fällen auf Deutsch und
6 von 6 auf Englisch**. Beide Läufe verwendeten dasselbe Image
`sha256:cdb6e6b794433af084b17b0db5f90fa1204caf43beca4ef812a18253bfe6fe96`.
Der lokale Produktionsbuild mit 73 gezielten JUnit-Prüfungen, alle 39
Frontend-Offlinetests und die 51 Prüfungen der Browserauswahl waren grün.

- Beim ersten Enter nach dem Wechsel aus Markdown blieb eine letzte Zeile
  mit wörtlichen Backticks erhalten. Nach Rückgängig und Wiederholen
  blieben sowohl kürzere Backticks als auch die Einrückung im Codeblock.
- Zwei wartende Zwischenablagebilder erschienen in beiden Ansichten in
  Eingabereihenfolge. Nach einem simulierten Transferabbruch blieb der
  Text erhalten und der nächste Versuch legte genau einen Anhang an.
- In zwei Tabs derselben Testsitzung blieb das Bild dem einen Entwurf
  und das PDF dem anderen zugeordnet. Eine Tabelle mit 20 Spalten
  ließ sich in einer 320 px breiten Vorschau innerhalb des Panels scrollen.
  Im mobilen Ticket blieben Zitat, Link, Unterstreichung, Ausrichtung
  und gefärbter Python-Code gemeinsam erhalten. Die Browserauswahl
  bewahrte Einrückung, Sonderzeichen und die innere Leerzeile.
- Nach 10 Minuten und 28 Sekunden ohne Eingaben im ersten Tab blieb
  sein Entwurf mit einem Bild erhalten. Der zweite Tab hatte weiterhin
  zwei Dateien. Ein zusätzlicher Sprachwechsel in derselben Sitzung
  ließ allerdings die neue Vorschau im ersten Tab `Attachments · 1`
  anzeigen, während Überschrift und `lang` deutsch blieben. In zwei
  frisch geöffneten Tabs war derselbe Effekt reproduzierbar. Der Entwurf
  selbst blieb erhalten. Der Befund ist offen.
- **Offen:** Beim Ansichtswechsel während eines wartenden Bild-Uploads
  erscheint das Bild einmalig am neuen Schreibcursor. Beide Richtungen
  sind reproduziert und im Fehlerregister erfasst. Während die
  Schreibansicht gleich bleibt, sind Einfügeort und Schreibcursor abgesichert.
- Beim Variieren der Standardformatierungen blieb eine verschachtelte
  Hervorhebung ebenso erhalten wie ein Link mit eigenen Klammern und
  Titel. Die Umwandlung einer nummerierten Liste mit Startwert drei
  setzte die sichtbare Nummerierung dagegen wieder auf eins. Die
  Korrektur dieser Umwandlung wird gezielt geprüft.

Das Journal liegt unter `D:/VaadinSpringApp/browser-runs/editor-erkundung-ee8da512/continuation.json`.

Die fünfte Browserphase lief von **10:43:09 bis 10:48:35 Uhr MEZ**.
24 der 25 protokollierten Versuche ergaben auswertbare Beobachtungen.

- Die korrigierte Nummerierung begann in Markdown, im formatierten Editor
  und in der Vorschau bei drei. Null und eine Unterliste ab sieben blieben
  im Rundweg erhalten. Ungültige Startwerte fielen auf eins zurück. Der
  Produktionsbuild mit 74 gezielten JUnit-Prüfungen bestand. Der Editorlauf
  bestand auf diesem Stand mit je sechs Fällen auf Deutsch und Englisch.
- Rückgängig nach einem eingefügten Bild entfernte nur die Platzierung.
  Der Anhangszähler blieb bei eins. Wiederholen setzte dasselbe Bild zurück.
  Nach bestätigtem Löschen des Anhangs verschwanden beide Platzierungen.
  Rückgängig holte den entfernten Dateiverweis nicht zurück.
- Ein offener Wiederherstellungsentwurf blieb nach 4 Minuten und
  22 Sekunden ohne Eingaben unverändert im Vollbild. Der gespeicherte
  Beitrag enthielt weiterhin das PDF, die Liste ab drei und gefärbten Code.
- Ein erneutes Rückgängig im formatierten Editor stellte Fett und Kursiv
  sichtbar wieder her. In der Markdown-Quelle fehlten sie trotzdem. Bei
  der nächsten Texteingabe gingen beide Markierungen tatsächlich verloren.
  Mit der im Testbrowser ergänzten Weitergabe des Undo-/Redo-Signals
  blieben Quelltext, anschließende Eingabe und Wiederholen konsistent.
  Der folgende Build übernahm die Änderung. Sein Nachtest steht unten.

Das Journal liegt unter `D:/VaadinSpringApp/browser-runs/editor-erkundung-f0bf0a67/continuation.json`.

Die sechste Browserphase lief von **10:54:31 bis 11:17:05 Uhr MEZ**.
7 der 10 protokollierten Versuche ergaben auswertbare Beobachtungen. Der Nachtest
am zuletzt gebauten Stand bestätigte Fett und Kursiv im Markdown nach
Rückgängig. Anschließendes Weiterschreiben behielt beide Markierungen.
Wiederholen brachte die erneut gesetzte Formatierung ebenfalls in die
Quelle. Das Vollbild und der Rückfokus aus der Tastaturhilfe funktionierten
auch mit geänderter Quelle.

Der eingeschränkt angemeldete Wiederherstellungsentwurf blieb mindestens
20 Minuten ohne Eingaben im Vollbild geöffnet. Danach ließ er sich ergänzen
und speichern. Im Ticket blieben der farbige Python-Code, die Liste ab drei
und das PDF erhalten. Der Download hatte denselben Namen und Inhalt wie
die ursprüngliche Testdatei.

Der Editorlauf bestand mit **6 von 6 Fällen auf Deutsch und 6 von 6 auf
Englisch** auf demselben Image
`sha256:b71b8ec06d25f703fdf3446d51291e6ec15fb061786c758678078cb264382970`.
Der Produktionsbuild mit 74 gezielten JUnit-Tests sowie Spotless und
Checkstyle waren erfolgreich. 39 Frontend-Offlinetests und 51 Prüfungen
der Browserauswahl bestanden ebenfalls.

Das Journal liegt unter `D:/VaadinSpringApp/browser-runs/editor-erkundung-dc401dd6/continuation.json`.
