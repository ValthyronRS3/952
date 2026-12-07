#!/usr/bin/env python3
"""Fourth-pass Farming data generator.

Joins three verified sources into the two resource tables the Native950 Farming port reads:

  * reports/farming-wiki-seedbucket.tsv   - the RS3 wiki's own {{Infobox Seed}} bucket (level, seed
                                            amount, cycles x cycle length, plant/harvest/check XP,
                                            harvest lives, max harvest actions, yield per harvest,
                                            regrow, low/high life-save pair, gardener payment).
  * STAGES below                          - the 950 cache morph bands decoded in
                                            reports/patch-morphs-compact.txt (growth / watered /
                                            ready / diseased / dead / check-health / stump / pick base).
  * dumps/items.txt                       - id<->name resolution for produce and gardener payments.

Outputs resources/native950/farming-crops-950.tsv and resources/native950/farming-stages-950.tsv.
Run:  python tools/farming_build_tables.py
"""
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DUMPS = r"C:\Users\developer\Desktop\950RevTest\dumps\items.txt"

# family ids follow the original 910 FarmingManager PatchType ordinals, extended at the end.
ALLOTMENT, TREE, HOPS, FLOWER, FRUIT, BUSH, HERB, MUSHROOM, NIGHTSHADE, CACTUS, CALQUAT = 0, 1, 2, 3, 4, 5, 6, 8, 9, 10, 11

