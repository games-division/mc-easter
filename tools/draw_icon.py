"""
Draw the Easter Burrow icon, or one of the two designs that weren't chosen (kept in art/ideas).
  burrow-door: the Easter Bunny at the door of his burrow, with a basket of eggs. The icon.
  hatching:    the Bunny popping out of a big painted egg.
  looking-in:  his egg house, seen through the egg-shaped arch. Hard to read when small, but it became the banner.
  banner:      looking-in made wide (3:1), with the name in block letters and the factory's belt running past.
A small voxel ray caster (after Christmas Eaves' tools/draw_icon.py): perspective, shadows, ambient occlusion, glow. All original art, no game assets.
Usage: uv run --with pillow --with numpy python -I tools/draw_icon.py <out.png> [design, default burrow-door] [render size (height), default 1536; 1200 for the banner]
Writes <out.png> at 1024 px and <out>-512.png (the size the mod ships). The banner is written once, at 2400 x 800.
"""
import sys
import numpy as np
from PIL import Image, ImageFilter
rnd = np.random.default_rng(28)
NX, NY, NZ = 480 if "banner" in sys.argv[2:3] else 160, 150, 160
dims = np.array([NX, NY, NZ])
col = np.zeros((NX, NY, NZ, 3), np.float32); solid = np.zeros((NX, NY, NZ), bool)
glow = np.zeros((NX, NY, NZ), np.float32); hero = np.zeros((NX, NY, NZ), bool); lights = []
G = 6
def rgb(c): return np.array(c, np.float32) / 255
def noise(shape, v): return 1 + rnd.choice([-1.0, -.4, 0, 0, .5, 1.0], shape)[..., None] * v
def put(m, c, vary=.05, emit=0., h=True):
    """m: mask over the grid; c: a colour, or an array of colours per voxel of the mask."""
    n = int(m.sum()); c = np.asarray(c, np.float32); c = c / 255 if c.max() > 1.01 else c
    col[m] = np.clip(c * noise((n,), vary), 0, 1); solid[m] = True; glow[m] = emit; hero[m] = h
def box(x0, y0, z0, x1, y1, z1, c, vary=.05, emit=0., h=True):
    x0, y0, z0 = max(0, int(x0)), max(0, int(y0)), max(0, int(z0)); s = np.s_[x0:int(x1), y0:int(y1), z0:int(z1)]
    col[s] = np.clip(rgb(c) * noise(solid[s].shape, vary), 0, 1); solid[s] = True; glow[s] = emit; hero[s] = h
X, Y, Z = np.meshgrid(np.arange(NX) + .5, np.arange(NY) + .5, np.arange(NZ) + .5, indexing="ij")
def ell(cx, cy, cz, rx, ry, rz, p=2.6): return (np.abs((X - cx) / rx) ** p + np.abs((Y - cy) / ry) ** p + np.abs((Z - cz) / rz) ** p) < 1
def clear(m): solid[m] = False; glow[m] = 0; hero[m] = False
def eggr(t, R): return R * np.sqrt(np.clip(1 - (2 * t - 1) ** 2, 0, 1)) * (1 - .17 * (2 * t - 1) - .03)
def eggmask(cx, y0, cz, R, H, shrink=0.):
    t = (Y - y0) / H
    return (t > 0) & (t < 1) & (np.hypot(X - cx, Z - cz) < eggr(t, R) - shrink)
WHITE, PINK, BLUE, YEL, LIME, LILAC = (250, 246, 238), (244, 116, 170), (72, 178, 232), (255, 208, 64), (140, 208, 74), (176, 132, 226)
def paint(cx, y0, cz, H, m, pal, style=0):
    """Painted-egg colours for the voxels of m."""
    t = (Y[m] - y0) / H; a = np.arctan2(X[m] - cx, Z[m] - cz) / (2 * np.pi)
    P = [rgb(c) for c in pal]; c = np.tile(P[0], (len(t), 1))
    def band(lo, hi, i): c[(t >= lo) & (t < hi)] = P[i]
    n = 12 if H > 40 else 6
    zig = np.abs(((a * n) % 1) - .5) * 2
    if style == 0:
        band(0, .14, 1); band(.14, .19, 2)
        c[(np.abs(t - (.30 + .07 * zig)) < .035)] = P[1]
        band(.44, .47, 3); band(.47, .60, 2)
        c[(np.hypot((((a * n) % 1) - .5) * 1.0, (t - .535) * 9) < .32)] = P[0]
        band(.60, .63, 3); c[(np.abs(t - (.70 + .06 * zig)) < .03)] = P[4]
        band(.84, .88, 2); band(.88, 1, 1)
    elif style == 1:
        for i, k in enumerate(np.arange(.1, 1, .2)): band(k, k + .1, 1 + i % 3)
    else:
        c[(np.hypot(((a * n + .5 * (np.floor(t * 6) % 2)) % 1) - .5, ((t * 6) % 1) - .5) < .3)] = P[1]
        band(.44, .56, 2)
    return c
