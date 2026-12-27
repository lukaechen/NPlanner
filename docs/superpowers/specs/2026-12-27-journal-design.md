# Journal in NPlanner: Design (Stand 27.12.2026)

## Ziel
Abends in etwa einer Minute eigene Fragen beantworten, um mehr Klarheit über sich selbst zu gewinnen und sich weiterzuentwickeln.

Keine Ziele: Streaks (stattdessen "An N der letzten 30 Abende" im Rückblick), Mahnungen, KI-Auswertung, Cloud-Dienste, Journal-Widget.
Das wäre ein Fehlschlag: Das Journal fühlt sich wie Pflicht an, oder eine andere Person liest beim Ausleihen des Handys mit, ohne es darauf anzulegen.

## Ort
Versteckte Seite links von "Heute" (mit dem Finger nach rechts wischen). Kein Eintrag in der unteren Leiste, keine Karte auf "Heute". Die App startet weiterhin auf "Heute". Alles zum Journal liegt auf dieser Seite, auch Fragen und Sperre.

Verworfen: Einbettung in "Heute" und "Verlauf" (für andere sichtbar), eigener fünfter Tab (sichtbar, eigene Welt).

## Funktionen
- **Eigene Fragen** mit fünf Antwortarten: Skala 1-5 (Kurve), Ja / Teilweise / Nein (Kurve), Einfachauswahl, Mehrfachauswahl (für Zusammenhänge), eigener Text. Startfragen im Anhang.
- **Rhythmus** je Frage: täglich, rotierend (jeden Abend eine aus dem Topf, reihum) oder wöchentlich.
- **Vorsatz für morgen:** ein Satz; beim nächsten Eintrag die Frage "Hat es geklappt?" (ja / teilweise / nein).
- **Vergessener Abend:** Nur gestern lässt sich nachtragen, markiert als "nachgetragen". Ältere Lücken bleiben leer.
- **Rückblick:** alle Antworten je Frage untereinander, Kurven für abgestufte Fragen.
- **Zusammenhänge** mit Aufgaben und Training.
- **Wochenrückblick** sonntags auf der Journalseite: Kurven und Antworten der Woche plus "Was willst du nächste Woche anders machen?".
- **Erinnerung** zu eigener Uhrzeit, nur wenn noch nichts eingetragen ist. Neutraler Text ("Zeit für dich"), nie Inhalte. Antippen öffnet die PIN-Abfrage.

## Sperre
- Eigene PIN für das Journal. Standardmäßig öffnet nur sie.
- Einstellung hinter der PIN: "Fingerabdruck zum Öffnen zulassen", mit dem Hinweis, dass jeder auf dem Handy gespeicherte Finger passt.
- **PIN vergessen:** neue PIN nach Fingerabdruck, auch wenn das Öffnen per Fingerabdruck aus ist. Bewusst so entschieden: Auf dem Handy ist auch der Finger einer anderen Person gespeichert; diese könnte die PIN neu setzen. Das Vertrauen dafür ist vorhanden.
- Gesperrt wird beim Verlassen der App. Wachsende Wartezeit nach mehreren Fehlversuchen.
- Screenshots und Vorschau in den letzten Apps sind gesperrt, solange die Journalseite (auch teilweise) sichtbar ist.
- Die Sperre schützt die Ansicht, nicht die Daten: Das Journal liegt unverschlüsselt in Datenbank und Drive-Backup.

## Meine Festlegungen (bitte prüfen)
- Ein Journaltag läuft bis 4 Uhr. Das gilt für Eintrag, "gestern" und Erinnerung. Zusammenhänge vergleichen mit dem Aufgabentag gleichen Datums (endet um Mitternacht).
- Wöchentliche Fragen erscheinen sonntags im Wochenrückblick; nachtragbar bis Montagabend (Journaltag).
- Die Journal-Erinnerung ist anfangs aus; Vorschlag beim Einschalten: 21:00.
- Nach 5 falschen PINs 30 Sekunden Wartezeit, danach jeweils doppelt so lang.
- PIN mit mindestens 4 Ziffern.
- Umformulierte Fragen behalten ihre alten Antworten. Entfernen heißt "nicht mehr stellen". Antwortart und Stufenzahl sind nach der ersten Antwort fest; für Änderungen legt man eine neue Frage an.
- Zusammenhänge erscheinen erst ab 14 Einträgen je Gruppe, formuliert als "tritt zusammen auf", nicht als Ursache. Davor steht, wie viele fehlen.
- Der Vorsatz wird nur am Folgetag (oder beim Nachtragen) abgefragt, danach verfällt die Abfrage.
- Die Journal-Erinnerung ist unabhängig vom allgemeinen Erinnerungsschalter.
- Ein paar Beispielfragen zum Übernehmen oder Löschen.
- PIN-Einrichtung beim ersten Öffnen der Seite.