# seedId -> (family, wiki bucket page name, produce item id or 0 for "experience only",
#            alternative produce ids, patch filter (object ids) or None)
CROPS = [
    # ---- allotment -------------------------------------------------------------------------
    (5318, ALLOTMENT, "Potato seed", 1942, [], None),
    (5319, ALLOTMENT, "Onion seed", 1957, [], None),
    (5324, ALLOTMENT, "Cabbage seed", 1965, [], None),
    (5322, ALLOTMENT, "Tomato seed", 1982, [], None),
    (5320, ALLOTMENT, "Sweetcorn seed", 5986, [], None),
    (5323, ALLOTMENT, "Strawberry seed", 5504, [], None),
    (5321, ALLOTMENT, "Watermelon seed", 5982, [], None),
    (28262, ALLOTMENT, "Snape grass seed", 231, [], None),
    (28261, ALLOTMENT, "Sunchoke seed", 0, [], None),
    (28260, ALLOTMENT, "Fly trap seed", 0, [], None),
    # ---- flower ----------------------------------------------------------------------------
    (5096, FLOWER, "Marigold seed", 6010, [], None),
    (5097, FLOWER, "Rosemary seed", 6014, [], None),
    (5098, FLOWER, "Nasturtium seed", 6012, [], None),
    (5099, FLOWER, "Woad seed", 1793, [], None),
    (5100, FLOWER, "Limpwurt seed", 225, [], None),
    (14589, FLOWER, "White lily seed", 592, [], None),
    (28265, FLOWER, "Butterfly flower seed", 10020, [], None),
    (58976, FLOWER, "Starbloom flower seed", 58971, [], None),
    # ---- herb ------------------------------------------------------------------------------
    (5291, HERB, "Guam seed", 199, [], None),
    (5292, HERB, "Marrentill seed", 201, [], None),
    (5293, HERB, "Tarromin seed", 203, [], None),
    (5294, HERB, "Harralander seed", 205, [], None),
    (6311, HERB, "Gout tuber", 3261, [], None),
    (5295, HERB, "Ranarr seed", 207, [], None),
    (12176, HERB, "Spirit weed seed", 12174, [], None),
    (5296, HERB, "Toadflax seed", 3049, [], None),
    (5297, HERB, "Irit seed", 209, [], None),
    (14870, HERB, "Wergali seed", 14836, [], None),
    (5298, HERB, "Avantoe seed", 211, [], None),
    (5299, HERB, "Kwuarm seed", 213, [], None),
    (37952, HERB, "Bloodweed seed", 37975, [], [104327]),
    (5300, HERB, "Snapdragon seed", 3051, [], None),
    (5301, HERB, "Cadantine seed", 215, [], None),
    (5302, HERB, "Lantadyme seed", 2485, [], None),
    (48201, HERB, "Arbuck seed", 48243, [], None),
    (5303, HERB, "Dwarf weed seed", 217, [], None),
    (5304, HERB, "Torstol seed", 219, [], None),
    (21621, HERB, "Fellstalk seed", 21626, [], None),
    # ---- hops ------------------------------------------------------------------------------
    (5305, HOPS, "Barley seed", 6006, [], None),
    (5307, HOPS, "Hammerstone seed", 5994, [], None),
    (5308, HOPS, "Asgarnian seed", 5996, [], None),
    (60670, HOPS, "Wendlewick seed", 60664, [], None),
    (5306, HOPS, "Jute seed", 5931, [], None),
    (5309, HOPS, "Yanillian seed", 5998, [], None),
    (5310, HOPS, "Krandorian seed", 6000, [], None),
    (5311, HOPS, "Wildblood seed", 6002, [], None),
    (58882, HOPS, "Grapevine seed", 1987, [], None),
    (28263, HOPS, "Reed seed", 28312, [], None),
    (28264, HOPS, "Godly grapevine seed", 28309, [28310, 28308], None),
    # ---- bush ------------------------------------------------------------------------------
    (5101, BUSH, "Redberry seed", 1951, [], None),
    (5102, BUSH, "Cadavaberry seed", 753, [], None),
    (5103, BUSH, "Dwellberry seed", 2126, [], None),
    (5104, BUSH, "Jangerberry seed", 247, [], None),
    (5105, BUSH, "Whiteberry seed", 239, [], None),
    (5106, BUSH, "Poison ivy seed", 6018, [], None),
    (28266, BUSH, "Barberry seed", 0, [], None),
    # ---- tree ------------------------------------------------------------------------------
    (5312, TREE, "Acorn", 0, [], None),
    (5313, TREE, "Willow seed", 0, [], None),
    (5314, TREE, "Maple seed", 0, [], None),
    (5315, TREE, "Yew seed", 0, [], None),
    (5316, TREE, "Magic seed", 0, [], None),
    # ---- fruit tree ------------------------------------------------------------------------
    (5283, FRUIT, "Apple tree seed", 1955, [], None),
    (5284, FRUIT, "Banana tree seed", 1963, [], None),
    (5285, FRUIT, "Orange tree seed", 2108, [], None),
    (5286, FRUIT, "Curry tree seed", 5970, [], None),
    (5287, FRUIT, "Pineapple seed", 2114, [], None),
    (5288, FRUIT, "Papaya tree seed", 5972, [], None),
    (5289, FRUIT, "Palm tree seed", 5974, [], None),
    # ---- cactus ----------------------------------------------------------------------------
    (5280, CACTUS, "Cactus seed", 6016, [], None),
    (28259, CACTUS, "Prickly pear seed", 0, [], None),
    (28258, CACTUS, "Potato cactus seed", 3138, [], None),
    # ---- mushroom --------------------------------------------------------------------------
    (5282, MUSHROOM, "Bittercap mushroom spore", 6004, [], None),
    (21620, MUSHROOM, "Morchella mushroom spore", 21622, [], None),
    (48765, MUSHROOM, "Stinkshroom spore", 48712, [], None),
    (48766, MUSHROOM, "Tombshroom spore", 48711, [], None),
    # ---- cave nightshade -------------------------------------------------------------------
    (5281, NIGHTSHADE, "Cave nightshade seed", 2398, [], None),
    # ---- calquat ---------------------------------------------------------------------------
    (5290, CALQUAT, "Calquat tree seed", 5980, [], None),
]

# seedId -> sapling item planted instead of the seed (tree and fruit-tree families).
SAPLINGS = {
    5312: 5370, 5313: 5371, 5314: 5372, 5315: 5373, 5316: 5374,
    5283: 5496, 5284: 5497, 5285: 5498, 5286: 5499, 5287: 5500, 5288: 5501, 5289: 5502,
    5290: 5503,
}
# seedId -> (seedling, watered seedling) of the plant-pot chain.
SEEDLINGS = {
    5312: (5358, 5364), 5313: (5359, 5365), 5314: (5360, 5366), 5315: (5361, 5367), 5316: (5362, 5368),
    5283: (5480, 5488), 5284: (5481, 5489), 5285: (5482, 5490), 5286: (5483, 5491), 5287: (5484, 5492),
    5288: (5485, 5493), 5289: (5486, 5494), 5290: (5487, 5495),
}

