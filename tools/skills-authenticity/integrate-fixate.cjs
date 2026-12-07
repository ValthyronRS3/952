const fs = require('fs');
const base = 'Valthyron952/game/com/rs/game/player/client/';
function edit(file, pairs) {
  let s = fs.readFileSync(base + file, 'latin1');
  for (let [from, to] of pairs) {
    if (!s.includes(from)) throw Error(file + ': missing ' + from.slice(0, 100));
    s = s.replace(from, to);
  }
  fs.writeFileSync(base + file, s, 'latin1');
}
edit('Native950Archaeology.java', [
 ['artefactId=roll(site.artefacts,weights,total,com.rs.utils.Utils.random(Math.max(1,total)));', 'artefactId=Native950ArchaeologyFixate.preferred(p,site);\r\n    if(artefactId<0)artefactId=roll(site.artefacts,weights,total,com.rs.utils.Utils.random(Math.max(1,total)));'],
 ['if(artefact){recordArtefact(p,artefactId);', 'if(artefact){Native950ArchaeologyFixate.discovered(p,artefactId);recordArtefact(p,artefactId);'],
 ['for(int id:ids){Native950ItemCatalog.Entry e=Native950ArchaeologyAssets.itemEntry(id);if(e!=null)out.add(e);}', 'for(int id:ids){Native950ItemCatalog.Entry e=Native950ArchaeologyAssets.itemEntry(id);if(e!=null)out.add(e);}\r\n  if(Cache.STORE!=null)out.add(Native950ArchaeologyFixate.tokenEntry());']
]);
edit('Native950ArchaeologyItems.java', [
 ['if (option == null) return false;', 'if (option == null) return false;\r\n        if (Native950ArchaeologyFixate.handlesItem(itemId, option)) return true;'],
 ['if (p == null || !handles(itemId, option)) return false;', 'if (p == null || !handles(itemId, option)) return false;\r\n        if (Native950ArchaeologyFixate.handlesItem(itemId, option)) return Native950ArchaeologyFixate.redeem(p, slot, option);']
]);
edit('Native950ArchaeologyUi.java', [
 ['varbit(p, Native950ArchaeologyResearchData.WRITING_VARBIT,', 'Native950ArchaeologyFixate.sync(p);\r\n        varbit(p, Native950ArchaeologyResearchData.WRITING_VARBIT,']
]);
edit('Native950SpellTargets.java', [
 ['            slot = end + 1;\r\n        }\r\n    }', '            slot = end + 1;\r\n        }\r\n        Native950ArchaeologyFixate.arm(p, face, grid);\r\n    }'],
 ['if (Native950MagicBooks.click(p, face, grid, slot, structure, 1)) return;', 'if (Native950ArchaeologyFixate.click(p, face, grid, slot, structure, 1)) return;\r\n        if (Native950MagicBooks.click(p, face, grid, slot, structure, 1)) return;'],
 ['public static boolean object(Player p, Native950Actions.ItemOnObjectAction a) {', 'public static boolean object(Player p, Native950Actions.ItemOnObjectAction a) {\r\n        if (Native950ArchaeologyFixate.target(p, a)) return true;']
]);
edit('Native950PowersUi.java', [
 ['int structure=RS3ClientScriptMap.getMap(6740).getIntValue(a.slot());', 'int structure=RS3ClientScriptMap.getMap(6740).getIntValue(a.slot());\r\n            if(Native950ArchaeologyFixate.click(p,r[1],r[2],a.slot(),structure,a.option()))return true;']
]);
const offense = 'Native950OffensiveAbilities.java';
const backup = 'backups/skills-authenticity-20260929/root/' + base + offense;
fs.mkdirSync(require('path').dirname(backup), {recursive:true});
if (!fs.existsSync(backup)) fs.copyFileSync(base + offense, backup);
edit(offense, [
 ['if(a.componentId()!=PAGE_GRID[page]||a.option()!=1||a.itemId()!=-1)return true;', 'if(a.componentId()!=PAGE_GRID[page]||a.itemId()!=-1)return true;\r\n        if(page==3&&a.slot()==Native950ArchaeologyFixate.ROW&&(a.option()==1||a.option()==2)){\r\n            Native950ArchaeologyFixate.click(p,a.interfaceId(),a.componentId(),a.slot(),Native950ArchaeologyFixate.SPELL,a.option());return true;\r\n        }\r\n        if(a.option()!=1)return true;']
]);
console.log('Fixate gameplay, items and native spell surfaces integrated.');
