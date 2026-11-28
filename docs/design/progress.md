# Design: Progress: done so far and still needed

Part of [design.md](../../design.md) (the story, tone and priorities are there).

## Done so far

- **Items:** every item in the list exists with a texture and its recipe or source; the Straw and Toy Gun work, with their animations and effects. Pile of Berries and the sheared sweet berry bush changes added.
- **Blocks:** all blocks, both liquids (with their own animated textures) and the Speedy Car display box.
- **World generation:** Aspiraton blood veins, Veinseep patches, tar pits (swamp and mangrove swamp only).
- **Skinwalker:** model, texture, every animation, and its full behaviour (forms, sleep, hearing, sight, hunting, fleeing, finding its way through tunnels and holes by stooping, creeping or crawling, giving up when there's no way in, knocking on doors, climbing, leaving at sunrise, forest-only night spawning, flat 8 damage, shield breaking, iron golems, death messages).
- **Odie:** finished (stays a 3D model, no more changes): model, animations and his whole appearance (summits, being looked at, the wave, leaving, crumbling, the "Careful." flash).
- **Hollow:** model, texture, animations (idle, the trudging walk, twitch, falling apart on death) and the mob (harmless, slow, unmoved by damage, hunted by Sandmen, drops Rotted Pelt); spawns naturally only in holy places (the Mecca Black Box).
- **Sandman:** model, animations and full behaviour (spawning, contraband, hunting Skinwalkers and pillagers, the gun, Bleeding), with the Tactical Vest and Tactical Boots it drops.
- **Traders and characters:** Gustav, Walter and Frank trade; Peter, Bjorn, King and Mother exist (no trades yet); all on the villager model with their own textures painted from the user's references. The Talk / Trade / Quest choice and the RPG-style conversation screen (placeholder lines), only one of each in the world, running from danger like villagers, Gustav's levels and Gustav's Quest (Her Favorite Dress), progress shared by all players.
- **Title screen** (Odie tipping his hat, the blood-smear menu) and splash texts.
- **Avolition:** the dimension, its scenery and lighting, the child in his chair (see Dimensions).
- The mod runs on a dedicated server (tested with the built jar on a real Forge server).

## Still needed

**To check in game**
- **Since the last test** (use a new world; the house, the village and the cave are only made once in a world, so they need fresh ground):
  - **The unnamed man's house:**
    - Join a new world: you should wake in the basement bedroom, with the house on dry land near spawn.
    - Fixed from your walkthrough:
      - the stairs now meet each floor without a jump, with a wall between the flights and rails at the openings;
      - chairs and benches face the right way;
      - the boiler-room lantern hangs from the ceiling and the furnace faces the room;
      - the basement is dimmer and lit by candles, and looks worn (bare stone patches, a pipe, cobwebs, a toy train track);
      - the Toy Gun's mount is nearly two blocks wide, with the gun at life size;
      - the kitchen sink is in the counter;
      - the beds are against the walls;
      - the wardrobe has doors;
      - the bathroom is tiled, with a mirror and a towel;
      - the small first-floor room is a laundry and linen room;
      - the third-floor landing is cleared;
      - the attic lantern sits on a box;
      - no mobs spawn in the house;
      - every room has more in it.
    - Walk through both versions: `/unnamedhouse grief` and `/unnamedhouse normal`. In the normal house, check the living room, the chair, and taking the Toy Gun from its mount. In the grief version, check the dark hollow shell and going down through the five floors.
    - `/unnamedhouse tp` takes you back to the basement.
  - **The custom village:** always on dry land now. Use `/oneoff where` to find it (`/locate` can't), or `/oneoff build custom_village` to build it straight away. It's empty of characters for now; they still live in ordinary villages.
  - **King's brother's cave:** found the same way (`/oneoff where`).
  - **A bus:** much more common now (`/locate structure horrormod:bus`). Check the model, walking in, the double-decker's stairs and the dead Skinwalkers.
  - **Always near spawn now:** the custom village, King's brother's cave, a Mecca Black Box and a Sandman compound are each within about 1000 blocks of spawn on dry land, whatever the seed. `/oneoff where` lists where they are.
  - **The Best Warden's arena:** in Alcatraz (`/torture enter`), go to the portal in the warden's house in the yard; then walk back out through the exit at the end of the tunnel.
  - **The Sandman compound:** it's rarer now; check the evidence loot, the Vault Door and Vault Key (`/give @s horrormod:vault_key`) and the sealed vault.
  - **Fixed in every structure built in code:** blocks that face a way now face the right way. This includes the compound's stairs, which faced backwards before. Beds and wall banners no longer break.
  - **Also from before:** Familial Bonding, the quest book top to bottom, the creative tab names.
- **Avolition** (`/avolition enter`): the Heroine statues in their new worn marble (no lines, no black holes in her chest and arm) and their heads slowly turning to follow you, and slowly back once you've passed; arriving (the first lamp on straight away, the rest a second later); the portals: walking into the gatehouse's portal (to Hell) and through the doorway of light (to Heaven), each an empty world with one block of wool, and `/avolitionhell enter|leave`, `/avolitionheaven enter|leave`; leaving puts you back on the landing before the portal.
- **Talking to a character:** the new buttons (Talk, Trade, Quest, Close, one above the other in the main menu's blood-smear look, flowing under the pointer) and the conversation as subtitles (no boxes; his line centred, your answers under it).
- **Signposts:** finding them in the wild in new chunks, the arm pointing to the custom village (in the Overworld; elsewhere the nearest village) with "VILLAGE" and the distance carved on it, the look (weathered wood, lichen), placing one and breaking it with an axe.
- The Skinwalker's new tunnel forms (stooping, creeping, the belly drag), giving up on blocked-off players, knocking (kneeling, waiting by the door) and its slower calm wandering.
- The Sandman's fix for her see-through texture (her glow drawn as light on top), and her blinking and narrowed eyes. (Skinwalkers running from her, and the record points and being sought in the open world, work.)
- The Sandman: its look in game (the glow, the rifle in its hands at low ready and raised to aim), its animations, spawning in villages and at pillager outposts and mansions, chasing contraband carriers, shooting, Bleeding, the Cloth Strap tourniquet, the Tactical Vest's pockets (B) and protection, the Tactical Boots in Tar.
- The new item textures.
- The world loading and saving screens, and the art behind the other menus.

**New since the last commit (2026-11-27 and 28), to check in game.** The house, the near-spawn places, the opening, the sunset and the biome only happen in a **new world**. `/unnamedhouse normal` rebuilds the house's inside in an old one (losing what he's been given).

*The opening and the house*
- A new world starts at **sunset**, the sun just above the horizon, and **time stands still** until you've talked to the unnamed man (for now: right-click him; later, the opening cutscene and your first talk). Sleeping doesn't skip it.
- You wake in the basement. The **front door is locked** ("It won't open.") and can't be broken, and an **invisible barrier** bars the stairs up from the ground floor ("Investigate the sound."), until you step into the **living room's doorway**, where the opening cutscene will play (not made yet: for now reaching it just unlocks them).
- The house goes in a **grassy biome** (no desert, badlands, sand, snow, beach, water, mushroom fields or peaks) if there's one within a few hundred blocks, on fairly level dry ground, never within 20 blocks of lava, with a level ring round its gate.
- **No animals** in the house or within 10 blocks of it (taken away quietly when it's built, and any that wander in later; none spawn there). Named, leashed and tamed ones are left alone.
- **The basement:** lit by candles, each a little brighter than a candle (an invisible light above it), and the boiler room's dim lantern (light 9); candles on the little birch table by the stairs.
- **Rooms fixed from the walkthroughs:** a walkable dining room, joined-up stair rails, carpet tiles in the bathroom and WC, the study redesigned (desk in the middle, a reading corner, the lectern), cobwebs in clusters up in the attic, no stray plants or building blocks.
- **The Toy Gun on its mount** lies level; crouch and right-click the empty mount, or an empty item frame (it shows small, as in the inventory), to hang the gun back up. Right-click with the gun opens any storage you look at instead of zooming.
- **The loading screen** names each place as it's built (POI.home, POI.vil, POI.mine, POI.faith, POI.solitude) and counts through every part of it ("part/parts   done/total"), so a slow computer never looks frozen.

*The unnamed man*
- A smooth, realistic body, not cubes, about 18% bigger than at first: **every big muscle its own piece** after the anatomy charts (fibres along it, white tendons at its ends, dark gaps between), his trousers and belt soaked dark, the leg muscles showing through them.
- **His head and neck** carved like the Avolition statues' heads: a bald man's skull with the skin gone (broad cranium, hard brow ledge, cheekbones and the hollows under them, a square jaw and chin), deep sockets with his lidless eyes, the hole where his nose was, a lipless mouth round the teeth; the statue's sculpted ear, skinned red; a short neck growing out from under the jaw; the top of his head raw muscle.
- **Slumped** in pain: slid forward, back against the chair, head hanging and lolling, eyes turned up at you (the Kubrick stare); arms a man's length, hanging inside the chair's arms, hands on his thighs; shorter legs, feet just off the carpet.
- **His eyes** follow you, both together (no squint).
- **He's solid** (you can't walk through his legs) and can't be hurt or killed by players.
- **The Magic Block** is a red table stand on his right, the candle stand on his left. Put an item on it and he leans forward out of his chair and reaches over, one smooth movement (hand up off his thigh, over the chair's arm, elbow out, down to the table), checked never to pass through the chair. Then: **quest items** he keeps; the **orange tulip** he keeps, +1 ending point (once each); **anything else** he throws back at you for 2 hearts. Each with a line (placeholder text).
- **His chair:** a block and a quarter wide and deep, two blocks high, shallower wings set back by the back, his blood soaked into the seat and the inside of the back.
- **The viewer:** https://claude.ai/artifact/TaSKeTNXVgwsPSgjJZqTdd turns him round in a browser (at rest and reaching), without starting the game.

*The world and its places*
- **Tar** sucks you in: no swimming or jumping up through it, a slow pull down, wading out only at its edge; after 7 seconds it hurts (a heart every 2 seconds) while the screen's edges close in brown-black. Tactical Boots: unaffected.
- **The mod's places** (near spawn and further out) are kept clear of animals (the Mecca's cows) and stray sticks, seeds, saplings and apples; animals don't spawn in them.
- **The custom village** is on one level, its streets meeting every plot flush, trees cleared from its ground; **signposts** in the Overworld point to it.
- **Maps:** every cartographer sells a map to each place (the house, the village, the cave, the near-spawn Mecca and Sandman compound, the nearest bus).
- **The bus** rides on its wheels with no gap under it; its doors are real openings with a step.
- **King's brother's cave:** a heap of mossy boulders round the crack with a skull on a stake; he sleeps, waking only at sunrise and sunset to rock and cry (placeholder sound); only footsteps or blocks placed or broken within 15 blocks wake him.
- **`/overworld`** (operators): back to the Overworld from anywhere, to your bed or the world's spawn.

**To build**
- **The opening (decided, see design.md, The start):** the first quest (go to your room and sleep; in the morning the journey starts, time running from then); the first cutscene (a short film: the boy, the Speedy Car and his imaginary friend; "it's going to get better", "I know"), the arguing that sends the player upstairs, the second cutscene (Maryl skinning the unnamed man), and his first order. How to play a video over the game is to work out.
- **The imaginary friend (idea, see design.md):** summoned with a fake phone; hints and help; appears in quest lines; the bodies under the house; the reveal at the end.
- **The orange tulip's lore:** the piece, found in the game, that says it's his favourite flower.
- **On hold:** the quest stories and all dialogue (the other characters' storylines aren't written). **Sound design is last.**
- **The custom village:** first version built (see World). Still to do: moving the characters in (the signposts already point to it), and no building or breaking within 2 blocks of a quest item, once quest items exist.
- **The unnamed man's house:** first version built, both interiors and the start in the basement (see World). Still to do: the opening cutscene, the waypoints' wall object, how the change to the grief version happens (a cutscene, or the world reloading with the player at the front), the Depression cutscene, and the unnamed man in the grief floors.
- **Bus:** first version built (the three kinds, standing alone); **roads** between villages (to decide). **King's brother's cave:** first version built; what happens there is still to design.
- **Waypoints** (see World): Return home (and remember my spot), beams in the sky, a manage list, at most 5 (more with more players, up to 10), Overworld only.
- **Walter:** his trading locked until a level or a task later in the story.
- **Frank:** take the Crank and the Heroine out of his trades (the Crank only comes from Avolition's stand).
- **Quests** (see Quests): the unnamed man's main quest and its six subquests (Walter, Gustav, Lucas, Peter, Familial Bonding, King): what each asks, the rewards, and whether they feed the endings.
- **New characters:** Peter, Bjorn and King (villager model, own textures from references), and Mother, Bjorn's mother (see Other characters). Their textures are done; their quests are still to design (their dialogue is written last).
- **Quest book:** built (J: FTB-style sidebar, The Unnamed Man, Subjects, About & Info, the quest map, the Start button). **To build from here:** rewards, quest steps, the About & Info text (the user's).
- **Dialogue (last, by the user):** every character's lines, written at the end of development. The user also intends to **voice act** the characters (recorded voice lines, like the villagers' sounds), so conversations are heard as well as read. The conversation system is in place (the Talk / Trade / Quest choice, the conversation screen, one dialogue file per character); the current lines are placeholders.
- Where Her Favorite Dress (Gustav), the Aspiraton Drop (the unnamed man) and the Tactical Vest and Boots fit into the quests.
- **Obtainable in survival:** the Heroine doll (a chest in the Playroom); Grape Hugs and the Speedy Car (where: not decided).
- **Skinwalker extras:** its own sounds (it uses enderman sounds now); behaviour for the leap and ledge-climbing animations; scream, flinch and attack animations in its low forms (stooping, creeping, on its belly); spawn rarity; other variations besides the bald one.
- **Sounds (last of all):** the Toy Gun's shot (placeholder pop), the Skinwalker's knock and its voice through the door (placeholders in `assets/horrormod/sounds.json`; the voice is meant to be a "Hello? Are you in there?" recording), ambient sound near tar pits.
- **Art:** Mytoma (placeholder texture); optional Straw loading frames.
- **Title screen:** the Discord and Ko-fi links.
- **Sandman extras:** its own sounds (the shot is the Toy Gun's placeholder pop); the arrest (being 'killed' by one sends you to the Torture dimension instead of dying).
- **Record screen** (idea, not to build yet): a way to see your Sandman record, e.g. a key that opens a screen showing it (how many points, what's on it, how hard you're being sought).
- **Child's Playroom:** the playground, the slide exit; later update: the third-floor doll boss (dropping the Heroine doll); later the cutscene.
- **Angel:** its natural spawning, at random about 35 minutes into the game.
- **Best Warden** (the Torture dimension's boss): model, attacks (the bouncing cowboy hat). His arena is built (first version), as is the portal to it; how players reach the portal is to decide.
- **The final chapter** (design.md): the grief-stage house, the Tar-floored Depression room where the unnamed man stands and touches the player.
- **Avolition:** the way in (from the Depression room), the child's conversation; what's past its portals: Heaven (the Hospital: visitors' section, guided halls, the poker game room, Maryl arriving) and Hell (the boss fight with the unnamed man as a Skinwalker, then Maryl's conversation), empty worlds for now.
- **Later:** structures, biomes, dimensions (Torture, Child's Playroom, the Hospital), cutscenes, endings, the set-path variant.
