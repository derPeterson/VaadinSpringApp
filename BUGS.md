# Offene Fehler

- Der maximierte Editor konnte im Verfassenpanel über die linke Panelgrenze
  und über die Serviceleiste hinausragen. Die Korrektur begrenzt beide
  Schreibmodi auf den sichtbaren Panelbereich. Die Geometrie ist im
  JavaScript-Test geprüft. Aus der Sichtung wurden die abgeschnittenen
  Rahmenecken und das falsche Verkleinern-Symbol korrigiert. Der
  [Browser-Nachtest](docs/testbedarf.md#browser-tests) steht aus.

- Sternschnuppen und wandernde Lichtpunkte des Cosmos-Hintergrunds waren auf dem
  Anmeldebildschirm nicht sichtbar.
  In frischen Profilen von Chrome und Edge wurden die Effekte im geprüften
  Release `0.3.0` bei normaler Bewegung gezeigt. Bei aktivierter reduzierter
  Bewegung waren Sternschnuppen, Wanderstern und Satellit erwartungsgemäß
  ausgeblendet. Im persönlichen Browserprofil bleibt die Ursache offen.
  Der direkte Zugriff wurde beendet, weil sich die aktive Adresse nicht
  sicher bestimmen ließ. Bei gemeinsamer Diagnose die Einstellung für
  reduzierte Bewegung und den sichtbaren Anmeldetab prüfen.
  [Hintergrund und erwartetes Verhalten](docs/theme.md#hintergrund)

Die bewussten Grenzen der Google-Ersteinrichtung stehen in der
[Sicherheitsdokumentation](docs/externe-anmeldung.md#google-bestätigung-und-geschützte-ersteinrichtung).
Prüfergebnisse stehen im [aktuellen Prüfstand](docs/status.md);
offene automatisierte Ergänzungen im [Testbedarf](docs/testbedarf.md).
