<div align="center">

[![Arcade Hub Pac-Man Banner](docs/pacman-banner.gif)](docs/pacman-banner.gif)

# Arcade Hub — Multiplayer Game Collection

**A native Android 6-in-1 multiplayer & retro arcade game app built with Kotlin, Jetpack Compose, Material Design 3, Navigation Compose, DataStore, and live animated GIF banners.**

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Language-Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Multiplayer](https://img.shields.io/badge/Mode-2P%20Multiplayer%20%26%20Solo-FF0055?style=for-the-badge)
![MinSDK](https://img.shields.io/badge/Min%20SDK-26-00F0FF?style=for-the-badge)

</div>

---

## All Games & Animated GIF Previews

Every game in **Arcade Hub — Multiplayer Game Collection** ships with its own live animated GIF preview both inside the app's launcher cards (`app/src/main/assets/gifs/`) and in this repository (`docs/`):

| Game | Mode | Animated GIF Banner | Key Mechanics |
| :--- | :--- | :---: | :--- |
| **Chess** | **Multiplayer (2P) & vs AI** | ![Chess Animated Banner](docs/chess-banner.gif) | Full 8×8 rules, castling, en passant, promotion dialog, undo, Alpha-Beta AI & 2-player mode |
| **Tic-Tac-Toe** | **Multiplayer (2P) & vs AI** | ![Tic-Tac-Toe Animated Banner](docs/tictactoe-banner.gif) | Animated stroke `X`/`O` drawing, animated win slash, Minimax AI & 2-player scoreboard |
| **Pac-Man** | **Single Player** | ![Pac-Man Animated Banner](docs/pacman-banner.gif) | 28×31 neon maze, 4 ghost AIs, power pellets, bonus fruits, D-pad & swipe, save/load states |
| **Flappy Neon** | **Single Player** | ![Flappy Neon Animated Banner](docs/flappy-banner.gif) | 60 FPS gravity & tap-to-flap physics, parallax skyline, scrolling ground & glowing pipes |
| **Neon Run** | **Single Player** | ![Neon Run Animated Banner](docs/runner-banner.gif) | 60 FPS runner with jump/double-jump, slide under flying drones, spikes & energy coins |
| **Turbo Race** | **Single Player** | ![Turbo Race Animated Banner](docs/carrace-banner.gif) | 3-lane highway weaving, steering tilt, exhaust flame animation, oncoming traffic & coins |

---

## Multiplayer Game Modes

- **Chess (2-Player Pass & Play / vs AI)**: Challenge a friend on the same device in **2 Players** mode or play against the built-in Alpha-Beta AI, complete with legal move highlights, check indicators, castling, en passant, pawn promotion, and move undo.
- **Tic-Tac-Toe (2-Player Pass & Play / vs AI)**: Switch instantly between **2 Players** head-to-head matches and unbeatable Minimax AI with animated `X`/`O` strokes, winning slash animations, and round score tracking.

---

## Core Architecture & Features

- **Unified Arcade Hub**: Responsive Material 3 card grid displaying real animated GIF previews (`ImageDecoder` / `AnimatedImageDrawable`), per-game trophy records, and a global sound toggle.
- **Synthesized 8-Bit Audio Engine**: Procedural `AudioTrack` waveforms for chomps, jumps, points, chess checks, victory fanfares, and crash effects.
- **Local DataStore Persistence**: High scores and win counters for all 6 games, control/audio preferences, and Pac-Man mid-game snapshots saved locally on device.
- **Edge-to-Edge & Adaptive Compose UI**: Safe-drawing window insets, portrait/tablet responsive layouts, and custom Compose Canvas animations at 60 FPS.

---

## Project Structure

- `app/src/main/java/com/example/MainActivity.kt` — Edge-to-edge `NavHost` connecting the Arcade Hub and all 6 games
- `app/src/main/java/com/example/hub/` — `ArcadeHubScreen`, `ArcadeHubViewModel`, and route definitions
- `app/src/main/java/com/example/game/` & `app/src/main/java/com/example/ui/` — Classic Pac-Man engine, `MazeCanvas`, sound synthesizer, and cabinet overlays
- `app/src/main/java/com/example/games/chess/` — `ChessEngine` (legal rules + Alpha-Beta AI) and `ChessScreen` (2P Multiplayer & AI)
- `app/src/main/java/com/example/games/tictactoe/` — `TicTacToeScreen` (2P Multiplayer & Minimax AI) with animated marks
- `app/src/main/java/com/example/games/flappy/` — `FlappyScreen` and 60 FPS pipe physics
- `app/src/main/java/com/example/games/runner/` — `RunnerScreen` with jump/double-jump/slide mechanics
- `app/src/main/java/com/example/games/carrace/` — `CarRaceScreen` with 3-lane traffic dodging and boost coins
- `app/src/main/java/com/example/data/ArcadePreferencesRepository.kt` — DataStore scores, wins, settings, and snapshots
- `app/src/main/assets/gifs/` & `docs/` — Bundled animated GIF banners for all 6 games
- `app/src/main/assets/native_code/` — Simple C99 (`.c`) & C++17 (`.cpp`) game source files (`tictactoe.c`, `flappy_physics.c`, `runner_game.c`, `pacman_engine.cpp`, `chess_ai.cpp`, `car_race.cpp`, `arcade_native.h`), viewable in-app via the `</>` code viewer button

---

## Build & Test

```bash
# Build debug APK
./gradlew :app:assembleDebug

# Run JVM unit tests (Pac-Man maze/rules + ChessEngine rules & AI)
./gradlew :app:testDebugUnitTest
```
