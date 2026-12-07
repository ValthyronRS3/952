"""What do the NPC pages behind a no-transcript key actually carry?

TOP50 #6 round 3, work item 3: "247 resolved identities point at a page with no transcript or no
usable lines. Establish what those pages do carry (a dialogue section outside the Transcript
namespace, a quest guide's quoted lines) and harvest what is genuinely the NPC's speech."

This is the measurement that answers it. For EVERY key the harvest reported as `no-page`,
`no-lines`, `mute-no-page` or `mute-no-lines`, the MAIN-namespace page of the same title is
fetched (50 per API call, cached) and four things are counted:

  * does it have a section whose heading is Dialogue / Chat / Conversation / Transcript / Quotes,
  * does that section contain a bullet with a bold speaker ("* '''Name:''' line"),
  * does ANY bullet anywhere on the page have a bold speaker,
  * does the page carry {{Hastranscript}} (the wiki's own claim that a transcript exists).

Output: reports/r3-dialogue3-mainpage-probe-<stamp>.tsv, one row per key.

Run (Git Bash): python <worktree>/tools/dialogue/probe_main_pages.py [--offline]
"""
import io, json, os, re, sys, time, urllib.parse, urllib.request

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8", errors="replace")
ROOT = r"C:/Users/developer/Desktop/950RevTest"
WT = os.environ.get("DIALOGUE3_WT", ROOT + "/temp/top50/wt/dialogue3")
STAMP = "2026-09-21"
HARVEST = WT + "/reports/r3-dialogue3-harvest-%s.tsv" % STAMP
MUTE = ROOT + "/temp/top50/wiki/dialogue3/mute-resolution.tsv"
CACHE = ROOT + "/temp/top50/wiki/dialogue3/mainpages"
OUT = WT + "/reports/r3-dialogue3-mainpage-probe-%s.tsv" % STAMP
UA = {"User-Agent": "950RevTest-top50/1.0 (local research; dialogue3 stream)"}

HEADING = re.compile(r"^(={2,6})\s*(.*?)\s*=+\s*$")
DIALOGUE_HEADING = re.compile(r"^(?:dialogue|dialogues|chat|chat head|conversation|transcript"
                              r"|quotes|speech|talking to .*)$", re.I)
SPEAKER_BULLET = re.compile(r"^\*+\s*'''[^']+?'''\s*:?")


def titles():
    """[(key, title)] for every key the harvest could not turn into a conversation."""
    pages = {}
    for line in open(MUTE, encoding="utf-8", errors="replace"):
        if line.startswith("#") or not line.strip():
            continue
        cell = line.rstrip("\n").split("\t")
        if len(cell) == 4 and cell[0].isdigit():
            pages["id:" + cell[0]] = cell[2]
    out = []
    for line in open(HARVEST, encoding="utf-8", errors="replace"):
        if line.startswith("#"):
            continue
        cell = line.rstrip("\n").split("\t")
        if len(cell) < 2 or cell[1] not in ("no-page", "no-lines", "mute-no-page", "mute-no-lines"):
            continue
        out.append((cell[0], pages.get(cell[0], cell[0])))
    return out


def api(params, tries=4):
    url = "https://runescape.wiki/api.php?" + urllib.parse.urlencode(params)
    for attempt in range(tries):
        try:
            return json.load(urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=180))
        except Exception:
            if attempt == tries - 1:
                raise
            time.sleep(2 * (attempt + 1))


def cache_file(title):
    return os.path.join(CACHE, re.sub(r"[^A-Za-z0-9._()' -]", "_", title) + ".wikitext")


