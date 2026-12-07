package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Purchased permission for discovery139; purchasing never discovers or awards Invention XP. */
public final class Native950FarmingBlueprint {
    public static final String NAME="Master farmer outfit blueprint";
    public static final int COST=1000,BLUEPRINT=139;
    private Native950FarmingBlueprint(){}
    public static boolean owned(Player p){if(p==null)return false;byte[] data=Native950FeatureState.stored(p).get(Native950PofState.TAG);if(data==null)return false;try{return Native950PofState.decode(data).has(Native950PofState.U_MASTER_FARMER);}catch(Exception bad){return false;}}
    static String refusal(Player p,Native950PofState farm){
        if(p==null||farm==null)return "Your farm progress is unavailable.";
        byte[] data=Native950FeatureState.stored(p).get(Native950PofState.TAG);try{if(data!=null)Native950PofState.decode(data);}catch(Exception bad){return "Your farm progress is unavailable.";}
        if(owned(p)||farm.has(Native950PofState.U_MASTER_FARMER)||Native950InventionDiscovery.discoveredId(p,BLUEPRINT))return "You already own this blueprint.";
        if(p.getSkills().getLevelForXp(Skills.INVENTION)<20||p.getSkills().getLevelForXp(Skills.FARMING)<80)return "You need level 20 Invention and level 80 Farming to buy these blueprints.";
        if(farm.tutorial<Native950PofTutorial.DONE)return "Finish Granny's introduction to the farm first.";return null;
    }
    static String buy(Player p,Native950PofState farm){return buy(p,farm,()->true);}
    static String buy(Player p,Native950PofState farm,java.util.function.BooleanSupplier live){
        String reason=refusal(p,farm);if(reason!=null)return reason;if(!Native950Production.Recipe.ready(p)||!live.getAsBoolean())return "You cannot purchase that right now.";verify();
        Native950FeatureState before=Native950FeatureState.stored(p);byte[] farmBefore=farm.encode();Native950PofState next=Native950PofState.decodeOrFresh(farmBefore);
        int pouch=Math.min(COST,farm.beans),left=COST-pouch;List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();
        for(int i=0;i<28&&left>0;i++){Item item=p.getInventory().getItem(i);if(item==null||item.getAmount()<1||item.getId()!=Native950PofData.BEANS||!Native950ItemState.capture(item).isEmpty())continue;int amount=Math.min(left,item.getAmount());slots.add(i);ids.add(item.getId());amounts.add(amount);left-=amount;}
        if(left>0)return "You need "+COST+" beans to buy that.";
        next.beans-=pouch;next.unlocks|=Native950PofState.U_MASTER_FARMER;try{before.with(Native950PofState.TAG,next.encode());}catch(IllegalArgumentException full){return "Your character cannot save this purchase right now.";}
        Native950Containers containers=Native950Skilling.containers(p);if(containers==null||!containers.ownsInventory(p))return "Your backpack is unavailable.";
        Native950Containers.EquipmentChange change=slots.isEmpty()?containers.prepareStateCheck():containers.prepareItemExchange(ints(slots),ints(ids),ints(amounts),new Item[0]);
        Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();WorldTile origin=new WorldTile(p);
        for(int amount:amounts)if(!p.getControlerManager().canDeleteInventoryItem(Native950PofData.BEANS,amount))return "You cannot spend these beans here.";
        if(!Native950Production.Recipe.ready(p)||!live.getAsBoolean()||p.getControlerManager().getControler()!=controller||p.getRealChannel()!=channel||!origin.matches(p)||Native950FeatureState.stored(p)!=before||!Arrays.equals(farmBefore,farm.encode())||refusal(p,farm)!=null)return "Your purchase has changed; try again.";
        if(change==null||change.commit().moved==0)return "Your backpack changed before the blueprint was purchased.";
        farm.beans=next.beans;farm.unlocks=next.unlocks;Native950PofState.save(p,farm);return "You buy "+NAME+" for "+COST+" beans. Discover it at an inventor's workbench.";
    }
    private static int[] ints(List<Integer> list){int[] a=new int[list.size()];for(int i=0;i<a.length;i++)a[i]=list.get(i);return a;}
    public static void verify(){Native950InventionBlueprints.verifyCacheBindings();Native950QuestPinFile.verify("/native950/farming-blueprint-950.properties");}
}
