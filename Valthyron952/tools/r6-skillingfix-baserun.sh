#!/bin/bash
# Compile branch regression programs against the 029136b scratch build and run them there.
# Usage: r6-skillingfix-baserun.sh <MainSimpleName> [args...]
source <project>/temp/top50/tools.sh
WT=<project>/temp/top50/wt/r6-skillingfix
B=<project>/temp/top50/out/r6-skillingfix-base
A=$B-acc; mkdir -p $A
name=$1; shift
"$T5_JDK8/javac.exe" -encoding ISO-8859-1 -source 8 -target 8 -nowarn -implicit:none -d "$(cygpath -w $A)" \
  -cp "$(cygpath -w $B);$(cygpath -w $B-src/resources);$T5_CP;$T5_LOMBOK" \
  "$(cygpath -w $WT/game/com/rs/game/player/client/$name.java)" 2>&1 | grep -v "^Note:"
[ ${PIPESTATUS[0]} -eq 0 ] || { echo "COMPILE FAILED against baseline"; exit 2; }
slot="$(t5_acquire)"
(cd "$WT" && "$T5_JDK8/java.exe" -Xmx2g -Dvalthyron.native.verifyCache=true "-Dvalthyron952.data=$(t5_data r6-skillingfix)" \
  -cp "$(cygpath -w $A);$(cygpath -w $B);$(cygpath -w $B-src/resources);$T5_CP" com.rs.game.player.client.$name "$T5_CACHE" "$@")
code=$?
t5_release "$slot"
exit $code
