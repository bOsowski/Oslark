# Oslark

Oslark is a 2D roguelike dungeon-crawler game. The repository contains two independent Gradle projects:

- **`OslarkGame/`** — the game client, written in Kotlin with libGDX.
- **`OslarkServer/`** — the backend for accounts, profiles, highscores and dungeon seeds, written in Groovy with Grails.

## OslarkGame (client)

- Kotlin 2.5.0, libGDX 1.14.2 (LWJGL3 backend), Java 21 toolchain, Gradle 9.9.3 (wrapper).
- Multi-module project: `core` (all game code), `desktop` (LWJGL3 launcher). `android`, `ios`, `html` directories exist but are not included in `settings.gradle`.
- Main entry point: `core/src/com/bosowski/oslark/Oslark.kt`; game state lives in `World.kt`.
- Architecture:
  - `gameObjects/` — entities (player classes, monsters, utility objects), defined as prefabs assembled from `components/`.
  - `components/` — ECS-style components (animation, collider, creature, steering, texture, etc.).
  - `generation/` — procedural dungeon/maze generation (seeded; seeds are shared with the server).
  - `screens/` — libGDX screens (login, character selection, game).
  - `managers/NetworkManager.kt` — plain `HttpURLConnection` client that talks to the server at `http://localhost:8080`.
  - `playerDomains/Settings.kt` — global settings and monster spawn tables.
- Tests live in `core/src/test/` (JUnit 4 + Mockito + headless libGDX backend).

### Building and running the game

From `OslarkGame/`:

```
./gradlew desktop:run   # run the desktop version
./gradlew core:test     # run tests
```

## OslarkServer (backend)

- Grails 3.2.0 / Groovy, Gradle wrapper 3.0, H2 database at dev time (MySQL connector also on the classpath), Spring Security for auth.
- Standard Grails layout under `grails-app/`: `controllers/`, `domain/`, `services/`, `conf/`, `assets/`.
- Key controllers: login/account creation, profile, user/role admin, and game-facing endpoints (`GameCharacter`, `Highscore`, `Seed`).

### Running the server

From `OslarkServer/`:

```
./gradlew bootRun   # serves on http://localhost:8080
```

The game's `NetworkManager` expects the server on port 8080.

## Gotchas

- The server is legacy (Grails 3.2, 2016-era Gradle 3.0) and pins `http://central.maven.org/maven2`, which is no longer reachable; builds may need repository fixes or cached artifacts. Don't "modernize" it as a drive-by.
- `Settings.skipLogin` bypasses login and jumps straight to character selection; flip it back before committing if login flow changes need testing.
- Game sources sit directly under `core/src` (not the conventional `core/src/main/...` layout) — source sets are configured explicitly in `core/build.gradle`.