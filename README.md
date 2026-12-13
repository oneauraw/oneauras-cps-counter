<div align="center">

<img src="common/src/main/resources/assets/oneauras-cps-counter/icon.png" width="128" alt="oneaura's cps counter icon">

# oneaura's cps counter

A clean, highly customizable CPS counter for Fabric. Version 2 is a full rewrite.

[Download](https://github.com/oneauraw/oneauras-cps-counter/releases/latest) · [Report an issue](https://github.com/oneauraw/oneauras-cps-counter/issues) · [oneaura.lol](https://oneaura.lol/)

</div>

## Features

- **Draggable HUD.** Put the counter anywhere. It snaps to the screen's corners, edges and center while you drag it.
- **Four modes:** left clicks, right clicks, both side by side (`7 | 3 CPS`), or both added into one number.
- **Colors** for the text, the separator, the background and the border. Pick them with hue, saturation, brightness and opacity sliders, or from the 16 Minecraft colors. There's also an animated rainbow mode.
- **Your own text:** set a prefix, suffix and separator, or pick a ready-made style (`7 CPS`, `CPS: 7`, `[7]`, `7 c/s`).
- **Background box and border**, with adjustable padding. Scale the counter from 0.5x to 3x and turn the text shadow on or off.
- **Live preview** of every change in the settings screen.
- **One jar for every supported version**, with no config library needed.

## Usage

Open the settings with **Right Shift**, `/cpscounter` or from [Mod Menu](https://modrinth.com/mod/modmenu). To rebind the key, go to Controls → Key Binds → *oneaura's cps counter*.

On the **Position** tab, **Move HUD** hides the panel so you can drag the counter freely. Right-click the counter to reset it to the top-left corner, and press Esc when you're done.

Settings are saved to `config/oneauras-cps-counter.json`.

## Requirements

| | |
| :--- | :--- |
| Minecraft | 1.21 – 1.21.11, 26.1 – 26.4 |
| Loader | [Fabric Loader](https://fabricmc.net/use/) 0.15.11 or newer |
| Dependencies | [Fabric API](https://modrinth.com/mod/fabric-api) |
| Optional | [Mod Menu](https://modrinth.com/mod/modmenu) |

## Building

You need **JDK 25**: Gradle and the 26.x code use it. Minecraft 1.21.x code is still compiled for Java 21.

```sh
./gradlew build
```

The mod is written to `build/libs/oneauras-cps-counter-v<version>.jar`. The first build downloads every supported Minecraft version, so it takes a while.

### Running the game

Each module has its own `runClient`, which plays the same jar that gets shipped:

| Module | Minecraft | Run |
| :--- | :--- | :--- |
| `mc1210` | 1.21 – 1.21.5 | `./gradlew :mc1210:runClient` |
| `mc1216` | 1.21.6 – 1.21.8 | `./gradlew :mc1216:runClient` |
| `mc1219` | 1.21.9 – 1.21.11 | `./gradlew :mc1219:runClient` |
| `mc261` | 26.1 – 26.1.2 | `./gradlew :mc261:runClient` |
| `mc262` | 26.2 | `./gradlew :mc262:runClient` |
| `mc263` | 26.3 | `./gradlew :mc263:runClient` |
| `mc264` | 26.4 | `./gradlew :mc264:runClient` |

Each module starts the oldest version in its range. To run another version from the range, pass it with `-P<module>.mc`:

```sh
./gradlew :mc1210:runClient -Pmc1210.mc=1.21.4
```

### Checking every version

```sh
./scripts/verify-versions.sh
```

Each module ships compiled against the oldest version in its range. This script recompiles each one against every other version in its range and checks that the classes come out byte-identical. That proves nothing the jar uses is missing on any of them. The script needs `bash` and `unzip`.

## How it's built

Minecraft's code changes between versions, so the mod is split into:

- `common/`: everything that doesn't touch Minecraft directly. That's the settings screen, the HUD layout, click counting and the config. It talks to the game through a small drawing interface (`Gfx`).
- `mcXXXX/`: small adapters, one per range of Minecraft versions where the game's code stays the same. Each one registers the keybind, command and HUD, and draws `Gfx` calls with that version's renderer.
- `stubs/`: the two Mod Menu interfaces, so the project compiles without depending on Mod Menu.

`./gradlew build` merges `common` and every adapter into a single jar. When the game starts, the mod picks the adapter that matches the running Minecraft version.

## Releasing

Change `version` in `gradle.properties` and push to the default branch. GitHub Actions builds the jar and publishes release `v<version>` with the jar attached. The release description lists the commits since the previous release. Pushes that don't change the version are built and tested, but not released.

## License

[MIT](LICENSE)
