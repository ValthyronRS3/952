package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Encrypted crafting/equipment, scheduled dragonfire, typed item save/relog and bounded final-charge receipts. */
public final class Native950MoleShieldAcceptance {
    static int checks;static Native950World world;static Native950Content content;static Native950SaveStore saves;static NPC bank;
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    static void ticks(int n){Native950BossSeamAcceptance.tick(n);}
    static Native950BossSeamAcceptance.Client login(String name)throws Exception{
        Native950BossSeamAcceptance.Client c=new Native950BossSeamAcceptance.Client(world,name,1,new int[]{17,23,29,31},new WorldTile(3051,3519,0),content,saves,bank);
        for(int skill:new int[]{Skills.CRAFTING,Skills.DEFENCE,Skills.HITPOINTS,Skills.ATTACK,Skills.STRENGTH,Skills.PRAYER})Native950KingBlackDragonAcceptance.level(c.player,skill,99);
        c.player.getCombatDefinitions().setAutoRetaliate(false);
        java.util.List<com.rs.network.protocol.modern950.Native950Packets.Packet> worn=Arrays.asList(com.rs.network.protocol.modern950.Native950Packets.openSub(1477,115,1462,true));
        Native950World.mirrorBootstrapInterfaces(c.player,worn);for(com.rs.network.protocol.modern950.Native950Packets.Packet packet:worn)c.channel.write(packet);ticks(2);return c;
    }
    static void close(Native950BossSeamAcceptance.Client c){if(c==null||c.released)return;world.releaseForTest(c.session);c.released=true;}
    static boolean done(Player p){Native950Achievements.refresh(p);return Native950Achievements.complete(p,1340);}
    static int charges(Player p){return Native950MoleShield.left(p.getEquipment().getItem(Equipment.SLOT_SHIELD));}
    static void option(Native950BossSeamAcceptance.Client c,int id,String option){String[] opts=ItemDefinitions.getItemDefinitions(id).inventoryOptions;int n=Arrays.asList(opts).indexOf(option)+1;
        check(n>0,"Cache has inventory option "+id+" "+option);c.itemOption(c.slot(id),n<=3?n:n+3);ticks(2);}
    static void craft(Native950BossSeamAcceptance.Client c){c.clearInventory();c.give(1540,1);c.give(30779,3);ticks(2);double xp=c.player.getSkills().getXp(Skills.CRAFTING);
        c.itemOnItem(30779,1540);ticks(2);check(c.amount(30780)==1&&c.amount(30779)==2&&c.amount(1540)==0,"Encrypted pair crafts a full shield and consumes one mole");
        check(c.player.getSkills().getXp(Skills.CRAFTING)==xp,"Attaching a mole grants no Crafting XP");option(c,30780,"Check charges");check(c.said("500 charges"),"Inventory check reports 500 charges");option(c,30780,"Wear");check(charges(c.player)==500,"Encrypted Wear equips the full shield");
        int checkOption=Arrays.asList(ItemDefinitions.getItemDefinitions(30780).getEquipmentOptions()).indexOf("Check charges")+1;check(checkOption>0,"Cache exposes worn charge check");c.button(1462,31,checkOption,Equipment.SLOT_SHIELD,30780);ticks(2);check(c.said("500 charges"),"Encrypted worn charge check reports the actual shield");}
    static Native950BossFight enter(Native950BossSeamAcceptance.Client c){
        c.move(new WorldTile(3051,3520,0));WorldObject door=Native950BossSeamAcceptance.objectAt(77834,new WorldTile(3051,3521,0));check(door!=null,"Native KBD entrance exists");
        c.object(door,3,77834);ticks(3);Native950BossInstanceWindowAcceptance.startSolo(c);ticks(3);
        Native950BossInstances.Session s=Native950BossInstances.of(c.player);check(s!=null&&s.settings().maxPlayers==1,"Encrypted private entrance creates solo KBD session");
        for(NPC n:s.battle().npcs())if(n.getId()==50)return s.battle().fight(n);throw new AssertionError("Missing owned KBD");
    }
    static void contact(Native950BossSeamAcceptance.Client c,Native950BossFight f){c.move(f.battle().tile(new WorldTile(2273,4691,0)));ticks(2);}
    static void waitFor(Native950BossSeamAcceptance.Client c,int left,int limit){for(int i=0;i<limit&&charges(c.player)>left;i++){c.player.setHitpoints(c.player.getMaxHitpoints());ticks(1);}check(charges(c.player)==left,"Actual scheduled breaths reach "+left+" remaining charges");}
    static void leave(Native950BossSeamAcceptance.Client c,Native950BossFight f){c.move(f.battle().tile(Native950BKingBlackDragon.ARRIVAL));ticks(2);WorldObject exit=Native950BossSeamAcceptance.objectAt(1817,f.battle().tile(Native950BKingBlackDragon.EXIT));c.object(exit,1,1817);ticks(3);check(Native950BossInstances.of(c.player)==null,"Encrypted exit detaches actual instance membership");}
    static void positive()throws Exception{
        Native950BossSeamAcceptance.Client c=login("moleall");
        try{
            craft(c);c.player.addFireImmune(3600000L);Native950BossFight f=enter(c);int before=c.frames.size();contact(c,f);waitFor(c,400,650);
            check(!done(c.player)&&c.player.getEquipment().getItem(Equipment.SLOT_SHIELD).getId()==30781,"Protected zero-damage breaths degrade only the current equipped shield");
            int projectiles=0;for(int i=before;i<c.frames.size();i++)if(c.frames.get(i).kind.name().contains("MAP_PROJ"))projectiles++;check(projectiles>=100,"Actual native scheduler and wire projectiles supply the charge losses");
            leave(c,f);int left=charges(c.player);UUID uuid=Native950ItemState.capture(c.player.getEquipment().getItem(Equipment.SLOT_SHIELD)).instanceId();close(c);c=login("moleall");
            check(charges(c.player)==left&&uuid.equals(Native950ItemState.capture(c.player.getEquipment().getItem(Equipment.SLOT_SHIELD)).instanceId()),"Full save/relog preserves degraded item UUID and exact charges");
            c.player.addFireImmune(3600000L);f=enter(c);contact(c,f);waitFor(c,1,2500);check(!done(c.player),"499 charge losses do not award Loyal Subject");waitFor(c,0,15);
            check(done(c.player)&&c.player.getEquipment().getItem(Equipment.SLOT_SHIELD).getId()==1540&&!f.npc().isDead(),"The actual final solo-private breath returns the base shield and earns1340 without a kill");
            check(c.said("15 charges")&&c.said("5 charges")&&c.said("fully degraded"),"Charge warnings and final degradation messages reach the client");
            byte[] journal=Native950FeatureState.stored(c.player).get(301);ticks(10);check(Arrays.equals(journal,Native950FeatureState.stored(c.player).get(301)),"Later breaths cannot duplicate final receipt");
            leave(c,f);close(c);c=login("moleall");check(done(c.player)&&c.player.getEquipment().getItem(Equipment.SLOT_SHIELD).getId()==1540,"Full relog preserves achievement and depleted base item together");c.healthy("after mole shield lifecycle");
        }finally{close(c);}
    }
    static void inventory()throws Exception{
        Native950BossSeamAcceptance.Client c=login("moleitems");
        try{
            c.clearInventory();c.give(1540,1);c.give(30779,4);ticks(2);Native950KingBlackDragonAcceptance.level(c.player,Skills.CRAFTING,44);c.player.getSkills().set(Skills.CRAFTING,99);
            c.itemOnItem(30779,1540);ticks(2);check(c.amount(1540)==1&&c.amount(30779)==4&&c.amount(30780)==0,"Crafting45 is an unboostable base-level requirement");Native950KingBlackDragonAcceptance.level(c.player,Skills.CRAFTING,45);
            c.player.getBank().bankTabs=new Item[][]{{new Item(30780)}};c.itemOnItem(30779,1540);ticks(2);check(c.amount(30779)==4&&c.amount(30780)==0,"Existing banked shield prevents a second crafted shield");c.player.getBank().bankTabs=new Item[][]{new Item[0]};
            c.itemOnItem(30779,1540);ticks(2);option(c,30780,"Detach");check(c.amount(1540)==1&&c.amount(30779)==3&&c.amount(30780)==0,"Detach destroys the attached mole and preserves the base shield");
            c.itemOnItem(1540,30779);ticks(2);int shieldSlot=c.slot(30780);c.player.getInventory().items.set(shieldSlot,Native950MoleShield.charged(new Item(30780),7));ticks(2);
            option(c,30779,"Recharge shield");check(c.amount(30780)==1&&c.amount(30781)==0&&c.amount(30779)==1,"Inventory Recharge consumes one new mole and discards old remaining charges");
            option(c,30780,"Wear");c.player.getEquipment().getItems().set(Equipment.SLOT_SHIELD,Native950MoleShield.charged(new Item(30780),11));ticks(2);option(c,30779,"Recharge shield");
            check(charges(c.player)==500&&c.amount(30779)==0,"Recharge locates the exact worn shield and commits mole debit with its replacement");
            c.give(1540,1);c.give(30779,1);ticks(2);c.itemOnItem(1540,30779);ticks(2);check(c.amount(1540)==1&&c.amount(30779)==1,"Worn shield prevents crafting a second one");
            c.healthy("after crafting/recharge/detach options");
        }finally{close(c);}
    }
    static void stopped()throws Exception{
        for(int mode=0;mode<5;mode++){
            Native950BossSeamAcceptance.Client c=login("molestop"+mode);final int mutation=mode;
            try{
                c.clearInventory();c.give(1540,1);c.give(30779,1);ticks(2);int shield=c.slot(1540);Player p=c.player;
                if(mode<3)p.getActionManager().setAction(new com.rs.game.player.actions.Action(){public boolean start(Player p){return true;}public boolean process(Player p){return true;}public int processWithDelay(Player p){return 1;}
                    public void stop(Player p){if(mutation==0)p.getInventory().items.set(shield,new Item(1540));if(mutation==1)p.setLocation(p.transform(1,0,0));if(mutation==2)p.getControlerManager().startControler(new Controller(){public void start(){}});}});
                else p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(mutation==3)return false;p.getInventory().items.set(shield,new Item(1540));return true;}});
                c.itemOnItem(30779,1540);ticks(2);check(c.amount(1540)==1&&c.amount(30779)==1&&c.amount(30780)==0,"Stop/controller callback cannot consume a replaced or detached click claim "+mode);
            }finally{c.player.getControlerManager().removeControlerWithoutCheck();close(c);}
        }
    }
    static Native950BossAttack fire(java.util.function.Consumer<Native950BossFight.Landing> effect){Native950BossAttack.Builder b=Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name("Mole receipt test fire").range(0,0).dragonfire("KBD_FIRE").accuracy(Native950BossAttack.Accuracy.ALWAYS);if(effect!=null)b.onLand(effect);return b.build();}
    static void negatives()throws Exception{
        for(int mode=0;mode<13;mode++){
            Native950BossSeamAcceptance.Client c=login("moleneg"+mode);Native950BossFight f=null;
            try{
                f=enter(c);contact(c,f);f.setNextAttack(100000);Player p=c.player;p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,Native950MoleShield.charged(new Item(30780),1));
                if(mode==0)f.battle().setPractice(true);
                if(mode==1)f.battle().session().settings().maxPlayers=2;
                if(mode==2){Native950MoleShield.Impact claim=Native950MoleShield.capture(f,p,fire(null));Native950MoleShield.landed(claim,new Native950BossFight.Result(true,false,0,false,false,Native950BossFight.Result.OK));check(charges(p)==1&&!done(p),"An out-of-resolver forged result cannot mint a charge receipt");continue;}
                if(mode==3){Item original=p.getEquipment().getItem(Equipment.SLOT_SHIELD);f.hit(p,fire(l->p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,Native950ItemState.capture(original).materialize(30781,1))));check(charges(p)==1&&!done(p),"On-land replacement with identical state cannot spend another shield");continue;}
                if(mode==4){f.hit(p,fire(l->p.getControlerManager().startControler(new Controller(){public void start(){}})));check(charges(p)==1&&!done(p),"On-land controller replacement invalidates charge context");continue;}
                if(mode==5){boolean threw=false;try{f.hit(p,fire(l->{throw new IllegalStateException("expected failed impact");}));}catch(IllegalStateException expected){threw=true;}check(threw&&charges(p)==1&&!done(p),"Failed landing effect cannot deplete or award");continue;}
                if(mode==6){Native950BossFight current=f;boolean threw=false;try{f.hit(p,fire(l->{current.hit(p,fire(null));throw new IllegalStateException("expected outer failure");}));}catch(IllegalStateException expected){threw=true;}check(threw&&charges(p)==1&&!done(p),"Failed outer impact suppresses nested final-charge receipt");continue;}
                if(mode==7){Native950MoleShield.Impact old=Native950MoleShield.capture(f,p,fire(null));f.hit(p,fire(null));Native950MoleShield.landed(old,new Native950BossFight.Result(true,false,0,false,false,Native950BossFight.Result.OK));check(charges(p)==0&&done(p),"Accepted real impact is once-only even with a stale duplicate claim");continue;}
                if(mode==8){Native950FeatureState before=Native950FeatureState.stored(p);TreeMap<Integer,Integer> full=new TreeMap<>();for(int i=1;full.size()<Native950AchievementEvents.MAX_ENTRIES;i++)full.put(i,1);
                    Native950FeatureState.put(p,301,Native950AchievementEvents.encode(full));Item old=p.getEquipment().getItem(Equipment.SLOT_SHIELD);f.hit(p,fire(null));
                    check(p.getEquipment().getItem(Equipment.SLOT_SHIELD)==old&&charges(p)==1&&!Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301)).containsKey(1340<<16),"Full achievement journal preserves the final charge and exact item");before.commit(p);f.hit(p,fire(null));check(charges(p)==0&&done(p),"Fresh real breath can complete after journal capacity returns");continue;}
                if(mode==9){Native950BossFight.Result r=f.hit(p,Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name("Missed breath").range(0,0).dragonfire("KBD_FIRE").accuracy(Native950BossAttack.Accuracy.ROLL).accuracyValue(1).build());check(r.missed()&&charges(p)==1&&!done(p),"An applied but missed breath does not consume a charge");continue;}
                if(mode==10){f.hit(p,Native950BossAttack.of(Native950BossAttack.Type.MELEE).name("Melee is not fire").range(0,0).prayer(.5).accuracy(Native950BossAttack.Accuracy.ALWAYS).build());check(charges(p)==1&&!done(p),"Ordinary melee cannot spend the final charge");continue;}
                if(mode==11){f.hit(p,fire(l->{p.setLocation(p.transform(1,0,0));World.updateEntityRegion(p);}));check(charges(p)==0&&done(p),"Actual landed charge survives same-instance displacement with unchanged shield custody");continue;}
                if(mode==12){f.hit(p,fire(l->{p.setLocation(p.transform(1000,0,0));World.updateEntityRegion(p);}));check(charges(p)==0&&!done(p),"Landed charge still depletes after displacement but detached arena cannot earn1340");continue;}
                f.hit(p,fire(null));check(charges(p)==0&&!done(p),"Real breath still depletes but practice/non-solo cannot earn1340 "+mode);
            }finally{c.player.getControlerManager().removeControlerWithoutCheck();if(f!=null&&!f.battle().closed())Native950BossInstances.leave(c.player);close(c);}
        }
    }
    static void publicLair()throws Exception{
        Native950BossSeamAcceptance.Client c=login("molepublic");
        try{
            c.player.getEquipment().getItems().set(Equipment.SLOT_SHIELD,Native950MoleShield.charged(new Item(30780),1));c.player.addSuperAntiFire(3600000L);
            c.move(new WorldTile(3051,3520,0));WorldObject door=Native950BossSeamAcceptance.objectAt(77834,new WorldTile(3051,3521,0));c.object(door,2,77834);ticks(8);
            check(Native950BossInstances.of(c.player)==null&&Native950BKingBlackDragon.LAIR.contains(c.player),"Encrypted public entrance has no private session");Native950BossFight f=null;
            for(NPC n:world.nativeNpcs())if(n.getId()==50&&n.matches(Native950BKingBlackDragon.HOME))f=world.nativeCombat().fight(n);
            check(f!=null&&f.battle()!=null&&f.battle().session()==null,"Public standing KBD has its genuine adopted owner");contact(c,f);waitFor(c,0,20);
            check(!done(c.player)&&c.player.getEquipment().getItem(Equipment.SLOT_SHIELD).getId()==1540,"Actual super-antifire-protected public breath depletes but cannot award1340");
        }finally{close(c);}
    }
    static void run()throws Exception{
        Native950BossHooks.preload();Native950MoleShield.verify();content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());saves=new Native950SaveStore(Files.createTempDirectory("950-mole-shield-"));bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));world.addAuthoredNpc(bank,null,0);world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        inventory();stopped();positive();publicLair();negatives();check(Native950BossHooks.failures().isEmpty(),"No isolated boss callback failure "+Native950BossHooks.failures());
    }
    public static void main(String[] args){try{System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"true");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser.init();Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.1));world=Native950World.getInstance();world.manualTicksForTest(true);world.execute(()->{run();return null;}).get(1100,TimeUnit.SECONDS);System.out.println("PASS Native950MoleShieldAcceptance: "+checks+" own checks");System.exit(0);}catch(Throwable failure){failure.printStackTrace();System.exit(1);}}
}
