<img src="src/main/resources/assets/haggle-book/icon.png" width="96" align="right" alt="">

# Haggle Book

Writes down every villager trade you see, so you can look up who sells Mending and for how much.

![Screenshot](docs/screenshot.png)

## What it does

- Open a villager once and all its trades are written down, with prices, level and where it stands.
- Search by what you get, by enchantment, or by what you pay: `mending`, `sharpness`, `stick`.
- The cheapest offer is listed first.
- Click an offer: an arrow leads you to that villager, and it sparkles when you are close.
- Prices are refreshed every time you trade, and the position follows villagers that wander off while you are near.

## Keys

| Key | What it does |
|---|---|
| U | Open the haggle book |

Every key can be changed in Options > Controls.

## Good to know

- Client side only, works on any server. It only knows villagers and wandering traders you opened yourself.
- Prices change with demand, curing and Hero of the Village. The book shows what you were last asked to pay.
- Click the cross to forget a trader that is gone.
- English and Turkish.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) for Minecraft 1.21.11.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) and the jar from [Releases](https://github.com/wKerem-tech/haggle-book/releases) in your `mods` folder.

## Build

`./gradlew build` needs Java 25 for Gradle and Java 21 for the mod, and puts the jar in `build/libs`. `./gradlew runClientGameTest` starts the real game and plays through the mod; the same test runs on every push.

## License

[MIT](LICENSE). The code was written with [Claude Code](https://claude.com/claude-code).
