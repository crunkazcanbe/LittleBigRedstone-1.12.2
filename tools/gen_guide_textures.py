# Guide book item texture, our own art: a dark book with a red spine and a little chip on the cover.
import os, sys
from PIL import Image

PAL = {
    'k': (16, 16, 20, 255),      # outline
    'c': (42, 44, 52, 255),      # cover
    'h': (62, 65, 76, 255),      # cover highlight
    'R': (176, 36, 24, 255),     # spine / accent red
    'r': (110, 20, 14, 255),     # spine shadow
    'p': (230, 232, 238, 255),   # pages
    'q': (170, 172, 180, 255),   # page edge shade
    'W': (232, 234, 240, 255),   # chip pins
    'g': (255, 106, 85, 255),    # chip core
}
BOOK = [
    "................",
    "..kkkkkkkkkkkk..",
    ".krRhhhhhhhhhck.",
    ".krRcccccccccck.",
    ".krRccW.W.Wccck.",
    ".krRckkkkkkkcck.",
    ".krRWkggggkWcck.",
    ".krRckgRRgkcck..",
    ".krRWkggggkWcck.",
    ".krRckkkkkkkcck.",
    ".krRccW.W.Wccck.",
    ".krRcccccccccck.",
    ".krRcccccccccck.",
    ".krRpppppppppqk.",
    "..kkkkkkkkkkkk..",
    "................",
]
# '.' inside the cover = cover colour, outside = transparent
def draw(rows):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in PAL: im.putpixel((x, y), PAL[ch])
            elif ch == '.' and 'k' in row[:x] and 'k' in row[x + 1:]: im.putpixel((x, y), PAL['c'])
    return im

out = os.path.join(sys.argv[1] if len(sys.argv) > 1 else '.', 'src/main/resources/assets/littlebigredstone/textures/items')
os.makedirs(out, exist_ok=True)
draw(BOOK).save(f'{out}/guide_book.png')
print('wrote guide_book.png')
