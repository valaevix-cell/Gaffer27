# Google Play listing: Grove Tycoon

Copy-paste text and answers for the Play Console. Graphics are in this folder.

## Main store listing

**App name** (30 max): `Grove Tycoon: Idle Tree Farm`

**Short description** (80 max):
`Plant trees, harvest coins and grow a magical grove. A relaxing idle tycoon!`

**Full description** (4000 max):

```
Grow a grove, harvest the profits, build a tree empire!

Grove Tycoon is a cosy idle farming game. Plant a sapling, tap to water it, then harvest it for coins the moment it's ready. Spend your coins on better seeds, more land and upgrades, and watch a little meadow grow into a glowing orchard of magical trees.

🌳 13 TREES TO DISCOVER
Start with a humble Oak, then unlock Birch, Pine, Apple, Cherry Blossom, Maple, Palm, Baobab and Redwood, all the way up to the shimmering Crystal Tree, the fiery Ember Tree, the starry Cosmic Tree and the legendary Money Tree.

✨ GOLDEN TREES & LUCKY BIRDS
Any tree can grow golden and sell for 5x. Keep an eye on the sky: catch the lucky golden bird for a big bonus.

🌦️ A LIVING WORLD
Day turns to night, fireflies come out, rain showers make everything grow twice as fast, and price booms send one tree's value soaring.

⚒️ UPGRADE EVERYTHING
Fertilizer, Market Deals, Watering Can, Lucky Clover and more. Hire a Lumberjack Crew to harvest for you, and keep earning while you're away with Night Shift.

🌱 REBIRTH FOR SPIRIT SEEDS
Restart your grove to earn Spirit Seeds that boost your income forever, then grow back faster and further.

🏆 QUESTS & ACHIEVEMENTS
A guided quest line teaches you the ropes, and 32 achievements each add a permanent income bonus.

• Plays offline: no internet connection needed
• No ads, no in-app purchases, no accounts, no tracking
• Tiny download, light on battery (optional 30 FPS battery saver)
• Swipe across trees to water and harvest them in one go

Plant your first seed today and grow the richest grove around!
```

**App category:** Game → Simulation (alternative: Casual)
**Tags:** Idle, Tycoon, Farming, Casual, Offline, Single player

## Graphics

| Asset | File | Spec |
|---|---|---|
| App icon | `icon-512.png` | 512 × 512 PNG |
| Feature graphic | `feature-graphic.png` | 1024 × 500 PNG, no alpha |
| Phone screenshots | `screenshots/screenshot-1.jpg` … `screenshot-5.jpg` | 1080 × 1920 |
| Extra (no caption) | `screenshots/raw-day.jpg`, `raw-night.jpg` | 1080 × 1920 |

Tablet screenshots are optional. The game supports tablets (it centres the play area), so you can reuse the phone shots or skip that section.

## App content answers

- **Privacy policy URL:** `https://valaevix-cell.github.io/Gaffer27/grove-tycoon/privacy.html` (live once this folder is on the branch GitHub Pages serves)
- **Ads:** No, the app does not contain ads
- **App access:** All functionality is available without special access
- **Content rating (IARC questionnaire):** category "Game". Answer **No** to violence, fear, sexuality, language, controlled substances, gambling (there is no real-money or simulated gambling) and user interaction/sharing. Expected rating: Everyone / PEGI 3.
- **Target audience:** choose 13+ age groups (13–15, 16–17, 18+). Choosing under-13 ages enrols the app in Google Play's Families policy, which needs extra declarations.
- **News app:** No
- **Data safety:** *Does your app collect or share any of the required user data types?* **No.** The app has no internet permission. Progress is stored only on the device (Android's own device backup may include it, which is not developer data collection).
- **Government app / Financial features / Health:** No
- **In-app purchases:** none

## Release checklist

1. Create the app in Play Console (default language English, type Game, Free).
2. Fill in the store listing and app content sections above.
3. Production (or Internal testing first) → Create release → upload `dist/GroveTycoon-<version>.aab`.
   Accept **Play App Signing**: Google keeps the app signing key and your `keystore/upload.jks` becomes the upload key.
4. Release notes: `First release: plant, grow and harvest 13 kinds of trees!`
5. Roll out. New personal developer accounts must run a closed test with at least 12 testers for 14 days before production access.

For each update, raise `versionCode` (and usually `versionName`) in `app/build.gradle`, rebuild, and upload the new `.aab`.
