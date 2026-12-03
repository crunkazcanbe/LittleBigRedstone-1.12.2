# Original 16x16 pixel art in the style of Little Big Redstone (their assets are ARR, so drawn fresh, not copied).
from PIL import Image

BASE = {
    '.': (0, 0, 0, 0),
    'k': (16, 16, 20, 255), 'd': (28, 29, 35, 255), 'm': (42, 44, 52, 255), 'l': (62, 65, 76, 255),
    'g': (112, 116, 128, 255), 'G': (160, 164, 176, 255), 'W': (226, 228, 234, 255),
}
ACCENTS = {   # dark, mid, glow - per dye colour like the original
    'red':   ((110, 12, 8, 255), (200, 30, 20, 255), (255, 92, 70, 255)),
    'white': ((96, 98, 110, 255), (196, 200, 210, 255), (250, 250, 255, 255)),
}

def img(rows, pal):
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    im = Image.new('RGBA', (16, 16))
    for y, r in enumerate(rows):
        for x, c in enumerate(r):
            im.putpixel((x, y), pal[c])
    return im

CHIP_TOP = [
    "llllllllllllllll",
    "lmmmmmmmmmmmmmml",
    "lmHddddddddddHml",
    "lmdPkkkkkkkkPdml",
    "lmdkgkkkkkkgkdml",
    "lmdkkgkddkgkkdml",
    "lmdkkkgdmgkkkdml",
    "lmdkkdmHHmdkkdml",
    "lmdkkdmHHmdkkdml",
    "lmdkkkgmdgkkkdml",
    "lmdkkgkddkgkkdml",
    "lmdkgkkkkkkgkdml",
    "lmdPkkkkkkkkPdml",
    "lmHddddddddddHml",
    "lmmmmmmmmmmmmmml",
    "llllllllllllllll",
]
CHIP_SIDE = [
    "llllllllllllllll",
    "lmmmmmmmmmmmmmml",
    "lmdkkkkkkkkkkdml",
    "lmdkgkkHHkkgkdml",
    "lmdkkgkPPkgkkdml",
    "lmdkkkgddgkkkdml",
    "lmdddddddddddmml",
    "lmmmmmmmmmmmmmml",
    "lGgmmmmmmmmmmgGl",
    "lGGgmmmmmmmmgGGl",
    "lgGGggggggggGGgl",
    "lmgGGGGGGGGGGgml",
    "lmmggggggggggmml",
    "lmdmmmmmmmmmmdml",
    "lddddddddddddddl",
    "llllllllllllllll",
]
AND_GATE = [
    "WWWWWWWWWWWWWWWW",
    "WkkkkkkkkkkkkkkW",
    "WkkkkkkkkkkkkkkW",
    "WkkkkkkkkkkkkkkW",
    "WkWWkWWWWkkkkkkW",
    "WkkkkWkkkWkkkkkW",
    "WkkkkWkkkkWkkkkW",
    "WkkkkWkkkkWWWWkW",
    "WkkkkWkkkkWkkkkW",
    "WkkkkWkkkWkkkkkW",
    "WkWWkWWWWkkkkkkW",
    "WkkkkkkkkkkkkkkW",
    "WkkkkkkkkkkkkkkW",
    "WkkkkkkkkkkkkkkW",
    "WkkkkkkkkkkkkkkW",
    "WWWWWWWWWWWWWWWW",
]
FLOPPY = [
    "................",
    "....kkkkkkkk....",
    "...kmGGGGGmmk...",
    "..kmmGkkGGmmdk..",
    ".kmmmGGGGGmmddk.",
    ".kmmmmmmmmmmddk.",
    "kmmmWWWWWWWWmdk.",
    "kmmmWggggggWmdk.",
    "kPmmWWWWWWWWmdk.",
    "kHPmWggggggWmk..",
    "kHHPWWWWWWWWk...",
    ".kHHPmmmmmmk....",
    "..kPPPmmmmk.....",
    "...kkkkkkk......",
    "................",
    "................",
]
LOGIC_ARRAY = [
    "................",
    "................",
    "......kkkkk.....",
    "....kkGGGGGkk...",
    "..kkGGGGGGGGGk..",
    ".kPGGGGGGGGGgk..",
    ".kHgggGGGGggkk..",
    ".kkkkgggggkkGk..",
    ".kPGkkkkkkGGGk..",
    ".kHggGGGGGGggk..",
    ".kkkkgggggggkk..",
    ".kPGkkkkkkkGGk..",
    ".kHgggGGGGGggk..",
    "..kkkkggggggk...",
    "......kkkkkk....",
    "................",
]

def iso(top, side, s=8):
    T = top.resize((16 * s, 16 * s), Image.NEAREST)
    S = side.resize((16 * s, 16 * s), Image.NEAREST)
    W = 16 * s
    out = Image.new('RGBA', (2 * W, 2 * W), (0, 0, 0, 0))
    top_d = T.rotate(45, expand=True, resample=Image.NEAREST).resize((2 * W, W), Image.NEAREST)
    def shade(im, f):
        im = im.copy(); px = im.load()
        for y in range(im.size[1]):
            for x in range(im.size[0]):
                r, g, b, a = px[x, y]; px[x, y] = (int(r * f), int(g * f), int(b * f), a)
        return im
    left = S.transform((W, W + W // 2), Image.AFFINE, (1, 0, 0, -0.5, 1, 0), resample=Image.NEAREST)
    right = S.transform((W, W + W // 2), Image.AFFINE, (1, 0, 0, 0.5, 1, -W / 2), resample=Image.NEAREST)
    out.alpha_composite(shade(left, 0.85), (0, W // 2))
    out.alpha_composite(shade(right, 0.65), (W, W // 2))
    out.alpha_composite(top_d, (0, 0))
    return out

bg = (36, 40, 62, 255)
rows = []
for colour, (dk, md, gl) in ACCENTS.items():
    pal = dict(BASE, p=dk, P=md, H=gl)
    t = {n: img(r, pal) for n, r in (('top', CHIP_TOP), ('side', CHIP_SIDE), ('and', AND_GATE), ('floppy', FLOPPY), ('array', LOGIC_ARRAY))}
    for n, im in t.items(): im.save(f'{n}_{colour}.png')
    row = Image.new('RGBA', (1200, 300), bg)
    row.alpha_composite(iso(t['top'], t['side']).resize((240, 240), Image.NEAREST), (20, 30))
    x = 290
    for n in ('and', 'floppy', 'array'):
        row.alpha_composite(t[n].resize((192, 192), Image.NEAREST), (x, 55)); x += 300
    rows.append(row)
sheet = Image.new('RGBA', (1200, 600), bg)
for i, r in enumerate(rows): sheet.alpha_composite(r, (0, i * 300))
sheet.save('sheet.png'); print('ok')
