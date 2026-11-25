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
13 fielen in der Erkundung auf. Für 14 Befunde sind die Korrekturen
im Browser nachgewiesen. Die Sprachkennzeichnung bleibt als eigener
offener Fehler erfasst. Cursor und Quellflächengröße teilten eine Ursache.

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
