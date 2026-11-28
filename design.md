# Design: Give Me Back My Skin, Maryl

This is the source of truth for what the mod should be. If code and this doc disagree, ask which one is right; don't silently "fix" either. Items marked **Open** are undecided: ask, don't invent.

## Theme and tone

The mod is about substance abuse and recovery. **Skin** is a person's way of coping with the world: it can protect you well or badly, and not every skin works for every person. Losing your skin means being exposed, so even a loving touch hurts. People who are struggling push others away out of shame, or out of fear that their substance will be taken away and things will hurt more. At its core, the story is about **needing to talk to someone**, and about recovery being slow rather than an overnight miracle.

Tone:
- Psychological dread, body horror, entity horror.
- Jump scares are **very scarce**.
- **No comedy.** Every name, tooltip and piece of text should stay serious.

The drug references are deliberate and handled as symbolism: they're never glamorized and never played for laughs. Any new text written for the mod (tooltips, messages, names) must match this tone.

## Story

An unnamed man is the only one who speaks. Maryl's responses are implied (shown in parentheses).

> Give me my skin back, Maryl.
> I feel…
> I feel… exposed.
> *(Maryl smiles)*
> You shouldn't smile, Maryl. I know you only mean the best, but…
> *(Maryl reaches out)*
> No…don't touch.
> I don't know if it will hurt.
> I can only think it would.
> *("Take your time.")*
> You tell me you will wait?
> Until when? When you give me back my skin?
> *(Unknown response: could be affirmative or not answered)*
> …
> …
> …
> Could you at least look away?
> I'm indecent.
> *(Unknown response: could look away, could stay staring)*
> …
> …
> …
> Maryl, if I said I'm sorry, would you give me back my skin?
> *("Would you mean it?")*
> Yes, I would mean it.
> I just want…my skin.
> *("I…don't know")*
> I'm sorry, Maryl. I won't hide again, just…
> Give me my skin.
> …
> *(Maryl gives him some skin.)*
> This isn't my skin, Maryl.
> You've lied to me.
> WHERE IS MY SKIN, MARYL!
> *(Maryl brings his skin to her mouth.)*
> No…you can't...
> THAT'S MY SKIN, MARYL!
> PLEASE, I BEG… I BEG.
> Don't eat my skin. I need it.
> *(Maryl takes a giant bite of skin.)*
> …
> The tears, they burn my…my…
> I do not know what they burn, but I feel it.
> I feel a tingling.
> It burns…warm?

### What each part means

1. **"Give me my skin back… You shouldn't smile."** His first attempt to give up his skin (the substance), which amounts to quitting cold turkey. Withdrawal hasn't hit yet, but he knows it's coming. Maryl smiles because him being without drugs right now looks like progress to her, ignoring that cold turkey will only make it worse.
2. **"No…don't touch."** Maryl reaches out, both to embrace him and to touch his heart and give him strength. He fears it will hurt, and that he'll scare her away. He needs time, not an impossible overnight recovery.
3. **"Take your time." / "Until when?"** How long Maryl will wait is ambiguous, and that is his fear: how long is too long? Her unspoken answer has three readings, and **these define the three endings**:
   - "As long as you need" → **good ending**
   - "As long as I can" → **ambiguous ending** (on the backburner: not in the first version)
   - "Right now" → **bad ending**
4. **"If I said I'm sorry…"** Bargaining. He wants his old, "working" skin back, but that's the wrong answer: the old skin would make things worse. He needs to shed the skin that doesn't work and find new skin.
5. **"This isn't my skin."** Maryl gives him a piece of *her* skin: what works for her should work for him, right? No. It stands for broken promises and broken trust, and it blends into anger. (The grief stages are intentionally out of order.)
6. **"Don't eat my skin."** The horror beat. Maryl biting the skin has two readings: (1) she destroys his skin so he can't go back, or (2) she starts taking the drug herself and falls into the same pit.
7. **"It burns…warm?"** Either way he feels warmth. In reading 1, depression gives way to acceptance. In reading 2, he's happy to share his skin with the woman he loves, even though it does them no good.

