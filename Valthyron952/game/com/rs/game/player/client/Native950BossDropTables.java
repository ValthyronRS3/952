package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/** Per-boss wiki drop catalogues, with the same grammar and strict pins as the native drop owner. */
final class Native950BossDropTables {
    private static final Map<String,Native950DropTables.Data> DATA=new HashMap<String,Native950DropTables.Data>();
    private static final Map<String,Object> VERIFIED=new HashMap<String,Object>();
    private Native950BossDropTables() { }
    static Native950DropTables.Table table(String key,int npcId,boolean hard) {
        Native950DropTables.Data data=load(key);
        if(data==null){if(hard)return null;Native950DropTables.verifyCacheBindings();return filtered(key,Native950DropTables.table(alias(key,npcId)));}
        verify(key);
        Native950DropTables.Table named=groupFrom(data,hard?"hard:main":"main");
        return filtered(key,named!=null?named:hard?null:data.byNpc.get(npcId));
    }
    static Native950DropTables.Table group(String key,String group,boolean hard) {
        Native950DropTables.Data data=load(key);
        if(data==null){Native950BossKey identity=Native950BossKey.of(key);return !hard&&"main".equals(group)&&identity!=null?table(key,identity.killIds[0],false):null;}
        verify(key);return filtered(key,groupFrom(data,hard?"hard:"+group:group));
    }
    /** Pet tokens have a threshold owner; Royal chitin requires the unimplemented Kili power-quest state. */
    private static boolean retained(String key,Native950DropTables.Row row){return row.itemId!=55571&&!Native950BossPets.token(key,row.itemId);}
    private static Native950DropTables.Table filtered(String key,Native950DropTables.Table source){
        if(source==null)return null;
        Native950DropTables.Table out=new Native950DropTables.Table(source.key,source.page,source.revid,source.timestamp,source.group,source.mainRolls,source.mainScale);
        for(Native950DropTables.Row row:source.always)if(retained(key,row))out.always.add(row);
        for(Native950DropTables.Row row:source.pre)if(retained(key,row))out.pre.add(row);
        for(Native950DropTables.Row row:source.main)if(retained(key,row))out.main.add(row);
        for(Map.Entry<String,java.util.List<Native950DropTables.Row>> group:source.tertiary.entrySet()){
            java.util.List<Native950DropTables.Row> rows=new java.util.ArrayList<Native950DropTables.Row>();for(Native950DropTables.Row row:group.getValue())if(retained(key,row))rows.add(row);
            if(!rows.isEmpty())out.tertiary.put(group.getKey(),rows);
        }
        return out;
    }
    private static int alias(String key,int npc){
        try(InputStream in=Native950BossDropTables.class.getResourceAsStream(Native950BossDataTable.path(key,"drop-aliases.properties"))){
            if(in==null)return npc;Properties aliases=new Properties();aliases.load(in);String target=aliases.getProperty("npc."+npc);if(target==null)return npc;
            int id=Integer.parseInt(target);for(int check:new int[]{npc,id}){byte[] raw=Cache.STORE.getIndexes()[18].getFile(check>>>7,check&127);String pin=aliases.getProperty("pin."+check);if(raw==null||pin==null||!Native950NativeCombatRows.hash(raw).equals(pin))throw new IllegalStateException("Changed boss drop alias "+key+" NPC "+check);}
            return id;
        }catch(IOException failure){throw new IllegalStateException("Cannot read boss drop aliases "+key,failure);}
    }
    private static Native950DropTables.Table groupFrom(Native950DropTables.Data data,String group) {
        Native950DropTables.Table found=null;
        for(Native950DropTables.Table row:data.byKey.values())if(group.equals(row.group)){
            if(found!=null)throw new IllegalStateException("Ambiguous boss drop group "+group);found=row;
        }
        return found;
    }
    private static synchronized Native950DropTables.Data load(String key) {
        if(DATA.containsKey(key))return DATA.get(key);
        String path=Native950BossDataTable.path(key,"drops.tsv");
        try(InputStream in=Native950BossDropTables.class.getResourceAsStream(path)){
            if(in==null){DATA.put(key,null);return null;}
            Native950DropTables.Data data=Native950DropTables.parse(new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8)),false);
            if(data.byKey.isEmpty())throw new IllegalStateException("Empty boss drop catalogue "+key);
            DATA.put(key,data);return data;
        }catch(IOException failure){throw new IllegalStateException("Cannot read boss drops "+key,failure);}
    }
    static synchronized void verify(String key) {
        Native950DropTables.Data data=load(key);
        if(data==null){Native950DropTables.verifyCacheBindings();return;}
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Boss drops require the paired read-only cache");
        if(VERIFIED.get(key)==Cache.STORE)return;
        Properties pins=new Properties();
        try(InputStream in=Native950BossDropTables.class.getResourceAsStream(Native950BossDataTable.path(key,"drops.properties"))){
            if(in==null)throw new IllegalStateException("Missing boss drop pins "+key);pins.load(in);
        }catch(IOException failure){throw new IllegalStateException(failure);}
        for(String binding:pins.stringPropertyNames()){
            String[] parts=binding.split("\\.");
            if(parts.length!=2||!(parts[0].equals("npc")||parts[0].equals("item")))throw new IllegalStateException("Invalid boss drop pin "+binding);
            int id=Integer.parseInt(parts[1]);boolean item=parts[0].equals("item");int shift=item?8:7;
            byte[] raw=Cache.STORE.getIndexes()[item?19:18].getFile(id>>>shift,id&((1<<shift)-1));
            if(raw==null||!Native950NativeCombatRows.hash(raw).equals(pins.getProperty(binding)))throw new IllegalStateException("Changed boss drop pin "+binding);
        }
        for(Native950DropTables.Table table:data.byKey.values())for(Native950DropTables.Row row:table.rows())
            if(row.itemId>0&&pins.getProperty("item."+row.itemId)==null)throw new IllegalStateException("Unpinned boss drop item "+row.itemId);
        for(Integer npc:data.byNpc.keySet())if(pins.getProperty("npc."+npc)==null)throw new IllegalStateException("Unpinned boss drop NPC "+npc);
        VERIFIED.put(key,Cache.STORE);
    }
}