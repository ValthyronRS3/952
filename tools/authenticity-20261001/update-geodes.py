from pathlib import Path
import sys,hashlib,shutil
sys.dont_write_bytecode=True;sys.path.insert(0,str(Path('tools').resolve()));import cache950 as c
root=Path.cwd();base=root/'Valthyron952';backup=root/'backups/authenticity-20261001/Valthyron952'
def backed(rel):
 p=base/rel;b=backup/rel
 if not b.exists():b.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,b)
 return p
dragon=[11335,1149,3140,4087,4585,11732,24365,1187,7158,31377,3204,1249,1377,25776,14484,25555,1305,25740,1434,25689,4587,25758,29534,29537]
p=backed('resources/native950/mining-geodes-950.tsv');lines=[l for l in p.read_text().splitlines() if l and not l.startswith(('#','44818'))]
rows=[(18778,1,1,2400),(44819,1,1,2400),(42009,1,1,2376),(42010,1,1,24),(28547,1,1,2400),(44813,25,75,2400),(44814,10,30,2400),(44815,10,30,2400),(57174,10,30,2400),(32262,100,300,2400),(45985,1,10,2400),(45986,1,1,2400),(31867,25,50,2400),(42954,5,15,2160),(6571,1,1,240)]+[(id,1,1,100) for id in dragon]
assert sum(r[3] for r in rows)==33600
p.write_text('# Metamorphic geode wiki revision37173150: fourteen equal main categories, nested 1% master, 10% onyx, 24 equal dragon items.\n# Fragment28547 resolves to the next missing fragment. Strange/golden rocks await the host statue system.\n# geodeItem\trewardItem\tminQty\tmaxQty\tweight\n'+'\n'.join(lines)+'\n'+''.join('44818\t'+'\t'.join(map(str,r))+'\n' for r in rows))
p=backed('resources/native950/mining-fourthpass-950.properties');s=p.read_text();keys={l.split('=')[0] for l in s.splitlines() if '=' in l}
for id in sorted({r[0] for r in rows}|{28548,28549,45984}):
 if 'item.'+str(id) not in keys:s+='\nitem.'+str(id)+'='+hashlib.sha256(c.archive(19,id>>8)[id&255]).hexdigest()
p.write_text(s+'\n')
for rel in ['game/com/rs/game/player/client/Native950Geodes.java','game/com/rs/game/player/client/Native950MiningBoosts.java','game/com/rs/game/player/client/Native950MiningFourthPassAcceptance.java','game/com/rs/game/player/client/Native950MagicUtility.java','game/com/rs/game/player/client/Native950BankExtras.java']:backed(rel)
p=base/'game/com/rs/game/player/client/Native950MiningBoosts.java';s=p.read_text();old=next(l for l in s.splitlines() if 'public static int metamorphicPercent' in l);s=s.replace(old,'    public static double metamorphicPercent(Player p) { return 1D + 0.5D * Native950SerenSpirit.luckTier(p); } // Wiki Luck: tiers0..4 give1%,1.5%,2%,2.5%,3%.');p.write_text(s)
p=base/'game/com/rs/game/player/client/Native950MagicUtility.java';s=p.read_text();s=s.replace('if (definition == null || !definition.loaded) return 0;','if (definition == null || !definition.loaded) return 0;\n        if(itemId==44819)return high?1000000:666666; // First Age coin37156172; cache has obsolete value1m.');s=s.replace('if (itemId == COINS) return false;','if (itemId == COINS) return false;\n        if(itemId==44819)return Native950MiningData.verifiedItem(itemId);');p.write_text(s)
p=base/'game/com/rs/game/player/client/Native950BankExtras.java';s=p.read_text();key='        if (deposit) {';s=s.replace(key,key+'\n            if(op==8&&Native950MiningData.isGeode(a.itemId())){Item selected=a.slot()>=0&&a.slot()<28?player.getInventory().getItem(a.slot()):null;\n                if(selected!=null&&selected.getId()==a.itemId()&&!changedInventorySlots.contains(a.slot()))Native950Geodes.open(player,a.slot(),a.itemId(),available);refresh.run();return true;}');p.write_text(s)
print('Metamorphic rows',len(rows),'weight',sum(r[3] for r in rows))
