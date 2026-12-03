# Grove Tycoon

An idle tree-farming tycoon for Android. Plant trees, water them, harvest them for coins, unlock better trees and more land, upgrade everything, and rebirth for Spirit Seeds that boost your income forever.

![Grove Tycoon screenshots](store/feature-graphic.png)

## Install it on your phone

1. Download [`dist/GroveTycoon-1.0.0.apk`](dist/GroveTycoon-1.0.0.apk) on your Android phone (Android 5.0 or newer).
2. Open it. If asked, allow your browser or file manager to "install unknown apps".
3. Tap **Install** and play.

The `.aab` file next to it is the version you upload to Google Play.

## Play in your browser

The same game also runs in any modern browser, on iPhone, iPad, Android or a computer:

- **On claude.ai:** https://claude.ai/artifact/UkxTGioeyEajn34d8mCqoL (private until you share it from its Share menu). When you're signed in, progress is kept in your own private save, so it follows you between devices.
- **On GitHub Pages:** `https://valaevix-cell.github.io/Gaffer27/grove-tycoon/play/` once this folder is on the branch Pages serves. Progress is saved in the browser. On a phone, use "Add to Home Screen" for a full-screen app.
- **Locally:** open `play/index.html`.

Controls: tap or click to plant, water and harvest, and drag across trees to harvest several. The mouse wheel scrolls panels, and Esc closes them.

## What's in the game

- **13 tree species**, each drawn and animated differently: Oak, Birch, Pine, Apple, Cherry Blossom, Maple, Palm, Baobab, Redwood, Crystal, Ember, Cosmic and Money Tree.
- **Tap to water, tap or swipe to harvest.** Coins fly into your counter. Two-finger tapping works too.
- **Golden trees** (5x value), **lucky golden birds** to catch, **rain showers** (2x growth) and **price booms** (2x value).
- **Upgrades:** Fertilizer, Market Deals, Watering Can, Lumberjack Crew (auto-harvest), Lucky Clover, Night Shift (offline earnings), plus 12 plots of land.
- **Rebirth** for Spirit Seeds (+10% income each, forever).
- **Quest line** that doubles as the tutorial, then endless quests; **32 achievements** (+2% income each).
- **Offline progress** with a "welcome back" summary.
- A **day/night cycle** with stars, moon and fireflies, glowing magic trees at night, a windmill and drifting clouds.
- Synthesised sound effects, haptics, a 30 FPS battery saver, and the predictive back gesture.
- Works on phones and tablets in any aspect ratio, and handles notches and gesture navigation.

**Light by design:** the APK is about 280 KB. Everything is drawn with vector shapes (no image assets), sounds are generated in code, particles are pooled and paints reused so the game loop barely allocates, and the app needs **no permissions at all**.

## Project layout

```
app/src/main/java/com/grovetycoon/game/
  core/            the whole game in plain Java (no Android imports)
    Game.java      rules, economy, events, quests, offline progress, save/load
    Draw.java      sky, land, weather, 13 tree species, icons
    Ui.java        HUD, panels, dialogs, touch handling
    Data.java      species, upgrades, prices, quests, achievements
    Fx.java        pooled particles and floating text
    Sfx.java       sound synthesis
  MainActivity.java, GameView.java, AndroidGfx.java, AndroidPlatform.java   the Android layer
web/               browser layer (TeaVM): WebMain, WebGfx (canvas), WebPlatform, plus shell.html
play/              the built browser game (index.html is self-contained)
tools/src/         desktop tools: screenshots, icon renderer, balance-simulation bot
store/             Play Store graphics and listing text
privacy.html       privacy policy (served by GitHub Pages)
dist/              built, signed APK and AAB
```

## Build it

You need a signing key once, then a single command:

```bash
sudo apt-get install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 openjdk-17-jdk
./make-keystore.sh     # once: creates keystore/upload.jks + keystore/keystore.properties
./build.sh             # writes dist/GroveTycoon-<version>.apk and .aab
```

`build.sh` uses the Debian/Ubuntu Android command-line tools, so it doesn't need Android Studio or the SDK manager. The first run downloads bundletool from GitHub.

**Android Studio:** open this folder and build normally. The Gradle files (AGP 8.11.1, compile/target SDK 36) build the same sources; `app/build.gradle` signs release builds with `keystore/keystore.properties` if it exists. If Android Studio offers to upgrade the Android Gradle Plugin, accept.

**Browser version:** `./build-web.sh` compiles the same Java core to JavaScript with [TeaVM](https://teavm.org) (via Maven) and bundles it into `play/index.html`, about 180 KB.

**Version numbers** live in `app/build.gradle` (`versionCode`, `versionName`); `build.sh` reads them from there too.

> **Keep your keystore safe.** `keystore/` is git-ignored on purpose. Back up `upload.jks` and `keystore.properties`: you need them to publish updates.

## Desktop tools

The game core is plain Java, so it runs on a desktop JVM too:

```bash
mkdir -p /tmp/gt && javac -d /tmp/gt app/src/main/java/com/grovetycoon/game/core/*.java tools/src/com/grovetycoon/game/core/*.java
FONT=app/src/main/assets/fonts/LilitaOne-Regular.ttf
java -Djava.awt.headless=true -cp /tmp/gt com.grovetycoon.game.core.Shots shots /tmp/gt/shots $FONT        # screenshots + store frames
java -Djava.awt.headless=true -cp /tmp/gt com.grovetycoon.game.core.Shots icons app/src/main $FONT store   # launcher icons + store art
java -Djava.awt.headless=true -cp /tmp/gt com.grovetycoon.game.core.Shots sim /tmp/gt $FONT 8 2            # 8h balance bot at 2 taps/s
```

## Publishing on Google Play

Everything for the listing is in [`store/listing.md`](store/listing.md): name, descriptions, content-rating and data-safety answers, graphics, and a release checklist. The privacy policy URL is `https://valaevix-cell.github.io/Gaffer27/grove-tycoon/privacy.html`, which goes live once this folder is on the branch GitHub Pages serves.

To publish under your own package name, change `applicationId` and `namespace` in `app/build.gradle` (and the Java package if you like) before your first upload. A package name can't be changed after the app is published.

## Credits

Game code and art: original, drawn procedurally in code.
Font: [Lilita One](https://fonts.google.com/specimen/Lilita+One) by Juan Montoreano, SIL Open Font License 1.1 (`app/src/main/assets/fonts/OFL.txt`).
