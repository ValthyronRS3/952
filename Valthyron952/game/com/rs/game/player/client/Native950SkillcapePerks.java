package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Current skill-owned passive cape effects. Cosmetic/lookalike items and stored perks are not inferred. */
public final class Native950SkillcapePerks {
    private static Object verifiedStore;
    private Native950SkillcapePerks(){}
    static final class Entry {final int item,skill;final String name;Entry(String[] f){item=Integer.parseInt(f[0]);skill=Integer.parseInt(f[1]);name=f[2];}}
    private static final Map<Integer,Entry> ENTRIES=load();
    private static Map<Integer,Entry> load(){
        Map<Integer,Entry> rows=new LinkedHashMap<>();
        try(InputStream raw=Native950SkillcapePerks.class.getResourceAsStream("/native950/skillcape-perks-950.tsv")){
            if(raw==null)throw new IOException("Missing passive cape catalogue");try(BufferedReader in=new BufferedReader(new InputStreamReader(raw,StandardCharsets.UTF_8))){String line;while((line=in.readLine())!=null){if(line.isEmpty()||line.startsWith("#"))continue;String[] f=line.split("\\t");if(f.length!=3)throw new IOException("Invalid cape row");Entry e=new Entry(f);if(rows.put(e.item,e)!=null)throw new IOException("Duplicate cape");}}
        }catch(IOException e){throw new IllegalStateException(e);}if(rows.size()!=72)throw new IllegalStateException("Incomplete passive cape catalogue");return Collections.unmodifiableMap(rows);
    }
    static Collection<Entry> entries(){return ENTRIES.values();}
    public static boolean cooking(Player p){return worn(p,Skills.COOKING);}
    public static boolean agility(Player p){return worn(p,Skills.AGILITY);}
    /** Fletching cape family: "0.75% chance to make extra bolts, arrows, and darts" (Template:Skill cape perks). */
    public static boolean fletching(Player p){return worn(p,Skills.FLETCHING);}
    /** Divination cape family: "boosts a spring's minimum duration by 30 seconds, one time per spring" (Template:Skill cape perks). */
    public static boolean divination(Player p){return worn(p,Skills.DIVINATION);}
    /** Thieving cape family: "automatically notes all Thieving loot from pickpocketing" (Template:Skill cape perks). */
    public static boolean thieving(Player p){return worn(p,Skills.THIEVING);}
    /** Firemaking cape family: "sealed clue scrolls from fire spirits will have their denominators reduced by 75" (Template:Skill cape perks). */
    public static boolean firemaking(Player p){return worn(p,Skills.FIREMAKING);}
    /** Farming cape family: "a 5% chance per action to instantly harvest all remaining resources from a crop ... and notes the harvested crops automatically" (Template:Skill cape perks). */
    public static boolean farming(Player p){return worn(p,Skills.FARMING);}
    /** Farming master cape: "automatically treats Farming patches with supercompost for free" (Template:Skill cape perks). */
    public static boolean farmingMaster(Player p){
        if(!worn(p,Skills.FARMING))return false;Entry e=ENTRIES.get(p.getEquipment().getItem(Equipment.SLOT_CAPE).getId());
        return e!=null&&e.name.contains("master cape");
    }
    /**
     * Crafting cape family: "provides unlimited thread and removes the need for thread when crafting leather or starbloom,
     * and provides a 0.75% chance to cut all gems of the same type in the player's backpack at once" (Template:Skill cape perks).
     */
    public static boolean crafting(Player p){return worn(p,Skills.CRAFTING);}
    /** Runecrafting cape family: "provides an unknown chance to act as an anima stone whilst crafting runes" (Template:Skill cape perks). */
    public static boolean runecrafting(Player p){return worn(p,Skills.RUNECRAFTING);}
    private static boolean worn(Player p,int skill){
        if(p==null||!p.isNative950()||p.getEquipment()==null||p.getSkills()==null)return false;
        Item item=p.getEquipment().getItem(Equipment.SLOT_CAPE);Entry e=item==null?null:ENTRIES.get(item.getId());
        if(e==null||e.skill!=skill||item.getAmount()!=1||!Native950ItemState.supported(item)||!Native950ItemState.capture(item).isEmpty())return false;
        verifyCacheBindings();return Native950EquipmentActions.missingRequirementsFromXp(Native950EquipmentTypes.requirements(Native950CacheItems.definition(e.item)),p.getSkills()::getXp)==null;
    }
    public static synchronized void verifyCacheBindings(){
        if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;if(!Cache.isFlatReadOnly())throw new IllegalStateException("Selected950 cache required");
        try(InputStream in=Native950SkillcapePerks.class.getResourceAsStream("/native950/skillcape-perks-950.properties")){
            if(in==null)throw new IOException("Missing passive cape pins");Properties pins=new Properties();pins.load(in);if(pins.size()!=76)throw new IOException("Incomplete passive cape pins");
            for(String key:pins.stringPropertyNames()){String[] b=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(b[0])].getFile(Integer.parseInt(b[1]),Integer.parseInt(b[2]));if(raw==null)throw new IOException("Missing "+key);StringBuilder hex=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(raw))hex.append(String.format("%02x",v&255));if(!pins.getProperty(key).equals(hex.toString()))throw new IOException("Changed "+key);}
            int cooking=0,agility=0,fletching=0,divination=0,thieving=0,firemaking=0,farming=0,crafting=0,runecrafting=0;
            for(Entry e:ENTRIES.values()){ItemDefinitions d=Native950CacheItems.definition(e.item);Map<Integer,Integer> req=Native950EquipmentTypes.requirements(d);String[] equipment=d.getEquipmentOptions();
                if(!e.name.equals(d.getName())||d.equipSlot!=Equipment.SLOT_CAPE||d.isNoted()||d.isStackable()||d.getCSOpcode(277,-1)!=e.skill||req==null||req.size()!=1||!Integer.valueOf(e.name.contains("master cape")?120:99).equals(req.get(e.skill))||!"Wear".equals(d.inventoryOptions[1])||!"Boost".equals(equipment[3])||!"Emote".equals(equipment[4]))throw new IOException("Changed passive cape identity "+e.item);
                if(e.skill==Skills.COOKING)cooking++;else if(e.skill==Skills.AGILITY)agility++;else if(e.skill==Skills.FLETCHING)fletching++;else if(e.skill==Skills.DIVINATION)divination++;else if(e.skill==Skills.THIEVING)thieving++;else if(e.skill==Skills.FIREMAKING)firemaking++;else if(e.skill==Skills.FARMING)farming++;else if(e.skill==Skills.CRAFTING)crafting++;else if(e.skill==Skills.RUNECRAFTING)runecrafting++;else throw new IOException("Unexpected perk family");}
            if(cooking!=8||agility!=8||fletching!=8||divination!=8||thieving!=8||firemaking!=8||farming!=8||crafting!=8||runecrafting!=8)throw new IOException("Incomplete perk families");
            for(int id:new int[]{10648,10658,10651,10645})if(Native950CacheItems.definition(id).getCSOpcode(277,-1)!=-1||!Native950EquipmentTypes.requirements(Native950CacheItems.definition(id)).isEmpty())throw new IOException("Lookalike identity changed");
        }catch(Exception e){throw new IllegalStateException("Skillcape perk verification failed",e);}verifiedStore=Cache.STORE;
    }
}