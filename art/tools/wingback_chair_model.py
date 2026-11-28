"""The unnamed man's wingback chair: writes its block models

    src/main/resources/assets/horrormod/models/block/wingback_chair.json        square on
    src/main/resources/assets/horrormod/models/block/wingback_chair_cw.json     turned 22.5 degrees clockwise (seen from above)
    src/main/resources/assets/horrormod/models/block/wingback_chair_ccw.json    and the other way

Run: python3 art/tools/wingback_chair_model.py   (overwrites those three; the blockstate picks one by `turn`)

Facing north (whoever sits in it looks north, -z): a block and a quarter wide and deep (spilling 2 pixels over each
side), two blocks high. The seat's cushion and the inside of the back are soaked with his blood (wingback_stained);
the arms are low and the wings set back by the back, so his arms lie along the arms and pass the wings without going
through them. Keep client/UnnamedManRenderer.CHAIR and the model script's CHAIR in step with these boxes.
"""
import json
import os

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "horrormod", "models", "block")

# (from, to, {face: texture}); faces left out aren't drawn
BOXES = [
    ([-1, 0, -1], [2, 4, 2], "wood"), ([14, 0, -1], [17, 4, 2], "wood"),                 # the legs
    ([-1, 0, 14], [2, 4, 17], "wood"), ([14, 0, 14], [17, 4, 17], "wood"),
    ([-2, 4, -2], [18, 11, 18], {"north": "leather", "south": "leather", "east": "leather", "west": "leather",
                                  "up": "leather", "down": "wood"}),                     # the base
    ([1, 11, -2], [15, 14, 13], {"north": "leather", "east": "leather", "west": "leather", "up": "stained"}),   # the cushion
    ([-2, 11, 13], [18, 32, 18], {"north": "stained", "south": "leather", "east": "leather", "west": "leather",
                                   "up": "leather"}),                                    # the back
    ([-2, 18, 10], [1, 31, 13], {"north": "leather", "east": "tufted", "west": "leather", "up": "leather",
                                "down": "leather"}),                                     # the wings, by the back
    ([15, 18, 10], [18, 31, 13], {"north": "leather", "east": "leather", "west": "tufted", "up": "leather",
                                 "down": "leather"}),
    ([-3, 11, -2], [1, 18, 13], {"north": "tufted", "south": "leather", "east": "leather", "west": "leather",
                                 "up": "leather"}),                                      # the arms
    ([15, 11, -2], [19, 18, 13], {"north": "tufted", "south": "leather", "east": "leather", "west": "leather",
                                  "up": "leather"}),
]

TEXTURES = {"leather": "horrormod:block/wingback_leather", "tufted": "horrormod:block/wingback_tufted",
            "stained": "horrormod:block/wingback_stained", "wood": "minecraft:block/dark_oak_planks",
            "particle": "horrormod:block/wingback_leather"}
DISPLAY = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, -1, 0], "scale": [0.38, 0.38, 0.38]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.15, 0.15, 0.15]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.3, 0.3, 0.3]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.2, 0.2, 0.2]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.25, 0.25, 0.25]},
}
SIDES = ("north", "south", "east", "west", "up", "down")


def face_uv(side, a, b):
    """A face's texture box: its own size (up to the whole 16 x 16 texture)."""
    w = {"north": b[0] - a[0], "south": b[0] - a[0], "east": b[2] - a[2], "west": b[2] - a[2],
         "up": b[0] - a[0], "down": b[0] - a[0]}[side]
    h = {"up": b[2] - a[2], "down": b[2] - a[2]}.get(side, b[1] - a[1])
    return [0, 0, min(16, w), min(16, h)]


def model(turn):
    elements = []
    for a, b, faces in BOXES:
        if isinstance(faces, str):
            faces = {s: faces for s in SIDES}
        e = {"from": a, "to": b,
             "faces": {s: {"uv": face_uv(s, a, b), "texture": "#" + t} for s, t in faces.items()}}
        if turn:
            e["rotation"] = {"origin": [8, 0, 8], "axis": "y", "angle": turn}
        elements.append(e)
    return {"parent": "minecraft:block/block", "textures": TEXTURES, "display": DISPLAY, "elements": elements}


def main():
    for name, turn in (("wingback_chair", 0), ("wingback_chair_cw", -22.5), ("wingback_chair_ccw", 22.5)):
        with open(os.path.join(OUT, name + ".json"), "w") as f:
            json.dump(model(turn), f, indent=2)
            f.write("\n")


if __name__ == "__main__":
    main()
