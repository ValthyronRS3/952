package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.WorldTile;
import com.rs.game.player.Bank;
import com.rs.game.player.client.Native950HunterCreatures.Row;
import com.rs.game.player.client.Native950HunterCreatures.Trap;
import java.util.function.IntUnaryOperator;
import java.util.*;

/** The same native penguin actors support net, deadfall and box trapping. */
public final class Native950HunterPenguins {
    private static final Row NET=Native950HunterCreatures.forNpc(8688);
    // Four checked shaking-box forms exist; their appearance-to-penguin mapping is unpublished.
    private static final Row BOX=variant(Trap.BOX,56,150,43470);
    private static final Row DEADFALL=variant(Trap.DEADFALL,51,210,-1);
    private static final Object BUSY=new Object();
    private Native950HunterPenguins(){}
    private static Row variant(Trap trap,int level,double xp,int caught){return new Row("Penguin",NET.npcIds,trap,level,xp,0,0,341,false,caught,NET.rewards);}
    static boolean is(Row row){return row!=null&&row.npcIds.length==5&&row.npcIds[0]==8688;}
    static Row row(Trap trap){return trap==Trap.BOX?BOX:trap==Trap.NET?NET:trap==Trap.DEADFALL?DEADFALL:null;}
    static int anchorLevel(int anchor,int fallback){return anchor==43483?50:anchor==43462?51:anchor==Native950HunterSkills15Traps.ROCKODILE?73:fallback;} // SKILLS15 hunter: rockodile = plover birds, 73
    /** SKILLS15 hunter: the Penguin Hunter area needs Hunt for Red Raktuber (wiki Penguin Hunter area: "can only be accessed after the
     *  completion of the quest"). That quest is not a native module, so - as for every non-native quest gate (SKILLS15 brief) - the
     *  gate is this one predicate and stays open until the module exists; once it is implemented, completion is enforced. */
    static final int RAKTUBER=151;
    static boolean unlocked(Player p){return unlocked(p,Native950QuestRegistry.implemented(RAKTUBER));}
    static boolean unlocked(Player p,boolean questIsNative){if(!questIsNative)return true;Native950QuestCatalog.Quest q=Native950QuestCatalog.get(RAKTUBER);return q!=null&&q.id==332&&"Hunt for Red Raktuber".equals(q.name)&&Native950QuestRegistry.status(p,RAKTUBER)==2;}
    static Item reward(IntUnaryOperator random){return new Item(random.applyAsInt(100)<74?14832:14833);}
    static boolean captured(int id){return id==14832||id==14833;}
    static Native950ItemCatalog.Entry itemEntry(int id){if(!captured(id)||!Native950HunterAssets.item(id))return null;com.rs.cache.loaders.ItemDefinitions d=com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id);if(!"Release".equals(d.inventoryOptions[4]))return null;return new Native950ItemCatalog.Entry(id,d.name,false,new String[]{null,null,null,null,"Release"});}
    static boolean release(Player p,int slot,int id,int option){if(option!=5||itemEntry(id)==null||!Native950ThievingHunterAssets.ready(p)||slot<0||slot>=28||p.getTemporaryAttributtes().containsKey(BUSY))return false;Item source=p.getInventory().getItem(slot);if(source==null||source.getId()!=id||source.getAmount()!=1||!Native950ItemState.capture(source).isEmpty())return false;Native950Containers.EquipmentChange plan=Native950Skilling.containers(p).prepareItemExchange(new int[]{slot},new int[]{id},new int[]{1},new Item[0]);p.getTemporaryAttributtes().put(BUSY,true);try{if(!p.getControlerManager().canDeleteInventoryItem(id,1)||!Native950ThievingHunterAssets.ready(p)||plan.commit().moved==0)return false;p.sendMessage("You release the penguin.");return true;}finally{p.getTemporaryAttributtes().remove(BUSY);}}

    /** Only net-caught penguins use porters; stage backpack, bank and charge custody before callbacks. */
    static boolean deliver(Player p,Native950HunterTraps.Laid trap,Item[] rewards,boolean commit){
        if(p.getTemporaryAttributtes().containsKey(BUSY)||!is(trap.caught))return false;
        Item[][] bank=p.getBank().bankTabs;if(bank==null||bank.length!=1||bank[0]==null)return false;
        Item[] rows=bank[0],original=rows.clone(),values=Native950DivinationChronicleOffering.copy(rows);
        List<Item> next=new ArrayList<>(Arrays.asList(rows)),kept=new ArrayList<>();
        Native950FeatureState before=Native950FeatureState.stored(p);int[] state=Native950DivinationPorter.state(p);int charges=state[1],spent=0;
        boolean active=state[0]>=0&&(p.getInventory().containsItem(Native950DivinationPorter.TIERS[state[0]][1],1)||p.getEquipment().getItems().contains(new Item(Native950DivinationPorter.TIERS[state[0]][1])));
        for(Item r:rewards){boolean bankIt=trap.def.trap==Trap.NET&&captured(r.getId())&&active&&charges>spent;int at=-1;if(bankIt){for(int i=0;i<next.size();i++)if(next.get(i)!=null&&next.get(i).getId()==r.getId()){at=i;break;}if(at<0&&next.size()>=Bank.MAX_BANK_SIZE||at>=0&&(long)next.get(at).getAmount()+r.getAmount()>Integer.MAX_VALUE)bankIt=false;}
            if(bankIt){if(at<0)next.add(new Item(r.getId(),r.getAmount()));else next.set(at,new Item(r.getId(),next.get(at).getAmount()+r.getAmount()));spent+=r.getAmount();}else kept.add(r);}
        Item[] output=kept.toArray(new Item[0]);Native950Containers.EquipmentChange plan=output.length==0?Native950Skilling.containers(p).prepareStateCheck():Native950Skilling.containers(p).prepareItemExchange(new int[0],new int[0],new int[0],output);
        if(plan.result.moved==0)return false;if(!commit)return true;
        Native950DivinationCacheBoost.Offer boost=Native950DivinationCacheBoost.prepare(p,spent,true);
        final int remaining=charges-boost.cost(spent);Native950FeatureState after=spent==0?before:before.with(Native950DivinationPorter.TAG,remaining==0?null:new byte[]{1,(byte)state[0],(byte)(remaining>>8),(byte)remaining});WorldTile tile=new WorldTile(p);Object controller=p.getControlerManager().getControler(),action=p.getActionManager().getAction();io.netty.channel.Channel channel=p.getRealChannel();
        p.getTemporaryAttributtes().put(BUSY,true);try{for(Item r:rewards)if(!p.getControlerManager().canAddInventoryItem(r.getId(),r.getAmount()))return false;
            if(!Native950ThievingHunterAssets.ready(p)||!tile.matches(p)||p.getControlerManager().getControler()!=controller||p.getActionManager().getAction()!=action||channel!=p.getRealChannel()||Native950HunterTraps.at(trap.tile)!=trap||!is(trap.caught)||Native950FeatureState.stored(p)!=before||p.getBank().bankTabs!=bank||bank[0]!=rows||!Native950DivinationChronicleOffering.sameIdentity(rows,original,values)||!boost.current(p,spent)||plan.commit().moved==0)return false;
            if(spent>0){p.getBank().bankTabs=new Item[][]{next.toArray(new Item[0])};p.getBank().lastContainerCopy=null;after.commit(p);boost.complete(p,spent);if(remaining==0)Native950DivinationPorter.expire(p,state[0]);}p.getInventory().refresh();return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
}
