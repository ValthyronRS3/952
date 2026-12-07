"""Harvest branching NPC conversations from the RuneScape Wiki Transcript: namespace into
resources/native950/npc-transcripts-950.tsv (format 3) for the TOP50 #6 dialogue fallback.

Derived from temp/skills4/harvest_transcripts.py (first-spoken-section, three columns) and from the
round-1 version of this file (format 2: nodes, options, prompts, message boxes). Round 2 adds:

  * `--wt` / $DIALOGUE2_WT: the worktree to read and write. The round-1 file had the previous
    stream's worktree hard-coded, so re-running it wrote into another agent's tree.
  * CONDITIONS. A `{{Tcond}}` run of siblings becomes one guard GROUP of numbered VARIANTS and a
    `{{Topt|...|cond=...}}` becomes a one-variant group, emitted in the row's sixth column as
    `<group>.<variant>:<condition>`. Only conditions this engine can actually evaluate are
    compiled - quest state (the 950 quest catalogue, keyed by name), a skill level, coins carried,
    free backpack slots, and the wiki's "Otherwise:" as `else`. A group with any uncompilable
    variant is dropped whole, exactly as round 1 dropped every conditional branch, so nothing
    becomes a guess. Native950Transcripts plays the first variant whose condition holds and, when
    none holds and the group has no `else`, plays none of them.
  * SECTION CHOICE is no longer a choice where it does not have to be. Sibling sections whose own
    headings compile ("Before Vampyre Slayer" / "After Vampyre Slayer") are carried as variants of
    one guard group instead of one of them being picked for every player. A merge is taken only
    when it cannot leave the NPC silent: either a sibling whose heading is not a state at all
    becomes the group's `else` (the round-1 choice, kept as the default), or the conditions are
    provably exhaustive (see exhaustive()). The scoring itself is round-1's, unchanged.
  * IDENTITY-KEYED conversations. temp/top50/wiki/dialogue2/mute-resolution.tsv (written by
    tools/dialogue/resolve_mute_names.py) maps a mute placed npc id to its own location-specific
    wiki page; those pages are harvested under the key `id:<npcId>` and the identities that
    produced lines are written to resources/native950/dialogue-mutemap-950.tsv.
  * SPEAKER HEADS. resources/native950/dialogue-speakers-950.tsv maps a third-party speaker name to
    the one placed identity of that exact cache name, so the chatbox can show its own head.
  * Placement sources are only the *-npcs-950.tsv files whose own header is the placement header.
    melee-training-npcs-950.tsv matches the glob but is a life-points / Defence table with no
    coordinates; round 1 counted its ids as placed.

Round 7 (dialogfix) adds two readings, both measured in reports/r7-dialogfix-2026-09-22.md:

  * FINISHED WORLD EVENTS. A {{Tcond}} variant written for a moment inside the Battle of Lumbridge or the
    Lumbridge Rebuildathon (world_event_state) can never be current and is left out without counting
    as dropped; "After the Lumbridge Rebuildathon" is every character's state and becomes the
    group's `else`. Transcript:Hans's castle answer is the case that needed it.
  * {{Tact|below}} LINKS. An option whose only content is a bare {{Tact|below}} takes a copy of the
    branch of the same-labelled option on an enclosing option page (link_below); an unmatched one
    stays an action this engine cannot perform, as before.

Run (Git Bash, from anywhere):
  python <worktree>/tools/dialogue/harvest_transcripts.py [--write] [--limit N] [--offline]
"""
import collections, html, io, json, os, re, sys, time, urllib.parse, urllib.request

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8", errors="replace")
ROOT = r"C:/Users/developer/Desktop/950RevTest"
WT = os.environ.get("DIALOGUE_WT", ROOT + "/temp/top50/wt/r6-dialogue")
for _i, _a in enumerate(sys.argv):
    if _a == "--wt" and _i + 1 < len(sys.argv):
        WT = sys.argv[_i + 1]
STAMP = "2026-09-22"
# Round 7 (dialogfix): the report TSVs this harvest writes are named for the round that ran it, so a
# re-run does not overwrite round 6's own evidence files.
ROUND = os.environ.get("DIALOGUE_ROUND", "r7-dialogfix")
OUT = WT + "/resources/native950/npc-transcripts-950.tsv"
MUTEMAP_OUT = WT + "/resources/native950/dialogue-mutemap-950.tsv"
SPEAKERS_OUT = WT + "/resources/native950/dialogue-speakers-950.tsv"
ITEMS_OUT = WT + "/resources/native950/dialogue-items-950.tsv"
PLACED_OUT = WT + "/reports/%s-placed-npcs-%s.tsv" % (ROUND, STAMP)
HARVEST_OUT = WT + "/reports/%s-harvest-%s.tsv" % (ROUND, STAMP)
CONDITIONS_OUT = WT + "/reports/%s-conditions-%s.tsv" % (ROUND, STAMP)
PRICES_OUT = WT + "/reports/%s-money-prices-%s.tsv" % (ROUND, STAMP)
SPAWNS = WT + "/data/npcs/spawns.json"
VALIDITY = WT + "/resources/native950/id-validity-950.json"
RES = WT + "/resources/native950"
NPC_DUMP = ROOT + "/dumps/npcs.txt"
ITEM_DUMP = ROOT + "/dumps/items.txt"
# The earlier rounds' page caches are reused as-is; new titles land in this round's own directory
# (round 6 no longer writes into the round-3 stream's cache).
CACHES = [ROOT + "/temp/top50/wiki/r6-dialogue/transcripts",
          ROOT + "/temp/top50/wiki/dialogue3/transcripts",
          ROOT + "/temp/top50/wiki/dialogue2/transcripts",
          ROOT + "/temp/top50/wiki/dialogue/transcripts"]
WIKI2 = ROOT + "/temp/top50/wiki/dialogue2"
WIKI3 = ROOT + "/temp/top50/wiki/dialogue3"
QUESTS = WIKI2 + "/quests-950.tsv"
# Round 3's resolution, when tools/dialogue/resolve_mute_names.py has been re-run here; round 2's
# otherwise, so the harvester still works on a fresh checkout.
MUTE_RESOLUTION = WIKI3 + "/mute-resolution.tsv"
MUTE_RESOLUTION_R2 = WIKI2 + "/mute-resolution.tsv"
UA = {"User-Agent": "950RevTest-top50/1.0 (local research; r6 dialogue stream)"}

# Bounds. Native950Transcripts (Java) enforces the same numbers when it loads the table.
# MAX_OPTIONS is interface 1188's own five option rows (reports/r2-dialogue2-option-script-950.txt);
# MAX_LINES and MAX_DEPTH have no client counterpart and are set to what the wiki's trees need.
MAX_DEPTH, MAX_OPTIONS, MAX_LINES, MAX_NODES, MAX_TEXT, MAX_LABEL = 10, 5, 40, 120, 400, 80
MAX_GROUPS, MAX_VARIANTS, MAX_ANY_VARIANTS = 32, 8, 40
# MAX_LINES is the widest RESOLUTION of a node (what one player is shown), not its row count: a
# thirty-alternative random greeting list is thirty rows that never play together. MAX_LINE_ROWS
# bounds the rows themselves.
MAX_LINE_ROWS = 400
# Page target: one chatbox page per row. MAX_TEXT is the loader's hard cap; MAX_PAGE is what the
# harvester actually emits (see reports/top50-dialogue-2026-09-20.md, "line limits").
MAX_PAGE = 250
MAX_NPCS, MAX_ROWS = 8192, 80000
COINS = 995
PLACEMENT_HEADER = "npcId\tx\ty\tplane\twanderRadius\tcacheName\tarea"

SKILLS = ["Attack", "Defence", "Strength", "Constitution", "Ranged", "Prayer", "Magic", "Cooking",
          "Woodcutting", "Fletching", "Fishing", "Firemaking", "Crafting", "Smithing", "Mining",
          "Herblore", "Agility", "Thieving", "Slayer", "Farming", "Runecrafting", "Hunter",
          "Construction", "Summoning", "Dungeoneering", "Divination", "Invention", "Archaeology",
          "Necromancy"]
SKILL_ID = {name.lower(): index for index, name in enumerate(SKILLS)}
WORD_COUNT = {"a": 1, "an": 1, "one": 1, "two": 2, "three": 3, "four": 4, "five": 5, "six": 6,
              "seven": 7, "eight": 8, "nine": 9, "ten": 10}


# ----------------------------------------------------------------------------- placed NPCs

def npc_names():
    names = {}
    with open(NPC_DUMP, encoding="utf-8", errors="replace") as f:
        for line in f:
            parts = line.rstrip("\n").split("\t")
            if len(parts) >= 2 and parts[0].isdigit():
                names[int(parts[0])] = parts[1]
    return names


def id_set(spec):
    out = set()
    for part in spec.split(","):
        if not part:
            continue
        if "-" in part:
            a, b = part.split("-", 1)
            out.update(range(int(a), int(b) + 1))
        else:
            out.add(int(part))
    return out


def safe_npc_ids():
    d = json.load(open(VALIDITY, encoding="utf-8"))["kinds"]["npc"]
    safe = id_set(d["same"])
    safe.update(int(k) for k in d.get("restyled", {}))
    return safe


def is_placement_table(path):
    """True only for a *-npcs-950.tsv whose own header is the placement header."""
    for line in open(path, encoding="utf-8", errors="replace"):
        if line.startswith("#"):
            if line.strip("#\n").strip() == PLACEMENT_HEADER:
                return True
            continue
        if line.strip():
            return False
    return False


def placed():
    """{npcId: set(sources)} for every identity a 950 placement table names (see PLACED_OUT)."""
    rows = {}
    safe = safe_npc_ids()
    text = open(SPAWNS, encoding="utf-8", errors="replace").read()
    for m in re.finditer(r'"npcId"\s*:\s*(\d+)', text):
        i = int(m.group(1))
        if i in safe:
            rows.setdefault(i, set()).add("spawns.json")
    for file in sorted(os.listdir(RES)):
        if not file.endswith(".tsv"):
            continue
        path = os.path.join(RES, file)
        if file.endswith("-npcs-950.tsv"):
            if not is_placement_table(path):
                continue
            source = "overlay:" + file[:-len("-npcs-950.tsv")]
        elif file in ("necromancy-spawns-950.tsv", "fishing-spawns-950.tsv", "divination-elder-spawns-950.tsv"):
            source = file[:-len("-950.tsv")]
        else:
            continue
        with open(path, encoding="utf-8", errors="replace") as f:
            for line in f:
                if not line.strip() or line.startswith("#"):
                    continue
                cell = line.rstrip("\n").split("\t")
                if cell and cell[0].isdigit():
                    rows.setdefault(int(cell[0]), set()).add(source)
    return rows


def placed_tiles():
    """{npcId: [(x, y, plane)]} for every placement row placed() counts (round 6: town pools)."""
    tiles = collections.defaultdict(list)
    for row in json.load(open(SPAWNS, encoding="utf-8", errors="replace")):
        loc = row.get("location") or {}
        if "npcId" in row and "x" in loc:
            tiles[int(row["npcId"])].append((int(loc["x"]), int(loc["y"]), int(loc.get("z", 0))))
    for file in sorted(os.listdir(RES)):
        path = os.path.join(RES, file)
        if not file.endswith("-npcs-950.tsv") or not is_placement_table(path):
            continue
        with open(path, encoding="utf-8", errors="replace") as f:
            for line in f:
                cell = line.rstrip("\n").split("\t")
                if line.startswith("#") or len(cell) < 4 or not cell[0].isdigit():
                    continue
                try:
                    tiles[int(cell[0])].append((int(cell[1]), int(cell[2]), int(cell[3])))
                except ValueError:
                    continue
    return tiles


def town_boxes():
    """{town key: (minX, maxX, minY, maxY)}: the extent of that town's OWN placement overlay
    (resources/native950/<town>-npcs-950.tsv), so "inside Lumbridge" is the project's own data."""
    boxes = {}
    for town in TOWNS:
        path = os.path.join(RES, town + "-npcs-950.tsv")
        if not os.path.exists(path) or not is_placement_table(path):
            continue
        xs, ys = [], []
        with open(path, encoding="utf-8", errors="replace") as f:
            for line in f:
                cell = line.rstrip("\n").split("\t")
                if line.startswith("#") or len(cell) < 4 or not cell[0].isdigit():
                    continue
                try:
                    xs.append(int(cell[1]))
                    ys.append(int(cell[2]))
                except ValueError:
                    continue
        if xs:
            boxes[town] = (min(xs), max(xs), min(ys), max(ys))
    return boxes


def single_town(tiles, boxes):
    """The one town whose overlay extent holds EVERY placement of an identity, or None."""
    if not tiles:
        return None
    found = None
    for town, (x0, x1, y0, y1) in boxes.items():
        if all(x0 <= x <= x1 and y0 <= y <= y1 for x, y, _ in tiles):
            if found is not None:
                return None               # overlapping extents: not one town
            found = town
    return found


def shop_stores():
    """{lower NPC name: {lower wiki store name}} for every NPC Native950Shops routes
    (resources/native950/shops-950.json -> data/items/shops.json)."""
    names = {row["shopId"]: row.get("name") or "" for row in
             json.load(open(WT + "/data/items/shops.json", encoding="utf-8", errors="replace"))}
    out = collections.defaultdict(set)
    for row in json.load(open(RES + "/shops-950.json", encoding="utf-8", errors="replace")):
        store = names.get(row.get("shopId"), "")
        if store and row.get("npcName"):
            out[row["npcName"].lower()].add(store.lower())
    return out


def receivable_items():
    """{normalised item name: id} for names that exactly ONE un-noted, un-lent, non-placeholder 950 item
    carries (dumps/items.txt details column): a purchase must hand over one definite item. "Kebab"
    is 1971 (1972 is its noted form)."""
    by_name = collections.defaultdict(list)
    with open(ITEM_DUMP, encoding="utf-8", errors="replace") as f:
        for line in f:
            cell = line.rstrip("\n").split("\t")
            if len(cell) < 2 or not cell[0].isdigit() or not cell[1].strip() or cell[1] == "null":
                continue
            details = (cell[2] if len(cell) > 2 else "").lower()
            if re.search(r"\b(?:noted|placeholder|lent|borrowed)\b", details):
                continue
            by_name[normal_item(cell[1])].append(int(cell[0]))
    return {name: ids[0] for name, ids in by_name.items() if len(ids) == 1}


