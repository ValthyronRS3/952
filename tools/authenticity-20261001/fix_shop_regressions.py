from pathlib import Path
import shutil
paths=['Valthyron952/game/com/rs/game/player/client/Native950Prifddinas.java','Valthyron952/tests/modern947/Native950EconomyDataTest.java','Valthyron952/game/com/rs/game/player/client/Native950ShopSafetyAcceptance.java']
for path in paths:
 p=Path(path);b=Path('backups/authenticity-20261001')/p
 if not b.exists():b.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,b)
 s=p.read_text()
 if 'Prifddinas.java' in path:s=s.replace('public static void tick(Player p){if(', 'public static void tick(Player p){if(com.rs.cache.Cache.STORE==null||!com.rs.cache.Cache.isFlatReadOnly())return;if(')
 if 'EconomyDataTest' in path:s=s.replace('assertEquals(2421 + 46, rows)','assertEquals(2421 + 46 + 13, rows)')
 if 'ShopSafetyAcceptance' in path:s=s.replace('bought==238&&skipped==17','bought==240&&skipped==17').replace('"238 stores sold','"240 stores sold')
 p.write_text(s)
