#!/bin/bash
# Compile the 029136b baseline sources (extracted to out/r6-skillingfix-base-src) into out/r6-skillingfix-base.
source <project>/temp/top50/tools.sh
B=<project>/temp/top50/out/r6-skillingfix-base
find $B-src/game $B-src/content $B-src/npc $B-src/core $B-src/network $B-src/api -name "*.java" | sed 's|^/c/|C:/|' > $B-sources.txt
slot="$(t5_acquire)"
"$T5_JDK8/javac.exe" -J-Xmx1400m -encoding ISO-8859-1 -source 8 -target 8 -nowarn -d "$(cygpath -w "$B")" \
  -cp "$(cygpath -w "$B-src/resources");$T5_CP;$T5_LOMBOK" -processorpath "$T5_LOMBOK" @"$(cygpath -w "$B-sources.txt")" 2>&1 | grep -v "^Note:"
code=${PIPESTATUS[0]}
t5_release "$slot"
echo "baseline compile exit=$code"
