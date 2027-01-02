<div align="center">

<img src="branding/banner.gif" alt="Lost Expedition" width="100%">

[![Build](https://img.shields.io/github/actions/workflow/status/ISenseHostility/Lost-Expedition/build.yml?style=for-the-badge&logo=githubactions&logoColor=white&label=Build&labelColor=131a33)](https://github.com/ISenseHostility/Lost-Expedition/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-ffb53e?style=for-the-badge&labelColor=131a33)](LICENSE)

<a href="https://www.curseforge.com/minecraft/mc-mods/lost-expedition"><img src="branding/badges/curseforge.png" alt="Download on CurseForge" height="40"></a>
<br>
<a href="https://fabricmc.net/use/"><img src="branding/badges/fabric.png" alt="Runs on Fabric" height="40"></a>
<a href="https://files.minecraftforge.net/"><img src="branding/badges/forge.png" alt="Runs on Forge" height="40"></a>
<a href="https://neoforged.net/"><img src="branding/badges/neoforge.png" alt="Runs on NeoForge" height="40"></a>
<a href="#supported-versions"><img src="branding/badges/minecraft-lts.png" alt="Minecraft LTS versions: 1.20.1, 1.21.1 and 26.x" height="40"></a>

[Features](#features) · [Your first trip](#your-first-trip) · [The expeditions](#the-expeditions) · [Installation](#installation) · [Data packs](#data-packs) · [Compatibility](#compatibility) · [FAQ](#faq) · [Building](#building-from-source) · [Support](#support)

</div>

<a name="about"></a>
<img src="branding/headers/about.gif" alt="About" width="100%">

Every abandoned camp belonged to someone who was on their way somewhere dangerous, and didn't come back. **Lost Expedition** gives archaeology a purpose: brush the dirt at their camp, piece together where they were headed, and take the gear they left behind to **finish the trip yourself**.

Vanilla brushing ends with a pottery sherd in a chest. Here it starts an adventure, with a map, a destination, and a tool that makes that one place easier.

<a name="features"></a>
<img src="branding/headers/features.gif" alt="Features" width="100%">

- **🖌️ Camps worth digging up:** every abandoned camp has six patches of suspicious dirt. Together they always hold three torn pages, two handfuls of supplies and one relic.
- **📖 A journal that fills itself:** read a page and it's added to your Field Journal. You get the journal with your first page, and there are 15 stories to piece together.
- **🗺️ A real destination:** the third page reveals where they were going, and gives you a map with a red X on it.
- **🎒 Relics that help you there:** walk past a warden in felt boots, reopen a looted vault, stroll through a mansion in disguise, or stand on a trap that doesn't notice. Each one is made for the place its owner never reached.
- **♻️ A reason to keep brushing:** relics have three charges. Relic Scraps win them back, and those come out of the old brushing sites too: desert wells and pyramids, ocean ruins and trail ruins.
- **🏕️ Camps on every version:** 26.3 and newer use Minecraft's own abandoned camps. Older versions get camps made for this mod, with five layouts in four kinds of wood.
- **🏆 Four advancements** that show the way, from the first page to the last expedition.
- **📦 Made for data packs:** an expedition is one small JSON file, so packs can add their own.
- **🌐 Multi-loader:** Fabric, Forge and NeoForge, on every [LTS version](#supported-versions). No config and no library mods (Fabric needs Fabric API).

<a name="your-first-trip"></a>
<img src="branding/headers/first-trip.gif" alt="Your first trip" width="100%">

<img src="branding/trip.gif" alt="Find a camp, brush the dirt, read the pages, follow the map, and finish the trip with the relic you found" width="100%">

1. **Find a camp.** Look for a tent in forests, plains, taigas, savannas and jungles. With cheats on, `/locate structure #lost_expedition:camps` finds the nearest one.
2. **Brush the dirt.** Use a brush on the darker, cracked patches. The mod's own camps have one waiting in the barrel. Don't break a patch: that wastes one of the six. The pages and the relic move to the patches that are left, but once there are too few of those, something is lost.
3. **Read the pages.** Use a Torn Page to add it to your journal. The three pages of a camp tell one story.
4. **Follow the map.** The third page tells you where they were headed. The journal keeps the coordinates in case you lose the map.
5. **Finish the trip.** Bring their relic. It's the thing they would have needed.

<a name="the-expeditions"></a>
<img src="branding/headers/expeditions.gif" alt="The expeditions" width="100%">

<img src="branding/expeditions.gif" alt="Miners left Felt Wraps for the Ancient City, Locksmiths a Filed Key for the Trial Chambers, Deserters a Forged Signet for the Woodland Mansion, Divers a Pearl Charm for the Ocean Monument, and Scholars Reed Sandals for the Desert Pyramid" width="100%">

| Relic | Left by | Headed for | What it does |
| --- | --- | --- | --- |
| <img src="branding/items/felt_wraps.png" alt="" width="32" height="32"> **Felt Wraps** | The Miners | Ancient City | Sculk can't hear you for 30 seconds. Sensors and wardens don't notice you moving, building or eating, and you can walk right over a shrieker. |
| <img src="branding/items/filed_key.png" alt="" width="32" height="32"> **Filed Key** | The Locksmiths | Trial Chambers | Use it on a vault you have already opened, and it forgets you. Bring another Trial Key to open it again. |
| <img src="branding/items/forged_signet.png" alt="" width="32" height="32"> **Forged Signet** | The Deserters | Woodland Mansion | Illagers, ravagers, witches and vexes ignore you for a minute, or until you hurt one of them. |
| <img src="branding/items/pearl_charm.png" alt="" width="32" height="32"> **Pearl Charm** | The Divers | Ocean Monument | Mining Fatigue can't touch you for 5 minutes, and goes away if you already have it. |
| <img src="branding/items/reed_sandals.png" alt="" width="32" height="32"> **Reed Sandals** | The Scholars | Desert Pyramid | Pressure plates and tripwires can't feel you for 30 seconds. That's enough to loot the room with the TNT, if you get off the plate in time. |

The Locksmiths aren't in the 1.20.1 version, because that version has no trial chambers.

### Charges and scraps

A relic has three charges, and doesn't break when they run out. <img src="branding/items/relic_scrap.png" alt="" width="20" height="20"> **Relic Scraps** recharge it: click them onto the relic in your inventory, one charge each. An empty relic also takes a scrap from your inventory by itself when you use it.

- Common finds at any vanilla brushing site (sticks, wheat, dyes and the like) are a scrap instead 40% of the time. Sherds, armor trims and other good finds stay as they are.
- If you already carry the relic of a camp, you dig up three scraps instead of a second one.

### Recipe

| Item | Recipe |
| --- | --- |
| <img src="branding/items/field_journal.png" alt="" width="32" height="32"> **Field Journal** | Book + String, in any grid. What you've read belongs to you, not to the book, so a new one has everything in it. |

<a name="installation"></a>
<img src="branding/headers/installation.gif" alt="Installation" width="100%">

Download the mod from [CurseForge](https://www.curseforge.com/minecraft/mc-mods/lost-expedition) and put it in your `mods` folder. On Fabric you also need [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api). For multiplayer, install it on the server and on every client.

<a name="supported-versions"></a>

### Supported versions

All of these are **LTS versions**: each one gets every update of the mod, and has the same version number.

| Minecraft | Support | Fabric | Forge | NeoForge | Camps |
| --- | :-: | :-: | :-: | :-: | --- |
| **1.20.1** | **LTS** | ✅ | ✅ | ✅ use the Forge jar | Made for this mod |
| **1.21.1** | **LTS** | ✅ | ✅ | ✅ | Made for this mod |
| **26.1**, 26.1.1, 26.1.2 | **LTS** (26.x) | ✅ | ✅ | ✅ | Made for this mod |
| **26.2** | **LTS** (26.x) | ✅ | ✅ | ✅ | Made for this mod |
| **26.3** | **LTS** (26.x) | ✅ | ✅ | ✅ | Minecraft's own |
| **26.4**, 26.4.1 | **LTS** (26.x) | ✅ | ✅ | ✅ | Minecraft's own |

<a name="data-packs"></a>
<img src="branding/headers/data-packs.gif" alt="Data packs" width="100%">

An expedition is a JSON file in `data/<namespace>/lost_expedition/expedition/`. This one sends people to a pillager outpost:

```json
{
  "destination": "mypack:outposts",
  "relic": "minecraft:spyglass",
  "stories": 1,
  "weight": 1
}
```

| Field | What it is |
| --- | --- |
| `destination` | A **structure tag** with the places they could have been headed for, here `data/mypack/tags/worldgen/structure/outposts.json` |
| `relic` | The item buried at their camps. It can be any item. |
| `stories` | How many different stories there are, `1` if left out |
| `weight` | How common the expedition is compared to the others, `1` if left out. The built-in ones have `1`. |

The texts come from a resource pack. For `data/mypack/lost_expedition/expedition/scouts.json` with one story:

```json
{
  "expedition.mypack.scouts": "The Scouts",
  "expedition.mypack.scouts.destination": "Pillager Outpost",
  "expedition.mypack.scouts.story.1.1": "The first page.",
  "expedition.mypack.scouts.story.1.2": "The second page.",
  "expedition.mypack.scouts.story.1.3": "The third page."
}
```

These tags and tables can be changed as well:

| File | What it's for |
| --- | --- |
| Structure tag `lost_expedition:camps` | Structures that get suspicious dirt. It replaces dirt paths in the first piece of the structure. |
| Block tag `lost_expedition:camp_ground` | What it replaces as well, if there are fewer than six dirt paths: dirt, sand, gravel and the like |
| Structure tags `lost_expedition:destination/…` | Where the built-in expeditions were headed: `miners`, `locksmiths`, `deserters`, `divers`, `scholars` |
| Item tag `lost_expedition:common_finds` | Finds that can be a Relic Scrap instead, at every brushing site |
| Entity type tag `lost_expedition:fooled_by_signet` | Mobs that the Forged Signet works on |
| Loot table `lost_expedition:archaeology/camp_supplies` | The supplies buried at camps |
| Biome tags `lost_expedition:has_structure/camp_…` (up to 26.2) | Where the mod's own camps generate: `oak`, `spruce`, `acacia`, `jungle` |

<a name="compatibility"></a>
<img src="branding/headers/compatibility.gif" alt="Compatibility" width="100%">

- **Existing worlds:** camps get their suspicious dirt when they generate, so look in chunks you haven't visited yet. Everything else works right away.
- **Moving to a newer Minecraft:** journals, camps, Torn Pages and charges move along with your world, from 1.20.1 all the way to 26.x. Make a backup first, like for any update.
- **Biome mods:** up to 26.2, the mod's own camps also generate in the biomes of Terralith, Biomes O' Plenty, Regions Unexplored and Oh The Biomes We've Gone. Add the biomes of other mods to the biome tags above. From 26.3 on, the camps are Minecraft's own. Terralith for 26.4 adds more of them, and those take part as well.
- **YUNG's Better Desert Temples and Better Ocean Monuments:** the Scholars and the Divers are headed for these instead. For another mod that replaces a destination with a structure of its own, add that to the `destination/…` tag.
- **Sodium and Lithium:** tested together with this mod on 1.20.1, 1.21.1 and 26.4.1.
- **Other mods' structures:** add a structure to the `camps` tag and it takes part, if its first piece has dirt paths or other open ground.
- **Other mods' brushing sites:** they can hold Relic Scraps too, as long as they use suspicious sand, suspicious gravel or blocks built on them.
- **Multiplayer:** a camp's finds are shared, but every player has their own journal. A page belongs to whoever reads it.

Found a mod that doesn't get along? Please [open an issue](https://github.com/ISenseHostility/Lost-Expedition/issues).

<a name="faq"></a>
<img src="branding/headers/faq.gif" alt="FAQ" width="100%">

**There's no suspicious dirt at my camp.**<br>
That camp generated before you installed the mod. Newly generated ones have it.

**I read three pages, but got no map.**<br>
There's no such place within thousands of blocks of that camp. The journal says "the trail has gone cold". You can still use the relic anywhere.

**I lost a page before reading it.**<br>
Then that story stays incomplete. The other pages can still be read, and the next camp has a new story.

**Does the Filed Key replace a Trial Key?**<br>
No. It makes the vault forget you, and then it wants a Trial Key again, like the first time. Ominous vaults want an Ominous Trial Key.

**Do the Felt Wraps stop a warden that's already angry?**<br>
It won't hear you any more, but it can still smell you and remembers who it was after. Put them on before you go in.

**Is there a config?**<br>
No. Everything that decides what you find is in [data packs](#data-packs).

<a name="building-from-source"></a>
<img src="branding/headers/building.gif" alt="Building from source" width="100%">

Each Minecraft line is a Gradle build of its own:

```bash
git clone https://github.com/ISenseHostility/Lost-Expedition.git
cd Lost-Expedition/26.x
./gradlew build
```

| Folder | Minecraft | Run Gradle on | Jars |
| --- | --- | --- | --- |
| [`1.20.1/`](1.20.1) | 1.20.1 | Java 21, with a Java 17 JDK installed as well | `<loader>/build/libs` |
| [`1.21.1/`](1.21.1) | 1.21.1 | Java 21 | `<loader>/build/libs` |
| [`26.x/`](26.x) | 26.1 to 26.4.1 | Java 25 | `<loader>/versions/<version>/build/libs` |

`26.x` uses [Stonecutter](https://stonecutter.kikugie.dev/) to build four versions from the same code, so tasks there name the version: `./gradlew :fabric:26.4:build`, `:neoforge:26.2:runClient`. In the other folders it's just `:fabric:runClient`.

**Tests:** `:fabric:runGametest` runs the game tests. `:fabric:runWorldCheck` generates a normal world, digs up six camps in it and follows them to their destinations. (It needs `eula=true` in the run folder's `eula.txt` the first time.)

[`test/servertest.py`](test/servertest.py) tests the finished jars: on real servers for every version, with a real game that plays a whole trip, with worlds that move to a newer version, and next to other mods. Build the jars first, then see `python3 test/servertest.py --help`.

**Assets and data:** textures, camps, stories and data files are generated for every version by [`tools/generate.py`](tools/generate.py). Edit the files in `tools/`, not the ones in `src/main/resources`, then run `python3 tools/generate.py`.

| Path | What's in it |
| --- | --- |
| `<version>/common` | All game logic, assets and data, written against vanilla |
| `<version>/fabric`, `forge`, `neoforge` | The entrypoint and metadata for each loader |
| `<version>/buildSrc` | Shared Gradle conventions, including publishing |
| [`tools/`](tools) | Generates textures, camps, stories and data |
| [`test/`](test) | Tests the finished jars on real servers and in the real game |
| [`branding/`](branding) | Logo, banners, diagrams, headers and badges, rendered from code |
| [`curseforge.html`](curseforge.html) | The CurseForge description, to paste into its editor in source mode |

### Publishing

The [**Publish to CurseForge**](.github/workflows/publish.yml) workflow builds the mod, runs its game tests and uploads the jars. It only runs when you start it, from the repository's **Actions** tab.

1. Create the project on CurseForge. Its id is on the project page, under *About Project*.
2. Create an API token on [CurseForge's token page](https://authors.curseforge.com/#/settings/api-tokens).
3. In the repository's **Settings → Secrets and variables → Actions**, add the token as a **secret** named `CURSEFORGE_TOKEN`, and the project id as a **variable** named `CURSEFORGE_PROJECT_ID`.
4. Start the workflow. Choose one Minecraft version or all of them, and one mod loader or all of them. Turn on *dry run* to build everything without uploading. The last step of every job lists the files it uploaded, with their CurseForge file IDs.

The version number is `mod_version` in each `gradle.properties`, and the release notes are that version's section of [`CHANGELOG.md`](CHANGELOG.md). [`releases.json`](releases.json) keeps track of what was uploaded.

<a name="support"></a>
<img src="branding/headers/support.gif" alt="Support" width="100%">

Bugs, crashes and ideas go to the [issue tracker](https://github.com/ISenseHostility/Lost-Expedition/issues). Please include your Minecraft version, mod loader and a log if something crashed.

Lost Expedition is © 2026 ISenseHostility and released under the [MIT License](LICENSE).

<img src="branding/footer.gif" alt="Happy digging" width="100%">