# Decoded 950 varbit morph bands (reports/patch-morphs-compact.txt).
# seedId -> dict(growth, ready, watered, diseased, dead, check, stump, pickBase)
# "growth"/"watered"/"diseased"/"dead" are compact range lists; -1/None means the morph does not exist.
STAGES = {
    # allotment (watered band is the unwatered band + 64 for the seven classic crops)
    5318: dict(growth="6-9", ready=10, watered="70-73", diseased="135-137", dead="199-201"),
    5319: dict(growth="13-16", ready=17, watered="77-80", diseased="142-144", dead="206-208"),
    5324: dict(growth="20-23", ready=24, watered="84-87", diseased="149-151", dead="213-215"),
    5322: dict(growth="27-30", ready=31, watered="91-94", diseased="156-158", dead="220-222"),
    5320: dict(growth="34-39", ready=40, watered="98-103", diseased="163-167", dead="227-231"),
    5323: dict(growth="43-48", ready=49, watered="107-112", diseased="172-176", dead="236-240"),
    5321: dict(growth="52-59", ready=60, watered="116-123", diseased="181-187", dead="245-251"),
    28262: dict(growth="65,145-148", ready=81, watered="129,209-212", diseased="168-171", dead="232-235"),
    28261: dict(growth="66,152-155", ready=88, watered="130,216-219", diseased="177-180", dead="241-244"),
    28260: dict(growth="64,138-141", ready=74, watered="128,202-205", diseased="159-162", dead="223-226"),
    # flower
    5096: dict(growth="8-11", ready=12, watered="72-75", diseased="137-139", dead="201-204"),
    5097: dict(growth="13-16", ready=17, watered="77-80", diseased="142-144", dead="206-209"),
    5098: dict(growth="18-21", ready=22, watered="82-85", diseased="147-149", dead="211-214"),
    5099: dict(growth="23-26", ready=27, watered="87-90", diseased="152-154", dead="216-219"),
    5100: dict(growth="28-31", ready=32, watered="92-95", diseased="157-159", dead="221-224"),
    14589: dict(growth="37-40", ready=41),  # lilies have no Water option and no diseased/dead morph
    28265: dict(growth="42-45", ready=46, watered="106-109", diseased="171-173", dead="235-238"),
    58976: dict(growth="47-50", ready=51, watered="111-114", diseased="176-178", dead="240-243"),
    # herb (no watering; every herb shares one "Dead herbs" band)
    5291: dict(growth="4-7", ready=8, diseased="128-130", dead="170-172"),
    5292: dict(growth="11-14", ready=15, diseased="131-133", dead="170-172"),
    5293: dict(growth="18-21", ready=22, diseased="134-136", dead="170-172"),
    5294: dict(growth="25-28", ready=29, diseased="137-139", dead="170-172"),
    5295: dict(growth="32-35", ready=36, diseased="140-142", dead="170-172"),
    5296: dict(growth="39-42", ready=43, diseased="143-145", dead="170-172"),
    5297: dict(growth="46-49", ready=50, diseased="146-148", dead="170-172"),
    5298: dict(growth="53-56", ready=57, diseased="149-151", dead="170-172"),
    14870: dict(growth="60-63", ready=64, diseased="173-175", dead="170-172"),
    5299: dict(growth="68-71", ready=72, diseased="152-154", dead="170-172"),
    5300: dict(growth="75-78", ready=79, diseased="155-157", dead="170-172"),
    5301: dict(growth="82-85", ready=86, diseased="158-160", dead="170-172"),
    5302: dict(growth="89-92", ready=93, diseased="161-163", dead="170-172"),
    5303: dict(growth="96-99", ready=100, diseased="164-166", dead="170-172"),
    5304: dict(growth="103-106", ready=107, diseased="167-169", dead="170-172"),
    21621: dict(growth="67,110-112", ready=113, diseased="176-178", dead="170-172"),
    48201: dict(growth="179-182", ready=183, diseased="186-188", dead="170-172"),
    6311: dict(growth="192-195", ready=196, diseased="198-200", dead="201-203"),
    12176: dict(growth="204-207", ready=208, diseased="211-213", dead="170-172"),
    37952: dict(growth="214-217", ready=218, diseased="221-223", dead="170-172"),
    # hops
    5307: dict(growth="4-7", ready=8, watered="68-71", diseased="133-135", dead="197-199"),
    5308: dict(growth="11-15", ready=16, watered="75-79", diseased="140-143", dead="204-207"),
    5309: dict(growth="19-24", ready=25, watered="83-88", diseased="148-152", dead="212-216"),
    5310: dict(growth="28-34", ready=35, watered="92-98", diseased="157-162", dead="221-226"),
    5311: dict(growth="38-45", ready=46, watered="102-109", diseased="167-173", dead="231-237"),
    5305: dict(growth="49-52", ready=53, watered="113-116", diseased="178-180", dead="242-244"),
    5306: dict(growth="56-60", ready=61, watered="120-124", diseased="185-188", dead="249-252"),
    60670: dict(growth="139,125-128", ready=253, watered="132,181-184", diseased="200-203"),
    58882: dict(growth="67,110-112", ready=217, watered="131,174-176", diseased="117-119"),
    28263: dict(growth="66,80-82", ready=208, watered="130,144-146", diseased="99-101", dead="163-165"),
    28264: dict(growth="65,72-74", ready=189, watered="129,136-138", diseased="89-91", dead="153-155"),
    # bush (check-health then a pick band: value = pickBase + picks remaining)
    5101: dict(growth="5-9", check=250, pickBase=10, diseased="70-74", dead="134-138"),
    5102: dict(growth="15-20", check=251, pickBase=21, diseased="80-85", dead="144-149"),
    5103: dict(growth="26-32", check=252, pickBase=33, diseased="91-97", dead="155-161"),
    5104: dict(growth="38-45", check=253, pickBase=46, diseased="103-110", dead="167-174"),
    5105: dict(growth="51-58", check=254, pickBase=59, diseased="116-123", dead="180-187"),
    5106: dict(growth="197-204", check=255, pickBase=205, diseased="210-216,225", dead="217-224"),
    28266: dict(growth="128-132", check=249, pickBase=133, diseased="150-154", dead="162-166"),
    # tree (check-health, then a standing tree that can be chopped down to a stump)
    5312: dict(growth="8-11", check=12, ready=13, stump=14, diseased="73-75,77", dead="137-139,141"),
    5313: dict(growth="15-20", check=21, ready=22, stump=23, diseased="80-84,86", dead="144-148,150"),
    5314: dict(growth="24-31", check=32, ready=33, stump=34, diseased="89-95,97", dead="153-159,161"),
    5315: dict(growth="35-44", check=45, ready=46, stump=47, diseased="100-108,110", dead="164-172,174"),
    5316: dict(growth="48-59", check=60, ready=61, stump=62, diseased="113-123,125", dead="177-187,189"),
    # fruit tree
    5283: dict(growth="8-13", check=34, pickBase=14, stump=33, diseased="21-26", dead="27-32"),
    5284: dict(growth="35-40", check=61, pickBase=41, stump=60, diseased="48-53", dead="54-59"),
    5285: dict(growth="72-77", check=98, pickBase=78, stump=97, diseased="85-90", dead="91-96"),
    5286: dict(growth="99-104", check=125, pickBase=105, stump=124, diseased="112-117", dead="118-123"),
    5287: dict(growth="136-141", check=162, pickBase=142, stump=161, diseased="149-154", dead="155-160"),
    5288: dict(growth="163-168", check=189, pickBase=169, stump=188, diseased="176-181", dead="182-187"),
    5289: dict(growth="200-205", check=226, pickBase=206, stump=225, diseased="213-218", dead="219-224"),
    # cactus
    5280: dict(growth="8-14", check=31, pickBase=15, diseased="19-24", dead="25-30"),
    28259: dict(growth="32-38", check=53, pickBase=39, diseased="41-46", dead="47-52"),
    28258: dict(growth="54-60", check=77, pickBase=61, diseased="65-70", dead="71-76"),
    # mushroom (no check-health stage; the pick band directly follows the growth band)
    5282: dict(growth="4-9", pickBase=9, diseased="16-20", dead="21-25"),
    21620: dict(growth="26-31", pickBase=31, diseased="41-45", dead="46-50"),
    48766: dict(growth="51-56", pickBase=56, diseased="58-62", dead="63-67"),
    48765: dict(growth="68-73", pickBase=73, diseased="75-79", dead="80-84"),
    # cave nightshade (harvest lives, like an allotment, but never watered or protected)
    5281: dict(growth="4-7", ready=8, diseased="11-13", dead="14-16"),
    # calquat
    5290: dict(growth="4-11", check=34, pickBase=12, diseased="19-25", dead="26-32"),
}

