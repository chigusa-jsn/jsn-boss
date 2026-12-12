"""ギミックで置くもののアニメ。 python3 tools/dmob_gimmick_anims.py"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from dmob_fire_anims import keys, shrink, Z, OUT

ALL = {}


def anim(model, name, length, bones, loop=False):
    ALL.setdefault(model, {})[f"animation.{model}.{name}"] = {
        "loop": "hold_on_last_frame" if name == "death" else loop, "animation_length": length, "bones": bones}


anim("lightning_rod", "idle", 1.0, {"rod": {"scale": keys((0, [1, 1, 1]), (0.5, [1.03, 1.0, 1.03]), (1.0, [1, 1, 1]))}}, loop=True)
anim("lightning_rod", "death", 0.6, {"rod": {"rotation": keys((0, Z), (0.6, [0, 0, 80]))}})
anim("yarn_ball", "idle", 1.0, {"ball": {"rotation": keys((0, Z), (0.5, [180, 0, 0]), (1.0, [360, 0, 0]))}}, loop=True)
anim("yarn_ball", "death", 0.5, shrink("root", 0.5))

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for model, anims in ALL.items():
        with open(f"{OUT}/{model}.animation.json", "w") as f:
            json.dump({"format_version": "1.8.0", "animations": anims}, f, indent=1)
        print(model, len(anims))