def egg(cx, y0, cz, R, H, pal, style=0):
    m = eggmask(cx, y0, cz, R, H); put(m, paint(cx, y0, cz, H, m, pal, style), .03)
FUR, FUR2, EARIN = (252, 248, 242), (228, 220, 214), (248, 160, 184)
def head(cx, cy, cz, s=1.):
    """The Easter Bunny's head, facing z: cy is the middle of the head."""
    put(ell(cx, cy, cz, 13 * s, 11.5 * s, 11 * s, 3), FUR, .025)
    put(ell(cx - 5 * s, cy - 5 * s, cz + 8 * s, 5.5 * s, 4 * s, 5 * s), FUR, .02); put(ell(cx + 5 * s, cy - 5 * s, cz + 8 * s, 5.5 * s, 4 * s, 5 * s), FUR, .02)
    f = cz + 10.5 * s
    for g in (-1, 1):
        put(ell(cx + g * 6 * s, cy + 2.5 * s, f - 1 * s, 2.5 * s, 3.9 * s, 2.6 * s, 3), (44, 30, 48), .0)
        put(ell(cx + g * 6 * s - .9 * s, cy + 4 * s, f + .7 * s, 1.2 * s, 1.3 * s, 1.4 * s, 3), (255, 255, 255), 0, .6)
        put(ell(cx + g * 10 * s, cy - 3.2 * s, f - 3 * s, 2.6 * s, 1.8 * s, 2.6 * s), (252, 176, 190), .02)
    put(ell(cx, cy - 2.2 * s, cz + 13 * s, 2.3 * s, 1.7 * s, 1.8 * s), (240, 98, 138), .0)
    box(cx - 2 * s, cy - 10.5 * s, cz + 10 * s, cx + 2 * s, cy - 7.4 * s, cz + 12 * s, (255, 255, 255), 0)
    # one ear up, one flopped over
    put(ell(cx - 6 * s, cy + 21 * s, cz - 1 * s, 4.4 * s, 15 * s, 3 * s), FUR, .025); put(ell(cx - 6 * s, cy + 21 * s, cz + 1.7 * s, 2.4 * s, 11.5 * s, 1.6 * s), EARIN, .02)
    put(ell(cx + 6.5 * s, cy + 15 * s, cz - 1 * s, 4.4 * s, 9.5 * s, 3 * s), FUR, .025); put(ell(cx + 6.5 * s, cy + 15.5 * s, cz + 1.7 * s, 2.4 * s, 7 * s, 1.6 * s), EARIN, .02)
    put(ell(cx + 13 * s, cy + 20 * s, cz + .5 * s, 8.5 * s, 4.2 * s, 3.2 * s), FUR, .025); put(ell(cx + 17.5 * s, cy + 14.5 * s, cz + 1 * s, 4 * s, 7.5 * s, 3 * s), FUR, .025)
    put(ell(cx + 17.5 * s, cy + 14.2 * s, cz + 3.4 * s, 2.2 * s, 5.4 * s, 1.5 * s), EARIN, .02)
def body(cx, y0, cz, s=1.):
    """Body and feet, waistcoat, bow tie; the neck is at y0 + 27 s."""
    for g in (-1, 1): put(ell(cx + g * 6.5 * s, y0 + 2.5 * s, cz + 4 * s, 5 * s, 3 * s, 7.5 * s), FUR2, .02)
    m = ell(cx, y0 + 15 * s, cz, 12 * s, 14 * s, 9.5 * s); put(m, FUR, .02)
    w = m & (Y > y0 + 8 * s); put(w & ((np.abs(X - cx) > 3.2 * s) | (Z < cz)), LILAC, .04)
    for k in (12, 17): put(ell(cx - 5 * s, y0 + k * s, cz + 9 * s, 1.2 * s, 1.2 * s, 1.5 * s), YEL, 0)
    for g in (-1, 1): put(ell(cx + g * 4.4 * s, y0 + 25 * s, cz + 9.5 * s, 4 * s, 3.2 * s, 2.4 * s, 3), PINK, .03)
    put(ell(cx, y0 + 25 * s, cz + 10 * s, 1.8 * s, 1.8 * s, 2.6 * s), (206, 66, 126), 0)
def basket(cx, y0, cz, s=1.):
    m = ell(cx, y0 + 6 * s, cz, 10 * s, 7 * s, 8 * s, 4) & (Y < y0 + 9 * s)
    k = ((np.floor(X[m] / 2) + np.floor(Y[m] / 2) + np.floor(Z[m] / 2)) % 2)[:, None]; put(m, k * rgb((206, 146, 76)) + (1 - k) * rgb((166, 106, 52)), .05)
    for dx, dz, p, st in ((-5, 2, (PINK, WHITE, YEL, BLUE), 1), (0, 4, (YEL, WHITE, BLUE, PINK), 1), (5, 1, (BLUE, WHITE, LIME, PINK), 1), (0, -3, (LIME, WHITE, PINK, YEL), 1)):
        egg(cx + dx * s, y0 + 5 * s, cz + dz * s, 4 * s, 9.5 * s, p, st)
    r = np.hypot(X - cx, (Y - y0 - 8 * s) * .8); put((np.abs(r - 9.5 * s) < 1.1 * s) & (np.abs(Z - cz) < 1.4 * s) & (Y > y0 + 8 * s), (190, 130, 66), .06)
def ground(c=(96, 176, 62)):
    box(0, 0, 0, NX, G - 1, NZ, (126, 86, 54), .08, 0, False); box(0, G - 1, 0, NX, G, NZ, c, .09, 0, False)
def flower(x, y, z, c, big=False):
    x, y, z = int(x), int(y), int(z); box(x, y, z, x + 1, y + 4, z + 1, (70, 140, 50), 0, 0, False)
    for a, b in ((-1, 0), (1, 0), (0, -1), (0, 1)): box(x + a, y + 4, z + b, x + a + 1, y + 6, z + b + 1, c, .03, 0, False)
    box(x, y + 4, z, x + 1, y + 6 + big, z + 1, YEL if c != YEL else (240, 150, 40), 0, 0, False)
noshade = np.zeros((NX, NY, NZ), bool)  # what throws no shadow
def cast(O, D, limit, solid=solid):
    n = len(D); D = np.where(np.abs(D) < 1e-9, 1e-9, D); t0, t1 = (0 - O) / D, (dims - O) / D
    near, far = np.minimum(t0, t1), np.maximum(t0, t1); tn, tf = np.maximum(near.max(1), 0), far.min(1)
    hit = np.full((n, 3), -1, np.int16); axis = near.argmax(1).astype(np.int8); dist = np.zeros(n, np.float32)
    idx = np.nonzero(tn < tf)[0]; P = O[idx] + D[idx] * (tn[idx, None] + 1e-4); d = D[idx]; step = np.sign(d).astype(int)
    c = np.clip(np.floor(P).astype(int), 0, dims - 1); tm = (c + (step > 0) - O[idx]) / d; td = np.abs(1 / d); ax = axis[idx].astype(int); t = tn[idx].copy()
    for _ in range(limit):
        if not len(idx): break
        s = solid[c[:, 0], c[:, 1], c[:, 2]]
        if s.any(): h = idx[s]; hit[h] = c[s]; axis[h] = ax[s]; dist[h] = t[s]
        k = ~s; idx, c, tm, td, step, ax = idx[k], c[k], tm[k], td[k], step[k], ax[k]
        ax = tm.argmin(1); r = np.arange(len(idx)); t = tm[r, ax]; c[r, ax] += step[r, ax]; tm[r, ax] += td[r, ax]
        ok = ((c >= 0) & (c < dims)).all(1); idx, c, tm, td, step, ax, t = idx[ok], c[ok], tm[ok], td[ok], step[ok], ax[ok], t[ok]
    return hit, axis, dist
