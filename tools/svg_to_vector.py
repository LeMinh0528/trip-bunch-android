#!/usr/bin/env python3
"""Convert docs/design-system/illustrations/*.svg into VectorDrawables (designsystem res/drawable/illo_*.xml).

Usage: python3 tools/svg_to_vector.py <illustrations dir>
       python3 tools/svg_to_vector.py --check   (self-test)

Covers the subset the hand-written illustrations use: svg viewBox, g / per-element transform (translate, rotate
[with centre], scale → nested <group>s), path, rect (rx/ry), circle, ellipse, line, polyline, polygon, inherited
fill / stroke / stroke-width / linecap / linejoin / dasharray, fill-opacity / stroke-opacity / opacity.
VectorDrawable has no stroke-dasharray: dashed shapes are flattened (M L H V Q T C S Z, circle, ellipse) and each
dash becomes its own short subpath. <style> / CSS animation is ignored (static frame). Do not edit the output.
"""
import math
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "designsystem/src/main/res/drawable"
SVG_NS = "{http://www.w3.org/2000/svg}"
INHERITED = ("fill", "stroke", "stroke-width", "stroke-linecap", "stroke-linejoin", "stroke-dasharray",
             "fill-opacity", "stroke-opacity")
NUM = re.compile(r"[-+]?(?:\d+\.?\d*|\.\d+)(?:[eE][-+]?\d+)?")
TOKEN = re.compile(r"[MmLlHhVvQqTtCcSsAaZz]|[-+]?(?:\d+\.?\d*|\.\d+)(?:[eE][-+]?\d+)?")
ARITY = {"M": 2, "L": 2, "H": 1, "V": 1, "Q": 4, "T": 2, "C": 6, "S": 4, "A": 7, "Z": 0}
STEPS = 24  # samples per curve segment when flattening a dashed path


def fmt(value: float) -> str:
    text = f"{value:.3f}".rstrip("0").rstrip(".")
    return "0" if text in ("-0", "") else text


def f(el, name, default=0.0) -> float:
    return float(el.get(name, default))


def ellipse_path(cx, cy, rx, ry) -> str:
    return (f"M{fmt(cx - rx)},{fmt(cy)}a{fmt(rx)},{fmt(ry)} 0 1,0 {fmt(2 * rx)},0"
            f"a{fmt(rx)},{fmt(ry)} 0 1,0 {fmt(-2 * rx)},0Z")


def rect_path(x, y, w, h, rx, ry) -> str:
    rx, ry = min(rx, w / 2), min(ry, h / 2)
    if rx <= 0 or ry <= 0:
        return f"M{fmt(x)},{fmt(y)}h{fmt(w)}v{fmt(h)}h{fmt(-w)}Z"
    arc = f"a{fmt(rx)},{fmt(ry)} 0 0,1 "
    return (f"M{fmt(x + rx)},{fmt(y)}h{fmt(w - 2 * rx)}{arc}{fmt(rx)},{fmt(ry)}v{fmt(h - 2 * ry)}"
            f"{arc}{fmt(-rx)},{fmt(ry)}h{fmt(-(w - 2 * rx))}{arc}{fmt(-rx)},{fmt(-ry)}v{fmt(-(h - 2 * ry))}"
            f"{arc}{fmt(rx)},{fmt(-ry)}Z")


def shape_path(el) -> str:
    tag = el.tag.replace(SVG_NS, "")
    if tag == "path":
        return el.get("d")
    if tag == "rect":
        rx = el.get("rx", el.get("ry", "0"))
        ry = el.get("ry", rx)
        return rect_path(f(el, "x"), f(el, "y"), f(el, "width"), f(el, "height"), float(rx), float(ry))
    if tag == "circle":
        return ellipse_path(f(el, "cx"), f(el, "cy"), f(el, "r"), f(el, "r"))
    if tag == "ellipse":
        return ellipse_path(f(el, "cx"), f(el, "cy"), f(el, "rx"), f(el, "ry"))
    if tag == "line":
        return f"M{fmt(f(el, 'x1'))},{fmt(f(el, 'y1'))}L{fmt(f(el, 'x2'))},{fmt(f(el, 'y2'))}"
    if tag in ("polyline", "polygon"):
        pts = NUM.findall(el.get("points"))
        d = "M" + " ".join(f"{pts[i]},{pts[i + 1]}" for i in range(0, len(pts), 2))
        return d + ("Z" if tag == "polygon" else "")
    raise ValueError(f"unsupported element {tag}")


