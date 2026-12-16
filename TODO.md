# LΞA — Development To-do

> Eine einfache Arbeitsliste für unterwegs und die nächste Coding-Session. Neue Einfälle zuerst in die Inbox schreiben – später sortieren.

## So benutze ich diese Liste

1. **Unterwegs:** Neue Ideen, Wünsche und Fehler sofort unter `Inbox` ergänzen. Stichpunkte reichen völlig.
2. **Vor dem Coden:** Ein oder zwei passende Punkte von `Inbox` nach `Next` verschieben.
3. **Beim Arbeiten:** Den begonnenen Punkt nach `In Progress` verschieben. Möglichst nur ein Hauptthema gleichzeitig bearbeiten.
4. **Nach Abschluss:** Erledigte Punkte mit `[x]` markieren und nach `Done` verschieben.
5. **Später vielleicht:** Gute Ideen ohne aktuelle Priorität in `Backlog` sammeln.

Du kannst die Datei direkt in der GitHub-App oder im Browser bearbeiten. Änderungen unterwegs werden gespeichert, sobald du sie committest. Abends kannst du dieselbe Datei am Rechner öffnen und die Punkte abarbeiten.

## Inbox — schnell notieren

<!-- Neue Einfälle, Bugs und Wünsche hier ungefiltert ergänzen. -->
- [ https://github.com/balasakthi/EX-Impression evtl für legacy icons ]
- [ https://react-weather-effects.vercel.app/fog gimic für wallpaper?  ]
- [https://x.com/lucass0x/status/2132604667423064116?s=46&t=Jw5PH7YV6DrkahQcrBKzvw nützlich? ]
## Next — als Nächstes

<!-- Die wichtigsten Aufgaben für die nächste Coding-Session. -->
- [ ] 

## In Progress — gerade in Arbeit

<!-- Aktuell bearbeitete Aufgaben; kurz notieren, woran du zuletzt warst. -->
- [ ] 

## Backlog — später / Ideen

<!-- Gute Ideen ohne aktuelle Priorität. -->
- [ ] **Liquid Glass UI als Design- und Technikreferenz prüfen:** https://liquidglass.onemorethink.dev/ – passende Effekte und Interaktionen (Refraction, Rim-Light, Glasmaterialien, animierte Controls) analysieren. Nicht die React-Komponenten übernehmen: LEA bleibt nativ Android/Kotlin. Shader-/Rendering-Ansätze auf Android übertragen und Performance, Akkuverbrauch sowie Reduced Motion testen.
- [ ] 

### Zukunftspläne

Diese Ideen sind ausdrücklich langfristig gedacht und haben aktuell keine Umsetzungspriorität.

- [ ] **Tablet-Modus:** Eine angepasste Oberfläche für größere Displays entwickeln, mit sinnvoller Nutzung des zusätzlichen Platzes und einer Bedienung, die sich auf dem Tablet natürlich anfühlt.
- [ ] **Widgets auf dem Startbildschirm:** Das Widget-Konzept weiter ausarbeiten und ermöglichen, Widgets direkt auf dem normalen Homescreen zu platzieren – ähnlich dem Grundgedanken bei iOS, aber passend zum eigenen LΞA-Design und Bedienkonzept.
- [ ] **Animierte App-Icons:** Optional dezente, bewegte Icon-Animationen als kleine visuelle Spielerei prüfen. Dabei auf flüssige Darstellung, Akkuverbrauch und eine Möglichkeit zum Deaktivieren achten.
- [ ] **Eigenes Icon-Pack:** Eine vollständige, eigenständige Icon-Familie für LΞA entwickeln. Die visuelle Richtung verbindet Skeuomorphismus aus der iOS-4-bis-iOS-6-Ära (realistische Materialien und Texturen wie Leder, Papier, Glas und Metall) mit modernen Gestaltungselementen wie subtilen Glaseffekten, Reflexionen und Licht. Plexur dient vorerst als Inspiration bzw. Übergangslösung; langfristig sollen die Icons individuell gestaltet oder erstellt werden und optisch perfekt zu LΞA passen.

## Done — erledigt

<!-- Abgeschlossene Punkte; bei Bedarf ältere Einträge später archivieren. -->
- [x] v1.4.6: Atelier-Oberfläche (schwebendes Dock, Kupfer/Tinte), Layout-Import lehnt fremdes JSON ab, Hintergrundbilder werden verkleinert dekodiert, Benachrichtigungszähler bauen die Seiten nicht mehr neu, ungenutzte Berechtigungen und toter Code entfernt, CI mit Build, Lint und Unit-Tests.
- [x] v1.4.5: Material-U-Iconfarbe einstellbar – automatisch aus dem System-Hintergrund (Material You) oder manuelle Ton-Voreinstellung; gilt für Monochrom-, Silhouetten- und Wash-Icons sowie die Material-Akzente.
- [x] v1.4.4: Legacy-Icons ohne Rahmen finalisiert (formtreue Cutouts wie Apple 2000–2014, dunkle Glyphen hell eingefärbt, verschachtelte Adaptive Icons fallen aufs vollständige Motiv zurück).
- [x] v1.4.3: Legacy-Icons an altem Android orientiert (Galaxy S3/S4/S5): echte Samsung-4.x-Motive (2013) aus der Drive-Sammlung als Pack; übrige Apps als formtreue Cutouts ohne Rahmen, dunkle Glyphen hell eingefärbt; verschachtelte Adaptive Icons (Vanadium/Chrome) fallen aufs vollständige Motiv zurück.
- [x] v1.4.2: Legacy-Icons als formtreue Cutouts ohne Rahmen (Apple-Stil 2000–2014); unleserlich dunkle Glyphen werden hell eingefärbt, deckende Motive bleiben vollständig erhalten.
- [x] v1.4.1: Bedienung ohne Schnickschnack – wandernde Glanzkante beim Seitenwechsel entfernt (statisch), Sheen-Overlays auf Tablets deaktiviert, Haltezeit für den Bearbeitungsmodus auf normales Long-Press-Maß (500 ms), größerer Widget-Optionen-Griff (36 dp).
- [x] v1.4.0: Komplettes Theme-Aussehen überarbeitet und feingeschliffen (konsistente Radien/Töne beider Themes, Sidebar-Auswahl tonal, Glas-Flächen Material deckender).
- [x] v1.4.0: Material-U-Theme weiter ausgearbeitet (alle Icons angepasst: Monochrom-Silhouette/Wash, tonale Sidebar-Pille, Pillen-Buttons).
- [x] v1.4.0: Optionale Widgets auf Startseiten umgesetzt (per Menü zwischen Widget-Seite und App-Seiten verschiebbar; Hinzufügen von einer App-Seite platziert dort, volle Breite oben).
- [x] v1.4.0: Große Fehlersuche auf Pixel 7a + Yoga Book (Tablet-Absturz in den Einstellungen durch OOM, gestreckte Vorschlags-Karte unter Android 13, Kategorie-Crash im Zwei-Spalten-Modus behoben).
- [x] v1.4.0: Tabletmodus ausgearbeitet (iPad-Zwei-Spalten-Einstellungen mit pane-breiter Detailansicht, Glyphen im Glas-Stil größer/uniformer, kompakte Widget-Seite).
- [x] v1.4.0: Icon-Abdeckung erweitert (PlagueSur-Appfilter auf 1608 Zuordnungen für gängige Apps und OEM-System-Apps ausgebaut).
- [x] v1.3.3: Home-Menü, Sheets, Dock, Ordner, Suche, Widget-Seite und Einstellungs-Unterseiten auf dem Pixel 7a geprüft.
- [x] v1.3.3: Android-13+-Hintergrundbild-Zugriff sauber abgefangen; Blur-Hinweis für eigene Wallpaper ergänzt.
- [x] v1.3.3: Verwaiste App-Widget-Bindungen werden automatisch entfernt.
- [x] v1.3.4: Dock-Icon lässt sich ohne Duplikat auf die App-Seiten ziehen und wieder andocken.
- [x] v1.3.5: Material-U-Theme (Material You) als Alternative zum iOS-Look; iOS bleibt Standard/Default. Ersetzt das unveröffentlichte KDE-Plasma-Experiment.
- [x] v1.3.5: Neuer flacher Icon-Stil „Material U“ (tonale Container-Kacheln); im Material-U-Theme automatisch aktiv, Icons aktualisieren sich sofort beim Wechsel.
- [x] v1.3.6: Adaptive-Icon-Ebenen in allen Themes/Stilen korrekt rendern – transparente Motivkanten werden mit der eigenen Kantenfarbe bis zur Maske gefüllt.
- [x] v1.3.6: Monochrom-Schicht (Themed Icons, Android 13+) im Material-U-Stil mit Primärfarbe getönt, wo Apps sie bereitstellen; Fallback auf das Farbglyph.
- [x] v1.3.6: LEA-App-Icon als echtes Adaptive Icon mit Monochrom-Schicht; Dock- und Ordner-Icons werden beim App-Merge auf den frischen Stand gebracht.
- [x] v1.3.7: Alle Material-U-Icons angepasst – Adaptive-Vordergrundebenen als getönte Silhouette, Legacy-/Pack-/Custom-Motive entsättigt mit Primärfarben-Wash auf der Container-Kachel.
- [x] v1.3.8: Icon-Auswahl aufs Wesentliche reduziert – nur noch PlagueSur, Android Material U und Android Legacy; die alte Icon-Stil-Auswahl (Klassisch/Frosted/Gloss) ist entfernt, die Behandlung folgt Theme + Pack.
- [x] v1.3.8: Einstellungen wie bei Apple: iPad-Zwei-Spalten-Layout (Sidebar + Detail) im Querformat, einspaltige Liste mit Kategorie-Seiten im Hochformat und auf Handys.
- [x] v1.3.8: OutOfMemory-Schutz für die Einstellungs-Hintergrundvorschau und schlankeres Icon-Rendering (Probe statt Vollbild-Temp) auf speicherschwachen Tablets.
- [x] Tablet-Layout: iPad-Raster 6×5 in beiden Ausrichtungen, größere Icons (76dp), Zeilen über die Höhe verteilt, zentrierte Sheets/Einstellungen/Widget-Seite, Dock-Cluster mittig, freie Rotation nur auf Tablets.
- [x] Auf Lenovo Yoga Book (Android 7.1.1, temporärer minSdk-25-Testbuild) geprüft: Theme-Wechsel, Rotation, Einstellungen, Sheets; Tablet nicht gesperrt.
- [x] v1.3.4: Backup & Restore vollständig geprüft (Teilen, Kopieren, Wiederherstellen, Fehlerfall, Zurücksetzen).
- [x] Einstellungsseite und ihren Aufbau überarbeitet.
- [x] Wallpaper beziehungsweise App-Hintergrund angepasst.
- [x] Funktion für vollständige eigene Icon-Sets ergänzt.
- [x] Aufbau und Bedienung der Widgets weiterentwickelt.
- [x] Widgets anpassbar und bearbeitbar gemacht.
- [x] Mehrere Widgets gleichzeitig hinzufügen und verwalten.
- [x] Fehler bei Widgets und ihrer Bedienung behoben.
- [x] Übersetzung ins Englische und Unterstützung der Systemsprache ergänzt.

## Geparkte Aufgaben — Geräte-Performance

Diese beiden Tests bleiben offen, bis die Geräte für reproduzierbare Messungen verfügbar sind. Die bisherige Analyse und Testhinweise stehen in [PERFORMANCE.md](PERFORMANCE.md).
- [ ] Performance auf dem Samsung Galaxy S10 messen und verbessern.
- [ ] Performance auf dem Samsung Galaxy A02 messen und verbessern.
- [x] https://github.com/MedTahiri/ai-launcher-android anschauen — Ideen: Rechner/Shortcuts in der Suche, Fokus-Regeln, Profile.
- [x] einstellungs layout? https://github.com/babstrap/babstrap_settings_screen — farbige Icon-Chips, große Abschnittstitel und Gruppenkarten übernommen; Karten als dunkles Liquid Glass transparent.
- [x] Dock nach iOS 7–10: volle Breite, bündig unten, dunkles transparentes Liquid Glass über dem Wallpaper.

## Arbeitsnotizen

<!-- Optional: letzter Stand, Testgerät, betroffener Bereich oder nächster konkreter Schritt. -->
- Letzter Stand:
- Nächster Schritt:
- Testgerät / Android-Version:

