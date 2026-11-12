"""Builds the Kami Staff 3D item model, its wood texture, the menu button sprite, and a preview render.

python gen_staff.py <project dir> <dmz menubuttons.png> <preview.png>
"""
import json, math, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import minipng

project, dmz_buttons, preview_path = sys.argv[1], sys.argv[2], sys.argv[3]
ASSETS = os.path.join(project, 'src/main/resources/assets/kamipath')

# ---- palette, taken from the existing 2D icon
LIGHT = (160, 114, 70, 255)
MID = (122, 82, 48, 255)
DARK = (84, 54, 30, 255)
DEEP = (60, 38, 20, 255)

# ---- 16x16 texture: columns 0-7 shaft bark (vertical grain), columns 8-15 knot wood (rounder, lighter)
import random
random.seed(7)
tex = [[MID] * 16 for _ in range(16)]
for y in range(16):
    for x in range(8):
        base = [MID, LIGHT, MID, DARK, MID, MID, LIGHT, DARK][x]
        if random.random() < 0.18:
            base = DARK if base != DARK else DEEP
        tex[y][x] = base
    for x in range(8, 16):
        cx, cy = x - 11.5, (y % 8) - 3.5
        d = math.hypot(cx, cy)
        base = LIGHT if d < 1.6 else (MID if d < 3.2 else DARK)
        if random.random() < 0.12:
            base = DEEP if base == DARK else DARK
        tex[y][x] = base
# a few knots on the shaft
for (x, y) in ((2, 3), (5, 9), (1, 13)):
    tex[y][x] = DEEP
minipng.write(os.path.join(ASSETS, 'textures/item/kami_staff_wood.png'), tex)


def box(name, frm, to, uv_side, uv_cap, rotation=None):
    faces = {}
    for side in ('north', 'south', 'east', 'west'):
        faces[side] = {'uv': uv_side, 'texture': '#wood'}
    for side in ('up', 'down'):
        faces[side] = {'uv': uv_cap, 'texture': '#wood'}
    element = {'name': name, 'from': frm, 'to': to, 'faces': faces}
    if rotation:
        element['rotation'] = rotation
    return element


SHAFT = [0, 0, 2, 16]
SHAFT2 = [3, 0, 5, 16]
SHAFT3 = [5, 0, 7, 16]
CAP = [1, 1, 3, 3]
KNOT = [8, 0, 12, 4]
KNOT2 = [10, 2, 14, 6]
KNOT3 = [9, 8, 13, 12]
KNOT_CAP = [10, 9, 13, 12]

# A tall walking staff, slightly crooked like Korin's stick: three shaft pieces stepped sideways,
# and a gnarled head made of overlapping knots.
elements = [
    box('shaft_foot', [7.4, -13, 7.4], [8.6, -4, 8.6], SHAFT, CAP),
    box('shaft_low', [7.25, -4, 7.25], [8.75, 6, 8.75], SHAFT2, CAP),
    box('shaft_mid', [7.0, 6, 7.25], [8.5, 15, 8.75], SHAFT3, CAP),
    box('shaft_top', [7.25, 15, 7.25], [8.75, 21, 8.75], SHAFT, CAP),
    box('grip_knot', [6.9, 5.5, 6.9], [8.9, 7, 9.1], KNOT3, KNOT_CAP),
    box('head_core', [6.25, 20.5, 6.5], [9.75, 23.5, 9.5], KNOT, KNOT_CAP),
    box('head_left', [5.0, 21.5, 6.75], [7.25, 24.25, 9.0], KNOT2, KNOT_CAP,
        {'angle': 22.5, 'axis': 'z', 'origin': [6.25, 22.5, 8]}),
    box('head_right', [8.75, 22.0, 7.0], [11.0, 25.0, 9.25], KNOT3, KNOT_CAP,
        {'angle': -22.5, 'axis': 'z', 'origin': [9.75, 23.5, 8]}),
    box('head_crown', [6.75, 23.25, 6.75], [9.0, 25.75, 9.0], KNOT2, KNOT_CAP,
        {'angle': 22.5, 'axis': 'y', 'origin': [8, 24, 8]}),
    box('head_curl', [8.25, 25.0, 7.25], [10.0, 26.5, 8.75], KNOT, KNOT_CAP),
]

display = {
    'thirdperson_righthand': {'rotation': [0, 0, 0], 'translation': [0, 3.5, 0.75], 'scale': [0.85, 0.85, 0.85]},
    'thirdperson_lefthand': {'rotation': [0, 0, 0], 'translation': [0, 3.5, 0.75], 'scale': [0.85, 0.85, 0.85]},
    'firstperson_righthand': {'rotation': [-8, 0, 6], 'translation': [1.5, 2.5, 0.5], 'scale': [0.7, 0.7, 0.7]},
    'firstperson_lefthand': {'rotation': [-8, 0, -6], 'translation': [1.5, 2.5, 0.5], 'scale': [0.7, 0.7, 0.7]},
    'ground': {'rotation': [0, 0, 90], 'translation': [0, 2, 0], 'scale': [0.6, 0.6, 0.6]},
    'fixed': {'rotation': [0, 180, 0], 'translation': [0, -1.5, 0], 'scale': [0.75, 0.75, 0.75]},
    'head': {'rotation': [0, 0, 0], 'translation': [0, 8, 0], 'scale': [0.8, 0.8, 0.8]},
}

