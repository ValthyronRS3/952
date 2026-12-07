package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import com.rs.game.player.actions.invention.InventionData;
import java.util.*;
import java.util.function.BooleanSupplier;

/** T90 manufactured armour: its own 100,000 per-hit charges, independent of the charge pack.
 * Wiki Module:Augmented degrade36913911 and Equipment degradation37183869. The finite
 * contracts exclude masterwork, refined anima, elite repair patches and unreviewed dyed items. */
final class Native950InternalArmour {
    static final int MAX=100000;
    private static final int[][] ROWS={{36519,30008,4},{36521,30011,7},{36523,28611,4},
            {36525,28614,7},{36527,29857,4},{36529,29860,7}};
    private static Object verified;
    private static final Object KEY=new Object();
    private static final class Runtime {final Object channel;long tick;final Map<UUID,Long> paid=new HashMap<>();
        Runtime(Player p){channel=p.getRealChannel();}}
    private Native950InternalArmour(){}
    private static int[] row(int id){for(int[] r:ROWS)if(id==r[0]||id==r[0]+1)return r;return null;}
    static boolean supported(int id){return row(id)!=null;}
    static int chargedId(int id){int[] r=row(id);return r==null?-1:r[0];}
    static boolean valid(Item item){
        if(item==null||item.getAmount()!=1||!supported(item.getId())||!Native950ItemState.supported(item))return false;
        verify();int[] r=row(item.getId());InventionData inv=item.getInventionData();ChargesData d=item.getChargesData();
        return inv!=null&&inv.getOriginalItemId()==r[1]&&Native950InventionItems.validGizmos(item)
                &&d!=null&&d.getOrignalId()==r[0]&&d.getWornId()==r[0]&&d.getBrokenId()==r[0]+1
                &&d.getMaxCharges()==MAX&&d.getChargesLeft()>=0&&d.getChargesLeft()<=MAX
                &&(item.getId()==r[0]||d.getChargesLeft()==0);
    }
    static boolean active(Item item){return valid(item)&&item.getId()==chargedId(item.getId())
            &&(item.getChargesData().getChargesLeft()>0||item.getInventionData().getXp()<40120);}
    static boolean depleted(Item item){return valid(item)&&item.getChargesData().getChargesLeft()==0;}
    static int used(Item item){return valid(item)?MAX-item.getChargesData().getChargesLeft():-1;}
    static Item product(int id,int quantity){
        Item item=new Item(id,quantity);int[] r=row(id);if(r==null)return item;
        if(quantity!=1||id!=r[0])throw new IllegalArgumentException("Invalid internally charged product");
        verify();InventionData data=new InventionData(0);data.setOriginalItemId(r[1]);item.setInventionData(data);
        item.setChargesData(new ChargesData(r[0],r[0],r[0]+1,MAX));return item;
    }
    static List<Native950Invention.Recipe> recipes(){
        verify();List<Native950Invention.Recipe> out=new ArrayList<>();
        for(int[] r:ROWS)out.add(new Native950Invention.Recipe(r[0],1,16,5,70,
                new int[Native950Invention.MATERIAL_SLOTS],new Item[]{new Item(r[1]),new Item(36725),new Item(36390,36)},new Item[0],100,-1,0));
        return out;
    }
    private static Runtime runtime(Player p){Object old=p.getTemporaryAttributtes().get(KEY);
        if(old instanceof Runtime&&((Runtime)old).channel==p.getRealChannel())return (Runtime)old;
        Runtime made=new Runtime(p);p.getTemporaryAttributtes().put(KEY,made);return made;}
    static void tick(Player p){if(p==null||!p.isNative950())return;Runtime r=runtime(p);r.tick++;r.paid.clear();refresh(p);}
    static void close(Player p){if(p!=null)p.getTemporaryAttributtes().remove(KEY);}
    /** One charge for all hits in one tick. Call only admitted personal hits or the initial bleed action. */
    static void hit(Player p){
        if(p==null||!p.isNative950()||!p.isActive()||p.hasFinished()||p.getRealChannel()==null||!p.getRealChannel().isActive())return;
        Runtime r=runtime(p);for(Item item:p.getEquipment().getItems().getItems()){
            if(!valid(item)||!active(item)||item.getChargesData().getChargesLeft()==0)continue;
            UUID id=Native950ItemState.capture(item).instanceId();if(r.paid.containsKey(id))continue;
            item.getChargesData().setChargesLeft(item.getChargesData().getChargesLeft()-1);r.paid.put(id,r.tick);
        }refresh(p);
    }
    /** The charged ID remains usable during the documented zero-charge level-10 grace period. */
    static void refresh(Player p){
        boolean changed=false;for(int slot=0;slot<p.getEquipment().getItems().getSize();slot++){
            Item item=p.getEquipment().getItem(slot);if(expire(item)){p.getEquipment().refresh(slot);changed=true;}
        }
        for(int slot=0;slot<28;slot++)if(expire(p.getInventory().getItem(slot)))p.getInventory().refresh(slot);
        if(changed){Native950MeleeGear.refreshLifeBonus(p);p.getAppearence().generateAppearenceData();
            p.sendMessage("Your augmented armour has run out of charges. Combine it with another augmented piece to restore it.");}
    }
    private static boolean expire(Item item){
        if(!valid(item)||item.getId()!=chargedId(item.getId())||item.getChargesData().getChargesLeft()>0||item.getInventionData().getXp()<40120)return false;
        item.setId(item.getId()+1);return true;
    }
    static boolean handlesUse(int a,int b){return supported(a)&&supported(b)&&chargedId(a)==chargedId(b);}
    static void use(Player p,int a,int aId,int b,int bId){
        if(!Native950InventionItems.ready(p)||a<0||a>=28||b<0||b>=28||a==b||!handlesUse(aId,bId))return;
        Item first=p.getInventory().getItem(a),second=p.getInventory().getItem(b);
        if(!valid(first)||!valid(second)||first.getId()!=aId||second.getId()!=bId)return;
        if(first.getInventionData().getGizmosCount()>0&&second.getInventionData().getGizmosCount()>0){p.sendMessage("Only one of the pieces may have gizmos installed.");return;}
        Native950ItemState one=Native950ItemState.capture(first),two=Native950ItemState.capture(second);
        BooleanSupplier claim=()->p.getInventory().getItem(a)==first&&p.getInventory().getItem(b)==second
                &&Native950ItemState.supported(first)&&Native950ItemState.supported(second)
                &&one.equals(Native950ItemState.capture(first))&&two.equals(Native950ItemState.capture(second));
        Native950InventionConfirmUi.open(p,a,b,"Combine charges",
                "Combine these two pieces into one? The installed gizmos and the greater item XP are retained. Any charges above 100,000 are lost.","COMBINE",
                claim,current->combine(p,a,b,current));
    }
    static boolean combine(Player p,int a,int b,BooleanSupplier claim){
        if(a<0||a>=28||b<0||b>=28||a==b||!claim.getAsBoolean())return false;
        Item first=p.getInventory().getItem(a),second=p.getInventory().getItem(b);
        if(!valid(first)||!valid(second)||!handlesUse(first.getId(),second.getId())
                ||first.getInventionData().getGizmosCount()>0&&second.getInventionData().getGizmosCount()>0)return false;
        Item output=Native950ItemState.copy(first.getInventionData().getGizmosCount()>0?first:second);
        int charge=Math.min(MAX,first.getChargesData().getChargesLeft()+second.getChargesData().getChargesLeft());
        if(charge==0)return false; // Empty items must not recreate the charged-ID grace period.
        double xp=Math.max(first.getInventionData().getXp(),second.getInventionData().getXp());
        output.setId(chargedId(output.getId())+(charge==0&&xp>=40120?1:0));output.getChargesData().setChargesLeft(charge);output.getInventionData().setXp(xp);
        if(!Native950InventionItems.exchange(p,new int[]{a,b},new int[]{first.getId(),second.getId()},new int[]{1,1},new Item[]{output},claim))return false;
        p.getInventory().refresh();p.sendMessage("You combine the armour's charges, retaining its gizmos and the greater item experience.");return true;
    }
    static synchronized void verify(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Internal armour requires the paired cache");
        if(verified==Cache.STORE)return;
        Native950QuestPinFile.verify("/native950/internal-armour-combat-950.properties");
        for(int[] r:ROWS){ItemDefinitions c=Native950CacheItems.definition(r[0]),u=Native950CacheItems.definition(r[0]+1),b=Native950CacheItems.definition(r[1]);
            if(c==null||u==null||b==null||c.equipSlot!=r[2]||u.equipSlot!=r[2]||c.getCSOpcode(5524,0)!=2||u.getCSOpcode(5524,0)!=2
                    ||c.getCSOpcode(5525,0)!=r[1]||u.getCSOpcode(5525,0)!=r[1]||b.getCSOpcode(7226,0)!=r[0]
                    ||c.getCSOpcode(5772,0)!=1||u.getCSOpcode(5772,0)!=1||c.getCSOpcode(3385,0)!=MAX||u.getCSOpcode(3385,0)!=MAX
                    ||c.getCSOpcode(3382,0)!=r[0]+1||u.getCSOpcode(5527,0)!=r[0]||u.getCSOpcode(3793,0)!=1
                    ||c.getCSOpcode(2640,0)!=27||c.getCSOpcode(2645,0)!=16||c.getCSOpcode(2646,0)!=70||c.getCSOpcode(2647,0)!=1
                    ||c.getCSOpcode(2655,0)!=r[1]||c.getCSOpcode(2656,0)!=36725||c.getCSOpcode(2657,0)!=36390
                    ||c.getCSOpcode(2665,0)!=1||c.getCSOpcode(2666,0)!=1||c.getCSOpcode(2667,0)!=36
                    ||c.getCSOpcode(2697,0)!=1000||c.getCSOpcode(5446,0)!=5||Native950EquipmentTypes.resolve(r[0])==null)
                throw new IllegalStateException("Changed internal armour contract "+r[0]);
        }verified=Cache.STORE;
    }
}
