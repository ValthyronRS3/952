from pathlib import Path
import shutil,re
base=Path.cwd();back=base.parent/'backups/skills-authenticity-20260929/production'
def original(rel):
 p=base/rel;b=back/rel
 if not b.exists():b.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,b)
 return p
def write(p,s):p.write_bytes(s.replace('\r\n','\n').replace('\n','\r\n').encode('latin1'))
p=original(Path('resources/native950/crafting-wikipass-950.tsv'));s=p.read_text(encoding='latin1');assert '21526' not in s
s+='\n# RS3 Wiki Shark\'s tooth necklace, revision37082000 (30 Sep2026): 91 Crafting,170 XP,5 teeth,1 thread,needle. Wiki gives no cadence; ordinary3-tick fallback.\nhand\tCraft\t21526\t-1\t3\t91\t170\t21525:5,1734:1\t1733\t\t\n';write(p,s)
p=original(Path('resources/native950/crafting-wikipass-950.properties'));s=p.read_text(encoding='latin1')
for line in Path('protocol-analysis/production-wiki-20260929/necklace-cache.txt').read_text().splitlines():
 if line.startswith('item.') and not re.search(r'^'+re.escape(line.split('=')[0])+r'=',s,re.M):s+='\n'+line
write(p,s+'\n')
p=original(Path('game/com/rs/game/player/client/Native950Crafting.java'));s=p.read_text(encoding='latin1');assert 'recipes().size()!=725' in s;write(p,s.replace('recipes().size()!=725','recipes().size()!=726'))
p=original(Path('game/com/rs/game/player/client/Native950CraftingSummoningAcceptance.java'));s=p.read_text(encoding='latin1');assert 'crafting.size()==725' in s;write(p,s.replace('crafting.size()==725','crafting.size()==726'))
p=original(Path('game/com/rs/game/player/client/Native950CraftingAction.java'));s=p.read_text(encoding='latin1');before='        remaining--;advanceThread(p);';assert before in s
write(p,s.replace(before,before+'\n        if(use.produced().length>0&&use.produced()[0].getId()==21526)p.sendFilteredMessage("You string the teeth onto a necklace. It looks snazzy.");'))
print('Published necklace recipe and exact Wiki completion message.')
