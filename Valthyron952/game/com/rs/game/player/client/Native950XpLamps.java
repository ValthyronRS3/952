package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.utils.Utils;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Ordinary XP lamps through the current cache's authored skill-selection screen.
 * Selection is client local; script6043 creates a pause actor whose child is the skill enum.
 * Reward identity, skill eligibility and the exact consumed item remain server-owned.
 */
public final class Native950XpLamps {
    public static final int INTERFACE=1263,ROOT=1477,HOST=736,WRAPPER=733;
    private static final Object STATE=new Object();
    private static final int[] COMPONENTS={14,26,20,16,32,38,44,36,48,46,30,42,40,24,18,28,22,34,52,54,50,58,56,60,62,64,66,68,69};
    private static final int[] CODES={1,5,2,6,3,7,4,16,18,19,15,17,11,14,13,9,8,10,20,21,12,23,22,24,25,26,27,28,29};
    static final class Lamp {
        final int id,skill,size;final String name;
        Lamp(String[] row){id=Integer.parseInt(row[0]);skill=Integer.parseInt(row[1]);size=Integer.parseInt(row[2]);name=row[3];}
    }
    private static final Map<Integer,Lamp> LAMPS=loadLamps();
    private static final double[] BASE=loadXp();
    private static Object verifiedStore;
    private static final class State {
        final int slot,id,amount;final Item selected;final long opened;
        State(Player p,int slot){this.slot=slot;selected=p.getInventory().getItem(slot);id=selected.getId();amount=selected.getAmount();opened=Utils.currentTimeMillis();}
    }
    private Native950XpLamps(){}
    static Collection<Lamp> lamps(){return LAMPS.values();}
    private static BufferedReader reader(String resource)throws IOException {
        InputStream in=Native950XpLamps.class.getResourceAsStream("/native950/"+resource);
        if(in==null)throw new IOException("Missing lamp data: "+resource);
        return new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8));
    }
    private static Map<Integer,Lamp> loadLamps(){
        Map<Integer,Lamp> out=new LinkedHashMap<>();
        try(BufferedReader in=reader("xp-lamps-950.tsv")){
            String line;while((line=in.readLine())!=null){if(line.isEmpty()||line.startsWith("#"))continue;
                String[] row=line.split("\t");if(row.length!=4)throw new IOException("Invalid lamp row");Lamp lamp=new Lamp(row);
                if(lamp.skill< -1||lamp.skill>=29||lamp.size<0||lamp.size>3||out.put(lamp.id,lamp)!=null)throw new IOException("Invalid lamp identity");}
            if(out.size()!=125)throw new IOException("Incomplete lamp catalogue");
        }catch(IOException e){throw new IllegalStateException(e);}return Collections.unmodifiableMap(out);
    }
    private static double[] loadXp(){
        double[] out=new double[120];int count=0;
        try(BufferedReader in=reader("xp-lamp-base-950.tsv")){
            String line;while((line=in.readLine())!=null){if(line.isEmpty()||line.startsWith("#"))continue;String[] row=line.split("\t");
                if(row.length!=2||Integer.parseInt(row[0])!=count+1||count==120)throw new IOException("Invalid XP table");
                double value=Double.parseDouble(row[1]);if(!Double.isFinite(value)||value<=0||(count>0&&value<=out[count-1]))throw new IOException("Invalid XP value");out[count++]=value;}
            if(count!=120)throw new IOException("Incomplete lamp curve");
        }catch(IOException e){throw new IllegalStateException(e);}return out;
    }
    public static boolean handles(int id,String option){return LAMPS.containsKey(id)&&"Rub".equalsIgnoreCase(option);}
    private static boolean ordinary(Item item){return item!=null&&item.getCharges()==0&&item.getAttributes()==null&&item.getInventionData()==null;}
    private static boolean available(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&!p.closeInterfaceLocked;}
    private static boolean exact(Player p,State s){Item item=p.getInventory().getItem(s.slot);return item==s.selected&&item.getId()==s.id&&item.getAmount()==s.amount&&s.amount==1&&ordinary(item);}
    public static boolean isOpen(Player p){return p!=null&&p.getTemporaryAttributtes().get(STATE) instanceof State&&p.getInterfaceManager().getInterfaceParentId(INTERFACE)==((ROOT<<16)|HOST);}
    public static boolean open(Player p,int slot,int id){
        if(!available(p)||slot<0||slot>=28||!LAMPS.containsKey(id))return false;
        Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=id||item.getAmount()!=1||!ordinary(item)){p.sendMessage("That lamp has changed or carries unsupported item data.");return false;}
        verify();State state=new State(p,slot);p.getTemporaryAttributtes().put(STATE,state);
        p.getRealChannel().write(Native950Packets.runClientScript(11145,560,382,0,0,(ROOT<<16)|WRAPPER));
        p.getRealChannel().write(Native950Packets.runClientScript(11145,560,366,0,0,(ROOT<<16)|HOST));
        p.getRealChannel().write(Native950Packets.openSub(ROOT,HOST,INTERFACE,false));p.getInterfaceManager().registerNativeOpen(INTERFACE,ROOT,HOST);
        p.getRealChannel().write(Native950Packets.hideInterface(ROOT,WRAPPER,false));
        for(int component:COMPONENTS)p.getRealChannel().write(Native950Packets.interfaceEvents(INTERFACE,component,-1,-1,2));
        // Only script6043's dynamically selected child can confirm. Child0 has no skill.
        p.getRealChannel().write(Native950Packets.interfaceEvents(INTERFACE,74,1,29,1));
        p.getRealChannel().write(Native950Packets.interfaceEvents(INTERFACE,82,-1,-1,1));
        p.getRealChannel().write(Native950Packets.interfaceEvents(INTERFACE,91,-1,-1,2));
        Lamp lamp=LAMPS.get(id);publish(p,lamp,lamp.skill);
        p.getRealChannel().write(Native950Packets.runClientScript(1364));return true;
    }
    private static void publish(Player p,Lamp lamp,int skill){
        String question=lamp.skill<0?"Choose a skill for this XP lamp.":"This lamp grants "+Skills.SKILL_NAME[lamp.skill]+" XP.";
        if(lamp.id==32282||lamp.id==32284||lamp.id==32823)question="This lamp grants 50,000 " + Skills.SKILL_NAME[lamp.skill] + " XP.";
        if(lamp.id>=43254&&lamp.id<=43257)question="This lamp grants "+(int)reward(lamp,1)+" Agility XP.";
        p.getRealChannel().write(Native950Packets.runClientScript(785,1,1,lamp.id,skill<0?0:CODES[skill],question));
    }
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){
        if(Native950DndSkillChoice.handle(p,a))return true; // BIG8P2 dnd: D&D reward items share this skill screen
        if(a.interfaceId()!=INTERFACE)return false;
        if(!isOpen(p)||a.option()!=1||a.slot()!=-1||a.itemId()!=-1)return true;
        if(a.componentId()==91){close(p);return true;}
        if(!available(p)){close(p);return true;}
        State state=(State)p.getTemporaryAttributtes().get(STATE);if(!exact(p,state)){close(p);return true;}
        Lamp lamp=LAMPS.get(state.id);
        for(int skill=0;skill<COMPONENTS.length;skill++)if(COMPONENTS[skill]==a.componentId()){
            if(lamp.skill>=0&&lamp.skill!=skill){publish(p,lamp,lamp.skill);p.sendMessage("This lamp is specific to "+Skills.SKILL_NAME[lamp.skill]+".");}
            return true;
        }return true;
    }
    public static boolean handle(Player p,Native950Actions.DialogueClickAction a){
        if(Native950DndSkillChoice.handle(p,a))return true; // BIG8P2 dnd: D&D reward items share this skill screen
        if(a.interfaceId()!=INTERFACE)return false;
        if(!isOpen(p))return true;
        if(a.componentId()==82&&a.slot()==-1){close(p);return true;}
        if(a.componentId()!=74)return true;
        int skill=-1;for(int i=0;i<CODES.length;i++)if(CODES[i]==a.slot())skill=i;
        if(skill<0)return true;
        State state=(State)p.getTemporaryAttributtes().get(STATE);Lamp lamp=LAMPS.get(state.id);
        if(!available(p)||!exact(p,state)){close(p);return true;}
        if(lamp.skill>=0&&lamp.skill!=skill){p.sendMessage("That lamp cannot grant XP in this skill.");return true;}
        if(p.isXpLocked()){p.sendMessage("Unlock your experience gains before using a lamp.");return true;}
        if(skill==Skills.INVENTION&&!Native950InventionTutorial.mayGainXp(p)){p.sendMessage("Complete Doc's Invention tutorial before using an Invention XP lamp.");return true;}
        if(skill==Skills.INVENTION&&Native950Invention.requirement(p)!=null){p.sendMessage(Native950Invention.requirement(p));return true;}
        if(p.getSkills().getXp(skill)>=Skills.MAXIMUM_EXP){p.sendMessage("You already have the maximum XP in this skill.");return true;}
        if(!p.getControlerManager().processButtonClick(INTERFACE,74,a.slot(),-1,PacketRepository.ACTION_BUTTON1_PACKET)||!available(p)||!exact(p,state))return true;
        if(!p.getControlerManager().canDeleteInventoryItem(state.id,1)||!available(p)||!exact(p,state)||p.isXpLocked()
                ||p.getSkills().getXp(skill)>=Skills.MAXIMUM_EXP||(skill==Skills.INVENTION&&(!Native950InventionTutorial.mayGainXp(p)||Native950Invention.requirement(p)!=null)))return true;
        if(!isOpen(p)||p.getTemporaryAttributtes().get(STATE)!=state)return true;
        double xp=lamp.skill<0?reward(skill,p.getSkills().getLevelForXp(skill),lamp.size):reward(lamp,p.getSkills().getLevelForXp(skill));
        Native950Containers containers=Native950Skilling.containers(p);
        if(containers==null||!containers.exchangeSlot(state.slot,state.selected,state.id,state.amount,1,new Item[0]))return true;
        // Remove modal ownership before rewarding: duplicate/reentrant confirmation cannot spend another lamp.
        close(p);double awarded=p.getSkills().addNative950RewardXp(skill,xp);
        p.sendMessage(String.format(Locale.ROOT,"You receive %.1f %s XP from the lamp.",awarded,Skills.SKILL_NAME[skill]));return true;
    }
    static double reward(Lamp lamp,int level){
        if(lamp.id==32282||lamp.id==32284||lamp.id==32823)return 50000;
        if(lamp.id>=43254&&lamp.id<=43257)return Native950AgilityArena.XP_OFFERS[lamp.id-43254][1];
        if(lamp.id==37829||lamp.id==37830){
            level=Math.max(1,Math.min(level,lamp.id==37830?99:120));
            return Math.floor(BASE[level-1]*30.0+1e-6)/10.0;
        }
        return reward(lamp.skill,level,lamp.size);
    }
    static double reward(int skill,int level,int size){
        if(skill<0||skill>=29||level<1||size<0||size>3)throw new IllegalArgumentException("Invalid lamp reward");
        level=Math.min(level,Math.min(120,Skills.getLevelCap(skill)));
        return Math.floor(BASE[level-1]*(1<<size)*(skill==Skills.INVENTION?0.5:1.0)*10.0+1e-6)/10.0;
    }
    public static void closeModal(Player p){Native950DndSkillChoice.closeModal(p); /* BIG8P2 dnd */ if(isOpen(p)&&Utils.currentTimeMillis()-((State)p.getTemporaryAttributtes().get(STATE)).opened>=1500)close(p);}
    public static void close(Player p){
        if(p==null)return;boolean owned=isOpen(p);p.getTemporaryAttributtes().remove(STATE);if(!owned)return;
        p.getInterfaceManager().unregisterNativeOpen(INTERFACE);if(p.getRealChannel()==null)return;
        p.getRealChannel().write(Native950Packets.closeSub(ROOT,HOST));p.getRealChannel().write(Native950Packets.hideInterface(ROOT,WRAPPER,true));
        p.getRealChannel().write(Native950Packets.runClientScript(8389));p.getRealChannel().write(Native950Packets.runClientScript(1364));
    }
    public static synchronized void verify(){
        if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Lamps require paired cache");
        Properties pins=new Properties();
        try(InputStream in=Native950XpLamps.class.getResourceAsStream("/native950/xp-lamps-950.properties")){
            if(in==null)throw new IOException("Missing lamp pins");pins.load(in);
            for(String key:pins.stringPropertyNames()){String[] k=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(k[0])].getFile(Integer.parseInt(k[1]),Integer.parseInt(k[2]));
                if(raw==null)throw new IOException("Missing lamp asset "+key);StringBuilder hex=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hex.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hex.toString()))throw new IOException("Changed lamp asset "+key);}
            for(Lamp lamp:LAMPS.values()){ItemDefinitions d=ItemDefinitions.getItemDefinitions(lamp.id);
                int skill=d.clientScriptData.get(2272) instanceof Integer?(Integer)d.clientScriptData.get(2272):-1;
                int size=d.clientScriptData.get(2273) instanceof Integer?(Integer)d.clientScriptData.get(2273):0;
                if(lamp.id>=43254&&lamp.id<=43257){
                    if(!Integer.valueOf(1).equals(d.clientScriptData.get(1397))||lamp.skill!=Skills.AGILITY||lamp.size!=lamp.id-43254)throw new IOException("Changed Arena lamp");
                    skill=lamp.skill;size=lamp.size;
                }
                if(lamp.id==32282||lamp.id==32284||lamp.id==32823){
                    if(!Integer.valueOf(500000).equals(d.clientScriptData.get(58))||!Integer.valueOf(lamp.skill).equals(d.clientScriptData.get(4242))||!Integer.valueOf(1).equals(d.clientScriptData.get(1397))||!Integer.valueOf(1).equals(d.clientScriptData.get(59))||lamp.skill!=(lamp.id==32282?Skills.FARMING:lamp.id==32284?Skills.SMITHING:Skills.DIVINATION)||lamp.size!=0)throw new IOException("Changed Prifddinas lamp");
                    skill=lamp.skill;size=lamp.size;
                }
                if(lamp.id==37829||lamp.id==37830){
                    if(!Integer.valueOf(lamp.id==37829?18:21).equals(d.clientScriptData.get(4242)))throw new IOException("Changed Hunter shop lamp skill");
                    skill=lamp.skill;size=lamp.size;
                }
                if(skill!=lamp.skill||size!=lamp.size||!lamp.name.equals(d.name)||!"Rub".equals(d.inventoryOptions[0])||d.isNoted()||d.isStackable())throw new IOException("Changed lamp "+lamp.id);}
        }catch(Exception e){throw new IllegalStateException("XP lamp verification failed",e);}verifiedStore=Cache.STORE;
    }
}
