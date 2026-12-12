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
anim("stone_pillar", "idle", 2.0, {"pillar": {"scale": keys((0, [1, 1, 1]), (2, [1, 1, 1]))}}, loop=True)
anim("stone_pillar", "death", 0.6, {"pillar": {"position": keys((0, Z), (0.6, [0, -20, 0]))}})
anim("generator", "idle", 0.8, {"core": {"rotation": keys((0, Z), (0.8, [0, 360, 0])),
                                        "scale": keys((0, [1, 1, 1]), (0.4, [1.2, 1.2, 1.2]), (0.8, [1, 1, 1]))}}, loop=True)
anim("generator", "death", 0.6, shrink("root", 0.6))
LEGS = {}
for i in range(3):
    for side, s in (("right", 1), ("left", -1)):
        ph = 1 if (i % 2 == 0) == (side == "right") else -1
        LEGS[f"{side}_leg{i}"] = {"rotation": keys((0, [0, ph * 20, 0]), (0.15, [0, -ph * 20, 0]), (0.3, [0, ph * 20, 0]))}
anim("spider_drone", "idle", 0.6, {"lamp": {"scale": keys((0, [1, 1, 1]), (0.3, [1.4, 1.4, 1.4]), (0.6, [1, 1, 1]))}}, loop=True)
anim("spider_drone", "walk", 0.3, LEGS, loop=True)
anim("spider_drone", "death", 0.4, shrink("root", 0.4))
anim("night_egg", "idle", 1.6, {"egg": {"rotation": keys((0, Z), (0.2, [0, 0, 8]), (0.4, [0, 0, -8]), (0.6, Z), (1.6, Z))}}, loop=True)
anim("night_egg", "death", 0.4, shrink("egg", 0.4))
anim("shadow_blade", "idle", 1.0, {"blade": {"rotation": keys((0, [0, 0, 3]), (0.5, [0, 0, -3]), (1.0, [0, 0, 3]))},
                                   "pool": {"scale": keys((0, [1, 1, 1]), (0.5, [1.15, 1, 1.15]), (1.0, [1, 1, 1]))}}, loop=True)
anim("shadow_blade", "death", 0.5, shrink("root", 0.5))
anim("rune_stone", "idle", 2.0, {"chain": {"scale": keys((0, [1, 1, 1]), (1.0, [1.06, 1, 1.06]), (2.0, [1, 1, 1]))}}, loop=True)
anim("rune_stone", "death", 0.6, shrink("root", 0.6))
anim("king_crown", "idle", 2.0, {"crown": {"rotation": keys((0, Z), (1.0, [0, 180, 0]), (2.0, [0, 360, 0])),
                                          "position": keys((0, Z), (1.0, [0, 1.5, 0]), (2.0, Z))}}, loop=True)
anim("king_crown", "death", 0.5, shrink("root", 0.5))
anim("stone_lantern", "idle", 2.0, {"lantern": {"scale": keys((0, [1, 1, 1]), (2, [1, 1, 1]))}}, loop=True)
anim("stone_lantern", "death", 0.5, shrink("root", 0.5))
anim("water_seal", "idle", 1.6, {"seal": {"position": keys((0, Z), (0.8, [0, 0.8, 0]), (1.6, Z))}}, loop=True)
anim("water_seal", "death", 0.5, shrink("root", 0.5))
anim("creeper_egg", "idle", 1.2, {"egg": {"scale": keys((0, [1, 1, 1]), (0.6, [1.08, 0.94, 1.08]), (1.2, [1, 1, 1]))}}, loop=True)
anim("creeper_egg", "death", 0.4, shrink("egg", 0.4))
anim("candelabra", "idle", 2.0, {"stand": {"scale": keys((0, [1, 1, 1]), (2, [1, 1, 1]))}}, loop=True)
anim("candelabra", "death", 0.5, shrink("root", 0.5))
anim("void_crystal", "idle", 2.0, {"crystal": {"rotation": keys((0, Z), (2.0, [0, 360, 0])),
                                              "position": keys((0, Z), (1.0, [0, 2, 0]), (2.0, Z))}}, loop=True)
anim("void_crystal", "death", 0.4, shrink("root", 0.4))
anim("withered_root", "idle", 2.4, {"roots": {"rotation": keys((0, Z), (1.2, [4, 0, -4]), (2.4, Z))}}, loop=True)
anim("withered_root", "death", 0.6, {"roots": {"position": keys((0, Z), (0.6, [0, -18, 0]))}})
anim("sprout", "idle", 1.0, {"sprout": {"scale": keys((0, [1, 1, 1]), (0.5, [1.1, 1.15, 1.1]), (1.0, [1, 1, 1]))}}, loop=True)
anim("sprout", "death", 0.4, shrink("root", 0.4))
anim("white_flower", "idle", 2.0, {"flower": {"rotation": keys((0, [0, 0, 4]), (1.0, [0, 0, -4]), (2.0, [0, 0, 4]))}}, loop=True)
anim("white_flower", "death", 0.5, shrink("root", 0.5))
anim("element_crystal", "idle", 2.0, {"crystal": {"rotation": keys((0, Z), (2.0, [0, 360, 0])),
                                                  "position": keys((0, Z), (1.0, [0, 1.5, 0]), (2.0, Z))}}, loop=True)
anim("element_crystal", "death", 0.4, shrink("root", 0.4))

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for model, anims in ALL.items():
        with open(f"{OUT}/{model}.animation.json", "w") as f:
            json.dump({"format_version": "1.8.0", "animations": anims}, f, indent=1)
        print(model, len(anims))