def render(out, R, eye, look, fov, sky, sun=(-.5, .68, .55), sunc=(1.5, 1.36, 1.08), amb=(.50, .60, .78), haze=None, rimc=(1., .86, .5), wide=1):
    eye, look = np.array(eye, float), np.array(look, float); f = look - eye; f /= np.linalg.norm(f)
    right = np.cross(f, [0, 1, 0]); right /= np.linalg.norm(right); up = np.cross(right, f); u = (np.arange(R) + .5) / R * 2 - 1; W = R * wide; U, V = np.meshgrid((np.arange(W) + .5) / R * 2 - wide, -u)
    D = (f + fov * (U[..., None] * right + V[..., None] * up)).reshape(-1, 3); D /= np.linalg.norm(D, axis=1, keepdims=True); O = np.broadcast_to(eye, D.shape)
    hit, axis, dist = cast(O, D, 480 * wide); H = np.nonzero(hit[:, 0] >= 0)[0]; c, ax = hit[H].astype(int), axis[H].astype(int)
    N = np.zeros((len(H), 3)); N[np.arange(len(H)), ax] = -np.sign(D[H, ax]); P = eye + D[H] * dist[H, None]
    occ = solid.astype(np.float32)
    for r in (1, 2, 3):
        for a in range(3): occ = (np.roll(occ, r, a) + occ + np.roll(occ, -r, a)) / 3
    q = np.clip((P + N * 2.5).astype(int), 0, dims - 1); ao = np.clip(1.22 - occ[q[:, 0], q[:, 1], q[:, 2]] * 1.35, .25, 1)
    s = np.array(sun); s = s / np.linalg.norm(s); sh, _, _ = cast(P + N * .02, np.broadcast_to(s, P.shape).copy(), 300, solid & ~noshade); lit = np.clip(N @ s, 0, None) * (sh[:, 0] < 0)
    base = col[c[:, 0], c[:, 1], c[:, 2]] ** 2.2; em = glow[c[:, 0], c[:, 1], c[:, 2]]
    light = np.array(amb) * ao[:, None] * (.74 + .26 * N[:, 1:2]) + np.array(sunc) * lit[:, None]
    for p, k, power in lights:
        v = np.array(p) - P; d2 = (v * v).sum(1); lam = np.clip((v * N).sum(1) / np.sqrt(d2 + 1e-6), 0, 1) * .8 + .2
        light += rgb(k) ** 2.2 * (power * lam / (d2 + 22) * .55 * ao)[:, None]
    px = base * light * (1 - em[:, None]) + base * em[:, None] * 1.7
    if haze is not None:
        lo, hi, hc = haze; k = np.clip((dist[H] - lo) / (hi - lo), 0, 1)[:, None] * ~hero[c[:, 0], c[:, 1], c[:, 2]][:, None] * .75; px = px * (1 - k) + rgb(hc) ** 2.2 * k
    bg = np.array(Image.fromarray(sky.clip(0, 255).astype(np.uint8)).resize((W, R), Image.NEAREST), np.float64) / 255
    img = (bg ** 2.2).reshape(-1, 3); img[H] = px; mask = np.zeros(R * W, bool); mask[H[hero[c[:, 0], c[:, 1], c[:, 2]]]] = True; img, mask = img.reshape(R, W, 3), mask.reshape(R, W)
    def blur(a, r):
        ch = [Image.fromarray(a[..., i].astype(np.float32)).resize((W // 4, R // 4), Image.BOX) for i in range(3)]; g = r * R / 4096; n = int(g * 3) + 1
        k = np.exp(-np.arange(-n, n + 1) ** 2 / (2 * g * g)); k /= k.sum(); a = np.stack([np.asarray(x) for x in ch], -1)
        for i in (0, 1): a = np.apply_along_axis(np.convolve, i, a, k, "same")
        return np.stack([np.asarray(Image.fromarray(a[..., i].astype(np.float32)).resize((W, R), Image.BICUBIC)) for i in range(3)], -1)
    b = np.zeros((R * W, 3)); b[H] = (base * (em > .7)[:, None]) * 1.4; b = b.reshape(R, W, 3); img = img + blur(b, 16) * .6 + blur(b, 60) * .6
    m = Image.fromarray((mask * 255).astype(np.uint8)); w = max(3, R // 300 | 1); rim = np.asarray(m.filter(ImageFilter.MaxFilter(w)), float) / 255 * ~mask
    img = img * (1 - rim[..., None] * .7) + np.array(rimc) * rim[..., None] * .7
    img = np.where(img > .75, .75 + (1 - np.exp(-(img - .75) / .4)) * .25, img)
    im = Image.fromarray((np.clip(img, 0, 1) ** (1 / 2.2) * 255 + .5).astype(np.uint8))
    if wide > 1: return im.resize((800 * wide, 800), Image.LANCZOS).save(out)
    im.resize((1024, 1024), Image.LANCZOS).save(out)
    im.resize((512, 512), Image.LANCZOS).save(out.replace(".png", "-512.png"))
def daysky(C=128, sun=None, rays=None, top=(74, 164, 236), low=(206, 238, 252), clouds=((14, 26, 26), (94, 16, 24), (104, 52, 18), (2, 58, 16)), wide=1):
    g = np.floor((np.arange(C) + .5) / C * 32) / 32; sky = np.zeros((C, C * wide, 3)); yy, xx = np.mgrid[0:C, 0:C * wide]
    for i in range(3): sky[..., i] = np.interp(g, [0, .75, 1], [top[i], low[i], low[i]])[:, None]
    if rays:
        a = np.arctan2(yy - rays[1], xx - rays[0]); k = ((a / (2 * np.pi) * 20) % 1 < .5)[..., None] * .22; sky = sky * (1 - k) + np.array([255, 246, 196]) * k
    if sun:
        d = np.hypot(xx + .5 - sun[0], yy + .5 - sun[1]); h = np.clip(1 - (d - sun[2]) / 22, 0, 1)[..., None] ** 2 * .6; sky = sky * (1 - h) + np.array([255, 244, 190]) * h; sky[d < sun[2]] = (255, 226, 96)
    for x, y, w in clouds:
        for dx, dy, ww, hh in ((0, 3, w, 4), (w // 5, 0, w // 2, 4), (w // 2, 1, w // 3, 3)): sky[max(0, y + dy):y + dy + hh, max(0, x + dx):x + dx + ww] = (255, 255, 255)
        sky[y + 6:y + 7, max(0, x):x + w] = (222, 238, 250)
    return sky

SIZE = int(sys.argv[3]) if len(sys.argv) > 3 else 1200 if "banner" in sys.argv[2:3] else 1536
DESIGN = sys.argv[2] if len(sys.argv) > 2 else "burrow-door"

# ---------------------------------------------------------------- burrow-door
if DESIGN == "burrow-door":
    ground()
    cx = 80
    # the mound, grassy, with earth showing round the door
    m = ell(cx, G - 4, 58, 74, 92, 42, 2.1) & (Y >= G); put(m, (92, 172, 60), .10, 0, False)
    door = lambda R, H, y0=G: (np.abs(X - cx) < eggr((Y - y0 + H * .22) / (H * 1.22), R)) & (Y >= y0) & (Y < y0 + H)
    put(door(40, 84) & (Z > 60) & (Z < 101), (128, 84, 50), .09, 0, False)
    put(door(34, 77) & (Z > 60) & (Z < 104), (176, 116, 62), .07, 0, False)
    ring = door(34, 77) & (Z >= 98) & (Z < 104); a = np.floor(np.arctan2(Y - 40, X - cx) * 3.2) % 5
    for i, c in enumerate((PINK, YEL, BLUE, LIME, LILAC)): put(ring & (a == i), c, .04, 0, False)
    clear(door(28, 70) & (Z > 58))
    put(door(28, 70) & (Z > 56) & (Z <= 60), (150, 78, 34), .06, .3, False); lights.append(((cx, 50, 84), (255, 176, 84), 700))
    box(0, 0, 0, NX, G - 1, NZ, (126, 86, 54), .08, 0, False)
    put((np.abs(X - cx - 5 * np.sin(Z / 14)) < 20) & (Y >= G - 1) & (Y < G) & (Z > 58), (206, 164, 104), .07, 0, False)
    top = lambda x, z: int(np.nonzero(solid[int(x), :, int(z)])[0][-1]) + 1
    for _ in range(120):
        x, z = rnd.integers(4, 156), rnd.integers(30, 156)
        if abs(x - cx) < 42 and z > 56: continue
        flower(x, top(x, z), z, (WHITE, PINK, YEL, LILAC, (255, 150, 60))[rnd.integers(5)])
    body(cx - 3, G, 112, 1.15); head(cx - 3, G + 42, 113, 1.2)
    for g in (-1, 1): put(ell(cx - 3 + g * 14, G + 20, 119, 4.5, 8, 5), FUR, .02)
    basket(cx + 20, G, 126, 1.2)
    egg(34, G, 128, 13, 31, (WHITE, PINK, BLUE, YEL, LIME)); egg(20, G, 142, 9, 21, (YEL, WHITE, LILAC, PINK), 1); egg(134, G, 128, 12, 28, (BLUE, WHITE, YEL, PINK), 2)
    render(sys.argv[1], SIZE, (84, 56, 330), (79, 51.5, 90), .232, daysky(sun=(110, 19, 11), clouds=((4, 22, 24),)), sunc=(1.3, 1.18, .96), amb=(.45, .53, .68))

# ---------------------------------------------------------------- hatching
elif DESIGN == "hatching":
    ground()
    cx, cz, R0, H0, y0 = 80, 78, 45, 116, G
    m = eggmask(cx, y0, cz, R0, H0); c = paint(cx, y0, cz, H0, m, (WHITE, PINK, BLUE, YEL, LIME))
    put(m, c, .03)
    ang = np.arctan2(X - cx, Z - cz) / (2 * np.pi); zig = np.abs(((ang * 11) % 1) - .5) * 2; cut = y0 + 56 + 11 * zig
    clear(m & (Y > cut)); inner = eggmask(cx, y0, cz, R0, H0, 4) & (Y > y0 + 30); clear(inner)
    put(eggmask(cx, y0, cz, R0, H0, 2) & ~inner & (Y > y0 + 30) & (Y <= cut) & (np.hypot(X - cx, Z - cz) < eggr((Y - y0) / H0, R0) - 3), (120, 70, 44), .04)
    body(cx, y0 + 28, cz + 6, 1.4); head(cx, y0 + 78, cz + 8, 1.6)
    for g in (-1, 1): put(ell(cx + g * 25, y0 + 61, cz + 36, 7, 6, 7), FUR, .02)
    for x, z, r, h, p, s in ((22, 124, 14, 33, (YEL, WHITE, PINK, BLUE), 1), (138, 122, 15, 35, (LILAC, WHITE, YEL, PINK), 2), (46, 140, 9, 21, (BLUE, WHITE, LIME, YEL), 1), (112, 142, 9, 21, (PINK, WHITE, BLUE, YEL), 2)): egg(x, G, z, r, h, p, s)
    for _ in range(110):
        x, z = rnd.integers(3, 157), rnd.integers(10, 157)
        if np.hypot(x - cx, z - cz) < 44 or any(np.hypot(x - a, z - b) < 17 for a, b in ((22, 124), (138, 122), (46, 140), (112, 142))): continue
        flower(x, G, z, (WHITE, PINK, YEL, LILAC, (255, 150, 60))[rnd.integers(5)])
    render(sys.argv[1], SIZE, (90, 74, 345), (81, 69, 85), .287, daysky(rays=(64, 62), top=(66, 156, 232)))

# ---------------------------------------------------------------- looking-in
elif DESIGN == "looking-in":
    ground()
    # ---- the egg house, with a door, a path and lit windows
    cx, y0, cz, R0, H0 = 64, G - 7, 46, 42, 106
    m = eggmask(cx, y0, cz, R0, H0); put(m, paint(cx, y0, cz, H0, m, ((92, 190, 236), (246, 104, 164), (255, 214, 84), (255, 250, 240), (255, 250, 240))), .03)
    face = lambda x, y: cz + np.sqrt(max(0, eggr((y - y0) / H0, R0) ** 2 - (x - cx) ** 2))
    for wx in (cx - 20, cx, cx + 20):
        wy, front = G + 50, face(wx, G + 50); w = np.hypot((X - wx) / 7.5, (Y - wy) / 9.5) < 1; near = np.abs(Z - front) < 5
        put(w & near, (176, 108, 66), .05); pane = np.hypot((X - wx) / 5.6, (Y - wy) / 7.6) < 1
        put(pane & near & (np.abs(X - wx) > .9) & (np.abs(Y - wy) > .9), (255, 206, 92), .02, .45)
    d = int(face(cx, G + 12)); arch = lambda r, h: (np.abs(X - cx) < r) & (Y >= G) & ((Y < G + h - r) | (np.hypot(X - cx, Y - (G + h - r)) < r))
    put(arch(12, 33) & (Z > cz) & (Z < d + 6), (252, 214, 222), .04); put(arch(9, 29) & (Z >= d + 4) & (Z < d + 7), (206, 84, 122), .05); box(cx + 4, G + 12, d + 7, cx + 7, G + 15, d + 9, YEL, 0)
    bx, bz = 108, 134  # where the Bunny stands
    put((np.abs(X - cx - 3 - 9 * np.sin((Z - d) / 22)) < 10) & (Y >= G - 1) & (Y < G) & (Z > d), (214, 174, 112), .07, 0, False)
    for tx, tz, k in ((14, 30, 1.), (134, 26, 1.25)):  # cherry trees
        box(tx - 3, G, tz - 3, tx + 4, G + 36 * k, tz + 4, (92, 56, 60), .08, 0, False)
        for dx, dy, dz, r in ((0, 46, 0, 19), (-11, 38, 5, 12), (12, 40, -4, 13)): put(ell(tx + dx, G + dy * k, tz + dz, r, r * .72, r, 3), (252, 172, 208), .07, 0, False)
    for _ in range(150):
        x, z = rnd.integers(3, 157), rnd.integers(60, 124)
        if np.hypot(x - cx, z - cz) < 46 or abs(x - cx - 3 - 9 * np.sin((z - d) / 22)) < 14: continue
        flower(x, G, z, (WHITE, PINK, YEL, LILAC, (255, 150, 60))[rnd.integers(5)], True)
    # ---- the cave wall we look out through, with painted stones round an egg-shaped opening
    wall = (Z >= 128) & (Z < 150); hw = lambda grow: eggr(np.clip((Y + 16 + grow) / (150 + 2 * grow), 0, 1), 66 + grow); hole = np.abs(X - 80) < hw(0)
    n = np.sin(X / 7) * np.cos(Y / 8) + np.sin((X + Y) / 10)
    put(wall & ~hole, (66, 68, 78), .10, 0, False); put(wall & ~hole & (n > .2), (62, 98, 44), .11, 0, False)
    edge = wall & ~hole & (np.abs(X - 80) < hw(11)); a = np.floor((np.arctan2(Y - 62, X - 80) / (2 * np.pi) + .5) * 20) % 5
    for i, c in enumerate((PINK, YEL, BLUE, LIME, LILAC)): put(edge & (a == i), tuple(int(v * .62 + 14) for v in c), .06, 0, False)
    joint = np.abs(((np.arctan2(Y - 62, X - 80) / (2 * np.pi) + .5) * 20 + .5) % 1 - .5) < .035; put(edge & joint, (104, 104, 112), .06, 0, False)
    for x, l in ((41, 24), (50, 34), (118, 18)):  # vines with glow berries
        t = int(np.nonzero(~solid[x, :, 148] & (np.arange(NY) > 50))[0][-1]) + 1
        for i in range(l):
            box(x + int(1.4 * np.sin(i / 3)), t - i, 146, x + 3 + int(1.4 * np.sin(i / 3)), t - i + 1, 149, (96, 160, 58), .12, 0, False)
            if i % 8 == 6: box(x - 1, t - i, 148, x + 2, t - i + 3, 151, (255, 176, 60), .0, .6, False)
    body(bx, G, bz, 1.2); head(bx, G + 43, bz + 1, 1.36)
    put(ell(bx - 15, G + 21, bz + 5, 4.6, 8, 5), FUR, .02); put(ell(bx + 15, G + 21, bz + 5, 4.6, 8, 5), FUR, .02)
    noshade[:, :, 126:152] = True; noshade[76:140, :112, 112:152] = False; noshade[20:62, :50, 126:152] = False
    basket(40, G, 137, 1.12)
    render(sys.argv[1], SIZE, (80, 74, 380), (80, 67, 85), .272, daysky(sun=(64, 24, 9), clouds=((88, 44, 20), (26, 46, 14))), sun=(-.22, .42, .88), sunc=(1.22, 1.12, .92), amb=(.42, .50, .66))

# ---------------------------------------------------------------- banner
elif DESIGN == "banner":
    ground()
    # ---- the egg house, as in looking-in
    cx, y0, cz, R0, H0 = 326, G - 7, 46, 42, 106
    m = eggmask(cx, y0, cz, R0, H0); put(m, paint(cx, y0, cz, H0, m, ((92, 190, 236), (246, 104, 164), (255, 214, 84), (255, 250, 240), (255, 250, 240))), .03)
    face = lambda x, y: cz + np.sqrt(max(0, eggr((y - y0) / H0, R0) ** 2 - (x - cx) ** 2))
    for wx in (cx - 20, cx, cx + 20):
        wy, front = G + 50, face(wx, G + 50); w = np.hypot((X - wx) / 7.5, (Y - wy) / 9.5) < 1; near = np.abs(Z - front) < 5
        put(w & near, (176, 108, 66), .05); pane = np.hypot((X - wx) / 5.6, (Y - wy) / 7.6) < 1
        put(pane & near & (np.abs(X - wx) > .9) & (np.abs(Y - wy) > .9), (255, 206, 92), .02, .45)
    d = int(face(cx, G + 12)); arch = lambda r, h: (np.abs(X - cx) < r) & (Y >= G) & ((Y < G + h - r) | (np.hypot(X - cx, Y - (G + h - r)) < r))
    put(arch(12, 33) & (Z > cz) & (Z < d + 6), (252, 214, 222), .04); put(arch(9, 29) & (Z >= d + 4) & (Z < d + 7), (206, 84, 122), .05); box(cx + 4, G + 12, d + 7, cx + 7, G + 15, d + 9, YEL, 0)
    path = lambda x, z: np.abs(x - cx - 3 + 9 * np.sin((z - d) / 22))
    put((path(X, Z) < 10) & (Y >= G - 1) & (Y < G) & (Z > d), (214, 174, 112), .07, 0, False)
    for tx, tz, k in ((371, 22, 1.2),):  # a cherry tree
        box(tx - 3, G, tz - 3, tx + 4, G + 36 * k, tz + 4, (92, 56, 60), .08, 0, False)
        for dx, dy, dz, r in ((0, 46, 0, 19), (-11, 38, 5, 12), (12, 40, -4, 13)): put(ell(tx + dx, G + dy * k, tz + dz, r, r * .72, r, 3), (252, 172, 208), .07, 0, False)
    # ---- the factory's belt, carrying painted eggs to the house
    b0, b1, bz = 20, 288, 88
    box(b0, G + 7, bz - 10, b1, G + 11, bz + 10, (70, 72, 84), .05, 0, False)
    for x in range(b0, b1, 8): box(x, G + 10, bz - 9, x + 2, G + 11, bz + 9, (112, 116, 130), .03, 0, False)
    for z in (bz - 11, bz + 9): box(b0, G + 5, z, b1, G + 12, z + 2, (92, 84, 112), .05, 0, False)
    for x in range(b0 + 4, b1, 10): put((np.hypot(X - x, Y - G - 8.5) < 2.7) & (Z > bz + 10) & (Z < bz + 13), YEL, .03, 0, False)  # rollers
    for x in range(b0 + 8, b1, 32):
        for z in (bz - 10, bz + 7): box(x, G, z, x + 4, G + 6, z + 3, (150, 104, 62), .07, 0, False)
    pals = (((WHITE, PINK, BLUE, YEL, LIME), 0), ((YEL, WHITE, LILAC, PINK), 1), ((BLUE, WHITE, YEL, PINK), 2), ((PINK, WHITE, LIME, YEL), 1), ((LILAC, YEL, WHITE, PINK), 2), ((LIME, WHITE, PINK, YEL), 1))
    for i, x in enumerate(range(52, 280, 32)): egg(x, G + 11, bz, 9, 21.5, *pals[i % 6])
    bx, bnz = 392, 134  # where the Bunny stands
    for _ in range(420):
        x, z = rnd.integers(3, NX - 3), rnd.integers(56, 126)
        if np.hypot(x - cx, z - cz) < 46 or path(x, z) < 14 or (x < b1 + 3 and abs(z - bz) < 15): continue
        flower(x, G, z, (WHITE, PINK, YEL, LILAC, (255, 150, 60))[rnd.integers(5)], True)
    # ---- the cave wall, with painted stones round a wide opening
    wall = (Z >= 128) & (Z < 150); mx, my = NX / 2, 56
    gap = lambda grow: (np.abs((X - mx) / (188 + grow)) ** 6 + np.abs((Y - my) / (77 + grow)) ** 6) < 1
    hole = gap(0); n = np.sin(X / 7) * np.cos(Y / 8) + np.sin((X + Y) / 10)
    put(wall & ~hole, (66, 68, 78), .10, 0, False); put(wall & ~hole & (n > .2), (62, 98, 44), .11, 0, False)
    t = np.linspace(0, 2 * np.pi, 4001); ex = 188 * np.sign(np.cos(t)) * np.abs(np.cos(t)) ** (2 / 6); ey = 77 * np.sign(np.sin(t)) * np.abs(np.sin(t)) ** (2 / 6)
    run = np.r_[0, np.cumsum(np.hypot(np.diff(ex), np.diff(ey)))]; ta = np.unwrap(np.arctan2(ey / 77, ex / 188))  # stones of even length along the edge
    along = np.interp(np.arctan2((Y - my) / 77, (X - mx) / 188) % (2 * np.pi), ta, run) / run[-1] * 35
    edge = wall & ~hole & gap(11); a = np.floor(along) % 5
    for i, c in enumerate((PINK, YEL, BLUE, LIME, LILAC)): put(edge & (a == i), tuple(int(v * .62 + 14) for v in c), .06, 0, False)
    put(edge & (np.abs((along + .5) % 1 - .5) < .05), (104, 104, 112), .06, 0, False)
    def vine(x, l):
        t = int(np.nonzero(~solid[x, :, 148] & (np.arange(NY) > 50))[0][-1]) + 1
        for i in range(l):
            box(x + int(1.4 * np.sin(i / 3)), t - i, 146, x + 3 + int(1.4 * np.sin(i / 3)), t - i + 1, 149, (96, 160, 58), .12, 0, False)
            if i % 8 == 6: box(x - 1, t - i, 148, x + 2, t - i + 3, 151, (255, 176, 60), .0, .6, False)
    for x, l in ((288, 26), (298, 16), (408, 14)): vine(x, l)
    # ---- the name, in block letters
    FONT = {"E": "11111 1.... 1.... 1111. 1.... 1.... 11111", "A": ".111. 1...1 1...1 11111 1...1 1...1 1...1", "S": ".1111 1.... 1.... .111. ....1 ....1 1111.",
            "T": "11111 ..1.. ..1.. ..1.. ..1.. ..1.. ..1..", "R": "1111. 1...1 1...1 1111. 1.1.. 1..1. 1...1", "B": "1111. 1...1 1...1 1111. 1...1 1...1 1111.",
            "U": "1...1 1...1 1...1 1...1 1...1 1...1 .111.", "O": ".111. 1...1 1...1 1...1 1...1 1...1 .111.", "W": "1...1 1...1 1...1 1.1.1 1.1.1 11.11 1...1"}
    PW, PH, LZ, left = 6, 5, 128, 66
    for word, top in (("EASTER", 121), ("BURROW", 81)):
        for back in (True, False):
            for i, ch in enumerate(word):
                c = np.array((PINK, YEL, BLUE, LIME, LILAC)[(i + (word == "BURROW") * 2) % 5], float)
                for row, bits in enumerate(FONT[ch].split()):
                    for q, bit in enumerate(bits):
                        if bit == ".": continue
                        x, y = left + (i * 6 + q) * PW, top - (row + 1) * PH
                        if back: box(x - 2, y - 2, LZ - 8, x + PW + 2, y + PH + 2, LZ, (74, 38, 84), .03)
                        else: box(x, y, LZ, x + PW, y + PH, LZ + 6, tuple(c + (255 - c) * (.42 if row < 2 else .2 if row < 4 else 0)), .025, .12)
    body(bx, G, bnz, 1.2); head(bx, G + 43, bnz + 1, 1.36)
    put(ell(bx - 15, G + 21, bnz + 5, 4.6, 8, 5), FUR, .02); put(ell(bx + 15, G + 21, bnz + 5, 4.6, 8, 5), FUR, .02)
    noshade[:, :, 136:152] = True; noshade[:, 125:, 126:152] = True; noshade[:50, :, 126:152] = True; noshade[430:, :, 126:152] = True; noshade[bx - 32:bx + 42, :112, 112:152] = False
    noshade[60:285, 42:, 118:136] = True
    basket(286, G, 134, 1.0)
    render(sys.argv[1], SIZE, (NX / 2, 82, 720), (NX / 2, 71, 85), .117, daysky(wide=3, sun=(306, 24, 9), clouds=((262, 46, 20), (268, 28, 20), (10, 62, 22))),
           sun=(-.22, .42, .88), sunc=(1.22, 1.12, .92), amb=(.42, .50, .66), wide=3)
else:
    sys.exit("No such design: " + DESIGN)
