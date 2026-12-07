package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.ByteBuffer;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Native Irwinsson option3, actual1594 reward cards/confirmation and conserved saved hunter marks. */
public final class Native950HunterMarkShopAcceptance {
    static int checks,inputs;static long now=1800000000000L;
    static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Hunter Mark Shop: "+checks+" checks, "+inputs+" encrypted inputs; native1594, precise prices, permanent unlocks, actual reward items, stale/refused/cancelled purchases, consumables and saved state.");System.exit(0);
    }
    static void marks(Native950QuestTestFixture f,int amount){Native950FeatureState.put(f.player,125,ByteBuffer.allocate(9).put((byte)1).putInt(amount).putInt(11).array());}
    static NPC irwin(Native950QuestTestFixture f){NPC n=NPC.createNative950Diagnostic(26397,new WorldTile(5429,2330,0));Native950World.getInstance().addAuthoredNpc(n,null,0);return n;}
    static void click(Native950QuestTestFixture f,int component,int op,int slot){f.run(1);f.button(1594,component,op,slot,-1);f.run(1);}
    static void buy(Native950QuestTestFixture f,int row,int option){click(f,22,option,row);check(Native950HunterMarkShop.view(f.player).pending==row,"Purchase row did not open native confirmation "+row);click(f,58,1,-1);}
    static void open(Native950QuestTestFixture f,NPC n){f.approachNpc(n);f.npcClick(n,3);f.run(5);check(Native950HunterMarkShop.opened(f.player),"Encrypted Irwinsson Hunter mark shop failed "+f.messages());}
    static void run()throws Exception{
        Native950HunterMarkShop.verify();Native950HunterBigGame.clock=()->now;Native950HunterBigGame.rolls=n->n==160?159:0;
        Native950QuestTestFixture f=new Native950QuestTestFixture("markshop-a",new WorldTile(5428,2330,0));
        try{
            NPC n=irwin(f);check(n!=null,"Irwinsson test spawn");marks(f,5000);f.level(Skills.HUNTER,99);f.level(Skills.SLAYER,99);f.level(Skills.INVENTION,20);open(f,n);
            check(f.opened(1477,736,1594),"Native central mount1594");check(f.player.getVarsManager().getValue(5148)==4071&&f.player.getVarsManager().getValue(5149)==5000,"Native shop/currency varps");
            check(script(f,3412,4071,4072,1594<<16|21,1594<<16|22,1594<<16|23,4,0),"Native first reward card parameters");
            check(script(f,19889,4071,1,4073,1594<<16|21,1594<<16|22,0,-1,20,0,0),"Native price/status updater argument order");
            click(f,23,1,0);check(Native950HunterMarkShop.view(f.player).selected==0&&script(f,1365,4072),"Native Select detail script");
            click(f,118,1,-1);check(script(f,11092,4071,4072,1,50,0),"Native confirmation exact cost");click(f,49,1,-1);check(Native950HunterBigGame.marks(f.player)==5000&&!Native950HunterMarkShop.quick(f.player),"Cancel spent permanent currency");
            buy(f,0,1);check(Native950HunterMarkShop.quick(f.player)&&Native950HunterBigGame.marks(f.player)==4950,"Quick traps50 permanent purchase");
            click(f,58,1,-1);click(f,22,1,0);check(Native950HunterBigGame.marks(f.player)==4950,"Duplicate confirmation or unlock spent currency twice");
            check(Native950HunterMarkShop.ticks(f.player,10)==7&&Native950HunterMarkShop.ticks(f.player,15)==10&&Native950HunterMarkShop.ticks(f.player,4)==2,"Quick traps tick table");
            buy(f,1,2);check(f.amount(48020)==5&&Native950HunterBigGame.marks(f.player)==4850,"Five lures price/delivery");
            buy(f,2,3);check(f.amount(48021)==10&&Native950HunterBigGame.marks(f.player)==4750,"Ten repellents price/delivery");
            for(int rank=1;rank<=4;rank++){buy(f,3,1);check(Native950HunterMarkShop.state(f.player).rank==rank&&Native950HunterMarkShop.ownsTitle(f.player,Native950HunterMarkShop.TITLES[rank-1]),"Ranked title purchase "+rank);}
            check(Native950HunterBigGame.marks(f.player)==3750&&Native950HunterMarkShop.status(f.player,3)==1,"All four title tiers250 each");
            f.level(Skills.HUNTER,79);click(f,22,1,4);check(!Native950HunterMarkShop.state(f.player).blueprint&&Native950HunterBigGame.marks(f.player)==3750,"Blueprint Hunter gate");f.level(Skills.HUNTER,99);buy(f,4,1);check(Native950HunterMarkShop.blueprintUnlocked(f.player)&&Native950HunterBigGame.marks(f.player)==3650,"Blueprint100 purchase");
            buy(f,5,1);buy(f,6,1);check(f.amount(37830)==1&&f.amount(37829)==1&&Native950HunterBigGame.marks(f.player)==3600,"Actual special lamps25 each");
            for(int i=0;i<13;i++){final int selected=i;Native950HunterMarkShop.rolls=b->selected;buy(f,7,1);check(f.amount(Native950HunterMarkShop.EGGS[i])==1,"Uniform egg index "+i);}
            check(Native950HunterBigGame.marks(f.player)==2560,"Thirteen eggs80 each");
            f.clearInventory();f.give(1351,28);click(f,22,1,1);click(f,58,1,-1);check(Native950HunterBigGame.marks(f.player)==2560&&f.amount(48020)==0&&Native950HunterMarkShop.view(f.player).pending==1,"Full backpack lost marks/reward");
            f.player.getInventory().items.set(0,null);click(f,58,1,-1);check(f.amount(48020)==1&&Native950HunterBigGame.marks(f.player)==2540,"Retry after full backpack");
            click(f,22,1,1);marks(f,2539);click(f,58,1,-1);check(f.amount(48020)==1&&Native950HunterBigGame.marks(f.player)==2539&&Native950HunterMarkShop.view(f.player).pending<0,"Stale mark state purchased");
            click(f,22,1,1);f.move(5438,2330,0);click(f,58,1,-1);check(Native950HunterMarkShop.view(f.player)==null&&Native950HunterBigGame.marks(f.player)==2539,"Walk-away replay purchased");
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int count){return false;}});open(f,n);click(f,22,1,1);click(f,58,1,-1);check(Native950HunterBigGame.marks(f.player)==2539&&f.amount(48020)==1,"Controller refusal spent marks");f.player.getControlerManager().forceStop();Native950HunterMarkShop.close(f.player);
            inputs+=f.inputs;f=f.relog("markshop-b");check(Native950HunterMarkShop.quick(f.player)&&Native950HunterMarkShop.state(f.player).rank==4&&Native950HunterMarkShop.blueprintUnlocked(f.player)&&Native950HunterBigGame.marks(f.player)==2539,"Full save lost earned shop state");
            byte[] good=Native950FeatureState.stored(f.player).get(197),unknown={9,4,1};Native950FeatureState.put(f.player,197,unknown);check(!Native950HunterMarkShop.state(f.player).valid&&!Native950HunterMarkShop.quick(f.player)&&Arrays.equals(unknown,Native950FeatureState.capture(f.player).get(197)),"Future state not preserved");Native950FeatureState.put(f.player,197,good);
            for(Native950XpLamps.Lamp lamp:Native950XpLamps.lamps()){
                if(lamp.id==37830)check(Native950XpLamps.reward(lamp,120)==26616.3,"Hunter quest lamp3x/cap99");
                if(lamp.id==37829)check(Native950XpLamps.reward(lamp,120)==38674.5,"Slayer quest lamp3x/cap120");
            }
            check(!Native950InventionBlueprintItems.locked(f.player,146),"Purchased outfit project still locked");
            Native950FeatureState.put(f.player,27,ByteBuffer.allocate(14).put((byte)1).putInt(4177).putInt(0).putInt(-1).put((byte)0).array());
            Native950CustomizationsUi.bootstrap(f.player);check(f.player.getAppearence().getTitleId()==494,"Earned Very Good Baiter title not restored to appearance");
            failures(f);
            consumables(f);
        }finally{inputs+=f.inputs;Native950HunterBigGame.onLogout(f.player);f.close();}
    }
    static void failures(Native950QuestTestFixture f){
        f.clearInventory();f.move(5428,2330,0);NPC n=irwin(f);marks(f,100);Native950FeatureState kept=Native950FeatureState.stored(f.player);
        Native950FeatureState full=Native950FeatureState.EMPTY.with(125,kept.get(125));
        for(int i=0;i<127;i++)full=full.with(1000+i,new byte[]{1});full.commit(f.player);
        open(f,n);click(f,22,1,1);click(f,58,1,-1);
        check(Native950HunterBigGame.marks(f.player)==100&&f.amount(48020)==0&&Native950HunterMarkShop.view(f.player).pending==1,"Full feature envelope lost reward or marks");
        Native950HunterMarkShop.close(f.player);kept.commit(f.player);
        f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int count){Native950FeatureState.put(player,65000,new byte[]{42});return true;}});
        open(f,n);click(f,22,1,1);click(f,58,1,-1);
        check(Native950HunterBigGame.marks(f.player)==100&&f.amount(48020)==0&&Native950FeatureState.stored(f.player).get(65000)[0]==42,"Reentrant feature mutation was overwritten or bought stale reward");
        f.player.getControlerManager().forceStop();Native950HunterMarkShop.close(f.player);kept.commit(f.player);
        check(!Native950HunterMarkShop.ownsTitle(f.player,9999),"Unrelated title acquired");
    }
    static void consumables(Native950QuestTestFixture f)throws Exception{
        f.clearInventory();f.give(48021,3);f.itemOption(f.slot(48021),1);f.run(2);check(f.amount(48021)==3,"Repellent outside encounter consumed");
        Native950HunterBigGame.Dino d=Native950HunterBigGame.dinos().get("Arcane apoterrasaur");f.level(Skills.HUNTER,99);f.level(Skills.SLAYER,99);f.give(d.bait,1);f.move(5333,2315,0);check(Native950HunterBigGame.start(f.player,d),"Begin real encounter for repellent");
        Native950HunterBigGame.Encounter e=Native950HunterBigGame.encounter(f.player);f.itemOption(f.slot(48021),1);f.run(2);check(f.amount(48021)==2&&Native950HunterBigGame.frogs(f.player).size()==4,"First repellent removes one weaker colour");
        f.itemOption(f.slot(48021),1);f.run(2);check(f.amount(48021)==1&&Native950HunterBigGame.frogs(f.player).size()==2,"Second repellent leaves strongest colour");
        for(NPC frog:Native950HunterBigGame.frogs(f.player))check(e.damage[Native950HunterBigGame.frogSlot(f.player,frog)/2]==30000,"Best poison removed");
        f.itemOption(f.slot(48021),1);f.run(2);check(f.amount(48021)==1,"Third repellent consumed without removable frog");
        timing(f,e);
        Native950HunterBigGame.onLogout(f.player);f.clearInventory();f.give(48020,2);
        Native950HunterBigGame.Session herd=Native950HunterBigGame.session(f.player,d);herd.huntsLeft=0;herd.hidingUntil=now+3600000;
        java.util.Map<String,Native950HunterBigGame.Session> saved=Native950HunterBigGameState.state(f.player).sessions;saved.put(d.name,herd);Native950HunterBigGameState.save(f.player,saved);
        f.itemOption(f.slot(48020),1);f.run(2);check(f.player.getNative950Dialogues().interfaceId()==1188,"Lure native herd selection dialogue");f.response(1188,8);f.run(2);
        check(f.amount(48020)==1&&Native950HunterBigGame.session(f.player,d).huntsLeft==5&&Native950HunterBigGame.session(f.player,d).hidingUntil==0,"Lure consumes exactly one and renews chosen herd");
        check(!Native950HunterBigGame.lure(f.player,f.slot(48020),f.player.getInventory().getItem(f.slot(48020)),d.name)&&f.amount(48020)==1,"Available herd consumed lure");
    }
    static void timing(Native950QuestTestFixture f,Native950HunterBigGame.Encounter e){
        f.level(Skills.HERBLORE,72);f.give(47944,1);NPC frog=Native950HunterBigGame.frogs(f.player).get(0);f.approachNpc(frog);double hx=f.player.getSkills().getXp(Skills.HERBLORE);
        check(Native950HunterBigGame.npc(f.player,frog,1),"Poison timing start");f.run(4);check(f.amount(47944)==1,"Poison completed before five ticks");f.run(1);check(f.amount(47944)==0&&f.player.getSkills().getXp(Skills.HERBLORE)-hx==72,"Poison did not use five ticks/real Herblore level");
        Native950HunterBigGame.Spot rubble=null;for(Native950HunterBigGame.Spot spot:e.dino.spots)if(spot.kind.equals("RUBBLE")){rubble=spot;break;}
        int vb=com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(rubble.object).configFileId;
        f.give(47942,2);f.give(47943,1);check(Native950HunterBigGame.timed(f.player,new Native950HunterBigGame.Build(e,vb)),"Quick build start");f.run(6);check(e.values.get(vb)==1,"Quick build completed before7ticks");f.run(1);check(e.values.get(vb)==2,"Quick build did not complete at7ticks");
        int colour=Native950HunterBigGame.frogSlot(f.player,frog)/2;if(colour<0)colour=0; // extraction replaces the actor with depleted form
        for(int i=0;i<3;i++)if(e.damage[i]==30000)colour=i;
        com.rs.game.WorldObject scorpion=com.rs.game.World.getObjectWithId(new WorldTile(rubble.x,rubble.y,0),rubble.object); check(scorpion!=null,"Real scorpion map placement"); f.approach(scorpion);
        check(Native950HunterBigGame.object(f.player,scorpion,colour+2),"Quick arm start");f.run(6);check(e.values.get(vb)==2,"Quick arm completed early");f.run(1);check(e.values.get(vb)==3,"Quick arm did not complete at7ticks");
        int plate=com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(e.dino.plate().object).configFileId;
        check(Native950HunterBigGame.timed(f.player,new Native950HunterBigGame.Plate(e,plate)),"Quick plate start");f.run(9);check(e.values.get(plate)==1,"Quick plate completed early");f.run(1);check(e.values.get(plate)==2,"Quick plate did not complete at10ticks");
        double sx=f.player.getSkills().getXp(Skills.SLAYER);check(Native950HunterBigGame.bait(f.player,e,plate),"Quick bait start");f.run(1);check(e.hp==90000,"Quick bait completed early");f.run(1);check(e.hp==60000&&f.player.getSkills().getXp(Skills.SLAYER)-sx==150,"Quick bait2ticks and weak poison Slayer150");
    }
    static boolean script(Native950QuestTestFixture f,int id,int... args){for(Native950QuestTestFixture.Frame frame:f.frames){byte[] b=frame.body;if(frame.kind!=ServerPacket.RUNCLIENTSCRIPT||b.length!=args.length*5+5)continue;
        if(Native950QuestTestFixture.be(b,b.length-4)!=id||b[args.length]!=0)continue;boolean same=true;for(int i=0;i<args.length;i++)if(b[i]!='i'||Native950QuestTestFixture.be(b,args.length+1+4*(args.length-i-1))!=args[i])same=false;if(same)return true;}return false;}
}