# ----------------------------------------------------------------------------- identity tables

def quest_keys():
    """{lowercased quest name: catalogue key} from the 950 cache's own quest catalogue.

    Written by tools/dialogue/DialogueSurfaceProbe.java (Native950QuestCatalog.all()), so a quest
    name only compiles into a condition when THIS cache has that quest."""
    out = {}
    for line in open(QUESTS, encoding="utf-8", errors="replace"):
        cell = line.rstrip("\n").split("\t")
        if len(cell) < 3 or not cell[0].isdigit():
            continue
        key, name = int(cell[0]), cell[1]
        out[name.lower()] = key
        bare = re.sub(r"\s*\((?:miniquest|saga|quest)\)\s*$", "", name, flags=re.I).strip().lower()
        out.setdefault(bare, key)
    return out


def item_ids():
    """{lowercased item name: id} for names EXACTLY ONE 950 item carries.

    13,908 of the cache's item names are carried by more than one id (five items are called
    "Silverlight"), and nothing on a wiki page says which one a condition means, so an ambiguous
    name resolves to nothing rather than to a guess."""
    by_name = collections.defaultdict(list)
    with open(ITEM_DUMP, encoding="utf-8", errors="replace") as f:
        for line in f:
            cell = line.rstrip("\n").split("\t")
            if len(cell) >= 2 and cell[0].isdigit() and cell[1].strip() and cell[1] != "null":
                by_name[normal_item(cell[1])].append(int(cell[0]))
    return {name: ids[0] for name, ids in by_name.items() if len(ids) == 1}


def dump_item_name(item_id):
    """The 950 cache's own spelling of an item id, from dumps/items.txt."""
    with open(ITEM_DUMP, encoding="utf-8", errors="replace") as f:
        for line in f:
            cell = line.rstrip("\n").split("\t")
            if len(cell) >= 2 and cell[0].isdigit() and int(cell[0]) == item_id:
                return cell[1]
    raise SystemExit("item %d is not in %s" % (item_id, ITEM_DUMP))


def normal_item(name):
    """One spelling for an item name: lower case, one space, a space before a parenthetical."""
    text = re.sub(r"\s+", " ", (name or "").strip().lower())
    return re.sub(r"\s*\(", " (", text).strip()


def mute_resolution():
    """[(npcId, cacheName, wikiPage, evidence)] from tools/dialogue/resolve_mute_names.py."""
    path = MUTE_RESOLUTION if os.path.exists(MUTE_RESOLUTION) else MUTE_RESOLUTION_R2
    if not os.path.exists(path):
        print("no", MUTE_RESOLUTION, "- run tools/dialogue/resolve_mute_names.py first")
        return []
    rows = []
    for line in open(path, encoding="utf-8", errors="replace"):
        if line.startswith("#") or not line.strip():
            continue
        cell = line.rstrip("\n").split("\t")
        if len(cell) == 4 and cell[0].isdigit():
            rows.append((int(cell[0]), cell[1], cell[2], cell[3]))
    return rows


# ----------------------------------------------------------------------------- condition compiler

# ------------------------------------------------------------------ prices stated on the page

COIN_WORD = r"(?:coins?|gp|gold pieces?|gold coins?)"
# Three tiers, most authoritative first. Tier 1 is the wiki's own statement of what the transaction
# TAKES, tier 2 the branch's own narration of the payment, tier 3 a price quoted in the surrounding
# speech ("The trip will cost you 30 coins.", "I'll sell it to you for 35 gp if you like.").
PRICE_TIERS = (
    re.compile(r"\{\{\s*[TQ]act\s*\|\s*removes\s*=\s*(?:\[\[)?\s*([\d][\d,]{0,12})\s*(?:x\s*)?"
               + COIN_WORD, re.I),
    re.compile(r"\b(?:pay|pays|paid|paying|hand over|hands over|handed over|handing over)\b"
               r"[^.!?]{0,40}?\b([\d][\d,]{0,12})\s*" + COIN_WORD + r"\b", re.I),
    re.compile(r"\b(?:cost|costs|costing|price|prices|charge|charges|fee|for|just|only|at)\b"
               r"[^.!?]{0,40}?\b([\d][\d,]{0,12})\s*" + COIN_WORD + r"\b", re.I),
)
MAX_PRICE = 2000000000


def price_from(texts):
    """(amount, tier, evidence) for the coin amount these context texts state, or (None, 0, "").

    `texts` is scanned in priority order for each tier in turn, so the wiki's own
    {{Tact|removes=N coins}} beats the narration, which beats a price quoted in speech. The caller
    supplies the group's own subtree first (in document order) and then the enclosing context
    nearest-first, so a page that quotes several prices (Elstan's rake, compost and watering can)
    resolves each group against its own."""
    for number, tier in enumerate(PRICE_TIERS, 1):
        for text in texts:
            m = tier.search(text)
            if not m:
                continue
            try:
                amount = int(m.group(1).replace(",", ""))
            except ValueError:
                continue
            if 1 <= amount <= MAX_PRICE:
                return amount, number, re.sub(r"\s+", " ", text).strip()[:160]
    return None, 0, ""


class Conditions:
    """Wiki condition prose -> a Native950Transcripts guard condition, or None."""

    def __init__(self, quests, items=None):
        self.quests = quests
        self.items = items or {}
        # {itemName: id} for every item a shipped condition depends on, so the pin file and
        # dialogue-items-950.tsv hold exactly those and no more.
        self.items_used = {}
        self.seen = collections.Counter()
        self.compiled_seen = collections.Counter()
        self.compiled = {}
        # Every money condition and the price the page stated for it, for review; `key` is set by
        # main() to the conversation being harvested.
        self.prices = []
        self.key = ""

    def quest_key(self, name):
        text = re.sub(r"^(?:the)\s+", "", name.strip(), flags=re.I).strip(" .:,")
        return self.quests.get(text.lower()) or self.quests.get(name.strip().lower())

    def compile(self, raw, record=True, context=None):
        text = (raw or "").strip()
        text = re.sub(r"\s+", " ", text).rstrip(":").strip()
        if not text:
            return None
        if record:
            self.seen[text] += 1
        # "enough money" names no number, so its answer depends on the PAGE, not only on the text:
        # it cannot be memoised and it is the one route that needs the surrounding context.
        pol = self._enough_money(text.lower())
        if pol is not None:
            amount, tier, evidence = price_from(context or [])
            out = None if amount is None else ("money=%d" if pol else "poor=%d") % amount
            if out:
                if record:
                    self.compiled_seen[text] += 1
                self.compiled[text] = ("money=<page price>" if pol else "poor=<page price>")
            else:
                self.compiled.setdefault(text, None)
            if record:
                self.prices.append((self.key, text, out or "-", tier, evidence))
            return out
        if text in self.compiled:
            out = self.compiled[text]
            if out and record:
                self.compiled_seen[text] += 1
            return out
        out = self._compile(text)
        self.compiled[text] = out
        if out and record:
            self.compiled_seen[text] += 1
        return out

    def _compile(self, text):
        low = text.lower()
        if low in ("otherwise", "else", "in all other cases"):
            return "else"
        # The quest route goes first because it validates itself by an exact catalogue-name match,
        # and several quest titles contain the words the other routes must refuse ("Rag and Bone
        # Man", "Flesh and Bone").
        quest = self._quest(text)
        if quest:
            return quest
        skill = self._skill(text)
        if skill:
            return skill
        space = self._space(low)
        if space:
            return space
        held = self._item(low)
        if held:
            return held
        # A whole-backpack statement, which the free-slot gate answers exactly.
        if low in ("if the player has an empty inventory", "if the player has an empty backpack",
                   "with an empty backpack", "with an empty inventory"):
            return "space=28"
        if low in ("if the player's backpack is full", "if the player's inventory is full",
                   "with a full backpack", "with a full inventory",
                   "if the player has a full backpack", "if the player has a full inventory"):
            return "full=1"
        return self._coins(low)

    # -- "enough money": True when the condition is "has enough", False when "has not enough",
    #    None when this is not a money condition at all. The AMOUNT is not in the text; price_from
    #    reads it off the page. Every pattern is anchored to the whole condition, so a compound
    #    ("With enough money but without space in backpack") still matches nothing.
    ENOUGH = r"enough\s+(?:money|coins?|gp|gold(?:\s+coins?)?)"
    WHERE = (r"(?:\s+(?:in|on)\s+(?:the\s+|their\s+|your\s+)?"
             r"(?:backpack|inventory|money\s*pouch)(?:\s+or\s+(?:their\s+|the\s+)?"
             r"(?:money\s*pouch|backpack|inventory))?)?")

    def _enough_money(self, low):
        positive = (r"^(?:if\s+(?:the\s+player|you)\s+(?:has|have|had)|with|once\s+the\s+player\s+has)"
                    r"\s+(?:at\s+least\s+)?" + self.ENOUGH + self.WHERE + r"$")
        negative = (r"^(?:if\s+(?:the\s+player|you)\s+(?:does\s+not|doesn't|do\s+not|don't)\s+have"
                    r"|if\s+the\s+player\s+lacks|without|with\s+no|with\s+insufficient)"
                    r"\s+" + self.ENOUGH + self.WHERE + r"$")
        if re.match(negative, low):
            return False
        if re.match(positive, low):
            return True
        return None

    # Every non-quest pattern is anchored to the WHOLE condition text, so a compound condition
    # ("With 75 steel arrows and 999 coins", "With enough coins and two free spaces in backpack",
    # "Without space in backpack for extra vials") matches nothing and is left uncompiled instead
    # of being silently reduced to the one clause this engine happens to understand.
    NEGATIVE = r"without|with no|with insufficient|if the player has no|if the player does not have|if the player doesn't have|if the player does not yet have"
    POSITIVE = r"with|if the player has|once the player has"
    QUANTITY = r"|".join(list(WORD_COUNT) + [r"\d+"])

    # -- backpack space: "With free backpack space", "Without two free spaces in backpack", ...
    def _space(self, low):
        m = re.match(r"^(?P<pol>" + self.NEGATIVE + r"|" + self.POSITIVE + r")"
                     # "enough space" is unquantified prose, so it is deliberately NOT accepted.
                     r"\s+(?:any\s+)?(?:at\s+least\s+)?(?P<n>" + self.QUANTITY + r")?\s*"
                     r"(?:free\s+)?(?:backpack\s+|inventory\s+)?(?:space|spaces|slot|slots)"
                     r"(?:\s+in\s+(?:the\s+|their\s+)?backpack)?$", low)
        if not m:
            return None
        count = 1
        if m.group("n"):
            count = int(m.group("n")) if m.group("n").isdigit() else WORD_COUNT[m.group("n")]
        if count < 1 or count > 28:
            return None
        negative = re.match(r"^(?:" + self.NEGATIVE + r")$", m.group("pol")) is not None
        return ("full=%d" if negative else "space=%d") % count

    # -- coins: "Without 120,000 coins", "With at least 1,000 coins"
    #    Round 2 compiled these to carry=995/lack=995, which counts the BACKPACK only, so a player
    #    whose coins sit in the money pouch saw the "without" branch. The engine's own definition of
    #    having money is Player.hasMoney (backpack + pouch), which is also what ShopViewer.buy
    #    spends, so these compile to money=/poor= like the "enough money" wordings.
    def _coins(self, low):
        # Round 6: "If the player has no coins" / "Without any coins" (Karim's kebab) mean fewer than one.
        if re.match(r"^(?:if the player has no|without any|with no)\s+(?:coins?|money|gp)" + self.WHERE + r"$", low):
            return "poor=1"
        m = re.match(r"^(?P<pol>" + self.NEGATIVE + r"|" + self.POSITIVE + r")"
                     r"\s+(?:at\s+least\s+|the\s+)?(?P<n>[\d,]{1,13}|" + "|".join(WORD_COUNT) + r")"
                     r"\s+(?:gp|coins?|gold coins?)"
                     + self.WHERE + r"$", low)
        if not m:
            return None
        try:
            n = m.group("n")
            amount = WORD_COUNT[n] if n in WORD_COUNT else int(n.replace(",", ""))
        except ValueError:
            return None
        if amount < 1 or amount > MAX_PRICE:
            return None
        negative = re.match(r"^(?:" + self.NEGATIVE + r")$", m.group("pol")) is not None
        return ("poor=%d" if negative else "money=%d") % amount

    # -- an item the player is holding or wearing. Every pattern is anchored to the whole condition
    #    and names ONE item, so a compound ("With Excalibur in the backpack and having previously
    #    enhanced it") matches nothing; the item name must be one exactly one 950 item carries.
    ITEM = r"(?P<item>[a-z0-9'\- ]{2,48}(?: ?\([a-z0-9 ]{1,12}\))?(?:\(i\))?)"
    HELD = r"(?:in|into) (?:the |their |your |his |her )?(?:backpack|inventory)"
    ARTICLE = r"(?:a |an |the |your |their )?"

    def _item(self, low):
        for pattern, kind in (
            (r"^with " + self.ARTICLE + self.ITEM + r" " + self.HELD + r"$", "carry"),
            (r"^if " + self.ARTICLE + r"player has " + self.ARTICLE + self.ITEM + r" " + self.HELD + r"$", "carry"),
            (r"^if the player has " + self.ARTICLE + self.ITEM + r" " + self.HELD + r"$", "carry"),
            (r"^if the player is carrying " + self.ARTICLE + self.ITEM + r"$", "carry"),
            (r"^while carrying " + self.ARTICLE + self.ITEM + r"$", "carry"),
            (r"^without " + self.ARTICLE + self.ITEM + r" " + self.HELD + r"$", "lack"),
            (r"^if the player (?:does not|doesn't) have " + self.ARTICLE + self.ITEM + r" " + self.HELD + r"$", "lack"),
            (r"^if the player is not carrying " + self.ARTICLE + self.ITEM + r"$", "lack"),
            (r"^with " + self.ARTICLE + self.ITEM + r" equipped$", "equip"),
            (r"^while (?:wearing|wielding) " + self.ARTICLE + self.ITEM + r"$", "equip"),
            (r"^if the player (?:has|is) (?:wearing |wielding )?" + self.ARTICLE + self.ITEM + r" equipped$", "equip"),
            (r"^if the player is (?:wearing|wielding) " + self.ARTICLE + self.ITEM + r"$", "equip"),
            (r"^without " + self.ARTICLE + self.ITEM + r" equipped$", "unequip"),
            (r"^if the player (?:does not|doesn't) have " + self.ARTICLE + self.ITEM + r" equipped$", "unequip"),
            (r"^if the player is(?:n't| not) (?:wearing|wielding) " + self.ARTICLE + self.ITEM + r"$", "unequip"),
            (r"^if not (?:wearing|wielding) " + self.ARTICLE + self.ITEM + r"$", "unequip"),
        ):
            m = re.match(pattern, low)
            if not m:
                continue
            name = normal_item(m.group("item"))
            item = self.items.get(name)
            if item is None:
                continue
            self.items_used[name] = item
            if kind == "carry":
                return "carry=%d=1" % item
            if kind == "lack":
                return "lack=%d=1" % item
            return ("equip=%d" if kind == "equip" else "unequip=%d") % item
        return None

    # -- skill levels
    def _skill(self, text):
        skills = "|".join(re.escape(name) for name in SKILLS)
        for pattern, op in (
            (r"^with at least level (\d+) (" + skills + r")$", "ge"),
            (r"^with level (\d+) (" + skills + r")$", "ge"),
            (r"^with (\d+) (" + skills + r")$", "ge"),
            (r"^after reaching level (\d+) (" + skills + r")$", "ge"),
            (r"^if the player is level (\d+) or above(?: in)? (" + skills + r")$", "ge"),
            (r"^if the player has level (\d+)(?: in)? (" + skills + r")(?: or above)?$", "ge"),
            (r"^if the player has at least (?:level )?(\d+)(?: in)? (" + skills + r")$", "ge"),
            (r"^if the player has (\d+)(?: in)? (" + skills + r")$", "ge"),
            (r"^with at least (\d+)(?: in)? (" + skills + r")$", "ge"),
            (r"^at level (\d+)(?: in)? (" + skills + r")$", "ge"),
            (r"^before reaching level (\d+) (" + skills + r")$", "lt"),
            (r"^if the player is below level (\d+)(?: in)? (" + skills + r")$", "lt"),
            (r"^with less than level (\d+)(?: in)? (" + skills + r")$", "lt"),
            (r"^below level (\d+)(?: in)? (" + skills + r")$", "lt"),
            (r"^if the player does(?: not|n't) have (?:level )?(\d+)(?: in)? (" + skills + r")$", "lt"),
            (r"^without (?:level )?(\d+)(?: in)? (" + skills + r")$", "lt"),
        ):
            m = re.match(pattern, text.strip(), re.I)
            if m:
                level = int(m.group(1))
                skill = SKILL_ID.get(m.group(2).lower())
                if skill is None or level < 1 or level > 120:
                    return None
                return "level=%d=%s=%d" % (skill, op, level)
        return None

    # -- quest state
    def _quest(self, text):
        for pattern, states in (
            (r"^after (?:completing |finishing )?(?:the )?(.+)$", "2"),
            (r"^having completed (?:the )?(.+)$", "2"),
            (r"^if the player has completed (?:the )?(.+)$", "2"),
            (r"^with (?:the )?(.+) completed$", "2"),
            (r"^before (?:starting |beginning )?(?:the )?(.+)$", "01"),
            (r"^if the player has not (?:yet )?(?:started|completed) (?:the )?(.+)$", "01"),
            (r"^without (?:the )?(.+) completed$", "01"),
            (r"^during (?:the )?(.+)$", "1"),
        ):
            m = re.match(pattern, text.strip(), re.I)
            if not m:
                continue
            key = self.quest_key(m.group(1))
            if key:
                return "quest=%d=%s" % (key, states)
        return None


