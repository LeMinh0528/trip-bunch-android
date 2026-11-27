#!/usr/bin/env python3
"""Generate :designsystem strings.xml (vi source + en) from docs/design-system/localization.json.

Usage: python3 tools/generate_strings.py <path/to/localization.json>
Generated files must not be edited by hand (CODING_RULES §1).
- Keys with release "Sau 1.0.0" or a "deprecated" note are skipped (the app must not reference them).
- ICU placeholders {name} become positional %N$s (order of first appearance in vi, then en).
- ICU plural {n, plural, [=0 {…}] [one {…}] other {…}} (also embedded: "{date} · {n, plural, …}") becomes
  <plurals name="key"> with # → %1$s (the count, or a preformatted number such as "2.5") and the other placeholders from %2$s; an "=0" branch becomes the plain
  string key_zero. Android's vi rules only use "other" (same as ICU), so a vi "one" branch never shows: when it
  has its own wording (no #), it also becomes the plain string key_one for the caller to pick at n = 1.
- ICU select {x, select, a {…} other {…}} becomes one plain string per branch: key_a, key_other.
- English "TBD" falls back to the Vietnamese text. Vietnamese "TBD" uses VI_GAPS below until Product fills them.
- Keys that now come from localization.json are removed from the hand-written strings_*_gaps.xml files.
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "designsystem" / "src" / "main" / "res"

# TODO(design): copy gaps — move these into localization.json, then delete this table.
VI_GAPS = {
    "exf_participants": "Người chia",
    "exd_splits": "Cách chia",
    "tse_end_pending_warning": "Bạn còn khoản chi chưa đồng bộ. Kết thúc bây giờ thì các khoản đó có thể bị từ chối.",
}

ARG = re.compile(r"\{([a-zA-Z_][a-zA-Z0-9_]*)\}")
ICU_HEAD = re.compile(r"\{(\w+), (plural|select),\s*")


def escape(text: str, has_args: bool) -> str:
    text = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    text = text.replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"').replace("\n", "\\n")
    if has_args:
        text = text.replace("%", "%%")
    if text.startswith(("@", "?")):
        text = "\\" + text
    return text


def match_brace(text: str, open_at: int) -> int:
    """Index of the "}" closing the "{" at open_at."""
    depth = 0
    for i in range(open_at, len(text)):
        if text[i] == "{":
            depth += 1
        elif text[i] == "}":
            depth -= 1
            if depth == 0:
                return i
    raise ValueError(f"unbalanced braces: {text!r}")


def parse_icu(text: str):
    """(prefix, var, kind, {selector: branch}, suffix) for the one plural/select in text, else None."""
    m = ICU_HEAD.search(text)
    if not m:
        return None
    end = match_brace(text, m.start())
    inner, branches, i = text[m.end():end], {}, 0
    while i < len(inner):
        if inner[i].isspace():
            i += 1
            continue
        brace = inner.index("{", i)
        selector = inner[i:brace].strip()
        close = match_brace(inner, brace)
        branches[selector] = inner[brace + 1:close]
        i = close + 1
    if ICU_HEAD.search(text, end):
        raise ValueError(f"only one plural/select per string: {text!r}")
    return text[:m.start()], m.group(1), m.group(2), branches, text[end + 1:]


def arg_order(*texts, skip=None):
    order = []
    for t in texts:
        for name in ARG.findall(t):
            if name != skip and name not in order:
                order.append(name)
    return order


def fmt(text: str, order: list, first: int = 1, formatted: bool = False) -> str:
    """Escape, then map {name} → %N$s (N from first). [formatted]: the string is always run through format()."""
    if not order and not formatted:
        return escape(text, False)
    return ARG.sub(lambda m: f"%{order.index(m.group(1)) + first}$s", escape(text, True))


def plain(name: str, vi: str, en: str):
    order = arg_order(vi, en)
    attrs = ' formatted="false"' if (not order and "%" in vi + en) else ""
    return (f'    <string name="{name}"{attrs}>{fmt(vi, order)}</string>\n',
            f'    <string name="{name}"{attrs}>{fmt(en, order)}</string>\n')


def plural(key: str, vi_icu, en_icu):
    """<plurals key> (+ key_zero) from parsed ICU; # → %1$s, other args from %2$s."""
    def branches(icu):
        prefix, var, _, b, suffix = icu
        return var, {sel: prefix + text + suffix for sel, text in b.items()}

    var, vi_b = branches(vi_icu)
    _, en_b = branches(en_icu) if en_icu else (var, vi_b)
    order = arg_order(*vi_b.values(), *en_b.values(), skip=var)
    names = set()
    # vi plural rules never pick "one"; a vi "one" branch with its own wording ("1 ngày") also becomes key_one.
    need_one = "one" in vi_b and "#" not in vi_b["one"] and "{" + var + "}" not in vi_b["one"]

    def block(b):
        def item(text):
            return fmt(text.replace("{" + var + "}", "#"), order, first=2, formatted=True).replace("#", "%1$s")
        other = b["other"]
        out = ""
        if "=0" in b:
            out += f'    <string name="{key}_zero">{fmt(b["=0"], order, first=2) if order else escape(b["=0"], False)}</string>\n'
            names.add(f"{key}_zero")
        if need_one:
            one = b.get("one", other).replace("{" + var + "}", "1").replace("#", "1")
            out += f'    <string name="{key}_one">{fmt(one, order, first=2) if order else escape(one, False)}</string>\n'
            names.add(f"{key}_one")
        out += (f'    <plurals name="{key}">\n'
                f'        <item quantity="one">{item(b.get("one", other))}</item>\n'
                f'        <item quantity="other">{item(other)}</item>\n'
                f"    </plurals>\n")
        return out

    vi_xml, en_xml = block(vi_b), block(en_b)
    names.add(key)
    return vi_xml, en_xml, names


