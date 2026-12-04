# Lumina Reef: Calm Aquarium

A relaxing virtual aquarium for Android by Maximasoft: design your own reef, feed glowing fish, mix sleep sounds, and use Focus (Pomodoro), Breathe and Sleep modes. Landscape, full screen, works offline.

- Kotlin, Jetpack Compose UI, MVVM + clean layers (`domain/`, `data/`, `ui/`), Hilt, Room, DataStore.
- Own OpenGL ES 2.0 renderer (`render/`): water, god rays, caustics, deformable fish/plant sprites, night glow, rain/snow/storm, shared with the live wallpaper (`wallpaper/`).
- All art is drawn procedurally (`render/art/`); all sounds are synthesized in real time (`audio/`): nature, noise and generative music, played by a Media3 `MediaSessionService` with sleep-timer fade.
- 22 fish, 28 decorations, 5 grounds, 5 waters, 16 sounds; pearls, levels, daily rewards, unlocks.
- Ads (AdMob + UMP): banners only on menu screens, an interstitial only after saving a tank (≥ 4 min apart), optional rewarded videos. Never in Sleep, Focus or Breathe modes, on the aquarium or the wallpaper.
- In-app products: `remove_ads`, `premium_pack` (Play Billing).
- 14 languages from `tools/strings.py` (per-app language picker); launcher icon from `tools/make_icon.py`.

## Build

```
./gradlew assembleDebug
./gradlew bundleRelease
```

Release builds use the real AdMob ids of the "Lumina Reef" app; `-PADMOB_APP_ID / -PADMOB_BANNER / -PADMOB_INTERSTITIAL / -PADMOB_REWARDED` override them. Signing reads `keystore.properties` and the upload keystore (both git-ignored).

## Layout

- `domain/`: catalog of fish, decor, sounds; aquarium model; repository interfaces
- `data/`: Room database and DataStore settings
- `render/`: GL scene simulation, renderer, shaders, procedural art
- `audio/`: DSP, voices, sound engine, playback service
- `ads/`: AdMob/UMP and Play Billing
- `ui/`: Compose screens (home, editor, sounds, focus/breathe/sleep, tanks, collection, settings)
- `docs/privacy.html`: privacy policy (GitHub Pages)
- `store/`: Play listing text and art