def flatten(el) -> list:
    """Polylines (list of point lists) of a shape, for dash splitting."""
    tag = el.tag.replace(SVG_NS, "")
    if tag in ("circle", "ellipse"):
        cx, cy = f(el, "cx"), f(el, "cy")
        rx = f(el, "r") if tag == "circle" else f(el, "rx")
        ry = f(el, "r") if tag == "circle" else f(el, "ry")
        n = 96
        # SVG starts circles at (cx + r, cy) going clockwise (dash phase).
        return [[(cx + rx * math.cos(2 * math.pi * i / n), cy + ry * math.sin(2 * math.pi * i / n)) for i in range(n + 1)]]
    if tag == "rect" and float(el.get("rx", el.get("ry", "0"))) > 0:
        # Rounded rect: corners sampled as quarter ellipses, starting at (x + rx, y) clockwise like SVG.
        x, y, w, h = f(el, "x"), f(el, "y"), f(el, "width"), f(el, "height")
        rx = min(float(el.get("rx", el.get("ry"))), w / 2)
        ry = min(float(el.get("ry", rx)), h / 2)
        centres = [(x + w - rx, y + ry), (x + w - rx, y + h - ry), (x + rx, y + h - ry), (x + rx, y + ry)]
        pts = [(x + rx, y)]
        for k, (ccx, ccy) in enumerate(centres):
            for s in range(STEPS + 1):
                a = math.pi * (-0.5 + 0.5 * k + 0.5 * s / STEPS)
                pts.append((ccx + rx * math.cos(a), ccy + ry * math.sin(a)))
        return [pts + [(x + rx, y)]]
    return flatten_path(shape_path(el))


def flatten_path(d: str) -> list:
    tokens = TOKEN.findall(d)
    lines, cur, start = [], (0.0, 0.0), (0.0, 0.0)
    last_ctrl, cmd, i = None, None, 0
    while i < len(tokens):
        if tokens[i].isalpha():
            cmd = tokens[i]
            i += 1
        elif cmd is None:
            raise ValueError(d)
        up = cmd.upper()
        if up == "A":
            raise ValueError("arcs in dashed paths are not supported")
        args = [float(t) for t in tokens[i:i + ARITY[up]]]
        i += ARITY[up]
        rel = cmd.islower()
        ox, oy = cur if rel else (0.0, 0.0)
        if up == "Z":
            lines[-1].append(start)
            cur, last_ctrl = start, None
            cmd = None if i >= len(tokens) else cmd
            continue
        if up == "M":
            cur = (args[0] + ox, args[1] + oy)
            start = cur
            lines.append([cur])
            cmd = "l" if rel else "L"
            last_ctrl = None
            continue
        if up in ("L", "H", "V"):
            if up == "L":
                pt = (args[0] + ox, args[1] + oy)
            elif up == "H":
                pt = (args[0] + ox, cur[1])
            else:
                pt = (cur[0], args[0] + (cur[1] if rel else 0.0))
            lines[-1].append(pt)
            cur, last_ctrl = pt, None
            continue
        if up in ("Q", "T"):
            if up == "Q":
                c1, end = (args[0] + ox, args[1] + oy), (args[2] + ox, args[3] + oy)
            else:
                c1 = (2 * cur[0] - last_ctrl[0], 2 * cur[1] - last_ctrl[1]) if last_ctrl else cur
                end = (args[0] + ox, args[1] + oy)
            p0 = cur
            for s in range(1, STEPS + 1):
                t = s / STEPS
                lines[-1].append(tuple((1 - t) ** 2 * p0[k] + 2 * (1 - t) * t * c1[k] + t * t * end[k] for k in (0, 1)))
            cur, last_ctrl = end, c1
            continue
        # C / S
        if up == "C":
            c1, c2, end = (args[0] + ox, args[1] + oy), (args[2] + ox, args[3] + oy), (args[4] + ox, args[5] + oy)
        else:
            c1 = (2 * cur[0] - last_ctrl[0], 2 * cur[1] - last_ctrl[1]) if last_ctrl else cur
            c2, end = (args[0] + ox, args[1] + oy), (args[2] + ox, args[3] + oy)
        p0 = cur
        for s in range(1, STEPS + 1):
            t = s / STEPS
            lines[-1].append(tuple((1 - t) ** 3 * p0[k] + 3 * (1 - t) ** 2 * t * c1[k] + 3 * (1 - t) * t * t * c2[k]
                                   + t ** 3 * end[k] for k in (0, 1)))
        cur, last_ctrl = end, c2
    return lines


