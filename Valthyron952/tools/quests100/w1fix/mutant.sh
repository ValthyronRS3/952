#!/bin/bash
# w1fix mutation runner: mutant.sh <label> <MainClass> <mutated source file>...
# Compiles the mutated copies over out/w1fix + out/base into out/w1fix-mut-<label>, runs the program, prints its verdict lines.
source <project>/temp/quests100/tools.sh
label="$1"; main="$2"; shift 2
wt=$(q_wt w1fix); mo=$Q_HOME/out/w1fix-mut-$label; rm -rf "$mo"; mkdir -p "$mo"
files=(); for f in "$@"; do files+=("$(cygpath -w "$f")"); done
"$Q_JDK8/javac.exe" -encoding ISO-8859-1 -source 8 -target 8 -nowarn -implicit:none -d "$(cygpath -w "$mo")" \
  -cp "$(cygpath -w "$Q_HOME/out/w1fix");$(cygpath -w "$(q_base_out)");$(cygpath -w "$wt/resources");$Q_CP;$Q_LOMBOK" -processorpath "$Q_LOMBOK" "${files[@]}" 2>&1 | grep -v "^Note:"
slot=$(q_acquire)
(cd "$wt" && "$Q_JDK8/java.exe" -Xmx2g -Dvalthyron.native.verifyCache=true "-Dvalthyron952.data=$(q_data w1fix)" \
  -cp "$(cygpath -w "$mo");$(cygpath -w "$Q_HOME/out/w1fix");$(cygpath -w "$(q_base_out)");$(cygpath -w "$wt/resources");$Q_CP" "com.rs.game.player.client.$main" "$Q_CACHE") > "$mo.log" 2>&1
code=$?; q_release "$slot"
echo "mutant $label: exit=$code"; grep -m3 -E "^PASS|^FAIL|AssertionError|Exception in thread" "$mo.log" | cut -c1-300
rm -rf "$mo"
