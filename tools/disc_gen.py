"""ボス曲のレコード：画像・モデル・jukebox_song・言語・ボスのドロップ。 python3 tools/disc_gen.py"""
import json, math, os, subprocess
from PIL import Image

R = "src/main/resources"
A = f"{R}/assets/jsnboss"
D = f"{R}/data/jsnboss"

# 曲, 日本語の曲名, 英語の曲名, ラベルの色, ふちの色, 落とすボス
SONGS = [
    ("fire_knight", "紅蓮の騎士", "Crimson Knight", "#FF7A1C", "#FFD36B", "fire_knight"),
    ("ice_witch", "凍てつく円舞", "Frozen Waltz", "#7FE3FF", "#F0FDFF", "ice_witch"),
    ("zombie_king", "腐王の行進", "March of the Rotten King", "#8CC152", "#E6C55A", "zombie_king"),
    ("dark_mage", "深淵の術式", "Abyssal Formula", "#B06BFF", "#E8D0FF", "dark_mage"),
    ("blade_dragon", "影刃の咆哮", "Roar of the Shadow Blade", "#FF3048", "#FFB0B8", "blade_dragon"),
    ("white_fox", "九尾の灯", "Lantern of Nine Tails", "#F4F1EA", "#E0402A", "white_fox"),
    ("wind_cat", "疾風の猫", "Gale Cat", "#3AC69A", "#C4F6E4", "wind_cat"),
    ("thunder_lion", "雷鳴の王獣", "King of Thunder", "#FFE14A", "#7FE3FF", "thunder_lion"),
    ("rock_giant", "大地の巨像", "Colossus of the Earth", "#9A9284", "#5FF0B0", "rock_giant"),
    ("ender_sentinel", "虚空の眼", "Eye of the Void", "#C45CFF", "#F2D4FF", "ender_sentinel"),
    ("creeper_mother", "翠の爆母", "Verdant Mother", "#5CC045", "#B6F09A", "creeper_mother"),
    ("fenrir", "鎖断の狼", "Chainbreaker Wolf", "#B4BAC2", "#F0BC38", "fenrir"),
    ("iron_spider", "機甲の八脚", "Iron Legion", "#8A9099", "#FF9A2A", "iron_spider"),
    ("fallen_valkyrie", "堕天の戦乙女", "Fallen Valkyrie", "#3A3F4A", "#9FF4FF", "fallen_valkyrie"),
    ("yggdrasil", "古樹の目覚め", "Awakening of the Ancient Tree", "#3CB878", "#C9A227", "yggdrasil"),
    ("spirit_phase4", "精霊の大詠唱", "Grand Chant of the Spirit", "#8CFFD8", "#FFFFFF", "yggdrasil_spirit"),
    ("spirit_phase5", "星樹の魔法剣士", "Spellblade of the Star Tree", "#FFE58A", "#8CFFD8", "yggdrasil_spirit"),
    ("kelpie", "泡沢の駿馬", "Steed of the Foam Marsh", "#5FD0F0", "#E4FBFF", "kelpie"),
    ("skeleton_twins", "双骨の円舞曲", "Waltz of the Twin Bones", "#2E2A36", "#D4E0E8", "skeleton_knight"),
    ("night_bird", "明けない夜の翼", "Wings of the Endless Night", "#1C2234", "#9FF0FF", "night_bird"),
    ("ascended_dragon", "五元の終焉", "Five Elements of the End", "#C45CFF", "#FFE58A", None),
    ("giant_frog", "毒沼のぬし", "Lord of the Venom Marsh", "#4F7030", "#C86BFF", "giant_frog"),
    ("mushroom_king", "キノコの国のおさんぽ", "Stroll Through the Mushroom Kingdom", "#A8542A", "#8FF0E0", "mushroom_king"),
    ("minotaur", "迷宮の三面王", "Three-Faced King of the Labyrinth", "#A8784A", "#C86BFF", "minotaur"),
]


def hx(s):
    s = s.lstrip("#"); return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def disc_png(label, rim):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    lab, rimc = hx(label), hx(rim)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
            if d > 7.3:
                continue
            if d > 6.5:
                col = (24, 22, 28, 255)                       # ふち
            elif d > 3.4:
                g = 40 + int(14 * ((int(d * 2) % 2)))         # 溝
                col = (g, g - 2, g + 4, 255)
                if rimc and abs(d - 5.0) < 0.35 and (x + y) % 3 == 0:
                    col = rimc                                # 光る線
            elif d > 1.0:
                col = lab                                     # ラベル
            else:
                col = (18, 16, 20, 255)                       # 真ん中の穴
            im.putpixel((x, y), col)
    for (x, y) in ((5, 4), (4, 5), (10, 3)):                   # つや
        im.putpixel((x, y), (200, 200, 210, 255))
    return im


def length(song):
    out = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0",
                          f"{A}/sounds/music/{song}.ogg"], capture_output=True, text=True).stdout
    return round(float(out), 1)


def main():
    ja = json.load(open(f"{A}/lang/ja_jp.json", encoding="utf-8"))
    en = json.load(open(f"{A}/lang/en_us.json", encoding="utf-8"))
    drops = {}
    for i, (song, tja, ten, label, rim, boss) in enumerate(SONGS):
        item = f"music_disc_{song}"
        os.makedirs(f"{A}/textures/item", exist_ok=True)
        disc_png(label, rim).save(f"{A}/textures/item/{item}.png")
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"jsnboss:item/{item}"}},
                  open(f"{A}/models/item/{item}.json", "w"), indent=2)
        os.makedirs(f"{D}/jukebox_song", exist_ok=True)
        json.dump({"sound_event": f"jsnboss:music.{song}",
                   "description": {"translate": f"jukebox_song.jsnboss.{song}"},
                   "length_in_seconds": length(song), "comparator_output": i % 15 + 1},
                  open(f"{D}/jukebox_song/{song}.json", "w"), indent=2)
        ja[f"item.jsnboss.{item}"] = "ボス曲のレコード"
        en[f"item.jsnboss.{item}"] = "Boss Music Disc"
        ja[f"jukebox_song.jsnboss.{song}"] = f"JSN Boss - {tja}"
        en[f"jukebox_song.jsnboss.{song}"] = f"JSN Boss - {ten}"
        if boss:
            drops.setdefault(boss, []).append(item)
    for code, d in (("ja_jp", ja), ("en_us", en)):
        with open(f"{A}/lang/{code}.json", "w", encoding="utf-8") as f:
            json.dump(d, f, ensure_ascii=False, indent=2)
            f.write("\n")
    # ボスを倒すと、そのボスの曲のレコードを必ず1枚落とす
    for boss, items in drops.items():
        p = f"{D}/loot_table/entities/{boss}.json"
        lt = json.load(open(p))
        lt["pools"] = [pl for pl in lt["pools"] if not any(e.get("name", "").startswith("jsnboss:music_disc_") for e in pl.get("entries", []))]
        for it in items:
            lt["pools"].append({"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"jsnboss:{it}"}]})
        json.dump(lt, open(p, "w"), indent=2)
    print(len(SONGS), "discs")


if __name__ == "__main__":
    main()
