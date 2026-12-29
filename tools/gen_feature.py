#!/usr/bin/env python3
"""초간단가계부 Play 스토어 피처 그래픽 (1024×500) 생성.

왼쪽: 앱 아이콘 + 이름 + 한 줄 소개 + 기능 태그
오른쪽: 실제 앱 화면 스크린샷(01_calendar.png)을 휴대폰 목업 안에 넣어 보여 준다.
"""
import os
from PIL import Image, ImageDraw, ImageFont, ImageFilter

STORE = "/workspace/downloads/budget-store-v1.0.0"
OUT = os.path.join(STORE, "feature-graphic-1024x500.png")
ICON = os.path.join(STORE, "icon-512.png")
SHOT = os.path.join(STORE, "screenshots", "01_calendar.png")
FONT = "/usr/share/fonts/pickle-hwp/NotoSansCJKkr-Regular.ttf"
W, H = 1024, 500


def font(sz):
    return ImageFont.truetype(FONT, sz)


def text(draw, xy, s, size, fill, bold=0, anchor="la", spacing=8):
    f = font(size)
    if "\n" in s:
        lines = s.split("\n")
        y = xy[1]
        for line in lines:
            draw.text((xy[0], y), line, font=f, fill=fill, anchor=anchor, stroke_width=bold, stroke_fill=fill)
            y += size + spacing
    else:
        draw.text(xy, s, font=f, fill=fill, anchor=anchor, stroke_width=bold, stroke_fill=fill)


def rounded(draw, box, r, fill, outline=None, width=1):
    draw.rounded_rectangle(box, radius=r, fill=fill, outline=outline, width=width)


def main():
    img = Image.new("RGB", (W, H), (232, 243, 255))
    px = img.load()
    # #E8F3FF → #F7F9FC 부드러운 대각선 그라디언트
    for y in range(H):
        for x in range(W):
            t = (x / W) * 0.65 + (y / H) * 0.35
            r = int(232 + (247 - 232) * t)
            g = int(243 + (249 - 243) * t)
            b = int(255 + (252 - 255) * t)
            px[x, y] = (r, g, b)

    overlay = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    od = ImageDraw.Draw(overlay)
    od.ellipse([560, -170, 1120, 390], fill=(49, 130, 246, 30))
    od.ellipse([-140, 330, 280, 760], fill=(18, 184, 134, 18))
    od.ellipse([430, 320, 700, 590], fill=(49, 130, 246, 18))
    img = Image.alpha_composite(img.convert("RGBA"), overlay).convert("RGB")
    d = ImageDraw.Draw(img)

    icon = Image.open(ICON).convert("RGB").resize((104, 104), Image.LANCZOS)
    mask = Image.new("L", (104, 104), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, 103, 103], radius=26, fill=255)
    img.paste(icon, (58, 54), mask)
    d = ImageDraw.Draw(img)

    text(d, (58, 176), "초간단가계부", 62, (25, 31, 40), bold=2)
    text(d, (62, 266), "3초 수기 입력으로 적는 가장 간단한 가계부\n가계부 달력 · 반복 내역 무제한 · 월 예산 · 통계", 25, (78, 89, 104), bold=1, spacing=10)

    rounded(d, [60, 392, 240, 434], 21, (232, 243, 255), outline=(185, 213, 255), width=2)
    text(d, (150, 413), "3초 수기 입력", 17, (27, 100, 218), bold=1, anchor="mm")
    rounded(d, [250, 392, 410, 434], 21, (255, 255, 255), outline=(225, 229, 234), width=2)
    text(d, (330, 413), "가계부 달력", 17, (78, 89, 104), bold=1, anchor="mm")
    rounded(d, [420, 392, 562, 434], 21, (255, 255, 255), outline=(225, 229, 234), width=2)
    text(d, (491, 413), "10개 언어", 17, (78, 89, 104), bold=1, anchor="mm")

    if os.path.isfile(SHOT):
        shot = Image.open(SHOT).convert("RGB")
        ph_w = 288
        ph_h = int(ph_w * shot.height / shot.width)
        top = 14
        px0, py0, px1, py1 = 700, top, 700 + ph_w, top + ph_h
        shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        sd = ImageDraw.Draw(shadow)
        sd.rounded_rectangle([px0 - 2, py0 + 12, px1 + 2, py1 + 12], radius=40, fill=(25, 31, 40, 46))
        shadow = shadow.filter(ImageFilter.GaussianBlur(20))
        img = Image.alpha_composite(img.convert("RGBA"), shadow).convert("RGB")
        d = ImageDraw.Draw(img)
        rounded(d, [px0 - 8, py0 - 6, px1 + 8, py1 + 8], 40, (25, 31, 40))
        screen = shot.resize((ph_w - 12, int((ph_w - 12) * shot.height / shot.width)), Image.LANCZOS)
        smask = Image.new("L", screen.size, 0)
        ImageDraw.Draw(smask).rounded_rectangle([0, 0, screen.size[0] - 1, screen.size[1] - 1], radius=32, fill=255)
        img.paste(screen, (px0 + 6, py0 + 2), smask)
        d = ImageDraw.Draw(img)
        rounded(d, [px0 + ph_w // 2 - 28, py0 + 9, px0 + ph_w // 2 + 28, py0 + 17], 4, (25, 31, 40))
    img.save(OUT)
    print("saved", OUT, img.size)


if __name__ == "__main__":
    main()
