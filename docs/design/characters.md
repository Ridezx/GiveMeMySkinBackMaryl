# Design: Quests, traders and other characters

Part of [design.md](../../design.md) (the story, tone and priorities are there).

## Quests

Quests come in **main quests**, each with its own **subquests**. Starting a main quest starts all of its subquests, and the main quest is finished only once every one of its subquests is done. They're listed in the quest menu (**J**, see Still needed).

- **The unnamed man** (main quest)
  - Walter's Quest
  - Gustav's Quest
  - Lucas's Quest (Frank Lucas: the trader Frank)
  - Peter's Quest
  - Bjorn's Quest (given by Mother, Bjorn's mother)
  - King's Quest

**Built so far:** Gustav's Quest (see Traders: Gustav's levels); it doesn't yet wait for the main quest, which isn't built. **Open:** what the other subquests ask of the player, what the quests reward, and whether the player's choices feed into the three endings. Where Her Favorite Dress (Gustav), the Aspiraton Drop (the unnamed man) and the Tactical Vest and Boots fit into these.

From the earlier design: the player hands items to the unnamed man by tossing them onto the Magic Block, where he takes them, and chooses which items to hand over and which to keep. The current code turns dropped Pelt into Graft on the Magic Block; treat this as placeholder behavior from before this design.

## Traders

Gustav, Walter and Frank are **their own trader mobs** (like the wandering trader), not villager professions. They keep the wandering trader's (villager) model, with their own textures. Right-clicking one brings up the Talk / Trade choice (below). Walter's and Frank's trades are all available from the start, with no levels, each usable 12 times; Gustav has levels (below). Trades restock once per Minecraft day. They never despawn. Each trade gives a few XP orbs.

Every trade adds a point to the player's Sandman record (see the Sandman).

**Only one of each:** there's only ever one Walter, one Gustav, one Frank (and one of every later villager-model character) in the world at a time. The world remembers the living one; a new one (spawn egg, `/summon`, later natural spawning) replaces it (the old one disappears, straight away if it's loaded, otherwise when its area next loads). Once he dies, a new one can come.

**Shared progress:** in multiplayer, the players count as one: trust (Gustav's level) and quests belong to the world, not to each player, so quests are a team effort (one player can work on one quest while another works on another). Kept with the world, so it survives the character dying and coming back.

**Gustav's levels (trust):** Gustav's trades grow with the number of trades the players have made with him. Level 1: he only buys Dust. Level 2 (after 10 trades): Dust Balls and Dust Bricks too. Level 3 (after 40 trades in all): each trade can be made 10 times a day instead of 5, and he trusts the players enough to part with Her Favorite Dress. The trade screen shows his level and a progress bar to the next. Unlocking the dress: at level 3 a **Quest** button comes up next to Talk and Trade. In that conversation (`dialogue/gustav_quest.json`, placeholder lines) he begs for Dust, says he has nothing left to give, but has a dress that belonged to someone he loved; agreeing starts **Gustav's Quest** and adds the dress to his trades (5 Dust Bricks). Buying it completes the quest (all players are told when it starts and when it's done). The dress is then given to the unnamed man: it's a "skin" he wants to try on. **Open:** whether the dress stays in his trades after the quest (it does for now, so a lost dress can be bought again); whether Gustav's Quest should wait until the unnamed man's main quest has started (it doesn't yet, as the main quest isn't built).

**To do (the user):** reorder the traders' trades so they look better in the trade screen.

