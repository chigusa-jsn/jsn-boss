"""毒沼の大ガエル・第2形態：体じゅうに毒が回る。肌を紫がかった暗い色にし、いぼと斑点を強く光らせ、目を赤く。"""
import numpy as np
from PIL import Image

T = "src/main/resources/assets/jsnboss/textures/entity"
tex = np.array(Image.open(f"{T}/giant_frog.png").convert("RGBA")).astype(int)
glw = np.array(Image.open(f"{T}/giant_frog_glowmask.png").convert("RGBA")).astype(int)
vis = tex[..., 3] > 0
r, g, b = tex[..., 0], tex[..., 1], tex[..., 2]
green = vis & (g > r) & (g > b) & (glw[..., 3] == 0)
yellow = vis & (r > 180) & (g > 120) & (b < 90)          # 目
purple = vis & (b > g) & (r > g)                          # いぼ・斑点
# 肌：紫がかった暗い緑
tex[green, :3] = (tex[green, :3] * 0.7 + np.array([70, 40, 90]) * 0.3).astype(int)
# 目：赤く光る
tex[yellow, :3] = np.array([255, 70, 50])
glw[yellow, :3] = np.array([255, 90, 60]); glw[yellow, 3] = 200
# 毒：もっと明るく光る
tex[purple, :3] = np.array([210, 120, 255])
glw[purple, :3] = np.array([220, 140, 255]); glw[purple, 3] = 255
# 体のところどころに光る毒の筋を足す
rng = np.random.default_rng(7)
ys, xs = np.nonzero(green)
for i in rng.choice(len(ys), size=len(ys) // 25, replace=False):
    y, x = ys[i], xs[i]
    tex[y, x, :3] = (170, 255, 90)
    glw[y, x] = (170, 255, 90, 220)
Image.fromarray(tex.clip(0, 255).astype(np.uint8)).save(f"{T}/giant_frog_phase2.png")
Image.fromarray(glw.clip(0, 255).astype(np.uint8)).save(f"{T}/giant_frog_phase2_glowmask.png")
print("ok", int(green.sum()), int(purple.sum()), int(yellow.sum()))
