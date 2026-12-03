# Item textures, our own art in Little Big Redstone's style (white symbol on a black tile with a white frame).
import os, sys
from PIL import Image

K, W, R, r, G = (16, 16, 20, 255), (232, 234, 240, 255), (214, 32, 22, 255), (120, 14, 10, 255), (110, 114, 126, 255)

def tile(sym):
    """sym: 10x10 art ('#' = white) centred in a framed 16x16 tile"""
    im = Image.new('RGBA', (16, 16), K)
    for i in range(16):
        for p in ((i, 0), (i, 15), (0, i), (15, i)): im.putpixel(p, W)
    for y, row in enumerate(sym):
        for x, ch in enumerate(row):
            if ch == '#': im.putpixel((3 + x, 3 + y), W)
    return im

def art(rows, pal):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in pal: im.putpixel((x, y), pal[ch])
    return im

SYMS = {
    'and_gate':  ["          ", "##  ####  ", "    #   # ", "    #    #", "    #    #", "    #    #", "    #    #", "    #   # ", "##  ####  ", "          "],
    'or_gate':   ["          ", "##  ###   ", "     # #  ", "      # # ", "      #  #", "      #  #", "      # # ", "     # #  ", "##  ###   ", "          "],
    'xor_gate':  ["          ", "## # ###  ", "    # # # ", "     # # #", "     #   #", "     #   #", "     # # #", "    # # # ", "## # ###  ", "          "],
    'nand_gate': ["          ", "## ###    ", "   #  #   ", "   #   #  ", "   #   ## ", "   #   ###", "   #   ## ", "   #  #   ", "## ###    ", "          "],
    'nor_gate':  ["          ", "## ##     ", "    ##    ", "     ##   ", "     # ## ", "     # ###", "     ## # ", "    ##    ", "## ##     ", "          "],
    'not_gate':  ["          ", "   #      ", "   ##     ", "   # #    ", "## #  ##  ", "   #  ### ", "   # #    ", "   ##     ", "   #      ", "          "],
    'io':        ["          ", " ###  ### ", "  #  #   #", "  #  #   #", "  #  #   #", "  #  #   #", "  #  #   #", "  #  #   #", " ###  ### ", "          "],
}

BIT = ["................", "................", "................", "................", "................", "......rrrr......",
       ".....rRRRRr.....", ".....rRHHRr.....", ".....rRHRRr.....", ".....rRRRRr.....", "......rrrr......",
       "................", "................", "................", "................", "................"]
BOARD = ["................", "................", ".kkkkkkkkkkkkkk.", ".kggggggggggggk.", ".kgRRgggRgggRgk.", ".kggRgggRggRggk.",
         ".kgggRRRRRRgggk.", ".kgggRkkkkRgggk.", ".kgRRRkHHkRRRgk.", ".kgggRkkkkRgggk.", ".kgggRRRRRRgggk.",
         ".kggRgggRggRggk.", ".kgRRgggRgggRgk.", ".kggggggggggggk.", ".kkkkkkkkkkkkkk.", "................"]

out = os.path.join(sys.argv[1] if len(sys.argv) > 1 else '.', 'src/main/resources/assets/littlebigredstone/textures/items')
os.makedirs(out, exist_ok=True)
for name, sym in SYMS.items(): tile(sym).save(f'{out}/{name}.png')
art(BIT, {'r': r, 'R': R, 'H': (255, 120, 100, 255)}).save(f'{out}/redstone_bit.png')
art(BOARD, {'k': K, 'g': (34, 70, 44, 255), 'R': (200, 150, 40, 255), 'H': R}).save(f'{out}/redstone_circuit_board.png')
print('wrote', len(SYMS) + 2, 'item textures')
