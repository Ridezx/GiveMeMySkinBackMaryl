# Code map: Overworld structures built in code

Where their code and files are, and how they fit together. Part of [CLAUDE.md](../../CLAUDE.md). (The Sandman compound is in [alcatraz.md](alcatraz.md), since it's the way into Alcatraz.)

## Shared

- `worldgen/compound/CodePiece.java`: the base of every structure piece built block by block. Short helpers (`begin`, `set`, `fill`, `air`, `door`, `container`, `spawn`, `turned`, `noise`, and block-state helpers). **Directions in a piece's own frame:** NORTH is towards its front (z = 0), EAST towards +x. Vanilla pieces count it the other way, so `put` flips every state front to back before vanilla turns it. Get this wrong and beds come out split, and break when the chunk is finished. `put` also clears the terrain's leftover "check this block later" marks under our blocks (a bed or wall banner checked then would break), and marks panes, bars, fences and walls so they join up. Entities are placed with `spawn` (facing given in the piece's frame; only from the chunk holding that spot).
- `worldgen/PoiTidy.java`: keeps the mod's places clear of animals and of the litter left by the trees and grass cleared to build them (sticks, seeds, saplings, apples nobody dropped): swept near players every 5 seconds inside any of this mod's structures (wherever they are), and once when each one-off place is built; no animal spawns in them by itself. Named, leashed and tamed animals are left alone.
- `/overworld` (operators, `dimension/OverworldCommand.java`): back to the Overworld, to your bed there or the world's spawn.
- `worldgen/compound/ModStructures.java` registers every structure type and piece type. The data for each structure is in `data/horrormod/worldgen/structure/<name>.json`, `structure_set/<name>.json` and `tags/worldgen/biome/has_structure/<name>.json`.
- **Only one in a world:**
  - The village and King's brother's cave have no structure sets either; the world's own placement once put the village in the sea. `worldgen/OneOffPlaces.java` handles them instead, and also places one guaranteed Mecca Black Box and one guaranteed Sandman compound near spawn (those two still generate naturally further out as well):
    - It picks a dry, level enough spot for each within about 1000 blocks of the world's spawn (`PLACES`), from the terrain's shape, in a direction chosen by the seed, at least `APART` blocks from the others and from the house. The village goes 350–700 out and needs most of its plots dry; the cave 600–940; the Mecca and the compound 250–940. The Mecca would rather be in a desert and the compound in a village biome, if there's one in reach.
    - If the structure's own checks turn the spot down, the chunks round it are tried.
    - It builds each, the way `/place structure` does, the first time a player comes within `BUILD_WITHIN` (240) blocks, then joins up panes and fences.
    - It saves each one's start with its chunk, so the game knows the structure is there (but `/locate` can't find it).
    - Its spots and what's been built are saved data (`horrormod_one_off_places`).
    - `/oneoff where` shows where each is; `/oneoff build <custom_village|kings_brother_cave|mecca|sandman_compound>` builds one now (operators).
  - `VillageRoadPiece` finds the ground under trees when it's built in a world already made.
  - The house is not a generated structure; it has no structure set, which is how it once ended up in the ocean. Instead `UnnamedHouse.ensure` builds it the first time anyone joins, on the dry, fairly level ground nearest the world's spawn (`findSpot` reads the terrain's shape, rings outward). A spot with lava within `LAVA_CLEAR` (20) blocks of the plot is turned down (`lavaNear`) and the search runs again, up to 8 times. Its structure JSON stays, so `/place structure horrormod:unnamed_house` still works for testing.
- **Stair facing:** a stair's FACING is the side its tall back is on, so as a chair it's the opposite of the way the sitter looks (`UnnamedHousePiece.chair`).

## The unnamed man's house

