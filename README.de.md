# NPlanner

[English](README.md) | **Deutsch**

**Routinen planen. Training dokumentieren. Fortschritt sehen.**

NPlanner ist eine native Android-App für Tagesaufgaben, Wochenziele und Training. Das Design ist an Nothing OS angelehnt: dunkle oder helle Flächen, Punktschrift, klare Symbole, wenig Text und kurze Wege.

| | |
|---|---|
| **Plattform** | Android 8.0+ (minSdk 26, targetSdk 35) |
| **Sprache / UI** | Kotlin, Jetpack Compose, Material 3 mit eigenen Komponenten |
| **Daten** | Room-Datenbank (lokal) |
| **Backup** | Google Drive (App-Datenordner) |
| **Build** | GitHub Actions, signierte Release-APK, GitHub Release pro Version |
| **Updates** | In-App-Update aus GitHub Releases |
| **Oberfläche** | Deutsch und Englisch, Hell / Dunkel / Auto |

Die aktuelle Version steht in `app/build.gradle.kts` (`versionName`) und in `MainActivity.kt` (`NPLANNER_VERSION`).

---

## Funktionen

### Heute & Verlauf
- Aufgaben mit fester Uhrzeit, im Zeitabstand (von/bis), ganztägig oder einmalig
- Flexible Wochenziele (1 bis 14 Mal pro Woche), Pflicht- und optionale Aufgaben
- Tagesfortschritt in vier Stilen: **Balken**, **Kreis**, **Sternbild** und **Blume**
  - Sternbild: täglich eines der 88 offiziellen IAU-Sternbilder
  - Blume: täglich eine andere Form
- Kurze mechanische Töne und Haptik beim Abhaken (abschaltbar, nur bei hörbarer Medienlautstärke)
- Verlauf vergangener Tage auf Basis gespeicherter Tagesstände

### Training
- Übungsbibliothek: Gewicht, Körpergewicht, Zeit, Cardio und AMRAP, gefiltert nach Muskelgruppe
- Übungen mit Muskel-Karte, Beschreibung, Schritten und Medien
- Übungen per KI anlegen (Prompt erzeugen, JSON importieren)
- Workouts als Klassisch, AMRAP, For Time oder EMOM
- Zwei Startarten: **Protokoll** (schnell nachtragen) und **Live-Training** (geführter Ablauf mit Satz und Pause)
- Rekorde pro Übung mit Bestwert, Datum und Steigerung

### Darstellung
- Überschriften wahlweise in **Ndot 47**, **NType 82** oder **Literata**, Fließtext in Systemschrift
- Glas-Buttons mit Blur, angelehnt an die Navigationsleiste
- Saisonaler Schnee von Dezember bis Februar (Auto, An oder Aus)

### Homescreen-Widgets
- Fünf Widgets: Tagesfortschritt, Aufgaben heute, Nächste Aufgabe, Verlauf und Training
- Jedes lässt sich frei von 1×1 bis groß skalieren und passt sein Layout an die Größe an
- Aufgaben werden im Widget mit derselben Logik wie in der App abgehakt; Training startet direkt live oder als Protokoll
- Überschriften und Grafiken folgen der Schrift-Einstellung (Ndot- oder NType/Literata-Variante)

### Journal
- Versteckte Seite links von „Heute“ (nach rechts wischen), mit eigener PIN, wahlweise auch Fingerabdruck. Die PIN sperrt nur die Ansicht: Die Daten sind nicht verschlüsselt, weder in der Datenbank noch im Drive-Backup.
- Eigene Fragen für den Abend (täglich, rotierend oder wöchentlich), ein Vorsatz für morgen und auf Wunsch eine Erinnerung
- Rückblick mit allen Antworten und Kurven, Wochenrückblick am Sonntag und Montag
- Zusammenhänge zwischen Skalenfragen und Training, erledigten Aufgaben und Mehrfachauswahlen, ab 14 Einträgen je Gruppe; sie zeigen, was zusammen auftritt, nicht die Ursache

