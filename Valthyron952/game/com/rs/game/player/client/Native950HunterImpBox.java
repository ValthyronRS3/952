package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Bank;
import com.rs.game.player.Player;
import com.rs.utils.Utils;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Wiki Imp-in-a-box: one exact item/whole stack per charge, two charges then empty magic box.
 * Native478 supplies the original Bank selector. The same atomic custody transfer backs use-on. */
public final class Native950HunterImpBox {
    static final int FULL=10027,HALF=10028,MAGIC_BOX=10025,ELDER_ENERGY=31312;
    private static final Object BUSY=new Object();
    private Native950HunterImpBox() { }
    static boolean isBox(int id){return id==FULL||id==HALF;}
    public static boolean handlesUse(int source,int target){return isBox(target)&&!isBox(source)||isBox(source)&&!isBox(target);}
    public static boolean handlesItem(int id,String option){return isBox(id)&&("Bank".equalsIgnoreCase(option)||"Talk to".equalsIgnoreCase(option));}
    static boolean divineEnergy(int id){if(id==ELDER_ENERGY)return false;for(int e:Native950HunterRareImplings.ENERGY)if(e==id)return true;return false;}
    static boolean ready(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()
            &&!p.isNative950ForceMovementActive()&&p.getNextWorldTile()==null&&p.getRealChannel()!=null&&p.getRealChannel().isActive()
            &&Native950Skilling.containers(p)!=null&&!Native950Thieving.underCombat(p)&&p.getTeleBlockDelay()<=Utils.currentTimeMillis()
            &&!(Native950Wilderness.contains(p)&&p.isCanPvp()&&(p.getY()-3520)/8+1>30)
            &&!com.rs.game.activites.clanwars.FfaZone.isOverloadChanged(p);}
    public static boolean item(Player p,int slot,int id,String option){
        if(!handlesItem(id,option))return false;
        if("Bank".equalsIgnoreCase(option)){Native950HunterImpBoxUi.open(p,slot,id);return true;}
        // The long optional imp conversation remains abbreviated; the actual Bank form is complete.
        p.sendMessage("The imp grins: \"Give me something and I'll take it to your bank!\"");return true;
    }
    public static boolean use(Player p,int sourceSlot,int sourceId,int targetSlot,int targetId){
        if(!handlesUse(sourceId,targetId)||sourceSlot<0||sourceSlot>=28||targetSlot<0||targetSlot>=28||sourceSlot==targetSlot)return false;
        Item source=p.getInventory().getItem(sourceSlot),target=p.getInventory().getItem(targetSlot);
        if(source==null||target==null||source.getId()!=sourceId||target.getId()!=targetId)return false;
        int box=isBox(targetId)?targetSlot:sourceSlot,selected=isBox(targetId)?sourceSlot:targetSlot;
        return transfer(p,box,selected,p.getInventory().getItem(selected).getId(),()->true);
    }
    /** Preflight all bank and carried state, run policies, then commit the item and one charge together. */
    static boolean transfer(Player p,int boxSlot,int itemSlot,int expectedId,BooleanSupplier current){
        if(!ready(p)||current==null||!current.getAsBoolean()||p.getTemporaryAttributtes().containsKey(BUSY)
                ||boxSlot<0||boxSlot>=28||itemSlot<0||itemSlot>=28||boxSlot==itemSlot)return false;
        Item box=p.getInventory().getItem(boxSlot),item=p.getInventory().getItem(itemSlot);
        if(box==null||!isBox(box.getId())||box.getAmount()!=1||!Native950QuestExchange.ordinary(box)
                ||item==null||item.getId()!=expectedId||item.getAmount()<1||!Native950ItemState.supported(item))return false;
        if(divineEnergy(expectedId)){p.sendMessage("The imp cannot carry that to your bank.");return false;}
        boolean modified=!Native950ItemState.capture(item).isEmpty();int bankedId=expectedId;
        ItemDefinitions definition=Native950CacheItems.definition(bankedId);
        if(!Native950Banking.bankable(definition)){p.sendMessage("The imp seems uneasy about teleporting that.");return false;}
        if(modified&&definition.noted)return false;
        for(int depth=0;definition.noted;depth++){
            if(depth>=16)return false;bankedId=definition.certId;definition=Native950CacheItems.definition(bankedId);
            if(!Native950Banking.bankable(definition)||Native950CacheItems.entry(bankedId)==null)return false;
        }
        if(divineEnergy(bankedId))return false;
        Native950HunterImpBoxUi.verify();p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{
            Native950Containers containers=Native950Skilling.containers(p);
            Item[][] tabs=p.getBank().bankTabs;if(tabs==null||tabs.length!=1||tabs[0]==null)return false;
            Item[] original=tabs[0],identities=original.clone(),before=new Item[original.length];List<Item> next=new ArrayList<>();int at=-1;
            for(int i=0;i<original.length;i++){
                before[i]=Native950ItemState.copy(original[i]);next.add(Native950ItemState.copy(original[i]));
                if(original[i].getId()==bankedId&&(modified?original[i].getAmount()==0:Native950ItemState.capture(original[i]).isEmpty()))at=i;
            }
            if(at<0&&next.size()>=Bank.MAX_BANK_SIZE){p.sendMessage("Your bank is full.");return false;}
            int amount=item.getAmount();
            Item stored=modified?Native950ItemState.copy(item):new Item(bankedId,amount);
            if(!modified&&at>=0){long combined=(long)next.get(at).getAmount()+amount;if(combined>Integer.MAX_VALUE){p.sendMessage("Your bank cannot hold the whole stack.");return false;}stored=new Item(bankedId,(int)combined);}
            if(at<0)next.add(stored);else next.set(at,stored);
            int nextBox=box.getId()==FULL?HALF:MAGIC_BOX;
            Native950Containers.EquipmentChange change=containers.prepareItemExchange(new int[]{boxSlot,itemSlot},new int[]{box.getId(),expectedId},new int[]{1,amount},new Item[]{new Item(nextBox)});
            if(change.result.moved==0)return false;
            WorldTile tile=new WorldTile(p);Object controller=p.getControlerManager().getControler(),channel=p.getRealChannel();
            if(!p.getControlerManager().canDeleteInventoryItem(expectedId,amount)||!p.getControlerManager().canDeleteInventoryItem(box.getId(),1)
                    ||!p.getControlerManager().canAddInventoryItem(nextBox,1))return false;
            if(!ready(p)||!current.getAsBoolean()||channel!=p.getRealChannel()||controller!=p.getControlerManager().getControler()
                    ||!tile.matches(p)||containers!=Native950Skilling.containers(p)||p.getInventory().getItem(boxSlot)!=box
                    ||p.getInventory().getItem(itemSlot)!=item||p.getBank().bankTabs!=tabs||tabs[0]!=original||original.length!=before.length)return false;
            for(int i=0;i<original.length;i++)if(original[i]!=identities[i]||!Native950ItemState.same(original[i],before[i]))return false;
            if(change.commit().moved==0)return false;
            p.getBank().bankTabs=new Item[][]{next.toArray(new Item[0])};
            Native950WoodcuttingBox.deposited(p,bankedId);Native950OreBoxStorage.deposited(p,bankedId);
            p.getInventory().refresh();p.sendMessage("The imp teleports away, taking the item to your bank."+(nextBox==MAGIC_BOX?" Your imp-in-a-box is now an empty magic box.":""));return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
}
