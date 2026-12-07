from pathlib import Path
import shutil
p=Path('Valthyron952/game/com/rs/game/player/client/Native950HarmonyPillars.java');b=Path('backups/authenticity-20261001')/p;b.parent.mkdir(parents=True,exist_ok=True)
if not b.exists():shutil.copy2(p,b)
s=p.read_text();s=s.replace('static void publish(Player p,Plot[] plots){for(int i=0;', 'static void publish(Player p,Plot[] plots){if(com.rs.cache.Cache.STORE==null||!com.rs.cache.Cache.isFlatReadOnly())return;for(int i=0;');p.write_text(s)
p=Path('Valthyron952/tests/modern947/Native950SkillGuideTest.java');b=Path('backups/authenticity-20261001')/p;b.parent.mkdir(parents=True,exist_ok=True)
if not b.exists():shutil.copy2(p,b)
s=p.read_text().replace('    private int verified;','    private int verified;\n    private String previousVerification;');s=s.replace('    @Before public void setup() {','    @Before public void setup() {\n        // This fixture supplies a fake verifier and no cache; frame projection has its own paired-cache acceptance.\n        previousVerification=System.getProperty(NativeCacheVerification.PROPERTY);\n        System.setProperty(NativeCacheVerification.PROPERTY,"false");');s=s.replace('@After public void cleanup() { channel.finishAndReleaseAll(); }','@After public void cleanup() {\n        channel.finishAndReleaseAll();\n        if(previousVerification==null)System.clearProperty(NativeCacheVerification.PROPERTY);else System.setProperty(NativeCacheVerification.PROPERTY,previousVerification);\n    }');p.write_text(s)
