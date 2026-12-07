package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.client.Native950ProductionUiAcceptance.Fixture;
import java.io.*;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

/** Actual-cache Garden progression and original Farming/production path acceptance. */
public final class Native950FarmingGardenAcceptance {
    static int checks;
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{Native950FarmingGarden.verifyCacheBindings();try(Fixture f=new Fixture()){
            purchases(f);routes(f);patches(f);incense(f);buckets(f);persistence(f);
        }finally{Native950FarmingGarden.rolls=bound->com.rs.utils.Utils.random(bound);}return null;}).get(180,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"No failed scheduler tasks");
        System.out.println("PASS: "+checks+" Garden of Kharid checks: earned favour/shop, herb tiers/growth/harvest, incense, compost and persistence");
    }
    static Native950FarmingGarden.State state(Fixture f){return Native950FarmingGarden.state(f.player);}
    static void save(Fixture f,Native950FarmingGarden.State s){Native950FeatureState.put(f.player,192,Native950FarmingGarden.encode(s));}
    static void upgrades(Fixture f,int bits){Native950FarmingGarden.State s=state(f);s.upgrades=bits;save(f,s);}
    static void response(Fixture f,int c){f.response(1188,8+5*c);}
    static void npc(Fixture f,NPC n,int option){int[] opcodes={60,92,27,107,13};io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(4);b.writeByte((opcodes[option-1]+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(n.getIndex()>>>8);b.writeByte(n.getIndex()+128);f.send(b);f.run(3);}
    static void routes(Fixture f)throws Exception {
        byte[] before=Native950FeatureState.stored(f.player).get(192);Native950FeatureState.put(f.player,192,null);f.clear();f.level(Skills.FARMING,49);
        Native950NpcView view=new Native950NpcView(null,null);java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("npcView");field.setAccessible(true);field.set(f.input,view);
        NPC pol=NPC.createNative950Diagnostic(3340,f.player.transform(1,0,0));World.addNative950Npc(pol);World.updateEntityRegion(pol);
        NPC syd=NPC.createNative950Diagnostic(3341,f.player.transform(0,1,0));World.addNative950Npc(syd);World.updateEntityRegion(syd);
        try{
            f.run(2);view.synchronize(f.player,f.channel,15,true);f.drain();npc(f,syd,3);check(!f.player.getNative950Dialogues().isOpen(1188)&&!state(f).joined,"Encrypted Shop before introduction does not grant access");
            npc(f,pol,1);check(f.player.getNative950Dialogues().isOpen(1188),"Encrypted Polletix Talk to opens introduction");response(f,0);check(!state(f).joined,"Introduction enforces Farming50");
            f.level(Skills.FARMING,50);npc(f,pol,3);response(f,0);check(state(f).joined,"Daily herb route offers missing introduction and earns access");
            f.input.walking();npc(f,pol,3);check(!f.player.getNative950Dialogues().isOpen(1188),"Unlocked Daily herb directly answers without reopening introduction");
            npc(f,syd,3);check(Native950InventionScreens.isOpen(f.player,1594),"Encrypted Sydekix Shop routes to native reward panel");
        }finally{f.input.walking();World.removeNative950Npc(pol);World.removeNative950Npc(syd);view.close();Native950FeatureState.put(f.player,192,before);}
    }
    static void purchases(Fixture f){
        Native950FarmingGarden.rolls=bound->0;f.level(Skills.FARMING,49);check(!Native950FarmingGarden.join(f.player)&&!state(f).joined,"Base Farming50 gate");
        f.player.getSkills().setLevelWithoutRefresh(Skills.FARMING,60);check(!Native950FarmingGarden.join(f.player),"Temporary boost cannot unlock favour");
        f.level(Skills.FARMING,50);check(Native950FarmingGarden.join(f.player)&&state(f).seed==5291&&state(f).favour==0,"Join unlocks deterministic eligible daily herb");
        check(!Native950FarmingGarden.join(f.player),"Repeated joining never resets progress");
        NPC npc=NPC.createNative950Diagnostic(3341,f.player.transform(1,0,0));World.addNative950Npc(npc);World.updateEntityRegion(npc);f.run(2);
        try{
            check(Native950FarmingGarden.ready(f.player,npc)&&Native950FarmingGarden.handles(npc,3),"Published shop NPC is reachable");
            Native950FarmingGarden.State s=state(f);s.favour=100000;save(f,s);
            check(!Native950FarmingGarden.buy(f.player,npc,1,()->true)&&state(f).favour==100000,"Cannot skip preceding Plant Power tier");
            check(Native950FarmingGarden.buy(f.player,npc,0,()->true)&&state(f).power==1&&state(f).favour==99750,"Tier1 costs250");
            check(!Native950FarmingGarden.buy(f.player,npc,1,()->true)&&state(f).power==1,"Tier2 base70 enforced");
            f.level(Skills.FARMING,120);
            for(int row=1;row<4;row++)check(Native950FarmingGarden.buy(f.player,npc,row,()->true),"Earn sequential tier "+(row+1));
            check(state(f).power==4&&state(f).favour==66050,"All tier costs exact");
            check(!Native950FarmingGarden.buy(f.player,npc,3,()->true)&&state(f).favour==66050,"Duplicate unlock refuses payment");
            Native950FarmingGarden.interact(f.player,npc,3);check(Native950InventionScreens.isOpen(f.player,1594),"Native shop panel opens");
            f.nativeButton(1594,22,7,-1);f.run(2);check(!Native950FarmingGarden.unlocked(f.player,3),"Select Quick-cense requires confirmation");
            f.nativeButton(1594,49,-1,-1);f.run(2);check(state(f).favour==66050,"Cancel purchase retains favour");f.nativeButton(1594,22,7,-1);f.run(2);f.nativeButton(1594,58,-1,-1);f.run(2);
            check(Native950FarmingGarden.unlocked(f.player,3)&&state(f).favour==36050,"Confirmed Quick-cense costs updated30000");
            f.nativeButton(1594,22,8,-1);f.run(2);s=state(f);s.favour--;save(f,s);f.nativeButton(1594,58,-1,-1);f.run(2);check(!Native950FarmingGarden.unlocked(f.player,4)&&state(f).favour==36049,"Stale confirmation refuses changed favour");
            f.input.walking();f.clear();f.give(1925,28);f.run(2);int before=state(f).favour;
            check(!Native950FarmingGarden.buy(f.player,npc,10,()->true)&&state(f).favour==before,"Full backpack preserves favour");
            f.clear();f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){return false;}});
            check(!Native950FarmingGarden.buy(f.player,npc,10,()->true)&&state(f).favour==before&&f.amount(31186)==0,"Output veto keeps currency/reward atomic");f.player.getControlerManager().forceStop();
            check(Native950FarmingGarden.buy(f.player,npc,10,()->true)&&state(f).favour==before-2000&&f.amount(31186)==1,"Patch bomb purchase delivers actual pinned item");
            check(!Native950FarmingGarden.buy(f.player,npc,10,()->false)&&f.amount(31186)==1,"Retired callback cannot buy");
        }finally{World.removeNative950Npc(npc);f.input.walking();f.player.getControlerManager().forceStop();}
    }
    static Native950Farming.Plot plot(Fixture f,WorldObject o){return Native950Farming.plot(f.player,o);}
    static void set(Fixture f,Native950Farming.Plot p){Native950Farming.restore(f.player,Collections.singletonList(p));Native950Farming.refresh(f.player);f.drain();}
    static void empty(Fixture f,WorldObject o,int compost){set(f,new Native950Farming.Plot(o.getId(),o.getX(),o.getY(),o.getPlane(),0,0,true,compost,0));}
    static void patches(Fixture f){
        f.clear();f.level(Skills.FARMING,120);Native950FeatureState.put(f.player,190,null);WorldObject o=Native950FarmingExtrasAcceptance.object(8150,3058,3311);Native950FarmingExtrasAcceptance.approach(f,o);
        Native950FarmingGarden.State s=state(f);s.power=4;s.selected=0;s.favour=0;s.upgrades=0;save(f,s);empty(f,o,3);
        f.object(o,5);f.run(3);check(Native950InventionScreens.isOpen(f.player,720),"Encrypted weeded herb Configure opens native selector");f.response(720,29);check(state(f).selected==4,"Configure ten-seed tier");
        f.give(5343,1);f.give(5291,9);f.run(2);Native950Farming.plant(f.player,o,5291);f.run(6);check(f.amount(5291)==9&&plot(f,o).seedId==0,"Insufficient selected seed count cannot partly plant");
        f.give(5291,1);f.run(2);check(Native950Farming.plant(f.player,o,5291),"Start ten-seed planting");f.run(6);
        Native950Farming.Plot planted=plot(f,o);check(planted.seedId==5291&&planted.plantPower()==4&&planted.harvestRemaining==18&&f.amount(5291)==0,"Ten actual seeds create18 ultra lives");
        check(Native950Farming.valid(planted)&&planted.stage()==0&&state(f).favour==0,"Planting gives no premature favour");
        s=state(f);s.selected=0;save(f,s);check(Native950FarmingGarden.seedCount(planted)==10,"Planted amount independent of later setting");
        Native950Farming.Crop c=Native950Farming.crop(5291);long now=System.currentTimeMillis();
        Native950Farming.Plot grown=new Native950Farming.Plot(o.getId(),o.getX(),o.getY(),0,5291,now-c.growMillis-1000,true,3,18,Native950Farming.LIVES|(4<<23)|(c.cycles<<13),now);set(f,grown);
        check(Native950Farming.deliverAll(f.player,o,c,grown,18,0)&&plot(f,o).seedId==0&&state(f).favour==500,"Complete actual ten-seed patch earns500 daily favour once");
        f.clear();f.give(952,1);f.run(2);set(f,new Native950Farming.Plot(o.getId(),o.getX(),o.getY(),0,5291,now,true,0,3,Native950Farming.LIVES,now));
        check(Native950Farming.clear(f.player,o),"Begin crop clearing");f.run(6);check(state(f).favour==500,"Clearing never earns favour");
        f.clear();set(f,new Native950Farming.Plot(o.getId(),o.getX(),o.getY(),0,5292,now-c.growMillis-1000,true,0,1,c.cycles<<13,now));
        check(Native950Farming.harvest(f.player,o),"Begin ordinary final herb harvest");f.run(8);check(plot(f,o).seedId==0&&state(f).favour==510,"Ordinary final harvest awards non-daily10");
        s=state(f);s.favour=99995;save(f,s);set(f,grown);check(Native950Farming.deliverAll(f.player,o,c,grown,1,0)&&state(f).favour==100000,"Favour caps at100000 without overflow");
        upgrades(f,1<<Native950FarmingGarden.SPEEDY);empty(f,o,0);f.clear();f.give(5343,1);f.give(5291,1);f.run(2);Native950Farming.plant(f.player,o,5291);f.run(6);
        check(plot(f,o).stage()==1&&plot(f,o).harvestRemaining==3,"Purchased Speedy Growth skips first herb stage");
        check(!Native950Farming.valid(new Native950Farming.Plot(o.getId(),o.getX(),o.getY(),0,5291,now,true,0,3,Native950Farming.LIVES|(5<<23),now)),"Unknown tier5 rejected");
        check(!Native950Farming.valid(new Native950Farming.Plot(o.getId(),o.getX(),o.getY(),0,5291,now,true,0,3,Native950Farming.LIVES|(1<<26),now)),"Unassigned high flag remains rejected");
        upgrades(f,3);check(Native950FarmingGarden.extra(f.player,c,b->6)==1&&Native950FarmingGarden.extra(f.player,c,b->7)==0,"Bountiful2 exact7 percent herb boundary");
        Native950Farming.Crop bush=Native950Farming.crop(5101);check(Native950FarmingGarden.extra(f.player,bush,b->49)==1&&Native950FarmingGarden.extra(f.player,bush,b->50)==0,"Bountiful1 exact50 percent bush boundary");
    }
    static void incense(Fixture f){
        f.level(Skills.FIREMAKING,120);f.level(Skills.PRAYER,120);f.clear();upgrades(f,0);
        for(int stage=1;stage<=3;stage++){
            Native950FiremakingProduction.Row row=null;for(Native950FiremakingProduction.Row r:Native950FiremakingProduction.rows())if(r.stage==stage){row=r;break;}
            check(Native950FiremakingProduction.adjustDelay(f.player,row.recipe,99)==99,"Locked incense unchanged stage"+stage);
            upgrades(f,(1<<3)|(1<<4));check(Native950FiremakingProduction.adjustDelay(f.player,row.recipe,99)==Native950Skilling.cadence(stage==3?3:2),"Quick-cense measured delay stage"+stage);
            f.clear();for(Item i:row.recipe.consumed())f.give(i.getId(),i.getAmount()*2);for(int tool:row.recipe.tools())if(f.amount(tool)==0)f.give(tool,1);f.run(2);
            Native950FarmingGarden.rolls=b->0;double xp=f.xp(Skills.FIREMAKING);Native950ProductionAction action=stage==2?new Native950FiremakingProduction.CoatAction(row.recipe,2,row.prayerXp):new Native950ProductionAction(row.recipe,2);
            check(f.player.getActionManager().setAction(action),"Start original incense action stage"+stage);int previous=0,last=-1,gap=-1;for(int tick=0;tick<20;tick++){f.run(1);int made=f.amount(row.itemId);if(made!=previous){if(last>=0)gap=tick-last;last=tick;previous=made;}}
            check(gap==(stage==3?3:2),"Measured Quick-cense completion gap stage"+stage);
            check(f.amount(row.itemId)==(stage==3?4:2),"Makes-cense finished stage only"+stage);check(Math.abs(f.xp(Skills.FIREMAKING)-xp-row.recipe.xp*2)<0.001,"No invented duplicate XP stage"+stage);upgrades(f,0);
        }
    }
    static void buckets(Fixture f){
        f.clear();WorldObject bin=Native950FarmingExtrasAcceptance.object(12229,3056,3312);Native950FarmingExtrasAcceptance.approach(f,bin);
        Native950FarmingExtras.State s=new Native950FarmingExtras.State();s.ready[2]=30;Native950FeatureState.put(f.player,6,Native950FarmingExtras.encode(s));
        upgrades(f,0);check(!Native950FarmingExtras.collect(f.player,bin,2,28)&&Native950FarmingExtras.read(f.player).ready[2]==30,"Locked mound still needs buckets");
        upgrades(f,1<<5);f.give(1925,1);f.run(2);check(Native950FarmingExtras.collect(f.player,bin,2,28)&&f.amount(43966)==27&&f.amount(1925)==1&&Native950FarmingExtras.read(f.player).ready[2]==3,"Free buckets fill empty slots and preserve brought bucket");
        check(!Native950FarmingExtras.collect(f.player,bin,2,1)&&Native950FarmingExtras.read(f.player).ready[2]==3,"Full backpack cannot delete compost");
    }
    static void persistence(Fixture f)throws Exception {
        Native950FarmingGarden.State s=state(f);s.favour=98765;s.power=4;s.selected=3;s.upgrades=63;save(f,s);Native950FeatureState.put(f.player,40002,new byte[]{2,5});
        long now=System.currentTimeMillis();Native950Farming.restore(f.player,Collections.singletonList(new Native950Farming.Plot(8150,3058,3311,0,5291,now,true,3,18,Native950Farming.LIVES|(4<<23),now)));
        byte[] saved=Native950FarmingGarden.encode(s);check(saved.length==18&&Native950FarmingGarden.decode(saved).favour==98765,"Bounded state codec roundtrip");
        for(int length=0;length<18;length++)check(Native950FarmingGarden.decode(Arrays.copyOf(saved,length))==null,"Truncated state rejected "+length);
        byte[] future=saved.clone();future[0]=5;Native950FeatureState.put(f.player,192,future);Native950FarmingGarden.onLogin(f.player,Long.MAX_VALUE);check(Arrays.equals(future,Native950FeatureState.stored(f.player).get(192))&&!Native950FarmingGarden.unlocked(f.player,3),"Future progress preserved without perks");save(f,s);
        Native950FarmingGarden.rolls=b->1;Native950FarmingGarden.onLogin(f.player,(s.day+1L)*86400000L);check(state(f).seed==5292&&state(f).day==s.day+1,"Login performs daily soft reset");
        Native950FarmingGarden.rolls=b->2;Native950FarmingGarden.onLogin(f.player,(s.day+1L)*86400000L);check(state(f).seed==5292,"Same-day login does not reroll daily");
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();Native950FeatureState.capture(f.player).encode(new DataOutputStream(bytes));Native950FeatureState.put(f.player,192,null);
        Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()))).restore(f.player);
        check(state(f).favour==98765&&state(f).power==4&&state(f).selected==3&&state(f).upgrades==63,"Character saved state retains purchases and selection");
        check(Native950Farming.snapshot(f.player).get(0).plantPower()==4&&Native950Farming.snapshot(f.player).get(0).harvestRemaining==18,"Character codec preserves planted tier independently of selected tier");
        f.player.reset(true);check(state(f).seed==5292&&state(f).favour==98765&&Arrays.equals(new byte[]{2,5},Native950FeatureState.stored(f.player).get(40002)),"Death preserves daily and unknown fields");
    }
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);checks++;}
}
