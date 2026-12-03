# Microchip textures for all 16 dye colours, our own art in Little Big Redstone's style (their assets are ARR).
# Pixel layouts from tools/art_samples.py (approved by her 11-29); accents = vanilla dye colours.
import importlib.util, os, sys
from PIL import Image
here = os.path.dirname(os.path.abspath(__file__))
spec = importlib.util.spec_from_file_location('art', os.path.join(here, 'art_samples.py'))
art = importlib.util.module_from_spec(spec)
cwd = os.getcwd(); os.chdir('/tmp'); spec.loader.exec_module(art); os.chdir(cwd)   # (its demo sheet goes to /tmp)

DYES = {  # vanilla 1.12 dye colours (EnumDyeColor colorValue)
    'white': 0xF9FFFE, 'orange': 0xF9801D, 'magenta': 0xC74EBD, 'light_blue': 0x3AB3DA, 'yellow': 0xFED83D,
    'lime': 0x80C71F, 'pink': 0xF38BAA, 'gray': 0x474F52, 'silver': 0x9D9D97, 'cyan': 0x169C9C,
    'purple': 0x8932B8, 'blue': 0x3C44AA, 'brown': 0x835432, 'green': 0x5E7C16, 'red': 0xB02E26, 'black': 0x1D1D21,
}
def rgb(h): return ((h >> 16) & 255, (h >> 8) & 255, h & 255)
def mix(c, t, f): return tuple(int(c[i] + (t[i] - c[i]) * f) for i in range(3))

BOTTOM = ["l" * 16] + ["l" + "m" * 14 + "l"] + ["lm" + "d" * 12 + "ml" for _ in range(12)] + ["l" + "m" * 14 + "l", "l" * 16]

out = os.path.join(sys.argv[1] if len(sys.argv) > 1 else '.', 'src/main/resources/assets/littlebigredstone/textures/blocks/microchip')
os.makedirs(out, exist_ok=True)
for name, hexv in DYES.items():
    c = rgb(hexv)
    if name == 'black': c = (70, 70, 84)               # black accents would vanish on the dark body
    pal = dict(art.BASE, p=mix(c, (0, 0, 0), 0.45) + (255,), P=c + (255,), H=mix(c, (255, 255, 255), 0.45) + (255,))
    art.img(art.CHIP_TOP, pal).save(f'{out}/top_{name}.png')
    art.img(art.CHIP_SIDE, pal).save(f'{out}/side_{name}.png')
art.img(BOTTOM, dict(art.BASE)).save(f'{out}/bottom.png')
print('wrote', len(DYES) * 2 + 1, 'textures to', out)

# floppy disks + logic arrays, all 16 colours (approved layouts from art_samples.py)
iout = os.path.join(sys.argv[1] if len(sys.argv) > 1 else '.', 'src/main/resources/assets/littlebigredstone/textures/items')
os.makedirs(iout, exist_ok=True)
for name, hexv in DYES.items():
    c = rgb(hexv)
    if name == 'black': c = (70, 70, 84)
    pal = dict(art.BASE, p=mix(c, (0, 0, 0), 0.45) + (255,), P=c + (255,), H=mix(c, (255, 255, 255), 0.45) + (255,))
    art.img(art.FLOPPY, pal).save(f'{iout}/floppy_disk_{name}.png')
    art.img(art.LOGIC_ARRAY, pal).save(f'{iout}/logic_array_{name}.png')
print('wrote', len(DYES) * 2, 'floppy/array textures')
