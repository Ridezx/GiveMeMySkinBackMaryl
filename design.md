# Design: Give Me My Skin Back, Maryl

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
   - "As long as I can" → **ambiguous ending**
   - "Right now" → **bad ending**
4. **"If I said I'm sorry…"** Bargaining. He wants his old, "working" skin back, but that's the wrong answer: the old skin would make things worse. He needs to shed the skin that doesn't work and find new skin.
5. **"This isn't my skin."** Maryl gives him a piece of *her* skin: what works for her should work for him, right? No. It stands for broken promises and broken trust, and it blends into anger. (The grief stages are intentionally out of order.)
6. **"Don't eat my skin."** The horror beat. Maryl biting the skin has two readings: (1) she destroys his skin so he can't go back, or (2) she starts taking the drug herself and falls into the same pit.
7. **"It burns…warm?"** Either way he feels warmth. In reading 1, depression gives way to acceptance. In reading 2, he's happy to share his skin with the woman he loves, even though it does them no good.

## Game structure

- Two variants are planned: **open world** (building this first) and **set path**.
- Core mod first; cutscenes and dimensions are later and acknowledged as ambitious.
- All entities are normal mobs. **Open:** a boss (none decided yet).
- **Open:** how the three endings are triggered in open world.

## The rest of the design

Each area has its own file in [docs/design/](docs/design/). Read only the one for what you are working on:

- [Items](docs/design/items.md)
- [Blocks](docs/design/blocks.md)
- [Quests, traders and other characters](docs/design/characters.md)
- [World generation and structures](docs/design/world.md)
- Dimensions: [Alcatraz (the Torture dimension)](docs/design/alcatraz.md), [Child's Playroom](docs/design/playroom.md), [Avolition (the ending dimension)](docs/design/avolition.md)
- [Title screen](docs/design/title_screen.md)
- [Progress: done so far and still needed](docs/design/progress.md)

## Endings (idea, not to build yet)

Avolition (see Dimensions) is where the story ends. The player chooses a way through:
- **The heaven portal** (the doorway of light at the end of the long path) sends you to the **Hospital** dimension. There you wander the halls, seeing the many people around, until you get to the game room. There the unnamed man is among many people, having a fun time.
- **The hell portal** (the archway in the fire) transports you back to the lowest layer of the house, where the skinless unnamed man is. From there he mutates into a boss battle as a Skinwalker. You have to defeat him to live: if you kill him, he is the final boss. At the end, Maryl comes back, sorrowful, but she expected the outcome. It's a bitter ending; her final line: "I guess you think there's no hope for them as well. The human body and mind is simply too frail."
- **Open:** how this fits with the three endings above (good, ambiguous, bad); which house "the house" is; the Hospital dimension itself.

### The jack-in-the-box and the choice (idea)

- The cushion on its stand beside the boy's throne is replaced by a **small jack-in-the-box**. The player **talks to the box**, then **picks it up**; an **animation** plays of them **winding it up**.
- What happens next depends on **how they played the mod**: they get either the **good** or the **bad** ending. **One of the two ways** (the long path to heaven, or the short path to hell) **crumbles away**, forcing the player down the way that reflects how they played.
- **Built so far:** the jack-in-the-box on the stand; right-clicking **the boy** opens a screen with a placeholder **Talk** button and a gold **Finish** button; Finish unlocks picking the box up (shared by all players), and right-clicking the box then gives the player the Crank item (the mod's jack-in-the-box); before that the box can't be taken. **Open:** whether it should be its own item rather than Crank; the conversation; the winding animation; how "how they played" is measured; the crumbling.

## Home (idea, not to build yet)

- Players spawn in for the first time in a **small house**.
- A **Return home** button takes the player back to the house's spawn point. (Where the button lives is open: e.g. the pause menu, or the quest menu.)

## Cutscenes (later)

- **Sandman:** a Skinwalker finds skin, dust flies out of him, and the Sandman shows up just as he finds salvation. "Sorry, kid…I just can't go back." The Skinwalker tries to run and is ripped apart in front of the player. The Sandman then turns on the player as "associated."

## Priorities

1. **Mobs:** the Skinwalker, Odie, the Sandman and the Hollow are done (the Hollow spawns only from its egg until the holy places exist).
2. **Traders and characters:** Gustav, Walter, Frank, Peter, Bjorn, King and Mother exist with their textures, the Talk / Trade / Quest choice and the conversation screen, Gustav's levels and quest; they live in villages (by building count, one of each found at a time); still to do: the other characters' quests, and showing where each lives in the quest menu. (The dialogue is written last.)
3. **Item functions** still open (see Still needed).
4. **The Torture dimension (Alcatraz)** is on the backburner (like the Child's Playroom): the island, the mountain ring, the grottoes, the Deadrock caves, the pier and portal, the prison and its yard are built and good for now, and will need revamping later; still to come in it are the arrivals, the arrest, the Sandman guards, the Best Warden and the ways out.
5. **The Angel** is done; its dimension, the **Child's Playroom**, is in progress (the dimension, the way in and out, the room and the dollhouse exist; next the playground, the slide exit and the third-floor boss). Later: structures (which also make the "found in the world" items obtainable), biomes, the Sandman's arrest and the Torture dimension, other dimensions, cutscenes, the set-path variant.

## Open questions and conflicts

1. **What Aspiraton Drop is used for.**
2. **"Found around the world"** (Heroine, Crank, Speedy Car, Grape Hugs): chest loot, structure loot, mob drops, or placed in the world?
3. **Recipe for the Chisel.**
4. **How to make the quest menu (J).** Settled: the mod's own (FTB Quests can't run on Forge 1.21); first version built.
