"""CoinPortracker icon generator: white brush-stroke C + rising arrow on black.
Geometry in the 108x108 adaptive-icon viewport (safe zone = r 33 around 54,54)."""
import math, os, sys
from shapely.geometry import Polygon, LineString, MultiPolygon
from shapely.ops import unary_union
from shapely import affinity

OUT = os.path.dirname(os.path.abspath(__file__))
CX, CY, R = 51.5, 56.0, 20.5
A0, A1 = math.radians(-72), math.radians(-318)   # top-right -> around left -> lower-right

def noise(t, seed, amp):
    return amp * (math.sin(t * 17.0 + seed) * 0.55 + math.sin(t * 41.0 + seed * 2.3) * 0.3 + math.sin(t * 7.0 + seed * 0.7) * 0.15)

def width(t):
    # brush entry taper -> heavy down-stroke on the left -> slightly lighter tail
    if t < 0.24: w = 0.6 + (8.6 - 0.6) * (1 - (1 - t / 0.24) ** 2.6)
    elif t < 0.58: w = 8.6 + 1.4 * math.sin((t - 0.24) / 0.34 * math.pi / 2)
    else: w = 10.0 - 1.2 * (t - 0.58) / 0.42
    return w

def ring_pt(t, f):
    """f in [-1,1] across the stroke (-1 inner, +1 outer)."""
    a = A0 + (A1 - A0) * t
    w = width(t)
    off = f * w / 2 + (noise(t, 1.3, 0.10) if f > 0 else noise(t, 4.1, 0.06))
    r = R + off
    return (CX + r * math.cos(a), CY + r * math.sin(a))

def band(t0, t1, f0, f1, taper_end=None, n=140, taper_start=None):
    left, right = [], []
    for i in range(n + 1):
        t = t0 + (t1 - t0) * i / n
        k = 1.0
        if taper_end is not None and t > taper_end:
            k = max(0.0, 1 - ((t - taper_end) / (t1 - taper_end)) ** 1.6)
        mid = (f0 + f1) / 2; half = (f1 - f0) / 2 * k
        left.append(ring_pt(t, mid - half)); right.append(ring_pt(t, mid + half))
    return Polygon(left + right[::-1]).buffer(0)

def build_c():
    parts = [band(0.0, 0.82, -1, 1)]
    # dry-brush tail: strands with gaps, ending at staggered lengths
    strands = [(-1.00, -0.52, 0.975), (-0.44, 0.10, 1.0), (0.18, 0.62, 0.95), (0.70, 1.00, 0.915)]
    for f0, f1, te in strands:
        parts.append(band(0.76, te, f0, f1, taper_end=te - 0.08, n=60))
    return unary_union(parts)

TIP = (77.0, 31.0); TAIL = (33.0, 77.0)
def build_arrow():
    dx, dy = TIP[0] - TAIL[0], TIP[1] - TAIL[1]
    L = math.hypot(dx, dy); ux, uy = dx / L, dy / L; nx, ny = -uy, ux
    def P(s, o): return (TAIL[0] + ux * s + nx * o, TAIL[1] + uy * s + ny * o)
    head_len, head_half = 14.0, 8.0
    shaft_end = L - head_len + 4.5
    parts = []
    # shaft: tapered brush entry at the tail, firm toward the head, one dry-brush split near the tail
    pts_l, pts_r = [], []
    N = 80
    for i in range(N + 1):
        sv = shaft_end * i / N
        w = 0.35 + 1.85 * min(1, sv / 20.0) ** 0.7
        pts_l.append(P(sv, w)); pts_r.append(P(sv, -w))
    shaft = Polygon(pts_l + pts_r[::-1])
    a, b = [], []
    for i in range(31):
        sv = 2.0 + 15.0 * i / 30
        w = 0.32 * math.sin(math.pi * i / 30) ** 0.6
        a.append(P(sv, 0.15 + w)); b.append(P(sv, 0.15 - w))
    parts.append(shaft.difference(Polygon(a + b[::-1]).buffer(0)))
    # arrowhead with swept barbs (slightly concave base)
    hb = L - head_len
    head = Polygon([P(L, 0), P(hb - 1.6, head_half), P(hb + 2.6, 0.0), P(hb - 1.6, -head_half)])
    parts.append(head)
    shaft_core = LineString([P(0, 0), P(L - 4, 0)])
    return unary_union(parts).buffer(0), shaft_core

def build():
    c = build_c(); arrow, core = build_arrow()
    knock = arrow.buffer(1.7, join_style=1)
    cut = c.difference(knock)
    cut = unary_union([p for p in polys(cut) if p.area > 2.0])  # drop slivers left by the knock-out
    shape = unary_union([cut, arrow])
    # tiny smoothing to remove sub-pixel spikes
    shape = shape.buffer(0.12, join_style=1).buffer(-0.12, join_style=1)
    import shapely
    circ = shapely.minimum_bounding_circle(shape)
    c = circ.centroid; r = shapely.minimum_bounding_radius(shape)
    shape = affinity.translate(shape, 54 - c.x, 54 - c.y)
    # nudge down/left a touch so the heavy C body sits on the optical centre
    shape = affinity.translate(shape, -0.6, 0.6)
    return affinity.scale(shape, 29.5 / r, 29.5 / r, origin=(54, 54))

def polys(g):
    return list(g.geoms) if isinstance(g, MultiPolygon) else [g]

def path_d(g, scale=1.0, dx=0.0, dy=0.0, prec=2):
    out = []
    for p in polys(g):
        for ring in [p.exterior, *p.interiors]:
            cs = list(ring.coords)[:-1]
            seg = " ".join(f"{(x*scale+dx):.{prec}f},{(y*scale+dy):.{prec}f}" for x, y in cs)
            out.append("M" + seg.replace(" ", " L", 1) .replace(" ", " ") + "Z")
    return " ".join(out)

def svg(g, size=108, bg=True, fg="#FFFFFF", full=True):
    defs = ('<defs><radialGradient id="bg" cx="50%" cy="38%" r="75%">'
            '<stop offset="0" stop-color="#1C1C1E"/><stop offset="0.55" stop-color="#0A0A0B"/><stop offset="1" stop-color="#000000"/></radialGradient></defs>')
    body = f'<rect width="108" height="108" fill="url(#bg)"/>' if bg else ''
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="0 0 108 108">{defs}{body}'
            f'<path fill="{fg}" fill-rule="evenodd" d="{path_d(g)}"/></svg>')

if __name__ == "__main__":
    g = build()
    b = g.bounds
    far = max(math.hypot(x - 54, y - 54) for p in polys(g) for x, y in p.exterior.coords)
    print("bounds", [round(v, 1) for v in b], "max radius from centre", round(far, 2), "(safe zone 33)")
    open(os.path.join(OUT, "icon_full.svg"), "w").write(svg(g))
    open(os.path.join(OUT, "icon_fg.svg"), "w").write(svg(g, bg=False))
    import pickle; pickle.dump(g, open(os.path.join(OUT, "geom.pkl"), "wb"))
