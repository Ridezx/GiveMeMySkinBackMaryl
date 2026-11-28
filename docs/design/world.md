# Design: World generation and structures

Part of [design.md](../../design.md) (the story, tone and priorities are there).

## World generation

- **Blood veins (Aspiraton):** done. The world is a layer of skin and Aspiraton is its blood veins: endless, winding, round tubes running mostly sideways between y -56 and 48 (tapering off at the top and bottom of that band). From the middle out: a channel about 6–7 blocks across, wide enough to swim through, holding **Nutrinon** (all still source blocks) whose level rises and falls along the vein: some stretches brim-full, others half-full, others a shallow stream with air above (about 40% Nutrinon overall); a ~1-block wall of Aspiraton Block, and a ragged outer layer of Veinseep (Deepslate Veinseep in deepslate), 0–2.5 blocks thick with bare gaps, like pieces flaking off. Spacing is tuned so a spectator sees roughly 3–7 veins at a time (simulated over several seeds). Veins cut through natural rock and ores, and are also built straight through caves, water and lava, so they stay sealed and never spill: in a cave you see a bare Aspiraton tube (the Veinseep flakes only form in rock). Structures are left alone. Code: `worldgen/AspiratonVeinFeature.java`; spacing, layer sizes and depth are constants at the top.
- **Tar pits:** done. Vanilla's surface lava pools, filled with Tar and lined with mud, in biomes tagged `#forge:is_swamp` (swamp, mangrove swamp, and modded swamps that use the tag; never jungles). About 1 attempt per 40 chunks of swamp; many attempts fail in swamps because pools won't generate touching water. The rim is decorated for an eerie feel: bare coarse dirt, dead bushes, bone blocks (some half-buried), the odd cobweb, a skeleton skull on about half of pits, and 1–2 leafless dark oak trees. Still Tar gives off drifting ash and wisps of smoke. Tar also appears in some generated structures (later). **Later:** ambient sound near the pits (you'll make the sounds).
- **Veinseep patches:** done, an exact copy of diamond ore generation (same sizes, counts and depths) using Veinseep / Deepslate Veinseep, in every overworld biome.
- **Open:** biomes (planned, not decided).
- **Mob spawning:** the Hollow spawns naturally only around holy places (none exist yet: the Mecca Black Box); the Angel turns up at random once the game has gone on about 35 minutes (see the Child's Playroom).

## Structures

- **Dilapidated Building = the unnamed man's house's second interior** (see below): once every side character's quest line is complete, the inside of the house is rebuilt as this (the outside unchanged); five floors, one grief stage each:
  1. Denial: mirrors that don't reflect
  2. Anger: everything broken
  3. Bargaining: Skin Loom Room; people on the walls, skin sprayed out
  4. Depression: room full of Tar blocks that slow you down
  5. Acceptance: the skinless man sits in his chair
  - **How it goes (decided):**
    - All through the main game the unnamed man sits in his chair by the fireplace.
    - Once every side quest is done and each item has been given to him, the house changes. The way it happens is still open: a cutscene, or the world reloading with the player put at the front of the house.
    - Inside, the house is hollowed out, entirely dark and dilapidated.
    - The player goes **down** through it, floor by floor, by a hole in the floor or a staircase. Each floor is one stage of grief.
    - On the Depression floor the cutscene plays: he stands up and touches the player.
    - Both the Depression floor and the Acceptance floor have his chair, with him in it.
  - **First version built:**
    - Above ground the house is one dark, empty shell up to the roof. There are no floors, the windows are covered from inside, and there's rubble, cobwebs and chains hanging down.
    - The stairs in the floor lead down to five floors, one under the other below the house, each reached by a flight down from the one above:
      - **Denial**, where the child's bedroom was: the child's things under dust sheets, and mirrors that don't reflect on every wall;
      - **Anger:** everything smashed and holes in the floor;
      - **Bargaining:** the Skin Loom Room;
      - **Depression:** empty, its floor under Tar, his chair in the middle;
      - **Acceptance**, at the bottom: white, quiet and softly lit, with his chair.
    - All of it is dark except Acceptance. The chairs are empty until he has a model.
    - It changes on its own once every side quest is done. To test: `/unnamedhouse grief` and `/unnamedhouse normal`.
- **Bathroom:** dropped as a standalone building (it doesn't fit the game now). What was planned for it may go in the bathroom of one of the custom village's houses instead.
- **Mecca Black Box:** a holy site where people search for skin. Higher Skinwalker spawn rate. A holy place: put it in the `horrormod:holy_places` structure tag (Sandmen keep the peace around holy places, Skinwalkers won't go in, Hollows haunt them). **First version built:**
  - A great white courtyard paved in rings, closed in by a shaded sandstone arcade with a gateway in each side, and a minaret at each corner.
  - In the middle, on a marble step, the Black Box: a tall black cube with a gold band near its top and a shut door high in one face.
  - Round it, the pilgrims' camp: rings of prayer rugs facing the Box, bedrolls, packs, candles and scraps of skin left in the arcade, lamps on posts, basins of water at the gates, date palms.
  - There's always one within about 1000 blocks of spawn (in a desert if one is in reach, otherwise on any dry level ground). More turn up naturally further out, only in deserts, about one in every 64 chunks.
  - Hollows spawn only inside its grounds, and Skinwalkers are far more common within about 100 blocks of it.
  - **Decided:** it doesn't hold the Holy Text (that comes only from Peter). **Open:** how rare it should be.
- **Bus:** three variants: a **school bus**, a **city transit bus** and a red British **double-decker**. Inside are many dead Skinwalkers. **Waits on roads:** there are no roads to justify a bus being there, so roads (paved and dirt, connecting the villages) would come first; feasibility noted below. **How to build it (open):** vanilla blocks would limit it; a modelled bus (like Avolition's scenery, or a Blockbench model) with the Skinwalkers' own 3D model posed dead inside is the user's preference. **First version built (without roads, for now):**
  - An abandoned bus standing alone in the wild, a school bus, a city bus or a red double-decker, drawn as a 3D model.
  - The paint is grimy and rusted, every window is broken out, and the doors hang open.
  - It has invisible walls, so you can walk in through the door, and up the stairs to the double-decker's top deck.
  - Dead Skinwalkers lie in the aisle, in the Skinwalker's own 3D model, three or four in each bus.
  - It appears on fairly flat dry ground in any land biome, usually within a few hundred blocks of wherever you are.
  - **Open:** placing them along roads once roads exist; whether they hold anything.
- **The custom village:** where every character lives, each in their own designated home (see Characters). Large: most of its houses are empty filler, with nothing in them. Players can build and break blocks inside it, except within 2 blocks of a quest item (like the pizza on Walter's roof). **Open:** its look and layout, how many there are (one per world?), where it generates. **First version built:**
  - One in a world, 350–700 blocks from spawn, always on dry land. It's built when a player first comes within about 240 blocks. `/oneoff where` shows where it is.
  - A 5×5 grid of plots with streets between: paved round the plaza, dirt beyond it, plank bridges over water, and a lamp post at every crossing.
  - The plaza is in the middle, with a fountain, benches, lamps and flowers.
  - Every character has a furnished home on the plots nearest the plaza:
    - Walter has a tall house with a flat roof and a ladder up to it, for the pizza;
    - Gustav has a cottage, with a bed for two, her vanity and the table laid for two;
    - Frank has a long-house workshop with benches, shelves and the Speedy Car;
    - King has a tall house where his brother's room is kept as it was;
    - Bjorn and Mother share a tall house;
    - Peter lives in the church, which has a bell tower, pews, an altar and stained glass.
  - The rest of the plots are empty filler houses (timber-framed, in four palettes), fields and gardens.
  - **Not yet in use (decided):** the characters keep living in ordinary villages for now, and signposts still point to ordinary villages. Each character's home is already recorded, so moving them in later is a small change.
  - **To build:** the rule against building within 2 blocks of a quest item (no quest items exist yet).
- **The unnamed man's house:** **two versions** of one house, the same outside: first a **normal house** (the player is his child, who sees the world brightly and doesn't know the bad things); once every side character's quest line is done, its interior is replaced by the **Dilapidated Building** (above). There is only ever **one**, and every player starts in its **basement** the first time they join, because that's where the story starts (the opening cutscene: design.md, The start). It needn't be at 0, 0 (the world spawn moves to it). The unnamed man stays in his chair in it for the whole game. **The living room** (reference: `art/unnamed_man_living_room_reference.png`): a warm, firelit cabin room: plank walls, a big stone fireplace with a heavy wooden mantel (candles and books on it), split logs stacked under the hearth, fire irons beside it, a rug and cushions on the floor before it, a tall window with red curtains and rain outside. His **chair** stands facing the fireplace, its high back to the room, so whoever sits in it is hidden until the player walks round it: a tall wingback in dark, glossy brown leather, deep button-tufted back, rolled arms edged with brass studs, a loose seat cushion, short cabriole legs (reference: `art/unnamed_man_chair_reference.png`). (This is the first, normal house; the grief-stage interior replaces it later.) On one wall, a **Toy Gun** hangs in a mounted display, like a trophy fish or an animal head: the player jumps up and right-clicks it to take the gun. On another wall is something to interact with (a piece of furniture or any object) that unlocks the **waypoints** and tells the player how they work. **Open:** its look; whether dying brings you back there. **First version built:**
  - **Where:** on fairly level, dry ground near the world's spawn, in a grassy biome when there's one in reach (never desert, badlands, sand, snow, beach, water, mushroom fields or peaks), never within 20 blocks of lava. No animals in it or within 10 blocks of it.
  - **The opening** (see design.md, The start): a new world starts at sunset with time standing still until the player has talked to the unnamed man; the front door is locked and the stairs past the ground floor barred ("Investigate the sound.") until the player reaches the living room's doorway, where the opening cutscene plays.
  - One in a world, built the first time anyone joins on the dry, fairly level ground nearest the world's spawn.
  - No mobs spawn anywhere in the house or its yard.
  - The outside: a tall spruce-boarded house, three storeys and an attic, with a belvedere on the ridge, a porch, a smoking brick chimney, a picket fence, flower beds, and a tree with a swing out the back.
  - The normal interior:
    - The basement is the child's bedroom, where every player first wakes. It has sky-blue walls, a rug of colour squares, a bed, a toy chest, a desk, shelves of toys, building blocks, pennants on the walls and the Speedy Car on the floor, with the boiler room in one corner.
    - The ground floor has the foyer, the dining room, the kitchen, a WC, and the living room. In the living room his wingback chair faces the lit fireplace, with its back to the room; there are a rug, split logs, fire irons, candles on the mantel, red curtains at a tall window, and the Toy Gun on its trophy mount (right-click to take it).
    - Upstairs are the bathroom, the bedroom and the sewing room (her loom and a dressmaker's dummy); above them the study and the guest room; then the attic's clutter and the belvedere's bench.
  - The world's spawn moves to the house's gate.
  - **To build:** the opening cutscene, the waypoints and their wall object.
- **Waypoints (decided, to build):** players may travel hundreds or thousands of blocks to reach places, and shouldn't have to walk it all again after going home. Unlocked by the object on the house's wall (above). In the **quest book** (or something designed later), two buttons, kept well apart so they can't be mis-clicked: **Return home and remember my spot** (sets a waypoint where the player stands and takes them to the basement) and **Return home** (just takes them there). Each remembered waypoint shows as a **beacon-like beam of light** in the sky; the same part of the quest book has a **manage** list for going back to a waypoint and deleting one (if the beams clutter the sky or one is in the wrong place). **Limits:** at most **5** waypoints; **Overworld only** (none set or used in other dimensions). **Multiplayer (later; solo first):** waypoints are shared between the players; the limit scales with the number of players: 1 player 5, 2 players 7, 3 or more 10 (never more than 10). **Open:** whether the count is of players online now or everyone who has ever joined the world (and what happens to waypoints over the limit when it drops); how travelling to a waypoint works (from the manage list, or from the house).
- **Sandman compound:** an Overworld structure held by Sandmen, based on a **police station**. Breaking into it and taking the portal inside leads to the Torture dimension (Alcatraz), arriving with all your items (see Dimensions). **First version built:** a walled lot (stone brick wall topped with iron bars, lantern posts, the gate in front with a guard booth by it), a parking lot with painted bays, a flagpole; the station is one storey of red brick with stone brick corners, a flat roof behind a parapet and a portico over the door. Inside: the lobby (benches, the front desk), the bullpen (four desks), the chief's office, the armoury, three barred holding cells, and stairs down to a dungeon-like **basement** (deepslate brick, cracked, cobwebs, chains, soul lanterns): barred cells either side of a corridor, an interrogation room, an evidence room of barrels, and at the end the **evidence vault**, behind the **Vault Door** (framed in iron; it can't be broken, blown up or opened by redstone; only the **Vault Key** opens it, and the key isn't used up; the whole vault, walls, floor, ceiling and the iron round the door, is sealed in unbreakable blocks that look like deepslate bricks and iron, so the key is the only way in), with the **portal into Alcatraz** (3x3, a swirl of police-light red and blue) in a crying obsidian frame on its back wall. Four Sandmen are placed with it (at the gate, in the lobby, by the cells, in the basement) and stay; more turn up in its grounds like at outposts. The evidence room's barrels and the vault's barrels and chests hold dust bricks, dustballs, Dust, Salt, piles of berries and berry bushes; one vault chest also holds a book and quill, to become **King's brother's diary**. The Vault Key will be a quest item; for now Sandmen drop it (5%, killed by a player). There is always one within about 1000 blocks of spawn (`/oneoff where`); more are found further out in the same biomes as villages, one every 80 chunks or so (at least 24 apart), only on fairly flat dry ground; each faces a random way. **Open:** whether it should be bigger (a second storey); more guards; what the diary says and which quest gives the key.
- **King's brother's cave:** a cave POI where the player finds King's brother as a Skinwalker (see Characters: King). **First version built:**
  - One in a world, 700–1100 blocks from spawn, under dry land, built when a player first comes near. `/oneoff where` shows where it is.
  - A crack in the ground winds down into a cavern.
  - His camp is there: a bedroll, a cold fire ringed with stones, his pack, the bones of what he ate, blood, cobwebs, and glow lichen to see by.
  - He's there too, a Skinwalker asleep by the fire. He stays put and doesn't leave at sunrise.
  - **Open:** his diary (found in the Sandman compound's vault); what happens when the player arrives; how saving him works.

## Signposts

**Decided:** once the custom village is built, signposts point only to it, never to ordinary villages (until then they point to vanilla villages, as below).


Weathered wooden signposts stand here and there in the wild (after the user's photo of an old footpath sign: a square post of silvered wood with yellow-green lichen, about 3 blocks tall, its arm a block and a half long), on grassy ground (grass, dirt, coarse dirt, podzol) in the Overworld, about one in every 260 chunks (they were far too common at one in 40), and never within 180 blocks of a village (so none stand right by one). Each has **one arm**, pointing to the **nearest village** and carved on both faces with "VILLAGE" and how many blocks away it is (to the nearest 10). For now they point to vanilla villages; once the custom village type exists, they'll point to those instead. A post works out its village once, the first time it's loaded (looking up to 100 chunks away); with no village in reach its arm is blank. Players can also break one (with an axe, it drops itself) and place it, and it finds its village the same way. **Open:** how common they should be; whether they should stand by paths or roads once those exist.

