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

### Dev harness: `tools/oslark_dev.py`

One-command playtesting and state capture, for use instead of manual launching when
verifying game changes. It starts a mock backend (the real Grails server is optional and
often unbuildable), launches the game, waits until the in-game debug console answers, and
drives the game headlessly. Run all commands from `OslarkGame/`:

```
python tools/oslark_dev.py start          # mock backend + game, waits until ready (~1-3 min cold)
python tools/oslark_dev.py play Elara     # pick a character and enter the world (default: SirLoin)
python tools/oslark_dev.py status         # player/monster info + fresh screenshot -> game_state.png
python tools/oslark_dev.py send "move right 2"   # any debug-console command; prints the reply
python tools/oslark_dev.py shot [path]    # screenshot only
python tools/oslark_dev.py test           # ./gradlew core:test
python tools/oslark_dev.py stop           # kill the game and the mock backend
```

Debug-console commands (written via `send`, results in the reply): `info`,
`move up|down|left|right [seconds]`, `stop`, `attack`, `select <name>`, `enter`, `screenshot`.
Mock characters: SirLoin (Knight), Elara (Elf), Morwun (Wizard). Character names must not
contain spaces (the client does not URL-encode them).

Recommended loop for game changes: `start` → `play` → drive with `send`/`status` → check
`game_state.png` and the `info` output → `test` → commit.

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