# patch object id -> family. Only bases whose transform table matches the family prototype byte for
# byte (tools/FarmingPinProbe.java "compare") are registered.
PATCHES = [
    (8550, ALLOTMENT), (8551, ALLOTMENT), (8552, ALLOTMENT), (8553, ALLOTMENT), (8554, ALLOTMENT),
    (8555, ALLOTMENT), (8556, ALLOTMENT), (8557, ALLOTMENT), (21950, ALLOTMENT), (136786, ALLOTMENT),
    (136787, ALLOTMENT),
    (8388, TREE), (8389, TREE), (8390, TREE), (8391, TREE), (19147, TREE), (93288, TREE),
    (125581, TREE), (136781, TREE),
    (8173, HOPS), (8174, HOPS), (8175, HOPS), (8176, HOPS),
    (7847, FLOWER), (7848, FLOWER), (7849, FLOWER), (7850, FLOWER), (134120, FLOWER), (136763, FLOWER),
    (7962, FRUIT), (7963, FRUIT), (7964, FRUIT), (7965, FRUIT), (28919, FRUIT), (56667, FRUIT),
    (94323, FRUIT), (136764, FRUIT),
    (7577, BUSH), (7578, BUSH), (7579, BUSH), (7580, BUSH), (93285, BUSH),
    (8150, HERB), (8151, HERB), (8152, HERB), (8153, HERB), (12230, HERB), (93287, HERB),
    (104327, HERB), (136765, HERB),
    (8337, MUSHROOM), (95074, MUSHROOM), (127259, MUSHROOM),
    (7572, NIGHTSHADE),
    (7771, CACTUS), (109546, CACTUS), (114470, CACTUS), (122609, CACTUS),
    (7807, CALQUAT),
]


