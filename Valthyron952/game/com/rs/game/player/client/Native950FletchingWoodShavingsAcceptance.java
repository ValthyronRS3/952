package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Real knife/log, log Craft and portable routes, authored7929 cards, earned gate and exact timing. */
public final class Native950FletchingWoodShavingsAcceptance {
    static int checks;
    static byte[] earnedSnapshot;
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}projection();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" native wood-shaving checks (eleven materials, earned gate, exact cadence,7929 and ordinary/portable paths)");
    }
    static void select(Native950ProductionUiAcceptance.Fixture f,int product){
        check(f.menu().isNativeOpen(),"Real native Make-X is open");
        if(f.menu().currentCategoryId()!=7929){int slot=-1;RS3ClientScriptMap root=RS3ClientScriptMap.getMap(6939);for(int i=0;i<root.getSize();i++)if(root.getIntValue(i)==7929)slot=i;
            check(slot>=0,"Authored Shavings dropdown row");f.nativeButton(1371,28,-1,-1);f.nativeButton(1477,897,slot,-1);}
        check(f.menu().currentCategoryId()==7929,"Native Shavings category selected");
        f.nativeButton(1371,22,1+4*(product-58130),product);check(f.menu().selectedDisplayId()==product,"Selected exact shaving card "+product);
    }
    static void setup(Native950ProductionUiAcceptance.Fixture f,int logs,int count,int knife){
        f.player.getControlerManager().removeControlerWithoutCheck();f.clear();f.level(Skills.FLETCHING,110);
        f.give(logs,count);if(knife>0)f.give(knife,1);f.run(2);
    }
    static void run(Native950ProductionUiAcceptance.Fixture f)throws Exception {
        check(Native950FletchingWoodShavings.rows().size()==11,"Eleven verified current recipes");
        setup(f,1511,3,946);f.use(946,1511);check(f.menu().currentCategoryId()!=7929,"Shavings never replace ordinary wood as the initial category");select(f,58130);
        f.response(1370,30);f.run(8);check(f.amount(1511)==3&&f.amount(58130)==0,"Level110 alone does not bypass earned Fletch Quest");
        f.player.getVarsManager().setVar(11997,1<<20);Native950FletchQuestAcceptance.earned(f);byte[] earned=Native950FeatureState.stored(f.player).get(205);earnedSnapshot=earned.clone();
        check(f.player.getVarsManager().getValue(11997)==((1<<20)|1023),"Ten actual earned products project all flags while preserving parent siblings");
        for(int n=0;n<11;n++){
            int log=Native950FletchingWoodShavings.LOGS[n],product=58130+n;setup(f,log,3,946);
            check(Native950Production.pair(946,log).contains(Native950FletchingWoodShavings.rows().get(n)),"Knife item-pair registry contains exact family");
            f.use(946,log);check(f.menu().currentCategoryId()!=7929,"Ordinary wood remains default "+log);select(f,product);
            check(f.menu().maximumQuantity()==3,"One log bounds one shaving "+log);
            int wrong=product==58140?58130:product+1;f.nativeButton(1371,22,1+4*(wrong-58130),wrong);check(f.menu().selectedDisplayId()==product,"Uncarried wood card is unavailable");
            f.nativeButton(1371,20,1,-1);double xp=f.xp(Skills.FLETCHING);f.response(1370,30);
            f.run(2);check(f.amount(product)==0&&f.amount(log)==3,"No output before authored third tick");
            f.run(1);check(f.amount(product)==1&&f.amount(log)==2,"First3tick exact exchange");
            f.run(2);check(f.amount(product)==1,"Second shaving not early");f.run(1);check(f.amount(product)==2&&f.amount(log)==1,"Second3tick exact exchange");
            f.run(10);check(f.amount(product)==2&&f.amount(log)==1&&f.amount(946)==1&&f.xp(Skills.FLETCHING)-xp==2,"Bounded two output, original knife, exact2XP");
            f.response(1370,30);f.run(4);check(f.amount(product)==2,"Stale Make cannot restart");
        }
        setup(f,1511,2,946);f.button(1511,1);Native950FletchingLogCardsAcceptance.knife(f);select(f,58130);f.nativeButton(1370,32,-1,-1);f.response(1370,30);f.run(6);check(f.amount(1511)==2&&f.amount(58130)==0,"Craft route and native Close conserve materials");
        setup(f,1511,2,946);f.use(946,1511);select(f,58130);f.input.walking();f.response(1370,30);f.run(6);check(f.amount(1511)==2,"Movement cancels Make");
        setup(f,1511,2,946);f.use(946,1511);select(f,58130);f.level(Skills.FLETCHING,109);f.response(1370,30);f.run(6);check(f.amount(58130)==0,"Pre-Make level drain refuses");
        setup(f,1511,2,946);f.use(946,1511);select(f,58130);f.response(1370,30);f.run(1);f.level(Skills.FLETCHING,109);f.run(6);check(f.amount(58130)==0&&f.amount(1511)==2,"Mid-action boost expiration refuses");
        setup(f,1511,2,946);f.level(Skills.FLETCHING,109);f.player.getSkills().setLevelWithoutRefresh(Skills.FLETCHING,110);f.use(946,1511);select(f,58130);f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(3);check(f.amount(58130)==1,"Boosted109 can meet Wiki110 requirement");
        setup(f,1511,2,32635);Native950Toolbelt.state(f.player).remove(946);f.use(32635,1511);select(f,58130);f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(3);check(f.amount(58130)==1&&f.amount(32635)==1&&Native950FletchingKnife.chargesUsed(f.player)==0,"Crystal knife substitutes without a shaft/bow activation");
        setup(f,1511,2,0);f.button(1511,1);Native950FletchingLogCardsAcceptance.knife(f);select(f,58130);f.response(1370,30);f.run(5);check(f.amount(58130)==0,"No knife refuses");
        Native950Toolbelt.state(f.player).put(946,946);f.response(1370,30);f.run(6);check(f.amount(58130)==2,"Toolbelt knife works");
        setup(f,1511,2,946);f.use(946,1511);select(f,58130);Native950FeatureState.put(f.player,205,new byte[]{2,0,0});byte[] future=Native950FeatureState.stored(f.player).get(205);f.response(1370,30);f.run(5);check(f.amount(58130)==0&&Arrays.equals(future,Native950FeatureState.stored(f.player).get(205)),"Future earned-state remains opaque and refuses");Native950FeatureState.put(f.player,205,earned);
        setup(f,1511,2,946);f.use(946,1511);select(f,58130);double xp=f.xp(Skills.FLETCHING);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){return false;}});f.response(1370,30);f.run(6);check(f.amount(1511)==2&&f.amount(58130)==0&&f.xp(Skills.FLETCHING)==xp,"Controller veto preserves logs and XP");
        for(int n=0;n<5;n++){
            final int mutation=n;setup(f,1511,2,946);Native950FeatureState.put(f.player,205,earned);Native950Toolbelt.state(f.player).remove(946);
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){
                if(mutation==0)f.player.getSkills().setLevelWithoutRefresh(Skills.FLETCHING,109);
                if(mutation==1)Native950FeatureState.put(f.player,205,new byte[]{2,0,0});
                if(mutation==2)f.player.getInventory().items.set(f.slot(1511),new Item(1511));
                if(mutation==3)f.player.getInventory().items.set(f.slot(946),new Item(946));
                if(mutation==4)f.player.setLocation(new com.rs.game.WorldTile(f.player.getX()+1,f.player.getY(),0));
                return true;}});
            xp=f.xp(Skills.FLETCHING);check(!Native950FletchingWoodShavings.rows().get(0).complete(f.player),"Callback mutation refuses "+n);
            check(f.amount(1511)==2&&f.amount(58130)==0&&f.xp(Skills.FLETCHING)==xp,"Callback mutation conserves input/output/XP "+n);
        }
        Native950FeatureState.put(f.player,205,earned);Native950Toolbelt.state(f.player).put(946,946);
        setup(f,1511,1,946);f.give(58130,Integer.MAX_VALUE);check(!Native950FletchingWoodShavings.rows().get(0).complete(f.player)&&f.amount(1511)==1&&f.amount(58130)==Integer.MAX_VALUE,"Full output stack cannot overflow or consume log");
        setup(f,1511,3,946);WorldObject portable=f.station(106598);Native950ProductionPortables.spawn(portable);f.object(portable,1);f.run(3);select(f,58130);f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(3);check(f.amount(58130)==1&&f.amount(1511)==2,"Portable Fletch reaches same native Shavings recipe");
        f.clear();f.give(58250,2);f.give(946,1);f.run(2);f.useObject(58250,f.slot(58250),(1473<<16)|5,portable);f.run(2);select(f,58140);f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(3);check(f.amount(58140)==1&&f.amount(58250)==1,"Actual log-on-fletcher reaches eternal shavings");World.removeObject(portable);
        check(Arrays.equals(earned,Native950FeatureState.stored(f.player).get(205)),"Shaving production never awards or rewrites earned achievement");
    }
    static void projection()throws Exception {
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("shave-ui",new com.rs.game.WorldTile(3217,3258,0))){
            int siblings=0x540000;f.player.getVarsManager().setVar(11997,siblings|1023);Native950FletchingMasterwork.publish(f.player);f.drain();
            check(f.varps.get(11997)==siblings,"Absent earned field clears only own client flags");
            for(int n=0;n<10;n++){
                int bits=1<<n;Native950FeatureState.put(f.player,205,Native950FletchingMasterwork.encode(bits));Native950FletchingMasterwork.publish(f.player);f.drain();
                check(f.varps.get(11997)==(siblings|bits),"Exact partial achievement projection "+n);
                for(int k=0;k<10;k++)check(f.player.getVarsManager().getBitValue(56969+k)==(k==n?1:0),"Authored component flag order "+n+":"+k);
            }
            byte[] future={2,3,-1};Native950FeatureState.put(f.player,205,future);Native950FletchingMasterwork.publish(f.player);f.drain();
            check(f.varps.get(11997)==siblings&&Arrays.equals(future,Native950FeatureState.stored(f.player).get(205)),"Future version visually locked, saved bytes preserved");
            Native950FeatureState.put(f.player,205,earnedSnapshot);Native950FletchingMasterwork.publish(f.player);f.drain();
            f.frames.clear();Native950FletchingMasterwork.publish(f.player);f.drain();check(f.frames.isEmpty(),"Unchanged earned flags do not spam packets");
            try(Native950QuestTestFixture next=f.relog("shave-relog")){
                check(Arrays.equals(earnedSnapshot,Native950FeatureState.stored(next.player).get(205)),"Real character codec preserves actual earned production history");
                next.player.getVarsManager().setVar(11997,1<<19);next.player.getInterfaceManager().getNative950ProductionMenu().open("Shavings",Native950FletchingWoodShavings.rows());next.drain();
                check(next.varps.get(11997)==((1<<19)|1023),"Native Make-X opening projects earned flags after relog");
                next.player.getInterfaceManager().getNative950ProductionMenu().close();next.player.getVarsManager().setVar(11997,1<<18);
                Native950AchievementsUi ui=new Native950AchievementsUi(next.player,next.channel);ui.opened(0,4);next.drain();
                check(next.varps.get(11997)==((1<<18)|1023),"Native achievement browser projects same authoritative flags");ui.closed(0,4);
            }
        }
    }
}
