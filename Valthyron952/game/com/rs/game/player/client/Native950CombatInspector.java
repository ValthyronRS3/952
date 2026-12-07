package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.player.Player;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Reads the current owners' metadata; never spawns an actor, awards a drop, or certifies rendered fidelity. */
public final class Native950CombatInspector {
    private Native950CombatInspector() { }
    public static String command(Player player,String args){
        String text=args==null?"":args.trim();if(!text.matches("[0-9]{1,7}"))return "Usage: ;;nxt npcinfo <NPC ID>";
        for(String line:npc(Integer.parseInt(text)))player.sendMessage(line);return "NPC inspection complete; runtime target and encounter checks still apply.";
    }
    public static List<String> npc(int id){
        List<String> out=new ArrayList<>();
        if(id<0||id>0x7fffff){out.add("Refused: invalid NPC ID.");return out;}
        if(!Cache.isFlatReadOnly()){out.add("Unavailable: the paired read-only native cache is not open.");return out;}
        try{
            byte[] raw=Cache.STORE.getIndexes()[18].getFile(id>>>7,id&127);
            if(raw==null){out.add("NPC "+id+": missing cache definition.");return out;}
            NPCDefinitions definition=NPCDefinitions.decodeStrict947(id,raw,null);
            out.add("NPC "+id+" "+definition.name+"; cache size="+definition.size+"; definition SHA-256="+Native950QuestPinFile.sha(raw));
            Native950BossKey key=Native950BossKey.forNpc(id);
            if(key!=null){boss(out,key,id);return Collections.unmodifiableList(out);}
            Native950NpcCombatCatalog.Resolution resolution=Native950NpcCombatCatalog.inspectRunningCache(id);
            out.add("Owner: ordinary-creature resolver; "+(resolution.profile==null?"refused: "+resolution.reason:"profile admitted; live target checks still apply"));
            if(resolution.profile!=null)profile(out,resolution.profile);
            Native950DropTables.verifyCacheBindings();Native950DropTables.Table drops=Native950DropTables.table(id);
            drop(out,"Ordinary verified drop table",drops);
        }catch(RuntimeException failure){out.add("Inspection unavailable: "+failure.getClass().getSimpleName()+": "+failure.getMessage());}
        return Collections.unmodifiableList(out);
    }
    private static void boss(List<String> out,Native950BossKey key,int id){
        Native950BossModule module=Native950BossRegistry.module(key.key);
        out.add("Owner: boss module "+key.key+" ("+(module==null?"unavailable":"registered")+"); kill-credit identity="+key.kills(id));
        Native950BossProfiles.Row row=Native950BossProfiles.rows(key.key).get(id);
        if(row==null)out.add("Role: presentation/service form without an authored combat profile; ordinary admission is not substituted.");
        else{
            Native950BossProfiles.verify(key.key);Native950NpcCombatProfile p=Native950BossProfiles.profile(key.key,id);
            out.add("Authored base profile; encounter scaling/phase overrides may differ at runtime. Source="+row.wikiPage+" revision="+row.revid+" form="+row.form);
            out.add("Life points="+row.lifePoints+"; maximum hits in life points [melee,ranged,magic,necro]="+Arrays.toString(row.maxLifePoints)+"; accuracy="+Arrays.toString(row.accuracy));
            profile(out,p);
        }
        String root=Native950BossDataTable.path(key.key,"");
        out.add("Reward custody: "+key.key+" module; pet thresholds, mode/team rolls and reward containers are separate from generic drops.");
        if(resource(root+"drops.tsv")){drop(out,"Boss verified normal drop table",Native950BossDropTables.table(key.key,id,false));}
        else{
            List<String> sources=new ArrayList<>();for(String name:new String[]{"loot.tsv","rare.tsv","rewards.tsv","tables.tsv","mob-drops.tsv","mob-other.tsv"})if(resource(root+name))sources.add(name+" ("+dataRows(root+name)+" data rows)");
            if(sources.isEmpty())drop(out,"Boss resolved drop table",Native950BossDropTables.table(key.key,id,false));
            else out.add("Module reward source files: "+sources+"; row counts are catalogue metadata, not reward probabilities.");
        }
        if(resource(root+"LIMITATIONS.md"))out.add("Declared encounter limits: "+root+"LIMITATIONS.md");
        out.add("Presentation pins and profile admission do not prove rendered acceptance or complete encounter fidelity.");
    }
    private static void profile(List<String> out,Native950NpcCombatProfile p){
        out.add("Profile: reach style="+p.attackStyle+", damage type="+p.damageType+" (0 melee,1 ranged,2 magic,3 Necromancy), size="+p.size+", level="+p.combatLevel+", HP="+p.hp+" engine units (x10 life points), maxHit="+p.maxHit+" engine units");
        out.add("Timing: attack="+p.attackSpeed+", death="+p.deathTicks+", respawn="+p.respawnTicks+" ticks; module-owned lifecycle may override respawn");
        out.add("Presentation: attack/block/death sequences="+p.attackAnim+"/"+p.blockAnim+"/"+p.deathAnim+"; encounter/projectile owners may add separate effects.");
        if(p.attackAnim<0||p.deathAnim<0)out.add("Presentation partial: absent attack/death sequence; this does not certify a visual fallback.");
    }
    private static void drop(List<String> out,String name,Native950DropTables.Table table){out.add(table==null?name+": none resolved; module-specific rewards may still apply.":name+": "+table.key+"; rows="+table.rows().size()+"; source="+table.page+" revision="+table.revid+"; quantities/awards are not executed by inspection.");}
    private static boolean resource(String path){return Native950CombatInspector.class.getResource(path)!=null;}
    private static int dataRows(String path){try(BufferedReader in=new BufferedReader(new InputStreamReader(Native950CombatInspector.class.getResourceAsStream(path),StandardCharsets.UTF_8))){int rows=-1;String line;while((line=in.readLine())!=null)if(!line.trim().isEmpty()&&!line.startsWith("#"))rows++;return Math.max(0,rows);}catch(IOException failure){throw new IllegalStateException("Unreadable reward metadata "+path,failure);}}
}
