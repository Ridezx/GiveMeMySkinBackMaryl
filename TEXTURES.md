# Textures

What still needs art, and what each texture should look like. Item textures are **16×16 PNG**. Until a file exists, the game shows the purple-and-black "missing texture" squares.

Put each file at the path given, under `src/main/resources/assets/horrormod/textures/`. The file name must match exactly, because the item's model already points to it.

## Needed now

These items are already in the game and are waiting for art.

| Item | File | What it should be | Recommendation |
|---|---|---|---|
| Mytoma | `block/mytoma.png` | Very dark red hardened blood | A **generated placeholder** is in place (mottled near-black red) so it isn't a missing texture; replace it with real art. Hardened/cracked, maybe with a faint glossy or veined look like dried blood |
| Signpost | `block/signpost.png`, `item/signpost.png` | Weathered silver-grey wood with yellow-green lichen, after the user's footpath-sign photo (64×64 laid over the post and arm, grain along it; 16×16 icon) | **Generated first versions** are in place (`art/tools/signpost_texture.py`); repaint if wanted |
| Crank (3D model) | `item/crank_box.png` | The jack-in-the-box's 3D model, after its icon: red sides with yellow spots, a blue lid, a dark red foot, a grey crank (16×16) | **Generated** (`art/tools/crank_model.py`); repaint if wanted |
| Avolition's stone | `environment/avolition_ashlar.png`, `avolition_paving.png`, `avolition_gate_stone.png` | The bridges' and platforms' limestone blocks (Pont du Gard), the flagstones underfoot, the gates' dressed stone (128×128, seamless, every 4 blocks) | **Generated first versions** (`art/tools/avolition_textures.py`); repaint if wanted |
| Jack-in-the-box's jacks | `gui/jack/jack_happy.png`, `jack_evil.png` | The happy jester and the evil one (40×48 pixel art, on the four sides of his head as he pops) | **Generated first versions** (`art/tools/jack_in_the_box_art.py`); repaint if wanted |
| Heroine statue marble | `environment/statue_marble.png` | Worn white-grey marble that has stood outside a long time, not mossy (256×256, seamless) | **Generated** (`art/tools/avolition_textures.py statue_marble`); repaint if wanted |
| The unnamed man as a child | `entity/unnamed_child.png` | Him with his skin, as a child, sitting in his chair in Avolition (64×64, vanilla player skin layout, classic arms; drawn on the player model with a child's proportions) | A **generated first version** is in place (`art/tools/unnamed_child_texture.py`: pale skin, untidy dark brown hair, a grey-blue jumper too big for him, dark trousers, white socks); repaint it from a reference when there is one |

## Done

| Item / block | File |
|---|---|
| Pelt | `item/humanskin.png` |
| Avolition's stone | `environment/avolition_stone.png` (128×128, from `art/tools/avolition_textures.py`): seamless pale cast concrete with a thin joint round the edge; tiled every 4 blocks over Avolition's scenery, drawn smooth, coloured and lit by the scene |
| Avolition's wall of fire | `environment/fire_wall.png` (256×256, from `art/tools/avolition_textures.py`): a seamless solar surface (white, brightness in the alpha): soft granules, broad brighter and darker patches, threads of plasma, bright points; tinted and drifted in two layers by the client |
| Toy Gun (held, 3D) | `item/toy_gun_held.png` + `models/item/toy_gun_held.json` (from `art/tools/toy_gun_model.py`): the rifle built from blocks after the reference photo, flat colour swatches |
| Toy Gun scope overlay | `misc/toy_gun_scope.png` (256×256, from `art/tools/item_textures.py`): the round view through the toy scope, smoky brown at the rim, thin crosshair and a red dot |
| Pile of Berries | `item/berry_pile.png` (first version, from `art/tools/item_textures.py`; paint over it freely) |
| Speedy Car | `block/speedy_car.png` + `models/block/speedy_car.json`: a toy supercar in a windowed display box (first version, from `art/tools/speedy_car_texture.py`) |
| Aspiraton Drop | `item/aspiraton_drop.png` (first version, from `art/tools/item_textures.py`; paint over it freely) |
| Rotted Pelt | `item/rotted_pelt.png` (first version, from `art/tools/item_textures.py`; paint over it freely) |
| Graft | `item/graft.png` (first version, from `art/tools/item_textures.py`; paint over it freely) |
| Scalpel | `item/scalpel.png` (first version, from `art/tools/item_textures.py`; paint over it freely) |
| Holy Text | `item/holy_text.png` (first version, from `art/tools/item_textures.py`; paint over it freely) |
| Salt | `item/salt.png` (first version, from `art/tools/item_textures.py`; paint over it freely) |
| Straw | `item/straw.png` (first version, from `art/tools/item_textures.py`; paint over it freely) |
| Toy Gun | `item/toy_gun.png` (first version, from `art/tools/item_textures.py`; paint over it freely) |
| Heroine | `item/heroine.png` (first version, from `art/tools/item_textures.py`; paint over it freely) |
| Crank | `item/crank.png` (first version, from `art/tools/item_textures.py`; paint over it freely) |
| Her Favorite Dress | `item/her_favorite_dress.png` (first version, from `art/tools/item_textures.py`; paint over it freely) |
| Grape Hugs | `item/grape_hugs.png` (first version, from `art/tools/item_textures.py`; paint over it freely) |
| Cloth Strap | `item/tourniquet.png` |
| Aspiraton | `item/aspiraton.png` |
| Dust | `item/dust.png` |
| Dust Ball | `item/dust_ball.png` |
| Chisel | `item/chisel.png` |
| Veinseep | `block/veinseep.png` |
| Deepslate Veinseep | `block/veinseep_deepslate.png` |
| Aspiraton Block | `block/aspiraton_block.png` |
| Dust Bricks | `block/dustbricks.png` |
| Avolition | `block/avolition.png` |
| Magic Block | `block/magic_block.png` |
| Nutrinon | `block/nutrinon_still.png` + `block/nutrinon_flowing.png`, animated (first version, from `art/tools/fluid_textures.py`). The Nutrinon Bucket draws the fluid automatically |
| Tar | `block/tar_still.png` + `block/tar_flowing.png`, animated (first version, from `art/tools/fluid_textures.py`). The Tar Bucket draws the fluid automatically |
| Tactical Vest | `item/tactical_vest.png` (first version, from `art/tools/tactical_textures.py`; paint over it freely). Worn: `models/armor/tactical_layer_1.png` (vanilla's 64x32 armor layout; the vest over the body, no sleeves) |
| Tactical Boots | `item/tactical_boots.png` (first version, same script). Worn: the lower legs of `models/armor/tactical_layer_1.png` |
| Bleeding (effect icon) | `mob_effect/bleeding.png`, 18x18 (first version, same script) |
| Sweet Berry Bush | Uses vanilla's `sweet_berry_bush_stage3` texture. Optional: draw `item/sweet_berry_bush.png` and point the model at it if you want a custom look |


## Later

These things are in the design but not in the game yet.

| Thing | What it should be | Notes |
|---|---|---|
| Straw charging/loaded frames | The Straw while loading, and while loaded | Optional. Like the crossbow: `straw_pulling_0` to `_2` plus `straw_charged`. Without them the Straw looks the same at every stage; the player's arm pose and the tooltip show when it's loaded |
| Walter | Trader | **Done**: `entity/walter.png` (villager layout), painted by `art/tools/trader_textures.py` from the user's reference (Walter White): bald, gold wire-rim glasses, a dark greying goatee, a green-grey pinstriped shirt over a white T-shirt, an open brown jacket, khaki trousers, tan desert boots |
| Frank | Trader | **Done**: `entity/frank.png` (villager layout), painted by `art/tools/trader_textures.py` from the user's reference (Frank Lucas in his chinchilla coat): dark skin, a broad smile, a wide-brimmed grey fur hat (the hat overlay and brim), a long open grey chinchilla coat with a deep collar, a pale blue pinstriped suit, a blue shirt, a silver tie, black shoes |
| Gustav | Trader | **Done**: `entity/gustav.png` (villager layout), painted by `art/tools/trader_textures.py` from the user's reference (Lil Peep, two photos): pale, a bleached buzz cut, hazel eyes, a half smile, stubble, a nose ring, tattoos on his face (on his right: 'Baby' across the brow, a skull at the temple, a star under the eye, a rose on the cheek) and neck; a black T-shirt under an open black jacket with gold and silver studs down its front edges and gold, silver and amber beadwork; black trousers and shoes |
| Peter | Character | **Done**: `entity/peter.png` (villager layout), painted by `art/tools/trader_textures.py` from the user's reference (Peter Popoff preaching, the microphone left out): full dark hair swept to one side, a ruddy tan, a wide grin narrowing his dark eyes, a buttoned charcoal pinstriped suit, a pale blue shirt, a pink tie, black shoes |
| Bjorn | Character | **Done**: `entity/bjorn.png` (villager layout), painted by `art/tools/trader_textures.py` from the user's reference (Bjorn Andresen in a sailor suit): pale, wavy honey-blond hair to the jaw (its volume on the hat overlay), blue-grey eyes, a solemn face, a cream sailor suit with a navy, white-striped collar (the square flap down the back) and a navy neckerchief, cream trousers, dark shoes |
| King | Character | **Done**: `entity/king.png` (villager layout), painted by `art/tools/trader_textures.py` from the user's reference (Rodney King speaking, the microphones left out): dark skin, short tight black curls, a thick moustache curving down past the mouth, a grave face, a white shirt and a dusky pink paisley tie under an open slate-blue jacket with a charcoal band down its front edges, dark trousers, black shoes |
| Mother | Character (Bjorn's mother) | **Done**: `entity/mother.png` (villager layout), painted by `art/tools/trader_textures.py` from the user's reference: fair and freckled, strawberry-blonde hair under a black bonnet (on the hat overlay) with a white and a black tie hanging down the front, brown eyes, a tight half smile, a blue dress with puffed sleeves and a long skirt (the robe overlay) under a white apron, black shoes |
| Padded Wall | Block (the Torture dimension's prison) | **First version done**: `block/padded_wall.png`, drawn by `art/tools/prison_textures.py`: white quilted padding in a diamond tuft, each cushion puffed out, a button where the seams cross. Redraw by hand if wanted |
| Prison Exit | Block (the Torture dimension's way out) | **First version done**: `block/prison_exit.png` (+ `.mcmeta`, 12 frames), drawn by `art/tools/prison_textures.py`: a cold swirl of pale blue light turning over deep navy, slightly see-through |
| Alcatraz Portal | Block (the way into Alcatraz, in a Sandman compound's vault) | **First version done**: `block/alcatraz_portal.png` (+ `.mcmeta`, 12 frames), drawn by `art/tools/prison_textures.py`: the prison exit's swirl in a police light's red and blue, trading places as it turns, over near-black |
| Vault Door, Vault Key | Block, item (the Sandman compound's vault) | **First version done**: `block/vault_door_top.png`/`_bottom.png` and `item/vault_door.png` (a riveted gunmetal door with a spoked handle wheel and a keyhole, flecks of rust) and `item/vault_key.png` (an old iron key with a red cord), drawn by `art/tools/vault_textures.py`. Redraw by hand if wanted |
| Vault Wall, Vault Frame | Blocks (the Sandman compound's sealed vault) | Use vanilla's `deepslate_bricks` and `iron_block` textures on purpose, so the vault looks like the rest of the basement. Give them their own only if wanted |
| Deadrock Ore, Deadrock | Block, item (the Torture dimension's caves) | **First version done**: `block/deadrock_ore.png` (dark pitted asteroid rock with pale ashen shards set in it) and `item/deadrock.png` (a jagged pale shard with dark cracks), drawn by `art/tools/prison_textures.py`. Redraw by hand if wanted |
| Meteorite Pickaxe | Item | **First version done**: `item/meteorite_pickaxe.png`, drawn by `art/tools/prison_textures.py`: a head of dark meteorite rock edged with pale Deadrock, on a dark wooden handle |
| Skinwalker | The Rake: a gaunt, pale human head and stolen human skin stretched over a dog's frame (deep narrow chest, tucked waist, long thin arms, dog hind legs). The skin is visibly not its own: loose, draped, sliding off | **First texture done** (bald variation): `src/main/resources/assets/horrormod/textures/entity/skinwalker.png` (256x256, box UV), painted by `art/tools/skinwalker_texture.py` and linked into `art/skinwalker_blockout.bbmodel`, so it shows in Blockbench and can be painted over there. `skinwalker_glowmask.png` holds just the eyes; GeckoLib draws them glowing in the dark. `skinwalker_eye_glow.png` (also from the script) is the eyes plus a faint glow on the socket walls, added on top as light; black there adds nothing. Re-running the texture script overwrites hand painting. In game it uses this model and texture (GeckoLib) |
| Hollow | Mob | **First version done**: `textures/entity/hollow.png` (and the model), painted with the model by `art/tools/hollow_model.py` (re-running it overwrites hand painting) |
| Odie | The Hat Man: tall man in a long dark coat, striped shirt, dark tie, face in shadow under a wide-brimmed hat | **First texture done**: `textures/entity/odie.png`, painted with the model by `art/tools/odie_model.py` (re-running it overwrites hand painting) |
| Sandman | A ghost of a drug-squad officer: a head of cold blue fire burning to black, Haze's kit (vest, jodhpurs, boots) | **Done**: `textures/entity/sandman.png` and `sandman_glow.png` (the glow, added on top as light; not a GeckoLib glowmask, which would erase the texture under it), painted with the model by `art/tools/sandman_model.py` (re-running it overwrites hand painting) |
| Angel | Mob | **First version done**: `textures/entity/angel.png` (and the model), painted with the model by `art/tools/angel_model.py` (re-running it overwrites hand painting) |
| Playroom Exit | Block | **First version done**: `block/playroom_exit.png` (animated, 12 frames: near-black with deep red-purple veins crawling and pulsing, a rot eating into the house), drawn by `art/tools/playroom_textures.py` |
| Painted Sky, Painted Sun, Painted Cloud, Painted Leaves, Dark Painted Leaves, Painted Bark, Painted Grass | Blocks | **First version done**: `block/painted_*.png` (flat colour with soft brushstrokes, so they read as painted: the Child's Playroom's sky ceiling and the trees on its walls), drawn by `art/tools/playroom_textures.py` |
| Wingback Chair | Block (the unnamed man's chair) | **First version done**: `block/wingback_leather.png` (dark glossy brown leather), `block/wingback_tufted.png` (deep-buttoned in diamonds, brass studs along the edge) and `block/wingback_stained.png` (the buttoned leather soaked with his blood, on the seat and the inside of the back), drawn by `art/tools/poi_textures.py`; the models (`models/block/wingback_chair*.json`, after `art/unnamed_man_chair_reference.png`: a block and a quarter wide and deep, two blocks high) are written by `art/tools/wingback_chair_model.py` |
| Mirror | Block (the Denial floor's mirrors that don't reflect) | **First version done**: `block/mirror.png` (a dark wood frame round flat, dead grey glass), drawn by `art/tools/poi_textures.py` |
| Toy Gun Mount | Block (the trophy plaque in the living room) | **First version done**: `block/toy_gun_mount.png` (dark wood with a bevelled edge), drawn by `art/tools/poi_textures.py`; the gun on it is the Toy Gun's own model |
| Bus | Block (the abandoned buses) | **First version done**: `entity/bus.png`, near-white paint with grime, tinted per part by `client/BusRenderer` (the model is coloured boxes built in code). A proper painted texture or a Blockbench model could replace it later |
| Arena Portal, Arena Exit | Blocks (the Best Warden's arena's ways in and out) | **First version done**: `block/arena_portal.png` (dust and lamplight swirling) and `block/arena_exit.png` (a cold pale swirl), 12 frames each with `.mcmeta`, drawn by `art/tools/poi_textures.py` |