def select(key: str, vi_icu, en_icu):
    """One plain string per branch: key_<selector>."""
    def branches(icu):
        prefix, _, _, b, suffix = icu
        return {sel: prefix + text + suffix for sel, text in b.items()}

    vi_b = branches(vi_icu)
    en_b = branches(en_icu) if en_icu else vi_b
    vi_out, en_out, names = "", "", set()
    for sel, vi in vi_b.items():
        name = f"{key}_{re.sub(r'[^a-z0-9_]', '_', sel.lower())}"
        v, e = plain(name, vi, en_b.get(sel, en_b.get("other", vi)))
        vi_out, en_out = vi_out + v, en_out + e
        names.add(name)
    return vi_out, en_out, names


def extract_secondary(text: str):
    """Keep the first plural/select; every later (or nested) one becomes {var}. → (text, {var: icu fragment})."""
    fragments = {}
    while True:
        heads = list(ICU_HEAD.finditer(text))
        if len(heads) <= 1:
            return text, fragments
        m = heads[1]
        end = match_brace(text, m.start())
        fragments[m.group(1)] = text[m.start():end + 1]
        text = text[:m.start()] + "{" + m.group(1) + "}" + text[end + 1:]


def as_plural(var: str, text: str):
    """A plain text treated as a plural with only an "other" branch (one locale has no plural for var)."""
    return "", var, "plural", {"other": text}, ""


def render(key: str, vi: str, en: str):
    """(vi_xml, en_xml, resource names) for one key.

    A plural in either locale makes the key a <plurals> (the plain locale repeats its text in every branch). A second
    (or nested) plural becomes its own <plurals name="key_var">: the main string takes it as a preformatted %N$s arg
    and the locale without that plural gets a bare "#".
    """
    vi, vi_extra = extract_secondary(vi)
    en, en_extra = extract_secondary(en)
    vi_icu, en_icu = parse_icu(vi), parse_icu(en)
    out_vi, out_en, names = "", "", set()
    for var in list(dict.fromkeys([*vi_extra, *en_extra])):
        v, e, n = plural(f"{key}_{var}", parse_icu(vi_extra.get(var, "{" + var + ", plural, other {#}}")),
                         parse_icu(en_extra.get(var, "{" + var + ", plural, other {#}}")))
        out_vi, out_en, names = out_vi + v, out_en + e, names | n
    if not vi_icu and not en_icu:
        v, e = plain(key, vi, en)
        return out_vi + v, out_en + e, names | {key}
    head = vi_icu or en_icu
    if en_icu and en_icu[2] != head[2]:
        en_icu = None
    if head[2] == "plural":
        v, e, n = plural(key, vi_icu or as_plural(head[1], vi), en_icu or as_plural(head[1], en))
    else:
        v, e, n = select(key, vi_icu or head, en_icu)
    return out_vi + v, out_en + e, names | n


