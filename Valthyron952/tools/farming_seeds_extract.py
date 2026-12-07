#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""Fourth-pass Farming audit helper.

Parses the RuneScape wiki `Seeds` page wikitext into one row per ordinary
training seed: family, level, seed name, flower/farmer protection, growth
time (stages x minutes), plant XP, harvest XP, check-health XP and produce.

Usage: python farming_seeds_extract.py <Seeds.wikitext> > farming-wiki-seeds.tsv
"""
import re
import sys

FAMILIES = [
    ("Allotments", "allotment"),
    ("Flowers", "flower"),
    ("Herbs", "herb"),
    ("Hops", "hops"),
    ("Bushes", "bush"),
    ("Trees", "tree"),
    ("Fruit trees", "fruittree"),
    ("Cacti", "cactus"),
    ("Mushrooms", "mushroom"),
    ("Special", "special"),
]

PLINKT = re.compile(r"\{\{\s*[Pp]link[t]?\|([^|}]+)")
NUM = re.compile(r"^-?[\d,]+(\.\d+)?$")


def sections(text):
    out = {}
    marks = []
    for m in re.finditer(r"^==([^=\n]+)==\s*$", text, re.M):
        marks.append((m.start(), m.group(1).strip()))
    for i, (pos, title) in enumerate(marks):
        end = marks[i + 1][0] if i + 1 < len(marks) else len(text)
        out[title] = text[pos:end]
    return out


def tables(chunk):
    """Yield the raw body of each wikitable in the chunk."""
    depth = 0
    start = None
    i = 0
    while i < len(chunk):
        if chunk.startswith("{|", i):
            if depth == 0:
                start = i
            depth += 1
            i += 2
            continue
        if chunk.startswith("|}", i):
            depth -= 1
            if depth == 0 and start is not None:
                yield chunk[start:i]
                start = None
            i += 2
            continue
        i += 1


def rows(body):
    """Split a wikitable body into data rows (lists of raw cell text)."""
    lines = body.split("\n")
    result = []
    current = None
    for line in lines:
        s = line.strip()
        if s.startswith("|-"):
            if current is not None:
                result.append(current)
            current = []
            continue
        if current is None:
            continue
        if s.startswith("!"):
            continue
        if s.startswith("|"):
            # one or more cells on this line, separated by ||
            for cell in s[1:].split("||"):
                current.append(cell.strip())
        elif current:
            current[-1] = current[-1] + "\n" + s
    if current:
        result.append(current)
    return [r for r in result if r]


def strip_attrs(cell):
    """Drop a leading rowspan/colspan/style attribute block."""
    m = re.match(r"^[^|{\[]*\|(?!\|)", cell)
    if m and ("span=" in m.group(0) or "style=" in m.group(0) or "class=" in m.group(0)):
        return cell[m.end():].strip()
    return cell


def plain(cell):
    c = strip_attrs(cell)
    names = PLINKT.findall(c)
    if names:
        extra = ""
        m = re.search(r"\{\{x\}\}\s*(\d+)|x\s*(\d+)", c)
        if m:
            extra = " x" + (m.group(1) or m.group(2))
        return "/".join(n.strip() for n in names) + extra
    c = re.sub(r"\{\{CoinsSort\|.*?\}\}\}\}", "", c, flags=re.S)
    c = re.sub(r"\{\{GEP\|[^}]*\}\}", "", c)
    c = re.sub(r"\{\{x\}\}", "x", c)
    c = re.sub(r"\[\[([^\]|]*\|)?([^\]]*)\]\]", r"\2", c)
    c = re.sub(r"\{\{[^{}]*\}\}", "", c)
    c = re.sub(r"<[^>]*>", " ", c)
    c = c.replace("\n", " ")
    return re.sub(r"\s+", " ", c).strip()


GROWTH = re.compile(u"(\\d+)\\s*(?:x|×|✕)\\s*(\\d+)\\s*(?:&nbsp;|\\s)*(min|hour)")


def growth(cell):
    c = plain(cell)
    m = GROWTH.search(c)
    if m:
        mult = 60 if m.group(3) == "hour" else 1
        return m.group(1), str(int(m.group(2)) * mult)
    return "", ""


def number(cell):
    c = plain(cell).replace(",", "")
    c = c.split(" ")[0] if c else ""
    return c if NUM.match(c) else plain(cell)


def main():
    text = open(sys.argv[1], encoding="utf-8").read()
    secs = sections(text)
    print("\t".join(["family", "level", "seed", "flowerProtect", "farmerPayment",
                     "stages", "minutesPerStage", "plantXp", "harvestXp", "checkXp", "produce"]))
    for title, family in FAMILIES:
        chunk = secs.get(title)
        if chunk is None:
            sys.stderr.write("missing section %s\n" % title)
            continue
        for body in tables(chunk):
            header = "\n".join(l for l in body.split("\n") if l.strip().startswith("!"))
            # The experience sub-header lists its columns in table order, which
            # differs per family (bushes and fruit trees put Check-health first).
            order = []
            for line in header.split("\n"):
                s = line.strip().lstrip("!").strip()
                if s in ("Plant", "Harvest", "Check-health", "Check health"):
                    order.append("check" if s.startswith("Check") else s.lower())
            if not order:
                order = ["plant"]
            has_check = "check" in order
            has_harvest = "harvest" in order
            flower_cols = 3 if "colspan=\"3\" | Flowers" in header else (1 if "Flowers" in header else 0)
            for r in rows(body):
                cells = [strip_attrs(c) for c in r]
                if len(cells) < 5:
                    continue
                lvl = plain(cells[0])
                if not re.match(r"^\d+$", lvl):
                    continue
                seed = plain(cells[1])
                # Locate the growth-time cell by shape; protection columns before it vary
                # in count (rowspans collapse them), so they are gathered, not indexed.
                gidx = None
                for j in range(2, len(cells)):
                    if GROWTH.search(plain(cells[j])):
                        gidx = j
                        break
                if gidx is None:
                    continue
                protection = [plain(cells[j]) for j in range(2, gidx)]
                flowers = [p for p in protection if p and flower_cols]
                farmer = protection[-1] if protection else ""
                stages, mins = growth(cells[gidx])
                idx = gidx + 1
                values = {"plant": "", "harvest": "", "check": ""}
                for column in order:
                    if idx < len(cells):
                        values[column] = number(cells[idx])
                    idx += 1
                plant, harvest, check = values["plant"], values["harvest"], values["check"]
                idx += 1  # cost column
                produce = plain(cells[idx]) if idx < len(cells) else ""
                print("\t".join([family, lvl, seed, "; ".join(f for f in flowers if f),
                                 farmer, stages, mins, plant, harvest, check, produce[:160]]))


if __name__ == "__main__":
    main()
