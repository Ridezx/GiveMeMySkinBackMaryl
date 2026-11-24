# Design: Progress: done so far and still needed

Part of [design.md](../../design.md) (the story, tone and priorities are there).

## Done so far

- **Items:** every item in the list exists with a texture and its recipe or source; the Straw and Toy Gun work, with their animations and effects. Pile of Berries and the sheared sweet berry bush changes added.
- **Blocks:** all blocks, both liquids (with their own animated textures) and the Speedy Car display box.
- **World generation:** Aspiraton blood veins, Veinseep patches, tar pits (swamp and mangrove swamp only).
- **Skinwalker:** model, texture, every animation, and its full behaviour (forms, sleep, hearing, sight, hunting, fleeing, finding its way through tunnels and holes by stooping, creeping or crawling, giving up when there's no way in, knocking on doors, climbing, leaving at sunrise, forest-only night spawning, flat 8 damage, shield breaking, iron golems, death messages).
- **Odie:** model, animations and his whole appearance (summits, being looked at, the wave, leaving, crumbling, the "Careful." flash).
- **Hollow:** model, texture, animations (idle, the trudging walk, twitch, falling apart on death) and the mob (harmless, slow, unmoved by damage, hunted by Sandmen, drops Rotted Pelt); spawn egg only for now.
- **Sandman:** model, animations and full behaviour (spawning, contraband, hunting Skinwalkers and pillagers, the gun, Bleeding), with the Tactical Vest and Tactical Boots it drops.
- **Traders and characters:** Gustav, Walter and Frank trade; Peter, Bjorn, King and Mother exist (no trades yet); all on the villager model with their own textures painted from the user's references. The Talk / Trade / Quest choice and the RPG-style conversation screen (placeholder lines), only one of each in the world, running from danger like villagers, Gustav's levels and Gustav's Quest (Her Favorite Dress), progress shared by all players.
- **Title screen** (Odie tipping his hat, the blood-smear menu) and splash texts.
- **Avolition:** the dimension, its scenery and lighting, the child in his chair (see Dimensions).
- The mod runs on a dedicated server (tested with the built jar on a real Forge server).

## Still needed

**To check in game**
- **Avolition** (`/avolition enter`): the black screen while it loads and the lamps coming on one at a time, the hanging lamps, the Pont du Gard bridges, the gatehouse, the red wall going up and down for ever, the classical statues (their heads slowly turning to follow you, and slowly back once you've passed), the boy's Talk / Finish and taking the jack-in-the-box, the solid platforms, no flickering where the bridges meet them, the falling grey flakes.
- The latest weapon changes: the Straw's loading (the free hand, rising to the mouth only once loaded), faster salt, the Toy Gun's recoil, hip-fire spread and scope toggle.
- The Skinwalker's new tunnel forms (stooping, creeping, the belly drag), giving up on blocked-off players, knocking (kneeling, waiting by the door) and its slower calm wandering.
- The new title screen (Odie, the blood buttons and their hover flow).
- The world loading and saving screens, the portal screens, and the art behind the other menus.
- Odie's "I...I feel watched." and how reliably he finds a summit.
- The Sandman's fix for her see-through texture (her glow is now drawn as light on top), her blinking and narrowed eyes, Skinwalkers running from her, the record points and being sought in the open world.
- The Hollow in game: its look (the cutout holes in its clothes), the walk keeping its feet planted, the twitch, falling apart on death, the shaking Dust Ball death, curling up from salt and getting back up.
- The Sandman: its look in game (the glow, the rifle in its hands at low ready and raised to aim), its animations, spawning in villages and at pillager outposts and mansions, chasing contraband carriers, shooting, Bleeding, the Cloth Strap tourniquet, the Tactical Vest's pockets (B) and protection, the Tactical Boots in Tar.
- The new item textures, the Speedy Car model, and the Nutrinon and Tar textures (and whether flowing liquid still shows a checkered texture).
- The title screen at every GUI scale.
- The traders and characters: the Talk / Trade / Quest buttons and the conversation screen, running from zombies and illagers (and breaking off a trade or conversation to do it), only one of each (a second spawn egg replacing the first), Gustav's levels (the trade screen's progress bar, the new trades at levels 2 and 3) and his quest (the Quest button, the dress, the chat messages), the textures (Peter's and King's eyes were just lowered).

**To build**
- **Hollow:** its natural spawning, around holy places (the Mecca Black Box) once structures exist; its own sounds.
- **Odie:** whether he stays a 3D model.
- **Quests** (see Quests): the unnamed man's main quest and its six subquests (Walter, Gustav, Lucas, Peter, Bjorn, King): what each asks, the rewards, and whether they feed the endings.
- **New characters:** Peter, Bjorn and King (villager model, own textures from references), and Mother, Bjorn's mother (see Other characters). Their textures are done; their quests are still to design (their dialogue is written last).
- **Quest menu:** first version built (the mod's own, since FTB Quests has no Forge 1.21 build): **J** (rebindable: Controls → Quests) opens a dark panel in the mod's colours. Down the left, the main quests with how many of their subquests are done; on the right, the one picked: its description and its subquests, each with its status (not started, in progress, done) and where its character lives (the village's coordinates once they've been found, "not found yet" before); clicking a subquest shows its description at the foot. The server sends the real states each time it opens (shared by all players). Descriptions are placeholders except Gustav's. **To build from here:** whatever the user wants next (e.g. starting the main quest, rewards, quest steps, a Return home button).
- **Dialogue (last, by the user):** every character's lines, written at the end of development. The user also intends to **voice act** the characters (recorded voice lines, like the villagers' sounds), so conversations are heard as well as read. The conversation system is in place (the Talk / Trade / Quest choice, the conversation screen, one dialogue file per character); the current lines are placeholders.
- Where Her Favorite Dress (Gustav), the Aspiraton Drop (the unnamed man) and the Tactical Vest and Boots fit into the quests.
- **Obtainable in survival:** Grape Hugs (no source yet); Heroine, Crank and Speedy Car (Frank only). Waits on structures/loot.
- **Skinwalker extras:** its own sounds (it uses enderman sounds now); behaviour for the leap and ledge-climbing animations; scream, flinch and attack animations in its low forms (stooping, creeping, on its belly); spawn rarity; other variations besides the bald one.
- **Sounds:** the Toy Gun's shot (placeholder pop), the Skinwalker's knock and its voice through the door (placeholders in `assets/horrormod/sounds.json`; the voice is meant to be a "Hello? Are you in there?" recording), ambient sound near tar pits.
- **Art:** Mytoma (placeholder texture); optional Straw loading frames.
- **Title screen:** the Discord and Ko-fi links.
- **Sandman extras:** its own sounds (the shot is the Toy Gun's placeholder pop); the arrest (being 'killed' by one sends you to the Torture dimension instead of dying).
- **Record screen** (idea, not to build yet): a way to see your Sandman record, e.g. a key that opens a screen showing it (how many points, what's on it, how hard you're being sought).
- **Child's Playroom:** the playground, the slide exit; the third-floor boss (in a future update the Heroine doll drops from it instead of being in the house's chests); later the cutscene.
- **Angel:** its natural spawning.
- **Best Warden** (the Torture dimension's boss): model, arena, attacks (the bouncing cowboy hat), once the dimension is built.
- **Avolition:** the way in (after the main story), the child's conversation, the heaven and hell portals (see Endings).
- **Later:** structures, biomes, dimensions (Torture, Child's Playroom, the Hospital), cutscenes, endings, the set-path variant.
