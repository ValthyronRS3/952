#!/bin/bash
# Round-3 copy of temp/top50/check-eol.sh, re-pointed from the pass baseline to this round's.
# The shipped script hardcodes BASE=e92f813 and branch top50/<stream>, so on an r3/<stream> branch it
# compares nothing and prints "0 rewritten" whatever the branch did. This copy uses BASE=6761b31 and
# branch r3/<stream>, which is the comparison an r3 stream actually needs. The detection logic below
# is unchanged from the shipped script.
#   check-eol-r3.sh [stream ...]        (default: every r3/* branch)
#
# Three traps this script exists to avoid:
#  1. `grep -c $'\r$'` does NOT work here - MSYS/Git-Bash grep strips CR before matching and reports 0
#     for a CRLF file. Count CR bytes with `tr -cd '\r' | wc -c`.
#  2. Comparing raw CR counts misses files whose baseline was MIXED (e.g. 210 CR over 318 lines).
#  3. Comparing only the CR PERCENTAGE misses a near-uniform mixed file: rewriting the 20 LF lines of a
#     98%-CRLF file moves it to 100%, a 2-point swing, while still rewriting 20 lines. So ALSO compare the
#     actual CR-count change against what the line-count change can explain.
REPO=<project>/temp/top50/repo
BASE=6761b31
streams="$*"

total=0
for s in $streams; do
  bad=""
  while read -r f; do
    [ -z "$f" ] && continue
    git -C $REPO cat-file -e "$BASE:$f" 2>/dev/null || continue   # new file: sets its own convention
    bl=$(git -C $REPO show "$BASE:$f" 2>/dev/null | wc -l); bc=$(git -C $REPO show "$BASE:$f" 2>/dev/null | tr -cd '\r' | wc -c)
    nl=$(git -C $REPO show "r3/$s:$f" 2>/dev/null | wc -l); nc=$(git -C $REPO show "r3/$s:$f" 2>/dev/null | tr -cd '\r' | wc -c)
    [ "$bl" -lt 30 ] || [ "$nl" -lt 1 ] && continue
    bp=$((bc * 100 / bl)); np=$((nc * 100 / nl))
    d=$((np - bp)); [ "$d" -lt 0 ] && d=$((-d))
    # (a) large proportional swing = wholesale conversion
    if [ "$d" -gt 15 ]; then bad="$bad|$f CR-lines ${bp}% -> ${np}% (${bc}/${bl} -> ${nc}/${nl})"; continue; fi
    # (b) CR count moved more than the line-count change can explain, at the baseline's own ratio
    exp=$(( (nl - bl) * bp / 100 )); act=$((nc - bc)); dev=$((act - exp)); [ "$dev" -lt 0 ] && dev=$((-dev))
    tol=$(( bl / 10 )); [ "$tol" -lt 20 ] && tol=20
    if [ "$dev" -gt "$tol" ]; then bad="$bad|$f CR-count moved ${bc}->${nc} (lines ${bl}->${nl}; expected ~$((bc+exp)), off by ${dev})"; fi
  done < <(git -C $REPO diff --name-only $BASE "r3/$s" -- '*.java' '*.json' '*.tsv' '*.properties' '*.txt' 2>/dev/null)
  if [ -n "$bad" ]; then
    echo "=== r3/$s"
    echo "$bad" | tr '|' '\n' | grep -v '^$' | sed 's|^|    |'
    total=$((total + $(echo "$bad" | tr '|' '\n' | grep -c .)))
  fi
done
echo "--- $total rewritten file(s) found"
