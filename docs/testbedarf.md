# Offener Testbedarf

## Browser-Tests

Oberflächenprüfungen in DE und EN ausführen. Für jeden Ablauf eine passende
Breite wählen. Weitere Breiten prüfen, wenn sich dort die Bedienung ändert.
Typografie, Abstände und die Wirkung von Icons gehören zur
[visuellen Abnahme](manual-tests/README.md#hum-01).

- **Portalneuigkeiten — offen.**
  „Was ist neu?“ über Seitennavigation und mobiles Menü öffnen. Ein anonymer
  Direktaufruf führt zur Anmeldung, die Download-Adresse liefert anonym keine
  Datei. Bei 320 px bleiben Texte und Aktionen erreichbar. Einen eingeklappten
  Archiveintrag per Tastatur öffnen und die aktuellen sowie die jetzt erreichbaren
  älteren Notizen als Markdown herunterladen. Nach Sprachwechsel stimmen sichtbare
  Notizen, Version, Dateiname und UTF-8-Inhalt überein. Links und, soweit vorhanden,
  Bilder mit Beispieldaten prüfen.
  `PortalReleaseNotesTest` deckt die Versionsauswahl für Release und Snapshot ab.

- **Eigene Wiederherstellungsanfragen als VirtualList — offen.**
  Mit mehr als fünf eigenen Tickets höchstens fünf sichtbare Zeilen und Scrollen
  bis zum letzten Eintrag prüfen. Die ganze Zeile lässt sich per Maus, Enter und
  Leertaste auswählen. Strg+Klick hebt die Auswahl auf. Beim Wiederöffnen bleibt
  der Antwortentwurf erhalten. Nach Nachladen oder Live-Update bleibt eine bewusst
  leere Auswahl erhalten, beim Sprachwechsel ein ausgewähltes Ticket.

- **Schließen-Icons – zusätzliche Tooltips — wartend.**
  Feldhilfe und Nachrichtendetail haben geprüfte Tooltips. In Glockenvorschau,
  Empfänger-Popover, Meldungen, Benutzereditor sowie Konto-, 2FA-, Anbieter- und
  Bestätigungsdialogen tragen die Schließen-Buttons einen lokalisierten
  zugänglichen Namen. Sobald für diese Buttons zusätzliche sichtbare Tooltips
  vorgesehen sind, Anzeige per Maus und Tastatur prüfen.

- **Empfängervorschau – vollständige Popover-Liste — offen.**
  Mit einer langen Liste bis zum letzten Eintrag scrollen. Die Vorschau bleibt
  im Fenster bedienbar. Auswahl per Maus, Strg+Klick auf eine andere Zeile und
  Erhalt der Auswahl beim Scrollen prüfen. Die Versandempfänger bleiben
  unverändert. Suche, Tastaturwahl, Abwahl des gewählten Eintrags per Strg+Klick
  und Rückfokus sind bereits geprüft. Die Touch-Abwahl bleibt im TODO.

- **Ticketsystem – Validierung und erneuter Anleitungsversand — offen.**
  Neue Anfrage und internen Vermerk leer absenden. Bei einer öffentlichen Antwort
  die Längengrenze prüfen. Erst beim Absenden erscheint eine konkrete Meldung,
  beim Korrigieren verschwindet die Markierung. Bei Rechte-, Status- und
  Versionskonflikten beim Absenden prüfen, dass die Oberfläche die Ablehnung
  verständlich meldet.
  Die Oberfläche gibt den Anleitungsversand nach Ablauf der Wartezeit ohne F5
  wieder frei. Bei regulären Konten hält ein offener Mailauftrag die Sperre
  aufrecht. Der Sperrgrund ist auch per Tastatur erreichbar. Die Oberfläche
  erklärt die Unterschiede zum Entwicklerkonto.
  Wiederholungsversand, Eintrag im Ticket, Sprachwechsel im offenen Dialog und
  Ende des Nachladens beim Verlassen prüfen. `SupportTicketServiceTest` deckt die
  Fristgrenze, den Vorrang der Mail-Sperre und den Mailauftrag je Kontoart ab.

- **Konfiguration – Validierung und Sprachwechsel — offen.**
  An einem Formular mit mehreren ungültigen Feldern prüfen, dass sich eine offene
  Fehlermeldung beim Sprachwechsel übersetzt, der Entwurf erhalten bleibt und
  beim Korrigieren nur die betreffende Markierung verschwindet. Der Fokus bleibt
  beim Fehler an seiner Position.
  Repräsentative Eingabefehler bei E-Mail-Werten, Anbietern und Mailqueue-Assistenten
  absichern, soweit die Tests dafür noch keinen passenden Fall enthalten. Ein
  unlesbarer Zahlenwert darf beim Speichern nicht als leer gelten. Eine ungültige
  2FA-Inaktivitätsdauer wird vor der Identitätsbestätigung gemeldet, gültiges
  Speichern bleibt geschützt.

- **Benutzerformular – weitere Grenzfälle beim Speichern — offen.**
  Pflichtrollen und ungültige Geburtsdaten prüfen, insbesondere unlesbare
  Eingabe ohne Modellwert. Auf schmaler Ansicht einen Fehler korrigieren. Nur die
  betroffene Markierung verschwindet, die offene Meldung und der Entwurf bleiben
  beim Sprachwechsel verwendbar. Schalter müssen per Tastatur erreichbar und
  Änderungen bis zum Speichern im Entwurf bleiben.

- **Native Löschkreuze — offen.**
  An einem gefüllten Eingabefeld und einer mehrzeiligen Eingabe das Leeren per
  X und Escape prüfen. Der gesamte Wert wird geleert und der Formularschutz
  erkennt die Änderung. Leere, deaktivierte und schreibgeschützte Felder
  bieten keine Löschaktion.

- **Globale Notifications – lesbare Links — wartend.**
  Sobald eine globale Meldung mit Link vorgesehen ist, dessen Lesbarkeit prüfen.
  Die aktuellen Meldungen erzeugen Text, Listen und Texthervorhebungen.

## JUnit-Tests

Kein gesonderter offener JUnit-Testbedarf.

Menschliche Sonderprüfungen und Abnahmen stehen im
[manuellen Katalog](manual-tests/README.md#hum-01).