## What skin means (the core idea)

- **Skin is a coping mechanism.** Things of sentimental value, and the habits people lean on to get through, are personified as skin. Gustav's skin is Her Favorite Dress: he's so far gone in the drug and the game that he'll give it up for a quick fix.
- **Skinwalkers** are people whose own skin (their coping mechanism) has stopped working; they try to steal yours to see if it helps them, which is why they try to rip your skin off.
- **The unnamed man** is skinless (Maryl tore his off in the opening) but **not yet a Skinwalker**.
- **The player** is his son, a child. They collect the side characters' sentimental items (their "skin") and give them to the unnamed man, who tries to use each as his own coping mechanism. **Completing a side character's quest = getting their item and giving it to him.** How the player does with each side character, and which items they bring him, decides the **heaven or hell ending** (see Ending points under The jack-in-the-box).


- Two variants are planned: **open world** (building this first) and **set path**.
- Core mod first; cutscenes and dimensions are later and acknowledged as ambitious.
- All entities are normal mobs. **Open:** a boss (none decided yet).
- **Decided:** two endings in the first version (heaven and hell; the ambiguous one later). ( how the player did with the side characters and the items they brought the unnamed man decide heaven or hell; see What skin means.)

## The rest of the design

Each area has its own file in [docs/design/](docs/design/). Read only the one for what you are working on:

- [Items](docs/design/items.md)
- [Blocks](docs/design/blocks.md)
- [Quests, traders and other characters](docs/design/characters.md)
- [World generation and structures](docs/design/world.md)
- Dimensions: [Alcatraz (the Torture dimension)](docs/design/alcatraz.md), [Child's Playroom](docs/design/playroom.md), [Avolition (the ending dimension)](docs/design/avolition.md)
- [Title screen](docs/design/title_screen.md)
- [Progress: done so far and still needed](docs/design/progress.md)

## The final chapter and the endings

**Two endings for the first version:** heaven (good) and hell (bad). The ambiguous ending (the Story's "As long as I can") is on the backburner.

**The final chapter** starts once every side character's quest line is done and the house has changed into its grief-stage interior (the Dilapidated Building; see The start):
1. The player goes through the floors. Near the end, in **Depression**, the unnamed man sits in his chair in an open, empty room, its floor covered in **Tar** the player has to wade through to reach him.
2. After a short conversation he **stands up and moves for the first time in the game**, reaches out and touches the player, says a line (**to write**), and the player is sent to **Avolition**.
3. In Avolition the lights come on slowly and the player meets the **boy on the throne: the unnamed man as a child** (purity, innocence; he too was once a child like the player, which is why so many of the items are children's toys). The heaven route is to the left, the hell route to the right. After a conversation with him (**to write**) the player takes the jack-in-the-box and winds it, and it shows which ending they earned (see below).
4. **Heaven:** the player walks the **long** path to the doorway of light: healing is a longer, harder road than going to hell. **Hell:** the bad-ending sequence below, chased into the portal by the unnamed man as a Skinwalker.

**The son reveal:** the player is the unnamed man's son (their bedroom, or playroom, is the basement where they start). Nobody in the game says so; it's only vaguely hinted at the start, so over the playthrough it's forgotten, and on the hell route the unnamed man saying "I'm sorry, son" (and "My boy...") lands as a shock that shows how bad things are.

- **Heaven (the Hospital dimension):** the player arrives in the **visitors' section** of a hospital for people who struggle (a mental hospital, or one like it). They walk the halls; every room that's open or off the way is blocked by the same glass-like barrier as Avolition's hell-route walls, guiding them to the **game room**, where all the characters they met through the playthrough sit round a table **playing poker, laughing and having fun**. At the end **Maryl comes to the hospital** and sees them having fun: **the family is reunited**. The happy ending.
- **Hell:** after the chase, the player fights **the unnamed man in Skinwalker form** as the final boss (in the Hell dimension). After defeating him, a **conversation with Maryl**, who speaks of him in the **past tense**: he has died. She has believed all game that he was irredeemable, and on this route the player has come to the same conclusion. (Earlier draft of her final line: "I guess you think there's no hope for them as well. The human body and mind is simply too frail.")
- **Built so far:** both portals work and lead to their own dimension, Heaven (`horrormod:avolition_heaven`, the Hospital to come) and Hell (`horrormod:avolition_hell`, a boss area to come), each an empty world with one block of wool to stand on (white, red) until their content is made.
- **Open:** the Hospital's layout; the boss fight; Maryl's conversation; the unnamed man's line in Depression.

### The jack-in-the-box and the choice (idea)

- The cushion on its stand beside the boy's throne is replaced by a **small jack-in-the-box**. The player **talks to the box**, then **picks it up**; an **animation** plays of them **winding it up**.
- What happens next depends on **how they played the mod**: they get either the **good** or the **bad** ending. **One of the two ways** (the long path to heaven, or the short path to hell) **crumbles away**, forcing the player down the way that reflects how they played.
- **Ending points:** finishing a side character's quest gives the player a good or a bad result by how their story played out (see Characters: how a quest is judged), and **each character's quest has its own weight**: Frank's the lightest, King's the heaviest (the others in between, **open**). The weighted total decides the ending: above 0 the good ending, otherwise the bad one. (Built for now as +1 / -1 a quest.) Kept per player (through death). For testing: `/endingpoints positive`, `/endingpoints negative`, `/endingpoints` (shows them); `/jackbox reset` puts the box back on its stand. **Open:** which quests give points and for what; what a total of exactly 0 should mean (the bad ending for now).
- **Winding it (built):** picking the box up from its stand gives the player the Crank (the jack-in-the-box) straight away (it's used up when it pops; the wheel turns clockwise only; the tune stays the same to the end, so the evil one is a true jumpscare). It's a 3D box held in the right hand. Using it, the left hand comes across the screen and turns the box's crank while the player turns a handle round a wheel on the screen; the tune plays, a note every quarter turn, and after 5 to 11 seconds of turning (different each go) the lid flies open and the jack pops out in 3D, in the hand: **happy** for the good ending (a grinning jester bouncing on his spring, a burst of colour, a bright chime), **evil** for the bad one (the tune sags out of tune first, then a dead-eyed grinning jester shoots up and swells towards you, the screen shaking and flushing red, a curse sounding). It doesn't end the game. Escape before it pops puts it down unwound.
- **The bad ending, in order** (the user's sequence; what's built so far marked):
  1. The evil jack pops (built). From that moment the heaven path and the path in from the start are walled off where they leave the plaza (wide and high, so nobody can jump round or over): invisible until a player is right at one (within a block or so), when it shows as a red hologram, after Detroit: Become Human's: a faint red haze and grid, a red plate with "LIVE WITH YOUR ACTIONS" glowing on it, hazard stripes under it, flickering and glitching (built). Falling off or being caught from then on puts the player back on the plaza, not at the start. If the jack pops while the player is out on the heaven bridge or its landing, they're put back on the plaza, facing the throne (built; only there).
  2. The unnamed man sighs and says: "I always knew that if I stayed complacent, I'd become irredeemable. But to put you through that..." (built, as a subtitle; the sigh is for the voice acting)
  3. A new line: "I knew I should've been better. Your mother always beat that into me..." (built)
  4. Another line, on the verge of tears: "I'm so sorry. I'm so fucking sorry. My boy... I love you, I always will." (built)
  5. He begins to cry as he keeps chanting "I'm sorry"; his voice distorts as he says it until it sounds like the Skinwalkers. (Built as subtitles: "I'm sorry..." eight times, the words shaking more each time, going red, letters breaking apart. To come: the crying and the voice itself, with the voice acting.)
  6. The heaven gate crumbles, leaving the hell gate as the only way out, starting with the first "I'm sorry". (Built: over about 10 seconds; the whole heaven side, the long path, its landing, the doorway and the angels on it, breaks into stones and falls into the void, stretch by stretch from the doorway back towards the plaza, over about 5 seconds, with a crash and stone bursting from the doorway; its ground goes with it, so anyone still on it falls; it stays gone. The hanging lamps over it fall too, a few seconds after their stretch, as the light there goes out: their chains snap and each drops into the void whole, as it hung; as each piece breaks a warm light flares where it stood and fades over a few seconds; everything comes apart from its own surface (pieces where its stone was, with its own colour and light, loosening from the top down, a statue over about 4 seconds), so the whole fall can be seen. The Heroines and guardians crumble with it, keeping their shape to the last: when the crumbling reaches its stretch, each comes away a band at a time from the top down (a Heroine's head first), each band breaking into small stones of its own stone (marble, the guardians' darker grey) and falling into the void, while what's below stays as it stood.)
  7. Once it has all fallen (and the chant is over), lightning strikes the throne and the unnamed man transforms into a Skinwalker. (Built as a swap, with the lightning only seen and heard: the boy is gone and a Skinwalker stands by the throne. To come: the transformation itself, his model and animations.)
  8. A single word in red at the bottom middle of the screen: "run" (built).
  9. The Skinwalker screams and chases the player (built: the mod's Skinwalker, hunting them; it's kept on the player, and if it ever goes over an edge it's put back by the throne).
  10. The player has to run into the gatehouse's portal, to the hell dimension, where they fight the unnamed man as the final boss. (The portal is built; Hell is an empty world with one block of red wool until the boss fight is made.)
  - **Edge cases (open):** if the player is caught (they didn't reach the portal) or falls off a path, it mustn't kill them, but it can't go on as if nothing happened. **For now (placeholder):** the Skinwalker can't hurt anyone in Avolition; being caught, or falling off, fades the screen and puts the player back at the start of the path, the Skinwalker back by the throne, hunting them again after a few seconds. **Ideas to choose from:** (a) a checkpoint: the chase restarts from the plaza with the Skinwalker a few seconds behind (close to the placeholder); (b) a "save" made the moment the jack pops (the player's inventory, place, ending points, the box's state), loaded when they're caught, so the whole sequence plays again from the pop; (c) caught means captured: a short scene (the screen goes black, his voice), then the player wakes at the start of Avolition with the gate already crumbled and only the chase left; (d) a limited number of tries before something worse happens. **Open:** which; and whether the sequence should play again from the start or from the chase.
  - **The good ending:** the heaven route (see The final chapter and the endings above).
  - For testing: `/avolitionfinale start` (the bad ending begins now, for you), `/avolitionfinale reset` (the heaven side back, the boy back, no Skinwalker), `/avolitionreset` (all of Avolition as it was the first time: also the jack-in-the-box back on its stand, locked, and everyone sees it light up again).
- **Built so far:** the jack-in-the-box on the stand; right-clicking **the boy** opens a screen with a placeholder **Talk** button and a gold **Finish** button; Finish unlocks picking the box up (shared by all players), and right-clicking the box then gives the player the Crank item (the mod's jack-in-the-box); before that the box can't be taken. **Open:** whether it should be its own item rather than Crank; the conversation; the winding animation; how "how they played" is measured; the crumbling.

## The start: the unnamed man's house (first version built)

- Every player first spawns in the **basement of the unnamed man's house** (only ever one), where the story starts: it's the child's bedroom, or playroom. **Two versions of the house:** at first it's an ordinary, normal house, because the player is a child, his son, who sees the world in a brighter light and doesn't notice or know the bad things. Once **every side character's quest line is complete**, the house's interior changes completely into the **Dilapidated Building** (its floors the stages of grief); the outside stays exactly the same. Details of the house and the waypoints in [World](docs/design/world.md).
- **The opening** (the order is under "How the game opens", below): the player wakes in the basement at **sunset**, time standing still, the front door locked and the stairs up past the ground floor barred ("Investigate the sound."). In the living room's doorway the cutscene plays: Maryl and the unnamed man fight (the Story above), ending with Maryl **physically ripping his skin off him**; he screams in agony and Maryl storms out of the house. Then the player goes to the chair and sees him: the unnamed man, a creature that looks made only of muscle, his skin ripped off. He stays in that chair for the whole game. **His look** (reference: `art/unnamed_man_reference.png`, a bandaged face from the game Mouthwashing, used only as inspiration for the mood; he must be our own design, not a copy of that character): a bald man skinned: raw, glistening red muscle over a human skull, both eyes in, wide, lidless and staring; teeth bared in a lipless grimace; the hole where his nose was; human ears, skinned; darker, wetter red in the creases. He's still in the clothes he wore (his trousers and belt), and his blood has soaked into the chair. **Built** (first version, 2026-11-27): not a GeckoLib box model but a smooth, realistic mesh with a painted skin (the user's style reference: `art/reference/unnamed_man_style.mp4`, kept out of git), big and with a full human build, every big muscle its own piece after the user's anatomy charts, the head carved the way the Avolition statues' heads were. He's slumped in pain, too hurt to sit up, head hanging, eyes turned up at the player (a Kubrick stare), hands on his thighs. His eyes follow the player; nothing else moves, except to reach over and take what the player puts on the Magic Block, the red table beside his chair (see [docs/code/unnamed_man.md](docs/code/unnamed_man.md)). **Next:** the deformities the user will add to make him more unsettling.

- **How the game opens (decided 2026-11-27, the user's plan; to build):**
  1. **The first cutscene (a short video):** the player first loads in to a short film, made in Blender if need be and played as a screen over the game. The little boy plays with the Speedy Car. An apparition, his **imaginary friend**, appears and sits down with him. Their talk starts basic and unassuming: is he having fun, what's he going to do today. After a while the friend hugs him and says, ominously, that **it's going to get better**. The boy, dismissive, just answers: "I know."
  2. The talk is broken off by the **sound of arguing** upstairs, which tells the player to go up (they've woken in the basement). Until the cutscene, the front door is locked and the stairs past the ground floor are barred ("Investigate the sound.").
  3. Once they're in the living room's doorway, **the second cutscene** plays (built: the doorway unlocks the front door and the stairs; the cutscene itself is to make): Maryl and the unnamed man argue, and it ends with Maryl ripping his skin off.
  4. Then the player can go to the chair and see who's sitting in it: the unnamed man, skinned. They talk, and he gives the **first order: bring him back his skin**. The quest line starts. Time, stood still at sunset since the player woke, starts to run (built: for now right-clicking him starts it).
  5. **The first quest:** go back down to their room (the basement) and sleep. Once it's morning, the journey starts, beginning inside the house.
  6. The player leaves the house for the custom village and does every side character's quests. Once they're all done (and the ending points are counted), they go to **Avolition** to have their fate decided.
- **The imaginary friend (idea, to build):** the child's coping mechanism, his "skin" (see What skin means), and a companion through the whole game, like the companion in the Verity mod, or the way Johnny Silverhand is with the player in Cyberpunk 2077 (as a way of working; our own character).
  - The player summons the friend with a **fake phone** (the object may change), and they appear as an apparition in front of the player's eyes. From the very start it's obvious they aren't real: nobody else sees or notices them.
  - They give hints, can be asked what to do next, and appear by themselves at certain events in the quest lines. The user means to give them as much character as possible: an alternate personality.
  - **The first clue:** while the player is talking to one of the village characters, the friend walks round that character's house and says there are **bodies under the house**, looking somewhere the player can't see from where they are. It's the first hint that the friend isn't imaginary: it's a real being, separate from the child, that can make itself invisible.
  - **The reveal, at the very end:** the player still thinks it's an imaginary friend, and it tells them it was never their friend. It was **feeding on the child's happiness and purity** as the dread of everything he saw slowly wore them away. It proves it: "Remember when I found the bodies under that house? You couldn't have seen them from where you were, but I did. How do you plan to explain that?"
  - **Open:** whether the friend is purely evil.

## Cutscenes (later)

- **Sandman:** a Skinwalker finds skin, dust flies out of him, and the Sandman shows up just as he finds salvation. "Sorry, kid…I just can't go back." The Skinwalker tries to run and is ripped apart in front of the player. The Sandman then turns on the player as "associated."

## Platforms and versions

**Requirement:** the mod must run on **Fabric, Forge and NeoForge**, and on **as many Minecraft versions as possible**. If supporting many versions is easy, wait until the mod is finished and then bring it to the other versions; if it's hard, pick the versions that matter most. The three loaders are not optional.

**Where it stands:** the mod is written for Forge 1.21 only (see CLAUDE.md). Assessment (2026-11):
- **Three loaders: a big one-time restructuring, worth doing early.** The mod becomes a "multi-loader" project: most of the code moves into a shared part, and each loader gets a thin layer of its own (with a library such as Architectury, or a multi-loader template without one). Nearly every file is touched, because the Forge-only parts are everywhere: registering things (`DeferredRegister`), the Forge event bus (the many `@SubscribeEvent` handlers: rules, spawning, rendering, screens), networking, the biome modifiers and global loot modifiers, the client rendering hooks. GeckoLib is available for all three loaders. The longer the mod grows on Forge alone, the bigger this job gets.
- **Many versions: hard.** Minecraft changes its internals with almost every version (item data, rendering, models, registries, world generation), so each extra version is close to a port of its own, and each one has to be tested and kept up to date. Tools (e.g. Stonecutter) let one codebase build for several versions with version-specific pieces marked inside it, which helps, but the work per version stays real. So: choose a few versions that modpacks actually use.
- **Open:** which versions (one or two that modpacks use most, decided when it's time); when to do the multi-loader restructuring (best before much more is built); whether to stay on exactly 1.21 or move to the version modpacks settle on.

## Priorities

**For now (2026-11):** the quest stories and the dialogue are on hold; the other characters' storylines aren't written. **Sound design comes last**, likely the very last thing done. Odie is finished: he stays a 3D model, with no more changes.


1. **Mobs:** the Skinwalker, Odie, the Sandman and the Hollow are done (the Hollow spawns only from its egg until the holy places exist).
2. **Traders and characters:** Gustav, Walter, Frank, Peter, Bjorn, King and Mother exist with their textures, the Talk / Trade / Quest choice and the conversation screen, Gustav's levels and quest, and the quest book; they live in ordinary villages for now and will move to the custom village, each in their own home; Walter's trading is to be locked until later in the story. (Quests and dialogue on hold.)
3. **Item functions** still open (see Still needed).
4. **The Torture dimension (Alcatraz)** is on the backburner (like the Child's Playroom): the island, the mountain ring, the grottoes, the Deadrock caves, the pier and portal, the prison and its yard are built and good for now, and will need revamping later; still to come in it are the arrivals, the arrest, the Sandman guards, the Best Warden and the ways out.
5. **The Angel** is done; its dimension, the **Child's Playroom**, is in progress (the dimension, the way in and out, the room and the dollhouse exist; next the playground, the slide exit and the third-floor boss). Later: structures (which also make the "found in the world" items obtainable), biomes, the Sandman's arrest and the Torture dimension, other dimensions, cutscenes, the set-path variant.

## Open questions and conflicts

1. **What Aspiraton Drop is used for.**
2. **How the childlike items are had in survival:** each has its own way. Decided: the Heroine doll in a chest in the Playroom; the Crank only in Avolition's last part; the Toy Gun from a Sandman's body and the unnamed man's house. Open: Grape Hugs and the Speedy Car.
3. **Recipe for the Chisel.**
4. **How to make the quest menu (J).** Settled: the mod's own (FTB Quests can't run on Forge 1.21); first version built.
