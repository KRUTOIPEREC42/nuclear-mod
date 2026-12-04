NUCLEAR MOD for Minecraft Forge 1.20.1 (Java 17)

BUILD
1. Install JDK 17.
2. This folder has no Gradle wrapper (binary files can't be included).
   Easiest way: download the official Forge 1.20.1 MDK (files.minecraftforge.net),
   copy gradlew, gradlew.bat and the "gradle" folder from it into this folder.
   (or run:  gradle wrapper --gradle-version 8.1.1  if Gradle is installed)
3. Run:  ./gradlew build        (Windows: gradlew.bat build)
   The mod appears in build/libs/nuclearmod-1.0.0.jar -> put it into the mods folder.
   To test directly:  ./gradlew runClient

IN GAME
- Craft: Nuclear Bomb (4 iron blocks, 4 TNT, 1 nether star), Geiger Counter, Anti-Rad Pills.
- Ignite with flint and steel / fire charge, or with a redstone signal. 6 seconds fuse.
- Test command (op): /nuke  -> detonates at your position.
- Config: config/nuclearmod-common.toml (radius, speed, fallout, fuse).
