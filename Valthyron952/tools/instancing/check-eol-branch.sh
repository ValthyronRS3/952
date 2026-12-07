#!/bin/bash
# Line-ending check for an ARBITRARY baseline and branch.
#
# temp/top50/check-eol.sh (what t5_check_eol runs) hardcodes BASE=e92f813 and the branch name
# top50/<stream>, so it silently compares nothing for a round-3 branch such as r3/instancing: it
# prints "0 rewritten file(s) found" whether or not the branch rewrote a file. This script is the
# same two tests with the baseline and the branch given as arguments, so the claim can be re-run.
#
#   bash tools/instancing/check-eol-branch.sh <base-commit> <branch-or-commit> [repo]
#
# The three traps the original script documents apply here unchanged:
#  1. `grep -c $'\r$'` does NOT work under MSYS/Git-Bash - it strips CR before matching. CR bytes
#     are counted with `tr -cd '\r' | wc -c`.
#  2. Raw CR counts miss files whose baseline was MIXED.
#  3. CR percentage alone misses a near-uniform mixed file, so the CR-count change is also compared
#     with what the line-count change can explain at the baseline's own ratio.
set -u
BASE=${1:?usage: check-eol-branch.sh <base-commit> <branch> [repo]}
HEADREF=${2:?usage: check-eol-branch.sh <base-commit> <branch> [repo]}
REPO=${3:-<project>/temp/top50/repo}
total=0
checked=0
while read -r f; do
  [ -z "$f" ] && continue
  git -C "$REPO" cat-file -e "$BASE:$f" 2>/dev/null || continue   # new file: sets its own convention
  bl=$(git -C "$REPO" show "$BASE:$f" 2>/dev/null | wc -l); bc=$(git -C "$REPO" show "$BASE:$f" 2>/dev/null | tr -cd '\r' | wc -c)
  nl=$(git -C "$REPO" show "$HEADREF:$f" 2>/dev/null | wc -l); nc=$(git -C "$REPO" show "$HEADREF:$f" 2>/dev/null | tr -cd '\r' | wc -c)
  [ "$bl" -lt 30 ] || [ "$nl" -lt 1 ] && continue
  checked=$((checked + 1))
  bp=$((bc * 100 / bl)); np=$((nc * 100 / nl))
  d=$((np - bp)); [ "$d" -lt 0 ] && d=$((-d))
  # (a) large proportional swing = wholesale conversion
  if [ "$d" -gt 15 ]; then
    echo "    $f CR-lines ${bp}% -> ${np}% (${bc}/${bl} -> ${nc}/${nl})"; total=$((total + 1)); continue
  fi
  # (b) CR count moved more than the line-count change can explain, at the baseline's own ratio
  exp=$(( (nl - bl) * bp / 100 )); act=$((nc - bc)); dev=$((act - exp)); [ "$dev" -lt 0 ] && dev=$((-dev))
  tol=$(( bl / 10 )); [ "$tol" -lt 20 ] && tol=20
  if [ "$dev" -gt "$tol" ]; then
    echo "    $f CR-count moved ${bc}->${nc} (lines ${bl}->${nl}; expected ~$((bc+exp)), off by ${dev})"
    total=$((total + 1))
  else
    echo "    ok $f CR ${bc}->${nc}, lines ${bl}->${nl} (${bp}% -> ${np}%)"
  fi
done < <(git -C "$REPO" diff --name-only "$BASE" "$HEADREF" -- '*.java' '*.json' '*.tsv' '*.properties' '*.txt' 2>/dev/null)
echo "--- $checked pre-existing file(s) compared between $BASE and $HEADREF, $total rewritten file(s) found"