- `worldgen/house/UnnamedHousePiece.java`: the house, built block by block (the layout is in its class comment). `NORMAL` and `GRIEF` interiors behind the same shell. GRIEF hollows out everything above ground (`hollow`) and carves the five grief floors one under the other below the bedroom (`descent`, `LAYERS`); NORMAL fills that space back in solid. The piece reaches `BELOW` blocks under its y 0 (`getWorldY` is shifted by that). `buildAt(level)` builds it all in a loaded world, and `rebuild(level, version)` rebuilds the interior (removing armor stands and frames first). Both then join up panes and fences (`joinUp`); in a loaded world `CodePiece.put` sets blocks directly, with nothing marked for later. The stairs are `flight`: five steps, the last set into the floor above so it meets it flush, the floor opened over it, a rail at the open end, and a wall (`SPINE`) between the two flights.
- `worldgen/house/UnnamedHouseStructure.java`: places it.
- `worldgen/house/HouseData.java` (saved with the Overworld): the piece as placed (to rebuild it), the start spot, the front gate, which interior it has, and whether the spawn has moved.
- `worldgen/house/UnnamedHouse.java` does the following:
  - it builds the house when needed (`ensure`, above), and a player's first login puts them in the basement (`STARTED` in their persistent data);
  - it moves the world's spawn to the front gate;
  - it stops mob spawns anywhere in the house's plot, and animals (the creature category) within `ANIMAL_CLEAR` (10) blocks of it (`onSpawnCheck`; spawn eggs, commands and spawners still work);
  - animals in the plot or within 10 blocks of it are taken away quietly (`clearAnimals`: no deaths, drops or sounds; not named, leashed or tamed ones), when the house is built and every 5 seconds after;
  - the house goes in a grassy biome when there's one in reach (`grassy`: not desert, badlands, sand, snow, beach, water, mushroom fields or peaks; the search looks further out for one), otherwise anywhere;
  - **the opening:** until a player steps into the living room's wide doorway (`livingDoorway`, where the opening cutscene will play; for now it just ends the opening, `finishOpening`, `HouseData.introDone`), the front door won't open or break (`frontDoor`, "It won't open.") and an invisible barrier (Avolition's block) bars the first step of the stairs up from the ground floor (`stairBarrier`), with "Investigate the sound." shown to anyone who walks up to it; older worlds count as done;
  - a new world starts at sunset (`SUNSET`, the sun just over the horizon), with time standing still there (the daylight cycle off, `HouseData.timeStarted`) until the player has talked to the unnamed man (`startTime`; for now right-clicking him, later the end of the opening cutscene); older worlds keep their time running;
  - every 5 seconds it checks whether every subquest in `QuestBook.QUESTS` is `DONE`, and if so rebuilds the house as `GRIEF`;
  - it adds `/unnamedhouse tp|normal|grief` (operators).
- Its blocks:
  - `block/custom/WingbackChairBlock` (`wingback_chair`): its models (`wingback_chair.json`, and `_cw`/`_ccw` turned 22.5° by `turn`) are written by `art/tools/wingback_chair_model.py`: a block and a quarter wide and deep, two blocks high, the arms low and the wings set back by the back so the unnamed man's arms pass them. The seat and the inside of the back are soaked with his blood (`textures/block/wingback_stained.png`, from `art/tools/poi_textures.py`). Collision is the seat and the back. If the boxes change, change `UnnamedManRenderer.CHAIR` and the model script's `CHAIR` with them;
  - `block/custom/MirrorBlock` (`mirror`; `MirrorBlock.plate` is also used by the mount);
  - `block/custom/ToyGunMountBlock` (`toy_gun_mount`): a plaque nearly two blocks across; its `GUN` state; right-click takes the gun; crouch and right-click it with a Toy Gun to hang it back (`ToyGunMountEvents`, since a plain right-click with the gun aims it). `block/entity/ToyGunMountBlockEntity` lets `client/ToyGunMountRenderer` draw the gun at life size.
  - the Magic Block (now a red table stand) on his right, where there's most room for his reach, the candle stand on his left; and the unnamed man himself (see [unnamed_man.md](unnamed_man.md));
  - `dim_lantern` (`ModBlocks`): a vanilla `LanternBlock` at light 9, with the vanilla lantern's models; only the boiler room uses it. The basement's candles each have an invisible light block 2 brighter just above them (`glow`).
- Textures come from `art/tools/poi_textures.py`.
- **Still to build:** the opening cutscene, the waypoints and their wall object.

## The custom village

- `worldgen/village/VillageStructure.java`: the layout. A 5×5 grid of `VillagePiece.PLOT`-block plots with `VillageRoadPiece.ROAD`-wide streets between, the plaza in the middle, and the six homes on the dry plots nearest it (Peter's is the church; Gustav gets a cottage, Frank a long house, the rest tall houses). The other plots are filler: cottages, tall houses and long houses, with some fields and gardens.
- `worldgen/village/VillagePiece.java`: one plot (`Kind`, `owner`, palette). Every plot sits on the village's one level (`VillageStructure` takes the middle height of the dry ground and passes it to every piece as `center.y`; `heightPosition` is set to it so the plot doesn't find its own), and a home's furnishings are in `furnish`. `homeSpot` records each home in `VillageData` from the chunk it's in.
- `worldgen/village/VillageRoadPiece.java`: the streets, at that same level (`base`, saved as `Base`): dirt is built up under them and the ground cut away over them. Older saves without `Base` still follow the ground. The ring round the plaza is paved and the rest are dirt paths; streets cross water as plank bridges, and a lamp post stands at each crossing.
- `worldgen/village/VillageData.java` (saved): each character's home and the village's middle.
- **Not used yet (decided):** characters still live in ordinary villages (`entity/VillageCharacters.java`), To move them in later, have `VillageCharacters` put each character who isn't alive into their home from `VillageData.homes()`. Signposts in the Overworld already point to it (`SignpostBlockEntity` asks `OneOffPlaces.where`); elsewhere they still find ordinary villages.
- **Still to build:** the rule against building or breaking within 2 blocks of a quest item (no quest items exist yet), and the quest items themselves (Walter's pizza goes on his flat roof, reached by a ladder).

## The Mecca Black Box

- `worldgen/mecca/MeccaPiece.java` (layout in its class comment) and `MeccaStructure.java` (deserts only, corners within 8 blocks of each other in height). Spacing is 64 chunks, separation 24.
- It's in `tags/worldgen/structure/holy_places.json`.
- `worldgen/HolySpawns.java` (`LevelEvent.PotentialSpawns`, remembered per chunk) does two things:
  - it adds Hollows to the monster spawns inside holy places' grounds (`ModEntities.canHollowSpawn` keeps natural Hollows to those grounds);
  - it adds extra Skinwalkers within `NEAR` (96) blocks of them, outside the grounds.

## The abandoned buses

- `worldgen/bus/BusPiece.java` and `BusStructure.java`: any dry land biome, on ground whose corners are within 4 blocks of each other in height. Spacing is 16 chunks, separation 6, so there's usually one within a few hundred blocks.
- The piece places three things:
  - the `bus` block, which draws the whole bus (`block/custom/BusBlock`: `FACING` is the front, `VARIANT` is school, city or double decker; `block/entity/BusBlockEntity` has a render box big enough for the whole bus);
  - invisible `bus_hull` walls (`block/custom/BusHullBlock`) matching the model, with the doors left open (`BusPiece`: each door is a gap two blocks high in the side wall, the same width as the drawn opening, with a slab step at its foot) and the double-decker's upper floor and stairs;
  - the dead Skinwalkers.
- `client/BusRenderer.java`: each kind is a list of coloured boxes built once in code, its frame described in the class comment, tinting `textures/entity/bus.png`. The windows are open so the bodies show.
- `entity/custom/DeadSkinwalkerEntity.java` (`dead_skinwalker`, `MobCategory.MISC`): the Skinwalker's model held at the end of one of its death animations, sped up so it's already down. Only a creative player can remove one. Drawn by `client/DeadSkinwalkerRenderer.java`.

## King's brother's cave

- `worldgen/cave/BrotherCavePiece.java` (layout in its class comment) and `BrotherCaveStructure.java` (step `underground_structures`).
- The cavern and the winding tunnel are carved from a distance test (`depth`); wherever they'd open onto air or water they're walled in with rock.
- King's brother is a sleeping Skinwalker, set to stay (`setPersistenceRequired`), with `KINGS_BROTHER` in its persistent data. `SkinwalkerEntity.tickDawn` lets him stay past sunrise.
- **Cartographer maps:** `entity/CartographerMaps.java` adds a map to each place (`OneOffPlaces.where`, `HouseData.start`, the nearest bus by the `horrormod:bus` structure tag) to a cartographer's trades the first time he's talked to (marked in his persistent data).
- **Built in a loaded world:** `OneOffPlaces.clearTrees` clears the trees from the ground first. The cave's box is saved (`Data.boxes`) so `onSpawnCheck` keeps natural spawns out of it.
- **The bus** rides `BusRenderer.RIDE` (one block) up: `BusPiece` lays a floor of hull at y 1 and everything else a block higher.
- **Built as the world loads:** `worldgen/WorldSetup.java` (`ServerStartedEvent`, before anyone is let in) builds the house (`UnnamedHouse.ensure`) and then every one-off place not built yet (`OneOffPlaces.buildAll`). `worldgen/LoadingStatus.java` holds what's being built (a lang key, `loading.horrormod.*`) and how far through: `begin` starts a step, and `count(part, parts, done, total)` moves the line along inside it and shows "part/parts   done/total" (a place: `OneOffPlaces.PHASES`, finding the spot, laying it out, loading the ground, clearing trees, building chunk by chunk, joining up; the house: `UnnamedHousePiece.PHASES`), so something is always counting. In single player, `client/HorrorScreens` shows that on the world-loading screen in place of the chunk percentage. Building near a player (`BUILD_WITHIN`) is left as a fallback. A new world took about 25 seconds extra in testing; a dedicated server's watchdog allows 60 seconds per step (`max-tick-time`).