Like villagers, they run from zombies (and husks, drowned, zombie villagers), illagers, vexes, ravagers and zoglins once one comes close (each at the villager's distance: zombies 8 blocks, pillagers 15, and so on), and panic when hurt. This comes before everything else: a trader being traded with or talked to breaks off and runs. Every villager-model character (the traders, Peter, Bjorn, King and any later ones) behaves this way.

**Talking: the system is in place; the dialogue is written last.** Right-clicking a trader (or any villager-model character) stops him and turns him to face the player, and buttons come up: **Talk**, **Trade** (only for characters with something to trade) and **Quest** (only while that character has a quest for the players, like Gustav at level 3). Trade opens the trades. Talk opens an RPG-style conversation in a box along the bottom of the screen (the trader stays in view above it): he says a line, typed out letter by letter, and the player picks one of up to four responses; each response leads to his next line, and so on until the conversation ends. Each trader's conversation is a file, `assets/horrormod/dialogue/<trader>.json` (format in `client/TraderDialogue.java`). **Dialogue: on the backburner, written last.** The user will write every character's dialogue (through which the player learns about the world) at the end of development. Until then the conversations are placeholders (Walter, Gustav, Gustav's quest and Frank have short stand-in lines; Peter, Bjorn, King and Mother just say "..."). When the dialogue is written it replaces the lines in those files; no code changes are needed.

Status: done (the villager model is their intended look, not a placeholder). Spawn eggs exist.

**Where they live (villages):** the six characters (Gustav, Walter, Frank, Peter, Bjorn, King) live in villages. The first time a player walks into a village it's given some of them, by how many buildings it has: 10 buildings, 1 character; 15, 2; 20, 3; 25, 4; 30, 5; 35 or more, 6. Only characters who haven't been found yet (aren't alive anywhere) are given out; once all six are alive somewhere, new villages get none. Each gets a building of their own and keeps near it (within about 10 blocks). **Peter** only ever lives in the village's church (a village with no church can't have him); **Mother** comes with Bjorn and lives in his building. When one dies, every player is told "<name> died, but he was reincarnated elsewhere..." ("she" for Mother), and they can turn up in the next new village found. Which village each one lives in is remembered for the **quest menu**: once it exists, when a player finds a village with one of the characters in it, its coordinates show up there (to build with the quest menu).

They keep the wandering trader's (villager) model; each gets their own texture, painted from a reference by `art/tools/trader_textures.py`. **Done:** all three: Walter (bald, gold wire-rim glasses, a goatee, a green pinstriped shirt, an open brown jacket, khaki trousers, desert boots), Frank (a wide-brimmed grey fur hat, a long open chinchilla coat over a pale blue pinstriped suit, a silver tie), Gustav (a bleached buzz cut, face tattoos, a nose ring, a black jacket studded and beaded in gold and silver over a black T-shirt).

| Trader | Symbolizes | Trades (player gives → player gets) |
|---|---|---|
| Gustav | Lil Peep | Level 1: 1 Dust → 5 Coal · 1 Dust → 3 Steak. Level 2 adds: 4 Dust Ball → 4 Emerald · 1 Dust Bricks → 5 Emerald. Level 3: each trade 10 a day instead of 5, and once his quest is started, 5 Dust Bricks → Her Favorite Dress (see above) |
| Walter | Walter White | 1 Emerald → 2 Dust · 20 Emerald → 10 Dust Ball · 8 Emerald → 1 Dust Bricks |
| Frank | Frank Lucas | 10 Emerald → Crank · 10 Emerald → Heroine · 10 Emerald → Speedy Car · 10 Iron Ingot → Cloth Strap |

**Balance rule:** Dust, Dust Balls (4 Dust) and Dust Bricks (16 Dust) convert freely by crafting, so compare prices per Dust. Walter charges 0.5 emeralds per Dust on everything; Gustav pays at most ~0.33. Walter must always charge more per Dust than Gustav pays, or players can loop emeralds endlessly.

## Other characters

**Planned change to how they spawn (idea, not to build yet):** a **new village type**, filled with the custom villagers and others, replaces the current spawning in ordinary villages; around the world, **signs** point the player towards the **closest custom village** and say **how many blocks away** it is.

Peter, Bjorn, King and Mother are new characters; Peter, Bjorn and King each have a subquest under the unnamed man (see Quests), and Bjorn's is given by Mother. Like the traders, they use the **wandering trader (villager) model**, each with their own texture painted from a reference (`art/tools/trader_textures.py`). They can be talked to (the same Talk conversations as the traders). **Status:** the mobs exist (spawn eggs, Talk; no Trade button while they have nothing to trade; one of each at a time; they run like villagers), with placeholder conversations (`dialogue/peter.json` etc.; the dialogue is written last, see Traders) and textures from the user's reference photos (Peter's done: dark swept hair, a wide grin, a charcoal pinstriped suit, a pink tie; Bjorn's done: wavy blond hair, a cream sailor suit with a navy collar and neckerchief; King's done: short black curls, a thick moustache, a white shirt and pink paisley tie under an open slate-blue jacket). **Open:** whether any of them trades and how they appear in the world.

| Character | Represents | In the game |
|---|---|---|
| Peter | Peter Popoff, the televangelist who faked hearing messages from God | (to be designed) |
| Bjorn | Björn Andrésen, the boy exploited for someone else's hunger for fame | His mother (**Mother**, below) desperately wants to live through her son's success, and pushes visions of grandeur on him |
| Mother | Bjorn's mother | A minor character: Bjorn's Quest is given by her, not by Bjorn. Same villager model; the mob exists (spawn egg, placeholder conversation, no trades) with her texture (a black bonnet, a blue dress with puffed sleeves and a long skirt, a white apron) |
| King | Rodney King, the face of police brutality. A levelled trader like Gustav (trust shared by all players; level 2 after 10 trades with him, level 3 after 40): levels 1 and 2 have **placeholder** trades for now (bread, coal, iron, leather; to be decided), and at **level 3** he trades the **Meteorite Pickaxe** for 1 Toy Gun. Trading with him doesn't go on the Sandman record | Angry that a Sandman killed his brother, who had turned into a Skinwalker. In the game Skinwalkers seem to be mindless creatures that kill; King offers the other side: a Skinwalker is a person who has lost a way of coping (their skin), not a monster |
