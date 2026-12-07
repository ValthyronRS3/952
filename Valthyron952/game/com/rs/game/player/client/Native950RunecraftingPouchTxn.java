package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Equipment;
import com.rs.game.player.TemporaryAttributes.Key;
import java.nio.ByteBuffer;
import java.util.*;

/** Exact physical pouch and essence custody, including the one filled massive pouch. */
final class Native950RunecraftingPouchTxn {
    static final int TAG=194, FRESH=24204, USED=24205, CHARGES=756;
    final Player p;
    final int[] before, after;
    final Native950FeatureState features;
    Native950FeatureState nextFeatures;
    final Object controller, channel;
    final WorldTile origin;
    final Map<Integer,Integer> debit=new LinkedHashMap<>();
    final List<Item> output=new ArrayList<>();
    boolean valid=true, crumbled;
    Native950RunecraftingPouchTxn(Player p) {
        this.p=p;before=Native950RunecraftingPouches.snapshot(p);after=before.clone();
        features=Native950FeatureState.stored(p);nextFeatures=features;
        controller=p.getControlerManager().getControler();channel=p.getRealChannel();origin=new WorldTile(p);
    }
    static boolean massive(int id){return id==FRESH||id==USED;}
    static int charges(Item item) {
        if(item==null||!massive(item.getId())||item.getInventionData()!=null||item.getChargesData()!=null||!Native950ItemState.supported(item))return -1;
        if(item.getId()==FRESH)return item.getCharges()==0&&Native950ItemState.capture(item).isEmpty()?CHARGES:-1;
        if(item.getAmount()!=1||item.getCharges()<0||item.getCharges()>CHARGES+1)return -1;
        return item.getCharges()==0?CHARGES:item.getCharges()-1;
    }
    static UUID uuid(Item item){Object key=item==null||item.getAttributes()==null?null:item.getAttributes().get(Key.ITEM_UUID);return key instanceof UUID?(UUID)key:null;}
    static Item active(Item source,int charges){
        Item item=source.getId()==FRESH?new Item(USED):Native950ItemState.copy(source);
        item.setCharges(charges+1);item.generateUUID();return item;
    }
    static boolean validSaved(byte[] raw){return raw!=null&&raw.length==17&&raw[0]==1;}
    static UUID owner(Player p){byte[] raw=Native950FeatureState.stored(p).get(TAG);if(!validSaved(raw))return null;ByteBuffer b=ByteBuffer.wrap(raw);b.get();return new UUID(b.getLong(),b.getLong());}
    static byte[] ownerBytes(Item item){UUID id=uuid(item);if(id==null)throw new IllegalArgumentException("Missing massive pouch identity");return ByteBuffer.allocate(17).put((byte)1).putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits()).array();}
    static boolean readable(Player p){byte[] raw=Native950FeatureState.stored(p).get(TAG);return raw==null||validSaved(raw);}
    /** Historical saves had shared contents and no instance identity; migrate only an unambiguous owner. */
    static Item legacyOwner(Player p) {
        Item found=null;
        for(Item item:p.getInventory().items.getItems())if(item!=null&&massive(item.getId())){if(found!=null)return null;found=item;}
        for(Item item:p.getBank().bankTabs[0])if(item!=null&&item.getAmount()>0&&item.getId()==USED){if(found!=null)return null;found=item;}
        return found;
    }
    static boolean usedOwned(Player p){for(Item item:p.getInventory().items.getItems())if(item!=null&&item.getId()==USED)return true;for(Item item:p.getBank().bankTabs[0])if(item!=null&&item.getAmount()>0&&item.getId()==USED)return true;return false;}
    static double outfitProtection(Player p){
        int[] slots={Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_HANDS,Equipment.SLOT_FEET};
        boolean infinity=true;for(int i=0;i<5;i++){Item item=p.getEquipment().getItem(slots[i]);if(item==null||item.getId()!=32357+i)infinity=false;}
        if(infinity)return .5;
        for(int base:new int[]{32342,32347,32352}){boolean matched=true;for(int i=0;i<5;i++){Item item=p.getEquipment().getItem(slots[i]);if(item==null||(item.getId()!=base+i&&item.getId()!=32357+i))matched=false;}if(matched)return .25;}
        return 0;
    }
    /** The outfit roll is per essence. Independent Catalyst prevention retains the massive pouch's documented residual decay. */
    static int chargedEssence(Player p,int amount){return fillCharges(p,amount,Integer.MAX_VALUE)[1];}
    /** Accept each essence only while durability remains; protected essence consumes capacity but no charge. */
    static int[] fillCharges(Player p,int amount,int availableCharges){
        if(amount<=0||availableCharges<=0)return new int[]{0,0};
        if(Native950ArchaeologyRelics.pouchProtector(p))return new int[]{amount,0};
        double outfit=outfitProtection(p);Item off=p.getEquipment().getItem(Equipment.SLOT_SHIELD);boolean catalyst=off!=null&&(off.getId()==39436||off.getId()==39437);
        int moved=0,charged=0;Native950BossRandom random=Native950BossRandom.live();
        while(moved<amount&&charged<availableCharges){boolean saved=outfit>0&&random.chance(outfit);if(!saved&&catalyst)saved=random.chance(.5);if(!saved)charged++;moved++;}
        return new int[]{moved,charged};
    }
    static boolean ownsContents(Player p,Item item){
        if(item==null||!massive(item.getId())||charges(item)<0||!readable(p))return false;
        UUID owner=owner(p);return owner==null?legacyOwner(p)==item:owner.equals(uuid(item));
    }
    static int filledSlot(Player p){for(int i=0;i<28;i++)if(ownsContents(p,p.getInventory().getItem(i)))return i;return -1;}
    void bindOwner(Item item){try{nextFeatures=nextFeatures.with(TAG,item==null?null:ownerBytes(item));}catch(IllegalArgumentException full){valid=false;}}
    boolean debit(int slot,int amount){
        Item item=slot<0||slot>=28?null:p.getInventory().getItem(slot);
        int total=debit.getOrDefault(slot,0)+amount;
        if(item==null||amount<1||total>item.getAmount()){valid=false;return false;}
        debit.put(slot,total);return true;
    }
    boolean costs(Item[] items){
        for(Item cost:items){if(cost==null||cost.getAmount()<1){valid=false;return false;}int left=cost.getAmount();
            for(int slot=0;slot<28&&left>0;slot++){Item item=p.getInventory().getItem(slot);
                if(item==null||item.getId()!=cost.getId()||!Native950ItemState.capture(item).isEmpty())continue;
                int n=Math.min(left,item.getAmount()-debit.getOrDefault(slot,0));if(n>0){debit(slot,n);left-=n;}}
            if(left>0){valid=false;return false;}
        }return true;
    }
    boolean outputs(Item[] items){
        for(Item item:items){if(item==null||item.getAmount()<1){valid=false;return false;}
            Native950ItemCatalog.Entry type=Native950Skilling.itemType(p,item.getId());if(type==null){valid=false;return false;}
            if(type.stackable||item.getAmount()==1)output.add(item);
            else {if(item.getAmount()>28||!Native950ItemState.capture(item).isEmpty()){valid=false;return false;}for(int n=0;n<item.getAmount();n++)output.add(new Item(item.getId()));}
        }if(output.size()>28)valid=false;return valid;
    }
    void replace(int slot,Item result){if(debit(slot,1)&&result!=null)outputs(new Item[]{result});}
    boolean take(int essence,int amount){
        if(amount<0){valid=false;return false;}int left=amount;
        for(Native950RunecraftingPouches.Pouch row:Native950RunecraftingPouches.Pouch.values()){
            if(left==0)break;int base=row.ordinal()*4;if(after[base]!=essence||after[base+1]==0)continue;
            int slot=-1;for(int i=0;i<28;i++){Item item=p.getInventory().getItem(i);if(item!=null&&row.holds(item.getId())&&(row!=Native950RunecraftingPouches.Pouch.MASSIVE||ownsContents(p,item))){slot=i;break;}}
            if(slot<0)continue;int n=Math.min(left,after[base+1]);after[base+1]-=n;left-=n;
            if(after[base+1]==0)after[base]=0;
            if(row==Native950RunecraftingPouches.Pouch.MASSIVE){Item old=p.getInventory().getItem(slot);int charge=charges(old);
                if(after[base+1]==0){bindOwner(null);if(charge==0){replace(slot,null);crumbled=true;}}
                else if(owner(p)==null){Item migrated=active(old,charge);replace(slot,migrated);bindOwner(migrated);}
            }
        }if(left!=0)valid=false;return valid;
    }
    boolean commit(){return commit(()->true);}
    boolean commit(java.util.function.BooleanSupplier receiptValid){
        if(!valid||!p.isActive()||p.hasFinished()||p.isDead())return false;
        Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        int[] slots=new int[debit.size()],ids=new int[slots.length],amounts=new int[slots.length];int k=0;
        Map<Integer,Integer> removed=new LinkedHashMap<>(),added=new LinkedHashMap<>();
        for(Map.Entry<Integer,Integer> e:debit.entrySet()){slots[k]=e.getKey();ids[k]=p.getInventory().getItem(slots[k]).getId();amounts[k]=e.getValue();removed.put(ids[k],removed.getOrDefault(ids[k],0)+amounts[k]);k++;}
        for(Item item:output)added.put(item.getId(),added.getOrDefault(item.getId(),0)+item.getAmount());
        Native950Containers.EquipmentChange tx=slots.length==0&&output.isEmpty()?c.prepareStateCheck():c.prepareItemExchange(slots,ids,amounts,output.toArray(new Item[0]));
        for(Map.Entry<Integer,Integer> e:removed.entrySet())if(!p.getControlerManager().canDeleteInventoryItem(e.getKey(),e.getValue()))return false;
        for(Map.Entry<Integer,Integer> e:added.entrySet())if(!p.getControlerManager().canAddInventoryItem(e.getKey(),e.getValue()))return false;
        if(!p.isActive()||p.hasFinished()||p.isDead()||p.isLocked()||p.getNextWorldTile()!=null||p.hasTeleported()||!origin.matches(p)||controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel()
                ||features!=Native950FeatureState.stored(p)||!Arrays.equals(before,Native950RunecraftingPouches.snapshot(p))||!receiptValid.getAsBoolean())return false;
        if(tx.commit().moved==0)return false;
        Native950RunecraftingPouches.restore(p,after);nextFeatures.commit(p);
        if(crumbled)p.sendMessage("Your massive pouch crumbles to dust as you empty it.");
        return true;
    }
    static boolean exchange(Player p,Item[] consumed,Item[] produced,int pure,int rune,int impure){
        Native950RunecraftingPouchTxn tx=new Native950RunecraftingPouchTxn(p);
        return tx.costs(consumed)&&tx.outputs(produced)&&tx.take(7936,pure)&&tx.take(1436,rune)&&tx.take(55667,impure)&&tx.commit();
    }
    static int destroy(Player p,int slot,Item source,boolean all){
        if(slot<0||slot>=28||p.getInventory().getItem(slot)!=source||charges(source)<0)return 0;
        Native950RunecraftingPouchTxn tx=new Native950RunecraftingPouchTxn(p);int count=0;
        for(int i=0;i<28;i++){Item item=p.getInventory().getItem(i);if(item==null||item.getId()!=source.getId()||(!all&&i!=slot))continue;
            if(charges(item)<0)return 0;int n=all?item.getAmount():1;tx.debit(i,n);count+=n;
            if(ownsContents(p,item)){int base=Native950RunecraftingPouches.Pouch.MASSIVE.ordinal()*4;tx.after[base]=tx.after[base+1]=0;tx.bindOwner(null);}
        }return tx.commit()?count:0;
    }
}
