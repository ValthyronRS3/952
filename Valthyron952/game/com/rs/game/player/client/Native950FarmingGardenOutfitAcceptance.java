package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.client.Native950ProductionUiAcceptance.Fixture;
import java.nio.ByteBuffer;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Earned Farmer outfit, addon, compatible saved-state upgrade and native daily teleports. */
public final class Native950FarmingGardenOutfitAcceptance {
    static int checks;
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{Native950FarmingGarden.verifyCacheBindings();Native950ProductionHeadwear.verify();try(Fixture f=new Fixture()){rewards(f);owned(f);assembly(f);teleports(f);}finally{Native950FarmingGarden.rolls=b->com.rs.utils.Utils.random(b);}return null;}).get(180,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"No scheduler failures");System.out.println("PASS: "+checks+" Garden outfit checks: random unique rewards, legacy save migration, complete addon and Farming hat teleport paths");
    }
    static void reset(Fixture f){f.player.getControlerManager().forceStop();f.player.unlock();f.player.setNextWorldTile(null);f.clear();for(int slot=0;slot<15;slot++)f.player.getEquipment().getItems().set(slot,null);f.player.getBank().bankTabs=new Item[][]{new Item[0]};Native950FeatureState.put(f.player,180,null);Native950FeatureState.put(f.player,192,null);Native950FeatureState.put(f.player,195,null);Native950FarmingGarden.rolls=b->0;
        f.player.setLocation(new WorldTile(3217,3258,0));World.updateEntityRegion(f.player);f.player.loadMapRegions();f.player.setClientHasLoadedMapRegion();f.player.resetMasks();f.run(2);f.level(Skills.FARMING,50);Native950FarmingGarden.join(f.player);
        Native950FarmingGarden.State s=Native950FarmingGarden.state(f.player);s.favour=100000;Native950FeatureState.put(f.player,192,Native950FarmingGarden.encode(s));}
    static NPC vendor(Fixture f){NPC n=NPC.createNative950Diagnostic(3341,f.player.transform(1,0,0));World.addNative950Npc(n);World.updateEntityRegion(n);f.run(2);return n;}
    static void response(Fixture f,int choice){f.response(1188,8+5*choice);}
    static void rewards(Fixture f){
        reset(f);NPC n=vendor(f);try{
            byte[] legacy=Arrays.copyOf(Native950FeatureState.stored(f.player).get(192),15);legacy[0]=1;Native950FeatureState.put(f.player,192,legacy);
            check(Native950FarmingGarden.state(f.player).outfit==0&&Native950FarmingGarden.favour(f.player)==100000,"Version1 Garden save defaults new ownership mask without losing currency");
            Native950FarmingGarden.interact(f.player,n,3);f.nativeButton(1594,22,10,-1);f.run(2);check(f.amount(31347)==0,"Random reward requires confirmation");f.nativeButton(1594,58,-1,-1);f.run(2);
            check(f.amount(31347)==1&&Native950FarmingGarden.state(f.player).outfit==1&&Native950FeatureState.stored(f.player).get(192)[0]==3,"Native purchase migrates old save atomically and grants first missing piece");
            f.input.walking();for(int i=1;i<6;i++)check(Native950FarmingGarden.buy(f.player,n,17,()->true)&&f.amount(Native950FarmingGardenOutfit.ITEMS[i])==1,"Next missing random reward "+i);
            check(Native950FarmingGarden.favour(f.player)==40000&&Native950FarmingGarden.state(f.player).outfit==63,"Six unique rewards cost60000 favour");
            check(!Native950FarmingGarden.buy(f.player,n,17,()->true)&&Native950FarmingGarden.favour(f.player)==40000,"Complete set and addon cannot be bought again");
            f.clear();check(!Native950FarmingGarden.buy(f.player,n,17,()->true)&&Native950FarmingGarden.state(f.player).outfit==63,"Saved earned rewards do not reroll after items leave backpack");
            byte[] bad=Native950FeatureState.stored(f.player).get(192);bad[15]=(byte)128;Native950FeatureState.put(f.player,192,bad);
            check(!Native950FarmingGarden.buy(f.player,n,17,()->true)&&Arrays.equals(bad,Native950FeatureState.stored(f.player).get(192)),"Unknown ownership bits preserved without granting items");
        }finally{World.removeNative950Npc(n);f.input.walking();}
    }
    static void owned(Fixture f){
        reset(f);NPC n=vendor(f);try{
            f.player.getBank().bankTabs=new Item[][]{{new Item(31347),new Item(31346),new Item(31345),new Item(31344),new Item(31343)}};
            check(Native950FarmingGardenOutfit.owned(f.player,0)==31,"Banked complete base outfit is recognized");
            f.give(229,28);f.run(2);check(!Native950FarmingGarden.buy(f.player,n,17,()->true)&&Native950FarmingGarden.favour(f.player)==100000,"Full backpack keeps favour and missing-addon entitlement");f.clear();
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){return false;}});
            check(!Native950FarmingGarden.buy(f.player,n,17,()->true)&&Native950FarmingGarden.state(f.player).outfit==0,"Controller veto cannot claim random reward");f.player.getControlerManager().forceStop();
            final Item[][] bank=f.player.getBank().bankTabs;f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){Item[] next=Arrays.copyOf(bank[0],6);next[5]=new Item(34922);f.player.getBank().bankTabs=new Item[][]{next};return true;}});
            check(!Native950FarmingGarden.buy(f.player,n,17,()->true)&&f.amount(34922)==0&&Native950FarmingGarden.favour(f.player)==100000,"Changed bank ownership during callback cannot duplicate random reward");f.player.getControlerManager().forceStop();f.player.getBank().bankTabs=bank;
            check(Native950FarmingGarden.buy(f.player,n,17,()->true)&&f.amount(34922)==1&&Native950FarmingGarden.state(f.player).outfit==63,"Only missing addon is awarded when five base pieces already owned");
            Native950FeatureState.put(f.player,192,null);Native950FarmingGarden.join(f.player);f.clear();f.player.getBank().bankTabs=new Item[][]{{new Item(34926)}};
            check(Native950FarmingGardenOutfit.owned(f.player,0)==33,"Modified hat satisfies both base-hat and addon ownership");
        }finally{World.removeNative950Npc(n);f.input.walking();}
    }
    static void assembly(Fixture f){
        reset(f);f.give(31347,1);f.give(34922,1);f.run(2);double xp=f.xp(Skills.FARMING);f.button(34922,1);f.run(3);
        check(f.amount(31347)==0&&f.amount(34922)==0&&f.amount(34926)==1&&f.xp(Skills.FARMING)==xp,"Actual Add to hat assembles modified Farmer hat without XP");
        f.clear();f.give(31347,1);f.give(34922,1);f.run(2);f.use(34922,31347);f.run(3);check(f.amount(34926)==1,"Reverse item-on-item also assembles Farmer hat");
        f.clear();f.give(31347,1);f.give(34922,1);f.run(2);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){return false;}});
        f.use(31347,34922);f.run(3);check(f.amount(31347)==1&&f.amount(34922)==1&&f.amount(34926)==0,"Addon assembly veto preserves both selected pieces");f.player.getControlerManager().forceStop();
    }
    static void backpack(Fixture f){int hash=(1473<<16)|5;io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(10);b.writeByte((49+f.clientCipher.getAsInt())&255);b.writeMedium(34926);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(f.slot(34926));f.send(b);}
    static void worn(Fixture f){int hash=(1462<<16)|31;io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(10);b.writeByte((81+f.clientCipher.getAsInt())&255);b.writeMedium(34926);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(Equipment.SLOT_HAT);f.send(b);}
    static void teleports(Fixture f){
        reset(f);Native950QuestProgress.clear(f.player,84);f.give(34926,1);f.run(2);
        byte[] old=ByteBuffer.allocate(9).put((byte)1).putInt(Native950ProductionHeadwear.day()).put(new byte[]{1,2,3,1}).array();Native950FeatureState.put(f.player,195,old);
        check(Arrays.equals(Native950ProductionHeadwear.state(f.player).used,new int[]{1,2,3,1,0,0,0}),"Four-skill version1 daily counts migrate with empty Farmer allowance");
        WorldTile fallback=Native950ProductionHeadwear.destination(f.player,4);check(fallback.matches(new WorldTile(2889,3468,0)),"Missing Priest in Peril selects Wiki-mapped Taverley Farming tutor fallback");
        backpack(f);response(f,1);check(Native950ProductionHeadwear.state(f.player).used[4]==0,"Cancelled Farmer teleport keeps allowance");backpack(f);response(f,0);f.run(8);
        check(fallback.matches(f.player)&&Native950ProductionHeadwear.state(f.player).used[4]==1,"Farmer backpack teleport arrives at walkable Taverley fallback");
        check(Arrays.equals(Native950ProductionHeadwear.state(f.player).used,new int[]{1,2,3,1,1,0,0}),"Farmer use leaves four production allowances unchanged");
        Native950QuestProgress.set(f.player,84,60,0);check(Native950QuestRegistry.status(f.player,84)==2,"Actual Priest in Peril completion recognized");f.button(34926,2);f.run(2);worn(f);response(f,0);f.run(8);
        check(f.player.getX()==3598&&f.player.getY()==3523&&Native950ProductionHeadwear.state(f.player).used[4]==2,"Worn Farmer teleport uses exact Morytania Wiki tile after quest");
        worn(f);response(f,0);f.run(8);worn(f);check(!f.player.getDialogueManager().hasDialogue()&&Native950ProductionHeadwear.state(f.player).used[4]==3,"Fourth Farmer teleport refuses while other skill allowances remain independent");
        check(Native950FeatureState.stored(f.player).get(195).length==12&&Native950FeatureState.stored(f.player).get(195)[0]==4,"Successful use stores extended backward-compatible daily version4");
    }
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);checks++;}
}
