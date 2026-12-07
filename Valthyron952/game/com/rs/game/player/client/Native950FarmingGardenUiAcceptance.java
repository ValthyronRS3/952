package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.ByteBuffer;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Native NPC/input/1594 integration, complete paired reward roster and atomic saved-currency purchases. */
public final class Native950FarmingGardenUiAcceptance {
    static int checks;
    static void check(boolean yes,String why){checks++;if(!yes)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Garden native UI: "+checks+" checks; native1594 two tabs, 23 cards, details, confirmation, complete earned rewards, atomic guards and v1/v2/v3/v4 character saves");System.exit(0);
    }
    static Native950FarmingGarden.State state(Native950QuestTestFixture f){return Native950FarmingGarden.state(f.player);}
    static void balance(Native950QuestTestFixture f,int amount){Native950FarmingGarden.State s=state(f);s.favour=amount;Native950FeatureState.put(f.player,192,Native950FarmingGarden.encode(s));f.run(2);}
    static void click(Native950QuestTestFixture f,int c,int op,int slot){f.run(1);f.button(1594,c,op,slot,-1);f.run(1);}
    static void open(Native950QuestTestFixture f,NPC n){f.approachNpc(n);f.npcClick(n,3);f.run(5);check(Native950FarmingGardenUi.view(f.player)!=null&&Native950InventionScreens.isOpen(f.player,1594),"Encrypted Shop did not open actual panel "+f.messages());}
    static void buy(Native950QuestTestFixture f,int slot,int option){Native950FarmingGardenUi.View v=Native950FarmingGardenUi.view(f.player);click(f,v.tab==0?22:19,option,slot);check(v.pending==slot,"Native confirmation missing row "+slot);click(f,58,1,-1);}
    static boolean script(Native950QuestTestFixture f,int id,int... values){return Native950HunterMarkShopAcceptance.script(f,id,values);}
    static void run()throws Exception{
        Native950FarmingGardenUi.verify();Native950QuestTestFixture f=new Native950QuestTestFixture("garden-ui",new WorldTile(3217,3258,0));
        try{
            f.level(Skills.FARMING,120);NPC n=NPC.createNative950Diagnostic(3341,f.player.transform(1,0,0));Native950World.getInstance().addAuthoredNpc(n,null,0);NPC pol=NPC.createNative950Diagnostic(3340,f.player.transform(0,1,0));Native950World.getInstance().addAuthoredNpc(pol,null,0);
            f.approachNpc(n);f.npcClick(n,3);f.run(3);check(Native950FarmingGardenUi.view(f.player)==null,"Unintroduced character opened shop");
            f.approachNpc(pol);f.npcClick(pol,1);f.run(3);f.response(1188,8);f.run(2);check(state(f).joined,"Actual introduction did not unlock Garden");f.input.walking();balance(f,100000);open(f,n);
            check(!f.player.getNative950Dialogues().isOpen(1188)&&f.opened(1477,736,1594),"Shop remained a chat selection");check(f.player.getVarsManager().getValue(5148)==46616&&f.player.getVarsManager().getValue(5149)==100000,"Wrong shop/currency");
            for(int t=0;t<2;t++)for(int i=0;i<Native950FarmingGardenUi.ROWS[t].length;i++)check(script(f,3412,46616,Native950FarmingGardenUi.ROWS[t][i],1594<<16|Native950FarmingGardenUi.background(t),1594<<16|Native950FarmingGardenUi.buyComponent(t),1594<<16|Native950FarmingGardenUi.infoComponent(t),4,i),"Missing native card "+t+"/"+i);
            click(f,22,1,1);check(Native950FarmingGardenUi.view(f.player).pending==-1&&state(f).power==0,"Skipped tier purchase");
            click(f,23,1,0);check(script(f,1365,46617),"Native details missing");click(f,118,1,-1);check(script(f,11092,46616,46617,1,250,0),"Native confirmation price");click(f,49,1,-1);check(state(f).power==0&&state(f).favour==100000,"Cancel spent favour");
            for(int i=0;i<4;i++)buy(f,i,1);check(state(f).power==4&&state(f).favour==66050,"Sequential Plant Power cost");
            for(int i=4;i<10;i++){balance(f,100000);buy(f,i,1);check((state(f).upgrades&(1<<(i-4)))!=0&&state(f).favour==100000-Native950FarmingGarden.cost(i),"Upgrade price/state "+i);}
            balance(f,100000);Native950FarmingGarden.rolls=b->0;buy(f,10,1);check(f.amount(31347)==1&&state(f).outfit==1,"Native random Farmer piece");
            balance(f,100000);buy(f,11,1);check(Native950FarmingGarden.ownsTitle(f.player,46642)&&state(f).favour==50000,"Honorary druid title purchase");click(f,22,1,11);check(Native950FarmingGardenUi.view(f.player).pending==-1&&state(f).favour==50000,"Duplicate title purchase");
            for(int i=0;i<4;i++){balance(f,100000);buy(f,12+i,1);check(f.amount(63180+i)==0&&Native950ConstructionPlans.learned(f.player,63180+i)&&state(f).favour==100000-Native950FarmingGarden.cost(19+i),"Direct furniture unlock "+i);click(f,22,1,12+i);check(Native950FarmingGardenUi.view(f.player).pending==-1,"Duplicate owned plan");}
            Native950FarmingGardenUi.close(f.player);check(Native950ConstructionPlans.learned(f.player,63180)&&f.amount(63180)==0,"Purchased plan is already learned");open(f,n);click(f,22,1,12);check(Native950FarmingGardenUi.view(f.player).pending==-1,"Learned plan bought again");
            f.clearInventory();balance(f,100000);click(f,1,1,-1);check(Native950FarmingGardenUi.view(f.player).tab==1&&script(f,11093,2),"Consumable tab missing");
            click(f,22,1,0);check(Native950FarmingGardenUi.view(f.player).pending==-1,"Inactive tab stale buy accepted");
            buy(f,0,4);check(f.amount(54003)==25&&state(f).favour==87500,"Buy25 sand seeds");
            buy(f,1,2);check(f.amount(31186)==5&&state(f).favour==77500,"Buy5 patch bombs");
            for(int i=2;i<7;i++){f.clearInventory();balance(f,100000);buy(f,i,1);check(f.amount(44023+i-2)==1&&state(f).favour==100000-Native950FarmingGarden.PRICES[i-1],"Growth potion "+i);}
            guards(f,n);extraGuards(f,n);
            byte[] v3=Native950FeatureState.stored(f.player).get(192);check(v3.length==18&&v3[0]==4,"v4 codec shape");
            for(int version=1;version<=2;version++){byte[] old=Arrays.copyOf(v3,14+version);old[0]=(byte)version;Native950FeatureState.put(f.player,192,old);Native950FarmingGarden.State s=state(f);check(s!=null&&!s.honorary&&s.favour==ByteBuffer.wrap(v3,1,4).getInt()&&s.power==4&&s.upgrades==63,"Prior save migration "+version);if(version==2)check(s.outfit==1,"v2 outfit mask lost");}
            Native950FeatureState.put(f.player,192,v3);Native950FeatureState.put(f.player,60001,new byte[]{7,9});Native950FeatureState.put(f.player,27,ByteBuffer.allocate(14).put((byte)1).putInt(46642).putInt(0).putInt(-1).put((byte)0).array());
            f=f.relog("garden-ui-b");check(state(f).honorary&&state(f).power==4&&state(f).upgrades==63&&state(f).outfit==1&&Arrays.equals(new byte[]{7,9},Native950FeatureState.stored(f.player).get(60001)),"Actual character save lost Garden progress/unknown fields");Native950CustomizationsUi.bootstrap(f.player);check(f.player.getAppearence().getTitleId()==601,"Earned title not restored by native wardrobe");check(Native950ConstructionPlans.learned(f.player,63180),"Learned purchased plan did not persist");
            byte[] future=v3.clone();future[0]=5;Native950FeatureState.put(f.player,192,future);Native950FarmingGarden.onLogin(f.player);check(state(f)==null&&!Native950FarmingGarden.ownsTitle(f.player,46642)&&Arrays.equals(future,Native950FeatureState.capture(f.player).get(192)),"Future state overwritten/grants title");
        }finally{Native950FarmingGarden.rolls=b->com.rs.utils.Utils.random(b);f.close();}
    }
    static void extraGuards(Native950QuestTestFixture f,NPC n){
        f.clearInventory();open(f,n);balance(f,100000);click(f,1,1,-1);
        f.button(1594,19,1,0,54003);f.run(2);check(Native950FarmingGardenUi.view(f.player).pending==-1,"Forged item-bearing reward button accepted");
        click(f,19,1,0);click(f,58,1,-1);int bought=f.amount(54003),paid=state(f).favour;click(f,58,1,-1);check(f.amount(54003)==bought&&state(f).favour==paid,"Repeated confirmation duplicated a reward");
        Native950ConstructionPlans.restore(f.player,java.util.Arrays.stream(Native950ConstructionPlans.snapshot(f.player)).filter(id->id!=63181).toArray());
        click(f,0,1,-1);click(f,22,1,13);check(Native950FarmingGardenUi.view(f.player).pending==13,"Unowned plan confirmation missing");
        f.player.getBank().bankTabs=new Item[][]{{new Item(63181)}};f.run(1);click(f,58,1,-1);check(f.amount(63181)==0&&state(f).favour==paid&&Native950FarmingGardenUi.view(f.player).pending==-1,"Bank ownership change failed to invalidate confirmation");
        f.player.getBank().bankTabs=new Item[][]{new Item[0]};f.run(2);
        Native950FeatureState kept=Native950FeatureState.stored(f.player),full=Native950FeatureState.EMPTY.with(192,kept.get(192));for(int i=0;i<127;i++)full=full.with(1000+i,new byte[]{1});full.commit(f.player);f.run(2);click(f,1,1,-1);buy(f,1,1);
        check(f.amount(31186)==1&&state(f).favour==paid-2000,"Replacing existing Garden tag at full envelope incorrectly refused purchase");
        byte[] current=Native950FeatureState.stored(f.player).get(192);kept.with(192,current).commit(f.player);
        Native950ArchaeologyUi.varp(f.player,5148,4071);Native950FarmingGardenUi.tick(f.player);check(Native950FarmingGardenUi.view(f.player)==null&&Native950InventionScreens.isOpen(f.player,1594),"Old Garden view closed another1594 owner");Native950InventionScreens.closeCentral(f.player,1594);
    }
    static void guards(Native950QuestTestFixture f,NPC n){
        f.clearInventory();balance(f,100000);click(f,19,1,0);balance(f,99999);click(f,58,1,-1);check(f.amount(54003)==0&&state(f).favour==99999,"Stale confirmation spent changed balance");
        f.give(1925,28);f.run(2);buy(f,1,1);check(f.amount(31186)==0&&state(f).favour==99999,"Full backpack spent currency");f.clearInventory();
        Native950FarmingGardenUi.close(f.player);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){return false;}});open(f,n);click(f,1,1,-1);buy(f,1,1);check(f.amount(31186)==0&&state(f).favour==99999,"Controller output veto spent favour");f.player.getControlerManager().forceStop();Native950FarmingGardenUi.close(f.player);
        f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){Native950FeatureState.put(player,64000,new byte[]{1});return true;}});open(f,n);click(f,1,1,-1);buy(f,1,1);check(f.amount(31186)==0&&state(f).favour==99999&&Native950FeatureState.stored(f.player).get(64000)[0]==1,"Reentrant state mutation overwritten");f.player.getControlerManager().forceStop();Native950FarmingGardenUi.close(f.player);open(f,n);
        click(f,1,1,-1);click(f,19,1,0);click(f,0,1,-1);click(f,58,1,-1);check(f.amount(54003)==0&&state(f).favour==99999,"Tab switch retained old pending purchase");
        Native950FarmingGardenUi.View v=Native950FarmingGardenUi.view(f.player);f.move(f.player.getX()+7,f.player.getY(),0);f.run(1);check(Native950FarmingGardenUi.view(f.player)==null,"Walking did not close native shop");
    }
}
