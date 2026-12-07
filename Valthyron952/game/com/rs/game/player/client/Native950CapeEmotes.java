package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Cape row37 for24 verified ordinary skill families; unlock derives from saved skill levels. */
public final class Native950CapeEmotes {
    static final int ROW=37,UNLOCK=1179;
    private static final Object SENT=new Object();
    private static final Map<Integer,Entry> ENTRIES=load();
    private static final Set<Integer> SKILLS=new TreeSet<>();
    private static Object verifiedStore;
    private Native950CapeEmotes() { }
    static final class Entry {
        final int item,sourceCape,sequence,effect,durationMillis;int skill=-1;
        Entry(String[] f){item=Integer.parseInt(f[0]);sourceCape=Integer.parseInt(f[1]);sequence=Integer.parseInt(f[2]);effect=Integer.parseInt(f[3]);durationMillis=Integer.parseInt(f[4]);}
    }
    static final class Selection {
        final Entry entry;final Item item;
        Selection(Entry entry,Item item){this.entry=entry;this.item=item;}
        boolean current(Player p){return p.getEquipment().getItem(Equipment.SLOT_CAPE)==item&&item.getId()==entry.item
                &&p.getSkills().getLevelForXp(entry.skill)>=99;}
        void play(Player p){p.setNextAnimation(new Animation(entry.sequence));p.setNextGraphics(new Graphics(entry.effect));p.getEmotesManager().setNextEmoteEnd(entry.durationMillis);}
    }
    private static Map<Integer,Entry> load(){
        Map<Integer,Entry> rows=new LinkedHashMap<>();
        try(InputStream raw=Native950CapeEmotes.class.getResourceAsStream("/native950/cape-emotes-950.tsv")){
            if(raw==null)throw new IOException("Missing Cape emote catalog");
            BufferedReader in=new BufferedReader(new InputStreamReader(raw,StandardCharsets.US_ASCII));String line;
            while((line=in.readLine())!=null){if(line.isEmpty()||line.startsWith("#"))continue;String[] f=line.split("\t");
                if(f.length!=5)throw new IOException("Malformed Cape emote row");Entry r=new Entry(f);
                if(r.item<0||r.sequence<0||r.effect<0||r.durationMillis<600||rows.put(r.item,r)!=null)throw new IOException("Invalid Cape emote identity");}
            if(rows.size()!=96)throw new IOException("Incomplete Cape emote catalog");
        }catch(IOException e){throw new IllegalStateException(e);}
        return Collections.unmodifiableMap(rows);
    }
    static Collection<Entry> entries(){verify();return ENTRIES.values();}
    static boolean unlocked(Player p){for(int skill:SKILLS)if(p.getSkills().getLevelForXp(skill)>=99)return true;return false;}
    static void bootstrap(Player p){
        verify();p.getTemporaryAttributtes().remove(SENT);
        p.getRealChannel().write(Native950Packets.interfaceEvents(Native950Emotes.INTERFACE,Native950Emotes.GRID,ROW,ROW,2));
        refresh(p);
    }
    public static void refresh(Player p){
        if(p==null||!p.isNative950()||!p.isActive()||p.hasFinished()||p.getRealChannel()==null||!p.getRealChannel().isActive()
                ||p.getInterfaceManager().getInterfaceParentId(Native950Emotes.INTERFACE)!=((Native950Emotes.ROOT<<16)|Native950Emotes.HOST))return;
        verify();boolean unlocked=unlocked(p);
        if(Boolean.valueOf(unlocked).equals(p.getTemporaryAttributtes().get(SENT)))return;
        p.getVarsManager().setVarBit(UNLOCK,unlocked?1:0);
        p.getRealChannel().write(Native950Packets.varbitSmall(UNLOCK,unlocked?1:0));
        p.getTemporaryAttributtes().put(SENT,unlocked);
    }
    static Selection select(Player p){
        verify();Item item=p.getEquipment().getItem(Equipment.SLOT_CAPE);Entry row=item==null?null:ENTRIES.get(item.getId());
        if(row==null){p.sendMessage("Wear a supported skillcape to perform its Cape emote.");return null;}
        if(p.getSkills().getLevelForXp(row.skill)<99){p.sendMessage("You need level 99 in that cape's skill to perform its emote.");return null;}
        return new Selection(row,item);
    }
    public static synchronized void verify(){
        if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Cape emotes require the paired950 cache");
        Native950HoodedCapes.verifyCacheBindings();Properties pins=new Properties();
        try(InputStream in=Native950CapeEmotes.class.getResourceAsStream("/native950/cape-emotes-950.properties")){
            if(in==null)throw new IOException("Missing Cape emote pins");pins.load(in);
            for(String key:pins.stringPropertyNames()){
                String[] f=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]),Integer.parseInt(f[2]));
                if(raw==null)throw new IOException("Missing Cape emote asset "+key);
                StringBuilder hex=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hex.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hex.toString()))throw new IOException("Changed Cape emote asset "+key);
            }
        }catch(Exception e){throw new IllegalStateException("Cape emote cache verification failed",e);}
        SKILLS.clear();
        for(Entry row:ENTRIES.values()){
            boolean pair=false;for(Native950HoodedCapes.Row r:Native950HoodedCapes.rows())if(r.cape==row.sourceCape&&(row.item==r.cape||row.item==r.hooded)){pair=true;break;}
            if(!pair)throw new IllegalStateException("Cape emote family changed "+row.item);
            ItemDefinitions d=Native950CacheItems.definition(row.item),source=Native950CacheItems.definition(row.sourceCape);
            row.skill=d.getCSOpcode(277,-1);
            if(d.equipSlot!=Equipment.SLOT_CAPE||d.isNoted()||row.skill<0||row.skill>=29||row.skill!=source.getCSOpcode(277,-1))
                throw new IllegalStateException("Invalid Cape emote skill "+row.item);
            if(!Native950CombatStyles.sequence(row.sequence)||!Native950PlayerEffects.isVerifiedGraphic(row.effect))
                throw new IllegalStateException("Unsupported Cape presentation "+row.item);
            SKILLS.add(row.skill);
        }
        VarBitDefinitions bit=VarBitDefinitions.getClientVarpBitDefinitions(UNLOCK);
        if(SKILLS.size()!=24||bit.baseVar!=461||bit.startBit!=8||bit.endBit!=8)throw new IllegalStateException("Changed Cape emote unlock");
        verifiedStore=Cache.STORE;
    }
}
