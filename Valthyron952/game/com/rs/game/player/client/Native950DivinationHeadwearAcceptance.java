package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.client.Native950ProductionUiAcceptance.Fixture;
import java.nio.ByteBuffer;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Native addon/teleport/Make-X routes, exact modified ownership and atomic energy retention. */
public final class Native950DivinationHeadwearAcceptance {
    static int checks;static long now=21000L*86400000L;static final WorldTile HOME=new WorldTile(3217,3258,0);
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] a)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950World.getInstance().execute(()->{Native950ProductionHeadwear.verify();try(Fixture f=new Fixture()){history(f);assembly(f);teleports(f);weaving(f);}finally{Native950ProductionHeadwear.clock=System::currentTimeMillis;Native950DivinationWeaving.rolls=b->java.util.concurrent.ThreadLocalRandom.current().nextInt(b);}return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS modified Diviner headwear: "+checks+" checks; native assembly, daily and outfit teleports, quest destinations, v1/v2/v3 saves, exact ownership, weaving savings/XP and atomic refusals.");System.exit(0);
    }
    static void reset(Fixture f){f.player.getControlerManager().forceStop();f.player.unlock();f.player.setNextWorldTile(null);f.clear();for(int i=0;i<15;i++)f.player.getEquipment().getItems().set(i,null);f.player.getBank().bankTabs=new Item[][]{new Item[0]};for(int tag:new int[]{180,195})Native950FeatureState.put(f.player,tag,null);Native950QuestProgress.clear(f.player,197);Native950Divination.restoreBoons(f.player,null);Native950ProductionHeadwear.clock=()->now;Native950DivinationWeaving.rolls=b->0;f.player.setLocation(HOME);World.updateEntityRegion(f.player);f.player.loadMapRegions();f.player.setClientHasLoadedMapRegion();f.player.resetMasks();f.run(2);f.level(Skills.DIVINATION,99);}
    static void wear(Fixture f,int... ids){for(int i=0;i<15;i++)f.player.getEquipment().getItems().set(i,null);for(int id:ids){int slot=com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).getEquipSlot();f.player.getEquipment().getItems().set(slot,new Item(id));}}
    static void history(Fixture f){
        reset(f);wear(f,29865);Native950SkillingOutfitHistory.recordWorn(f.player);wear(f,35963);
        check(Native950SkillingOutfitHistory.wasOwned(f.player,29865)&&!Native950SkillingOutfitHistory.modifiedDivinerOwned(f.player)&&!Native950DivinationWeaving.modifier(f.player),"Base headwear history must not grant modified effect");
        f.player.getBank().bankTabs=new Item[][]{{new Item(32279)}};check(Native950DivinationWeaving.modifier(f.player),"Banked exact modifier inherited by head alone");f.player.getBank().bankTabs=new Item[][]{new Item[0]};
        wear(f,32279);Native950SkillingOutfitHistory.recordWorn(f.player);byte[] stored=Native950FeatureState.stored(f.player).get(180);
        check((Native950SkillingOutfitHistory.mask(stored)&(1L<<47))!=0&&Native950SkillingOutfitHistory.wasWorn(f.player,29865),"Modified wear records exact and base XP roles");
        for(int id:new int[]{35963,35968,35973,35978}){wear(f,id);check(Native950DivinationWeaving.modifier(f.player),"Diango wear history inherited by head "+id);}
        byte[] future=Native950SkillingOutfitHistory.encode(1L<<47,0);future[1]=(byte)128;Native950FeatureState.put(f.player,180,future);wear(f,32279);Native950SkillingOutfitHistory.recordWorn(f.player);
        check(Arrays.equals(future,Native950FeatureState.stored(f.player).get(180)),"Unknown history bits preserved");
        check(Native950SkillingOutfitHistory.validSaved(Native950SkillingOutfitHistory.encode((31L<<42)|(1L<<47),0)),"New exact bit and five Blacksmith roles coexist");
    }
    static void assembly(Fixture f){
        reset(f);f.give(29865,1);f.give(32275,1);f.run(2);double xp=f.xp(Skills.DIVINATION);f.button(32275,1);f.run(2);
        check(f.amount(32279)==1&&f.amount(29865)==0&&f.amount(32275)==0&&f.xp(Skills.DIVINATION)==xp,"Encrypted Add to headwear exchanges exact components without XP");
        reset(f);f.give(29865,1);f.give(32275,1);f.run(2);f.use(32275,29865);f.run(2);check(f.amount(32279)==1,"Reverse item-on-item attaches add-on");
    }
    static void teleport(Fixture f,int id,boolean worn){int hash=((worn?1462:1473)<<16)|(worn?31:5),opcode=worn?(id==35978?100:Native950ProductionHeadwear.divinationHead(id)?122:81):49;io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(10);b.writeByte((opcode+f.clientCipher.getAsInt())&255);b.writeMedium(id);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(worn?Equipment.SLOT_HAT:f.slot(id));f.send(b);}
    static void teleports(Fixture f){
        reset(f);for(int version=1;version<=2;version++){ByteBuffer bytes=ByteBuffer.allocate(version+8).put((byte)version).putInt(Native950ProductionHeadwear.day());for(int i=0;i<version+3;i++)bytes.put((byte)(i%4));Native950FeatureState.put(f.player,195,bytes.array());int[] used=Native950ProductionHeadwear.state(f.player).used;check(used[0]==0&&used[1]==1&&used[2]==2&&used[3]==3&&used[5]==0,"Legacy daily version "+version+" retains existing usage and initializes Divination");}
        f.give(32279,1);f.run(2);teleport(f,32279,false);f.response(1188,13);f.run(2);check(HOME.matches(f.player)&&Native950ProductionHeadwear.state(f.player).used[5]==0,"Cancelled Diviner confirmation preserves allowance");
        teleport(f,32279,false);f.response(1188,8);f.run(8);check(new WorldTile(3135,3231,0).matches(f.player)&&Native950ProductionHeadwear.state(f.player).used[5]==1,"Pre-quest backpack teleport reaches exact Wiki camp tile");
        check(Native950FeatureState.stored(f.player).get(195).length==12&&Native950FeatureState.stored(f.player).get(195)[0]==4,"Successful teleport stores v4");
        Native950QuestProgress.set(f.player,197,250,0);check(Native950QuestRegistry.status(f.player,197)==2,"Paired quest completion250 recognized");f.button(32279,2);f.run(2);teleport(f,32279,true);f.response(1188,8);f.run(8);
        check(new WorldTile(1923,5987,0).matches(f.player)&&Native950ProductionHeadwear.state(f.player).used[5]==2,"Post-quest worn teleport reaches exact Shrine tile");
        teleport(f,32279,true);f.response(1188,8);f.run(8);teleport(f,32279,true);check(!f.player.getDialogueManager().hasDialogue()&&Native950ProductionHeadwear.state(f.player).used[5]==3,"Fourth modified-headwear trip refused");
        now+=86400000L;check(Native950ProductionHeadwear.state(f.player).used[5]==0,"Daily reset refreshes Divination");
        for(int id:new int[]{35963,35968,35973,35978}){
            reset(f);wear(f,id);f.run(2);teleport(f,id,true);check(!f.player.getDialogueManager().hasDialogue(),"Unowned head-only teleport refused "+id);
            f.player.getBank().bankTabs=new Item[][]{{new Item(32279)}};teleport(f,id,true);f.response(1188,8);f.run(8);check(f.player.getX()==3135&&f.player.getY()==3231&&Native950ProductionHeadwear.state(f.player).used[5]==1,"Head-only inherited daily trip "+id);
        }
        for(int set=0;set<4;set++){
            reset(f);wear(f,Native950DivinationBoosts.OUTFIT[set]);f.run(2);Native950ProductionHeadwear.State s=Native950ProductionHeadwear.state(f.player);s.used[5]=3;Native950FeatureState.put(f.player,195,s.encode());byte[] before=Native950FeatureState.stored(f.player).get(195);
            teleport(f,Native950DivinationBoosts.OUTFIT[set][0],true);check(f.player.getDialogueManager().hasDialogue(),"Complete outfit retains unlimited trip beyond daily cap "+set);f.response(1188,8);f.run(8);
            check(f.player.getX()==(set==3?3134:3135)&&f.player.getY()==(set==3?3234:3231)&&Arrays.equals(before,Native950FeatureState.stored(f.player).get(195)),"Unlimited outfit trip preserves exhausted daily allowance "+set);
            if(set==3){Native950QuestProgress.set(f.player,197,250,0);teleport(f,35978,true);f.response(1188,8);f.run(8);check(f.player.getX()==1935&&f.player.getY()==5987,"Full Elder outfit uses closer monument arrival");}
        }
        reset(f);wear(f,Native950DivinationBoosts.OUTFIT[0]);f.run(2);teleport(f,35963,true);f.response(1188,8);f.player.getEquipment().getItems().set(Equipment.SLOT_CHEST,null);f.run(8);check(HOME.matches(f.player)&&!f.player.isLocked(),"Losing full outfit during departure refuses unlimited teleport");
    }
    static Native950Production.Recipe recipe(int id){for(int energy:Native950DivinationProducts.weaveEnergies())for(Native950Production.Recipe r:Native950DivinationProducts.forEnergy(energy))if(r.produced()[0].getId()==id)return r;throw new AssertionError(id);}
    static void grant(Fixture f,Native950Production.Recipe r){for(Item i:r.consumed())f.give(i.getId(),i.getAmount());}
    static void weaving(Fixture f){
        reset(f);wear(f,32279);Native950Production.Recipe r=recipe(29239);grant(f,r);f.run(2);double before=f.xp(Skills.DIVINATION);f.button(29313,1);check(f.menu().isNativeOpen(),"Actual Weave mounts native production grid");f.choose(0);f.choose(0);f.run(6);
        check(f.amount(29239)==1&&f.amount(29313)==15&&f.amount(13433)==0,"Actual native Make-X retains exactly half of energy, never food");check(Math.abs(f.xp(Skills.DIVINATION)-before-1.01)<0.0001,"Weaving includes modified Diviner1% XP");
        reset(f);wear(f,32279);grant(f,r);Native950DivinationWeaving.rolls=b->5;check(Native950DivinationWeaving.complete(f.player,r)&&f.amount(29313)==0,"Roll5 misses5% saving boundary");
        reset(f);wear(f,32279);Native950DivinationWeaving.rolls=b->4;grant(f,r);check(Native950DivinationWeaving.complete(f.player,r)&&f.amount(29313)==15,"Roll4 hits5% saving boundary");
        reset(f);wear(f,32279);Native950Production.Recipe odd=recipe(29269);grant(f,odd);check(Native950DivinationWeaving.complete(f.player,odd)&&f.amount(29313)==12&&f.amount(3211)==0,"Odd energy cost retains floor-half only");
        reset(f);wear(f,32279);Native950Divination.Boon boon=Native950Divination.boonRecipes().get(0);f.give(29313,boon.cost);f.run(2);Native950Divination.WeaveBoon action=new Native950Divination.WeaveBoon(f.slot(29313),f.player.getInventory().getItem(f.slot(29313)),boon.cost,boon);check(f.player.getActionManager().setAction(action),"Boon action starts");f.run(11); /* SKILLS15 divination: wiki boon ticks 10 */check(Native950Divination.boon(f.player,boon.index)&&f.amount(29313)==boon.cost/2,"Boon grants one permanent unlock with saved energy");
        reset(f);wear(f,32279);Native950Production.Recipe divine=new Native950Production.Recipe("Divine charge exclusion",Skills.DIVINATION,1,0,-1,0,new Item[]{new Item(29313,30)},new Item[]{new Item(36390)});f.give(29313,30);check(Native950DivinationWeaving.complete(f.player,divine)&&f.amount(29313)==0&&f.amount(36390)==1,"Divine charges excluded from saving even with winning roll");
        reset(f);wear(f,32279);grant(f,r);double xp=f.xp(Skills.DIVINATION);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});check(!Native950DivinationWeaving.complete(f.player,r)&&f.amount(29313)==30&&f.amount(13433)==1&&f.xp(Skills.DIVINATION)==xp,"Output veto preserves all materials and XP");
        reset(f);wear(f,32279);grant(f,r);xp=f.xp(Skills.DIVINATION);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){f.player.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(32279));return true;}});check(!Native950DivinationWeaving.complete(f.player,r)&&f.amount(29313)==30&&f.xp(Skills.DIVINATION)==xp,"Controller-swapped exact hat cancels recipe without cost");
        reset(f);wear(f,35963);f.player.getBank().bankTabs=new Item[][]{{new Item(32279)}};grant(f,r);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){f.player.getBank().bankTabs=new Item[][]{new Item[0]};return true;}});check(!Native950DivinationWeaving.complete(f.player,r)&&f.amount(29313)==30,"Lost bank modifier ownership during callback refuses saving");
        reset(f);wear(f,32279);f.give(29313,15);f.give(13433,1);check(!Native950DivinationWeaving.complete(f.player,r)&&f.amount(29313)==15,"Winning roll still requires the complete base recipe cost");
    }
}
