package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

/** Exact-tile stand-down of custom placements and deferred minigame bosses (DECISIONS addendum 1). */
final class Native950BSysStanding implements Native950BossModule {
    static final String TABLE="/native950/bosses/standing-950.tsv";
    static final String PINS="/native950/bosses/standing-950.properties";
    private static final List<Entry> ENTRIES=load();
    private static final class Entry {
        final Native950BossStanding.Row row; final String name;
        Entry(Native950BossStanding.Row row,String name){this.row=row;this.name=name;}
    }
    public String key(){return Native950BossStanding.SYSTEM_OWNER;}
    public List<Native950BossStanding.Row> standing(){
        List<Native950BossStanding.Row> rows=new ArrayList<Native950BossStanding.Row>();
        for(Entry entry:ENTRIES)rows.add(entry.row);
        return Collections.unmodifiableList(rows);
    }
    public void verifyCacheBindings(){
        if(Cache.STORE==null || !Cache.isFlatReadOnly())throw new IllegalStateException("Standing table requires the paired read-only 950 cache");
        Properties pins=new Properties();
        try(InputStream in=Native950BSysStanding.class.getResourceAsStream(PINS)){
            if(in==null)throw new IllegalStateException("Missing standing pins");pins.load(in);
        }catch(java.io.IOException failure){throw new IllegalStateException(failure);}
        for(Entry entry:ENTRIES){
            int id=entry.row.npcId;
            byte[] raw=Cache.STORE.getIndexes()[18].getFile(id>>>7,id&127);
            if(raw==null || !Native950NativeCombatRows.hash(raw).equals(pins.getProperty("npc."+id))
                    || !entry.name.equals(NPCDefinitions.getNPCDefinitions(id).name))
                throw new IllegalStateException("Changed standing identity "+id+" "+entry.name);
        }
        Native950BossQuestGates.verify();
    }
    private static List<Entry> load(){
        List<Entry> out=new ArrayList<Entry>();
        java.util.Set<String> seen=new java.util.HashSet<String>();
        try(InputStream in=Native950BSysStanding.class.getResourceAsStream(TABLE)){
            if(in==null)throw new IllegalStateException("Missing standing table");
            BufferedReader reader=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8));
            for(String line;(line=reader.readLine())!=null;){
                if(line.isEmpty()||line.startsWith("#"))continue;
                String[] cells=line.split("\t",-1);
                if(cells.length!=8 || cells[5].isEmpty() || !cells[7].startsWith("https://runescape.wiki/"))throw new IllegalStateException("Invalid standing row: "+line);
                Native950BossStanding.Row row=new Native950BossStanding.Row(Integer.parseInt(cells[0]),Integer.parseInt(cells[1]),Integer.parseInt(cells[2]),Integer.parseInt(cells[3]),Native950BossStanding.Action.valueOf(cells[4]),Native950BossStanding.SYSTEM_OWNER,cells[6]+" "+cells[7]);
                if(!seen.add(row.npcId+":"+row.x+":"+row.y+":"+row.plane))throw new IllegalStateException("Duplicate standing tile: "+line);
                out.add(new Entry(row,cells[5]));
            }
        }catch(java.io.IOException failure){throw new IllegalStateException(failure);}
        return Collections.unmodifiableList(out);
    }
}