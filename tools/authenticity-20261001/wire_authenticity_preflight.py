from pathlib import Path
import shutil
root=Path('Valthyron952/game/com/rs')
p=root/'game/player/client/Native950RunePouches.java';s=p.read_text().replace('    static void verify(){','    public static void verifyCacheBindings(){verify();Native950RunePouchTooltip.verify();}\n    static void verify(){');p.write_text(s)
p=root/'game/player/client/Native950Nexus.java';s=p.read_text().replace('    static void verify() {','    public static void verify() {');p.write_text(s)
p=root/'tools/modern/Native950CachePreflight.java';b=Path('backups/authenticity-20261001')/p
if not b.exists():b.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,b)
s=p.read_text().replace('        com.rs.game.player.client.Native950Dyes.verify();','        com.rs.game.player.client.Native950Dyes.verify();\n        com.rs.game.player.client.Native950RunePouches.verifyCacheBindings();\n        com.rs.game.player.client.Native950Nexus.verify();');p.write_text(s)
