# Install

Tags: (ran) (read) (inferred) (unknown). The owner has launched two test builds; our own automated checks never open a client.

## What you need

| Thing | Value | Evidence |
|---|---|---|
| Minecraft | Java Edition 1.20.1 (`[1.20.1, 1.20.2)`) | (read) `gradle.properties`, `mods.toml` |
| Loader | Forge 1.20.1, any 47.x (`[47,)`); built and tested on 47.4.29 | (read) `gradle.properties`; (ran) GameTests run on 47.4.29 |
| Java to play | 17 | (read) `CLAUDE.md` |
| Mod jar | `btcf-0.0.1.jar` (version string is `0.0.1`) | (read) `gradle.properties` |
| JEI (optional) | JEI 15.75.0.244 for 1.20.1 Forge plus `mezz_config`; adds one category per BTW machine | (read) `docs/DECISIONS.md` Decision 4, `docs/recipes.md`; (unknown) JEI never opened in a client |

The mod declares only Forge and Minecraft as dependencies (read: `mods.toml`). It does not need JEI.

## Option 1: the Windows playtest zip (easiest)

The one-click zip (built with `tools/modpack/build_modpack_zip.sh` when the owner asks for one; not a public release) installs Forge, the mod, OAT, JEI, Jade, Tinkers' Construct, Create, Mekanism and Ice and Fire CE (with their libraries) into its own game folder (the other mods are downloaded from Modrinth) and adds a launcher profile "Better Than Catfish (playtest)". Steps, from the zip's own README (`tools/modpack/README.txt.in`):

1. Install the official Minecraft Launcher and own Minecraft Java Edition. Close the launcher.
2. Extract the zip to a normal folder, run `Install-BetterThanCatfish.bat`.
3. Open the launcher, log in, pick the profile "Better Than Catfish (playtest)", press Play. You accept the Minecraft EULA yourself in the launcher; the pack never does.

Game folder is `%APPDATA%\btcf-playtest`, so your normal profiles and worlds are untouched. (read) Tested under PowerShell 7 on Linux only; **not** tested on Windows PowerShell 5.1 or with a real client launch. (read) Source: `docs/STATE.md` section "One-click playtest pack" and `tools/modpack/`. You can build the zip yourself with `tools/modpack/build_modpack_zip.sh`.

## Option 2: build the jar yourself

Needs JDK 17, plus a JDK 8 and a JDK 25 for ForgeGradle 7 (`tools/setup-cloud-env.sh` installs them on Ubuntu). (read: `README.md`, `CLAUDE.md`)

```
git clone https://github.com/NewOrangeCatfish/NewMCmodpack1226.git
cd NewMCmodpack1226
git checkout dev
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 PATH=/usr/lib/jvm/java-17-openjdk-amd64/bin:$PATH ./gradlew build --no-daemon
ls build/libs
```

The build takes about 6 minutes on 2 cores (read: `CLAUDE.md`). Two jars appear in `build/libs`; which one a launcher loads is untested, try `btcf-0.0.1.jar` first (read: `docs/REVIEW.md`). Then:

1. Install Forge 1.20.1-47.4.29 with the official installer from files.minecraftforge.net.
2. Put the btcf jar in the `mods` folder of that profile.
3. Optional: add JEI and `mezz_config` jars to `mods`.
4. Start the game. Items and blocks are in the creative tabs "BTCF Building Blocks, Combat, Decoration, Food, Materials, Mechanical Power, Miscellaneous, Tools, Transport" (read: lang file). Everything also works with `/give @s btcf:<id>`.

## Dedicated server

`tools/build_server_pack.sh` builds `build/server-pack/btcf-server-0.0.1.zip` with the mod jar, `install-forge` and start scripts for Linux/macOS and Windows, and `user_jvm_args.txt` (`-Xms2G -Xmx4G`). It never writes `eula.txt`: you accept the Minecraft EULA yourself. Forge is downloaded by the install script on your machine. (read: the script header) A real server boot past the EULA has not been done by us. (unknown)

Server config files are created on first start, see [03-config-and-commands.md](03-config-and-commands.md).

## Other mods

The goal of the whole project is that ordinary 1.20.1 mods run next to btcf. There is no shim. The only mod interaction tested is JEI loading as a compile-time plugin (read: Decision 4); no other mod combination has been tested. (unknown)

## Saves

BTW CE worlds (1.6.4 format) cannot be opened. Start a new world. (inferred: new mod, 1.20.1 format, legacy "Old ..." blocks marked `skip`)
