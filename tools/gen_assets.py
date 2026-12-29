#!/usr/bin/env python3
"""초간단가계부 런처 아이콘·스토어 에셋 생성 (PIL).

아이콘 원본: downloads/budget-icons-v2/04-gray-card-receipt-won.png
(파란 카드 + 영수증 + ₩ 동전 3D — 사용자가 고른 4번 시안)
"""
import os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app", "src", "main", "res")
OUT_STORE = "/workspace/downloads/budget-store-v1.0.0"
SRC = "/workspace/downloads/budget-icons-v2/04-gray-card-receipt-won.png"
PREVIEW_DIR = "/workspace/tmp/simple-budget-icon-preview"

ADAPTIVE_CANVAS_DP = 108.0
ADAPTIVE_ART_DP = 62.0  # 66dp 안전 영역 안에 들어가게

BG_TOP = (241, 245, 249)
BG_BOTTOM = (235, 240, 244)


def load_src():
    return Image.open(SRC).convert("RGB")


def content_bbox(src):
    """배경(밝은 회백색)과 다른 부분의 경계 상자."""
    a = np.asarray(src).astype(int)
    bg = np.array([238, 243, 246])
    diff = np.abs(a - bg).sum(axis=2)
    mask = diff > 24
    ys, xs = np.where(mask)
    return int(xs.min()), int(ys.min()), int(xs.max()) + 1, int(ys.max()) + 1


def art_rgb(src):
    box = content_bbox(src)
    return src.crop(box)


def bg_gradient(size):
    arr = np.zeros((size, size, 3), dtype=np.float32)
    c0 = np.array(BG_TOP, dtype=np.float32)
    c1 = np.array(BG_BOTTOM, dtype=np.float32)
    yy, xx = np.mgrid[0:size, 0:size].astype(np.float32)
    t = (xx + yy) / (2.0 * (size - 1))
    arr = c0 + (c1 - c0) * t[..., None]
    return Image.fromarray(arr.clip(0, 255).astype(np.uint8), "RGB")


def rounded_mask(size, radius_frac=0.223, kind="rounded"):
    s4 = size * 4
    m = Image.new("L", (s4, s4), 0)
    d = ImageDraw.Draw(m)
    if kind == "circle":
        d.ellipse([0, 0, s4 - 1, s4 - 1], fill=255)
    else:
        d.rounded_rectangle([0, 0, s4 - 1, s4 - 1], radius=int(s4 * radius_frac), fill=255)
    return m.resize((size, size), Image.LANCZOS)


