package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Reversible ordinary skillcape hooding. Every admitted identity is paired-cache pinned.
 * Max/completionist, retro and inverted variants have separate menus and are not inferred.
 */
public final class Native950HoodedCapes {
    static final class Row {
        final int hood,cape,hooded;final String[] pins;
        Row(String[] cells){hood=Integer.parseInt(cells[0]);cape=Integer.parseInt(cells[1]);hooded=Integer.parseInt(cells[2]);pins=Arrays.copyOfRange(cells,3,6);}
    }
    private static final List<Row> ROWS=load();
    private static volatile boolean verified;
    private Native950HoodedCapes(){}
    static List<Row> rows(){return ROWS;}
    private static List<Row> load(){
        List<Row> rows=new ArrayList<>();Set<Integer> capes=new HashSet<>(),hooded=new HashSet<>();
        try(InputStream raw=Native950HoodedCapes.class.getResourceAsStream("/native950/hooded-capes-950.tsv")) {
            if(raw==null)throw new IOException("Missing hooded cape table");
            BufferedReader in=new BufferedReader(new InputStreamReader(raw,StandardCharsets.US_ASCII));String line;
            while((line=in.readLine())!=null){if(line.isEmpty()||line.startsWith("#"))continue;String[] cells=line.split("\t");
                if(cells.length!=7)throw new IOException("Invalid hooded cape row");Row row=new Row(cells);
                if(!capes.add(row.cape)||!hooded.add(row.hooded))throw new IOException("Duplicate cape mapping");rows.add(row);}
            if(rows.size()!=58)throw new IOException("Incomplete ordinary cape table");
        }catch(IOException e){throw new IllegalStateException(e);}
        return Collections.unmodifiableList(rows);
    }
    private static Row pair(int a,int b){for(Row r:ROWS)if(a==r.hood&&b==r.cape||b==r.hood&&a==r.cape)return r;return null;}
    private static Row hooded(int id){for(Row r:ROWS)if(r.hooded==id)return r;return null;}
    public static boolean handlesPair(int a,int b){return pair(a,b)!=null;}
    public static boolean handles(int id,String option){return hooded(id)!=null&&("Detach".equalsIgnoreCase(option)||"Detach hood".equalsIgnoreCase(option));}
    public static boolean attach(Player p,int aSlot,int aId,int bSlot,int bId){
        Row row=pair(aId,bId);if(row==null||!mayAct(p))return false;verifyCacheBindings();
        boolean done=Native950Skilling.exchangePair(p,aSlot,aId,bSlot,bId,new Item[]{new Item(row.hooded,1)});
        p.sendMessage(done?"You attach the hood to your cape.":"Both selected items must be ordinary, unchanged items in your backpack.");return done;
    }
    public static boolean detach(Player p,int slot,int id,String option){
        if(!handles(id,option)||!mayAct(p))return false;verifyCacheBindings();Row row=hooded(id);
        boolean done=Native950Skilling.exchangeSlot(p,slot,id,1,new Item[]{new Item(row.cape,1),new Item(row.hood,1)});
        p.sendMessage(done?"You detach the hood from your cape.":"You need one free backpack slot and an unchanged, unmodified cape.");return done;
    }
    private static boolean mayAct(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked();}
    public static synchronized void verifyCacheBindings(){
        if(verified)return;if(!Cache.isFlatReadOnly())throw new IllegalStateException("Hooding requires the paired cache");
        Set<Integer> skills=new HashSet<>();
        try{
            for(Row row:ROWS){int[] ids={row.hood,row.cape,row.hooded};ItemDefinitions[] d=new ItemDefinitions[3];
                for(int i=0;i<3;i++){byte[] raw=Cache.STORE.getIndexes()[19].getFile(ids[i]>>>8,ids[i]&255);
                    if(raw==null)throw new IOException("Missing cape "+ids[i]);StringBuilder hash=new StringBuilder();
                    for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                    if(!row.pins[i].equals(hash.toString()))throw new IOException("Cape identity drift "+ids[i]);
                    d[i]=ItemDefinitions.getItemDefinitions(ids[i]);
                    if(d[i].isNoted()||d[i].isStackable()||d[i].equipSlot!=(i==0?0:1))throw new IOException("Nonordinary cape "+ids[i]);}
                Object skill=d[0].clientScriptData.get(277);
                if(!(skill instanceof Integer)||!skill.equals(d[1].clientScriptData.get(277))||!skill.equals(d[2].clientScriptData.get(277)))
                    throw new IOException("Cape skill mismatch "+row.cape);
                if(!d[2].getName().equalsIgnoreCase("Hooded "+d[1].getName())||!handles(row.hooded,d[2].inventoryOptions[2]))
                    throw new IOException("Cape name/menu mismatch "+row.hooded);
                skills.add((Integer)skill);
            }
            if(skills.size()!=29)throw new IOException("Missing skill families");
        }catch(Exception e){throw new IllegalStateException("Hooded cape verification failed",e);}
        verified=true;
    }
}
