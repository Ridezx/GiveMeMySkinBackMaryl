# Design: World generation and structures

Part of [design.md](../../design.md) (the story, tone and priorities are there).

## World generation

- **Blood veins (Aspiraton):** done. The world is a layer of skin and Aspiraton is its blood veins: endless, winding, round tubes running mostly sideways between y -56 and 48 (tapering off at the top and bottom of that band). From the middle out: a channel about 6–7 blocks across, wide enough to swim through, holding **Nutrinon** (all still source blocks) whose level rises and falls along the vein: some stretches brim-full, others half-full, others a shallow stream with air above (about 40% Nutrinon overall); a ~1-block wall of Aspiraton Block, and a ragged outer layer of Veinseep (Deepslate Veinseep in deepslate), 0–2.5 blocks thick with bare gaps, like pieces flaking off. Spacing is tuned so a spectator sees roughly 3–7 veins at a time (simulated over several seeds). Veins cut through natural rock and ores, and are also built straight through caves, water and lava, so they stay sealed and never spill: in a cave you see a bare Aspiraton tube (the Veinseep flakes only form in rock). Structures are left alone. Code: `worldgen/AspiratonVeinFeature.java`; spacing, layer sizes and depth are constants at the top.
- **Tar pits:** done. Vanilla's surface lava pools, filled with Tar and lined with mud, in biomes tagged `#forge:is_swamp` (swamp, mangrove swamp, and modded swamps that use the tag; never jungles). About 1 attempt per 40 chunks of swamp; many attempts fail in swamps because pools won't generate touching water. The rim is decorated for an eerie feel: bare coarse dirt, dead bushes, bone blocks (some half-buried), the odd cobweb, a skeleton skull on about half of pits, and 1–2 leafless dark oak trees. Still Tar gives off drifting ash and wisps of smoke. Tar also appears in some generated structures (later). **Later:** ambient sound near the pits (you'll make the sounds).
- **Veinseep patches:** done, an exact copy of diamond ore generation (same sizes, counts and depths) using Veinseep / Deepslate Veinseep, in every overworld biome.
- **Open:** biomes (planned, not decided).

## Structures

- **Dilapidated Building:** five floors, one grief stage each:
  1. Denial: mirrors that don't reflect
  2. Anger: everything broken
  3. Bargaining: Skin Loom Room; people on the walls, skin sprayed out
  4. Depression: room full of Tar blocks that slow you down
  5. Acceptance: the man sits in a chair with no skin; you get the mission to help him find skin
- **Bathroom:** a standalone building that is just a bathroom.
- **Mecca Black Box:** a holy site where people search for skin. Higher Skinwalker spawn rate. A holy place: put it in the `horrormod:holy_places` structure tag (Sandmen keep the peace around holy places, Skinwalkers won't go in, Hollows haunt them).
- **Bus:** school bus and city transit variants. Inside are many dead Skinwalkers.
- **Sandman compound:** an Overworld structure held by Sandmen. Breaking into it and taking the portal inside leads to the Torture dimension (Alcatraz), arriving with all your items (see Dimensions). Not built yet.