def fit_art(art, box_px, canvas_px):
    """art 비율 유지, box_px 정사각 안에 꽉 차게."""
    w, h = art.size
    scale = min(box_px / w, box_px / h)
    nw, nh = max(1, int(round(w * scale))), max(1, int(round(h * scale)))
    resized = art.resize((nw, nh), Image.LANCZOS).convert("RGBA")
    # 가장자리를 부드럽게 페더링해 배경과 이음새 없이 어우러지게 한다.
    mask = Image.new("L", (nw, nh), 0)
    md = ImageDraw.Draw(mask)
    inset = max(2, int(min(nw, nh) * 0.02))
    md.rounded_rectangle([inset, inset, nw - 1 - inset, nh - 1 - inset], radius=int(min(nw, nh) * 0.10), fill=255)
    mask = mask.filter(ImageFilter.GaussianBlur(max(2.0, min(nw, nh) * 0.035)))
    resized.putalpha(mask)
    out = Image.new("RGBA", (canvas_px, canvas_px), (0, 0, 0, 0))
    out.alpha_composite(resized, ((canvas_px - nw) // 2, (canvas_px - nh) // 2))
    return out


def make_legacy(art, size, kind="rounded"):
    bg = bg_gradient(size).convert("RGBA")
    art_layer = fit_art(art, int(size * 0.80), size)
    comp = Image.alpha_composite(bg, art_layer)
    comp.putalpha(rounded_mask(size, TILE_RADIUS_FRAC if kind == "rounded" else 0.223, kind))
    return comp


def make_foreground(art, canvas_px):
    art_px = int(round(canvas_px * ADAPTIVE_ART_DP / ADAPTIVE_CANVAS_DP))
    layer = fit_art(art, art_px, canvas_px)
    return layer


def make_monochrome(art, canvas_px):
    art_px = int(round(canvas_px * ADAPTIVE_ART_DP / ADAPTIVE_CANVAS_DP))
    layer = fit_art(art, art_px, canvas_px)
    a = np.asarray(layer).astype(np.float32)
    alpha = (a[..., 3] > 20).astype(np.float32) * 255.0
    # 안쪽을 꽉 찬 실루엣으로 만들기 위해 살짝 블러
    al = Image.fromarray(alpha.astype(np.uint8), "L").filter(ImageFilter.GaussianBlur(max(0.4, canvas_px / 400.0)))
    glyph = Image.new("RGBA", (canvas_px, canvas_px), (255, 255, 255, 255))
    glyph.putalpha(al)
    return glyph


TILE_RADIUS_FRAC = 0.26


def write_adaptive_xml():
    bg = f"""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path android:pathData="M0,0h108v108h-108z">
        <aapt:attr xmlns:aapt="http://schemas.android.com/aapt" name="android:fillColor">
            <gradient
                android:type="linear"
                android:startX="0"
                android:startY="0"
                android:endX="108"
                android:endY="108"
                android:startColor="#F1F5F9"
                android:endColor="#EBF0F4" />
        </aapt:attr>
    </path>
</vector>
"""
    dd = os.path.join(RES, "drawable")
    os.makedirs(dd, exist_ok=True)
    with open(os.path.join(dd, "ic_launcher_background.xml"), "w", encoding="utf-8") as f:
        f.write(bg)


def main():
    src = load_src()
    art = art_rgb(src)
    densities = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
    for name, scale in densities.items():
        folder = os.path.join(RES, f"mipmap-{name}")
        os.makedirs(folder, exist_ok=True)
        legacy_size = int(round(48 * scale))
        fg_size = int(round(ADAPTIVE_CANVAS_DP * scale))
        make_legacy(art, legacy_size, "rounded").save(os.path.join(folder, "ic_launcher.png"), optimize=True)
        make_legacy(art, legacy_size, "circle").save(os.path.join(folder, "ic_launcher_round.png"), optimize=True)
        make_foreground(art, fg_size).save(os.path.join(folder, "ic_launcher_foreground.png"), optimize=True)
        make_monochrome(art, fg_size).save(os.path.join(folder, "ic_launcher_monochrome.png"), optimize=True)

    write_adaptive_xml()

    # Play 스토어 512 아이콘 — 라운드 타일을 같은 배경으로 채운 정사각(RGB)
    os.makedirs(OUT_STORE, exist_ok=True)
    bg512 = bg_gradient(512).convert("RGBA")
    icon = make_legacy(art, 512, "rounded")
    icon512 = Image.alpha_composite(bg512, icon).convert("RGB")
    icon512.save(os.path.join(OUT_STORE, "icon-512.png"), optimize=True)
    docs_dir = os.path.join(ROOT, "docs")
    os.makedirs(docs_dir, exist_ok=True)
    icon512.save(os.path.join(docs_dir, "icon-512.png"), optimize=True)

    os.makedirs(PREVIEW_DIR, exist_ok=True)
    comp = Image.alpha_composite(bg_gradient(432).convert("RGBA"), make_foreground(art, 432))
    for kind in ("circle", "rounded"):
        m = rounded_mask(432, kind=kind)
        out = Image.new("RGBA", (432, 432), (242, 244, 246, 255))
        out.paste(comp, (0, 0), m)
        out.save(os.path.join(PREVIEW_DIR, f"preview_{kind}.png"))
    print("icons done; art bbox", content_bbox(src), "art size", art.size)


if __name__ == "__main__":
    main()
