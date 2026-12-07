const fs=require('fs'),path=require('path');
const root=path.resolve(__dirname,'../..'),base='Valthyron952/game/com/rs/game/player/client/';
function edit(name,fn){const rel=base+name+'.java',p=path.join(root,rel),backup=path.join(root,'backups/skills-authenticity-20260929/root',rel);if(!fs.existsSync(backup)){fs.mkdirSync(path.dirname(backup),{recursive:true});fs.copyFileSync(p,backup);}const raw=fs.readFileSync(p,'latin1'),crlf=raw.includes('\r\n');let s=fn(raw.replace(/\r\n/g,'\n'));fs.writeFileSync(p,crlf?s.replace(/\n/g,'\r\n'):s,'latin1');}
function replace(s,a,b){if(!s.includes(a))throw new Error('Missing anchor: '+a.slice(0,100));return s.replace(a,b);}
edit('Native950InventionDiscovery',s=>{
 const begin=s.indexOf('    public static void openList('),end=s.indexOf('    // ------------------------------------------------------------------ the optimisation board',begin);
 s=s.slice(0,begin)+`    public static void openList(Player p, WorldObject station) {
        Native950InventionDiscoveryUi.open(p, station);
    }

    /** All 159 native projects share the same level, prerequisite and earned-unlock checks. */
    static String nativeRefusal(Player p, WorldObject station, int index) {
        if (p == null || !Native950Invention.reach(p, station)) return "Stand beside the inventor's workbench to discover a blueprint.";
        String why = Native950Invention.requirement(p); if (why != null) return why;
        Native950InventionBlueprints.Blueprint b = Native950InventionBlueprints.byIndex(index);
        if (b == null) return "That blueprint is not available.";
        if (discovered(p, index)) return "You have already discovered that blueprint.";
        if (p.getSkills().getLevel(Skills.INVENTION) < b.level) return "You need Invention level " + b.level + " to discover that.";
        if (Native950InventionBlueprintItems.locked(p, b.id)) return "Study the blueprint item to unlock this discovery project.";
        if (Native950InventionTechTree.locked(p, b.id)) return "Unlock this project at a technology noticeboard first.";
        if (isResearchRow(index) && Native950InventionResearch.tier(p) != index - Native950InventionBlueprints.JUNK_FIRST)
            return "Discover the previous junk reduction blueprint first.";
        if (b.prerequisiteId >= 0 && !discoveredId(p, b.prerequisiteId)) return "Discover the prerequisite blueprint first.";
        return null;
    }

    /** Commit a solved native board once. Junk research keeps its existing canonical saved tier. */
    static double completeNative(Player p, WorldObject station, int index, int quality) {
        if (quality < 0 || quality >= OPTIMISATION_COUNT || nativeRefusal(p, station, index) != null) return -1;
        Native950InventionBlueprints.Blueprint b = Native950InventionBlueprints.byIndex(index);
        if (isResearchRow(index)) Native950InventionResearch.restore(p, index - Native950InventionBlueprints.JUNK_FIRST + 1);
        else stored(p)[index] = true;
        p.getTemporaryAttributtes().remove(PROJECT);
        double awarded = p.getSkills().addXp(Skills.INVENTION, xp(b, quality));
        p.sendMessage("Blueprint discovered: " + b.name + " (" + Native950InventionBlueprints.OPTIMISATION_NAME[quality] + ").");
        return awarded;
    }
    private static final int OPTIMISATION_COUNT = 6;

`+s.slice(end);
 s=replace(s,'        String why = refusal(p, station, index);\n        if (why != null) { p.sendMessage(why); return; }\n        final Native950InventionBlueprints.Blueprint b =',
 `        if (Native950InventionScreens.live(p)) {
            if (Native950InventionDiscoveryUi.open(p, station)) Native950InventionDiscoveryUi.choose(p, Native950InventionDiscoveryUi.view(p), index);
            return;
        }
        String why = refusal(p, station, index);
        if (why != null) { p.sendMessage(why); return; }
        final Native950InventionBlueprints.Blueprint b =`);
 return s;
});
edit('Native950InventionScreens',s=>{
 s=replace(s,'        Native950InventionMachineUi.close(p);','        Native950InventionDiscoveryUi.close(p);\n        Native950InventionMachineUi.close(p);');
 s=replace(s,'return Native950InventionGizmoBagUi.handle(p,a)', 'return Native950InventionDiscoveryUi.handle(p,a) || Native950InventionGizmoBagUi.handle(p,a)');
 s=replace(s,'return Native950InventionGizmoUi.drag(p, a);','return Native950InventionDiscoveryUi.drag(p,a) || Native950InventionGizmoUi.drag(p, a);');
 s=replace(s,'        Native950InventionSiphonUi.tick(p);','        Native950InventionDiscoveryUi.tick(p);\n        Native950InventionSiphonUi.tick(p);');return s;
});
edit('Native950Interactions',s=>replace(s,'        else if(Native950Invention.accepts(object,pendingSkillOption))productionMenu.openChoices("Invention workbench",Native950Invention.choices(player,object));',
`        else if(Native950Invention.accepts(object,pendingSkillOption)){
            if("Discover".equals(object.getDefinitions().options[pendingSkillOption-1]))Native950InventionDiscoveryUi.open(player,object);
            else productionMenu.openChoices("Invention workbench",Native950Invention.choices(player,object));
        }`));
console.log('Discovery native routing and backend published; manufacture routing awaits its native adapter.');
