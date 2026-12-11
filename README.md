# Carpet Aquarium Addition (AQ_CM)

A Carpet Mod fork for **Minecraft 1.12.2 servers**, based on Void's [Carpet Vastech Addition](https://github.com/Void-Skeleton/Carpet-Vastech-Addition) (VasCM), which is based on [gnembon's Carpet Mod](https://github.com/gnembon/carpetmod112).

On top of Carpet and VasCM it adds technical commands, rules and loggers, for example `/stx`, `/center`, `/etrack`, `/spawnlog`, `/gateway`, `/location`, shadow items, a clearer `/counter` and more. The rules added by AQ_CM are off by default.

**Documentation:** see the [wiki](https://github.com/judamar/Carpet-Aquarium-Addition/wiki), starting with the [rule list](https://github.com/judamar/Carpet-Aquarium-Addition/wiki/Carpet-Rules).

## Install

1. Download the jar from the latest [release](https://github.com/judamar/Carpet-Aquarium-Addition/releases).
2. Use it as your server jar and run it with **Java 8**: `java -jar AQ-Carpetmod.<version>.jar nogui`.
3. Change rules in game with `/carpet`, for example `/carpet commandCenter true`. Add `/carpet setDefault <rule> <value>` to keep a value after a restart.

`/updateCarpet` downloads the latest release into the `update/` folder (ops only, unless the `updateCarpetAll` rule is on).

Some features draw in the world, such as `/center`, `/etrack` and the `liquidPocket` logger. For those use the AQ_CM build of [Carpet Client](https://github.com/judamar/CarpetClient).

## Building

You need **Java 8** (Gradle 4.7 and ForgeGradle 2.3 do not run on newer JDKs).

The repository has no Minecraft source. It keeps patches against the decompiled vanilla server (`patches/`, SRG names) and Carpet's own classes (`carpetmodSrc/`). Gradle builds the working copy in `src/`.

- `gradlew setupCarpetmod`: build `src/` from vanilla, the patches and `carpetmodSrc/`. Run it after cloning or pulling. It **overwrites** your changes in `src/`.
- Edit the code in `src/`.
- `gradlew genPatches`: write your changes back to `patches/` and `carpetmodSrc/`. Commit those, not `src/`.
- `gradlew createRelease`: build `build/distributions/Carpetmod_dev.zip` with the modified classes, obfuscated.
- `gradlew eclipse` or `gradlew idea`: set up an IDE project.

To get a server jar:

- **Linux:** `./mktest.sh` puts the release into the vanilla jar and leaves `build/AqCM_latest.jar`. `-t` also starts it in `test/`, `-e` accepts the EULA. Needs `zip` and `unzip`.
- **Windows:** `mktest.cmd` does the same and moves the jar to `..\releases\AqCM_latest.jar`. Needs `7za` in your path.

## Credits

- gnembon, Xcom, Earthcomputer and the Carpet team, for Carpet Mod 1.12.
- Void and the Vastech team (Glaeos and others) for Carpet Vastech Addition, which this fork is based on.
- Kahzerx for `/gateway` and `/location` (from CarpetLastHope), angarn for the `springPlacer` logger idea, xiej2520 for the crafting table tile entity fix.
- Everyone in the [contributors list](https://github.com/judamar/Carpet-Aquarium-Addition/graphs/contributors).

Licensed under the [LGPL-3.0](LICENSE).
