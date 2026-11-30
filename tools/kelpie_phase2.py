"""泡沢のケルピー・第2形態：体がもっと透き通る。体を水色寄りの半透明にし、水の筋を強く光らせる。"""
import numpy as np
from PIL import Image

T = "src/main/resources/assets/jsnboss/textures/entity"
tex = np.array(Image.open(f"{T}/kelpie.png").convert("RGBA")).astype(int)
glw = np.array(Image.open(f"{T}/kelpie_glowmask.png").convert("RGBA")).astype(int)
vis = tex[..., 3] > 0
opaque = vis & (tex[..., 3] == 255) & (glw[..., 3] == 0)
# 体：水色に寄せて半透明に
tex[opaque, :3] = (tex[opaque, :3] * 0.55 + np.array([120, 220, 240]) * 0.45).astype(int)
tex[opaque, 3] = 165
# 水の部分はもっと明るく光る
water = vis & (tex[..., 3] < 255) & ~opaque
glw[water, :3] = np.maximum(glw[water, :3], tex[water, :3]); glw[water, 3] = np.maximum(glw[water, 3], 140)
Image.fromarray(tex.clip(0, 255).astype(np.uint8)).save(f"{T}/kelpie_phase2.png")
Image.fromarray(glw.clip(0, 255).astype(np.uint8)).save(f"{T}/kelpie_phase2_glowmask.png")
print("ok", int(opaque.sum()), int(water.sum()))
