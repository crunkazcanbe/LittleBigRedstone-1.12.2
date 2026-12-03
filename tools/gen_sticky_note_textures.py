# Sticky note textures, our own pixel art in Little Big Redstone's look (their PNGs are ARR, never copied).
# Writes: items/sticky_note_<colour>.png + sticky_note_text.png, entity/sticky_note_<colour>.png + sticky_note_text.png,
#         gui/sticky_note/background_<colour>.png (64x64 nine-slice, 21 px border) + pin_<colour>.png (32x32),
#         gui/note_board.png (176x90 inventory panel) + gui/note_board_hud.png (180x180 HUD note placeholder).
# Usage: python3 tools/gen_sticky_note_textures.py [project root]
import os, sys
from PIL import Image, ImageDraw

DYES = {  # vanilla 1.12 dye colours (EnumDyeColor colorValue), names = EnumDyeColor.getName()
    'white': 0xF9FFFE, 'orange': 0xF9801D, 'magenta': 0xC74EBD, 'light_blue': 0x3AB3DA, 'yellow': 0xFED83D,
    'lime': 0x80C71F, 'pink': 0xF38BAA, 'gray': 0x474F52, 'silver': 0x9D9D97, 'cyan': 0x169C9C,
    'purple': 0x8932B8, 'blue': 0x3C44AA, 'brown': 0x835432, 'green': 0x5E7C16, 'red': 0xB02E26, 'black': 0x1D1D21,
}
def rgb(h): return ((h >> 16) & 255, (h >> 8) & 255, h & 255)
def mix(c, t, f): return tuple(int(c[i] + (t[i] - c[i]) * f) for i in range(3))
def mul(c, f): return tuple(max(0, min(255, int(v * f))) for v in c)
def a(c, alpha=255): return c + (alpha,)

def palette(name):
    """paper shades: hi (bevel), base, shade (bottom band), dark (fold edge), line (outline)"""
    d = rgb(DYES[name])
    base = (236, 236, 230) if name == 'white' else (58, 58, 64) if name == 'black' else mix(d, (255, 255, 255), 0.22)
    hi = mix(base, (255, 255, 255), 0.45)
    return {'hi': hi, 'base': base, 'shade': mul(base, 0.86), 'dark': mul(base, 0.68), 'line': mul(base, 0.5) if name != 'black' else (24, 24, 28)}

root = sys.argv[1] if len(sys.argv) > 1 else '.'
tex = os.path.join(root, 'src/main/resources/assets/littlebigredstone/textures')
for sub in ('items', 'entity', 'gui/sticky_note'): os.makedirs(os.path.join(tex, sub), exist_ok=True)

def background(p):
    """64x64 note: outline, top/left bevel, darker bottom band, dog-ear folded at the bottom-right (inside the 21 px corner)"""
    im = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    px = im.load()
    for y in range(64):
        for x in range(64):
            edge = x in (0, 63) or y in (0, 63)
            c = p['line'] if edge else p['hi'] if (x == 1 or y == 1) else p['shade'] if y >= 52 else p['base']
            px[x, y] = a(c)
    c = 13                                   # dog-ear size
    o = 64 - c
    for y in range(o, 64):
        for x in range(o, 64):
            d = (x - o) + (y - o)
            if d >= c: px[x, y] = (0, 0, 0, 0)                     # torn-off corner
            elif d == c - 1: px[x, y] = a(p['line'])                # diagonal fold edge
            elif x == o or y == o: px[x, y] = a(p['dark'])          # flap edges
            else: px[x, y] = a(p['hi'] if d < 4 else p['base'])    # the flap, lit near the crease
    return im

def pin(p):
    im = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    g = ImageDraw.Draw(im)
    g.ellipse((10, 9, 25, 24), fill=(0, 0, 0, 70))                  # shadow on the paper
    g.ellipse((8, 6, 23, 21), fill=a(p['line']))                     # rim
    g.ellipse((9, 7, 22, 20), fill=a(mix(p['dark'], (200, 40, 40), 0.55)))
    g.ellipse((11, 9, 20, 18), fill=a(mix(p['base'], (230, 70, 60), 0.6)))
    g.ellipse((12, 9, 15, 12), fill=(255, 236, 230, 255))          # shine
    return im

def item(p):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = im.load()
    for y in range(2, 15):
        for x in range(1, 14):
            edge = x in (1, 13) or y in (2, 14)
            px[x, y] = a(p['line'] if edge else p['hi'] if y == 3 else p['shade'] if y >= 12 else p['base'])
    for y in range(11, 15):                    # dog-ear, 4 px
        for x in range(10, 14):
            d = (x - 10) + (y - 11)
            if d >= 4: px[x, y] = (0, 0, 0, 0)
            elif d == 3 or x == 10 or y == 11: px[x, y] = a(p['line'] if d == 3 else p['dark'])
            else: px[x, y] = a(p['hi'])
    px[7, 1] = a(p['line']); px[7, 2] = (150, 40, 40, 255); px[6, 2] = a(p['line']); px[8, 2] = a(p['line'])   # pin
    return im

def item_text():
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, (x0, x1) in ((5, (3, 11)), (7, (3, 9)), (9, (3, 10)), (11, (3, 7))):
        for x in range(x0, x1 + 1): im.putpixel((x, y), (255, 255, 255, 255))
    return im