GAP_ENTRY = re.compile(r'\n?[ \t]*<(string|plurals) name="([^"]+)"[^>]*>.*?</\1>', re.S)


def prune_gaps(generated: set):
    """Drop hand-written gap entries that localization.json now provides (avoids duplicate resources)."""
    for folder in ("values", "values-en"):
        for path in sorted((RES / folder).glob("strings_*_gaps.xml")):
            text = path.read_text(encoding="utf-8")
            pruned = GAP_ENTRY.sub(lambda m: "" if m.group(2) in generated else m.group(0), text)
            if pruned != text:
                path.write_text(pruned, encoding="utf-8")
                print(f"pruned {path.relative_to(ROOT)}")


def main(source: Path):
    data = json.loads(source.read_text(encoding="utf-8"))["strings"]
    vi_out, en_out, generated = [], [], set()
    for key, entry in data.items():
        if entry.get("release") == "Sau 1.0.0" or entry.get("deprecated"):
            continue
        vi = entry.get("vi", "TBD")
        if vi == "TBD":
            vi = VI_GAPS.get(key, key)
        en = entry.get("en", "TBD")
        if en == "TBD":
            en = vi
        vi_xml, en_xml, names = render(key, vi, en)
        vi_out.append(vi_xml)
        en_out.append(en_xml)
        generated |= names

    header = (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        "<!-- GENERATED by tools/generate_strings.py from docs/design-system/localization.json. Do not edit. -->\n"
        "<resources>\n"
    )
    (RES / "values").mkdir(parents=True, exist_ok=True)
    (RES / "values-en").mkdir(parents=True, exist_ok=True)
    (RES / "values" / "strings.xml").write_text(header + "".join(vi_out) + "</resources>\n", encoding="utf-8")
    (RES / "values-en" / "strings.xml").write_text(header + "".join(en_out) + "</resources>\n", encoding="utf-8")
    prune_gaps(generated)
    print(f"wrote {len(vi_out)} keys")


def demo():
    """Self-check of the ICU conversion (python3 tools/generate_strings.py --check)."""
    v, _, n = render("k", "{date} · {n, plural, other {# khoản}}", "{date} · {n, plural, one {# item} other {# items}}")
    assert n == {"k"} and '<item quantity="other">%2$s · %1$s khoản</item>' in v, v
    v, _, n = render("k", "{count, plural, =0 {Không có} other {# mục}}", "TBD")
    assert n == {"k", "k_zero"} and "k_zero\">Không có<" in v, v
    v, _, n = render("k", "{days, plural, one {1 ngày} other {# ngày · {nights} đêm}}", "x")
    assert '<item quantity="other">%1$s ngày · %2$s đêm</item>' in v, v
    assert '"k_one">1 ngày<' in v, v
    v, _, n = render("k", '{n, select, 1 {Mục này} other {{n} mục}} vào nhóm.', "x")
    assert n == {"k_1", "k_other"} and '"k_other">%1$s mục vào nhóm.<' in v, v
    v, _, n = render("k", "{direction, select, sent {Đã chuyển cho {name}} other {Đã nhận từ {name}}}", "x")
    assert '"k_sent">Đã chuyển cho %1$s<' in v, v
    v, e, n = render("k", "Còn {n} ngày", "{n, plural, one {# day left} other {# days left}}")
    assert n == {"k"} and '<item quantity="one">Còn %1$s ngày</item>' in v and '"one">%1$s day left<' in e, (v, e)
    v, e, n = render("k", "{days} ngày · {n} khoản", "{days, plural, one {# day} other {# days}} · {n, plural, one {# cost} other {# costs}}")
    assert n == {"k", "k_n"} and '"other">%1$s ngày · %2$s khoản<' in v and '"one">%1$s day · %2$s<' in e, (v, e)
    assert '<plurals name="k_n">' in v and '"other">%1$s<' in v and '"other">%1$s costs<' in e, (v, e)
    print("ok")


if __name__ == "__main__":
    if sys.argv[1] == "--check":
        demo()
    else:
        main(Path(sys.argv[1]))
