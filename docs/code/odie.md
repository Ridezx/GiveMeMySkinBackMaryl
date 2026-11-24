# Code map: Odie

Where its code and files are, and how they fit together. Part of [CLAUDE.md](../../CLAUDE.md).

- Odie in game: `entity/custom/OdieEntity.java` (watching, waving, leaving, crumbling; never saved), `entity/custom/OdieSpawner.java` (when and where he appears, and `/odie appear` for testing), `client/OdieRenderer.java`, `client/OdieFlash.java` (the black "Careful." flash, drawn over the HUD by the client-only `mixin/GuiMixin`, since Forge 1.21 has no HUD event). `art/tools/odie_model.py` generates his `geo/entity/odie.geo.json`, `animations/entity/odie.animation.json`, `textures/entity/odie.png` and `art/odie.bbmodel` (a Blockbench file with all of it, for viewing; edit the script, not those files; run `python3 art/tools/odie_model.py [preview dir]`).