## Technik
- **Speicher:** vorhandener Store mit Schlüsseln `journal:...` in der Tabelle `records` (in `NPlannerDatabase.writeValue` ergänzen). Keine Room-Migration; das Drive-Backup nimmt alles mit.
- **PIN:** gesalzener PBKDF2-Hash im Store, nie Klartext. Ohne Keystore-Schlüssel, damit die PIN auch nach einer Wiederherstellung auf neuem Handy gilt.
- **Fingerabdruck:** `android.hardware.biometrics.BiometricPrompt` (ab Android 9, darunter ausgeblendet), ohne neue Abhängigkeit, ohne Rückfall auf die Handy-PIN.
- **Pager (`MainActivity`):** Journal als logische Seite 4 auf dem ersten Platz (`4,0,1,2,3`). Die Seitennummern 0-3 (Widgets, Navigation) bleiben gleich.
- **Gesperrte Seite:** Der Pager baut Nachbarseiten mit auf; gesperrt wird nur die PIN-Abfrage gezeichnet und keine Antwort geladen.
- **Erinnerung:** `NPlannerReminders.schedule` und `notifyDue` steigen heute aus, wenn Erinnerungen aus sind; die Journal-Erinnerung braucht einen eigenen Zweig davor.
- Texte auf Deutsch und Englisch.

## Stufen
Jede Stufe wird einzeln getestet und kann veröffentlicht werden.
1. Versteckte Seite, PIN und Fingerabdruck, Fragen, Eintragen, Nachtragen.
2. Rückblick, Kurven, Vorsatz, Erinnerung.
3. Wochenrückblick und Zusammenhänge.

Tests: Unit-Tests für 4-Uhr-Grenze, Nachtragen, PIN-Prüfung mit Wartezeit und Zusammenhänge; Pager, Sperre und Erinnerung im Emulator.

## Anhang: Startfragen
Eigene Formulierungen, angelehnt an die Forschung, kein geprüftes Messinstrument. Offene Fragen beginnen mit "was" statt "warum", um Grübeln nicht anzustoßen. Alle sind änderbar.

### Täglich, voreingestellt
| Frage | Antwort |
|---|---|
| Wie sinnvoll erlebte ich den heutigen Tag? | Skala: gar nicht bis sehr |
| Wie war meine Stimmung? | Skala: sehr schlecht bis sehr gut |
| Wie verbunden fühlte ich mich mit anderen? | Skala: gar nicht bis sehr |
| Was hat mir heute Energie gegeben? | Mehrfach: Bewegung, Menschen, Natur, Schlaf, Arbeit/Lernen, Erfolg, Kreatives, Ruhe, nichts Besonderes |
| Was hat mir Energie genommen? | Mehrfach: Stress, Konflikt, Sorgen, Schlafmangel, Krankheit/Schmerzen, Bildschirm, Aufschieben, Einsamkeit, Langeweile, nichts Besonderes |
| Was lief heute gut, und was habe ich dazu beigetragen? | Text |

### Täglich rotierend (jeden Abend eine, reihum, überspringbar)
| Frage | Antwort |
|---|---|
| Wie sehr konnte ich heute selbst bestimmen, was ich tue? | Skala |
| Wie fähig fühlte ich mich bei dem, was ich tat? | Skala |
| Wie präsent war ich bei dem, was ich getan habe? | Skala |
| Habe ich heute so gehandelt, wie ich sein will? | Ja / Teilweise / Nein |
| Habe ich heute gut für mich gesorgt? | Ja / Teilweise / Nein |
| Welches Wort passt zu heute? | Einfach: begeistert, neugierig, ruhig, zufrieden, angespannt, gereizt, erschöpft, niedergeschlagen |
| Wovon hätte ich heute mehr gebraucht? | Mehrfach: Ruhe, Schlaf, Bewegung, Natur, Menschen, Alleinsein, Fokus, nichts, es hat gepasst |
| Wofür bin ich heute dankbar? | Text |
| Welchen Moment von heute möchte ich behalten? | Text |
| Was hat mich heute überrascht? | Text |
| Was habe ich heute vermieden? | Text |
| Wem habe ich heute gutgetan, oder wer mir? | Text |
| Was beschäftigt mich, und was wäre ein kleiner nächster Schritt? | Text |
| Was würde ich einem Freund raten, dem mein Tag passiert wäre? | Text |

### Wöchentlich (zusätzlich zu "Was willst du nächste Woche anders machen?")
| Frage | Antwort |
|---|---|
| Wie zufrieden bin ich mit der Woche? | Skala |
| Worauf bin ich diese Woche stolz? | Text |

### Tiefe Fragen (Text)
Im Wochenrückblick kommt je eine davon, reihum. Überspringen ist möglich.

**Wer ich bin**
- Wann habe ich mich zuletzt ganz wie ich selbst gefühlt, und was war da anders?
- Was würde ich tun, wenn niemand davon erfahren oder darüber urteilen würde?
- Welche Eigenschaft zeige ich anderen, die ich innerlich nicht so empfinde?
- Was glaube ich über mich, das vielleicht nicht mehr stimmt?

**Was mir wichtig ist**
- Wofür möchte ich, dass Menschen sich an mich erinnern?
- Wo leben meine Zeit und meine Werte gerade am weitesten auseinander?
- Was würde ich bereuen, wenn alles noch ein Jahr so weiterliefe?

**Was mich bremst**
- Was schiebe ich schon lange auf, und wovor schützt mich das?
- Was weiß ich eigentlich schon, will es aber noch nicht wahrhaben?
- Was dürfte ich loslassen?

**Menschen**
- Wem habe ich etwas noch nicht gesagt, und was wäre das?
- Was an einer anderen Person hat mich zuletzt gestört, und was sagt das über mich?
- Wo brauche ich Hilfe und frage nicht danach?

**Wachsen**
- Was kann ich heute, was mir vor einem Jahr schwergefallen ist?
- Was würde mein Ich in fünf Jahren mir jetzt raten?
- Wie sähe eine gewöhnliche, richtig gute Woche in einem Jahr aus?
