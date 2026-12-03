# HUD / tooltip slot atlas, our own art (floppy-disk "items needed" overlay + contents tooltips).
#   (0,0)  slot        (0,18) "more items" slot (dark)
#   (18,0) have-it tick (green, top-right)   (18,18) missing cross (red, top-right)
import os
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/littlebigredstone/textures/gui/hud_slots.png')
DARK, MID, LIGHT, DEEP = (55, 55, 55, 255), (139, 139, 139, 255), (255, 255, 255, 255), (72, 72, 78, 255)
INK = (20, 20, 24, 255)

im = Image.new('RGBA', (64, 64), (0, 0, 0, 0))

def slot(ox, oy, fill):
    for y in range(18):
        for x in range(18):
            c = fill
            if x == 0 or y == 0: c = DARK
            if x == 17 or y == 17: c = LIGHT
            if (x, y) in ((17, 0), (0, 17)): c = MID
            im.putpixel((ox + x, oy + y), c)

def mark(ox, oy, rows, pal):
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in pal: im.putpixel((ox + 18 - len(row) + x, oy + y), pal[ch])

slot(0, 0, MID)
slot(0, 18, DEEP)
# dark outline so the marks read on any item
mark(18, 0, ["    oo",
             "   o#o",
             "o o#o ",
             "o#o#o ",
             " o#o  ",
             "  o   "], {'#': (64, 220, 80, 255), 'o': INK})
mark(18, 18, ["o   o ",
              "#o o# ",
              "o#o#o ",
              " o#o  ",
              "o#o#o ",
              "#o o# "], {'#': (235, 50, 40, 255), 'o': INK})
im.save(OUT)
print('wrote', os.path.normpath(OUT))