def dashes(lines: list, pattern: list) -> str:
    """Path data with one subpath per dash of [pattern] (dash, gap, …) along each polyline."""
    if len(pattern) % 2:
        pattern = pattern * 2
    out = []
    for pts in lines:
        idx, left, on = 0, pattern[0], True
        piece = [pts[0]]
        for a, b in zip(pts, pts[1:]):
            seg = math.dist(a, b)
            pos = 0.0
            while seg - pos > 1e-9:
                step = min(left, seg - pos)
                pos += step
                left -= step
                t = pos / seg
                pt = (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t)
                if on:
                    piece.append(pt)
                if left <= 1e-9:
                    if on:
                        out.append("M" + "L".join(f"{fmt(x)},{fmt(y)}" for x, y in piece))
                    on = not on
                    idx = (idx + 1) % len(pattern)
                    left = pattern[idx]
                    piece = [pt]
        if on and len(piece) > 1:
            out.append("M" + "L".join(f"{fmt(x)},{fmt(y)}" for x, y in piece))
    return "".join(out)


def transforms(value: str) -> list:
    """SVG transform list → <group> attribute dicts, outermost first."""
    groups = []
    for name, args in re.findall(r"(\w+)\(([^)]*)\)", value or ""):
        a = [float(v) for v in NUM.findall(args)]
        if name == "translate":
            groups.append({"android:translateX": fmt(a[0]), "android:translateY": fmt(a[1] if len(a) > 1 else 0)})
        elif name == "rotate":
            g = {"android:rotation": fmt(a[0])}
            if len(a) == 3:
                g.update({"android:pivotX": fmt(a[1]), "android:pivotY": fmt(a[2])})
            groups.append(g)
        elif name == "scale":
            groups.append({"android:scaleX": fmt(a[0]), "android:scaleY": fmt(a[1] if len(a) > 1 else a[0])})
        else:
            raise ValueError(f"unsupported transform {name}")
    return groups


def color(value: str) -> str:
    value = value.lstrip("#").upper()
    if len(value) == 3:
        value = "".join(c * 2 for c in value)
    return "#" + value


def path_xml(el, style: dict, indent: str) -> list:
    fill, stroke = style.get("fill", "black"), style.get("stroke", "none")
    opacity = float(style.get("opacity", 1))
    attrs = {}
    dash = style.get("stroke-dasharray")
    out = []
    if dash and dash != "none" and stroke != "none":
        # Fill keeps the real outline; the dashed stroke becomes its own path.
        if fill != "none":
            out += path_xml(el, {**style, "stroke": "none", "stroke-dasharray": "none"}, indent)
        pattern = [float(v) for v in NUM.findall(dash)]
        d = dashes(flatten(el), pattern)
        fill = "none"
    else:
        d = shape_path(el)
    attrs["android:pathData"] = d
    if fill != "none":
        attrs["android:fillColor"] = color(fill)
        alpha = float(style.get("fill-opacity", 1)) * opacity
        if alpha < 1:
            attrs["android:fillAlpha"] = fmt(alpha)
    if stroke != "none":
        attrs["android:strokeColor"] = color(stroke)
        attrs["android:strokeWidth"] = style.get("stroke-width", "1")
        alpha = float(style.get("stroke-opacity", 1)) * opacity
        if alpha < 1:
            attrs["android:strokeAlpha"] = fmt(alpha)
        attrs["android:strokeLineCap"] = style.get("stroke-linecap", "butt")
        attrs["android:strokeLineJoin"] = style.get("stroke-linejoin", "miter")
    if fill == "none" and stroke == "none":
        return out
    body = f"\n{indent}    ".join(f'{k}="{v}"' for k, v in attrs.items())
    return out + [f"{indent}<path\n{indent}    {body} />"]


