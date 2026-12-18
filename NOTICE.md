# Hinweise zu Fremdinhalten

NPlanner steht unter der [PolyForm Noncommercial License 1.0.0](LICENSE).
Diese Lizenz gilt nur für eigenen Code und eigene Inhalte von Luke
(GitHub: [lukaechen](https://github.com/lukaechen)). Die folgenden
Teile stammen von Dritten und behalten ihre eigene Lizenz.

## Sternbild-Daten (`app/src/main/java/at/lukaechen/nplanner/NPlannerConstellations.kt`)

- Sternbild-Figuren: offizielle IAU-Figuren (IAU / Sky & Telescope, R. Sinnott,
  R. Fienberg, A. MacRobert) aus Stellariums Himmelskultur „modern_iau“,
  https://github.com/Stellarium/stellarium/tree/master/skycultures/modern_iau,
  Lizenz [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/).
  Die Datei ist ein abgeleitetes Werk und wird unter CC BY-SA 4.0 weitergegeben,
  nicht unter PolyForm Noncommercial.
- Sternpositionen und Helligkeiten (Hipparcos): d3-celestial `stars.8.json`,
  https://github.com/ofrohn/d3-celestial, Copyright (c) 2015 Olaf Frohn,
  BSD-3-Clause. Der vollständige Lizenztext steht im Kopf der Datei.

## Schriften (`app/src/main/res/font/`)

- `ndot_47.ttf`: „NDOT 47 (inspired by NOTHING)“, Copyright Interactivate 2021,
  erstellt mit FontStruct,
  https://fontstruct.com/fontstructions/show/2047444/ndot-45-inspired-by-nothing-1.
  Laut FontStruct-Seite und Schriftdatei unter der SIL Open Font License 1.1,
  Lizenztext: [licenses/OFL-1.1-ndot_47.txt](licenses/OFL-1.1-ndot_47.txt).
  Der Autor weist auf der Seite selbst darauf hin, dass einzelne Buchstaben
  möglicherweise unter Urheberrechtsansprüche von Nothing fallen könnten.
- `ntype_82.ttf`: „NType 82“, Copyright © Nothing, Colophon Foundry. Alle Rechte
  bei Nothing. Die Schrift ist **nicht** Teil der Lizenz dieses Projekts. Laut
  Lizenzhinweis in der Datei darf sie nur für Nothing-Markenmaterial genutzt und
  nicht an Dritte weitergegeben werden. Bezogen über onlinewebfonts.com; die
  Seite nennt dieselben Bedingungen („Demo font only; contact the author for
  commercial use“) und keine eigene Weitergabe-Erlaubnis.
- `literata_light.ttf`: „Literata“, Copyright 2017 The Literata Project Authors,
  https://github.com/googlefonts/literata, bezogen aus
  https://github.com/google/fonts/tree/main/ofl/literata (`Literata[opsz,wght].ttf`).
  Für die App als statischer Schnitt Light (wght 300, opsz 12) mit fontTools
  instanziert, sonst unverändert. Lizenz SIL Open Font License 1.1 (ohne
  reservierten Schriftnamen), Lizenztext:
  [licenses/OFL-1.1-literata.txt](licenses/OFL-1.1-literata.txt).

## Marken

„Nothing“, „Nothing OS“, „Ndot“ und „NType“ sind Marken bzw. Namen der Nothing
Technology Limited. NPlanner ist ein privates Projekt und steht in keiner
Verbindung zu Nothing.

## Web-Version (`web/`)

`web/public/fonts/` enthält dieselben Schriften `ndot_47.ttf` und `literata_light.ttf` wie oben, mit denselben Lizenzen
(SIL OFL 1.1, Texte in `licenses/`). `ntype_82.ttf` ist bewusst **nicht** enthalten, weil die Weitergabe an Dritte nicht erlaubt ist.
