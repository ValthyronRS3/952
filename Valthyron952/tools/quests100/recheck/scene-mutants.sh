#!/bin/bash
# QUESTS100 foundation (verification round 2): proves each scene fix line is what Native950QuestSeamAcceptance detects.
# Each mutant removes ONE fix from one client file, compiles it (with the acceptance) over out/foundation-full and runs
# the seam acceptance; every mutant must FAIL with the named check. Usage (Git Bash):
#   bash tools/quests100/recheck/scene-mutants.sh            # after q_compile_full foundation
source <project>/temp/quests100/tools.sh
WT=$Q_HOME/wt/foundation; C=game/com/rs/game/player/client
run() { # <name> <file> <sed>
  local name="$1" file="$2" expr="$3"; local M=$Q_HOME/out/foundation-fix2-mut/$name
  rm -rf "$M"; mkdir -p "$M/src" "$M/classes"
  sed "$expr" "$WT/$C/$file" > "$M/src/$file"
  cmp -s "$WT/$C/$file" "$M/src/$file" && { echo "MUTANT $name: sed changed nothing"; return 3; }
  local CP="$(cygpath -w "$Q_HOME/out/foundation-full");$(cygpath -w "$WT/resources");$Q_CP"
  "$Q_JDK8/javac.exe" -encoding ISO-8859-1 -source 8 -target 8 -nowarn -implicit:none -d "$(cygpath -w "$M/classes")" -cp "$CP;$Q_LOMBOK" \
    -processorpath "$Q_LOMBOK" "$(cygpath -w "$M/src/$file")" "$(cygpath -w "$WT/$C/Native950QuestSeamAcceptance.java")" 2>&1 | grep -v "^Note:"
  local slot; slot="$(q_acquire)"
  (cd "$WT" && timeout 1800 "$Q_JDK8/java.exe" -Xmx3g -Dvalthyron.native.verifyCache=true "-Dvalthyron952.data=$(cygpath -w "$WT/data")" \
    -cp "$(cygpath -w "$M/classes");$CP" com.rs.game.player.client.Native950QuestSeamAcceptance "$Q_CACHE") > "$M/run.log" 2>&1
  local code=$?; q_release "$slot"
  echo "MUTANT $name exit=$code: $(grep -m1 -E '^PASS|Caused by: java.lang.AssertionError' "$M/run.log" | cut -c1-300)"
}
run npc Native950Interactions.java 's/ || player.isLocked() || Native950QuestScene.active(player) || player.getNextWorldTile()!=null || ++npcSkillApproachTicks>100/ || player.isLocked() || player.getNextWorldTile()!=null || ++npcSkillApproachTicks>100/' &
run object Native950Interactions.java 's/ || player.isLocked() || Native950QuestScene.active(player) || player.getNextWorldTile() != null/ || player.isLocked() || player.getNextWorldTile() != null/' &
run ground Native950Interactions.java 's/ || player.isLocked() || Native950QuestScene.active(player) || player.getNextWorldTile()!=null || ++groundTicks>100/ || player.isLocked() || player.getNextWorldTile()!=null || ++groundTicks>100/' &
wait
run bank Native950Interactions.java '/QUESTS100: a scene drops a banker\/booth\/chest approach clicked before it began/d' &
run combat Native950QuestScene.java '/if (p.getNative950Combat() != null) p.getNative950Combat().stop(p);/d' &
run action Native950QuestScene.java '/if (p.getActionManager() != null) p.getActionManager().forceStop();/d' &
wait
run retaliate Native950MeleeCombat.java 's/ \&\& player.getRouteEvent()==null \&\& !Native950QuestScene.active(player))fighter.attacking=true;/ \&\& player.getRouteEvent()==null)fighter.attacking=true;/' &
wait
