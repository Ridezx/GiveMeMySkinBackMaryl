# HorrorMod

A horror-themed Minecraft mod ("Give me back my skin, Maryl").

**Read [design.md](design.md) before building anything.** It has the story, tone, current priorities and open questions, and points to the design of each area in [docs/design/](docs/design/) (items, blocks, characters, world, each dimension, title screen, progress): read only the one for what you are working on.

## Tech stack (pinned — do not mix APIs from other versions)

| | |
|---|---|
| Minecraft | **1.21** (exactly 1.21, not 1.21.1+ or 1.20.x) |
| Mod loader | **Minecraft Forge 51.0.33** (`net.minecraftforge.*`). **Not NeoForge, not Fabric.** |
| Java | **21** (Temurin at `/usr/lib/jvm/temurin-21-jdk`; the system Java 25 will not work) |
| Mappings | **Parchment 2024.07.28-1.21** on top of Mojang official names |
| Build | ForgeGradle 6, Gradle 8.7 (wrapper) |
| Animation | **GeckoLib 4.5.8** (`geckolib-forge-1.21`, the last GeckoLib build for 1.21 on Forge; `software.bernie.geckolib.*`), a required dependency, declared in `build.gradle` and `mods.toml` |

Versions live in [gradle.properties](gradle.properties). Do not change them unless asked.

Version pitfalls to watch for:
- Use Forge's `DeferredRegister` + `RegistryObject` from `net.minecraftforge.registries`. NeoForge's `DeferredHolder`, `DeferredItem`, `DeferredBlock` and `net.neoforged.*` imports do not exist here.
- Since 1.20.5, item stacks use **data components** instead of NBT, and food uses `FoodProperties.Builder().nutrition(..).saturationModifier(..)`.
- In 1.21, `new ResourceLocation(...)` is gone: use `ResourceLocation.fromNamespaceAndPath(..)`.
- In 1.21, data folders are **singular**: `loot_table/`, `recipe/`, `tags/block/`, `tags/item/` (not `loot_tables`, `recipes`, `tags/blocks`).
- Item models go in `assets/horrormod/models/item/`. The `assets/<modid>/items/` item-definition folder is 1.21.4+ and does not apply.
- Mod metadata is `META-INF/mods.toml`, not `neoforge.mods.toml` or `fabric.mod.json`.

## Identity

- Mod ID: `horrormod` (constant `HorrorMod.MOD_ID`)
- Base package: `net.ridez.horror`
- Main class: [HorrorMod.java](src/main/java/net/ridez/horror/HorrorMod.java)

## Folder conventions

