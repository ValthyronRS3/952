package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950PofState.Animal;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Paths;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/** Uses the actual world population sequence and encrypted NPC clicks. */
public final class Native950PofActorsAcceptance {
    static int checks;
    static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    public static void main(String[]args)throws Exception{
        boolean overlays=args.length<2||!"bare".equals(args[1]);
        System.setProperty(Native950Ardougne.OVERLAY_PROPERTY,String.valueOf(overlays));
        System.setProperty(Native950Cities.OVERLAY_PROPERTY,String.valueOf(overlays));
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run(overlays);return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS farm actor visibility: "+checks+" checks;world population, actual forms, native tutorial/buyers/farmhands and two viewers; overlays="+overlays);System.exit(0);
    }
    @SuppressWarnings("unchecked") static void population()throws Exception{
        Native950World world=Native950World.getInstance();
        Field enabled=world.getClass().getDeclaredField("dataSpawns");enabled.setAccessible(true);boolean before=enabled.getBoolean(world);
        Field pending=world.getClass().getDeclaredField("pendingSpawnRegions");pending.setAccessible(true);
        Set<Integer> regions=(Set<Integer>)pending.get(world);
        regions.add(new WorldTile(2645,3357,0).getRegionId());regions.add(new WorldTile(5200,2374,0).getRegionId());
        Method drain=world.getClass().getDeclaredMethod("drainSpawnRegions");drain.setAccessible(true);
        try{enabled.setBoolean(world,true);drain.invoke(world);}finally{enabled.setBoolean(world,before);}
    }
    static NPC actor(int id){for(NPC n:World.getNPCs())if(n!=null&&!n.hasFinished()&&n.getId()==id)return n;throw new AssertionError("No authored NPC "+id);}
    static void near(Native950QuestTestFixture f,NPC n){f.move(n.getX(),n.getY()-2,n.getPlane());f.sync();}
    static void click(Native950QuestTestFixture f,NPC n,int option){f.input.walking();near(f,n);check(f.view.canInteract(f.player,n.getIndex()),"Visible native click target "+n.getId());f.approachNpc(n);f.sync();f.frames.clear();f.npcClick(n,option);f.run(3);}
    static void publish(Native950QuestTestFixture f,Native950PofState s){Native950Pof.commit(f.player,s);f.sync();}
    static void run(boolean overlays)throws Exception{
        Native950PofActors.verify();population();
        Native950QuestTestFixture f=new Native950QuestTestFixture("farmactors",new WorldTile(2645,3357,0));
        Native950QuestTestFixture other=new Native950QuestTestFixture("farmother",new WorldTile(2645,3357,0),2);
        try{
            f.level(Skills.FARMING,120);f.level(Skills.CONSTRUCTION,99);
            Native950PofState s=Native950PofState.of(f.player);publish(f,s);
            NPC granny=actor(25839),jack=actor(25842),prez=actor(25846),callia=actor(8942),adam=actor(8944),mami=actor(26744);
            check(granny.isNative950DiagnosticDefinition()==overlays,"Existing city actor ownership preserved when enabled");
            check(granny.isNative950DiagnosticDefinition()||Native950PofActors.nativeDefinition(granny),"Static farm NPC uses an explicit safe admission");
            near(f,jack);check(!f.view.canInteract(f.player,jack.getIndex())&&Native950PofActors.form(f.player,jack)==-1,"Jack hidden before tutorial");
            click(f,granny,1);check(s.tutorial==Native950PofTutorial.FETCH_JACK,"Actual Granny begins tutorial");
            near(f,jack);check(Native950PofActors.form(f.player,jack)==25843&&f.view.canInteract(f.player,jack.getIndex()),"Jack appears as cache form25843");
            near(other,jack);check(!other.view.canInteract(other.player,jack.getIndex()),"Same actor remains hidden to second player's fresh farm");
            NPC fake=NPC.createNative950(jack.getId(),new WorldTile(jack),1);World.addNative950Npc(fake);World.updateEntityRegion(fake);f.sync();check(!Native950PofActors.nativeDefinition(fake)&&!f.view.canInteract(f.player,fake.getIndex()),"Unowned identical ID/tile does not gain admission");fake.finish();
            WorldTile home=new WorldTile(jack);jack.setLocation(new WorldTile(home.getX()+1,home.getY(),0));f.sync();check(!f.view.canInteract(f.player,jack.getIndex()),"Moved owned actor loses authored admission");jack.setLocation(home);f.sync();
            click(f,jack,1);check(s.tutorial==Native950PofTutorial.HAVE_JACK&&f.amount(Native950PofData.JACK_ITEM)==1,"Real Pick up gives Jack exactly once");check(!f.view.canInteract(f.player,jack.getIndex()),"Hidden-after-pickup rejects click before new NPC_INFO");f.npcClick(jack,1);f.run(2);check(f.amount(Native950PofData.JACK_ITEM)==1,"Stale Jack click cannot duplicate item");
            click(f,granny,1);check(s.tutorial==Native950PofTutorial.SELL_JACK,"Granny makes tutorial buyer visible");near(f,prez);check(Native950PofActors.form(f.player,prez)==25847&&f.view.canInteract(f.player,prez.getIndex()),"Tutorial Prezleek concrete form");click(f,prez,1);check(f.dialogue()==1184 && s.tutorial==Native950PofTutorial.SOLD_JACK && f.amount(Native950PofData.JACK_ITEM)==0 && f.amount(Native950PofData.BEANS)==500,"Prezleek actual500bean sale retains final farewell");f.response(1184,15);check(!f.player.getNative950Dialogues().isOpen(),"Vanished actor farewell still accepts Continue");
            f.input.walking();s.tutorial=Native950PofTutorial.DONE;s.farmhands=0;publish(f,s);
            for(NPC hand:new NPC[]{callia,adam}){near(f,hand);check(!f.view.canInteract(f.player,hand.getIndex()),"Unhired farmhand hidden "+hand.getId());}
            s.farmhands=(1<<Native950PofFarmhands.CALLIA)|(1<<Native950PofFarmhands.ADAM);s.beans=1000;s.trapperSent=0;publish(f,s);
            click(f,callia,3);check(f.said("Callia is storing"),"Native Callia Check works");
            click(f,adam,1);check(s.beans==900&&s.trapperSent>0&&f.said("send Adam"),"Native Adam Send off spends100");check(!f.view.canInteract(f.player,adam.getIndex()),"Adam absent during trip immediately blocks stale action");
            s.trapperSent=Native950Pof.now()-Native950PofFarmhands.TRAPPER_TIME-1;publish(f,s);near(f,adam);check(Native950PofActors.form(f.player,adam)==8946,"Returned Adam uses Collect form");int count=f.player.getInventory().getFreeSlots();click(f,adam,1);check(s.trapperSent==0&&f.player.getInventory().getFreeSlots()<count,"Native Collect delivers catch then returns Send off");
            Native950PofGuild.State guild=Native950PofGuild.of(f.player);guild.tenths=0;Native950PofGuild.publish(f.player,guild);near(f,mami);check(!f.view.canInteract(f.player,mami.getIndex()),"Mami dummy model17488 is hidden before Master");guild.tenths=Native950PofGuild.RANK_TENTHS[Native950PofGuild.MASTER];Native950PofGuild.save(f.player,guild);Native950PofGuild.publish(f.player,guild);near(f,mami);check(Native950PofActors.form(f.player,mami)==26745&&f.view.canInteract(f.player,mami.getIndex()),"Master rank exposes Mami actual form");click(f,mami,1);check(f.dialogue()==1184,"Mami native talk is reachable");
            for(int id:Native950PofGuild.REQUESTERS){click(f,actor(id),3);check(f.said("You still need to bring"),"Actual requester native route "+id);}
            ranch(f,s);
            Native950PofState empty=Native950PofState.of(other.player);empty.tutorial=Native950PofTutorial.DONE;empty.buyerLeft[3]=0;publish(other,empty);near(other,actor(26727));check(!other.view.canInteract(other.player,actor(26727).getIndex()),"Independent viewer with exhausted Ranch buyer sees no actor");
        }finally{other.close();f.close();}
    }
    static void ranch(Native950QuestTestFixture f,Native950PofState s){
        f.input.walking();f.clearInventory();s.tutorial=Native950PofTutorial.DONE;
        int[]species={Native950PofData.FROG,Native950PofData.VARANUSAUR,Native950PofData.BRUTISH};
        for(int k=0;k<3;k++){
            int z=k+3,id=Native950PofData.BUYER_NPCS[z],sp=species[k];Native950PofData.Breed breed=Native950PofData.breeds(sp,0).get(0);
            s.buyerSpecies[z]=sp;s.buyerBreed[z]=breed.index;s.buyerTrait[z]=0;s.buyerLeft[z]=1;s.buyerPeriod[z]=Math.floorDiv(Native950Pof.now(),Native950PofData.BUYER_RESET_DAYS[z%3]*86400000L);
            Animal animal=Native950PofRetailAcceptance.animal(breed.index,false,Native950PofData.ADOLESCENT);Native950Pof.giveAnimal(f.player,Native950PofItems.item(animal));publish(f,s);f.run(2);int beans=s.beans;
            NPC buyer=actor(id);check(Native950Pof.buyer(buyer)==z,"All six buyer IDs have canonical sale index "+z);click(f,buyer,4);
            check(s.buyerLeft[z]==0&&s.beans>beans&&Native950Pof.sellable(f.player,sp).isEmpty(),"Native Ranch Quick-sell commits item/quota/beans "+z);
            check(!f.view.canInteract(f.player,buyer.getIndex()),"Exhausted buyer immediately unclickable "+z);f.sync();check(!f.view.canInteract(f.player,buyer.getIndex()),"Exhausted buyer removed from NPC_INFO "+z);
        }
    }
}



