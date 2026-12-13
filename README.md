<div align="center">

<img src="common/src/main/resources/assets/oneauras-cps-counter/icon.png" width="128" alt="oneaura's cps counter icon">

# oneaura's cps counter

Highly customizable CPS counter for the modern versions, now fully rewritten.

</div>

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
