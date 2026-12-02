# NPlanner

**Routinen planen. Training dokumentieren. Fortschritt verstehen.**

NPlanner ist eine native Android-App für Aufgaben, Wochenziele und Training. Die App wird in Kotlin mit Jetpack Compose entwickelt und orientiert sich visuell an Nothing OS: reduzierte Oberflächen, klare Symbolik, wenig Text und möglichst kurze Bedienwege.

> **Dokumentationsstand:** 2. Dezember 2026  
> **Wichtig:** Diese README beschreibt den zuletzt gemeinsam bearbeiteten Funktionsstand. Vor technischen Änderungen müssen immer die aktuellen Repository-Dateien geprüft werden. Aussagen zu Build, Laufzeit und Datenmigration gelten nur dann als bestätigt, wenn der konkrete Stand gebaut und auf einem Gerät getestet wurde.

## Inhalt

- [Aktueller Funktionsumfang](#aktueller-funktionsumfang)
- [Navigation und Bedienkonzept](#navigation-und-bedienkonzept)
- [Training](#training)
- [Aufgaben und Wochenziele](#aufgaben-und-wochenziele)
- [Daten und Statuslogik](#daten-und-statuslogik)
- [Backup und Wiederherstellung](#backup-und-wiederherstellung)
- [Technischer Aufbau](#technischer-aufbau)
- [Arbeitsregeln für KI-Modelle](#arbeitsregeln-für-ki-modelle)
- [Bekannte Risiken und Prüfbedarf](#bekannte-risiken-und-prüfbedarf)
- [Backlog](#backlog)

## Projekt auf einen Blick

| Bereich | Stand |
|---|---|
| Plattform | Native Android-App |
| Sprache | Kotlin |
| UI | Jetpack Compose / Material 3 mit eigenen Komponenten |
| Namespace | `at.lukaechen.nplanner` |
| Architektur | Historisch stark in `MainActivity.kt` gebündelt, einzelne Bereiche ausgelagert |
| Lokale Daten | Hauptsächlich SharedPreferences und JSON-basierte Strukturen; Room ist nicht als vollständig abgeschlossene Migration anzusehen |
| Build | GitHub Actions |
| Darstellung | Hell, Dunkel und Auto |
| Sprache | Deutsch und Englisch |
| Design | Reduziert, Nothing-inspiriert, symbolorientiert |

Die Gradle-Dateien und der aktuelle Repository-Stand haben immer Vorrang vor Versionsangaben in dieser README.

## Aktueller Funktionsumfang

### Aufgaben und Wochenziele

- Tägliche Aufgaben und Aufgaben für bestimmte Wochentage
- Ganztägige Aufgaben, Uhrzeiten und wiederkehrende Regeln
- Flexible Wochenziele mit mehreren Erledigungen pro Woche
- Pflichtziele und optionale Aufgaben
- Tagesfortschritt und historische Tagesansicht
- Verwaltung und Sortierung der Aufgaben
- Schutz historischer Daten: Neue oder geänderte Aufgaben dürfen vergangene Tage nicht nachträglich verfälschen

### Training

- Übungsbibliothek für Krafttraining, Calisthenics/Körpergewicht, Cardio und zeitbasierte Übungen
- Gruppierung von Gewichtsübungen nach primären Muskelgruppen
- Suche innerhalb der Übungsauswahl
- Workout-Vorlagen
- Vorbereitung eines Workouts vor dem Start
- Zwei Trainingsarten: **Protokoll** und **Live-Training**
- Satzprotokollierung mit Gewicht und Wiederholungen
- Training mit Körpergewichtsübungen ohne erzwungene Gewichtslogik
- Bearbeiten eines vorbereiteten Workouts mit demselben aktuellen UI wie bei der Neuanlage
- Trainingsverlauf, abgeschlossene Einheiten und Rekorde
- AMRAP-Unterstützung
- Löschen vergangener Einheiten mit anschließender Neuberechnung betroffener Rekorde

### Darstellung und Sprache

- Heller, dunkler und automatischer Farbmodus
- Deutsche und englische Oberfläche
- Nothing-inspirierte Farbgebung und Typografie
- Symbolorientierte Bedienung statt textlastiger Menüs
- N-Dot beziehungsweise NType 82 für dafür vorgesehene Überschriften
- Systemschrift für normalen Fließtext und Eingaben

## Navigation und Bedienkonzept

Die App verbindet Tagesplanung und Training in einer gemeinsamen Oberfläche. Die Hauptbereiche umfassen:

| Bereich | Zweck |
|---|---|
| Heute | Aktuelle Aufgaben und Tagesfortschritt |
| Verlauf | Historische Tagesstände |
| Training | Workouts, Vorlagen, Übungen, Verlauf und Rekorde |
| Einstellungen | Aufgabenverwaltung, Darstellung, Sprache und technische Optionen |

### Verbindliche UI-Grundsätze

- Möglichst wenig erklärender Text, wenn ein eindeutiges Symbol ausreicht
- Keine unnötigen Zwischenschritte oder Bestätigungsseiten
- Reihenfolgeänderungen durch Gedrückthalten und Ziehen
- Papierkorb für Löschen, nicht ein missverständliches X
- Destruktive Aktionen müssen bestätigt werden
- Bestehende eigene Komponenten vor neuen Material-Standardkomponenten bevorzugen
- Light- und Dark-Mode müssen bei jeder UI-Änderung gemeinsam berücksichtigt werden
- Neue Funktionen dürfen das UI nicht sichtbar komplizierter machen

## Training

### Workout-Erstellung

Die Workout-Erstellung soll bewusst einfach bleiben:

1. Workout-Art beziehungsweise Übungsbereich auswählen.
2. Übungen aus der Bibliothek hinzufügen.
3. Bei Gewichtsübungen erfolgt die Darstellung standardmäßig nach primären Muskelgruppen.
4. Calisthenics bleibt ein eigener sinnvoll nutzbarer Bereich und darf nicht durch Filterlogik für Gewichtsübungen verschwinden.
5. Reihenfolge bei Bedarf direkt per Drag-and-drop ändern.
6. Training als **Protokoll** oder **Live-Training** starten.

Workout-Vorlagen werden nicht nur als Vorschau geöffnet. Beim Verwenden wird daraus direkt ein vorbereitetes Workout, das vor dem Start noch angepasst werden kann.

### Protokoll

Das Protokoll ist für schnelles, manuelles Trainingstracking gedacht:

- Sätze ohne geführten Zeitablauf erfassen
- Gewicht und Wiederholungen direkt anpassen
- Geeignet, wenn nur das Ergebnis dokumentiert werden soll
- Weniger Interaktion und keine zwingende Pausensteuerung

### Live-Training

Live-Training begleitet den tatsächlichen Trainingsablauf:

- Vorbereitung, aktiver Satz und Satzpause werden unterschieden
- Gewicht und Wiederholungen können vor dem Satz angepasst werden
- Ein Satz wird bewusst gestartet, um Fehleingaben zu vermeiden
- Nach dem Satz wechselt der Ablauf in die Satzpause
- Zeitwerte für Vorbereitung, aktive Belastung, Pause und Gesamtdauer werden getrennt geführt
- Deutliches haptisches Feedback unterstützt wichtige Zustandswechsel
- Das Training kann auch ohne Wear-OS-Uhr vollständig am Smartphone verwendet werden

### Workout-Status

Ein Workout darf fachlich nur einen passenden Lebenszyklus besitzen:

| Status | Bedeutung |
|---|---|
| Geplant / Vorbereitung | Workout wurde angelegt, aber noch nicht gestartet |
| Aktiv | Training läuft aktuell |
| Abgeschlossen | Training wurde beendet und gehört in den Verlauf |

Beim Laden, Importieren oder Wiederherstellen dürfen diese Zustände nicht allein aus unvollständigen Laufzeitwerten abgeleitet werden. Ein abgeschlossenes Workout darf weder als aktives Workout noch als Vorbereitung wiederhergestellt werden.

## Aufgaben und Wochenziele

Aufgaben und Training sind getrennte Fachbereiche, verwenden aber dieselbe App-Navigation und historische Darstellung.

Wichtige Regeln:

- Ein offenes Wochenziel macht einen ansonsten abgeschlossenen Tag nicht automatisch rückwirkend unvollständig.
- Änderungen an aktuellen Aufgaben dürfen gespeicherte historische Tagesstände nicht verfälschen.
- Historische Ansichten verwenden gespeicherte Snapshots beziehungsweise die zum damaligen Zeitpunkt bekannten Daten.
- Eigene Aufgabeninhalte werden bei einem Sprachwechsel nicht automatisch übersetzt.

## Daten und Statuslogik

### Grundprinzip

Die App verwendet historisch SharedPreferences mit serialisierten Datenstrukturen. Room wurde als Übergang beziehungsweise mögliche Weiterentwicklung eingeführt, ist aber nicht automatisch die alleinige oder vollständig normalisierte Datenquelle.

Typische Datenbereiche sind:

- Aufgabenregeln
- Tages-Snapshots
- Übungsbibliothek
- Workout-Vorlagen
- geplante Workouts
- laufender Trainingszustand
- abgeschlossene Workout-Sitzungen
- einzelne Satzprotokolle
- AMRAP-Sitzungen
- Rekordgrundlagen
- Darstellungs- und Spracheinstellungen

### Identitäten und Beziehungen

- Übungen, Workouts, Vorlagen und Sitzungen benötigen stabile IDs.
- Beim Bearbeiten einer Übung darf nicht unbeabsichtigt eine neue Identität entstehen.
- Jeder neue Trainingsstart benötigt eine eigene Sitzungs-ID.
- Mehrere Einheiten desselben Workouts am selben Tag müssen getrennt bleiben.
- Satzdaten müssen eindeutig einer Workout-Sitzung zugeordnet sein.
- Änderungen an Vorlagen dürfen bestehende oder abgeschlossene Workouts nicht rückwirkend verändern.

### Rekorde

Rekorde werden aus abgeschlossenen und gültig zugeordneten Trainingsdaten abgeleitet. Wird eine vergangene Einheit gelöscht, müssen abhängige Rekorde neu berechnet werden. Backup und Restore müssen deshalb nicht nur sichtbare Rekordwerte, sondern vor allem deren vollständige Datengrundlage erhalten.

## Backup und Wiederherstellung

NPlanner besitzt eine Google-Drive-basierte Backup-/Restore-Funktion. Ziel ist eine vollständige Sicherung des App-Zustands, nicht nur ein Export einzelner Übungen.

Ein vollständiges Backup muss mindestens enthalten:

- Aufgaben und Wochenziele
- Tagesverlauf und Snapshots
- Übungsbibliothek
- Workout-Vorlagen
- geplante Workouts
- aktive Trainingszustände, sofern tatsächlich aktiv
- abgeschlossene Workouts und Satzprotokolle
- AMRAP-Ergebnisse
- für Rekorde benötigte Daten
- App-Einstellungen, Sprache und Darstellung

### Zentrale Restore-Regel

Der gespeicherte fachliche Status eines Workouts muss bei der Wiederherstellung erhalten bleiben:

- abgeschlossen bleibt abgeschlossen,
- aktiv bleibt nur dann aktiv, wenn das Backup tatsächlich während eines laufenden Trainings erstellt wurde,
- geplant bleibt in der Vorbereitung.

Aktuell besonders sorgfältig zu testen ist die Wiederherstellung abgeschlossener Workouts. Frühere Fehlerstände ordneten solche Einheiten fälschlich als aktiv oder als Vorbereitung ein.

## Technischer Aufbau

Die genaue Dateistruktur muss vor jeder Änderung im aktuellen Repository geprüft werden. Aus dem bisherigen Projektaufbau sind insbesondere folgende Bereiche relevant:

| Datei / Bereich | Aufgabe |
|---|---|
| `MainActivity.kt` | Zentrale App-Oberfläche, Navigation und historisch ein großer Teil der Fachlogik |
| `NPlannerAppearance.kt` | Theme, Farben, Sprache und Appearance-Einstellungen |
| `NPlannerMuscleLabels.kt` | Lokalisierte Muskelbezeichnungen |
| `NPlannerDatabase.kt` | Room-bezogene Übergangslogik; tatsächlichen Einsatz im aktuellen Stand prüfen |
| `nplanner_strings.xml` | Deutsche und englische UI-Texte |
| `AndroidManifest.xml` | Android-Komponenten und Berechtigungen |
| `app/build.gradle.kts` | App-Konfiguration, SDK, Version und Abhängigkeiten |
| `.github/workflows/` | GitHub-Actions-Build |

### Vereinfachter Datenfluss für andere KI-Modelle

1. Composables zeigen den aktuellen UI-Zustand an.
2. Benutzeraktionen verändern den gehaltenen App-Zustand beziehungsweise das zuständige Modell.
3. Persistente Änderungen werden in den vorhandenen Speicherstrukturen gesichert.
4. Beim App-Start werden gespeicherte Daten geladen und in UI-Zustände überführt.
5. Trainingssätze gehören zu einer konkreten Sitzung, nicht nur zu einem Workout-Namen oder Datum.
6. Abgeschlossene Sitzungen bilden die Grundlage für Verlauf und Rekorde.
7. Backup serialisiert die relevanten persistenten Daten.
8. Restore muss Daten und fachliche Zustände wiederherstellen, ohne abgeschlossene Sitzungen als laufend zu markieren.

## Arbeitsregeln für KI-Modelle

1. **Immer den aktuellen Code lesen.** Frühere Chats, alte ZIP-Dateien oder diese README ersetzen nicht den aktuellen Repository-Stand.
2. **Keine veraltete Datei als Basis verwenden.** Vor Änderungen Dateiname, Pfad und aktuellen Inhalt prüfen.
3. **Nur notwendige Dateien ändern.** Funktionierende Bereiche nicht nebenbei neu strukturieren.
4. **Bestehende IDs und Datenformate erhalten.** Änderungen an JSON-Feldern, Preference-Schlüsseln oder Statuswerten benötigen eine Migration.
5. **Statuslogik zentral behandeln.** Geplant, aktiv und abgeschlossen dürfen nicht durch widersprüchliche Hilfswerte überschrieben werden.
6. **UI einfach halten.** Weniger Klicks, kurze Wege, klare Symbole und keine unnötigen Erklärtexte.
7. **Calisthenics nicht wie klassisches Gewichtstraining behandeln.** Datenmodell und Eingabe müssen zur Übungsart passen.
8. **Texte lokalisieren.** Neue UI-Texte müssen in Deutsch und Englisch ergänzt werden.
9. **Theme berücksichtigen.** Keine fest verdrahteten Farben hinzufügen, die nur in einem Modus funktionieren.
10. **Build und Test ehrlich kennzeichnen.** Statische Prüfung, erfolgreicher GitHub-Actions-Build und Gerätetest sind unterschiedliche Prüfstände.
11. **Keine Dateien erfinden.** Wenn eine benötigte aktuelle Datei fehlt, gezielt danach fragen.
12. **Lieferungen klar kennzeichnen.** Geänderte Dateien mit exaktem Zielpfad und eindeutiger Versionsbasis ausgeben.

### Empfohlener Übergabe-Prompt

> Ich entwickle NPlanner, eine native Android-App mit Kotlin und Jetpack Compose. Lies zuerst die gesamte README und danach alle für die Aufgabe relevanten aktuellen Projektdateien. Maßgeblich ist ausschließlich der aktuelle Repository-Stand. Erhalte bestehende Nutzerdaten, IDs, Speicherformate und funktionierende Abläufe. Ändere nur erforderliche Dateien und nenne jeweils den exakten Zielpfad. Berücksichtige Deutsch/Englisch, Hell/Dunkel/Auto und das reduzierte Nothing-inspirierte Bedienkonzept. Unterscheide klar zwischen statischer Prüfung, erfolgreichem Build und Gerätetest. Frage nach fehlenden Dateien, statt alten Code zu rekonstruieren.

## Bekannte Risiken und Prüfbedarf

- Backup-Restore muss abgeschlossene Workouts zuverlässig als abgeschlossen wiederherstellen.
- Aktiver Trainingszustand darf nicht aus veralteten oder unvollständigen Laufzeitdaten entstehen.
- Satzpause, Vorbereitung und aktive Zeit müssen im Live-Training korrekt getrennt gezählt werden.
- Das Bearbeiten eines vorbereiteten Workouts muss das aktuelle und nicht das alte Workout-UI verwenden.
- Vorlagen müssen auswählbar bleiben und Übungen vollständig übernehmen.
- Muskelgruppenfilter dürfen Übungen mit spezifischen Hauptmuskelbezeichnungen nicht unbeabsichtigt ausblenden.
- Gewichtsübungen und Calisthenics müssen korrekt getrennt und vollständig angezeigt werden.
- Backup-Vollständigkeit für vergangene Workouts, Satzdaten und Rekordgrundlagen muss durch Restore-Tests bestätigt werden.
- Versionsname, versionCode, sichtbare UI-Version und Git-Commit müssen nachvollziehbar zusammenpassen.

## Backlog

### Wear OS

Eine Wear-OS-Erweiterung ist geplant, wurde aber bewusst zurückgestellt, bis das Smartphone-UI und die Trainingslogik stabil sind.

Geplantes Konzept:

- Unterstützung der OnePlus Watch 3 und anderer Wear-OS-Uhren
- Schnelle Anpassung von Gewicht und Wiederholungen
- Nutzung der drehbaren Krone beziehungsweise des Scroll-Rads
- Bewusster Start eines Satzes zur Vermeidung von Fehleingaben
- Wechsel zwischen Vorbereitung, aktivem Satz und Satzpause
- Pausenkonfiguration auf der Uhr
- Haptisches Feedback bei Zustandswechseln
- Synchronisierung mit dem Smartphone
- Smartphone bleibt vollständig nutzbar, wenn keine Uhr getragen wird

### Weitere technische Weiterentwicklung

Diese Punkte gelten als mögliche beziehungsweise bereits früher vorgesehene Weiterentwicklung und müssen vor Umsetzung gegen den aktuellen Code priorisiert werden:

- Vollständige und nachvollziehbare Konsolidierung der lokalen Persistenz
- Abschluss einer sauberen Room-Migration, sofern Room weiterhin das Ziel ist
- Automatisierte Migrations- und Restore-Tests
- Reproduzierbare Release-Builds und dauerhaft konsistente Signierung
- Weitere Verbesserung von Google-Drive-Backup und Fehlerbehandlung
- Widgets für Tagesaufgaben oder Trainingszugriff
- Ausbau weiterer Workout-Arten wie EMOM oder For Time, sofern sie im aktuellen Produktkonzept verbleiben
- Sicherer Import und Export von Übungen sowie Validierung fremder Dateien

Backlog-Punkte dürfen nicht als bereits implementierte Funktionen beschrieben werden.

## Mindest-Testcheckliste

Nach Änderungen müssen mindestens die betroffenen Bereiche und angrenzende Abläufe geprüft werden:

- GitHub-Actions-Build erfolgreich
- Update ohne unbeabsichtigten Datenverlust installierbar
- Aufgaben und Verlauf bleiben nach Neustart erhalten
- Neues Workout erstellen, bearbeiten und starten
- Protokoll und Live-Training getrennt testen
- Vorbereitung, aktive Zeit und Satzpause korrekt zählen
- Workout abschließen und im Verlauf prüfen
- Zwei Workouts am selben Tag bleiben getrennt
- Vergangene Einheit löschen und Rekorde neu prüfen
- Vorlage erstellen, verwenden, bearbeiten und löschen
- Gewichtsübungen nach Muskelgruppen vollständig anzeigen
- Calisthenics vollständig und ohne unpassende Gewichtspflicht anzeigen
- Backup nach abgeschlossenem Workout erstellen
- Restore durchführen und Status, Sätze, Verlauf und Rekorde vergleichen
- Hell, Dunkel und Auto prüfen
- Deutsch und Englisch prüfen

## Dokumentationsregel

Nach jeder funktionalen Änderung müssen mindestens diese Bereiche aktualisiert werden:

- Funktionsumfang
- betroffene Dateien und Datenflüsse
- Status- oder Migrationslogik
- bekannte Einschränkungen
- Backlog
- tatsächlicher Prüfstatus

Die README ist eine technische Übergabe und darf keine unbestätigten Funktionen oder überholten Annahmen als aktuellen Stand darstellen.