model3d = {
    'credit': 'Kami Staff for DMZ Addon: Kami Path. Java block/item model; opens in Blockbench (File > Open Model).',
    'texture_size': [16, 16],
    'textures': {'wood': 'kamipath:item/kami_staff_wood', 'particle': 'kamipath:item/kami_staff_wood'},
    'elements': elements,
    'display': display,
}
M = os.path.join(ASSETS, 'models/item')
json.dump(model3d, open(os.path.join(M, 'kami_staff_3d.json'), 'w', newline='\n'), indent=2)
json.dump({'parent': 'minecraft:item/generated', 'textures': {'layer0': 'kamipath:item/kami_staff'}},
          open(os.path.join(M, 'kami_staff_icon.json'), 'w', newline='\n'), indent=2)
json.dump({
    'loader': 'forge:separate_transforms',
    'gui_light': 'front',
    'base': {'parent': 'kamipath:item/kami_staff_3d'},
    'perspectives': {'gui': {'parent': 'kamipath:item/kami_staff_icon'}},
    'display': display,
}, open(os.path.join(M, 'kami_staff.json'), 'w', newline='\n'), indent=2)

# ---- menu button: DMZ's button plate (the pixel most cells agree on) with the staff icon on it
w, h, rows = minipng.read(dmz_buttons)
_, _, icon = minipng.read(os.path.join(ASSETS, 'textures/item/kami_staff.png'))
from collections import Counter
sheet = [[(0, 0, 0, 0)] * 256 for _ in range(256)]
for cy in (0, 20):
    for y in range(20):
        for x in range(20):
            votes = Counter(rows[cy + y][cx + x] for cx in range(0, 160, 20))
            sheet[cy + y][x] = votes.most_common(1)[0][0]
    for y in range(16):
        for x in range(16):
            if icon[y][x][3] > 0:
                sheet[cy + 2 + y][2 + x] = icon[y][x]
os.makedirs(os.path.join(ASSETS, 'textures/gui'), exist_ok=True)
minipng.write(os.path.join(ASSETS, 'textures/gui/menu_button.png'), sheet)

# ---- preview: front view and 3/4 view, painter's algorithm, 12 px per model unit
S = 12
W, H = 2 * 22 * S, 44 * S
img = [[(40, 44, 52, 255)] * W for _ in range(H)]


def rot(p, r):
    if not r:
        return p
    a = math.radians(r['angle'])
    o = r['origin']
    x, y, z = p[0] - o[0], p[1] - o[1], p[2] - o[2]
    c, s = math.cos(a), math.sin(a)
    if r['axis'] == 'z':
        x, y = x * c - y * s, x * s + y * c
    elif r['axis'] == 'y':
        x, z = x * c + z * s, -x * s + z * c
    else:
        y, z = y * c - z * s, y * s + z * c
    return (x + o[0], y + o[1], z + o[2])


def quads(yaw):
    out = []
    cy, sy = math.cos(yaw), math.sin(yaw)
    for e in elements:
        f, t = e['from'], e['to']
        c = [[(f[0], t[0])[i], (f[1], t[1])[j], (f[2], t[2])[k]] for i in (0, 1) for j in (0, 1) for k in (0, 1)]
        c = [rot(p, e.get('rotation')) for p in c]
        v = []
        for p in c:
            x, y, z = p[0] - 8, p[1], p[2] - 8
            v.append((x * cy + z * sy, y, -x * sy + z * cy))
        faces = {'west': (0, 1, 3, 2), 'east': (4, 5, 7, 6), 'down': (0, 1, 5, 4), 'up': (2, 3, 7, 6), 'north': (0, 2, 6, 4), 'south': (1, 3, 7, 5)}
        shade = {'west': 0.7, 'east': 0.7, 'down': 0.5, 'up': 1.0, 'north': 0.85, 'south': 0.85}
        colour = LIGHT if 'head' in e['name'] or 'knot' in e['name'] else MID
        for name, idx in faces.items():
            pts = [v[i] for i in idx]
            depth = sum(p[2] for p in pts) / 4
            out.append((depth, [(p[0], p[1]) for p in pts], tuple(int(ch * shade[name]) for ch in colour[:3]) + (255,)))
    return sorted(out, key=lambda q: q[0])


def fill(poly, colour, ox):
    xs = [ox + p[0] * S for p in poly]
    ys = [H - (p[1] + 15) * S for p in poly]
    for py in range(max(0, int(min(ys))), min(H, int(max(ys)) + 1)):
        hits = []
        for i in range(4):
            x1, y1, x2, y2 = xs[i], ys[i], xs[(i + 1) % 4], ys[(i + 1) % 4]
            if (y1 <= py + 0.5 < y2) or (y2 <= py + 0.5 < y1):
                hits.append(x1 + (py + 0.5 - y1) * (x2 - x1) / (y2 - y1))
        hits.sort()
        for a, b in zip(hits[::2], hits[1::2]):
            for px in range(max(0, int(a)), min(W, int(b) + 1)):
                img[py][px] = colour


for n, yaw in enumerate((0.0, math.radians(35))):
    for depth, poly, colour in quads(yaw):
        fill(poly, colour, 11 * S + n * 22 * S)
minipng.write(preview_path, img)
print('ok')
