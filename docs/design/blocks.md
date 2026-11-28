# Design: Blocks

Part of [design.md](../../design.md) (the story, tone and priorities are there).

## Blocks

| Block | Function | Status |
|---|---|---|
| Veinseep / Deepslate Veinseep | Drops like glowstone: 2–4 Aspiraton Drop, Fortune adds more but caps at 4, Silk Touch drops the block. Surrounds the blood veins (see World generation) | Done; generates like diamond ore |
| Aspiraton Block | Crafted from 9 Aspiraton (3×3). Drops 2–4 Aspiraton; Fortune I 3–6, Fortune II 5–8, Fortune III always 9; Silk Touch drops the block | Done |
| Mytoma | Very dark red hardened Nutrinon. Forms wherever Nutrinon touches water (like lava + water making obsidian). Hardness 6 (between deepslate and obsidian), needs a stone pickaxe or better, drops itself | Done; placeholder texture |
| Dust Bricks | Building block; 2×2 Dust Ball; 1 → 4 Dust Ball | Done |
| Avolition | Pure black block for void-like rooms and cutscene spaces. Not meant to be mined (very high strength); drops itself if someone does | Done |
| Nutrinon | A bright red **liquid**, the blood in the veins. Flows like water and can be swum in (and drowned in), but swimming is slower than water and faster than lava. Two sources never make a new one, so it can't be farmed endlessly. Flowing Nutrinon sheds dark red droplets; still Nutrinon has no particles. Picked up and placed with a Nutrinon Bucket | Done; own animated textures (first version) |
| Tar | A **liquid** that flows like lava (flow, spread, fog, bucket) but gives no light and never burns. **It sucks you in:** no swimming or jumping up through it, and a slow pull down; you can only wade out at its edge. **Stuck in it too long, it hurts**, like powder snow: after 7 seconds, a heart every 2 seconds, while the screen's edges close in brown-black with tar. Tactical Boots let you walk through it untouched. Picked up and placed with a Tar Bucket | Done; own animated textures (first version). Found in tar pits (see World generation); some structures later |
| Magic Block | Quest turn-in spot (see Quests): a small red table stand beside the unnamed man's chair (top, stem and foot) | What's put on it, he takes and answers (see Characters); the quests aren't made yet |
| Deadrock Ore | A really rare ore: only in the asteroids in the caverns inside the Torture dimension's mountain (see Dimensions). Dark pitted asteroid rock with pale shards set in it (first-version texture). In the Torture dimension (where nothing else can be broken) it's mined with the **Meteorite Pickaxe**; anywhere else it needs an iron pickaxe or better; drops one Deadrock (Fortune adds nothing; Silk Touch gives the ore) | Done (to check in game) |
| Speedy Car | Placeable display block (see Items) | Done |

### Vanilla change

- Breaking a **sweet berry bush with shears** drops the Sweet Berry Bush item, plus at most 1 sweet berry (vanilla would drop up to 3), so replanting and shearing the bush can't farm berries quickly. Done with a Forge global loot modifier (not a loot table override), so it stacks with other mods' changes.