def entity(p):
    """16x16: back face at (0,0) 7x7, front face at (0,7) 7x7 (front: pin on top, dog-ear bottom-right)"""
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = im.load()
    for y in range(7):
        for x in range(7): px[x, y] = a(p['shade'] if (x + y) % 5 else p['dark'])
    for y in range(7):
        for x in range(7):
            c = p['hi'] if y == 0 else p['shade'] if y >= 5 else p['base']
            if x == 6 or y == 6: c = p['dark']
            px[x, 7 + y] = a(c)
    px[6, 13] = (0, 0, 0, 0); px[5, 13] = a(p['line']); px[6, 12] = a(p['line']); px[5, 12] = a(p['hi'])   # dog-ear
    px[3, 7] = (150, 40, 40, 255)                                                                              # pin
    return im

def entity_text():
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, (x0, x1) in ((9, (1, 5)), (11, (1, 3))):
        for x in range(x0, x1 + 1): im.putpixel((x, y), (255, 255, 255, 255))
    return im

def note_board_panel():
    """vanilla-style 176x90 inventory panel (3 rows + hotbar, slots at 8,8) on a 256x256 sheet"""
    im = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    g = ImageDraw.Draw(im)
    W, H = 176, 90
    g.rectangle((1, 1, W - 2, H - 2), fill=(198, 198, 198, 255))
    g.line((2, 0, W - 4, 0), fill=(0, 0, 0, 255)); g.line((2, H - 1, W - 3, H - 1), fill=(0, 0, 0, 255))
    g.line((0, 2, 0, H - 4), fill=(0, 0, 0, 255)); g.line((W - 1, 3, W - 1, H - 3), fill=(0, 0, 0, 255))
    for p in ((1, 1), (W - 3, 1), (W - 2, 2), (1, H - 3), (2, H - 2), (W - 2, H - 2)): g.point(p, fill=(0, 0, 0, 255))
    g.rectangle((1, 2, 2, H - 4), fill=(255, 255, 255, 255)); g.rectangle((2, 1, W - 4, 2), fill=(255, 255, 255, 255))
    g.rectangle((W - 3, 3, W - 2, H - 3), fill=(85, 85, 85, 255)); g.rectangle((3, H - 3, W - 3, H - 2), fill=(85, 85, 85, 255))
    g.point((W - 3, 2), fill=(198, 198, 198, 255)); g.point((2, H - 3), fill=(198, 198, 198, 255))
    def slot(x, y):
        g.rectangle((x, y, x + 17, y + 17), fill=(139, 139, 139, 255))
        g.line((x, y, x + 16, y), fill=(55, 55, 55, 255)); g.line((x, y, x, y + 16), fill=(55, 55, 55, 255))
        g.line((x + 1, y + 17, x + 17, y + 17), fill=(255, 255, 255, 255)); g.line((x + 17, y + 1, x + 17, y + 17), fill=(255, 255, 255, 255))
    for r in range(3):
        for c in range(9): slot(7 + c * 18, 7 + r * 18)
    for c in range(9): slot(7 + c * 18, 65)
    return im

def hud_placeholder():
    """180x180 dashed frame with corner brackets and an eye: where looked-at notes show on the HUD"""
    im = Image.new('RGBA', (180, 180), (255, 255, 255, 36))
    g = ImageDraw.Draw(im)
    for i in range(0, 180, 12):
        for t in range(2):
            g.line((i, t, min(i + 6, 179), t), fill=(255, 255, 255, 220)); g.line((i, 179 - t, min(i + 6, 179), 179 - t), fill=(255, 255, 255, 220))
            g.line((t, i, t, min(i + 6, 179)), fill=(255, 255, 255, 220)); g.line((179 - t, i, 179 - t, min(i + 6, 179)), fill=(255, 255, 255, 220))
    for cx, cy, dx, dy in ((6, 6, 1, 1), (173, 6, -1, 1), (6, 173, 1, -1), (173, 173, -1, -1)):
        g.rectangle((min(cx, cx + dx * 24), min(cy, cy + dy * 3), max(cx, cx + dx * 24), max(cy, cy + dy * 3)), fill=(255, 255, 255, 255))
        g.rectangle((min(cx, cx + dx * 3), min(cy, cy + dy * 24), max(cx, cx + dx * 3), max(cy, cy + dy * 24)), fill=(255, 255, 255, 255))
    g.ellipse((60, 72, 120, 108), outline=(255, 255, 255, 255), width=4)
    g.ellipse((80, 80, 100, 100), fill=(255, 255, 255, 255))
    return im

for name in DYES:
    p = palette(name)
    item(p).save(f'{tex}/items/sticky_note_{name}.png')
    entity(p).save(f'{tex}/entity/sticky_note_{name}.png')
    background(p).save(f'{tex}/gui/sticky_note/background_{name}.png')
    pin(p).save(f'{tex}/gui/sticky_note/pin_{name}.png')
item_text().save(f'{tex}/items/sticky_note_text.png')
entity_text().save(f'{tex}/entity/sticky_note_text.png')
note_board_panel().save(f'{tex}/gui/note_board.png')
hud_placeholder().save(f'{tex}/gui/note_board_hud.png')
print('wrote', len(DYES) * 4 + 4, 'sticky note textures')