def walk(el, style: dict, indent: str) -> list:
    tag = el.tag.replace(SVG_NS, "")
    if tag in ("style", "title", "desc", "defs"):
        return []
    style = {**style, **{k: el.get(k) for k in INHERITED if el.get(k) is not None}}
    if el.get("opacity") is not None:
        style["opacity"] = str(float(style.get("opacity", 1)) * float(el.get("opacity")))
    groups = transforms(el.get("transform"))
    opens = []
    for g in groups:
        attrs = " ".join(f'{k}="{v}"' for k, v in g.items())
        opens.append(f"{indent}<group {attrs}>")
        indent += "    "
    if tag in ("g", "svg"):
        body = [line for child in el for line in walk(child, style, indent)]
    else:
        body = path_xml(el, style, indent)
    closes = []
    for _ in groups:
        indent = indent[:-4]
        closes.insert(0, f"{indent}</group>")
    return opens + body + closes


def convert(svg_text: str) -> str:
    root = ET.fromstring(svg_text)
    vb = [float(v) for v in NUM.findall(root.get("viewBox"))]
    width, height = root.get("width", fmt(vb[2])), root.get("height", fmt(vb[3]))
    base = {k: root.get(k) for k in INHERITED if root.get(k) is not None}
    body = [line for child in root for line in walk(child, base, "    ")]
    head = ('<?xml version="1.0" encoding="utf-8"?>\n'
            "<!-- GENERATED by tools/svg_to_vector.py from docs/design-system/illustrations. Do not edit. -->\n"
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            f'    android:width="{width}dp"\n    android:height="{height}dp"\n'
            f'    android:viewportWidth="{fmt(vb[2])}"\n    android:viewportHeight="{fmt(vb[3])}">\n')
    if vb[0] or vb[1]:
        body = [f'    <group android:translateX="{fmt(-vb[0])}" android:translateY="{fmt(-vb[1])}">'] + body + ["    </group>"]
    return head + "\n".join(body) + "\n</vector>\n"


def main(source: Path):
    for svg in sorted(source.glob("*.svg")):
        if svg.with_suffix(".png").exists():  # replaced by a designer PNG: shipped as drawable-nodpi/illo_*.webp
            continue
        xml = convert(svg.read_text(encoding="utf-8"))
        ET.fromstring(xml)  # well-formed
        out = OUT / ("illo_" + svg.stem.replace("-", "_") + ".xml")
        out.write_text(xml, encoding="utf-8")
        print(f"wrote {out.name}")


def demo():
    assert rect_path(0, 0, 10, 10, 0, 0) == "M0,0h10v10h-10Z"
    assert rect_path(0, 0, 10, 6, 3, 3).startswith("M3,0h4a3,3 0 0,1 3,3v0"), rect_path(0, 0, 10, 6, 3, 3)
    # 12 long line, dash 1 gap 5 → dashes at 0, 6 → 2 subpaths.
    d = dashes(flatten_path("M0 0H12"), [1, 5])
    assert d == "M0,0L1,0M6,0L7,0", d
    assert len(flatten_path("M30 40Q52 12 92 26")[0]) == STEPS + 1
    assert transforms("translate(28 44) rotate(-30) scale(0.95)")[1] == {"android:rotation": "-30"}
    xml = convert('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 10 10" fill="none">'
                  '<circle cx="5" cy="5" r="4" fill="#FFF" fill-opacity=".6" stroke="#000" stroke-dasharray="1 2"/></svg>')
    assert xml.count("<path") == 2 and 'fillAlpha="0.6"' in xml and "#FFFFFF" in xml, xml
    print("ok")


if __name__ == "__main__":
    if sys.argv[1] == "--check":
        demo()
    else:
        main(Path(sys.argv[1]))
