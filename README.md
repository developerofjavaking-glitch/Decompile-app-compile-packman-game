<div align="center">

[![Pac-Man Classic Arcade Banner](docs/pacman-banner.gif)](docs/pacman-banner.gif)

# Pac-Man — Classic Arcade Edition

**A native Android rewrite of classic Pac-Man built with Kotlin, Jetpack Compose, Material Design 3, and DataStore.**

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Language-Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![MinSDK](https://img.shields.io/badge/Min%20SDK-26-00F0FF?style=for-the-badge)

</div>

---

## Animated Preview

The banner above ([`docs/pacman-banner.gif`](docs/pacman-banner.gif)) illustrates the retro neon arcade loop: Pac-Man chomping through pellets, grabbing a pulsing Power Pellet, and turning the tables on frightened ghosts.

---

## Features

- **Classic 28×31 Maze**: Symmetrical arcade corridors rendered on Jetpack Compose `Canvas` with neon-blue walls, wrap-around side tunnels, 240+ dots, and 4 pulsing power pellets.
- **Four Authentic Ghost AI Personalities**: Wave-driven `SCATTER` / `CHASE` / `FRIGHTENED` / `EATEN` state machine with cornering and ghost-house respawn logic.
- **Arcade Progression & Scoring**: Level-scaled speeds, bonus fruits (`Cherry` through `Key`), ghost-eat combo multipliers (`200 / 400 / 800 / 1600`), and an extra life awarded at `10,000` points.
- **Synthesized 8-Bit Audio & Haptics**: Real-time procedural `AudioTrack` waveforms for intro jingle, waka-waka chomps, power pellets, ghost captures, bonus fruit chimes, and death slide, plus optional haptic pulses.
- **Flexible Controls & Adaptive Layout**: Switch between **D-Pad + Swipe** (Compact, Standard, or Large virtual D-pad) and **Swipe Only**, toggle **1.5× Fast Forward**, and play seamlessly in both portrait and landscape/tablet layouts.
- **Local Persistence**: High scores, settings, and mid-game **Save State / Load State** snapshots persisted locally with Jetpack DataStore.

---

## Ghost Cast & Scoring

| Ghost | Nickname | Targeting Behavior |
| :--- | :--- | :--- |
| **Blinky** | Shadow | Relentless direct chaser targeting Pac-Man's current tile |
| **Pinky** | Speedy | Ambusher targeting 4 tiles ahead of Pac-Man's direction |
| **Inky** | Bashful | Flanking tactician using Blinky's vector relative to Pac-Man |
| **Clyde** | Pokey | Chases from afar and retreats to his corner when within 8 tiles |

- **Dot**: `10 pts`
- **Power Pellet**: `50 pts` (frightens ghosts)
- **Frightened Ghosts**: `200` → `400` → `800` → `1600 pts`
- **Bonus Fruits**: `100` to `5000 pts` scaling by level
- **Extra Life**: `10,000 pts`

---

## Project Structure

- `app/src/main/java/com/example/MainActivity.kt` — Edge-to-edge activity host with lifecycle auto-pause
- `app/src/main/java/com/example/game/ClassicMaze.kt` — 28×31 maze layout, walkability, tunnel, and scatter targets
- `app/src/main/java/com/example/game/PacManViewModel.kt` — 60 FPS game loop, ghost AI, collisions, and save/load state
- `app/src/main/java/com/example/game/RetroSoundEngine.kt` — Procedural 8-bit `AudioTrack` sound synthesizer
- `app/src/main/java/com/example/data/ArcadePreferencesRepository.kt` — DataStore preferences, high score, and snapshot persistence
- `app/src/main/java/com/example/ui/` — Compose screens, `MazeCanvas`, virtual `ArcadeDPad`, and M3 settings/pause/title overlays

---

## Build & Test

```bash
# Build debug APK
./gradlew :app:assembleDebug

# Run unit tests (maze reachability, tunnel wrapping, ghost gate rules)
./gradlew :app:testDebugUnitTest
```