### Backup
- Sicherung nach Google Drive in den versteckten App-Datenordner (`drive.appdata`)
- Inhalt: Room-Datenbank und App-Einstellungen als ZIP
- Automatisch alle 24 Stunden über WorkManager oder manuell
- Voraussetzung: OAuth-Client vom Typ Android in der Google Cloud Console mit Paketname `at.lukaechen.nplanner` und SHA-1 des Release-Signaturschlüssels. Wer die App mit eigenem Schlüssel oder Paketnamen baut, braucht einen eigenen OAuth-Client.
- Solange der OAuth-Zustimmungsbildschirm im Status „Testing“ ist, können sich nur eingetragene Testnutzer anmelden (max. 100), und die Freigabe läuft nach 7 Tagen ab ([Google-Hilfe](https://support.google.com/cloud/answer/15549945)). Danach schlägt das automatische Backup fehl, bis man sich in der App erneut verbindet.

### Updates
- Prüft beim Start (höchstens stündlich, abschaltbar) oder per Knopf, ob auf GitHub eine neuere Version liegt
- Lädt die APK und übergibt sie dem Android-Installer; Daten bleiben erhalten

---

## Projektstruktur

```
app/src/main/
├── java/at/lukaechen/nplanner/
│   ├── MainActivity.kt              # Oberfläche, Navigation und Großteil der Logik
│   ├── NPlannerDatabase.kt          # Room-Datenbank und Zugriffsschicht
│   ├── NPlannerDriveBackup.kt       # Google-Drive-Backup und Wiederherstellung
│   ├── NPlannerAppearance.kt        # Farben, Schriftgrößen, Theme und Sprache
│   ├── NPlannerConstellations.kt    # Daten der 88 IAU-Sternbilder
│   ├── NPlannerChime.kt             # Töne beim Abhaken
│   ├── NPlannerUpdater.kt           # Update aus GitHub Releases
│   ├── NPlannerDayLogic.kt          # Ziele von heute und Abhaken (App und Widgets)
│   ├── NPlannerWidgets.kt           # Homescreen-Widgets (Jetpack Glance)
│   ├── NPlannerWidgetData.kt        # Widget-Daten und -Grafiken
│   ├── NPlannerJournal*.kt          # Journal: Fragen, Einträge, Sperre, Rückblick, Erinnerung
│   └── NPlannerMuscleLabels.kt      # Muskelbezeichnungen
├── res/font/                        # ndot_47.ttf, ntype_82.ttf, literata_light.ttf
├── res/values*/nplanner_strings.xml # Texte (Standard = Deutsch, -en = Englisch)
└── AndroidManifest.xml
.github/workflows/android.yml        # Build der signierten APK
```

### Datenhaltung
Alle Nutzerdaten liegen in der Room-Datenbank `nplanner_room_v1.db` (Aufgaben, Übungen, Workouts, Sätze, Tagesstände, Journal, Einstellungen). Die Klasse `NPlannerPreferences` stellt die Datenbank über die bekannte `SharedPreferences`-Schnittstelle bereit, damit der bestehende UI-Code unverändert bleibt. Das Drive-Backup speichert eigene Statuswerte separat in klassischen SharedPreferences.

---

## Build

Es gibt keinen lokalen Gradle-Wrapper. Gebaut wird über GitHub Actions bei jedem Push und manuell per *Run workflow*:

1. Java 17, Android SDK 35 und Gradle 8.11.1 einrichten
2. Signierschlüssel aus den Repository-Secrets wiederherstellen
3. `gradle :app:assembleRelease` ausführen
4. Signatur prüfen und die APK als Artefakt **NPlanner-Signed-APK** hochladen
5. Nur auf `main`: GitHub Release `v<versionName>` mit `NPlanner.apk` anlegen, falls es für diese Version noch keines gibt

Benötigte Secrets: `NPLANNER_KEYSTORE_BASE64`, `NPLANNER_KEYSTORE_PASSWORD`, `NPLANNER_KEY_ALIAS`, `NPLANNER_KEY_PASSWORD`.

`versionCode` wird aus `versionName` berechnet (`1.2.3` = `1002003`). Builds derselben Version haben denselben Code, eine höhere Version immer einen höheren. Deshalb gibt es keinen Downgrade-Fehler, egal von welchem Branch eine installierte APK stammt.

### In-App-Update
`NPlannerUpdater.kt` fragt `releases/latest` der GitHub-API ab (Repo ist öffentlich, kein Token nötig), vergleicht den Tag mit `NPLANNER_VERSION` und installiert die APK über den `PackageInstaller`. Android verlangt beim ersten Mal die Erlaubnis „Unbekannte Apps installieren“ und in der Regel eine Bestätigung pro Update. Ein Update gibt es nur, wenn `versionName` angehoben wurde. Die APK muss mit demselben Schlüssel signiert sein.

---

## Hinweise für Änderungen

- Bei jeder App-Änderung `versionName` und `NPLANNER_VERSION` gemeinsam anheben.
- Neue Texte immer als String-Ressource in Deutsch und Englisch anlegen.
- Hell- und Dunkelmodus sowie alle Überschrift-Schriften berücksichtigen.
- Ndot 47 enthält kein Ä und kein ß. Titel in dieser Schrift entsprechend formulieren.
- Bestehende IDs, Datenfelder und Einstellungsschlüssel erhalten oder migrieren.
- Lieber vorhandene Komponenten nutzen als neue Material-Standardbausteine.

## Ideen für später
- Wear-OS-Begleit-App (zurückgestellt)

## Lizenz

NPlanner steht unter der [PolyForm Noncommercial License 1.0.0](LICENSE), Copyright (c) 2026 Luke (GitHub: [lukaechen](https://github.com/lukaechen)). Kurz gesagt:

- Ansehen, nutzen, anpassen und nicht-kommerziell weitergeben ist erlaubt, mit Lizenztext und Copyright-Hinweis.
- Kommerzielle Nutzung ist nicht erlaubt, zum Beispiel ein Verkauf der App, etwa auf Google Play.
- Die Software kommt ohne Gewährleistung und Haftung („as is“), soweit gesetzlich zulässig.

Der Code ist damit öffentlich einsehbar („Source Available“), aber keine Open-Source-Lizenz im Sinne der OSI. Fremdinhalte wie Sternbild-Daten und Schriften haben eigene Lizenzen, siehe [NOTICE.md](NOTICE.md). Diese Zusammenfassung ist keine Rechtsberatung, verbindlich ist der Text in [LICENSE](LICENSE).
