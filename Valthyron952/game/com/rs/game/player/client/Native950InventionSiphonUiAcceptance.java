package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.WorldTile;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Real encrypted interface/count/dropdown packets through native1899, including stale/capacity custody checks. */
public final class Native950InventionSiphonUiAcceptance {
    static int checks;
    static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    static Native950InventionDeviceState state(Player p){return Native950InventionDeviceState.of(p);}
    static void button(Native950InventionP2Fixture f,int c){f.run(1);f.button(1899,c,-1,-1,1);f.run(1);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{
            try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("siphon-ui")){run(f);}return null;
        }).get(180,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"Scheduler errors");
        System.out.println("PASS: "+checks+" native mechanised-siphon checks; level/type UI, ordinary/crystal storage, numeric input, save and custody.");
    }
    static void run(Native950InventionP2Fixture f){
        Player p=f.player;f.inventor();f.give(41092,1);f.give(36730,60);f.give(38872,55);f.run(2);
        f.item(41092,f.option(41092,"Configure"));f.run(1);
        check(Native950InventionSiphonUi.opened(p),"Encrypted Configure opens native1899");
        check(p.getInterfaceManager().getInterfaceParentId(1899)==((1477<<16)|736),"Native central mount");
        check(p.getVarsManager().getBitValue(37577)==12&&p.getVarsManager().getBitValue(37573)==1,"Native initial level/type vars");
        int[] components={54,56,58,60},masks={1,4,2,8};
        for(int i=0;i<components.length;i++){
            int before=state(p).siphonMask;button(f,components[i]);
            check(state(p).siphonMask==(before^masks[i])&&p.getVarsManager().getBitValue(37573+i)==0,"Native type toggle "+masks[i]);
            button(f,components[i]);check(state(p).siphonMask==before,"Toggle restores exact prior mask "+masks[i]);
        }
        for(int level:new int[]{4,12,20}){
            button(f,51);f.button(1477,897,level-4,-1,1);f.run(1);
            check(state(p).siphonLevel==level&&p.getVarsManager().getBitValue(37577)==level,"Native dropdown level "+level);
        }
        f.button(1477,897,0,-1,1);check(state(p).siphonLevel==20,"Unarmed dropdown cannot change level");
        button(f,51);f.button(1477,897,17,-1,1);check(state(p).siphonLevel==20,"Out-of-range dropdown cannot change level");
        button(f,62);check(state(p).siphons==50&&f.amount(36730)==10&&p.getVarsManager().getBitValue(37578)==50,"Normal Add all caps50 and updates tooltip");
        button(f,74);check(state(p).siphons==50&&f.amount(36730)==10,"Full storage preserves physical input");
        button(f,70);check(state(p).siphons==49&&f.amount(36730)==11,"Normal Remove one");
        button(f,74);check(state(p).siphons==50&&f.amount(36730)==10,"Normal Add one");
        button(f,95);check(state(p).crystalSiphons==50&&f.amount(38872)==5&&p.getVarsManager().getBitValue(37579)==50,"Crystal Add all separate50 capacity");
        button(f,84);check(state(p).crystalSiphons==49&&f.amount(38872)==6,"Crystal Remove one");
        button(f,90);check(state(p).crystalSiphons==50&&f.amount(38872)==5,"Crystal Add one");
        button(f,99);check(Native950InventionSiphonUi.inputActive(p),"Normal Change amount owns native count input");
        f.count(7L);        f.run(1);check(state(p).siphons==7&&f.amount(36730)==53,"Typed target stores seven and returns43: stored="+state(p).siphons+", carried="+f.amount(36730)+", open="+Native950InventionSiphonUi.opened(p)+", pending="+Native950InventionSiphonUi.inputActive(p)+", messages="+f.messages);
        f.count(0L);check(state(p).siphons==7,"Replayed unarmed input cannot withdraw more");
        button(f,99);f.count(0L);f.run(1);check(state(p).siphons==0&&f.amount(36730)==60,"Typed zero withdraws all");
        button(f,99);f.count(51L);check(state(p).siphons==0&&f.amount(36730)==60,"Typed count above50 refused");
        button(f,99);f.count(-1L);check(state(p).siphons==0&&f.amount(36730)==60,"Negative target refused");
        button(f,99);f.give(995,1);f.count(20L);check(state(p).siphons==0&&f.amount(36730)==60,"Changed backpack invalidates pending count");
        button(f,99);io.netty.buffer.ByteBuf escape=io.netty.buffer.Unpooled.buffer(1);escape.writeByte((11+f.clientCipher.getAsInt())&255);f.send(escape);
        check(!Native950InventionSiphonUi.inputActive(p),"Escape cancels quantity request");f.count(20L);check(state(p).siphons==0,"Late count after Escape is inert");
        button(f,102);f.count(13L);f.run(1);check(state(p).crystalSiphons==13&&f.amount(38872)==42,"Crystal target input owns its own balance");
        // A full backpack cannot decrement storage or replace existing unrelated items.
        f.clearInventory();f.give(41092,1);for(int i=1;i<28;i++)p.getInventory().items.set(i,new Item(1511));f.run(1);
        button(f,79);check(state(p).crystalSiphons==13&&f.amount(1511)==27&&f.amount(38872)==0,"Full backpack preserves crystal storage");
        p.getInventory().items.set(1,null);button(f,79);check(state(p).crystalSiphons==0&&f.amount(38872)==13,"Remove all resumes after room is made");
        button(f,95);check(state(p).crystalSiphons==13&&f.amount(38872)==0,"Restore13 actual crystal siphons");
        byte[] saved=state(p).encode();Native950FeatureState features=Native950FeatureState.capture(p);
        Native950InventionSiphonUi.close(p);features.restore(p);Native950InventionDeviceState.forget(p);
        check(Arrays.equals(saved,state(p).encode()),"Saved storage/level/toggles survive feature restore");
        f.clearInventory();f.give(41092,1);Native950InventionSiphonUi.open(p);button(f,99);p.getInventory().items.set(f.slot(41092),null);f.count(0L);
        check(state(p).crystalSiphons==13&&!Native950InventionSiphonUi.opened(p),"Lost device invalidates open screen and preserves stored siphons");
        check(Native950InventionMechanisedSiphon.remove(p,true,50)==0,"Missing device cannot withdraw saved balance");
        p.getEquipment().getItems().set(Equipment.SLOT_POCKET,new Item(41092));Native950InventionSiphonUi.open(p);
        check(Native950InventionSiphonUi.opened(p)&&Native950InventionMechanisedSiphon.owned(p),"Equipped replacement reopens saved storage");
        WorldTile origin=new WorldTile(p);p.setLocation(origin.transform(1,0,0));button(f,79);
        check(state(p).crystalSiphons==13&&!Native950InventionSiphonUi.opened(p),"Walking invalidates late control");p.setLocation(origin);
        Native950InventionSiphonUi.open(p);button(f,37);check(!Native950InventionSiphonUi.opened(p),"Native Close button");
        check(!Native950InventionSiphonUi.inputActive(p),"No orphaned input prompt");
        manufacture(f);
    }
    static void manufacture(Native950InventionP2Fixture f){
        Player p=f.player;Native950InventionDiscovery.discoverAll(p);f.clearInventory();
        p.getEquipment().getItems().set(Equipment.SLOT_POCKET,null);
        WorldObject station=null;
        for(int y=3255;y<3290&&station==null;y++)for(int x=3205;x<3250&&station==null;x++){
            WorldObject candidate=new WorldObject(100874,10,0,x,y,0);boolean clear=true;
            for(int dx=-1;dx<=candidate.getDefinitions().sizeX;dx++)for(int dy=-1;dy<=candidate.getDefinitions().sizeY;dy++)
                if(!World.isFloorFree(0,x+dx,y+dy,1))clear=false;
            if(!clear)continue;World.spawnObject(candidate);
            for(int dx=-1;dx<=candidate.getDefinitions().sizeX&&station==null;dx++)for(int dy=-1;dy<=candidate.getDefinitions().sizeY&&station==null;dy++){
                if(!World.isFloorFree(0,x+dx,y+dy,1))continue;p.setLocation(new WorldTile(x+dx,y+dy,0));World.updateEntityRegion(p);p.resetMasks();
                if(Native950Mining.current(candidate)&&Native950Mining.inReach(p,candidate))station=candidate;
            }
            if(station==null)World.removeObject(candidate);
        }
        check(station!=null,"Actual inventor workbench placed with reachable contact tile");
        try{
            f.run(2);Native950Invention.Recipe recipe=null;for(Native950Invention.Recipe r:Native950Invention.recipes())if(r.product==41092)recipe=r;
            check(recipe!=null&&recipe.level==77,"Paired mechanised-siphon manufacturing recipe");
            f.give(41092,1);f.run(2);
            check(!Native950Invention.startManufacture(p,station,recipe,1),"Backpack device prevents duplicate manufacture");
            check(Native950Invention.choices(p,station).stream().noneMatch(c->c.label.startsWith("Manufacture Mechanised siphon")),"Owned device omitted from workbench choices");
            f.clearInventory();p.getBank().addItem(new Item(41092),false);f.run(2);
            check(Native950InventionMechanisedSiphon.owned(p)&&!Native950Invention.startManufacture(p,station,recipe,1),"Banked device prevents duplicate manufacture");
            p.getBank().removeItem(new Item(41092));f.run(2);check(!Native950InventionMechanisedSiphon.owned(p),"No phantom ownership after the device is removed");
            int[] materials=Native950Invention.materials(p);for(int i=0;i<materials.length;i++)materials[i]=recipe.componentCosts[i]*2;
            Native950Invention.restoreMaterials(p,materials);for(Item in:recipe.inputs)f.give(in.getId(),in.getAmount()*2);
            f.level(Skills.INVENTION,75);p.getSkills().setLevelWithoutRefresh(Skills.INVENTION,77);f.run(2);
            double xp=p.getSkills().getXp(Skills.INVENTION);
            check(Native950Invention.startManufacture(p,station,recipe,2),"Boosted75-to77 Invention admits the documented boostable recipe");f.run(15);
            check(f.amount(41092)==1&&f.amount(36730)==5,"Repeated production stops after one device and preserves second-set inputs");
            check(p.getSkills().getXp(Skills.INVENTION)-xp==4500,"Only one manufactured device awards4500 XP");
            int[] after=Native950Invention.materials(p);for(int i=0;i<after.length;i++)check(after[i]==recipe.componentCosts[i],"Materials debited once at index "+i);
            check(state(p).crystalSiphons==13,"Replacement manufacture retains previously stored siphons");
        }finally{p.getActionManager().forceStop();World.removeObject(station);}
    }
}
