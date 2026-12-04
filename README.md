<div align="center">

<h1>
  <img src="docs/images/bloodyrpg-icon.svg" alt="BloodyRPG shield and sword icon" width="118" align="absmiddle">
  BloodyRPG
</h1>

### A Java Swing mini RPG built for immediate play, village exploration, and turn-based combat.

Choose a class, explore Northgate Village, prepare at the market or forge, and descend through an endless dungeon from a single desktop window or browser link.

[Run locally](#run-locally) · [Browser build](#browser-build) · [Original project](https://github.com/LecyLecy/bloodyrpg)

</div>

## Overview

BloodyRPG is a Java 17 desktop game with a lightweight browser build. It is a portfolio project focused on object-oriented game design, a complete playable loop, and a custom Swing interface.

The game starts directly at class selection, without an account or registration flow. From Northgate Village, the player moves with the keyboard to enter the market, forge, or dungeon. Combat rewards gold and experience, which can then be spent on healing or character upgrades during the current play session.

## Application Preview

<p align="center">
  <img src="docs/images/northgate-village.png" alt="BloodyRPG Northgate Village map showing the player HUD, interactive landmarks, and movement guide" width="92%">
</p>

<p align="center">
  <img src="docs/images/dungeon-combat.png" alt="BloodyRPG dungeon combat screen with player and enemy status panels and combat actions" width="92%">
</p>

## Product Experience

- Start instantly by choosing Warrior, Archer, or Mage.
- Move through Northgate Village with `W`, `A`, `S`, `D`, or the arrow keys.
- Visit the market to restore health for gold.
- Spend gold at the forge for attack, defense, or maximum-health upgrades.
- Fight turn-based dungeon encounters with a standard attack and one class-specific skill per floor.
- Earn gold and experience after each victory. Every fifth floor creates a boss encounter.
- Carry your health between floors and back to the village. Retreat during your turn to heal at the market. Defeat ends the dungeon run and restores health in the village.
- Use Tab to move between controls and Space to activate the focused button.

## How It Works

```mermaid
flowchart LR
    A[Choose a class] --> B[Northgate Village]
    B --> C[Market]
    B --> D[Forge]
    B --> E[Dungeon]
    E --> F[Turn-based battle]
    F --> G[Gold and experience]
    G --> B
```

## Technical Architecture

The project uses Java Swing for its interface and keeps game rules separate from screen rendering.

- `AppFrame` is the application shell. It switches screens with `CardLayout`, tracks current-session gold and experience, and provides shared application events for UI updates.
- `CreateCharacterPanel` creates one of the three player subclasses and opens the map without a login step.
- `MapPanel` combines Swing key bindings, a short-interval game timer, and `MapController` collision checks to move the hero and detect landmark entrances.
- `DungeonPanel` renders the battle screen, while `DungeonController` owns turn state, floor progression, rewards, and action availability. This separation keeps combat rules out of painting code.
- `BattleContext` stores temporary skill effects for the current floor. Skills share a base type, while each class supplies its own effect.
- Art assets are bundled in `resources/` and copied into the generated JAR at build time. The browser build runs the same Java application through CheerpJ and is published by the GitHub Pages workflow.

## Technology

| Area | Tools |
| --- | --- |
| Language and runtime | Java 17 |
| Interface | Java Swing and AWT |
| Game logic | Object-oriented Java, Swing timers, controller classes |
| Assets | Bundled PNG and SVG resources |
| Browser delivery | CheerpJ |
| Deployment | GitHub Pages and GitHub Actions |
| Local build | PowerShell, `javac`, and `jar` |

## Repository Structure

```text
.
├── .github/workflows/       GitHub Pages build and deployment workflow
├── docs/images/             README screenshots and icon
├── resources/
│   ├── branding/            BloodyRPG SVG logo assets
│   └── images/              Maps, characters, monsters, and item art
├── scripts/build-web.ps1    Shared desktop and browser build
├── src/miniRPG/
│   ├── character/           Player hierarchy and stat progression
│   ├── dungeon/             Combat state and floor progression
│   ├── map/                 Movement and entrance detection
│   ├── monster/             Monster hierarchy and encounter factory
│   ├── skill/               Polymorphic class skills
│   └── ui/                  Swing screens, visual theme, and asset loader
├── tests/                   Gameplay regression checks
├── web/index.html           CheerpJ browser entry point
└── Play BloodyRPG.bat       Windows build-and-launch shortcut
```

## Run Locally

### Requirements

- Java Development Kit 17 or later. Set `JAVA_HOME` or put the JDK's `bin` directory on `PATH`.
- Windows PowerShell or PowerShell 7 for the build script.

### Windows shortcut

Double-click [`Play BloodyRPG.bat`](./Play%20BloodyRPG.bat). It builds the current source and launches the game in a native Java window.

Close any already-open BloodyRPG window before launching again, because Windows locks the running JAR file.

### Command line

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\build-web.ps1
java -jar .\dist\MiniRPG.jar
```

The build creates `dist/MiniRPG.jar` for desktop play and `dist/index.html` for the CheerpJ browser wrapper.

## Browser Build

Serve the built `dist` folder over HTTP with a server that supports byte ranges. For example, if you have Node.js installed, run `npx http-server dist -p 8080` and open `http://localhost:8080`. The first launch downloads the Java runtime from CheerpJ. [CheerpJ setup guide](https://cheerpj.com/docs/getting-started/Java-app)

The GitHub Actions workflow builds and tests on pushes and pull requests. Its manual run can also publish to GitHub Pages on a repository configured to use Actions as its Pages source.

## Testing and Validation

Build the Java 17 JAR and run the gameplay checks against the packaged classes.

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\build-web.ps1 -Test
```

The checks cover map movement, turn ordering, skill effects, reward accounting, health carryover, defeat, and boss progression.

## Limitations

- Progress is stored only for the current session and resets when the game is closed or the browser page is refreshed.
- The desktop interface uses a fixed 960 by 640 game window.
- The browser version relies on CheerpJ, so native desktop play is the smoother option for keyboard-focused gameplay.

## Future Improvements

- Add local save files for player progress and settings.
- Add configurable controls.
- Expand enemy variety, floor events, equipment, and dungeon objectives.
- Add sound settings and optional visual effects that can be adjusted for performance.

## Credits and License

This edition is based on [LecyLecy’s BloodyRPG](https://github.com/LecyLecy/bloodyrpg/tree/4296ace) and uses its bundled art. The upstream repository provides no license file or documented third-party asset credits. Confirm redistribution rights before making this copy public.
