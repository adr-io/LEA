[![English](https://img.shields.io/badge/Language-English-blue)](README.md)

# LΞA — Liquid. Elevated. Aesthetic.

**LΞA** (früher „iOS Launcher“) ist ein schlanker Android-Launcher: alle Apps direkt auf
Startbildschirmseiten, keine App-Schublade, Widgets auf einer eigenen Seite links.
Der Startbildschirm ist **Liquid Glass**: mattierte, durchscheinende Flächen, ein
heller feiner Rand, weiche Schatten und großzügige Rundungen über dem Hintergrundbild.
Atelier behält einen warmen Rand, Material U einen kühlen; beide sitzen in demselben Glas.
Das Dock schwebt. Die erste Startseite zeigt Uhr, einen Wetter-Platzhalter und das Datum.

> Inspiriert von [Bliss Launcher](https://doc.e.foundation/de/os/apps/bliss-launcher/) und
> der Designwelt klassischer Apple-Geräte ([iOS 26 / Liquid Glass](https://github.com/QWEA0/Liquid-Glass-Android)).

**Autor:** Jonas Adrio · **Lizenz:** MIT (siehe [LICENSE](LICENSE)) · Open Source

## Die Geschichte hinter LΞA

LΞA ist ein persönliches Android-Launcher-Projekt – entstanden aus Neugier, praktischer Tüftelei und dem Wunsch, etwas zu entwickeln, das sich für mich richtig anfühlt.

Mein Haupt-Handy ist zwar ein iPhone, aber als Zweitgerät nutze ich auch ein Smartphone mit GrapheneOS und probiere weitere Android-Geräte mit unterschiedlichen Custom-ROMs aus. Im Laufe der Zeit habe ich viele Android-Launcher getestet, aber keiner hat sich für mich wirklich so angefühlt, wie ich es mir wünsche. An Apple gefällt mir die unkomplizierte Bedienung: einfach zu verstehen, leicht zu benutzen, ohne unnötigen Schnickschnack – es funktioniert einfach. Genau dieses Gefühl von Klarheit und Einfachheit möchte ich mit LΞA auch auf Android bringen, ohne dabei auf die Möglichkeiten zu verzichten, die ich an Android schätze.

Mein Zugang zu Technik ist schon immer praktisch geprägt: Ich repariere Smartphones, Tablets und Computer, baue und repariere PCs, probiere Linux und verschiedene Betriebssysteme aus und lerne am liebsten, indem ich Dinge selbst teste. Ich behaupte nicht, schon alles zu können oder zu wissen. Mir macht es Spaß, herauszufinden, wie etwas funktioniert, zu experimentieren, Fehler zu machen, sie zu beheben und Ideen Schritt für Schritt umzusetzen.

Genau dafür steht LΞA. Es ist ein fortlaufendes persönliches Projekt und kein fertiges Produkt mit dem Anspruch, für jeden der perfekte Launcher zu sein. Ich möchte weiterhin andere Launcher testen, Inspiration sammeln und neue Ansätze ausprobieren – während ich die Funktionen und Details entwickle, die ich selbst spannend finde.

### Warum der Name LΞA?

Der Name hat einen persönlichen Ursprung. Als ich mit dem Projekt angefangen habe, hatte ich noch keinen Namen und mir wollte einfach nichts Passendes einfallen. Da meine erste Tochter Lea heißt, habe ich mich irgendwann spontan dazu entschieden, den Launcher nach ihr zu benennen. Die Bedeutung der drei Buchstaben kam erst danach:

**LΞA — Liquid. Elevated. Aesthetic.**

Das stilisierte **Ξ** ist Absicht: Es gehört zur visuellen Identität des Projekts und ist kein Schreibfehler.

**Aus Neugier entstanden. Von eigenen Ideen geprägt. Immer in Entwicklung.**

## Screenshots

| App-Seite | Widget-Seite |
|:---:|:---:|
| ![App-Seite](screenshots/lea_home.png) | ![Widget-Seite](screenshots/lea_widgets.png) |
| **4×6-Raster** ohne Karten, schwebendes iOS-Glass-Dock mit vier Favoriten, Seitenindikator, Ordner-Vorschau | **Suche + Vorschläge** als echtes Liquid Glass, Widget-Bereich |

| Bearbeitungsmodus | Ordner |
|:---:|:---:|
| ![Bearbeitungsmodus](screenshots/lea_edit_mode.png) | ![Ordner](screenshots/lea_folder.png) |
| **Wackeln**, Minus-Abzeichen zum Deinstallieren, „Fertig“ + Einstellungen | **Ordner-Overlay** mit Scrim, solider Karte und App-Raster |

| Einstellungen | Eigene Icons |
|:---:|:---:|
| ![Einstellungen](screenshots/lea_settings.png) | ![Eigene Icons](screenshots/lea_custom_icons.png) |
| **Gruppierte iOS-Karten** mit Sprache, Wallpaper-Effekten, Icon-Pack u. a. | **Bilder pro App** mit eigenem Badge, ZIP-Import/-Export und Zurücksetzen |

> Die Screenshots stammen von einem Pixel 7a (GrapheneOS) aus Version 1.4.5, vor dem
> Atelier-Umbau (schwebendes Dock, kupferfarbene Seitenmarken, cremefarbene Beschriftungen).
> In dieser Umgebung gibt es kein Emulator-Display, daher wurde 1.4.6 nicht neu aufgenommen.

## Funktionen

- **Bliss-Layout**: Widget-Seite ganz links (Position 0), danach die App-Seiten; Start auf der ersten App-Seite.
- **Keine App-Schublade**: Jede installierte App liegt direkt auf einer Startbildschirmseite (4×6).
- **Schwebendes Glas-Dock**: Vier Favoriten in einer mattierten Kapsel mit hellem Rand und weichem Schatten, über der Navigationsleiste.
- **Widget-Seite**: Suchleiste, Vorschläge (zuletzt verwendete Apps) und ein scrollbarer Bereich,
  der **beliebig viele Widgets** untereinander stapelt. Jedes lässt sich über sein `⋯`-Menü in der
  Höhe ändern, nach oben/unten verschieben, einrichten und entfernen; Reihenfolge und Höhen bleiben
  über Neustarts erhalten.
  Widgets können auch auf den App-Seiten leben: per Menü dorthin verschieben (oder auf einer
  App-Seite hinzufügen) – sie sitzen dann vollbreit oben auf der ersten App-Seite.
- **Liquid Glass**: Suche und Vorschlags-Karte nutzen die [LiquidGlass-Bibliothek](https://github.com/QWEA0/Liquid-Glass-Android)
  mit Backdrop-Blur, Lichtkante und dynamischem Hintergrund.
- **Ordner**: Zwei Apps per Drag & Drop übereinanderziehen; Vorschau als 2×2-Kachel, Inhalt im Overlay,
  Persistenz über Neustarts.
- **Drag & Drop**: Umsortieren, in den Dock ziehen, in Ordner ablegen, aus Ordnern herausziehen.
- **Bearbeitungsmodus**: Sanftes Wackeln, Minus-Abzeichen für deinstallierbare Apps, „Fertig“-Button.
- **Benachrichtigungsabzeichen**: Zähler über einen Notification-Listener (muss vom Nutzer freigegeben werden).
- **Einheitliche iOS-Icons**: Jedes App-Symbol wird in eine Superellipse („Squircle“) maskiert und erhält
  eine dezente Glas-Lichtkante – angelehnt an Apples [Icon Composer](https://developer.apple.com/icon-composer/).
- **Icon-Packs**: nur die drei Essentials — **PlagueSur** (integriertes Set mit 1600+ Paket-Zuordnungen, GPL-3.0 — siehe
  Credits), **Android Material U** (die Adaptive-System-Icons der Apps) und **Android Legacy**
  (Samsung-Android-4.x-Kacheln von 2013 (Galaxy S3/S4/S5) plus formtreue Cutouts
  für nicht zugeordnete Apps: kein Squircle, kein Rahmen, kein Glanz – dunkle
  Glyphen werden hell eingefärbt und bleiben lesbar). Die Oberfläche folgt dem Design:
  Liquid Glass ergänzt die Glas-Squircle-Kante, Material U rendert tonal/monochrom angepasste Icons,
  deren Farbe unter **Einstellungen → Darstellung → Material-U-Iconfarbe** einstellbar ist:
  automatisch aus dem System-Hintergrund abgeleitet oder als feste Voreinstellung.
- **Lokalisierung**: Englisch ist die Standardsprache der Ressourcen, Deutsch liegt als vollständige
  Übersetzung bei. Standardmäßig folgt der Launcher der Android-Systemsprache; unter
  **Einstellungen → Sprache** lässt sich Deutsch oder Englisch auch fest einstellen.
- **Eigene Icon-Sets**: Einzelnen Apps ein beliebiges Bild zuweisen, Icons zurücksetzen oder ein
  komplettes Set als ZIP (`<Paket>.png` pro App) exportieren und importieren. Eigene Icons haben
  Vorrang vor Icon-Packs und System-Symbolen und liegen privat im App-Speicher.
- **Einstellungen**: iOS-Gruppenlook (abgerundete Karten, Abschnitte) mit Sprache, Standard-Launcher-
  Status, Hintergrundbild (Auswahl, Abdunkeln, Weichzeichnen, System-Wallpaper zurücksetzen),
  Icon-Pack, Raster (3–8 Spalten), Icon-Größe, Animationen, Layout-Sperre,
  Benachrichtigungs-Badges, versteckten Apps, Backup/Wiederherstellung und Info-Bereich mit Version.
  Auf Tablets im Querformat nutzt die Einstellungsseite ein iPad-artiges Zwei-Spalten-Layout
  (Sidebar + Detail); Hochformat und Handys zeigen die einspaltige Liste mit Kategorie-Seiten.
- **Designs**: der Standard-Look **Atelier** (weiter unter dem gespeicherten Wert `ios`, damit vorhandene Theme-Wahl erhalten bleibt), plus ein optionales **Material-U**-Design
  (Googles Material You, dunkle Tonale-Palette: Primärfarbe #A8C7FA auf tiefem Blaugrau,
  große Rundungen, Pillen-Buttons) — umschaltbar unter **Einstellungen → Darstellung → Design**.
  Das Icon-Artwork kommt aus einem der drei Packs oben (PlagueSur, Android Material U,
  Android Legacy); das Design steuert die Oberfläche.
  App-Icons werden in jedem Design und Stil ebenenkorrekt aus ihren Adaptive-Icon-Schichten
  gerendert: Deckt der Hintergrund die Zeichenfläche nicht vollständig ab, wird die Maske mit
  der eigenen Kantenfarbe des Motivs gefüllt. Im Material-U-Stil wird jedes Icon ans Design
  angepasst: Monochrom-Schicht (Android 13+) mit der Primärfarbe getönt, wo die App sie
  bereitstellt, sonst die Adaptive-Vordergrundebene als getönte Silhouette und Legacy-/
  Pack-/Custom-Motive entsättigt mit Primärfarben-Wash auf der Container-Kachel. LEAs eigenes
  Starter-Icon ist ein echtes Adaptive Icon mit
  Monochrom-Schicht.
- **Tablet-Layout** (kleinste Breite ≥ 600dp): Das klassische iPad-Startbildschirm-Raster —
  fest 6×5 (30 Icons pro Seite) in beiden Ausrichtungen, sodass die Icons beim Drehen ihre
  Positionen behalten — mit größeren iPad-Icons (76dp). Sheets, Einstellungen, Ordner und
  Widget-Seite werden innerhalb einer Maximalbreite zentriert, die Dock-Icons sitzen mittig
  als Cluster, und Tablets dürfen frei rotieren (Handys bleiben im Hochformat gesperrt).
- **Randlose Systemleisten**: Status- und Navigationsleiste sind transparent und zeigen das Hintergrundbild.
- **Haptisches Feedback** und iOS-artige Übergänge.

## Architektur

```
com.ioslauncher.launcher/
├── data/                 # AppInfo, FolderInfo, AppRepository, LayoutRepository
├── service/              # Notification-Listener + Badge-Store
├── ui/
│   ├── main/             # LauncherActivity: Paging, Icons, Dock, Ordner, Drag & Drop
│   ├── settings/         # Einstellungen, eigene Icons, versteckte Apps, Backup/Restore
│   └── view/             # Squircle-Icons und Glanzkante unter Android 13
├── util/                 # Extensions, Haptik, Interpolatoren
└── widget/               # AppWidgetHost-Anbindung + Widget-Layout-Persistenz
```

### Wichtige Komponenten

- **`LauncherActivity`** – zentrale Oberfläche: `ViewPager2` mit Widget-Seite + App-Seiten,
  `GridLayoutManager`, Dock, Ordner-Overlay, Bearbeitungsmodus, Persistenz.
- **`LiquidGlassView` (extern)** – Suchleiste, Vorschlags-Karte und Dock; der Hintergrund
  wird einmal gerendert und nur bei Wallpaper-Wechsel neu gezeichnet.
- **`SquircleIconDrawable`** – maskiert jedes App-Icon als iOS-Squircle und zeichnet Glanzkante/Highlight.
- **`IconPackRepository`** – liest ADW/Nova-Icon-Packs (`appfilter.xml`) und bevorzugt Liquid-Glass-Varianten.
- **`WidgetHost`** – bindet System-Widgets in den Widget-Container ein.
- **`WidgetLayoutRepository`** – speichert Widget-Reihenfolge und Höhe pro Widget (in dp) und
  migriert die alte ID-Liste.
- **`CustomIconRepository`** – dekodiert, quadriert und speichert eigene App-Bilder unter
  `files/custom_icons/`; übernimmt ZIP-Import/-Export.
- **`LayoutRepository`** – speichert App-Reihenfolge, Dock und Ordner in `SharedPreferences`.

## Bauen

Voraussetzungen:

- Android SDK (compileSdk 34, minSdk 26)
- JDK 17
- Gradle 8.5 über den mitgelieferten Wrapper (nicht das System-Gradle verwenden)

```bash
cd LEA
JAVA_HOME=/usr/lib/jvm/java-17-openjdk ./gradlew assembleDebug
```

Das APK liegt danach unter `app/build/outputs/apk/debug/app-debug.apk`.

Release-Builds (signiert) entstehen mit `./gradlew assembleRelease`; die
Signaturdaten liegen lokal in `keystore.properties` (nicht im Repository).
Zum Signieren `keystore.properties` und `keystore/ioslauncher-release.jks`
anlegen (Format siehe unten). Das fertige Release-APK liegt unter
`app/build/outputs/apk/release/app-release.apk`.

### Installieren (offizielle Version)

Die aktuelle Version gibt es unter
[Releases → v1.4.6](https://github.com/adr-io/LEA/releases/tag/v1.4.6):

```bash
adb install -r LEA-1.4.6-release.apk
```

1.4.6 ist mit einem neuen Schlüssel signiert, nicht mit dem Keystore von 1.4.5
und früher. Android lehnt das als Update über diese Installationen ab. Die
bisherige LEA zuerst deinstallieren, dann 1.4.6 installieren. v1.0-beta und
v1.0.0 nutzten außerdem eine andere Paket-ID und müssen vor jedem späteren
Build deinstalliert werden.

Zum Testen den Launcher explizit starten:

```bash
adb shell am start -n de.jonasadrio.lea/com.ioslauncher.launcher.ui.main.LauncherActivity
```

## Bedienung

| Aktion | Ergebnis |
|---|---|
| Nach links/rechts wischen | Zwischen Widget-Seite und App-Seiten wechseln |
| App antippen | App starten |
| App lange drücken | Bearbeitungsmodus (Wackeln, Minus-Abzeichen) |
| App auf App ziehen | Ordner erstellen |
| App in den Dock ziehen | App als Dock-Favorit setzen |
| Leere Stelle antippen / Home | Bearbeitungsmodus verlassen |
| Suchleiste antippen | App- und Websuche öffnen |
| Ordner antippen | Ordner-Overlay öffnen |
| `⋯` am Widget antippen | Widget vergrößern/verkleinern, verschieben, einrichten, entfernen |
| Auf der Widget-Seite nach oben/unten wischen | Durch alle Widgets scrollen |
| Einstellungen → Eigene Icons | Bilder pro App zuweisen oder ZIP-Set importieren/exportieren |
| Einstellungen → Sprache | Systemsprache folgen oder Deutsch/Englisch fest einstellen |

## Berechtigungen

- `QUERY_ALL_PACKAGES` – alle installierten Apps anzeigen
- `VIBRATE` – haptisches Feedback bei langem Druck, Bearbeitungsmodus und Ziehen
- `REQUEST_DELETE_PACKAGES` – im Bearbeitungsmodus die Deinstallation anfragen
- `READ_EXTERNAL_STORAGE` – System-Hintergrundbild abdunkeln oder weichzeichnen. Der Code
  fordert diese Berechtigung an, nicht `READ_MEDIA_IMAGES`: `WallpaperManager` prüft
  für `getWallpaperFile()` weiterhin `READ_EXTERNAL_STORAGE`, auch unter Android 13+.
  Angezeigt wird das System-Hintergrundbild über das transparente Fenster auch ohne
  die Berechtigung. Eigene Hintergrundbilder brauchen sie nie.
- `BIND_APPWIDGET` – Widgets einbinden
- `SET_WALLPAPER` / `SET_WALLPAPER_HINTS` – deklariert für Hintergrundwechsel; LEA ruft
  `WallpaperManager.set` selbst nicht auf
- Benachrichtigungsabzeichen laufen über einen `NotificationListenerService`. Android
  gibt diesen Zugriff in den Systemeinstellungen frei; es ist keine `uses-permission`
  der App.

`MANAGE_EXTERNAL_STORAGE`, `SYSTEM_ALERT_WINDOW`, `WRITE_EXTERNAL_STORAGE` und
`RECEIVE_BOOT_COMPLETED` werden nicht angefordert. Nichts im Code hat sie benutzt.

## Hinweise

- Das System-Hintergrundbild wird über das transparente Launcher-Fenster angezeigt und funktioniert
  immer – ganz ohne Speicherzugriff. Für Abdunkeln/Weichzeichnen fragt LΞA einmalig nach der
  Speicher-Berechtigung `READ_EXTERNAL_STORAGE`; ein eigenes Hintergrundbild geht auch ohne. LΞA ändert das System-Hintergrundbild
  selbst nie.
- Der eingebaute Icon-Satz deckt 171 populäre Apps ab; alle übrigen behalten ihr System-Symbol
  (als Squircle maskiert). Zusätzlich kann ein beliebiges ADW/Nova-kompatibles Icon-Pack
  installiert und in den Einstellungen unter **Icon-Pack** gewählt werden.
- Die Suche öffnet die Web-Suche; die App-Suche filtert parallel die installierten Apps.
- Apple **Icon Composer** ist eine macOS-Anwendung; der Launcher bildet dessen Gestaltungsprinzipien
  nach (Squircle, Specular-Highlight, Liquid-Glass-Varianten), kann die App aber nicht bündeln.

## Performance

Profiling-Messwerte, statische Hotspots und die ausstehende S10/A02-Testcheckliste
stehen in [PERFORMANCE.md](PERFORMANCE.md).

## Credits

- Inspiriert vom [Bliss Launcher](https://doc.e.foundation/de/os/apps/bliss-launcher/) von /e/OS.
- Liquid-Glass-Rendering: [QWEA0/Liquid-Glass-Android](https://github.com/QWEA0/Liquid-Glass-Android) (MIT).
- Eingebauter Icon-Satz: [SysAdminDoc/iOSIconPack](https://github.com/SysAdminDoc/iOSIconPack) (MIT).
- Icon-Composer-27-Materialkonstanten: [frontedu/liquid-composer](https://github.com/frontedu/liquid-composer) (MIT).
- Integrierte PlagueSur-Icons: [PlagaMedicum/PlagueSur-icon-theme](https://github.com/PlagaMedicum/PlagueSur-icon-theme)
  (GPL-3.0, als PNG konvertiert; Lizenz und Autoren liegen in `app/src/main/assets/plaguesur/`).
- Compose-Variante als Referenz: [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass).

- Settings-Zeilen-Icons: [Google Material Symbols](https://github.com/google/material-design-icons) (Apache-2.0).

## Lizenz

MIT License – frei verwendbar, veränderbar und weitergebbar.