# ----------------------------------------------------------------------------- wiki access

def api(params, tries=4):
    url = "https://runescape.wiki/api.php?" + urllib.parse.urlencode(params)
    for attempt in range(tries):
        try:
            return json.load(urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=180))
        except Exception:
            if attempt == tries - 1:
                raise
            time.sleep(2 * (attempt + 1))


def cache_name_for(name):
    return re.sub(r"[^A-Za-z0-9._()' -]", "_", name) + ".wikitext"


def cached_path(name):
    """An existing cache file for this title, preferring this stream's own directory."""
    for directory in CACHES:
        path = os.path.join(directory, cache_name_for(name))
        if os.path.exists(path):
            return path
    return None


def fetch_pages(names, offline):
    """{name: wikitext or None}. Cached per page; only uncached names hit the API (50 per call)."""
    os.makedirs(CACHES[0], exist_ok=True)
    missing = set()
    for directory in CACHES:
        path = os.path.join(directory, "missing.txt")
        if os.path.exists(path):
            missing |= set(open(path, encoding="utf-8").read().split("\n")) - {""}
    mine = os.path.join(CACHES[0], "missing.txt")
    out, todo = {}, []
    for name in names:
        path = cached_path(name)
        if path:
            out[name] = open(path, encoding="utf-8").read()
        elif name in missing:
            out[name] = None
        else:
            todo.append(name)
    print("cached:", len(out), " to fetch:", len(todo))
    if offline:
        for name in todo:
            out[name] = None
        return out
    fresh = set()
    for start in range(0, len(todo), 50):
        batch = todo[start:start + 50]
        data = api({"action": "query", "prop": "revisions", "rvprop": "content", "rvslots": "main",
                    "titles": "|".join("Transcript:" + n for n in batch), "format": "json",
                    "formatversion": 2, "redirects": 1})
        query = data.get("query", {})
        alias = {}
        for row in query.get("normalized", []) + query.get("redirects", []):
            alias[row["to"]] = alias.get(row["from"], row["from"])
        pages = {}
        for page in query.get("pages", []):
            title = page.get("title", "")
            requested = alias.get(title, title)
            if "revisions" in page:
                pages[requested] = page["revisions"][0]["slots"]["main"]["content"]
        for name in batch:
            text = pages.get("Transcript:" + name)
            if text is None:
                out[name] = None
                fresh.add(name)
            else:
                out[name] = text
                with open(os.path.join(CACHES[0], cache_name_for(name)), "w", encoding="utf-8", newline="\n") as f:
                    f.write(text)
        print("  fetched batch %d/%d" % (start // 50 + 1, (len(todo) + 49) // 50))
        time.sleep(0.3)
    if fresh:
        have = set(open(mine, encoding="utf-8").read().split("\n")) - {""} if os.path.exists(mine) else set()
        with open(mine, "w", encoding="utf-8", newline="\n") as f:
            f.write("\n".join(sorted(have | fresh)) + "\n")
    return out


# ----------------------------------------------------------------------------- wikitext parsing

TEMPLATE = re.compile(r"\{\{\s*([A-Za-z][A-Za-z ]*?)\s*(\|.*)?\}\}\s*$", re.S)
LATIN = {"\u2018": "'", "\u2019": "'", "\u201c": '"', "\u201d": '"', "\u2013": "-", "\u2014": "-",
         "\u2026": "...", "\u00a0": " ", "\u2010": "-", "\u2011": "-", "\u2032": "'", "\u00ad": ""}


def positional(args):
    """Positional template arguments (named ones dropped), split on top-level pipes."""
    if not args:
        return []
    out, depth, cur = [], 0, ""
    for ch in args[1:]:
        if ch == "|" and depth == 0:
            out.append(cur)
            cur = ""
            continue
        if ch in "[{":
            depth += 1
        elif ch in "]}":
            depth -= 1
        cur += ch
    out.append(cur)
    return [a for a in out if not re.match(r"^\s*[A-Za-z_][A-Za-z0-9_ ]*\s*=", a)]


def named(args):
    """Names of the named template arguments (|cond=..., |opens=...)."""
    return set(re.findall(r"\|\s*([A-Za-z]+)\s*=", args or ""))


def named_value(args, key):
    m = re.search(r"\|\s*" + key + r"\s*=([^|}]*)", args or "")
    return m.group(1).strip() if m else ""


def clean(text):
    text = re.sub(r"<!--.*?-->", "", text, flags=re.S)
    # {{Color|#1b1983|text|#cebb9b}} / {{Colour|#00FFFF|text}}: the colour comes first, the text second.
    text = re.sub(r"\{\{\s*Colou?r\s*\|\s*#?[0-9A-Fa-f]{3,6}\s*\|([^{}|]*)(?:\|[^{}]*)?\}\}", r"\1", text, flags=re.I)
    text = re.sub(r"\{\{\s*(?:RSChat|Sic|Color|Colour|RSFont)\s*\|([^{}|]*)(?:\|[^{}]*)?\}\}", r"\1", text, flags=re.I)
    text = re.sub(r"\{\{\s*(?:Player name|Player|Playername|Name)\s*\}\}", "Player", text, flags=re.I)
    text = re.sub(r"\{\{\s*Anchor\s*\|[^{}]*\}\}", "", text, flags=re.I)
    for _ in range(4):
        text = re.sub(r"\{\{[^{}]*\}\}", "", text)
    text = re.sub(r"\[\[[^\]|]*\|([^\]]*)\]\]", r"\1", text)
    text = re.sub(r"\[\[([^\]]*)\]\]", r"\1", text)
    text = re.sub(r"<br\s*/?>", " ", text, flags=re.I)
    text = re.sub(r"<[^>]+>", "", text)
    text = text.replace("'''", "").replace("''", "")
    text = html.unescape(text)
    for bad, good in LATIN.items():
        text = text.replace(bad, good)
    text = re.sub(r"\s+", " ", text).strip()
    if "{{" in text or "}}" in text or "[[" in text or "]]" in text:
        return None
    if any(ord(ch) > 255 or ord(ch) < 32 for ch in text):
        return None
    return text or None


# The wiki's own wording for a line the game draws at random. The engine draws it too (an `any`
# guard group), so this is not an approximation: nothing is picked here, only carried.
RANDOM = re.compile(r"(?:one of (?:the )?(?:following|these|the below)|chosen randomly|randomly chosen"
                    r"|at random|random(?:ly)? (?:from|selected|chosen)|says one of"
                    # round 6: "the player and the Man will have a random dialog play from a list of
                    # possible selections" (Transcript:Man, Random Interactions (Lumbridge))
                    r"|random dialog(?:ue)?s? (?:play|plays|is|are)|from a list of possible)", re.I)
# Round 6: {{Trandom}} is the wiki's template for the same announcement. Transcript:Man's "Random
# Interactions (Non-Lumbridge)" and Transcript:Woman's "Generic" pools are written with it, and
# round 3 read neither.
TRANDOM = re.compile(r"^\{\{\s*trandom\s*(?:\|[^{}]*)?\}\}$", re.I)
# A bold speaker line written WITHOUT a bullet ("'''Player:''' Salutations!"), which the wiki uses for
# the player's own random greeting ahead of a random list. It is not carried (only bullets are), and
# it must not end an announced random run the way other prose does.
BARE_SPEAKER = re.compile(r"^'''[^']{1,40}'''")


# A bullet whose body is editorial rather than speech is either a CONDITION written as prose
# ("''Without a monkeyspeak amulet''", "* If the player has a cat:") or a plain LABEL over the lines
# beneath it ("*''Dialogue 1''", "* Greeting #1:"). The two must not be confused: a label's children
# are the NPC's own speech and belong in the conversation, while a condition's children only play
# when that condition holds, so carrying them unguarded would play a branch at the wrong player.
# The test is the leading word only, and anything that reads like a condition is treated as one -
# which means it compiles or the whole group is dropped, exactly as a {{Tcond}} would be.
CONDITIONAL_PROSE = re.compile(
    r"^(?:if|when|whenever|while|unless|without|with|after|before|during|once|only|upon|having"
    r"|otherwise|else|in all other cases|should|for players|for a player|at least|below|above"
    r"|provided|assuming|depending|between)\b", re.I)
# Round 6: "''After greeting:''" (Transcript:Woman, Lumbridge) labels the NPC's reply to the greeting
# drawn above it - sequence, not a game state - so it is a label, not a condition. "Between the
# Battle of Lumbridge and Lumbridge Rebuildathon:" (Transcript:Hans) IS a condition.
NOT_CONDITIONAL = re.compile(r"^after (?:the )?(?:greeting|greetings|that|this)\b", re.I)


def looks_conditional(text):
    # Round 6: "''(If the player has a beer in backpack:)" (an italic run the wiki never closed) is
    # read as plain prose starting with "(", and must still be recognised as a condition.
    body = (text or "").strip().lstrip("(").strip()
    return bool(body) and bool(CONDITIONAL_PROSE.match(body)) and not NOT_CONDITIONAL.match(body)


def classify(rest):
    """One bullet body -> (kind, payload). kind in line, msg, select, opt, cond, rand, note, act, end, skip.

    `cond` carries the condition prose; `opt` carries (label, condition prose or None); `rand` marks
    a wiki "one of the following is chosen randomly" list, whose children are the alternatives;
    `note` is an editorial LABEL whose children are ordinary content (see CONDITIONAL_PROSE)."""
    body = re.sub(r"^(?:\{\{\s*Anchor\s*\|[^{}]*\}\}\s*)+", "", rest.strip(), flags=re.I)
    # A wholly italic bullet is editorial prose, not speech; when it announces a random list its
    # children are the alternatives. A BOLD run ("'''What would you like to say?'''") also begins
    # and ends with two apostrophes, so it must be excluded here or it would be read as italic.
    italic = None if body.strip().startswith("'''") else re.match(r"^''\s*\(?(.+?)\)?\s*''$", body.strip(), re.S)
    if italic and RANDOM.search(italic.group(1)):
        return "rand", None
    if italic:
        inner = clean(italic.group(1)) or ""
        return ("cond", inner) if looks_conditional(inner) else ("note", inner)
    m = re.match(r"^'''(.+?)'''\s*:?\s*(.*)$", body, re.S)
    if m and not body.startswith("'''Select"):
        # The colon is stripped AFTER clean(), not only before it: the wiki writes
        # "'''Player:{{anchor|wdym}}'''", so the bold run does not end with the colon and only
        # clean() removes the anchor. Leaving it turned "Player" into the speaker "Player:",
        # which is neither the player's own page nor any NPC's head, so the line rendered as a
        # plain "Player:: ..." message box.
        speaker = (clean(m.group(1).rstrip(":")) or "").rstrip(": ").strip()
        text = clean(m.group(2))
        if speaker and text:
            return "line", (speaker, text)
        return "skip", None
    t = TEMPLATE.match(body)
    if not t:
        # Plain prose: a label such as "Greeting #1:" over the lines beneath it, or a condition
        # written without {{Tcond}}. Its own text is not carried either way (round 1 and round 2
        # dropped it); only its CHILDREN are, and only when it is not a condition.
        plain = clean(body) or ""
        return ("cond", plain) if looks_conditional(plain) else ("note", plain)
    name, args = t.group(1).strip().lower(), t.group(2) or ""
    pos = positional(args)
    if name == "trandom":
        return "rand", None
    if name == "tselect":
        return "select", (clean(pos[0]) if pos else None) or "Select an option."
    if name == "topt":
        label = clean(pos[0]) if pos else None
        if not label:
            return "skip", None
        condition = clean(named_value(args, "cond")) if "cond" in named(args) else None
        if "cond" in named(args) and not condition:
            return "cond", ""      # an unreadable condition: treat as uncompilable
        return "opt", (label, condition)
    if name == "tcond":
        return "cond", (clean(pos[0]) if pos else "") or ""
    if name in ("tact", "qact"):
        if named(args):
            return "act", None  # opens=, removes=, receives=, teleports= ...: not text
        first = (pos[0].strip().lower() if pos else "")
        if first == "end":
            return "end", None
        if first == "continue" or first == "":
            return "skip", None
        # A SINGLE positional argument wrapped in parentheses is the wiki's other way of writing
        # editorial prose - "{{Tact|(A random one of the following is said:)}}",
        # "{{Tact|(Variant 1:)}}", "{{Tact|(With space in backpack:)}}" - and is read exactly like a
        # wholly italic bullet: a random announcement, a condition, or a label over its children.
        bracketed = re.match(r"^\(\s*(.+?)\s*\)$", pos[0].strip(), re.S) if len(pos) == 1 else None
        if bracketed:
            inner = clean(bracketed.group(1)) or ""
            if RANDOM.search(inner):
                return "rand", None
            return ("cond", inner) if looks_conditional(inner) else ("note", inner)
        return "act", None
    if name in ("tbox", "rsfont"):
        text = clean(pos[-1]) if pos else None
        return ("msg", text) if text else ("skip", None)
    return "skip", None


def sections(wikitext):
    """[(heading path, [bullet lines])] in page order; content before any heading has path [].

    A random list is very often announced by a line that is NOT a bullet:

        ==Without a Ring of Charos==
        ''One of the following dialogues plays at random:''
        *''Dialogue 1''
        ** '''Zoja:''' Out of my way, punk.

    Round 2 kept only the lines starting with `*`, so the announcement was lost, the `*''Dialogue
    1''` bullets classified as editorial prose and the whole page harvested as no-lines - which is
    why the twenty-one Canifis townsfolk were counted mute although their Transcript: pages exist.
    The announcement is turned into a bullet of its own and the contiguous run of bullets that
    follows it is indented one level, so it becomes exactly the nested random list the wiki means."""
    out, path, lines = [], [], []
    indent = 0
    for raw in wikitext.split("\n"):
        h = re.match(r"^(={2,6})\s*(.*?)\s*=+\s*$", raw)
        if h:
            if lines:
                out.append((list(path), lines))
            level = len(h.group(1)) - 2
            path = path[:level] + [clean(h.group(2)) or ""]
            lines = []
            indent = 0
            continue
        stripped = raw.strip()
        if stripped.startswith("*"):
            lines.append("*" * indent + stripped)
            continue
        if not stripped:
            continue                      # a blank line does not end the announced run
        italic = re.match(r"^''\s*\(?(.+?)\)?\s*''$", stripped, re.S)
        if (italic and RANDOM.search(italic.group(1))) or TRANDOM.match(stripped):
            lines.append("*" * indent + "*" + stripped)
            indent += 1
            continue
        # Round 6: the same announcement in PLAIN prose ("NPC may say any one of the following at
        # random:" on Transcript:Goblin (Land of the Goblins), the round-3 deferred item). Only a
        # short line ending in a colon qualifies, so ordinary narration never opens a random list.
        plain = clean(stripped) or ""
        if plain.endswith(":") and len(plain) <= 100 and RANDOM.search(plain) and not stripped.startswith("{{"):
            lines.append("*" * indent + "*''" + plain + "''")
            indent += 1
            continue
        if indent and BARE_SPEAKER.match(stripped):
            continue                      # an unbulleted greeting line does not end the run either
        indent = 0                        # any other prose ends the announced run
    if lines:
        out.append((list(path), lines))
    return [(heading, orphan_announcements(bullets)) for heading, bullets in out]


def is_announcement(body):
    """True for a bullet that announces a random list: {{Trandom}}, an italic "one of the
    following...", or the bracketed {{Tact|(A random one of the following is said:)}} form."""
    b = re.sub(r"^(?:\{\{\s*Anchor\s*\|[^{}]*\}\}\s*)+", "", body.strip(), flags=re.I)
    if TRANDOM.match(b):
        return True
    italic = None if b.startswith("'''") else re.match(r"^''\s*\(?(.+?)\)?\s*''$", b, re.S)
    if italic and RANDOM.search(italic.group(1)):
        return True
    t = TEMPLATE.match(b)
    if t and t.group(1).strip().lower() in ("tact", "qact"):
        pos = positional(t.group(2) or "")
        if len(pos) == 1:
            bracketed = re.match(r"^\(\s*(.+?)\s*\)$", pos[0].strip(), re.S)
            if bracketed and RANDOM.search(bracketed.group(1)):
                return True
    return False


def orphan_announcements(bullets):
    """Round 6. A random-list announcement written as a BULLET with no children of its own -

        * '''Player:''' Hello, how's it going?
        * {{trandom}}
        * ''Dialogue 1:''
        ** '''Woman:''' I'm fine. How are you?

    - announces the SIBLINGS that follow it. Each such run (every later bullet at the announcement's
    depth or deeper, until a shallower one) is indented one level under it, so it becomes the nested
    random list the wiki means, exactly as sections() already does for an unbulleted announcement.
    A second orphan announcement at the same depth ends the first one's run."""
    out, active = [], []
    for index, raw in enumerate(bullets):
        depth = len(raw) - len(raw.lstrip("*"))
        while active and depth < active[-1]:
            active.pop()
        body = raw.lstrip("*")
        nxt = bullets[index + 1] if index + 1 < len(bullets) else None
        orphan = is_announcement(body) and (nxt is None or len(nxt) - len(nxt.lstrip("*")) <= depth)
        if orphan:
            while active and active[-1] >= depth:
                active.pop()
        shift = sum(1 for level in active if level <= depth)
        out.append("*" * (depth + shift) + body)
        if orphan:
            active.append(depth)
    return out


def tree(bullets):
    """Nested items: {depth, kind, payload, children}."""
    root = {"children": []}
    stack = [(0, root)]
    for raw in bullets:
        depth = len(raw) - len(raw.lstrip("*"))
        body = raw.lstrip("*")
        kind, payload = classify(body)
        # The RAW body is kept as well as the classified payload: a money condition names no
        # number, and the number is on the page, in wikitext this parser otherwise throws away
        # ({{Tact|removes=25 coins}}).
        item = {"kind": kind, "payload": payload, "raw": body, "children": []}
        while stack and stack[-1][0] >= depth:
            stack.pop()
        if not stack:
            stack = [(0, root)]
        stack[-1][1]["children"].append(item)
        stack.append((depth, item))
    return flatten_notes(link_below(menus(actions(root["children"]))), False)


# ----------------------------------------------------------------------------- round 6: menus

# What the conversation being harvested may DO: the wiki store names of the native shops routed for
# its NPC name (resources/native950/shops-950.json + data/items/shops.json), and the name -> item id
# table for purchases. main() sets these per conversation, the way it sets cond.key.
CONTEXT = {"stores": set(), "receivable": {}}
STATS = collections.Counter()

SELECT_LINE = re.compile(r"^(?:please\s+)?(?:select|choose|pick)\s+an?\s+option\s*[.:]?$", re.I)
# "Dialogue 1:", "Variant 2", "Greeting #3:" - labels of alternatives, never option labels.
ALTERNATIVE_LABEL = re.compile(r"^(?:dialogue|variant|option|greeting|conversation|version|chat)\s*#?\s*\d+\s*:?$", re.I)


def as_option(item):
    """A plain label bullet (or a {{Topt}}) as an option item, or None when it cannot be one."""
    if item["kind"] == "opt":
        return item
    if item["kind"] != "note":
        return None
    label = item["payload"] or ""
    if not label or ALTERNATIVE_LABEL.match(label) or looks_conditional(label):
        return None
    return {"kind": "opt", "payload": (label, None), "raw": item.get("raw") or "", "children": item["children"]}


def synthetic_select(title, options):
    return {"kind": "select", "payload": title, "raw": "", "children": options}


# Round 7 (dialogfix): "{{Tact|below}}" as an option's whole content means "carry on as the option of
# the same label below". Transcript:Hans writes the castle answer's own sub-menu that way ("Have you been
# here as long as me?" -> {{tact|below}}, the fifth option of the enclosing "Select an option" page).
BELOW_ONLY = re.compile(r"^\s*\{\{\s*[tq]act\s*\|\s*below\s*\}\}\s*$", re.I)


def _below_only(option):
    content = [c for c in option["children"] if c["kind"] != "skip"]
    return len(content) == 1 and content[0]["kind"] == "act" and BELOW_ONLY.match(content[0].get("raw") or "") is not None


def _label(option):
    return re.sub(r"\s+", " ", (option["payload"][0] or "")).strip().lower()


def link_below(items, enclosing=None):
    """An option whose only content is a bare {{Tact|below}} takes a copy of the content of the option
    with the SAME label on an enclosing option page (nearest page first); anything else is left alone,
    so an unmatched "below" stays an action this engine cannot perform (the option is dropped, as
    before). A copied branch is not linked again, so two such options can never copy each other."""
    import copy
    enclosing = enclosing or []
    for item in items:
        if item["kind"] == "select":
            pages = [item["children"]] + enclosing
            for option in item["children"]:
                if option["kind"] == "opt" and _below_only(option):
                    target = None
                    for page in pages:
                        for other in page:
                            if (other is not option and other["kind"] == "opt" and _label(other) == _label(option)
                                    and not _below_only(other)):
                                target = other
                                break
                        if target is not None:
                            break
                    if target is not None:
                        option["children"] = copy.deepcopy(target["children"])
                        STATS["option_below_linked"] += 1
                        continue
                link_below(option["children"], pages)
        else:
            link_below(item["children"], enclosing)
    return items


def menus(items):
    """Round 6: the three ways the wiki writes an option page WITHOUT {{Tselect}}, read as one.

    (a) A plain "* Select an option" / "* Choose an option:" bullet over plain label bullets (or
        {{Topt}}s). 558 such bullets on 226 of the cached pages; Hans's "Talk about something else"
        branch is one. Round 3 dropped these subtrees (its verification fix) because it could not
        tell a menu from a labelled run; the explicit prompt line settles it.
    (b) Two or more consecutive sibling '''Player:''' lines that each carry the NPC's reply as their
        own children (Transcript:Grand Exchange clerk, Hairdresser, Gnome child's riddle answers).
        Round 3 read them as a straight run of player lines and dropped every reply.
    (c) A speech line whose own children are {{Topt}}s, or two or more plain label bullets (the
        Man's "How can I help you?", Xenia's "I'm glad you've come by."). A line's children were
        never read at all, so nothing that played before is replaced.
    A child that is a condition, an alternative label ("Dialogue 2:") or anything but a label is
    not an option and is left out; each option's branch is converted exactly like a {{Topt}}'s."""
    out = []
    for item in items:
        if item["kind"] == "note" and SELECT_LINE.match(item["payload"] or "") and item["children"]:
            options = [o for o in (as_option(c) for c in item["children"]) if o is not None]
            if options:
                STATS["menu_select_line"] += 1
                out.append(synthetic_select(item["payload"], options))
                continue
        if item["kind"] == "line" and item["children"] and not any(c["kind"] == "select" for c in item["children"]):
            topts = [c for c in item["children"] if c["kind"] == "opt"]
            labels = [o for o in (as_option(c) for c in item["children"] if c["kind"] == "note") if o is not None]
            # ... or the player's own answers as bold lines, each over the NPC's reply (the
            # Hairdresser's "Yes, please." / "No, thank you." under her question).
            said = [c for c in item["children"] if c["kind"] == "line" and c["payload"][0].lower() == "player" and c["children"]]
            answers = []
            if len(said) >= 2 and all(c["kind"] in ("skip",) or c in said for c in item["children"]):
                for line in said:
                    spoken = {"kind": "line", "payload": line["payload"], "raw": line.get("raw") or "", "children": []}
                    answers.append({"kind": "opt", "payload": (line["payload"][1], None), "raw": line.get("raw") or "",
                                    "children": [spoken] + line["children"]})
            if topts or len(labels) >= 2 or answers:
                STATS["menu_under_line"] += 1
                out.append(dict(item, children=[]))
                out.append(synthetic_select("Select an option.", topts or (labels if len(labels) >= 2 else answers)))
                continue
        out.append(item)
    grouped, index = [], 0
    while index < len(out):
        run = []
        while index + len(run) < len(out):
            item = out[index + len(run)]
            if item["kind"] == "line" and item["payload"][0].lower() == "player" and item["children"]:
                run.append(item)
            else:
                break
        if len(run) >= 2:
            STATS["menu_player_lines"] += 1
            options = []
            for line in run:
                spoken = {"kind": "line", "payload": line["payload"], "raw": line.get("raw") or "", "children": []}
                options.append({"kind": "opt", "payload": (line["payload"][1], None), "raw": line.get("raw") or "",
                                "children": [spoken] + line["children"]})
            grouped.append(synthetic_select("Select an option.", options))
            index += len(run)
            continue
        grouped.append(out[index])
        index += 1
    for item in grouped:
        item["children"] = menus(item["children"])
    return grouped


# ----------------------------------------------------------------------------- round 6: actions

ACT_TEMPLATE = re.compile(r"\{\{\s*[TQ]act\s*\|([^{}]*(?:\{\{[^{}]*\}\}[^{}]*)*)\}\}", re.I)
COIN_REMOVE = re.compile(r"^\s*(?:\[\[)?\s*([\d][\d,]{0,12})\s*(?:x\s*)?(?:\[\[)?\s*(?:coins?|gp|gold coins?)\s*(?:\]\])?\s*$", re.I)
OPENS_PROSE = re.compile(r"^\(?\s*(?:the\s+)?(.{0,60}?)\s*(?:interface\s+)?(?:opens|is opened|will open)\s*\.?\s*\)?$", re.I)


def store_opened(target):
    """True when `target` (an opens= argument or the subject of "... interface opens") names this
    conversation's own routed store: its exact wiki store name, a suffix every one of its stores
    shares ("General Store" for the Shopkeeper's Lumbridge/Varrock/... General Stores), or a bare
    "shop"/"store"."""
    stores = CONTEXT["stores"]
    if not stores:
        return False
    text = re.sub(r"\[\[([^\]|#]*)(?:#[^\]|]*)?(?:\|([^\]]*))?\]\]", lambda m: m.group(2) or m.group(1), target or "")
    text = re.sub(r"\s+", " ", text).strip(" .()'").lower()
    text = re.sub(r"\s+(?:interface|screen|window)$", "", text)
    if not text:
        return False
    if text in ("shop", "store", "the shop", "the store", "shop interface", "store interface"):
        return True
    if text in stores:
        return True
    # "General Store interface opens" on Transcript:Shopkeeper, which every NPC the cache calls
    # "Shopkeeper" shares: the action opens the CLICKED NPC's own routed store (Lumbridge General
    # Store, Varrock General Store, ...), so a suffix one of this name's stores carries is enough.
    return len(text) >= 5 and any(store.endswith(text) for store in stores)


def receivable(name):
    """An item name as ONE un-noted 950 item id, or None (see receivable_items())."""
    return CONTEXT["receivable"].get(normal_item(name))


def action_of(item):
    """('shop',), ('pay', removes, receives) for a coin/item action, or None."""
    raw = item.get("raw") or ""
    if item["kind"] == "note" and item["payload"] and not item["children"]:
        m = OPENS_PROSE.match(item["payload"])
        if m and re.search(r"\b(?:shop|store|stall|emporium|wares|bazaar|supplies)\b", m.group(1) or "", re.I) \
                and store_opened(m.group(1)):
            return ("shop",)
        return None
    if item["kind"] != "act":
        return None
    removes, receives, opens, other = [], [], [], 0
    for args in ACT_TEMPLATE.findall(raw):
        key, _, value = args.partition("=")
        key = key.strip().lower()
        if key == "removes":
            removes.append(value.strip())
        elif key == "receives":
            receives.append(value.strip())
        elif key == "opens":
            opens.append(value.strip())
        else:
            other += 1
    if other:
        return None
    if opens and not removes and not receives:
        return ("shop",) if len(opens) == 1 and store_opened(opens[0]) else None
    return ("pay", removes, receives) if (removes or receives) and not opens else None


def purchase(removes, receives):
    """One coin price and one received item (quantity 1..28) -> ('buy', price, id, qty), or None."""
    if len(removes) != 1 or len(receives) != 1:
        return None
    m = COIN_REMOVE.match(removes[0])
    if not m:
        return None
    price = int(m.group(1).replace(",", ""))
    if price < 1 or price > MAX_PRICE:
        return None
    r = re.match(r"^\s*(?:(\d{1,2}|an?|one)\s+)?\[\[([^\]|#]+)(?:#[^\]|]*)?(?:\|[^\]]*)?\]\]\s*$", receives[0], re.I)
    if not r:
        return None
    quantity = 1 if not r.group(1) or r.group(1).lower() in ("a", "an", "one") else int(r.group(1))
    item = receivable(r.group(2))
    if item is None or quantity < 1 or quantity > 28:
        return None
    return ("buy", price, item, quantity)


def actions(items):
    """Round 6: {{Tact}} bullets this engine can PERFORM become one "action" item.

    A shop that opens ({{Tact|opens=<this NPC's own store>}} or "''(General Store interface
    opens.)''") becomes "shop"; a fixed coin price for one item ({{Tact|removes=1 coin}}
    {{Tact|receives=[[kebab]]}}, on one bullet or two adjacent ones) becomes
    "buy:<price>:<item>x<quantity>". Everything else stays an unsupported action, as before."""
    out, index = [], 0
    while index < len(items):
        item = items[index]
        found = action_of(item)
        if found and found[0] == "pay":
            removes, receives, used = list(found[1]), list(found[2]), 1
            nxt = items[index + 1] if index + 1 < len(items) else None
            more = action_of(nxt) if nxt is not None else None
            if more and more[0] == "pay" and not (removes and more[1]) and not (receives and more[2]):
                removes += more[1]
                receives += more[2]
                used = 2
            bought = purchase(removes, receives)
            if bought:
                STATS["action_buy"] += 1
                out.append({"kind": "action", "payload": "buy:%d:%dx%d" % bought[1:], "raw": item.get("raw") or "",
                            "children": [], "item": bought[2]})
                index += used
                continue
        if found and found[0] == "shop":
            STATS["action_shop"] += 1
            out.append({"kind": "action", "payload": "shop", "raw": item.get("raw") or "", "children": []})
            index += 1
            continue
        item["children"] = actions(item["children"])
        out.append(item)
        index += 1
    return out


def carries_speech(item):
    """True when this bullet's subtree holds any spoken line or message box."""
    for child in item["children"]:
        if child["kind"] in ("line", "msg") or carries_speech(child):
            return True
    return False


def flatten_notes(items, inside_random):
    """An editorial LABEL bullet is replaced by its own children, which are ordinary content.

    Round 2 dropped the subtree of every such bullet, so "*''Dialogue 1''" and "* Greeting #1:"
    swallowed the speech beneath them. A label directly inside a random list is KEPT, because there
    it is one alternative of the draw and its children are that alternative's lines.

    TWO OR MORE sibling labels that each carry speech are NOT flattened. That shape is the wiki's
    {{Tselect}}-less option menu ("* Select an option" over "** Yes, I'll sell you all my
    cabbages." and "** No, I will keep my cabbages.") or an unannounced set of alternatives, and
    nothing on the page says which one plays. Lifting them all would make the player say every
    branch of the menu in turn - Lunderwin accepted AND refused the same offer - so the run is
    dropped instead, exactly as rounds 1 and 2 dropped it. Reading such a menu as a real option
    page is the deferred item in this stream's report, not something to approximate here."""
    out = []
    menu = not inside_random and sum(
        1 for item in items if item["kind"] == "note" and carries_speech(item)) >= 2
    for item in items:
        if item["kind"] == "note" and not inside_random:
            if menu and carries_speech(item):
                item["kind"] = "skip"
                item["children"] = []
                out.append(item)
                continue
            if not item["children"]:
                # Round 6: an editorial note with nothing under it ("''(The Blood Pact quest
                # dialogue)''", "''(Appearance customization interface opens)''") stands for content
                # this table does not carry. It stays as a skip, so a branch made only of it is
                # recognised as hollow (convert) instead of reading as an immediate ending.
                item["kind"] = "skip"
                out.append(item)
                continue
            out.extend(flatten_notes(item["children"], False))
            continue
        item["children"] = flatten_notes(item["children"], item["kind"] == "rand")
        out.append(item)
    return out


def split_text(text, limit=None):
    """One wiki bullet -> one or more pages of at most `limit` characters (MAX_PAGE by default).

    Pages break at sentence boundaries; a single sentence longer than the limit breaks at the
    last space before it, so no text is ever dropped."""
    limit = limit or MAX_PAGE
    if len(text) <= limit:
        return [text]
    units = []
    for sentence in re.split(r"(?<=[.!?])\s+", text):
        while len(sentence) > limit:
            cut = sentence.rfind(" ", 0, limit + 1)
            if cut <= 0:
                cut = limit
            units.append(sentence[:cut].rstrip())
            sentence = sentence[cut:].lstrip()
        if sentence:
            units.append(sentence)
    parts, cur = [], ""
    for unit in units:
        if cur and len(cur) + 1 + len(unit) > limit:
            parts.append(cur)
            cur = unit
        else:
            cur = (cur + " " + unit).strip()
    if cur:
        parts.append(cur)
    return parts


# ----------------------------------------------------------------------------- conversion

def new_node():
    return {"lines": [], "prompts": [], "options": [], "groups": 0}


# A variant's rows carry this until emit_group knows the variant's final number; it is shaped like
# a real guard so width() can measure a page before the numbers are assigned.
PLACEHOLDER = "@.@:variant"


def subtree_raw(item, out=None):
    """This bullet's own wikitext and every descendant's, in document order."""
    out = [] if out is None else out
    out.append(item.get("raw") or "")
    for child in item["children"]:
        subtree_raw(child, out)
    return out


def convert(items, depth, stats, cond, node=None, trail=None):
    """items -> node {lines, prompts, options} or None when only unsupported content is present.

    A node's rows are (speaker, text, guard) / (label, subnode, guard) / (title, guard) with guard
    either None or "<group>.<variant>:<condition>". Round 6 adds action rows, (ACTION, spec, guard):
    "shop" opens the NPC's own native store and ends the conversation, "buy:<price>:<item>x<n>" is an
    atomic coin purchase.

    `trail` is the enclosing wikitext context, NEAREST FIRST: the bullets this conversion has
    already walked past, then its parents'. Only the money conditions use it, to read the price the
    page states somewhere other than in the condition itself."""
    node = node or new_node()
    trail = trail or []
    local = []
    unsupported = False
    # Round 6: once an action this engine cannot perform has been dropped, the message boxes after it
    # narrate an outcome that never happens ("You're handed another Falador shield 1.", "The Burgher
    # hands you his crown."), so they are dropped with it; spoken lines are kept, as before.
    acted_away = False
    ended = False
    index = 0
    while index < len(items):
        item = items[index]
        kind, payload = item["kind"], item["payload"]
        if kind == "cond":
            # One run of consecutive {{Tcond}} siblings is one group of variants.
            run = []
            while index < len(items) and items[index]["kind"] == "cond":
                run.append(items[index])
                index += 1
            if not emit_group(node, run, depth, stats, cond, local + trail):
                unsupported = True
            continue
        index += 1
        local.insert(0, item.get("raw") or "")
        if kind == "rand":
            if not emit_random(node, item, stats, depth, cond, local + trail):
                unsupported = True
        elif kind == "line":
            for piece in split_text(payload[1]):
                node["lines"].append((payload[0], piece, None))
        elif kind == "msg":
            if acted_away:
                stats["msg_after_dropped_act"] += 1
                continue
            for piece in split_text(payload):
                node["lines"].append(("~", piece, None))
        elif kind == "action" and payload.startswith("buy:"):
            # A purchase outside a money condition: the wiki is describing a replacement or a reward
            # (the Chemist's spare Falador shields, the Burgher's lost Helm of Neitiznot) whose
            # entitlement this engine cannot check, so it stays an unsupported action.
            stats["buy_unguarded_dropped"] += 1
            unsupported = True
            acted_away = True
        elif kind == "action":
            node["lines"].append((ACTION, payload, None))
            if payload == "shop":
                break                     # the store screen replaces the conversation
        elif kind == "select":
            if not emit_select(node, item, payload, depth, stats, cond, None, local + trail):
                unsupported = True
            break
        elif kind == "act":
            stats["act_dropped"] += 1
            unsupported = True
            acted_away = True
        elif kind == "end":
            ended = True
            break
    if trim_lines(node):
        stats["lines_cut"] += 1
    if not node["lines"] and not node["options"]:
        # Round 6: a branch the wiki wrote content for, all of which was dropped (menus lifted out,
        # a {{Tact|continue}} alone), is a DEAD option, not an ending: say so with None so the
        # option is left out. A branch with no content, or an explicit {{Tact|end}}, still ends.
        if unsupported or (items and not ended):
            if not unsupported:
                stats["branch_hollow"] += 1
            return None
        return node
    return node


# The speaker column of an action row (see convert()).
ACTION = "!"
# Verify-fix: wording that marks a purchase as a spare / replacement of something the player earned.
ENTITLED_PURCHASE = re.compile(r"\bspare\b|\bpurchase another\b|\breplacement\b", re.I)
# ... read only in the option labels and option-page titles that lead to the purchase, never in
# speech (Smith's "Then he lost his replacement right hook" is a story, not an entitlement).
OPTION_OR_TITLE = re.compile(r"\{\{\s*t(?:opt|select)\s*\|", re.I)


def variant_body(children, groups, depth, stats, cond, trail, random=False, condition=None):
    """One alternative's content -> an inner node whose rows carry PLACEHOLDER, or None.

    Plain speech, message boxes, performable actions and an option page are carried; "end" stops
    the alternative; editorial skips are ignored. A condition, a nested random list or an action
    this engine cannot perform makes the alternative unusable (None), exactly as before. Inside a
    RANDOM alternative an option carrying its OWN cond= cannot also carry the draw's guard (a row
    holds one guard), so it too makes that alternative unusable."""
    inner = new_node()
    inner["groups"] = groups
    for child in children:
        kind, payload = child["kind"], child["payload"]
        if kind == "line":
            for piece in split_text(payload[1]):
                inner["lines"].append((payload[0], piece, PLACEHOLDER))
        elif kind == "msg":
            for piece in split_text(payload):
                inner["lines"].append(("~", piece, PLACEHOLDER))
        elif kind == "action":
            # A purchase is only performed where the wiki itself puts it behind "enough money" for
            # exactly that price (Karim: "If the player has at least one coin" -> money=1).
            if payload.startswith("buy:") and ("money=%s" % payload.split(":")[1]) not in (condition or "").split("&"):
                stats["buy_unguarded_dropped"] += 1
                return None
            # Verify-fix: a priced SPARE of an earned reward ("Could I buy a spare of the reward?" /
            # "Purchase another for 5,000 coins?" on Transcript:Kili and Transcript:Crunchy - the
            # Underworld Grimoires are the Underworld achievement-set rewards) presumes the
            # entitlement this engine cannot check, exactly like the unpriced replacements above.
            if payload.startswith("buy:") and any(ENTITLED_PURCHASE.search(raw or "") and OPTION_OR_TITLE.search(raw or "")
                                                  for raw in (trail or [])):
                stats["buy_entitlement_dropped"] += 1
                return None
            inner["lines"].append((ACTION, payload, PLACEHOLDER))
            if payload == "shop":
                break
        elif kind == "select":
            if not emit_select(inner, child, payload, depth, stats, cond, PLACEHOLDER, trail):
                return None
            if random and any(guard != PLACEHOLDER for _, _, guard in inner["options"]):
                return None
            break
        elif kind == "end":
            break
        elif kind == "skip":
            continue
        else:
            return None
    if not inner["lines"] and not inner["options"]:
        return None
    return inner


def emit_random(node, item, stats, depth=0, cond=None, trail=None):
    """A wiki "one of the following is chosen randomly" bullet -> one `any` guard group.

    Each child line becomes one variant; Native950Transcripts draws one variant per conversation,
    which is what the game does. Round 6: an alternative may also run to several lines under a label
    ("Dialogue 2:"), end with {{Tact|end}}, perform an action or open an option page; an alternative
    that holds anything this engine cannot carry (the Man who "attacks the player", a flier handed
    over by an unresolvable name) is left out on its own instead of dropping the whole list, so the
    player still gets one of the wiki's own alternatives. The list needs two usable alternatives."""
    group = node["groups"]
    if group >= MAX_GROUPS:
        stats["cond_too_many"] += 1
        return False
    trail = trail or []
    variants = []
    for child in item["children"]:
        if child["kind"] in ("line", "msg"):
            body = variant_body([child], group + 1, depth, stats, cond, trail, True)
        elif child["kind"] == "note":
            # "*''Dialogue 1''" / "* Greeting #1:" - a label over ONE alternative, which may run to
            # several lines ("Hmm... you smell strange..." / "Strange how?" / "Like a human!").
            body = variant_body(child["children"], group + 1, depth, stats, cond, subtree_raw(child) + trail, True)
        elif child["kind"] == "skip":
            continue                     # editorial prose between the alternatives
        else:
            body = None
        if body is None:
            stats["random_alternative_dropped"] += 1
            continue
        variants.append(body)
    if len(variants) < 2 or len(variants) > MAX_ANY_VARIANTS:
        stats["random_unsupported"] += 1
        return False
    used = group + 1
    for index, inner in enumerate(variants):
        guard = "%d.%d:any" % (group, index)
        node["lines"] += [(s, t, guard if g == PLACEHOLDER else g) for s, t, g in inner["lines"]]
        node["prompts"] += [(t, guard if g == PLACEHOLDER else g) for t, g in inner["prompts"]]
        node["options"] += [(l, sub, guard if g == PLACEHOLDER else g) for l, sub, g in inner["options"]]
        used = max(used, inner["groups"])
    node["groups"] = used
    stats["random_groups"] += 1
    stats["random_variants"] += len(variants)
    return True


# Round 7 (dialogfix): the Battle of Lumbridge and the Lumbridge Rebuildathon are finished world events
# (RS3 wiki: Battle of Lumbridge, 2013; Lumbridge Rebuildathon, which followed it). Transcript:Hans
# writes his castle answer as four variants of those eras; only the last is the current game. The
# patterns are anchored to the whole condition, so nothing else reads as an era.
PAST_EVENT = re.compile(r"^(?:historical(?: dialogue)?,?\s+(?:only\s+)?(?:during|after) the battle of lumbridge"
                        r"|(?:only\s+)?during the (?:battle of lumbridge|lumbridge rebuildathon)"
                        r"|between the battle of lumbridge and (?:the )?lumbridge rebuildathon"
                        r"|after the battle of lumbridge but before (?:the )?lumbridge rebuildathon)$", re.I)
CURRENT_EVENT = re.compile(r"^after (?:the )?lumbridge rebuildathon$", re.I)


def world_event_state(raw):
    """'past', 'current' or None for one variant's condition prose."""
    text = re.sub(r"\s+", " ", clean(raw or "") or "").strip().rstrip(":").strip()
    if PAST_EVENT.match(text):
        return "past"
    if CURRENT_EVENT.match(text):
        return "current"
    return None


def emit_group(node, run, depth, stats, cond, trail=None):
    """A {{Tcond}} run -> one guard group.

    A variant whose condition this engine cannot evaluate is dropped, not guessed; the variants
    that DO compile keep their own conditions, so each one still only plays when its own condition
    holds. When any variant is dropped the wiki's "Otherwise:" goes with it, because "none of the
    above matched" is no longer a statement this table can make. A group with nothing left emits
    nothing at all, which is exactly what round 1 did with every conditional branch.

    Round 6: a variant whose content ENDS in a nested {{Tcond}} run (Karim's "Yes please." is
    "without space" / "with space" -> "with a coin" / "without coins") becomes one variant per nested
    alternative, guarded by the CONJUNCTION of both conditions ("space=1&money=1"), with the lines
    before the nested run repeated in each. A nested "Otherwise:" cannot be written as a conjunction
    and is left out (so that nested run plays nothing when none of its conditions holds); deeper
    nesting is dropped as before."""
    group = node["groups"]
    if group >= MAX_GROUPS:
        stats["cond_too_many"] += 1
        return False
    groups_used = group + 1
    # The whole run's own wikitext, in document order, is the first place a money condition looks
    # for the price ({{Tact|removes=25 coins}}, "You pay 30 coins and board the ship."); the
    # enclosing context, nearest first, is the second ("The trip will cost you 30 coins.").
    context = []
    for variant in run:
        subtree_raw(variant, context)
    context += (trail or [])
    built, dropped = [], 0
    for variant in run:
        condition = cond.compile(variant["payload"], context=context)
        # Round 7 (dialogfix): a finished world event. A variant written for a moment inside it can
        # never be current and is left out WITHOUT counting as dropped (it cannot be the one an
        # "Otherwise" is measured against); "After the Lumbridge Rebuildathon" is every character's state.
        era = world_event_state(variant["payload"])
        if era == "past":
            stats["cond_variant_past_event"] += 1
            continue
        if era == "current":
            condition = "else"
            stats["cond_variant_current_event"] += 1
        if condition is None:
            dropped += 1
            stats["cond_variant_unsupported"] += 1
            continue
        children = variant["children"]
        nested_at = next((i for i, c in enumerate(children) if c["kind"] == "cond"), None)
        if nested_at is not None:
            if condition == "else":
                dropped += 1
                stats["cond_empty_variant"] += 1
                continue
            prefix, rest = children[:nested_at], children[nested_at:]
            nested = []
            while rest and rest[0]["kind"] == "cond":
                nested.append(rest.pop(0))
            if any(c["kind"] not in ("skip", "end") for c in rest):
                dropped += 1
                stats["cond_empty_variant"] += 1
                continue
            expanded = 0
            for inner_variant in nested:
                inner_condition = cond.compile(inner_variant["payload"], context=context)
                if inner_condition is None or inner_condition == "else" or "&" in condition:
                    stats["cond_variant_unsupported"] += 1
                    continue
                inner = variant_body(prefix + inner_variant["children"], groups_used, depth, stats, cond,
                                     subtree_raw(variant) + context, condition=condition + "&" + inner_condition)
                if inner is None:
                    stats["cond_empty_variant"] += 1
                    continue
                groups_used = max(groups_used, inner["groups"])
                built.append((condition + "&" + inner_condition, inner))
                expanded += 1
            if expanded:
                stats["cond_conjunctions"] += expanded
            else:
                dropped += 1
            continue
        inner = variant_body(children, groups_used, depth, stats, cond, subtree_raw(variant) + context,
                             condition=condition)
        if inner is None:
            dropped += 1
            stats["cond_empty_variant"] += 1
            continue
        groups_used = max(groups_used, inner["groups"])
        built.append((condition, inner))
    if dropped:
        # "Otherwise" means "none of the alternatives above matched", which this table can no
        # longer say once one of those alternatives has been dropped.
        before = len(built)
        built = [(c, n) for c, n in built if c != "else"]
        stats["cond_else_dropped"] += before - len(built)
    if not built:
        stats["cond_unsupported"] += 1
        return False
    conditions = [c for c, _ in built]
    if len([c for c in conditions if c == "else"]) > 1 or ("else" in conditions and conditions[-1] != "else"):
        stats["cond_else_order"] += 1
        return False
    if len(built) > MAX_VARIANTS:
        stats["cond_too_many"] += 1
        return False
    for variant_index, (condition, inner) in enumerate(built):
        guard = "%d.%d:%s" % (group, variant_index, condition)
        node["lines"] += [(s, t, guard if g == PLACEHOLDER else g) for s, t, g in inner["lines"]]
        node["prompts"] += [(t, guard if g == PLACEHOLDER else g) for t, g in inner["prompts"]]
        node["options"] += [(l, sub, guard if g == PLACEHOLDER else g) for l, sub, g in inner["options"]]
    node["groups"] = groups_used
    stats["cond_groups"] += 1
    stats["cond_variants"] += len(built)
    return True


def emit_select(node, item, title, depth, stats, cond, guard, trail=None):
    """A {{Tselect}} -> this node's prompt and options (all carrying `guard`)."""
    if depth >= MAX_DEPTH:
        stats["depth_cut"] += 1
        return False
    trail = trail or []
    options = []
    for opt in item["children"]:
        if opt["kind"] != "opt":
            continue
        label, condition = opt["payload"]
        if len(label) > MAX_LABEL:
            stats["label_dropped"] += 1
            continue
        option_guard = guard
        if condition is not None:
            compiled = cond.compile(condition, context=subtree_raw(opt) + trail)
            if compiled is None or compiled == "else":
                stats["option_cond_dropped"] += 1
                continue
            if node["groups"] >= MAX_GROUPS:
                stats["cond_too_many"] += 1
                continue
            # An option with its own cond= is a one-variant group: shown iff the condition holds.
            option_guard = "%d.0:%s" % (node["groups"], compiled)
            node["groups"] += 1
            stats["option_cond_kept"] += 1
        sub = convert(opt["children"], depth + 1, stats, cond, trail=[opt.get("raw") or ""] + trail)
        if sub is None:
            stats["option_dropped"] += 1
            continue
        options.append((label, sub, option_guard))
    if not options:
        return True     # nothing usable behind the prompt: the node keeps its lines
    # No resolution may show more than the client's five option rows (interface 1188).
    kept = []
    for row in options:
        kept.append(row)
        if width(kept) > MAX_OPTIONS:
            kept.pop()
            stats["option_overflow"] += 1
    if not kept:
        return True
    node["prompts"].append((title, guard))
    node["options"] += kept
    return True


def width(options):
    """The widest option page any resolution of these rows can produce."""
    return guarded_width([guard for _, _, guard in options])


def line_width(lines):
    """The most chatbox pages any resolution of these line rows can produce."""
    return guarded_width([guard for _, _, guard in lines])


def guarded_width(guards):
    plain, groups = 0, collections.defaultdict(collections.Counter)
    for guard in guards:
        if not guard:
            plain += 1
            continue
        head = guard.split(":")[0]
        group, variant = head.split(".")
        groups[group][variant] += 1
    return plain + sum(max(v.values()) for v in groups.values())


def trim_lines(node):
    """Cut trailing line rows until no resolution of this node exceeds the bounds.

    Rows are dropped from the END, so a random list loses whole alternatives from the highest
    variant number down and its variant numbering stays contiguous."""
    if line_width(node["lines"]) <= MAX_LINES and len(node["lines"]) <= MAX_LINE_ROWS:
        return False
    while node["lines"] and (line_width(node["lines"]) > MAX_LINES or len(node["lines"]) > MAX_LINE_ROWS):
        node["lines"].pop()
    return True


def count_nodes(node):
    return 1 + sum(count_nodes(sub) for _, sub, _ in node["options"])


def count_lines(node):
    return len(node["lines"]) + sum(count_lines(sub) for _, sub, _ in node["options"])


def count_guards(node):
    return (sum(1 for row in node["lines"] if row[2])
            + sum(1 for row in node["prompts"] if row[1])
            + sum(1 for row in node["options"] if row[2])
            + sum(count_guards(sub) for _, sub, _ in node["options"]))


def prune(node):
    """Drop the deepest options until the tree fits MAX_NODES."""
    while count_nodes(node) > MAX_NODES:
        deepest = deepest_parent(node, 0)
        if deepest is None:
            break
        deepest["options"].pop()
        if not deepest["options"]:
            deepest["prompts"] = []


def deepest_parent(node, depth):
    """The deepest node that still has options (the one prune() trims first)."""
    best = [-1, None]

    def walk(n, d):
        if n["options"] and d > best[0]:
            best[0], best[1] = d, n
        for _, sub, _ in n["options"]:
            walk(sub, d + 1)
    walk(node, depth)
    return best[1]


def score(path, node, cond):
    """Heading score (round 1's, with the round-6 corrections below).

    A state heading is still penalised whether or not the engine can evaluate it: choosing a
    section is a decision taken ONCE, for every player, so preferring an evaluable state heading
    would simply play "After <quest>" at a player who has not done the quest. Where the engine can
    evaluate the state, the right answer is not to choose between the sections at all - see
    merge_sections, which carries them as guard variants instead.

    Round 6: historical / event / "During ..." sections are no longer merely penalised - they are
    never chosen while a current one exists (see stale(), applied in best_conversation). The wiki's
    ordinary pools ("Random Interactions", "Generic") count as the standard section, and a heading
    that is only ever situational ("Receiving the Helmet of Trials", "Post-quest dialogue",
    "Contacting with NPC Contact") is penalised like "After" - once per situational word, where
    round 1 subtracted two points once however many situations deep a heading was ("Post-quest
    dialogue, before Heart of Stone > After A Tail of Two Cats" beat Xenia's "Before The Blood Pact")."""
    text = " > ".join(path).lower()
    s = 0
    if any(k in text for k in ("standard", "general", "generic", "random interaction", "talking to", "talk to",
                               "normal", "default", "regular", "greeting", "dialogue", "usual")):
        s += 3
    if re.search(r"\b(?:in|at|near|outside|inside)\b", text):
        s += 1
    s -= 2 * len(set(m.lower() for m in SITUATIONAL.findall(text)))
    s += min(count_lines(node), 6) * 0.1
    return s


# Round 1's situational words, matched as WORDS ("Afterwards" is the ordinary repeat conversation,
# not "after"), plus the round-6 additions: headings for another interaction than Talk-to ("Using
# 50 Shades of Dye on her", "Overhead dialogue", "Pickpocket", "Shoo away", "Admire outfit") and
# one-off situations ("Receiving the Helmet of Trials", "Post-quest dialogue").
SITUATIONAL = re.compile(r"\b(?:during|after|while|if|when|with|without|wearing|holding|completed|started"
                         r"|unlocked|members?|event|historical|old|removed|post-quest|receiving|achievement"
                         r"|diary|npc contact|overhead|using|pickpocket|attempting|attempt|shoo|admire"
                         r"|customise|claiming|reclaiming|upgrading)\b", re.I)


# Round 6: a section that describes a past version of the game, a dated event or a situation that is
# not the NPC's ordinary state. Duke Horacio's "Historical dialogue" (the Battle of Lumbridge),
# Veronica's "During the 2018 Halloween event" and Xenia's "Discontinued" sections were shipped to
# every player by round 3 because round 1's scoring only subtracted two points for them.
STALE = re.compile(r"\b(?:historical|history|discontinued|removed|formerly|former|previously|prior to"
                   r"|anniversary|halloween|christmas|easter|summer|winter|birthday|april fools?|holiday"
                   r"|festive|seasonal|world event|beta|during)\b|(?<!the )\bevents?\b", re.I)


def stale(path):
    return any(STALE.search(part or "") for part in path)


# Round 6: towns whose own placement overlay defines where they are (resources/native950/<key>-npcs-950.tsv),
# with the spelling the wiki uses in a section heading ("Random Interactions (Lumbridge)", "Draynor").
TOWNS = {"lumbridge": "Lumbridge", "draynor": "Draynor", "varrock": "Varrock", "falador": "Falador",
         "portsarim": "Port Sarim", "seers": "Seers' Village", "musapoint": "Musa Point",
         "alkharid": "Al Kharid", "ardougne": "Ardougne", "edgeville": "Edgeville", "catherby": "Catherby",
         "yanille": "Yanille", "rimmington": "Rimmington"}


def heading_town(path):
    """The town key a section's own heading names ("Random Interactions (Lumbridge)" -> lumbridge),
    or None; "(Non-Lumbridge)" names no town (it is the generic pool for everywhere else)."""
    last = ((path[-1] if path else "") or "").strip()
    for key, name in TOWNS.items():
        # The whole heading, "In <town>", or "... (<town>)"; never a town named inside other words
        # ("In New Varrock", "... the Battle of Lumbridge").
        if re.match(r"^(?:in\s+)?" + re.escape(name) + r"$", last, re.I) \
                or re.search(r"\(\s*" + re.escape(name) + r"\s*\)$", last, re.I):
            return key
    return None


def is_random_pool(node):
    """True when the opening draws at random (it carries an `any` group)."""
    return any(g and g.endswith(":any") for _, _, g in node["lines"] + node["options"])


def root_guards(node):
    """The guard group numbers this node's OWN rows use (its option targets are separate nodes)."""
    used = set()
    for rows, at in ((node["lines"], 2), (node["prompts"], 1), (node["options"], 2)):
        for row in rows:
            if row[at]:
                used.add(row[at].split(":")[0].split(".")[0])
    return used


def exhaustive(conditions):
    """True when these conditions cannot all be false, so a merged group is never silent.

    Two shapes are provable without knowing anything about the player: several quest conditions on
    the SAME quest whose states cover all of 0/1/2 ("Before X" + "After X" is 01 + 2), and an
    exactly complementary pair (level ge N with level lt N, carry with lack, space with full)."""
    if any("&" in c for c in conditions):
        return False                      # a conjunction is never half of a provable pair
    parts = [c.split("=") for c in conditions]
    if all(p[0] == "quest" for p in parts) and len({p[1] for p in parts}) == 1:
        seen = set()
        for p in parts:
            seen |= set(p[2])
        return seen >= {"0", "1", "2"}
    if len(parts) == 2:
        a, b = sorted(parts)
        if a[0] == "level" and b[0] == "level" and a[1] == b[1] and a[3] == b[3] and {a[2], b[2]} == {"ge", "lt"}:
            return True
        if {a[0], b[0]} == {"carry", "lack"} and a[1] == b[1] and a[2] == b[2]:
            return True
        if {a[0], b[0]} == {"equip", "unequip"} and a[1] == b[1]:
            return True
        if {a[0], b[0]} == {"money", "poor"} and a[1] == b[1]:
            return True
        if {a[0], b[0]} == {"full", "space"} and a[1] == b[1]:
            return True
    return False


def opening_never_silent(node):
    """True when this node has something to say for EVERY player.

    A conversation whose opening resolves to nothing does not start at all (Native950Transcripts
    .start refuses a silent view), so an opening whose every row is guarded on a condition that can
    be false is an NPC that goes mute for some players. That is the rule merge_sections already
    applies to a merged group; here it is applied to whatever root is about to be shipped."""
    guards = [g for _, _, g in node["lines"]] + [g for _, _, g in node["options"]]
    if not guards:
        return False
    if any(g is None for g in guards):
        return True
    groups = collections.defaultdict(dict)
    for guard in guards:
        head, condition = guard.split(":", 1)
        group, variant = head.split(".")
        groups[group][int(variant)] = condition
    for variants in groups.values():
        conditions = [variants[i] for i in sorted(variants)]
        # A random group always draws one; an `else` always wins when nothing else did; and a
        # provably exhaustive set cannot all be false.
        if all(c == "any" for c in conditions) or conditions[-1] == "else" or exhaustive(conditions):
            return True
    return False


def merge_sections(candidates, cond, stats):
    """Sibling sections whose own headings the engine can evaluate -> ONE guarded conversation.

    The wiki splits a quest giver into "Before X" / "After X" sections. Round 1 had to pick one,
    which is wrong for every player in the other state. Here the sections become variants of guard
    group 0 at the opening, so the one that matches this player plays and the others do not.

    Only sections whose ROOT rows carry no guard of their own are merged: a row can hold one guard,
    so a section that already uses a {{Tcond}} group or a random list at its top level cannot also
    carry the section guard. Their option targets are separate nodes and are untouched.

    A merge is accepted only when the NPC can never fall silent because of it: either a sibling
    section whose heading is not a state at all becomes the group's `else` (the round-1 choice,
    kept as the default), or the conditions are provably exhaustive. Otherwise the round-1 single
    section is used unchanged."""
    compiled = [(path, node, cond.compile(path[-1], record=False)) for path, node in candidates if path]
    usable = [(p, n, c) for p, n, c in compiled if c and c not in ("else", "any") and not root_guards(n)]
    if len(usable) < 2 or len(usable) > MAX_VARIANTS - 1:
        return None
    if len({c for _, _, c in usable}) != len(usable):
        return None                       # two sections with the same condition: not a choice
    default = sorted(((score(p, n, cond), p, n) for p, n, c in compiled if not c and not root_guards(n)),
                     key=lambda row: row[0], reverse=True)
    if default:
        usable = usable + [(default[0][1], default[0][2], "else")]
    elif not exhaustive([c for _, _, c in usable]):
        stats["section_not_exhaustive"] += 1
        return None
    root = new_node()
    root["groups"] = 1
    for index, (path, node, condition) in enumerate(usable):
        guard = "0.%d:%s" % (index, condition)
        root["lines"] += [(s, t, guard) for s, t, _ in node["lines"]]
        root["prompts"] += [(t, guard) for t, _ in node["prompts"]]
        root["options"] += [(l, sub, guard) for l, sub, _ in node["options"]]
    if line_width(root["lines"]) > MAX_LINES or len(root["lines"]) > MAX_LINE_ROWS \
            or width(root["options"]) > MAX_OPTIONS:
        return None
    prune(root)
    stats["section_groups"] += 1
    stats["section_variants"] += len(usable)
    return [p for p, _, _ in usable], root


def best_conversation(wikitext, stats, cond, town=None):
    """The section this conversation ships, or None.

    `town` (round 6) asks for the section a single-town identity should play: only a section whose
    own heading names that town AND is a random pool qualifies ("Random Interactions (Lumbridge)",
    the Woman's "Lumbridge" / "Draynor"), so a one-off scene written under a town heading (the Woman's
    "Varrock" drunk) is never given to every placed identity there. Without a town, the name-keyed
    conversation prefers the generic sibling of such town pools."""
    candidates, best = [], None
    for path, bullets in sections(wikitext):
        node = convert(tree(bullets), 0, stats, cond)
        if node is None or (not node["lines"] and not node["options"]):
            continue
        prune(node)
        if not opening_never_silent(node):
            # Every row of this opening is guarded on a condition that can be false, so some
            # players would click Talk to and see nothing at all. Say nothing rather than ship it.
            stats["opening_silent"] += 1
            continue
        candidates.append((path, node))
    current = [(p, n) for p, n in candidates if not stale(p)]
    if current and len(current) < len(candidates):
        stats["stale_sections_skipped"] += len(candidates) - len(current)
        candidates = current
    if town is not None:
        candidates = [(p, n) for p, n in candidates if heading_town(p) == town and is_random_pool(n)]
    generic = any(heading_town(p) is None and is_random_pool(n) for p, n in candidates)
    for path, node in candidates:
        s = score(path, node, cond)
        if town is None and generic and is_random_pool(node):
            if heading_town(path) is not None:
                s -= 1.5                  # a town's own pool, on a page that also has the generic one
            elif re.search(r"\bnon-", path[-1] if path else "", re.I):
                s += 1                    # "Random Interactions (Non-Lumbridge)": everywhere else
        if town is not None:
            s += 5
        if best is None or s > best[0]:
            best = (s, path, node)
    if best is None:
        return None
    # Only siblings of the chosen section compete with it; a section under another heading path is
    # about another place or another era, not another state of the same conversation.
    prefix = best[1][:-1]
    merged = merge_sections([(p, n) for p, n in candidates if p[:-1] == prefix], cond, stats)
    if merged:
        paths, root = merged
        return best[0], prefix + ["{" + " | ".join(p[-1] for p in paths) + "}"], root
    # Round 6: the only current section is ONE game state the engine can evaluate ("After Ernest the
    # Chicken" on Transcript:Veronica, whose "Before" section is only a link to the quest page).
    # Shipping it unguarded plays post-quest lines at every player; guarding it would open silent for
    # everyone else, which the table refuses. Say nothing rather than play the wrong state.
    # A state a NEW character is in ("Before Shield of Arrav", "Without a ring of charos") is what that
    # player meets first, so it still ships unguarded exactly as round 3 shipped it.
    heading = best[1][-1] if best[1] else ""
    state = cond.compile(heading, record=False) if heading else None
    if state and state not in ("else", "any") and not new_player_holds(state):
        stats["state_only_refused"] += 1
        return None
    return best


def new_player_holds(condition):
    """True when a brand-new character (no quest started, level 1 everywhere, an empty backpack and no
    coins, nothing worn) satisfies this compiled condition."""
    for part in condition.split("&"):
        cell = part.split("=")
        kind = cell[0]
        if kind == "quest":
            holds = "0" in cell[2]
        elif kind == "level":
            holds = (cell[2] == "ge" and int(cell[3]) <= 1) or (cell[2] == "lt" and int(cell[3]) > 1)
        elif kind in ("lack", "unequip", "space", "poor"):
            holds = True
        else:                             # carry, equip, full, money
            holds = False
        if not holds:
            return False
    return True


# ----------------------------------------------------------------------------- output

def rows_for(key, node):
    rows, counter = [], [0]

    def emit(n, my_id):
        for speaker, text, guard in n["lines"]:
            rows.append((key, my_id, speaker, text, None, guard))
        if n["options"]:
            for title, guard in (n["prompts"] or [("Select an option.", None)]):
                rows.append((key, my_id, "?", title, None, guard))
            ids = []
            for label, sub, guard in n["options"]:
                counter[0] += 1
                ids.append(counter[0])
                rows.append((key, my_id, "*", label, counter[0], guard))
            for (label, sub, guard), sub_id in zip(n["options"], ids):
                emit(sub, sub_id)
    emit(node, 0)
    return rows


def main():
    write, offline, limit = "--write" in sys.argv, "--offline" in sys.argv, 0
    for i, a in enumerate(sys.argv):
        if a == "--limit" and i + 1 < len(sys.argv):
            limit = int(sys.argv[i + 1])
    print("worktree:", WT)
    cond = Conditions(quest_keys(), item_ids())
    names = npc_names()
    placed_rows = placed()
    tiles = placed_tiles()
    stores = shop_stores()
    CONTEXT["receivable"] = receivable_items()
    by_name = {}
    for i, sources in placed_rows.items():
        n = names.get(i)
        if n and n.strip() and n != "null":
            by_name.setdefault(n, {"ids": set(), "sources": set()})
            by_name[n]["ids"].add(i)
            by_name[n]["sources"] |= sources
    # The loader keys names case-insensitively and refuses two spellings of one name, while the
    # cache spells a few both ways ("Pillory guard" / "Pillory Guard"): harvest the first spelling
    # and record the other as its duplicate.
    dupes, primary = {}, {}
    for n in sorted(by_name):
        low = n.lower()
        if low in primary:
            dupes[n] = primary[low]
            by_name[primary[low]]["ids"] |= by_name[n]["ids"]
            by_name[primary[low]]["sources"] |= by_name[n]["sources"]
            del by_name[n]
        else:
            primary[low] = n
    ordered = sorted(by_name)
    print("placed ids:", len(placed_rows), " distinct names:", len(ordered), " duplicate spellings:", len(dupes))
    if limit:
        ordered = ordered[:limit]

    resolution = mute_resolution()
    # Only resolutions that point at a page NOT already harvested under the identity's own name
    # add anything; keep them all anyway so a name-keyed generic never shadows the specific page.
    mute_pages = sorted({page for _, _, page, _ in resolution})
    pages = fetch_pages(ordered + [p for p in mute_pages if p not in ordered], offline)

    stats = collections.Counter({k: 0 for k in ("depth_cut", "label_dropped", "option_dropped", "option_overflow",
                            "cond_groups", "cond_variants", "cond_unsupported",
                            "cond_variant_unsupported", "cond_empty_variant", "cond_else_dropped",
                            "cond_else_order", "cond_too_many", "option_cond_kept",
                            "option_cond_dropped", "act_dropped", "lines_cut",
                            "random_groups", "random_variants", "random_unsupported",
                            "section_groups", "section_variants", "section_not_exhaustive",
                            "opening_silent", "stale_sections_skipped", "random_alternative_dropped",
                            "cond_conjunctions", "town_identities", "state_only_refused", "buy_unguarded_dropped",
                            "msg_after_dropped_act", "branch_hollow")})
    harvest, result, sections_used = [], {}, {}
    for name in sorted(list(ordered) + list(dupes)):
        if name in dupes:
            harvest.append((name, "duplicate-case", dupes[name], 0, 0, 0, 0))
            continue
        text = pages.get(name)
        if text is None:
            harvest.append((name, "no-page", "", 0, 0, 0, 0))
            continue
        cond.key = name
        CONTEXT["stores"] = stores.get(name.lower(), set())
        best = best_conversation(text, stats, cond)
        if best is None:
            harvest.append((name, "no-lines", "", 0, 0, 0, 0))
            continue
        s, path, node = best
        result[name] = rows_for(name, node)
        sections_used[name] = " > ".join(path)
        harvest.append((name, "harvested", sections_used[name], count_nodes(node), count_lines(node),
                        sum(1 for r in result[name] if r[2] == "*"), count_guards(node)))

    # identity-keyed conversations for the mute resolution
    mutemap = []
    for npc_id, cache_name, page, evidence in sorted(resolution):
        text = pages.get(page)
        key = "id:%d" % npc_id
        if text is None:
            harvest.append((key, "mute-no-page", page, 0, 0, 0, 0))
            continue
        cond.key = key
        CONTEXT["stores"] = stores.get(cache_name.lower(), set())
        best = best_conversation(text, stats, cond)
        if best is None:
            harvest.append((key, "mute-no-lines", page, 0, 0, 0, 0))
            continue
        s, path, node = best
        result[key] = rows_for(key, node)
        harvest.append((key, "mute-harvested", page + " > " + " > ".join(path), count_nodes(node),
                        count_lines(node), sum(1 for r in result[key] if r[2] == "*"), count_guards(node)))
        mutemap.append((npc_id, cache_name, page, evidence))

    # Round 6: single-town identities. An NPC name whose page carries a random pool for one TOWN
    # ("Random Interactions (Lumbridge)", the Woman's "Lumbridge" / "Draynor") gives that pool to each
    # placed identity of the name whose every placement lies inside that town's own overlay extent;
    # the name-keyed conversation keeps the generic pool for everyone else.
    resolved_ids = {npc_id for npc_id, _, _, _ in resolution}
    boxes = town_boxes()
    for name in sorted(ordered):
        text = pages.get(name)
        if text is None or name not in result:
            continue
        for npc_id in sorted(by_name[name]["ids"]):
            if npc_id in resolved_ids or names.get(npc_id) != name:
                continue
            town = single_town(tiles.get(npc_id, []), boxes)
            if town is None:
                continue
            key = "id:%d" % npc_id
            cond.key = key
            CONTEXT["stores"] = stores.get(name.lower(), set())
            best = best_conversation(text, stats, cond, town=town)
            if best is None:
                continue
            s, path, node = best
            result[key] = rows_for(key, node)
            here = tiles.get(npc_id, [])
            harvest.append((key, "town-harvested", name + " > " + " > ".join(path), count_nodes(node),
                            count_lines(node), sum(1 for r in result[key] if r[2] == "*"), count_guards(node)))
            box = boxes[town]
            mutemap.append((npc_id, name, name, "town:%s|section:%s|placements:%d inside overlay:%s extent %d-%d,%d-%d"
                            % (TOWNS[town], path[-1], len(here), town, box[0], box[1], box[2], box[3])))
            stats["town_identities"] += 1

    # THIRD-PARTY speakers only: the conversation's own NPC already speaks with its own head, so a
    # line whose speaker is the conversation's own cache name is not one of these.
    identity_name = {"id:%d" % npc_id: cache_name for npc_id, cache_name, _, _ in mutemap}
    speakers = collections.Counter()
    for key, rows in result.items():
        own = (identity_name.get(key) or key).lower()
        for row in rows:
            if row[2] in ("?", "*", "~", "Player", ACTION) or row[2].lower() == own:
                continue
            speakers[row[2]] += 1
    resolved_speakers = []
    for speaker in sorted(speakers):
        ids = by_name.get(speaker, {}).get("ids") or set()
        exact = sorted(i for i in ids if names.get(i) == speaker)
        if len(exact) == 1:
            resolved_speakers.append((speaker, exact[0]))

    # Only the items a SHIPPED guard names are pinned and name-verified; an item resolved for a
    # condition whose group was later dropped is not part of the table's cache dependency.
    by_id = {item: name for name, item in cond.items_used.items()}
    shipped_items = {}
    for rows in result.values():
        for row in rows:
            guard = row[5]
            if not guard:
                continue
            for condition in guard.split(":", 1)[1].split("&"):
                part = condition.split("=")
                if part[0] in ("carry", "lack", "equip", "unequip"):
                    item = int(part[1])
                    if item != COINS:
                        shipped_items[item] = by_id.get(item, "")
    # Round 6: every item a shipped purchase hands over is pinned and name-verified the same way.
    action_items = set()
    for rows in result.values():
        for row in rows:
            if row[2] == ACTION and row[3].startswith("buy:"):
                item = int(row[3].split(":")[2].split("x")[0])
                action_items.add(item)
                shipped_items.setdefault(item, dump_item_name(item))
    total_rows = sum(len(v) for v in result.values())
    if len(result) > MAX_NPCS or total_rows > MAX_ROWS:
        raise SystemExit("harvest exceeds the hard cap: %d NPCs, %d rows" % (len(result), total_rows))
    guarded = sum(1 for v in result.values() if any(r[5] for r in v))
    branching = sum(1 for v in result.values() if any(r[2] == "*" for r in v))
    print("harvested conversations:", len(result), "(%d identity-keyed)" % len(mutemap), " rows:", total_rows)
    print("  with at least one option branch:", branching, " with at least one guard:", guarded)
    print("  third-party speakers:", len(speakers), " resolved to one placed identity:", len(resolved_speakers))
    print("  stats:", dict(stats))
    print("  round-6 transforms:", dict(STATS))
    conditions_seen = sum(cond.seen.values())
    compiled_ok = sum(cond.compiled_seen.values())
    print("  wiki condition texts seen: %d occurrences, %d distinct; compiled: %d occurrences, %d distinct"
          % (conditions_seen, len(cond.seen), compiled_ok, len(cond.compiled_seen)))
    if not write:
        print("dry run; pass --write")
        return

    os.makedirs(os.path.dirname(PLACED_OUT), exist_ok=True)
    with open(PLACED_OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write("# npcId\tcacheName\tsources\tfirstTile - every NPC identity a 950 PLACEMENT TABLE names (safe" + "\n")
        f.write("# spawns.json ids, the *-npcs-950.tsv placement overlays, modern areas, Um, fishing, divination)." + "\n")
        f.write("# firstTile (round 6) is x,y,plane of the identity's first placement row, so the coverage probe can" + "\n")
        f.write("# create each NPC where it is placed (position-gated claimants key on the NPC's own tile)." + "\n")
        f.write("# These are placement-table rows, not decoded NPC_INFO frames; since 6761b31 the region drain calls" + "\n")
        f.write("# Native950CityPopulations.populateRegion, so an overlay row is placed when its switch is on." + "\n")
        for i in sorted(placed_rows):
            first = tiles.get(i)
            where = "%d,%d,%d" % first[0] if first else ""
            f.write("%d\t%s\t%s\t%s\n" % (i, names.get(i, ""), ",".join(sorted(placed_rows[i])), where))
    with open(HARVEST_OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write("# key\tstatus\tsection\tnodes\tlines\toptions\tguards - Transcript: harvest per placed NPC name and per resolved mute identity\n")
        for row in harvest:
            f.write("\t".join(str(c) for c in row) + "\n")
    with open(CONDITIONS_OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write("# occurrences\tcompiledOccurrences\tcompiled\twikiConditionText - every {{Tcond}} / cond= text this harvest read.\n")
        f.write("# A money condition names no number, so it compiles only where the PAGE states the price:\n")
        f.write("# its 'compiled' cell reads money=<page price> / poor=<page price> and the two counts differ.\n")
        for text, count in sorted(cond.seen.items(), key=lambda kv: (-kv[1], kv[0])):
            f.write("%d\t%d\t%s\t%s\n" % (count, cond.compiled_seen.get(text, 0),
                                          cond.compiled.get(text) or "-", text))
    with open(PRICES_OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write("# key\tcompiled\ttier\twikiConditionText\tevidence - every 'enough money' condition this harvest read\n")
        f.write("# and the price the PAGE stated for it. tier 1 = {{Tact|removes=N coins}}, 2 = the branch's own\n")
        f.write("# narration of the payment, 3 = a price quoted in the surrounding speech, 0 = no price on the page\n")
        f.write("# (the condition is then left uncompiled, exactly as round 2 left it).\n")
        for key, text, compiled, tier, evidence in cond.prices:
            f.write("%s\t%s\t%d\t%s\t%s\n" % (key, compiled, tier, text, evidence))
    with open(MUTEMAP_OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write("# npcId\tcacheName\twikiPage\tevidence - a placed identity whose 950 name has no Transcript: page of its own,\n")
        f.write("# resolved to its own location-specific wiki page by tools/dialogue/resolve_mute_names.py.\n")
        f.write("# infobox_npc:<id> = the wiki's own infobox_npc Bucket row carries this npc id and its title base is this cache name.\n")
        f.write("# allpages:<name>|<where> = the Transcript: namespace listing for this name, disambiguated by the table that places it.\n")
        f.write("# Native950Transcripts.verifyCacheBindings re-checks every cacheName against the running 950 cache at startup.\n")
        for row in sorted(mutemap):
            f.write("\t".join(str(c) for c in row) + "\n")
    with open(ITEMS_OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write("# itemId\titemName\tevidence - every 950 item a shipped guard names (carry=/lack=/equip=/unequip=).\n")
        f.write("# A condition's item NAME is resolved against dumps/items.txt and accepted only when EXACTLY ONE\n")
        f.write("# 950 item carries that name; 13,908 of the cache's item names are shared by several ids, and\n")
        f.write("# nothing on a wiki page says which one is meant, so an ambiguous name compiles to nothing.\n")
        f.write("# Native950Transcripts.verifyCacheBindings re-checks every name against the running 950 cache,\n")
        f.write("# and each id is SHA-256 pinned as item.<id> in dialogue-950.properties.\n")
        for item_id in sorted(shipped_items):
            evidence = "dumps/items.txt: the only 950 item named '%s'" % shipped_items[item_id]
            if item_id in action_items and item_id not in by_id:
                evidence = ("dumps/items.txt: the only un-noted 950 item named '%s' (handed over by a"
                            " transcript purchase)" % shipped_items[item_id])
            f.write("%d\t%s\t%s\n" % (item_id, dump_item_name(item_id), evidence))
    with open(SPEAKERS_OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write("# speakerName\tnpcId - a third-party transcript speaker that resolves to exactly one PLACED 950 identity\n")
        f.write("# of that exact cache name, so Native950TranscriptD can show its own head instead of a plain 'Name: line' box.\n")
        f.write("# Native950Transcripts.verifyCacheBindings re-checks every name against the running 950 cache at startup.\n")
        for speaker, npc_id in resolved_speakers:
            f.write("%s\t%d\n" % (speaker, npc_id))
    with open(OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write("#format=3\n")
        f.write("# key\tnode\tspeaker\ttext[\ttarget[\tguard]] - wiki Transcript: conversations for NPCs placed in the 950 world.\n")
        f.write("# key: the NPC's 950 cache name, or 'id:<npcId>' for one placed identity (wins over the name).\n")
        f.write("# speaker: the NPC or 'Player' (a speech page), '~' (a plain message box), '?' (the option prompt title),\n")
        f.write("# '*' (one option: text is the label, target the node it leads to). Node 0 is the opening.\n")
        f.write("# guard: '<group>.<variant>:<condition>' - the first variant of a group whose condition holds is played.\n")
        f.write("# Generated by tools/dialogue/harvest_transcripts.py; bounds: depth<=%d, options<=%d, lines<=%d/node, nodes<=%d, text<=%d.\n"
                % (MAX_DEPTH, MAX_OPTIONS, MAX_LINES, MAX_NODES, MAX_TEXT))
        for key in sorted(result):
            for k, node, speaker, text, target, guard in result[key]:
                tail = ""
                if guard:
                    tail = "\t%s\t%s" % ("" if target is None else target, guard)
                elif target is not None:
                    tail = "\t%d" % target
                f.write("%s\t%d\t%s\t%s%s\n" % (k, node, speaker, text, tail))
    print("wrote", OUT)
    print("wrote", MUTEMAP_OUT, "(%d identities)" % len(mutemap))
    print("wrote", SPEAKERS_OUT, "(%d speakers)" % len(resolved_speakers))


if __name__ == "__main__":
    main()