def fetch(titles_wanted, offline):
    os.makedirs(CACHE, exist_ok=True)
    missing_file = os.path.join(CACHE, "missing.txt")
    missing = set(open(missing_file, encoding="utf-8").read().split("\n")) - {""} \
        if os.path.exists(missing_file) else set()
    out, todo = {}, []
    for title in titles_wanted:
        path = cache_file(title)
        if os.path.exists(path):
            out[title] = open(path, encoding="utf-8").read()
        elif title in missing:
            out[title] = None
        else:
            todo.append(title)
    print("cached:", len(out), " to fetch:", len(todo))
    if offline:
        for title in todo:
            out[title] = None
        return out
    fresh = set()
    for start in range(0, len(todo), 50):
        batch = todo[start:start + 50]
        data = api({"action": "query", "prop": "revisions", "rvprop": "content", "rvslots": "main",
                    "titles": "|".join(batch), "format": "json", "formatversion": 2, "redirects": 1})
        query = data.get("query", {})
        alias = {}
        for row in query.get("normalized", []) + query.get("redirects", []):
            alias[row["to"]] = alias.get(row["from"], row["from"])
        pages = {}
        for page in query.get("pages", []):
            title = page.get("title", "")
            if "revisions" in page:
                pages[alias.get(title, title)] = page["revisions"][0]["slots"]["main"]["content"]
        for title in batch:
            text = pages.get(title)
            if text is None:
                out[title] = None
                fresh.add(title)
            else:
                out[title] = text
                with open(cache_file(title), "w", encoding="utf-8", newline="\n") as f:
                    f.write(text)
        print("  fetched batch %d/%d" % (start // 50 + 1, (len(todo) + 49) // 50))
        time.sleep(0.3)
    if fresh:
        with open(missing_file, "w", encoding="utf-8", newline="\n") as f:
            f.write("\n".join(sorted(missing | fresh)) + "\n")
    return out


def inspect(text):
    """(dialogue section?, speaker bullets inside it, speaker bullets anywhere, Hastranscript?)"""
    inside, in_section, anywhere, has_section = False, 0, 0, False
    for raw in text.split("\n"):
        head = HEADING.match(raw)
        if head:
            if len(head.group(1)) == 2:
                inside = bool(DIALOGUE_HEADING.match(re.sub(r"\[\[|\]\]", "", head.group(2)).strip()))
                has_section = has_section or inside
            continue
        if SPEAKER_BULLET.match(raw.strip()):
            anywhere += 1
            if inside:
                in_section += 1
    return has_section, in_section, anywhere, bool(re.search(r"\{\{\s*Hastranscript", text, re.I))


def main():
    offline = "--offline" in sys.argv
    keys = titles()
    wanted = sorted({title for _, title in keys})
    print("keys with no usable transcript:", len(keys), " distinct page titles:", len(wanted))
    pages = fetch(wanted, offline)
    rows, counts = [], {"absent": 0, "no-dialogue-section": 0, "empty-dialogue-section": 0,
                        "speech-elsewhere": 0, "speech-in-section": 0}
    for key, title in keys:
        text = pages.get(title)
        if text is None:
            rows.append((key, title, "absent", 0, 0, "no"))
            counts["absent"] += 1
            continue
        has_section, in_section, anywhere, has_transcript = inspect(text)
        if in_section:
            verdict = "speech-in-section"
        elif anywhere:
            verdict = "speech-elsewhere"
        elif has_section:
            verdict = "empty-dialogue-section"
        else:
            verdict = "no-dialogue-section"
        counts[verdict] += 1
        rows.append((key, title, verdict, in_section, anywhere, "yes" if has_transcript else "no"))
    print("verdicts:", counts)
    with open(OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write("# key\tmainNamespaceTitle\tverdict\tspeakerBulletsInDialogueSection\t"
                "speakerBulletsAnywhere\thasTranscriptTemplate\n")
        f.write("# Every key the round-3 harvest could not turn into a conversation, against the\n")
        f.write("# MAIN-namespace page of the same title. speech-in-section / speech-elsewhere are\n")
        f.write("# the only two verdicts that would give this stream anything to harvest.\n")
        for row in rows:
            f.write("\t".join(str(c) for c in row) + "\n")
    print("wrote", OUT)


if __name__ == "__main__":
    main()
