package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import java.io.*;
import java.util.*;

/** Bounded, optional ability progression inside the existing atomic character checkpoint. */
public final class Native950AbilityUnlocks {
    public static final int TAG=32;
    private static final int VERSION=1,MAX_UNLOCKS=96,MAX_COUNTERS=16;
    private Native950AbilityUnlocks(){}
    private static final class Data { final Set<String> flags=new TreeSet<String>(); final Map<String,Long> counters=new TreeMap<String,Long>(); }
    private static String key(String key){if(key==null||!key.matches("[a-z][a-z0-9_]{0,63}"))throw new IllegalArgumentException("Invalid ability progress key");return key;}
    private static Data read(Player p){return decode(p==null?null:Native950FeatureState.stored(p).get(TAG));}
    private static Data decode(byte[] bytes){Data d=new Data();if(bytes==null)return d;
        try{DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes));if(in.readUnsignedByte()!=VERSION)return d;
            int count=in.readUnsignedByte();if(count>MAX_UNLOCKS)return d;
            for(int i=0;i<count;i++)if(!d.flags.add(key(in.readUTF())))throw new IOException("Duplicate unlock");
            count=in.readUnsignedByte();if(count>MAX_COUNTERS)throw new IOException("Too many counters");
            for(int i=0;i<count;i++){String k=key(in.readUTF());long v=in.readLong();if(v<0||d.counters.put(k,v)!=null)throw new IOException("Invalid counter");}
            if(in.available()!=0)throw new IOException("Trailing progress");return d;
        }catch(IOException|IllegalArgumentException corrupt){return new Data();}}
    private static byte[] encode(Data d){if(d.flags.size()>MAX_UNLOCKS||d.counters.size()>MAX_COUNTERS)throw new IllegalArgumentException("Ability progress capacity exceeded");
        try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);out.writeByte(VERSION);out.writeByte(d.flags.size());
            for(String flag:d.flags)out.writeUTF(flag);out.writeByte(d.counters.size());for(Map.Entry<String,Long> e:d.counters.entrySet()){out.writeUTF(e.getKey());out.writeLong(e.getValue());}out.close();return bytes.toByteArray();
        }catch(IOException impossible){throw new AssertionError(impossible);}}
    public static boolean has(Player p,String name){return read(p).flags.contains(key(name));}
    public static boolean grant(Player p,String name){Data d=read(p);if(!d.flags.add(key(name)))return false;Native950FeatureState.put(p,TAG,encode(d));return true;}
    public static long counter(Player p,String name){Long n=read(p).counters.get(key(name));return n==null?0:n;}
    public static void setCounter(Player p,String name,long value){if(value<0)throw new IllegalArgumentException("Negative ability counter");Data d=read(p);if(value==0)d.counters.remove(key(name));else d.counters.put(key(name),value);Native950FeatureState.put(p,TAG,encode(d));}
    private static final Map<Integer,String[]> CODEX=new LinkedHashMap<Integer,String[]>();
    static {
        CODEX.put(43389,new String[]{"greater_fury"});CODEX.put(43391,new String[]{"greater_flurry"});CODEX.put(43393,new String[]{"greater_barge"});
        CODEX.put(51094,new String[]{"greater_ricochet"});CODEX.put(51096,new String[]{"greater_chain"});CODEX.put(51843,new String[]{"greater_concentrated_blast"});
        CODEX.put(52530,new String[]{"magma_tempest"});CODEX.put(53444,new String[]{"chaos_roar"});
        CODEX.put(53446,new String[]{"greater_deaths_swiftness","deaths_swiftness"});CODEX.put(53450,new String[]{"greater_deaths_swiftness","deaths_swiftness"});
        CODEX.put(53448,new String[]{"greater_sunshine","sunshine"});CODEX.put(53451,new String[]{"greater_sunshine","sunshine"});
        CODEX.put(54725,new String[]{"greater_sonic_wave"});CODEX.put(35151,new String[]{"corruption_shot"});CODEX.put(35152,new String[]{"corruption_blast"});
        CODEX.put(31379,new String[]{"shadow_tendrils","smoke_tendrils","ice_asylum"});CODEX.put(48338,new String[]{"golden_touch"});
        CODEX.put(47926,new String[]{"double_surge"});CODEX.put(47927,new String[]{"double_surge"});CODEX.put(47929,new String[]{"double_escape"});CODEX.put(47930,new String[]{"double_escape"});
        CODEX.put(56068,new String[]{"necro_lord_of_bones"});
        CODEX.put(63964,new String[]{"sanguine_offering"});
        CODEX.put(53363,new String[]{"enchantment_of_flames"});CODEX.put(53365,new String[]{"enchantment_of_agony"});CODEX.put(53367,new String[]{"enchantment_of_dread"});
        CODEX.put(53369,new String[]{"enchantment_of_metaphysics"});CODEX.put(53371,new String[]{"enchantment_of_shadows"});
        CODEX.put(53373,new String[]{"enchantment_of_heroism"});
        CODEX.put(51098,new String[]{"divert"});CODEX.put(48339,new String[]{"limitless"});CODEX.put(48341,new String[]{"ingenuity"});
        CODEX.put(35150,new String[]{"storm_shards"});
        CODEX.put(35153,new String[]{"onslaught"});
        CODEX.put(37630,new String[]{"reprisal"});
    }
    private static boolean enchantment(int id){return id==53363||id==53365||id==53367||id==53369||id==53371||id==53373;}
    public static boolean handlesItem(int id,String option){return enchantment(id)?"Imbue".equalsIgnoreCase(option):(id==35148||CODEX.containsKey(id))&&("Read".equalsIgnoreCase(option)||"Unlock".equalsIgnoreCase(option));}
    public static void read(Player p,int slot,int id){
        if(id==37630){Native950Reprisal.verify();Native950AbilityUnlockBindings.verify();}
        if(id==35153||id==35148)Native950Onslaught.verify();
        if(id==53373)Native950CombatRings.verify();
        if(id==53369||id==53371)Native950RangedMagicEquipment.verify();
        if(id==63964||id==48341||id==35150||id==35148||enchantment(id))Native950AbilityUnlockBindings.verify();
        if(enchantment(id)){p.getDialogueManager().startDialogue(new Enchantment(slot,id));return;}
        if(id==35148){p.getDialogueManager().startDialogue(new Mazcab(slot));return;}String[] keys=CODEX.get(id);if(keys!=null)consume(p,slot,id,keys);
    }
    private static boolean consume(Player p,int slot,int id,String[] keys){Data d=read(p);boolean added=false;for(String k:keys)added|=d.flags.add(key(k));
        if(!added){p.sendMessage("You have already unlocked that ability.");return false;}
        byte[] encoded=encode(d); // Prove the whole record fits before consuming the codex.
        Native950FeatureState prepared=Native950FeatureState.stored(p).with(TAG,encoded);
        if(!Native950Skilling.exchangeSlot(p,slot,id,1,new Item[0]))return false;
        prepared.commit(p);refresh(p);
        for(String key:keys)if("double_surge".equals(key)||"double_escape".equals(key))Native950LeaguesGlobal.doubleMovement(p);
        p.sendMessage(enchantment(id)?"You unlock the power of the enchantment permanently.":"You study the codex and unlock "+keys[0].replace('_',' ')+".");return true;
    }
    public static void refresh(Player p){if(p==null||p.getRealChannel()==null||!p.getRealChannel().isActive())return;Native950AbilityUnlockBindings.refresh(p);}
    public static String command(Player p,String[] args){
        if(args.length==1&&"unlockall".equals(args[0])){
            for(String[] flags:CODEX.values())for(String flag:flags)grant(p,flag);
            grant(p,"natural_instinct");grant(p,"sacrifice");grant(p,"transfigure");grant(p,"devotion");grant(p,"bladed_dive");grant(p,"sunshine");grant(p,"deaths_swiftness");
            for(Native950NecromancyAbilityExpansion.Talent t:Native950NecromancyAbilityExpansion.TALENTS)grant(p,"necro_talent_"+t.key);
            refresh(p);return "All implemented ability unlocks granted to this test character. Skill levels, equipment and resources are still required.";
        }
        return "Registered abilities: "+Native950AbilityBook.all().size()+". Use ;;nxt abilities unlockall for explicit local testing; ;;nxt bar <slot> <ability> places an ability on your bar.";
    }
    /** The Wiki transcript's item warning and Yes/No choice; the original slot is revalidated on Yes. */
    private static final class Enchantment extends Dialogue {
        final int slot,id;Object owner;int page;
        Enchantment(int slot,int id){this.slot=slot;this.id=id;}
        @Override public void start(){
            owner=player.getRealChannel();boolean learned=has(player,CODEX.get(id)[0]);page=learned?-1:0;
            Native950QuestPresentation.itemDialogue(player,id,learned?"You have already unlocked the power of this enchantment.":"This will unlock the power of the enchantment permanently, consuming the item.");
        }
        @Override public void run(int face,int component){
            if(player.getRealChannel()!=owner||player.getDialogueManager().getDialogue()!=this)return;
            if(face==1189&&page<=0){if(page<0){end();return;}page=1;sendOptionsDialogue("Unlock the Enchantment?","Yes","No");return;}
            if(page!=1||face!=1188)return;
            if(component==OPTION_1)consume(player,slot,id,CODEX.get(id));
            if(component==OPTION_1||component==OPTION_2)end();
        }
        @Override public void finish(){}
    }
    private static final class Mazcab extends Dialogue {
        final int slot;Object owner;Mazcab(int slot){this.slot=slot;}
        @Override public void start(){owner=player.getRealChannel();sendOptionsDialogue("Choose an ability", "Corruption Shot", "Corruption Blast", "Storm Shards and Shatter", "Onslaught", "Cancel");}
        @Override public void run(int face,int component){if(player.getRealChannel()!=owner||player.getDialogueManager().getDialogue()!=this||face!=1188)return;
            if(component==OPTION_1)consume(player,slot,35148,new String[]{"corruption_shot"});else if(component==OPTION_2)consume(player,slot,35148,new String[]{"corruption_blast"});else if(component==OPTION_3)consume(player,slot,35148,new String[]{"storm_shards"});else if(component==OPTION_4)consume(player,slot,35148,new String[]{"onslaught"});end();}
        @Override public void finish(){}
    }
}
