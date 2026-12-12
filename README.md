<div align="center">

[![Arcade Hub Pac-Man Banner](docs/pacman-banner.gif)](docs/pacman-banner.gif)

# Arcade Hub — 6-in-1 Neon Retro Collection

**A native Android 6-in-1 arcade hub built with Kotlin, Jetpack Compose, Material Design 3, Navigation Compose, DataStore, and live animated GIF previews.**

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Language-Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![MinSDK](https://img.shields.io/badge/Min%20SDK-26-00F0FF?style=for-the-badge)

</div>

---

## Animated Game Previews

Every game in **Arcade Hub** ships with a real bundled animated GIF banner inside the app launcher cards (`app/src/main/assets/gifs/`) as well as in this repository (`docs/`):

| Game | Animated Banner | Key Mechanics |
| :--- | :---: | :--- |
| **Pac-Man** | [![Pac-Man Banner](docs/pacman-banner.gif)](docs/pacman-banner.gif) | 28×31 neon maze, 4 ghost AIs, power pellets, fruits, D-pad & swipe, save/load states |
| **Chess** | [![Chess Banner](docs/chess-banner.gif)](docs/chess-banner.gif) | Full 8×8 rules, castling, en passant, promotion dialog, undo, Alpha-Beta AI & 2P mode |
| **Flappy Neon** | [![Flappy Neon Banner](docs/flappy-banner.gif)](docs/flappy-banner.gif) | 60 FPS gravity & tap-to-flap physics, parallax skyline, scrolling ground & glowing pipes |
| **Tic-Tac-Toe** | [![Tic-Tac-Toe Banner](docs/tictactoe-banner.gif)](docs/tictactoe-banner.gif) | Animated stroke `X`/`O` drawing, animated win slash, Minimax AI & 2-player scoreboard |
| **Neon Run** | [![Neon Run Banner](docs/runner-banner.gif)](docs/runner-banner.gif) | 60 FPS runner with jump/double-jump, slide under flying drones, spikes & energy coins |
| **Turbo Race** | [![Turbo Race Banner](docs/carrace-banner.gif)](docs/carrace-banner.gif) | 3-lane highway weaving, steering tilt, exhaust flame animation, oncoming traffic & coins |

---

## Core Architecture & Features

- **Unified Arcade Hub**: Responsive Material 3 card grid displaying real animated GIF previews (`ImageDecoder` / `AnimatedImageDrawable`), per-game trophy records, and global sound toggle.
- **Synthesized 8-Bit Audio Engine**: Procedural `AudioTrack` waveforms for chomps, jumps, points, chess checks, victory fanfares, and crash effects.
- **Local DataStore Persistence**: High scores and win counters for all 6 games, control/audio preferences, and Pac-Man mid-game snapshots saved locally on device.
- **Edge-to-Edge & Adaptive Compose UI**: Safe-drawing window insets, portrait/tablet responsive layouts, and custom Compose Canvas animations at 60 FPS.

---

## Project Structure

- `app/src/main/java/com/example/MainActivity.kt` — Edge-to-edge `NavHost` connecting the Arcade Hub and all 6 games
- `app/src/main/java/com/example/hub/` — `ArcadeHubScreen`, `ArcadeHubViewModel`, and route definitions
- `app/src/main/java/com/example/game/` & `app/src/main/java/com/example/ui/` — Classic Pac-Man engine, `MazeCanvas`, sound synthesizer, and cabinet overlays
- `app/src/main/java/com/example/games/chess/` — `ChessEngine` (legal rules + Alpha-Beta AI) and `ChessScreen`
- `app/src/main/java/com/example/games/flappy/` — `FlappyScreen` and 60 FPS pipe physics
- `app/src/main/java/com/example/games/tictactoe/` — `TicTacToeScreen` with Minimax AI and animated marks
- `app/src/main/java/com/example/games/runner/` — `RunnerScreen` with jump/double-jump/slide mechanics
- `app/src/main/java/com/example/games/carrace/` — `CarRaceScreen` with 3-lane traffic dodging and boost coins
- `app/src/main/java/com/example/data/ArcadePreferencesRepository.kt` — DataStore scores, wins, settings, and snapshots
- `app/src/main/assets/gifs/` & `docs/` — Bundled animated GIF banners for all 6 games

---

## Build & Test

```bash
# Build debug APK
./gradlew :app:assembleDebug

# Run JVM unit tests (Pac-Man maze/rules + ChessEngine rules & AI)
./gradlew :app:testDebugUnitTest
```
