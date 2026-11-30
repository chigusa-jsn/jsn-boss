"""キノコの王様のアニメーション（子分も同じものを使う）。 python3 tools/mushroom_king_anims.py
骨の初期回転はすべて 0。
"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from wind_cat_anims import keys, merge

OUT = "src/main/resources/assets/jsnboss/animations/entity"
Z = [0, 0, 0]


def shake(t0, t1, amp=6, step=0.1):
    """かさをぷるぷる震わせる"""
    ks = [(0, Z), (t0, Z)]
    t, s = t0, 1
    while t + step < t1:
        t += step
        ks.append((t, [0, 0, amp * s]))
        s = -s
    ks.append((t1, Z))
    return {"cap": {"rotation": keys(*ks)}}


A = {}
A["idle"] = dict(loop=True, length=3.0, bones={
    "body": {"rotation": keys((0, [0, 0, 2]), (1.5, [0, 0, -2]), (3.0, [0, 0, 2]))},
    "cap": {"position": keys((0, Z), (1.5, [0, 0.4, 0]), (3.0, Z))},
    "right_arm": {"rotation": keys((0, [0, 0, 5]), (1.5, [0, 0, 10]), (3.0, [0, 0, 5]))},
    "left_arm": {"rotation": keys((0, [0, 0, -5]), (1.5, [0, 0, -10]), (3.0, [0, 0, -5]))}})

# よちよち歩き：体を左右にゆらしながら
A["walk"] = dict(loop=True, length=1.0, bones={
    "body": {"rotation": keys((0, [0, 0, 6]), (0.5, [0, 0, -6]), (1.0, [0, 0, 6])),
             "position": keys((0, Z), (0.25, [0, 0.6, 0]), (0.5, Z), (0.75, [0, 0.6, 0]), (1.0, Z))},
    "right_leg": {"rotation": keys((0, [-30, 0, 0]), (0.5, [30, 0, 0]), (1.0, [-30, 0, 0]))},
    "left_leg": {"rotation": keys((0, [30, 0, 0]), (0.5, [-30, 0, 0]), (1.0, [30, 0, 0]))},
    "right_arm": {"rotation": keys((0, [25, 0, 10]), (0.5, [-25, 0, 10]), (1.0, [25, 0, 10]))},
    "left_arm": {"rotation": keys((0, [-25, 0, -10]), (0.5, [25, 0, -10]), (1.0, [-25, 0, -10]))}})

# 胞子：かさを震わせて、ぽふっと吹き出す
A["spore"] = dict(loop=False, length=1.6, bones=merge(shake(0.1, 0.8, 7), {
    "cap": {"position": keys((0, Z), (0.8, [0, -1.5, 0]), (0.9, [0, 2, 0]), (1.2, Z))},
    "body": {"position": keys((0, Z), (0.8, [0, -1, 0]), (0.9, [0, 1, 0]), (1.2, Z))},
    "right_arm": {"rotation": keys((0, Z), (0.8, [0, 0, 20]), (0.9, [0, 0, 60]), (1.4, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.8, [0, 0, -20]), (0.9, [0, 0, -60]), (1.4, Z))}}))

# 子分を呼ぶ：両手を上げてくるっと回す
A["summon"] = dict(loop=False, length=1.8, bones={
    "right_arm": {"rotation": keys((0, Z), (0.4, [-160, 0, 0]), (1.2, [-160, 0, 0]), (1.6, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.4, [-160, 0, 0]), (1.2, [-160, 0, 0]), (1.6, Z))},
    "body": {"rotation": keys((0, Z), (0.5, Z), (1.1, [0, 360, 0]), (1.11, Z), (1.8, Z))},
    "crown": {"position": keys((0, Z), (0.6, [0, 1.5, 0]), (1.1, [0, 1.5, 0]), (1.4, Z))}})

# ぴょんと跳んでつぶす（移動はサーバー側）
A["hop"] = dict(loop=False, length=1.6, bones={
    "body": {"position": keys((0, Z), (0.3, [0, -2, 0]), (0.45, [0, 2, 0]), (1.0, [0, 1, 0]), (1.1, [0, -2.5, 0]), (1.4, Z))},
    "cap": {"position": keys((0, Z), (0.3, [0, -1, 0]), (0.45, [0, 1.5, 0]), (1.1, [0, -2, 0]), (1.3, [0, 1, 0]), (1.6, Z))},
    "right_leg": {"rotation": keys((0, Z), (0.45, [-20, 0, 15]), (1.0, [-20, 0, 15]), (1.1, Z))},
    "left_leg": {"rotation": keys((0, Z), (0.45, [-20, 0, -15]), (1.0, [-20, 0, -15]), (1.1, Z))},
    "right_arm": {"rotation": keys((0, Z), (0.45, [0, 0, 70]), (1.0, [0, 0, 70]), (1.2, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.45, [0, 0, -70]), (1.0, [0, 0, -70]), (1.2, Z))}})

# くるくる回って腕でたたく
A["spin"] = dict(loop=False, length=1.8, bones={
    "body": {"rotation": keys((0, Z), (0.3, [0, -30, 0]), (0.7, [0, 330, 0]), (1.1, [0, 690, 0]), (1.5, [0, 1080, 0]), (1.51, Z), (1.8, Z))},
    "right_arm": {"rotation": keys((0, Z), (0.3, [0, 0, 80]), (1.5, [0, 0, 80]), (1.8, Z))},
    "left_arm": {"rotation": keys((0, Z), (0.3, [0, 0, -80]), (1.5, [0, 0, -80]), (1.8, Z))}})

# 胞子の大爆発（第2形態）：しゃがんで、ためて、かさがはねる
A["spore_burst"] = dict(loop=False, length=3.0, bones=merge(shake(0.3, 2.0, 9, 0.08), {
    "body": {"position": keys((0, Z), (2.0, [0, -2.5, 0]), (2.1, [0, 2, 0]), (2.5, Z))},
    "cap": {"position": keys((0, Z), (2.0, [0, -1.5, 0]), (2.1, [0, 3, 0]), (2.6, Z))},
    "right_arm": {"rotation": keys((0, Z), (2.0, [0, 0, 30]), (2.1, [-150, 0, 0]), (2.7, Z))},
    "left_arm": {"rotation": keys((0, Z), (2.0, [0, 0, -30]), (2.1, [-150, 0, 0]), (2.7, Z))}}))

A["phase_change"] = dict(loop=False, length=3.0, bones=merge(shake(0.2, 1.4, 10, 0.07), {
    "crown": {"position": keys((0, Z), (1.4, [0, 3, 0]), (2.2, [0, 3, 0]), (2.6, Z)),
              "rotation": keys((0, Z), (1.4, Z), (2.2, [0, 360, 0]), (2.21, Z))},
    "right_arm": {"rotation": keys((0, Z), (1.4, [-150, 0, 0]), (2.4, [-150, 0, 0]), (2.8, Z))},
    "left_arm": {"rotation": keys((0, Z), (1.4, [-150, 0, 0]), (2.4, [-150, 0, 0]), (2.8, Z))}}))

A["death"] = dict(loop="hold_on_last_frame", length=2.4, bones={
    "body": {"rotation": keys((0, Z), (0.6, [0, 0, 10]), (1.4, [-80, 0, 10]), (2.4, [-90, 0, 10])),
             "position": keys((0, Z), (1.4, [0, -2, 0]), (2.4, [0, -3, 0]))},
    "crown": {"position": keys((0, Z), (1.2, [0, 2, 0]), (2.0, [0, 1, -6]), (2.4, [0, 0, -7]))},
    "right_arm": {"rotation": keys((0, Z), (1.4, [0, 0, 60]), (2.4, [0, 0, 70]))},
    "left_arm": {"rotation": keys((0, Z), (1.4, [0, 0, -60]), (2.4, [0, 0, -70]))}})


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    data = {"format_version": "1.8.0", "animations": {
        f"animation.mushroom_king.{n}": {"loop": a["loop"], "animation_length": a["length"], "bones": a["bones"]} for n, a in A.items()}}
    with open(f"{OUT}/mushroom_king.animation.json", "w") as f:
        json.dump(data, f, indent=1)
    print(len(A), "animations")
