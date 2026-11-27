# Anwendung

Diese Übersicht erklärt die vorhandenen Funktionen. Technische Schutzregeln stehen
unter [Sicherheit](sicherheit.md), die Rechteverteilung unter [Rollen](rollen.md).

**Direkt zu:** [Benutzerkonto](#benutzerkonto) · [Mein Konto](#mein-konto) ·
[Formularschutz](#ungespeicherte-formularänderungen) ·
[Profilbild](#profilbild-und-verfügbarkeit) · [Benachrichtigungen](#benachrichtigungen) ·
[Was ist neu?](#was-ist-neu) · [Administration](#administration)

## Benutzerkonto

- Registrierung mit Vor-/Nachname, E-Mail und bestätigtem Passwort. Geschlecht und Geburtstag sind freiwillig.
- Lokale Registrierungen benötigen die Aktivierung über eine tatsächlich versandte E-Mail.
  Bei externen Registrierungen gelten die anbieterspezifischen Adressnachweise.
- Anmeldung mit E-Mail/Passwort sowie bei konfigurierten Anbietern mit Google oder Microsoft.
  Externe Registrierung benötigt kein zusätzliches Portalpasswort. Superadmins richten
  die Anbieter unter Konfiguration → Anmeldeanbieter ein und geben sie dort frei.
  Details und Einrichtung:
  [Externe Anmeldung](externe-anmeldung.md). Optional bleibt die gespeicherte Anmeldung.
  Der Switch „Login speichern“ merkt sich die letzte Wahl in diesem Browser für
  ein Jahr. Gespeichert wird nur die Schalterstellung, keine E-Mail und kein Passwort.
- Abmelden beendet die Sitzung. Die Startseite ist auch anonym erreichbar; Konto und
  Administration verlangen danach eine neue Anmeldung.
- Passwortreset über einen zeitlich begrenzten Einmallink. Anfragen geben keine Konten preis.
- Oberfläche und Systemmails unterstützen Deutsch und Englisch; die Kontosprache ist gespeichert.

Bei korrekter Anmeldung und noch ausstehender E-Mail-Bestätigung erscheint eine
eigene Hinweisseite. Sie nennt die Adresse, den Spamordner und die Möglichkeit,
die Bestätigung erneut anzufordern oder zur Anmeldung zurückzukehren. Bis zur
Bestätigung öffnet sich das Benutzerportal nicht.

Die Benutzerverwaltung legt Konten standardmäßig mit Bestätigungsmail an.
Die Checkbox „Verifikation“ ist standardmäßig ausgewählt und erklärt den Ablauf
mit einem Hilfetext. Nur Superadmins können sie bei der Anlage abwählen und das
Konto ausdrücklich ohne E-Mail-Nachweis bereitstellen. In den Benutzerdetails stehen Anlageweg und E-Mail-Nachweis
getrennt. Berechtigte Admins können dort Bestätigungsmails und für geeignete Konten
Passwortresetmails an die gespeicherte Adresse anfordern. Bei ausstehender
E-Mail-Bestätigung erklärt ein Hinweis unter den Mailaktionen, warum sich kein
Passwort-Reset-Link senden lässt. Beim Speichern einer geänderten Adresse fordert
die Benutzerverwaltung automatisch einen neuen Verifikationslink an. Konten mit
„Nicht geprüft“ behalten ihre Ausnahme und erhalten
keine Verifikationsmail; administrative Sperren bleiben wirksam. Unveränderte Adressen
lösen keinen Versand aus. Der manuelle Button verwendet weiterhin die gespeicherte
Adresse. Ein Mailauftrag ist keine Zustellbestätigung.

### Eingabeprüfung bei Registrierung, Anmeldung und persönlichen Daten

Die Registrierung prüft Pflichtangaben, E-Mail-Format und -Bestätigung, Passwortregeln
und Geburtsdatum erst beim Absenden auf dem Server. Vorher bleiben die Felder ohne
rote Fehlermarkierung. Eine fehlgeschlagene Prüfung zeigt eine übersetzte Notification
und markiert die betroffenen Felder. Beim Ändern eines Werts verschwindet dessen alte
Markierung; beim nächsten Absenden wird erneut geprüft. Pflichtfeldindikatoren bleiben
sichtbar. Ein unlesbares Geburtsdatum wird auch dann abgewiesen, wenn Vaadin keinen
Datumswert daraus bilden konnte. Die Prüfungen erfolgen weiterhin vor Anlage und Mailversand.

Auch die Anmeldung prüft leere Pflichtfelder und das E-Mail-Format erst beim Absenden
auf dem Server, bevor sie den Authentifizierungsdienst aufruft. Fehlende Angaben und
Formatfehler zeigen eine Notification und markieren die betroffenen Felder. Beim
Bearbeiten verschwindet jeweils die alte Markierung. Falsche Zugangsdaten bei einer
Passwortanmeldung markieren beide Felder mit derselben allgemeinen Meldung, ohne
eine Aussage darüber zu machen, ob die Adresse existiert oder das Passwort falsch
ist. Wartung, Anmeldedrosselung,
Sitzungslimit und technische Störungen erhalten ihre eigenen Meldungen ohne neue
Eingabemarkierung. Rückmeldungen nach einer Weiterleitung markieren ebenfalls keine
Loginfelder. Die Sicherheits- und Sitzungsabläufe nach gültiger Eingabe bleiben erhalten.

Die persönlichen Daten prüfen Vorname, Nachname, Sprache und Geburtsdatum ebenfalls
erst beim Speichern. Vor- und Nachname haben native Löschkreuze. Beim Bearbeiten
verschwindet die alte Feldmarkierung. Der Schutz vor ungespeicherten Änderungen
berücksichtigt unlesbare Datumseingaben auch ohne roten Rahmen und ohne geänderten
Datumswert. Die E-Mail-Adresse bleibt hier schreibgeschützt; Änderungen erfolgen im
eigenen geschützten Dialog.

Auch Benutzer anlegen und bearbeiten prüfen erst beim Speichern. Speichern bleibt
bei unvollständigen Angaben bedienbar; die Prüfung markiert die betroffenen Felder
ohne zusätzliche Fehlertexte unter den Eingaben und zeigt eine konkrete Notification.
Pflichtangaben, E-Mail-Format, Passwort, Geburtsdatum und Rollen werden vor der
E-Mail-Duplikatprüfung und dem Schreibzugriff geprüft. Beim Bearbeiten lässt ein
leeres neues Passwort das bestehende unverändert. Änderungen nehmen jeweils die
alte Feldmarkierung zurück. Unlesbare Datumseingaben bleiben vom Änderungsschutz erfasst.

Die gesamte Konfiguration prüft Eingaben ebenfalls beim Speichern: Felder bleiben
bis dahin ohne rote Fehlermarkierung. Bei ungültigen Werten steht die konkrete Regel
in der Notification, ohne zusätzliche Feldnamen-Zeile oder Fehlertext unter der Eingabe. Änderungen
nehmen die jeweilige Markierung zurück. Das gilt auch für die Anmeldeanbieter und
den Zeitraum der 2FA-Inaktivitätsregel. Ein unlesbarer Zahlenwert gilt nicht als
leerer Wert; die vorhandenen Regeln für Standardwerte und unbegrenzte Aufbewahrung
gelten weiterhin nur bei tatsächlich leeren Feldern. Berechtigungen und erforderliche
Identitätsbestätigungen beim Speichern bleiben erhalten.

Die Konfigurationsprüfung setzt bei Fehlern keinen zusätzlichen Feldfokus;
Fehlermarkierungen und Notification bleiben erhalten.

Diese Einstellung gilt für Registrierung, Anmeldung, persönliche Daten,
Benutzeranlage/-bearbeitung, Konfiguration und Mail-Test. Beim Mail-Test löst erst
„Test-E-Mail senden“ die Prüfung aus: Alle ungültigen Felder werden gemeinsam markiert,
eine Notification erklärt den ersten Fehler in der Reihenfolge Empfänger, Betreff,
Text. Änderungen entfernen nur die jeweilige Markierung. Ein Sprachwechsel erhält
auch bewusst geleerte Entwürfe. Auch das Ticketsystem prüft Anfragen, Antworten und
interne Vermerke erst beim Absenden und erklärt fehlenden oder zu langen Text konkret.

Bei Mitteilungsentwürfen löst die Vorschau die Prüfung aus; betroffene Felder
werden markiert und eine konkrete Notification erklärt den ersten Fehler.

### Entwicklerkonten

Ein **Entwicklerkonto** ist davon unabhängig ausdrücklich gekennzeichnet. Nur
Superadmins können dieses Merkmal bei der Kontoanlage setzen; beim Anwendungsstart
ist es je Startkonto konfigurierbar. Es unterdrückt sämtliche kontobezogenen Mails,
auch Sicherheits- und Löschmails. Es ersetzt keine Rollen- oder Identitätsprüfung.
Mailabhängige Nachweise bleiben gesperrt. Für vollständige Mailabläufe ein reguläres
Testkonto verwenden. „Nicht geprüft“ allein unterdrückt diese Mails nicht.
Details: [Startkonten](entwicklung.md#e-mail-bestätigung-für-startkonten) und
[Versandvertrag](mailqueue.md#auftrag-und-versand).

## Mein Konto

Angemeldete Startseite, Postfach und Konto teilen Header, Identitätskarte und
seitliche Navigation. Die Startseite bietet den Kosmos-Ausblick mit echten
Schnellzugriffen und ungelesener Nachrichtenanzahl, ohne erfundene Statistiken.

`/account` bietet persönliche Daten, Sicherheit sowie Geräte und Sitzungen über eine
seitliche Kontonavigation. Auf Smartphones öffnet sie als Overlay.
`section=profile`, `section=security` und `section=sessions` halten den ausgewählten
Bereich in der URL. Unter Sicherheit merkt sich `tab=portal`, `tab=providers` oder
`tab=lifecycle` zusätzlich den Reiter, auch nach dem Neuladen. Ohne eindeutige
Auswahl öffnen sich das Profil beziehungsweise der Portalzugang. Alte Links mit `tab=security` und
den anderen bisherigen Bereichswerten bleiben nutzbar.

### Persönliche Daten

Im Profil lassen sich Namen, Geschlecht, Geburtstag und Sprache speichern.
Geschlecht und Geburtstag dürfen leer bleiben oder wieder geleert werden. Die E-Mail-Adresse
wird über den Sicherheitsablauf geändert. Parallele Änderungen werden mit einem
Versionskonflikt gemeldet, statt ein anderes geöffnetes Formular zu überschreiben.

### Sicherheit und Anmeldewege

Passwortwechsel verlangen den nach der aktuellen Regel erforderlichen,
zweckgebundenen Identitätsnachweis. Bei eingerichteter 2FA ist dies standardmäßig
ein aktueller Authenticator- oder Ersatzcode. Ohne entsprechende 2FA-Anforderung
bleiben die geschützten Passwort-/Anbieterwege erhalten. Ein Google-Durchlauf allein
genügt im normalen Betrieb nicht. Die eigene aktuelle
Sitzung bleibt erhalten; andere Zugänge werden widerrufen. Eine E-Mail-Änderung wird
an der neuen Adresse ausdrücklich bestätigt; ein bloßer Linkaufruf übernimmt sie
nicht. Danach sind neue Anmeldung und die Sicherheitsmails an die betroffenen
Adressen vorgesehen. Die Details stehen unter [Sicherheit](sicherheit.md).

Neben der E-Mail-Adresse zeigt ein natives Badge ihren Nachweis: „Verifiziert“
in Grün, „Bestätigung ausstehend“ in Gelb oder „Nicht geprüft“ in Grau. Der graue
Zustand bezeichnet ausdrücklich ohne Nachweis bereitgestellte Konten und erklärt
dies im Tooltip. Dieselben Angaben stehen in den administrativen Benutzerdetails.
Bei Entwicklerkonten erklärt die Fußzeile der E-Mail-Karte, warum die Adresse
nicht geändert werden kann.

Im Tab **Portalzugang** lässt sich ein Authenticator einrichten, wechseln oder
entfernen. Ist das Entfernen gesperrt, steht der Grund in der Fußzeile der Karte.
Der Bestätigungsdialog erklärt die Folgen für Kontoschutz und Ersatzcodes.
Neue Ersatzcodes werden einmalig zum Kopieren und als druckbare PDF
angeboten. Eine verpflichtende Einrichtung bzw. Bestätigung erfolgt vor dem
vollständigen Kontozugriff. Auch eine gespeicherte Anmeldung überspringt diesen
Schritt nicht. Details: [Zwei-Faktor-Authentifizierung](zwei-faktor-authentifizierung.md).

### Konto verwalten

Der Tab **Konto verwalten** bietet die vorübergehende Deaktivierung und die
endgültige Löschung. Beide verlangen einen ausdrücklichen Klick nach dem
Identitätsnachweis. Nach erfolgreichem Abschluss erscheint auf der Anmeldeseite
eine einmalige Rückmeldung. Für selbst deaktivierte Konten führt eine gültige
Anmeldung stattdessen zur Reaktivierungshilfe mit festem Löschdatum. Administrative
Sperren erlauben keine Selbstreaktivierung.
In der Benutzerverwaltung heißt der unabhängige administrative Schalter
„Zugang gesperrt“. Unter dem standardmäßig eingeklappten Bereich „Anmeldung“
zeigen selbst deaktivierte Konten einen gelben Warnhinweis mit ihrem endgültigen Löschtermin.
Die Anzeige ist schreibgeschützt. Aufklappen verändert keine Formulardaten.
Fristen, Mailversand und Löschumfang stehen unter
[Kontodeaktivierung und Löschung](sicherheit.md#eigenes-konto-deaktivieren-und-löschen).

### Portalpasswort und Sitzungen

Beim Passwort zeigt ein natives Badge „Eingerichtet“ in Grün oder „Nicht eingerichtet“
in Blau. Ein ausschließlich über Google oder Microsoft angelegtes Konto hat zunächst
kein Portalpasswort. Die Aktion heißt dann „Einrichten“, sonst „Ändern“. Sie führt
durch den bestehenden zweckgebundenen Identitätsnachweis. Das Passwort beim Anbieter
wird dadurch nicht verändert. Erst nach erfolgreichem Speichern wechseln Badge und
Aktion zum eingerichteten Zustand.

Geräte und Sitzungen zeigen aktive Zugänge und gespeicherte Anmeldungen mit
Gerätebeschreibung. Einzelne oder alle anderen Zugänge können widerrufen werden.
Die jeweilige Bestätigung nennt die betroffene Sitzung beziehungsweise gespeicherte
Anmeldung. Abbrechen führt keinen Widerruf aus; die aktuelle Sitzung bleibt geschützt.
Bei erreichtem Sitzungslimit gibt es nach Passwort- oder Anbieterprüfung einen eingeschränkten
Verwaltungszugang zum Freigeben eines Platzes; er öffnet keine normalen Fachaktionen.

## Ungespeicherte Formularänderungen

Persönliche Daten, die Speicherformulare der Konfiguration einschließlich
Anmeldeanbietern und 2FA sowie die Benutzerformulare warnen vor dem Verlust
geänderter Eingaben. Innerhalb der Anwendung erscheint der gemeinsame
Bestätigungsdialog. Beim Neuladen, Schließen oder externen Verlassen übernimmt
der Browser seinen eigenen Warnhinweis. Dessen Wortlaut und Aussehen bestimmt
der Browser.

Unveränderte, erfolgreich gespeicherte oder vollständig zurückgesetzte Formulare
warnen nicht. Ein fehlgeschlagener Speicherversuch entfernt den Schutz nicht,
solange Änderungen bestehen. Suchfelder, Filter und Codeeingaben gehören nicht
zu diesem Schutz. Er ist kein automatisches Speichern und greift nicht zuverlässig
bei Browserabsturz, Verbindungsverlust oder erzwungenem Beenden auf Mobilgeräten.

## Profilbild und Verfügbarkeit

Gemeinsame Avatare zeigen Initialen oder ein eigenes Profilbild. Änderungen an Namen,
Bild und Status erscheinen in den angebundenen Ansichten. Statussymbole kennzeichnen
verfügbar, beschäftigt, abwesend und offline; manuelle Wahl und automatische
Abwesenheit haben getrennte Regeln.

Der Bilddialog akzeptiert JPEG und PNG per Dateiauswahl oder Drag-and-drop, bietet Ausschnitt und Zoom und speichert
ein bereinigtes 512×512-PNG. Initialen können gewählt werden, ohne das gespeicherte
Bild zu löschen. Bestätigtes Löschen wird beim Speichern übernommen; Abbrechen verwirft den Entwurf.
Für einen neuen Ausschnitt wählen Sie erneut eine Bilddatei vom Gerät aus.

Die Uploadgröße ist unter „Konfiguration → Uploads“ zwischen 1 und 100 MB
einstellbar. Der Standardwert beträgt 5 MB. Ein MB entspricht hier 1.048.576 Byte.
Für Originalbilder gelten höchstens 8192 Pixel je Kante und 20 Megapixel.
Das Ergebnis ist auf 1 MiB begrenzt.
Offene Profilbildentwürfe teilen sich 320 MiB für temporär gehaltene Originale.
Originaldateien, Originalnamen und EXIF-Daten werden nicht dauerhaft archiviert.
In `user_avatar` liegen neben dem bereinigten PNG der serverseitige Uploadzeitpunkt
(`uploaded_at`) und die erkannten Originalangaben: `original_format` (JPEG/PNG),
`original_size_bytes`, `original_width` und `original_height`. Die Rastermaße
beschreiben das Original vor Ausschnitt und EXIF-Ausrichtung. Diese Angaben
werden erst mit dem erfolgreichen Speichern des Bildes dauerhaft übernommen.
Der Wechsel zu Initialen erhält sie. Ersetzen aktualisiert sie, Löschen entfernt sie
zusammen mit dem Bild. Es gibt keine Bild- oder Metadatenhistorie. Eine Datenbankprüfung
verhindert unvollständige Bildmetadaten. Größe und Format des gespeicherten Ergebnisses
sind weiterhin 512×512/PNG, seine Bytegröße ergibt sich aus `image_data`.
Uploadentwürfe sind zeitlich und mengenmäßig begrenzt. Ein verspäteter Upload darf
einen geschlossenen oder wieder geöffneten Dialog nicht verändern.

## Was ist neu?

Angemeldete Benutzer finden die Release-Notizen zwischen **Startseite** und
**Benachrichtigungen**. Oben steht die neueste sichtbare Ausgabe. Enthalten die
Notizen Highlights und weitere Verbesserungen, erscheinen sie als Karten und
nummerierte Liste. Frühere Ausgaben lassen sich einzeln aufklappen.

Admins und Superadmins sehen zusätzlich die für die Administration bestimmten
Einträge und den Abschnitt **Hinweise zum Betrieb**, sofern Einträge vorliegen.
In gemischten Abschnitten kennzeichnet das Badge **Administration** die
entsprechenden Einträge. Dieselbe Auswahl gilt im Archiv und beim Download.

**Herunterladen** liefert die jeweilige Ausgabe in der gewählten Portalsprache
als Markdown-Datei. Der Button steht bei der neuesten Ausgabe im Kopf und bei
früheren Ausgaben unter den aufgeklappten Notizen. Ein Release zeigt seine eigene
datierte Ausgabe. Das Quellformat und die Sichtbarkeit in Snapshots sind im
[Release-Ablauf](releases.md#notizen-und-artefakt) beschrieben.

## Benachrichtigungen

Die Kopfzeile bietet eine Vorschau. Unter `/notifications` öffnet sich der vollständige
Posteingang. Beide zeigen die neuesten Mitteilungen nach Erstellungsdatum zuerst
und bieten die Auswahl Alle/Ungelesen/Gelesen mit tatsächlichen Zählern.
Der Posteingang ergänzt eine Suche mit derselben Sortierung, Seitenwahl,
Gesamt-/Ungelesen-Zähler, Aktualisieren und eine Sammel-Leseaktion.

Öffnen ändert den Lesestatus nicht. Karte, Titel und Augen-Symbol öffnen die
Mitteilung. In der Glockenvorschau hebt sich die Karte beim Überfahren oder
bei Tastaturfokus am Titel ab. Der Haken markiert die Mitteilung als gelesen,
der Papierkorb löscht sie persönlich. Die Metadaten stehen in den Karten
unter dem Vorschautext. Lesen und Löschen verlangen eine ausdrückliche Bestätigung mit dem
betroffenen Kontext. Die vollständige Inbox kann **gelesene** Hinweise
gesammelt entfernen; die Header-Vorschau bietet diese Sammellöschung nicht.
Die Sammel-Lesebestätigung verwendet die beim Öffnen erfassten ungelesenen IDs;
zwischenzeitlich neue Hinweise werden davon nicht erfasst.

Superadmins versenden Hinweise an ausgewählte Konten oder alle berechtigten Empfänger.

Für „Alle Benutzer“ und die manuelle Empfängerauswahl gelten dieselben Regeln:
Das Konto muss freigegeben und bestätigt sein. Administrativ gesperrte, selbst
deaktivierte und noch nicht bestätigte Konten sind ausgeschlossen; sie erscheinen
auch nicht in der manuellen Auswahlliste. Die Auswahl wird bei Vorschau und Versand
serverseitig erneut geprüft.

Beim Schreiben nutzt der Entwurf die volle Breite. **Vorschau prüfen** klappt das
Formular nach erfolgreicher Prüfung ein und zeigt die formatierte Mitteilung samt
Empfängern und Versandaktion. Bei Eingabefehlern bleibt das Formular offen.
**Zurück** steht unten links in der Vorschau und öffnet den erhaltenen
Entwurf. Änderungen erfordern eine erneute Prüfung. Vorschau, ausdrückliche
Bestätigung und Vorgangsschlüssel sichern
den Versand gegen unbeabsichtigte Wiederholung. Das Versandarchiv ist von der
persönlichen Inbox getrennt.

Beim Neuladen desselben Tabs bleiben in derselben Anmeldung Titel, Text,
Empfängerauswahl und hochgeladene Anhänge erhalten. Eine zuvor geprüfte
Versandvorschau wird erneut geprüft. Ticketentwürfe behalten Text und
Antwortmodus für den jeweiligen Vorgang. Gibt die Administration den
Entwurfsspeicher frei, aktualisieren sich die geöffneten Entwürfe automatisch.
Eine bereits geprüfte Versandvorschau kehrt dabei zum Formular zurück und
der übrige Nachrichtentext bleibt zur Bearbeitung erhalten.

Offene Entwürfe eines Kontos teilen sich ein Speicherbudget. Unter „Uploads“
legt der Faktor für das Entwurfsbudget fest, mit welchem Vielfachen des
maximalen Speicherbedarfs eines Beitrags gerechnet wird. Für einen Beitrag
zählen das höhere Dateigrößenlimit und die maximale Zahl seiner Anhänge.
Dateien in mehreren Tabs belegen das gemeinsame Budget. Ist es ausgeschöpft,
kann das Konto eine Freigabe beantragen. Die Administration bearbeitet den
Antrag im Ticketsystem. Die Freigabe entfernt sämtliche ungesendeten Anhänge
des Kontos, auch aus geöffneten Entwürfen. Gesendete Anhänge bleiben verfügbar.
Nach Abschluss des Tickets erhält der Antragsteller eine Benachrichtigung.
Superadmins können unter „Uploads → Assistenten“ zusätzlich automatische
und manuelle Bereinigungen verwalten und die Ergebnisse im Verlauf prüfen.

Interne Mitteilungen werden innerhalb der Anwendung versendet, nicht automatisch per E-Mail.
Bei aktivem Wartungsmodus erklärt die Infobox unter „Mitteilung erstellen“
die Versandpause.

Passwortwechsel, Passwortreset, Rollenänderung und bestätigte E-Mail-Änderung können
persönliche Systemhinweise erzeugen. Die Inhalte enthalten keine Kennwörter,
Tokenlinks, Adressen oder Sitzungskennungen. Systemtexte werden beim Anzeigen übersetzt.
Der Detaildialog bietet den Sprung zur Kontosicherheit für diese
Kontosicherheitsmeldungen. Bei Ticketmeldungen und administrativen Mitteilungen
erscheint dieser Button nicht.
„Als gelesen markieren“ steht direkt an der Nachricht. Im Footer öffnet
„Weitere Aktionen“ eine native Popover-Buttonliste für die vollständige Übersicht
und das persönliche Löschen. „Schließen“ ist neutral. Ticketmeldungen mit einer
Vorgangsnummer bieten berechtigten Administratoren „Zum Ticket“ als Hauptaktion,
die das passende Ticket in der Administration auswählt. Eine nicht verfügbare
Nummer führt zu einem Hinweis und wählt kein anderes Ticket aus. Auf schmalen
Displays liegt die Zielaktion in einer eigenen vollen Zeile.

Inbox- und Historienaufbewahrung sind getrennt konfiguriert: standardmäßig 180 und
365 Tage. Ein leeres Feld bedeutet unbegrenzt; sonst sind positive Tageswerte nötig.
Persönliches Entfernen löscht keine Nachweise oder Hinweise anderer Empfänger.

### Formatierte Mitteilungen und Tickettexte

Mitteilungen, Wiederherstellungsanfragen und Ticketantworten unterstützen direkte
Textformatierung. Die Werkzeugleiste bietet Überschriften, Fett, Kursiv,
Unterstreichen, Durchstreichen, Monospace, Listen, Ausrichtung, Links, Tabellen,
Zitate, Rückgängig, Wiederholen und das Entfernen der Formatierung. Seltenere
Aktionen stehen in beiden Schreibansichten unter „Weitere Formatierungen“.
Das Info-Symbol öffnet die seitliche Formatierungs- und Tastaturhilfe. Der
Codeblock lässt sich direkt im Editor schreiben. Drei Backticks am Absatzanfang
mit anschließender Eingabetaste starten einen Codeblock, optional mit Sprache
wie bei <code>```java</code>. Drei Backticks auf einer eigenen Zeile und die
Eingabetaste beenden ihn. Codeblöcke behalten Zeilenumbrüche und Einrückungen.
Unterstützte Sprachen werden in Vorschau und Nachrichtenanzeige farbig
hervorgehoben. In „Formatiert“ bleiben Codeblöcke direkt bearbeitbar.
Im Vollbild bleibt die Schreibfläche beim Öffnen der Anhänge gleich hoch.
Das Verkleinern-Symbol führt zum Formular mit demselben Entwurf zurück.
In der gemeinsamen Editor-Fußleiste führt „Markdown“ zur bearbeitbaren
Quellansicht und „Formatiert“ zur visuellen Darstellung. Unterstützte Formatierungen
ohne eindeutige Markdown-Schreibweise stehen in der Quellansicht als HTML.
Die Textausrichtung verwendet dort `class="left"`, `class="center"` oder `class="right"`.
Einfache Tabellen mit Kopfzeile haben eine Markdown-Schreibweise. Tabellen ohne
Kopfzeile oder mit verbundenen Zellen bleiben in der Quellansicht als HTML.
Das Absatzmenü bietet Überschriften der Ebenen 1 bis 6. In der Markdown-Ansicht
entsprechen sie `#` bis `######`. Ein Leerzeichen trennt die Rauten vom Titel.
Im Linkdialog erzeugt eine Nummer wie `#10001` einen Vorgangsverweis. In beiden
Schreibansichten lässt er sich als `[#10001](#10001)` oder mit eigener Beschriftung
als `[Ticketdetails](#10001)` eingeben. Berechtigte Administratoren öffnen ihn
im vorhandenen Ticketsystem. In anderen Ansichten bleibt der Verweis als Text lesbar. Die
Längenbegrenzung zählt den sichtbaren Text. Vorschau, Verlauf und Postfachdetails
verwenden die erlaubten Formatierungen.

Dateien lassen sich auswählen oder ablegen. Bilder können auch aus der
Zwischenablage eingefügt werden. Bildanhänge lassen sich direkt im Text
platzieren. Die Bildgröße lässt sich mit „Klein“, „Mittel“, „Groß“ oder
einem Prozentwert zwischen 1 und 100 einstellen. Dateien erscheinen
in der Anhangsliste und lassen sich zusätzlich im Text verlinken.
Beim Lesen öffnet ein Klick auf die Miniatur die Dateiansicht mit Info und
Download. Im Ticketverlauf stehen Anhänge kompakt unter der jeweiligen Nachricht.

## Administration

Admins verwalten Benutzer, Konfiguration und den Mailtest. Superadmins verwalten
zusätzlich Superadmins, den internen Mitteilungsversand, Anmeldeanbieter und die
rollenbezogenen Zwei-Faktor-Regeln. Die letzte aktive
Superadminberechtigung ist geschützt; ein Admin darf sich keine höheren Rechte geben.

Die vollständige Einordnung steht unter [Rollen und Berechtigungen](rollen.md):
zusätzliche Rechte pro Rolle, gemeinsame Kontofunktionen und geltende Ausnahmen.

Das Dashboard zeigt den aktuellen Kontobestand mit ausstehenden E-Mail-Bestätigungen,
aktive Tickets und wartende oder laufende Mailaufträge. Ungeklärte Mailaufträge
erscheinen separat und heben den Rahmen ihrer Karte hervor. Die Karten führen
zu den jeweiligen Verwaltungsbereichen. Der Schnellzugriff auf den Mailtest
zeigt den aktuellen SMTP-Prüfstatus.

Die Aktivität lässt sich für 7, 30 oder 90 Kalendertage einschließlich heute
anzeigen. Sie zählt vorhandene Tickets nach Eingangsdatum. Superadmins sehen
zusätzlich ihre eigenen gesendeten Mitteilungen innerhalb der Aufbewahrungsfrist
des Versandarchivs. Die aktuellen Bestände ändern sich beim Zeitraumwechsel nicht.

**Wiederherstellungsanfragen** bieten eine kleine gemeinsame Vorgangsliste mit
Übernahme, öffentlichen Antworten, internen Vermerken und vorbereiteter Anleitung.
Nach dem ersten Anmeldenachweis können ausgesperrte Benutzer ausschließlich ihre
eigenen Anfragen erreichen. Eine Antwort oder ein Ticketabschluss setzt keinen
Authenticator zurück und gibt keinen gesperrten Kontozugriff frei.

**Allgemeinen Support** kann das Backend für vollständig angemeldete Konten
auch mit mehreren gleichzeitig offenen Tickets verwalten. Eigentümer können
ihre eigenen Tickets lesen, beantworten und schließen. Die Administration
übernimmt und bearbeitet sie mit den bestehenden Rechte- und Versionsprüfungen.
Tickets, Antworten und Lesestände stehen in eigenen Tabellen. Die Glocke und
das Postfach beziehen ihre Hinweise weiterhin aus den Benachrichtigungen.
Die Wiederherstellungsgrenzen und die Funktion zum Senden einer 2FA-Anleitung
gelten für Wiederherstellungstickets. Die neue Eingabeoberfläche für allgemeinen
Support ist noch offen.

Die Benutzerverwaltung bietet Sortierung und Paging sowie ein seitliches Filterpanel.
Suche nach Name/E-Mail, Zugangsstatus, Rollen, Anwesenheit und Aktivitätsgrenze bilden
einen Entwurf. Erst **Anwenden** übernimmt ihn; **Zurücksetzen** leert nur den Entwurf,
Abbrechen und Escape erhalten die bisherigen Kriterien. Der Zähler nennt ausgewählte
Filtergruppen. Datum und Uhrzeit bilden eine Gruppe; Uhrzeit ist ohne gültiges Datum deaktiviert.
Die Infobox unter „Letzte Aktivität ab“ erklärt, welche Aktivitäten der Filter
einschließt. Sie ist als Beschreibung mit beiden Feldern verknüpft.

Unter „Wann gilt die Änderung?“ erklärt jede Feldhilfe in der Konfiguration den
Zeitpunkt und relevante Folgen für bestehende Sitzungen, Einträge oder laufende
Vorgänge. Das gilt auch für Anmeldeanbieter und Zwei-Faktor-Regeln. Der Schlüssel
für gespeicherte Anmeldungen braucht einen Neustart. Die gelbe Feldhilfe erklärt
das. Nach einer Änderung nennt die Speichermeldung die betroffenen Felder.
Die automatische SMTP-Prüfung läuft unmittelbar nach dem Anwendungsstart und
danach alle fünf Minuten. Geänderte SMTP-Einstellungen lösen direkt nach dem
Speichern eine zusätzliche Prüfung aus. Bis zu diesem Ergebnis erscheint der
Status neutral. Das Dashboard und das SMTP-Badge im Mailtest zeigen denselben
Statustext direkt in der Oberfläche. Während der Wartung pausiert die Prüfung.
Der manuelle Mailtest sendet eine Testmail. In der lokalen Docker-Umgebung
fängt Mailpit sie ab. [Mailqueue](mailqueue.md) und [Docker](docker/README.md).

Adminbereiche stehen in der URL, z. B. `/admin?section=user_management` oder
`/admin?section=configuration&group=security`. Refresh sowie Zurück/Vorwärts stellen
den Bereich wieder her. Berechtigungsprüfungen gelten bei jedem Zugriff.

## Datumseingabe

Datumsfelder akzeptieren normale Formate sowie vier, sechs oder acht kompakte Ziffern.
DE verwendet Tag/Monat, EN Monat/Tag. Zweistellige Jahre liegen zwischen 1950 und 2049.
Übernahme erfolgt mit Tab/Enter oder beim Verlassen; ungültige Tage werden abgelehnt.
Geburtstage müssen vor dem heutigen Tag liegen. Der Aktivitätsfilter akzeptiert
`930` als 09:30 und `1430` als 14:30; angezeigt wird sprachabhängig.
