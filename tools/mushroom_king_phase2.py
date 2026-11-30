"""キノコの王様・第2形態：胞子があふれる。かさを赤紫に、斑点の胞子を明るく大きく光らせる。"""
import numpy as np
from PIL import Image

T = "src/main/resources/assets/jsnboss/textures/entity"
tex = np.array(Image.open(f"{T}/mushroom_king.png").convert("RGBA")).astype(int)
glw = np.array(Image.open(f"{T}/mushroom_king_glowmask.png").convert("RGBA")).astype(int)
vis = tex[..., 3] > 0
r, g, b = tex[..., 0], tex[..., 1], tex[..., 2]
cap = vis & (r > g + 40) & (r > b + 60) & (r < 230)
cream = vis & (r > 220) & (g > 200) & (b > 160) & (b < 220)
glow = glw[..., 3] > 0
tex[cap, :3] = (tex[cap, :3] * 0.6 + np.array([150, 40, 110]) * 0.4).astype(int)
# 斑点（クリーム色）も光らせる
spots = cream & ~glow
tex[spots, :3] = np.array([160, 255, 235])
glw[spots, :3] = np.array([160, 255, 235]); glw[spots, 3] = 180
glw[glow, 3] = 255
Image.fromarray(tex.clip(0, 255).astype(np.uint8)).save(f"{T}/mushroom_king_phase2.png")
Image.fromarray(glw.clip(0, 255).astype(np.uint8)).save(f"{T}/mushroom_king_phase2_glowmask.png")
print("ok", int(cap.sum()), int(spots.sum()))
