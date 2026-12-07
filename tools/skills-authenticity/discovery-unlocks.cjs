const fs=require('fs'),path=require('path');
const root=path.resolve(__dirname,'../..');
function edit(rel,change){const file=path.join(root,rel),backup=path.join(root,'backups/skills-authenticity-20260929/root',rel);if(!fs.existsSync(backup)){fs.mkdirSync(path.dirname(backup),{recursive:true});fs.copyFileSync(file,backup);}const old=fs.readFileSync(file,'latin1'),next=change(old);fs.writeFileSync(file,next,'latin1');}
edit('Valthyron952/game/com/rs/game/player/client/Native950ArchaeologyDevices.java',s=>{
 const marker='    /** The Guild shop blueprint also discovers';const start=s.indexOf(marker);if(start<0)throw Error('Old screener unlock missing');
 return s.slice(0,start)+`    /** A Guild purchase unlocks the project; the player must still discover it at the workbench. */\r\n    static void discoverBlueprint(Player p) {\r\n        Native950InventionUnlocks.publish(p);\r\n        p.sendMessage("You can now discover the auto-screener v1.080 at an inventor's workbench.");\r\n    }\r\n}\r\n`;
});
edit('Valthyron952/game/com/rs/game/player/client/Native950ArchaeologyPass2Acceptance.java',s=>s.replace('Native950ArchaeologyGuild.unlock(f.p, screener) && Native950InventionDiscovery.discoveredId(f.p, 152), "Guild blueprint discovers Invention blueprint 152 (auto-screener)"','Native950ArchaeologyGuild.unlock(f.p, screener) && Native950InventionUnlocks.unlocked(f.p, 152) && !Native950InventionDiscovery.discoveredId(f.p, 152), "Guild purchase unlocks auto-screener project without bypassing discovery"'));
edit('Valthyron952/game/com/rs/game/player/client/Native950InventionBlueprintItems.java',s=>s.replace('if (blueprintId == 146)', 'if (!Native950InventionUnlocks.unlocked(p, blueprintId)) return false;\r\n        if (blueprintId == 146)'));
