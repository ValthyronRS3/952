package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.util.Properties;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;

/** Efficient Crafting and the shared Artificer's Measure buff. Gem custody is character-owned. */
public final class Native950CraftingPerks {
    public static final int TAG=188, SCROLL=31452, MEASURE=50805, BUFF=44879, STACK_VARBIT=48179;
    static final int[] GEMS={1625,1627,1629,1623,1621,1619,1617,1631};
    static final int[][] SAVING={{25545,5000},{25547,4000},{25551,3500},{25549,3000},{6289,3000},{1745,2500},{2505,2000},{2507,1500},{2509,1000},{24374,500}};
    static IntSupplier rolls=()->com.rs.utils.Utils.random(10000);
    static LongSupplier clock=System::currentTimeMillis;
    private static Object verified;
    private static final Object UI=new Object();
    private Native950CraftingPerks() { }
    /** v1: version, learned flag, eight gem counts, stacks, absolute expiry. */
    static final class State {
        boolean valid=true,learned;final int[] gems=new int[8];int stacks;long expiry;
        byte[] encode(){ByteBuffer b=ByteBuffer.allocate(27);b.put((byte)1).put((byte)(learned?1:0));for(int n:gems)b.putShort((short)n);return b.put((byte)stacks).putLong(expiry).array();}
    }
    static State decode(byte[] data){
        State s=new State();if(data==null)return s;
        if(data.length!=27||data[0]!=1||data[1]<0||data[1]>1){s.valid=false;return s;}
        ByteBuffer b=ByteBuffer.wrap(data);b.get();s.learned=b.get()==1;
        for(int i=0;i<8;i++){s.gems[i]=b.getShort()&65535;if(s.gems[i]>100)s.valid=false;}
        s.stacks=b.get()&255;s.expiry=b.getLong();
        if(s.stacks>10||s.expiry<0||(s.stacks==0)!=(s.expiry==0))s.valid=false;return s;
    }
    public static boolean validSaved(byte[] data){return data!=null&&decode(data).valid;}
    static State state(Player p){return decode(p==null?null:Native950FeatureState.stored(p).get(TAG));}
    static void save(Player p,State s){if(!s.valid)throw new IllegalStateException("Invalid Artificer's measure custody");Native950FeatureState.put(p,TAG,s.encode());}
    public static boolean learned(Player p){State s=state(p);return s.valid&&s.learned;}
    public static boolean measure(Player p){Item item=p==null||p.getEquipment()==null?null:p.getEquipment().getItem(Equipment.SLOT_SHIELD);return item!=null&&item.getId()==MEASURE;}
    public static double savingChance(Player p,double chance){return chance*(measure(p)?1.25:1);}
    public static int stacks(Player p){State s=state(p);return s.valid&&s.expiry>clock.getAsLong()?s.stacks:0;}
    public static double experienceBonus(Player p,double base){return base*stacks(p)*0.005;}
    /** Call after successful material delivery, after the current product's experience is awarded. */
    public static void savedMaterial(Player p){
        if(!measure(p))return;State s=state(p);if(!s.valid)return;
        s.stacks=Math.min(10,(s.expiry>clock.getAsLong()?s.stacks:0)+1);s.expiry=clock.getAsLong()+300000;save(p,s);pulse(p);
    }
    /** Client CS11077 reads varbit48179, and CS4252/11073 use its duration varc6826. */
    public static void pulse(Player p){
        if(p==null||!p.isNative950()||!Native950BuffBar.mounted(p))return;
        State s=state(p);int n=s.valid&&s.expiry>clock.getAsLong()?s.stacks:0;
        long[] old=(long[])p.getTemporaryAttributtes().get(UI);
        if(old!=null&&old[0]==n&&old[1]==s.expiry&&((n==0)||Native950BuffBar.shown(p,BUFF)>=0))return;
        verify();Native950BuffBar.verifyCacheBindings();p.getVarsManager().setVarBit(STACK_VARBIT,n);
        p.getRealChannel().write(Native950Packets.varbitSmall(STACK_VARBIT,n));
        if(n==0)Native950BuffBar.clear(p,BUFF);else Native950BuffBar.until(p,BUFF,Native950Abilities.clock(p)+(s.expiry-clock.getAsLong()+599)/600);
        p.getTemporaryAttributtes().put(UI,new long[]{n,s.expiry});
    }
    public static boolean handlesItem(int id,String option){return id==SCROLL&&"Read".equalsIgnoreCase(option);}
    static boolean live(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&p.getNextWorldTile()==null&&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&Native950Skilling.containers(p)!=null;}
    public static boolean read(Player p,int slot){
        if(!live(p))return false;verify();State s=state(p);if(!s.valid)return false;
        if(s.learned){p.sendMessage("You have already unlocked Efficient Crafting.");return false;}
        if(p.getSkills().getLevelForXp(Skills.CRAFTING)<60||p.getSkills().getLevelForXp(Skills.DUNGEONEERING)<60){p.sendMessage("You need level 60 Crafting and Dungeoneering to read this scroll.");return false;}
        Item selected=p.getInventory().getItem(slot);if(selected==null||selected.getId()!=SCROLL)return false;
        byte[] before=Native950FeatureState.stored(p).get(TAG);s.learned=true;byte[] after=s.encode();Native950FeatureState.stored(p).with(TAG,after);
        Native950Containers.EquipmentChange plan=Native950Skilling.containers(p).prepareItemExchange(new int[]{slot},new int[]{SCROLL},new int[]{1},new Item[0]);
        if(!p.getControlerManager().canDeleteInventoryItem(SCROLL,1)||!live(p)||p.getInventory().getItem(slot)!=selected||!java.util.Arrays.equals(before,Native950FeatureState.stored(p).get(TAG))||plan.commit().moved==0)return false;
        Native950FeatureState.put(p,TAG,after);p.sendMessage("The secret is yours! You unlock the ability to save materials when Crafting.");return true;
    }
    static int savingBasis(Native950Production.Recipe r,int id){
        if(r==null||r.skill!=Skills.CRAFTING)return 0;
        if(r.label.startsWith("Weave:"))return 5000;
        for(int[] row:SAVING)if(row[0]==id)return row[1];return 0;
    }
    static int savedInput(Native950Production.Recipe r,Item[] inputs){
        int found=-1;for(Item i:inputs)if(i.getAmount()>=3&&savingBasis(r,i.getId())>0){if(found!=-1)return -1;found=i.getId();}return found;
    }
    static boolean duplicate(Native950Production.Recipe r){
        if(r==null||r.skill!=Skills.CRAFTING||r.produced().length!=1)return false;
        if(r.label.startsWith("Glass:"))return true;
        return r.label.startsWith("Pottery:")&&r.label.contains("urn (unfired)");
    }
    static void completed(Player p,Native950Production.Recipe r,Item[] inputs){
        if(learned(p)){
            int id=savedInput(r,inputs);if(id>0&&rolls.getAsInt()<savingChance(p,savingBasis(r,id))){
                if(Native950Skilling.giveItem(p,id,1)){
                    p.sendFilteredMessage("<col=3cb71e>Your Efficient Crafting trait saves you a material: 1 x "+Native950Production.name(id)+".</col>");savedMaterial(p);
                }
            }
        }
        if(measure(p)&&duplicate(r)&&rolls.getAsInt()<500){
            Item output=r.produced()[0];for(int n=0;n<output.getAmount();n++)Native950CookingBoosts.bankOrDrop(p,output.getId());
            p.sendFilteredMessage("Your artificer's measure creates an extra item and sends it to your bank.");
        }
    }
    public static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Paired950 cache required");
        Properties pins=new Properties();try(InputStream in=Native950CraftingPerks.class.getResourceAsStream("/native950/crafting-perks-950.properties")){
            if(in==null)throw new IOException("Missing Crafting perks bindings");pins.load(in);
            for(String key:pins.stringPropertyNames()){
                String[] bits=key.split("\\.");int id=Integer.parseInt(bits[1]),index=bits[0].equals("item")?19:bits[0].equals("struct")?22:12,shift=index==19?8:index==22?5:0;
                byte[] raw=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));StringBuilder hash=new StringBuilder();if(raw==null)throw new IOException("Missing "+key);
                for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));if(!pins.getProperty(key).equals(hash.toString()))throw new IOException("Changed "+key);
            }
        }catch(Exception bad){throw new IllegalStateException(bad);}
        if(!"Empty".equals(ItemDefinitions.getItemDefinitions(MEASURE).clientScriptData.get(1265))||ItemDefinitions.getItemDefinitions(MEASURE).getCSOpcode(4840,-1)!=1||!"Read".equals(ItemDefinitions.getItemDefinitions(SCROLL).inventoryOptions[0])||!"Artificer's measure".equals(ItemDefinitions.getItemDefinitions(MEASURE).name))throw new IllegalStateException("Changed Crafting perks");
        verified=Cache.STORE;
    }
}