Java (`src/main/java/net/ridez/horror/`):
- `block/ModBlocks.java`: block registry. `registerBlock(..)` also registers the matching `BlockItem`.
- `block/custom/`: custom block classes (e.g. `MagicBlock`).
- `block/entity/`: block entities (`ModBlockEntities`). The Signpost: `block/custom/SignpostBlock` (drawn only by `client/SignpostRenderer`, a block entity renderer registered in `ModEntityRenderers`), `block/entity/SignpostBlockEntity` (finds the custom village in the Overworld, or the nearest village elsewhere, once, on the server, and sends it to clients); placed in the wild by `worldgen/configured_feature`/`placed_feature/signpost.json` (kept over 180 blocks from any village by `worldgen/FarFromVillagesFilter`, `horrormod:far_from_villages`) and `forge/biome_modifier/add_signposts.json`; textures from `art/tools/signpost_texture.py`.
- `item/ModItems.java`: item registry.
- `item/custom/`: custom item classes (e.g. `ChiselItem`).
- `item/ModFoodProperties.java`: food definitions.
- `item/ModCreativeModeTabs.java`: the mod's own creative tabs, the only tabs the mod's items are in (none go in vanilla tabs); the Everything tab lists every entry in `ModItems.ITEMS` itself (block items included), so new items show up there without adding them.
- `client/`: client-only code (e.g. `ModSplashes`, the title-screen splash picker; `HorrorTitleScreen`, the mod's title screen, which replaces the vanilla one through `ScreenEvent.Opening`; `HorrorScreens`, the title screen's look everywhere else: its art behind every menu outside a world, and the world loading, saving and portal screens, through `ScreenEvent.Render.Pre`/`BackgroundRendered`).
- `art/tools/item_textures.py`: draws the first versions of the item textures that were missing (16×16 pixel-art grids; Toy Gun, Heroine and Straw at 32×32, drawn from shapes; Rotted Pelt and Graft made from the Pelt picture). Run: `python3 art/tools/item_textures.py [names]`; it overwrites those files, so pass just the names to redo.
- `art/tools/trader_textures.py`: paints the traders' skins (`textures/entity/<name>.png`, 64x64 in the vanilla villager layout, which their villager model uses) from the user's references; its docstring lists the layout's UV regions. Run: `python3 art/tools/trader_textures.py [names] [--preview out.png]`.
- `art/tools/crank_model.py`: the Crank's 3D texture (`textures/item/crank_box.png`); the 3D box is built in code by `client/CrankItemRenderer`.
- `art/tools/jack_in_the_box_art.py`: the jack-in-the-box's jacks (`textures/gui/jack/jack_happy.png`, `jack_evil.png`), drawn on his head when he pops.
- Ending points: `quest/EndingPoints.java` (a player's points, deciding the good or bad ending), `quest/EndingPointsCommand.java` (`/endingpoints`, `/jackbox reset`).
- `art/tools/fluid_textures.py`: paints the animated Nutrinon and Tar textures (`textures/block/<fluid>_still.png` 16×16 frames, `_flowing.png` 32×32 frames, plus `.mcmeta`); the fluid types draw them untinted.
- `art/tools/speedy_car_texture.py`: paints `textures/block/speedy_car.png`; its docstring lists the texture regions the hand-written `models/block/speedy_car.json` uses (the box, its window and the car inside).
- `art/tools/title_screen_art.py`: draws the title screen art (`textures/gui/title/name.png`, the mod name in dried-blood red, from `art/fonts/IMFellEnglish-Italic.ttf`, OFL licence alongside; `odie.png`, Odie's model tipping his hat, from `odie_model.py`; `blood_0..4.png`, the menu buttons' blood smears, each a strip of frames: the hover flowing in, then a sheen looping). Run: `python3 art/tools/title_screen_art.py` (needs Pillow; about a minute); re-run after changing Odie's model.
- `art/tools/wingback_chair_model.py`: the wingback chair's three block models (square and turned either way).
- `art/tools/poi_textures.py`: the structures' block textures (the wingback chair (and its blood-stained leather), the mirror, the Toy Gun mount, the arena portals) and the buses' paint; `art/tools/vault_textures.py`: the vault door and key.
- `loot/`: global loot modifiers (`AddItemModifier` adds a drop, `LimitItemModifier` caps one; registered in `ModLootModifiers`).
- `mixin/`: mixins, listed in `src/main/resources/horrormod.mixins.json` (loaded via `build.gradle` and the `--mixin.config` arg in `.vscode/launch.json`).
- `entity/ModEntities.java`: entity registry (projectiles, traders) and their attributes; `entity/ModTrades.java`: each trader's trades; `entity/custom/`: entity classes. Renderers go in `client/` (`ModEntityRenderers`).
- **Each system's code map** is in [docs/code/](docs/code/). Read the one for the system you are working on, and keep it up to date when you change that system:
  - [Characters, quests and trading](docs/code/characters.md): traders and named characters (`TraderEntity`, `CharacterData`), village spawning, the quest menu, talking and trading.
  - [The Skinwalker](docs/code/skinwalker.md): its model and animation scripts, texture, entity and renderer.
  - [Odie](docs/code/odie.md): entity, spawner, renderer, the "Careful." flash, model script.
  - [The Angel](docs/code/angel.md): entity and its states, renderer, model script.
  - [The Child's Playroom](docs/code/playroom.md): the dimension, the room's building and versioning, the dollhouse, rules and exit.
  - [Alcatraz (the Torture dimension)](docs/code/alcatraz.md): the dimension, the island generator, the prison model and yard, caves, rules and exit; the Sandman compound and its vault; the Best Warden's arena and its portals.
  - [Overworld structures built in code](docs/code/structures.md): the shared `CodePiece` (and its direction convention), the unnamed man's house (both interiors, the start), the custom village (and where characters live), the Mecca Black Box (and holy-place spawns), the buses (and their renderer, the dead Skinwalkers), King's brother's cave.
  - [Avolition (the ending dimension)](docs/code/avolition.md): layout, building, rules, the client scene and renderer, the statues, the jack-in-the-box and the child.
  - [The Hollow](docs/code/hollow.md): entity, renderer, model script.
  - [The unnamed man](docs/code/unnamed_man.md): his smooth mesh (not a box model) and its script, his renderer (IK arms, eyes that follow you), taking items from the Magic Block.
  - [The Sandman, her gear and Bleeding](docs/code/sandman.md): entity, bullet, spawner, record, renderer, model script; the vest, boots, Bleeding.
  - [Weapons (the Straw and the Toy Gun)](docs/code/weapons.md): the crossbow base and its animation mixins, the Toy Gun and its network messages and model.
- `fluid/`: fluids (`ModFluids`; `TarFluidType`/`TarFluid`, `NutrinonFluidType`/`FlowingNutrinonFluid`; `TarEffects`, tar hurting whoever's stuck in it, with `client/TarOverlay` darkening the screen's edges). The liquid block is in `ModBlocks`, the bucket in `ModItems`.
- `worldgen/`: custom world generation features (`TarPitFeature`, registered in `ModFeatures`). Structures built in code: `worldgen/compound/` (`CodePiece`, the base of every piece built in code; `ModStructures` registers all the structure types and pieces; the Sandman compound: `SandmanCompoundStructure` picks the spot, `SandmanCompoundPiece` builds it block by block; its vault door is `block/custom/VaultDoorBlock`, opened only by the Vault Key, textures from `art/tools/vault_textures.py`; data in `worldgen/structure/`, `structure_set/`, `tags/worldgen/biome/has_structure/`). Data-driven worldgen is in `data/horrormod/worldgen/` and added to biomes by `data/horrormod/forge/biome_modifier/`.
- `sound/ModSounds.java`: the mod's sound events; what each plays is in `assets/horrormod/sounds.json` (vanilla sound files as placeholders for now; put recordings in `assets/horrormod/sounds/` and point the entry at them).
- `recipe/`: custom recipe types (`ToolDamagingShapelessRecipe` for recipes that use up Scalpel durability).
- One-off structures: `worldgen/OneOffPlaces.java` picks a dry spot for the custom village and King's brother's cave and builds each when a player comes near (`/oneoff where|build`); the unnamed man's house is built on first join by `worldgen/house/UnnamedHouse`. See [docs/code/structures.md](docs/code/structures.md).
- The mod's places are kept clear of animals and of the litter of building them by `worldgen/PoiTidy.java`; `/overworld` (`dimension/OverworldCommand.java`) brings an operator back to the Overworld.
- The unnamed man can be turned round in a browser: `art/viewer/index.html` (its data from `python3 art/tools/unnamed_man_model.py --viewer`; see [docs/code/unnamed_man.md](docs/code/unnamed_man.md)).
- Holy places: `worldgen/HolyPlaces.java` (`near`/`inside`: in the grounds of a structure in the `horrormod:holy_places` tag, empty until the Mecca Black Box exists). Sandmen keep the peace near them (`SandmanEntity.nearHoly`), Skinwalkers won't go in (`SkinwalkerEntity.isHoly`).

Resources (`src/main/resources/`):
- `assets/horrormod/blockstates/`: one blockstate JSON per block
- `assets/horrormod/models/block/` and `models/item/`: models
- `assets/horrormod/textures/block/` and `textures/item/`: PNG textures
- `assets/horrormod/lang/en_us.json`: display names for items, blocks and creative tabs
- `data/horrormod/loot_table/blocks/`: block drops
- `data/horrormod/recipe/`: recipes
- `data/horrormod/loot_modifiers/` + `data/forge/loot_modifiers/global_loot_modifiers.json`: extra drops added to vanilla loot
- `data/minecraft/tags/block/`: `mineable/<tool>.json` and `needs_<tier>_tool.json`, required for `requiresCorrectToolForDrops()` blocks to drop
- `assets/minecraft/texts/splashes.txt`: title-screen splash texts. Replaces the vanilla list; supports `§` formatting codes
- `META-INF/mods.toml`: contains `${...}` placeholders filled in from `gradle.properties` at build time. Leave them as placeholders.

All JSON is hand-written; data generation is not used (`src/generated/resources` is empty).

A new block usually needs: a registry entry, a blockstate, a block model, an item model, a texture, a lang entry, a loot table, mineable/tool-tier tags, and a creative tab entry. A new item needs: a registry entry, an item model, a texture, a lang entry, and a creative tab entry.

Registry names are lowercase `snake_case`, and the Java field name matches the registry name (e.g. `veinseep`).

## Build and test

```bash
./gradlew build        # compile + package; the jar goes to build/libs/
./gradlew runClient    # launch Minecraft with the mod
```

In VSCode: Run and Debug (Ctrl+Shift+D) → **runClient**. [.vscode/launch.json](.vscode/launch.json) is hand-patched to load the mod from `build/sourcesSets/main` instead of `bin/main`. Re-running `./gradlew genVSCodeRuns` overwrites that patch and the game crashes on launch until it's re-applied.

There are no automated tests. "Works" means it compiles with `./gradlew build` and the user checks it in game.

Forge 1.21 runs on Mojang's names in real installs too (`reobf = false`), so mixins need no refmap. To check the built jar outside dev: install a Forge 1.21-51.0.33 server (`java -jar forge-1.21-51.0.33-installer.jar --installServer <dir>`), put `build/libs/horrormod-*.jar` and the GeckoLib jar in its `mods/`, accept the EULA and run it with `nogui`; client-only code must never load there.

## Rules

- **Maximum compatibility:** this mod will ship in a modpack.
  - Never override vanilla data files (loot tables, recipes) to change vanilla behavior; use Forge global loot modifiers, tags, and events instead.
  - Mixins only when there's no Forge hook. Use `@Inject`, never `@Redirect`/`@Overwrite`, and narrow them to this mod's content where possible.
  - Detect tools by Forge `ToolActions` or tags, not by exact vanilla item, so modded tools work.
- Don't add features I didn't ask for. No extra items, blocks, recipes, refactors or "improvements" beyond the request.
- Run `./gradlew build` after every code change and fix any errors before saying it's done.
- Ask before changing existing registries: renaming, removing or re-IDing an existing block, item or tab breaks existing worlds. Adding new entries is fine.
- Ask before changing versions in `gradle.properties` or editing `build.gradle`.
- Match the existing code style (Forge `DeferredRegister` pattern, lowercase field names).
- When adding a block or item, create all its resource files listed above, and add any texture I still need to draw to [TEXTURES.md](TEXTURES.md) with a description.
- If unsure whether an API exists in Forge 1.21, check the decompiled sources in the Gradle cache rather than guessing from other versions or loaders.