# Fields the wiki bucket leaves blank, filled from the individual seed page (or, where the wiki
# publishes nothing at all, from the nearest published crop of the same patch family - each such
# substitution is listed as a local approximation in reports/farming.md).
OVERRIDES = {
    # https://runescape.wiki/w/Wendlewick_seed - {{Infobox Seed}} gives harvestLife=3, cycle=5x10 but
    # publishes neither a harvest XP nor a low/high life-save pair. low/high borrowed from Jute seed
    # (level 13, the nearest published hops crop); harvest XP left at 0 rather than invented.
    60670: {"harvest_life": "3", "low": "113", "high": "180"},
}


def read_items():
    byname = {}
    with open(DUMPS, encoding="utf-8", errors="replace") as fh:
        for line in fh:
            parts = line.rstrip("\n").split("\t")
            if len(parts) < 2:
                continue
            try:
                ident = int(parts[0])
            except ValueError:
                continue
            byname.setdefault(parts[1].strip(), ident)
            byname.setdefault(parts[1].strip().replace(" (", "("), ident)
    return byname


def read_bucket():
    path = os.path.join(ROOT, "reports", "farming-wiki-seedbucket.tsv")
    with open(path, encoding="utf-8", errors="replace") as fh:
        header = fh.readline().rstrip("\n").split("\t")
        rows = {}
        for line in fh:
            cells = line.rstrip("\n").split("\t")
            cells += [""] * (len(header) - len(cells))
            rows[cells[0]] = dict(zip(header, cells))
    return rows


def num(text, default=0):
    text = (text or "").strip()
    if not text:
        return default
    try:
        value = float(text)
    except ValueError:
        return default
    return int(value) if value == int(value) else value


