package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Paired-cache encrypted UI, action-bar persistence and real Revolution target regression. */
public final class Native950HouseSpellBindingsAcceptance {
    static int checks,inputs;
    static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    static boolean travelling(Player p){return p.getActionManager().getAction() instanceof Native950HousingTeleport.Journey;}
    static void mainBook(Native950ProductionThirdPassAcceptance.Fixture f){f.player.getInterfaceManager().registerNativeOpen(1459,1448,3);Native950Abilities.opened(f.player,2,3);Native950PowersUi.opened(f.player,2,3);f.drain();}
    static void click(Native950ProductionThirdPassAcceptance.Fixture f,int face,int component,int row,int item){f.nativeButton(face,component,row,item);inputs++;}
    static void outside(Native950ProductionThirdPassAcceptance.Fixture f){Native950HousingTeleportAcceptance.outside(f);mainBook(f);}
    static void drag(Native950ProductionThirdPassAcceptance.Fixture f,int face,int grid,int row,int item,int slot){
        int sh=(face<<16)|grid,th=(Native950ActionBar.FACE<<16)|(Native950ActionBar.FIRST_DROP+Native950ActionBar.STRIDE*slot);
        ByteBuf b=Unpooled.buffer(19);b.writeByte((12+f.clientCipher.getAsInt())&255);b.writeShortLE(row);
        b.writeByte(sh>>>8);b.writeByte(sh);b.writeByte(sh>>>24);b.writeByte(sh>>>16);b.writeMediumLE(item);b.writeShortLE(-1);
        b.writeByte(th>>>16);b.writeByte(th>>>24);b.writeByte(th);b.writeByte(th>>>8);b.writeByte(255);b.writeByte(255);b.writeByte(255);f.send(b);inputs++;
    }
    static boolean rowArmed(Native950ProductionThirdPassAcceptance.Fixture f,int face,int row){
        int mask=-1;for(Native950ProductionThirdPassAcceptance.Fixture.CapturedPacket packet:f.captured){
            byte[] b=packet.body;if(packet.kind!=ServerPacket.IF_SETEVENTS||b.length!=12)continue;
            int hash=u(b[8])|(u(b[9])<<8)|(u(b[10])<<16)|(u(b[11])<<24),first=(u(b[6])<<8)|((u(b[7])-128)&255),last=(u(b[4])<<8)|u(b[5]);
            if(hash==((face<<16)|1)&&first<=row&&last>=row)mask=(u(b[0])<<8)|u(b[1])|(u(b[2])<<24)|(u(b[3])<<16);
        }return mask==Native950ActionBarEvents.POWERS_ROW_EVENTS;
    }
    static int u(byte value){return value&255;}
    public static void main(String[] args)throws Exception{
        Cache.initFlatReadOnly(Paths.get(args[0]));System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Native950Homesteads.useStoreForTests(new Native950HomesteadsStore(null));Native950HouseSpellBindings.verify();
        Native950World.getInstance().execute(()->{try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Player p=f.player;Native950Abilities.attach(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);Native950Abilities.bootstrap(p);Native950PowersUi.bootstrap(p);f.drain();Native950HousingState.EMPTY.withOwned(true).withTutorial(Native950HousingTutorial.COMPLETE)
                .putRoom(new Native950HousingState.Room(1,1,20,20,0,0,0,false,new int[4])).commit(p);
            f.level(Skills.CONSTRUCTION,49);f.level(Skills.MAGIC,40);
            check(Native950HouseSpellBindings.structure(6,36)==14760&&Native950HouseSpellBindings.structure(6,264)==53305,"actual paid and free enum rows");
            check(Native950AbilityBook.byRow(6,36)==null&&Native950AbilityBook.byRow(6,264)==null,"teleports are not Revolution abilities");
            click(f,1459,1,36,-1);check(!travelling(p),"unmounted main Powers refused");mainBook(f);
            check(rowArmed(f,1459,36)&&rowArmed(f,1459,264),"final main book masks preserve both drag sources");
            for(int face:new int[]{1461,1884,1885,1887,1886})check(rowArmed(f,face,36)&&rowArmed(f,face,264),"HUD magic rows armed "+face);
            click(f,1459,1,36,-1);check(!travelling(p),"paid main entry checks actual rune inventory");
            f.give(556,2);f.give(557,2);f.give(563,2);click(f,1459,1,36,556);check(!travelling(p),"forged book item rejected");
            click(f,1459,1,264,-1);check(!travelling(p),"free entry cannot bypass Construction50");
            double xp=f.xp(Skills.MAGIC);click(f,1459,1,36,-1);check(travelling(p),"paid main Powers starts shared journey");f.run(7);
            check(Native950HousingScene.inside(p)&&f.amount(556)==1&&f.amount(557)==1&&f.amount(563)==1&&f.xp(Skills.MAGIC)>xp,"paid main journey enters house and pays once");outside(f);
            drag(f,1459,1,36,-1,0);drag(f,1459,1,264,-1,13);
            check(Native950ActionBar.type(p,0)==6&&Native950ActionBar.id(p,0)==36&&Native950ActionBar.id(p,13)==264,"both native rows assign to bar");
            check(Native950ActionBar.ability(p,0)==null&&Native950ActionBar.ability(p,13)==null,"manual spell slots excluded from Revolution iterator");
            for(int[] wrong:new int[][]{{1450,3,264,-1},{1459,2,264,-1},{1459,1,265,-1},{1459,1,264,556}}){drag(f,wrong[0],wrong[1],wrong[2],wrong[3],0);check(Native950ActionBar.id(p,0)==36,"forged source cannot replace saved teleport");}
            p.getInterfaceManager().registerNativeOpen(590,1448,3);drag(f,1459,1,264,-1,0);check(Native950ActionBar.id(p,0)==36,"unmounted book drag rejected");mainBook(f);
            drag(f,1885,1,264,-1,12);check(Native950ActionBar.type(p,12)==6&&Native950ActionBar.id(p,12)==264,"teleport popout has real drag route despite no combat ability book");
            drag(f,1430,66,-1,-1,1);check(Native950ActionBar.type(p,0)==0&&Native950ActionBar.id(p,1)==36,"bar swap keeps spell type and row");
            Native950ActionBar.command(p,new String[]{"3","punish"});Native950ActionBar.command(p,new String[]{"mode","revolution"});
            byte[] layout=Native950FeatureState.stored(p).get(18);check(Native950ActionBar.validSaved(layout),"version2 saved layout accepts abilities and both spells");
            byte[] legacy=Arrays.copyOf(layout,2+3*Native950ActionBar.SLOTS);legacy[0]=1;check(Native950ActionBar.decode(legacy)[2][0]==Native950ActionBar.MODE_FULL_MANUAL,"legacy version1 remains readable");
            byte[] bad=layout.clone();bad[3+3*13]=1;bad[4+3*13]=9;check(!Native950ActionBar.validSaved(bad),"unregistered neighboring row265 still fails closed");
            Path dir=Files.createTempDirectory("950-house-bar-");int[] inv=new int[28];Arrays.fill(inv,-1);Native950Save save=new Native950Save("housebar",3217,3258,0,inv,new int[28],new int[0],new int[0]).withSkillProgress(Native950SkillProgress.capture(p));
            Native950SaveStore store=new Native950SaveStore(dir);store.save(save);Native950Save loaded=store.load("housebar");
            check(Arrays.equals(layout,loaded.skillProgress().features().get(18)),"full atomic character save preserves both teleport rows with ability and combat mode");
            loaded.skillProgress().features().commit(p);Native950ActionBar.close(p);Native950ActionBar.attach(p);Native950ActionBar.bootstrap(p);f.drain();
            check(Native950ActionBar.id(p,1)==36&&Native950ActionBar.id(p,13)==264&&Native950ActionBar.ability(p,2)==Native950AbilityBook.byName("Punish")&&Native950ActionBar.revolution(p),"relogin restores mixed layout and mode");
            check(Integer.valueOf(Native950ActionBar.packed(6,264)).equals(f.varps.get(Native950ActionBar.VARP[13])),"free spell high row republished on native varp");
            f.level(Skills.CONSTRUCTION,50);f.level(Skills.MAGIC,1);p.getCombatDefinitions().setSpellBook(1);Native950Abilities.startGlobal(p);
            click(f,1430,66+13*13,-1,-1);check(travelling(p),"free bar hotkey works on ancient book during ability GCD");f.run(7);check(Native950HousingScene.inside(p),"free manual bar teleport reaches house");outside(f);
            p.setTeleBlockDelay(60000);click(f,1430,66+13*13,-1,-1);check(!travelling(p),"bar does not bypass teleblock");p.setTeleBlockDelay(0);
            Native950HousingTeleportAcceptance.controller(p,new Controller(){public void start(){}public boolean processButtonClick(int face,int component,int slot,int item,int packet){return false;}});
            click(f,1430,66+13*13,-1,-1);check(!travelling(p),"bar respects controller button refusal");Native950HousingTeleportAcceptance.controller(p,null);
            xp=f.xp(Skills.MAGIC);click(f,1459,1,264,-1);check(travelling(p),"free main row264 no longer dropped");f.run(7);check(Native950HousingScene.inside(p)&&f.xp(Skills.MAGIC)==xp,"free main teleport no MagicXP");outside(f);
            for(int face:new int[]{1461,1884,1885,1887,1886}){
                int hash=(face<<16)|1;ByteBuf option2=Unpooled.buffer(10);option2.writeByte((122+f.clientCipher.getAsInt())&255);option2.writeMedium(-1);
                option2.writeByte(hash>>>16);option2.writeByte(hash>>>24);option2.writeByte(hash);option2.writeByte(hash>>>8);option2.writeShort(264);f.send(option2);inputs++;
                check(!travelling(p),"popout op2 does not cast House Teleport on "+face);
            }
            p.getInterfaceManager().registerNativeOpen(590,1477,170);click(f,1461,1,264,-1);check(!travelling(p),"stale popout mount cannot cast");
            p.getInterfaceManager().registerNativeOpen(1461,1477,170);
            Native950HousingTeleportAcceptance.controller(p,new Controller(){public void start(){}public boolean processButtonClick(int face,int component,int slot,int item,int packet){player.getInterfaceManager().registerNativeOpen(590,1477,170);return true;}});
            click(f,1461,1,264,-1);check(!travelling(p),"popout callback replacing source mount cannot cast");Native950HousingTeleportAcceptance.controller(p,null);
            p.getInterfaceManager().registerNativeOpen(1461,1477,170);click(f,1461,1,264,-1);check(travelling(p),"popout op1 starts shared House Teleport journey");f.run(7);
            check(Native950HousingScene.inside(p),"popout op1 reaches owned house");outside(f);
            revolution(f);
        }finally{Native950Instances.releaseAll();}return null;}).get(120,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" House Teleport binding checks; "+inputs+" encrypted clicks/drags; main/HUD/bar, save roundtrip, source guards, free GCD and Revolution exclusion.");System.exit(0);
    }
    private static void revolution(Native950ProductionThirdPassAcceptance.Fixture f){
        Player p=f.player;f.level(Skills.ATTACK,60);p.getEquipment().getItems().set(3,new Item(1307));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return false;}public int damage(int maximum){return 0;}});
        Native950NpcCombatProfile profile=Native950NpcCombatCatalog.fromRunningCache(12353);NPC npc=NPC.createNative950(12353,new WorldTile(3258,3235,0),profile.size);World.addNative950Npc(npc);World.updateEntityRegion(npc);
        try{
            boolean reached=false;for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){WorldTile t=new WorldTile(npc.getX()+d[0],npc.getY()+d[1],0);if(World.isFloorFree(0,t.getX(),t.getY(),1)){p.setLocation(t);World.updateEntityRegion(p);if(Native950MeleeReach.canReachAdjacent(p,npc)){reached=true;break;}}}check(reached,"real Revolution fixture has adjacent target");
            p.resetMasks();p.unlock();combat.attach(p);combat.register(npc);Native950Abilities.reset(p);Native950ActionBar.command(p,new String[]{"mode","revolution"});
            drag(f,1461,1,264,-1,0);Native950ActionBar.command(p,new String[]{"2","punish"});Native950ActionBar.command(p,new String[]{"revo","2","basic"});
            check(combat.attack(p,npc)==null&&combat.offensiveTarget(p)==npc&&combat.abilityLoadout(p)!=null,"Revolution reaches actual bar scan");
            Native950OffensiveAbilities.revolution(p,npc);check(Native950OffensiveAbilities.pendingAbility(p)==Native950AbilityBook.byName("Punish")&&!travelling(p),"Revolution skips first-slot House Teleport and queues following real ability");
            Native950OffensiveAbilities.cancel(p);
        }finally{combat.detach(p);combat.clear();World.removeNPC(npc);}
    }
}