def payment(text, items):
    """"payment:Cabbages (10) x4; flower:..." -> "itemId:amount" or "-"."""
    for part in (text or "").split(";"):
        part = part.strip()
        if not part.startswith("payment:"):
            continue
        body = part[len("payment:"):].strip()
        match = re.match(r"^(.*?)\s*x(\d+)$", body)
        if not match:
            name, amount = body, 1
        else:
            name, amount = match.group(1).strip(), int(match.group(2))
        ident = items.get(name) or items.get(name.replace(" (", "("))
        if ident is None:
            print("  unresolved payment item: %r" % name, file=sys.stderr)
            return "-"
        return "%d:%d" % (ident, amount)
    return "-"


def expand(spec):
    if not spec:
        return []
    out = []
    for part in str(spec).split(","):
        if "-" in part:
            lo, hi = part.split("-")
            out.extend(range(int(lo), int(hi) + 1))
        else:
            out.append(int(part))
    return out


def compact(values):
    if not values:
        return "-"
    parts, start, prev = [], values[0], values[0]
    for v in values[1:]:
        if v == prev + 1:
            prev = v
            continue
        parts.append(str(start) if start == prev else "%d-%d" % (start, prev))
        start = prev = v
    parts.append(str(start) if start == prev else "%d-%d" % (start, prev))
    return ",".join(parts)


def main():
    items = read_items()
    bucket = read_bucket()
    crops, stages = [], []
    for seed, family, page, produce, alternatives, patches in CROPS:
        row = bucket.get(page)
        if row is None:
            raise SystemExit("no wiki bucket row for " + page)
        row = dict(row)
        row.update(OVERRIDES.get(seed, {}))
        stage = STAGES[seed]
        cycles = int(num(row["cycle"], 1))
        length = num(row["cycle_length"], 5)
        grow_minutes = int(round(cycles * length))
        lives = int(num(row["harvest_life"], 0))
        max_picks = int(num(row["max_harvest_action"], 0))
        yield_per = int(num(row["yield_per_harvest"], 0)) or 1
        if lives:
            max_picks = 0
        elif not max_picks:
            max_picks = 1
        crops.append([
            seed, family, int(num(row["level"], 1)), produce,
            num(row["plant_experience"], 0), num(row["harvest_experience"], 0),
            grow_minutes, int(num(row["seed_amount"], 1)),
            compact(expand(stage.get("growth"))), cycles,
            int(length), num(row["check_experience"], 0),
            int(num(row["low"], 0)), int(num(row["high"], 0)),
            max_picks, yield_per, max(0, int(num(row["regrow"], 0) or 0)),
            SAPLINGS.get(seed, 0), SEEDLINGS.get(seed, (0, 0))[0], SEEDLINGS.get(seed, (0, 0))[1],
            payment(row["protections"], items),
            ",".join(str(a) for a in alternatives) if alternatives else "-",
            ",".join(str(p) for p in patches) if patches else "-",
        ])
        stages.append([
            seed,
            compact(expand(stage.get("growth"))),
            stage.get("ready", -1),
            compact(expand(stage.get("watered"))),
            compact(expand(stage.get("diseased"))),
            compact(expand(stage.get("dead"))),
            stage.get("check", -1),
            stage.get("stump", -1),
            stage.get("pickBase", -1),
        ])

    def write(name, header, rows):
        path = os.path.join(ROOT, "resources", "native950", name)
        with open(path, "w", encoding="utf-8", newline="\n") as fh:
            fh.write("# " + header + "\n")
            for row in rows:
                fh.write("\t".join(str(c) for c in row) + "\n")
        print("wrote %s (%d rows)" % (path, len(rows)))

    write("farming-crops-950.tsv",
          "seed\ttype\tlevel\tproduce\tplantXp\tharvestXp\tgrowMinutes\tseeds\tgrowthValues\tcycles\t"
          "cycleMinutes\tcheckXp\tlow\thigh\tmaxPicks\tyieldPerPick\tregrowMinutes\tsapling\tseedling\t"
          "wateredSeedling\tprotectPayment\tproduceAlternatives\tpatchFilter",
          crops)
    write("farming-stages-950.tsv",
          "seed\tgrowth\tready\twatered\tdiseased\tdead\tcheck\tstump\tpickBase",
          stages)
    write("farming-patches-950.tsv", "objectId\tfamilyType", PATCHES)


if __name__ == "__main__":
    main()
