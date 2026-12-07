package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.*;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real current-cache entities and production encrypted action/frame codecs; no account files or sockets. */
public final class Native950FamiliarCombatAcceptance {
    private static int checks,inputs,frames,ticks,animations;
    private static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);
        System.out.println("PASS familiar combat: "+checks+" checks, "+inputs+" encrypted inputs, "+frames+" decoded encrypted frames, "+ticks+" world ticks, "+animations+" verified animation masks; no live client pixels tested.");
    }
    private static void run(){
        Native950Familiars.verifyCacheBindings();check(Native950FamiliarCombat.size()==Native950FamiliarCombat.CATALOGUE,"62 evidence-backed combat profiles"); // SKILLS11P2 summoning: 25 + 37 wiki infobox rows
        try(Fixture f=new Fixture()){
            for(Native950Familiars.Profile row:Native950Familiars.profiles()){
                Native950FamiliarCombat.Profile combat=Native950FamiliarCombat.profile(row.pouchId);
                if(combat==null)continue;
                NPC familiar=f.summon(row.pouchId);
                check(familiar.getMaxHitpoints()==combat.row.lifePoints/10,"published real health "+row.name);
                familiar.setHitpoints(1);check(Native950Familiars.restoreHealth(f.p)&&familiar.getHitpoints()==familiar.getMaxHitpoints(),"obelisk restores real familiar health");
                check(Native950Familiars.specialPoints(f.p)==60,"new character starts with60 specialpoints");
                Native950Familiars.clear(f.p);f.clearMasks();
            }
            hellhound(f);wolf(f);titan(f,12790,12825,4,8190);titan(f,12822,12828,3,7954);
            ranged(f,34139,Hit.HitLook.RANGE_DAMAGE);ranged(f,34141,Hit.HitLook.MAGIC_DAMAGE);
            ranged(f,12790,Hit.HitLook.RANGE_DAMAGE);ranged(f,12822,Hit.HitLook.MAGIC_DAMAGE);
            cease(f,false);cease(f,true);
            refusals(f);
        }
    }
    private static void wolf(Fixture f){
        NPC familiar=f.summon(12047);NPC target=f.target(12353);
        f.place(familiar,target,true);f.publish();
        int hp=target.getHitpoints();f.step();check(target.getHitpoints()==hp,"idle familiar cannot acquire an unengaged target");
        f.place(familiar,target,false);WorldTile start=new WorldTile(familiar);f.publish();
        f.attack(target);check(f.combat.engagedTarget(f.p)==target,"encrypted Attack owns actual goblin encounter");
        double before=f.p.getSkills().getXp(Skills.ATTACK);
        for(int i=0;i<80&&target.getHitpoints()==hp;i++)f.step();
        check(!familiar.matches(start)&&Native950FamiliarCombat.reach(familiar,target,0),"melee familiar collision-follows admitted moving target start="+start+" now="+familiar+" target="+target+" hp="+target.getHitpoints()+" engaged="+f.combat.engagedTarget(f.p)+" famTarget="+f.combat.familiarTarget(f.p,familiar));
        check(target.getHitpoints()==hp-7,"wolf uses current720 raw damage =>7 engineHP");
        check(familiar.getNextAnimation()!=null&&familiar.getNextAnimation().getIds()[0]==8292,"wolf uses authored attack role8292");
        check(target.getMostDamageReceivedSourcePlayer()==f.p,"familiar damage assigns loot ownership to owner");
        check(f.p.getSkills().getXp(Skills.ATTACK)==before,"familiar damage waits for kill XP");
        int first=target.getHitpoints();for(int i=0;i<7;i++)f.step();
        check(target.getHitpoints()==first,"cache8tick attack cadence holds");
        f.step();check(target.getHitpoints()==first-7,"eighth tick allows second familiar hit");
        f.combat.cancelAttack(f.p);check(f.combat.engagedTarget(f.p)==null,"owner can stop their own autoattacks");
        for(int i=0;i<80&&!target.isDead();i++)f.step();
        check(target.isDead()&&target.isNative950DeathVisible(),"retaliating familiar can finish admitted encounter");
        check(f.p.getSkills().getXp(Skills.ATTACK)>before,"owner receives on-kill selected-style XP");
        double paid=f.p.getSkills().getXp(Skills.ATTACK);f.step();check(f.p.getSkills().getXp(Skills.ATTACK)==paid,"death/replayed tick cannot repay XP");
        check(f.combat.familiarStrike(f.p,familiar,target,100,0)==0,"dead-target replay cannot damage or grant rewards");
        f.retireTarget();Native950Familiars.clear(f.p);
    }
    // SKILLS11P2 summoning: a scroll used on the familiar now stores it ([[Summoning scrolls]]); casts use the scroll on the opponent.
    private static void titan(Fixture f,int pouch,int scroll,int hits,int animation){
        NPC familiar=f.summon(pouch);NPC target=f.target(112);
        f.place(familiar,target,true);f.publish();f.attack(target);f.step();
        target.setHitpoints(target.getMaxHitpoints());target.resetMasks();familiar.resetMasks();
        f.p.getInventory().items.set(1,new Item(scroll,20));f.p.getInventory().items.set(7,new Item(scroll,20));
        f.input.afterMovement();f.drain();f.input.beginTick();
        int hp=target.getHitpoints(),points=Native950Familiars.specialPoints(f.p);
        f.scroll(target,7,scroll);
        int max=Native950FamiliarCombat.profile(pouch).damage[0]/100;
        check(target.getNextHits().size()==hits,"special emits exact hit count "+scroll);
        check(target.getHitpoints()==hp-max*hits,"special damage uses current-cache maximum "+scroll);
        check(f.p.getInventory().getItem(1).getAmount()==20&&f.p.getInventory().getItem(7).getAmount()==19,"only exact selected scroll stack consumed");
        check(Native950Familiars.specialPoints(f.p)==points-18,"verified18point cost "+scroll);
        check(familiar.getNextAnimation()!=null&&familiar.getNextAnimation().getIds()[0]==animation,"verified special animation "+scroll);
        f.publish();
        f.input.beginTick();f.scroll(target,7,scroll);
        check(f.p.getInventory().getItem(7).getAmount()==19&&Native950Familiars.specialPoints(f.p)==points-18,"same-tick replay blocked");
        int cooldown=scroll==12825?10:8;f.combat.stop(f.p);f.p.lock();
        for(int i=1;i<cooldown;i++)f.step();
        f.p.unlock();f.attack(target);target.setHitpoints(target.getMaxHitpoints());f.place(familiar,target,true);
        f.combat.familiarStrike(f.p,familiar,target,0,0);target.resetMasks();
        f.input.beginTick();f.scroll(target,7,scroll);check(f.p.getInventory().getItem(7).getAmount()==19,"cooldown remains until exact boundary");
        f.step();target.setHitpoints(target.getMaxHitpoints());target.resetMasks();
        if(scroll==12825){f.place(familiar,target,false);f.publish();}
        f.input.beginTick();f.scroll(target,7,scroll);check(f.p.getInventory().getItem(7).getAmount()==18,"exact cooldown boundary accepts next cast");
        for(Hit hit:target.getNextHits())check(hit.getLook()==(scroll==12825?Hit.HitLook.RANGE_DAMAGE:Hit.HitLook.MELEE_DAMAGE),"special style follows proven proximity rule");
        f.retireTarget();Native950Familiars.clear(f.p);f.p.getInventory().items.set(1,null);f.p.getInventory().items.set(7,null);
        Native950Familiars.restoreSpecial(f.p,60);
    }
    private static void ranged(Fixture f,int pouch,Hit.HitLook look){
        NPC familiar=f.summon(pouch);NPC target=f.target(112);
        f.place(familiar,target,false);f.publish();f.attack(target);f.step();
        boolean found=false;for(Hit hit:target.getNextHits())if(hit.getSource()==familiar){found=true;check(hit.getLook()==look,"familiar native attack style");}
        check(found,"ranged/magic familiar attacks actual encounter across clear distance");
        f.retireTarget();Native950Familiars.clear(f.p);
    }
    private static void hellhound(Fixture f){
        NPC familiar=f.summon(Native950Hellhound.POUCH),source=f.target(112);
        familiar.setLocation(new WorldTile(f.p.getX()+16,f.p.getY(),f.p.getPlane()));familiar.resetMasks();
        f.p.setHitpoints(f.p.getMaxHitpoints());int hp=f.p.getHitpoints();
        check(f.combat.damage(source,f.p,100,Hit.HitLook.REGULAR_DAMAGE)==80&&f.p.getHitpoints()==hp-80&&familiar.getHitpoints()==1980,"Hellhound transfers20% at inclusive16square boundary");
        familiar.setLocation(new WorldTile(f.p.getX()+17,f.p.getY(),f.p.getPlane()));
        check(f.combat.damage(source,f.p,100,Hit.HitLook.REGULAR_DAMAGE)==100&&familiar.getHitpoints()==1980,"Hellhound cannot absorb beyond16squares");
        familiar.setLocation(new WorldTile(f.p.getX()+1,f.p.getY(),f.p.getPlane()));f.p.lock();
        check(f.combat.damage(source,f.p,100,Hit.HitLook.REGULAR_DAMAGE)==80&&familiar.getHitpoints()==1960,"owner movement/action lock does not disable passive protection");f.p.unlock();
        EmbeddedChannel otherChannel=new EmbeddedChannel();
        try{
            Player attacker=Player.createNative950("hellhound-pvp",new WorldTile(f.p),otherChannel);attacker.setActive(true);
            check(f.combat.damage(attacker,f.p,100,Hit.HitLook.REGULAR_DAMAGE)==100&&familiar.getHitpoints()==1960,"PvM Hellhound change preserves existing player-versus-player damage");
        }finally{otherChannel.finishAndReleaseAll();}
        f.p.getInventory().items.set(7,new Item(Native950Hellhound.SCROLL,3));Native950Familiars.restoreSpecial(f.p,60);
        familiar.setHitpoints(1500);double xp=f.p.getSkills().getXp(Skills.SUMMONING);
        check(Native950FamiliarSpecials.isScroll(Native950Hellhound.SCROLL)&&Native950FamiliarSpecials.matches(Native950Hellhound.SCROLL,Native950Hellhound.POUCH),"verified20scroll conversion registers exact Ancient owner");
        check(Native950FamiliarSpecials.use(f.p,familiar,7,Native950Hellhound.SCROLL).contains("restores")&&familiar.getHitpoints()==1700,"Soul Food heals2000LP on the familiar");
        check(f.p.getInventory().getItem(7).getAmount()==2&&Native950Familiars.specialPoints(f.p)==40&&f.p.getSkills().getXp(Skills.SUMMONING)>xp,"Soul Food pays selectedscroll,20points andcurrentdetailedWikiXP");
        familiar.setHitpoints(2000);Native950FamiliarSpecials.use(f.p,familiar,7,Native950Hellhound.SCROLL);
        check(f.p.getInventory().getItem(7).getAmount()==2&&Native950Familiars.specialPoints(f.p)==40,"fullhealth familiar refuses withoutpayment");
        check(Native950FamiliarScrollStore.mode(Native950Hellhound.SCROLL)==Native950FamiliarScrollStore.Mode.NONE,"Hellhound storedscrolls neverautofire");
        f.p.setHitpoints(f.p.getMaxHitpoints());familiar.setHitpoints(1);
        check(f.combat.damage(source,f.p,1000,Hit.HitLook.REGULAR_DAMAGE)==800&&familiar.isDead(),"lethal familiar transfer still absorbs20% beforeplayerHPclamp");
        check(f.combat.damage(source,f.p,100,Hit.HitLook.REGULAR_DAMAGE)==100,"dead familiar cannot absorb asecondhit");
        f.retireTarget();Native950Familiars.clear(f.p);f.p.setHitpoints(f.p.getMaxHitpoints());f.p.getInventory().items.set(7,null);
    }
    /** Cease37076078 pauses owned familiars for ten ticks while preserving target selection. */
    private static void cease(Fixture f,boolean boss){
        Native950Abilities.attach(f.p);Native950Abilities.bootstrap(f.p);f.p.getInterfaceManager().registerNativeOpen(1430,1477,71);
        try{
            NPC familiar=f.summon(12790),target=f.target(112);
            if(boss){Native950BossFight fight=f.combat.attachEncounter(target,target.getNative950CombatProfile(),new Native950BossEncounter(){},null);fight.setNextAttack(100000);}
            f.place(familiar,target,true);f.publish();f.attack(target);f.step();target.setHitpoints(target.getMaxHitpoints());
            f.p.getInventory().items.set(7,new Item(12825,20));Native950Familiars.restoreSpecial(f.p,60);f.input.afterMovement();f.drain();
            f.cease();int hp=target.getHitpoints();
            check(Native950DefensiveAbilities.effectRemaining(f.p,18)==10,"encrypted Cease starts exact ten-tick familiar pause boss="+boss);
            check(f.combat.engagedTarget(f.p)==target&&Native950Familiars.owner(familiar)==f.p,"Cease preserves target selection and familiar ownership boss="+boss);
            check(f.combat.familiarTarget(f.p,familiar)==null,"Cease denies familiar target admission boss="+boss);
            f.input.beginTick();f.scroll(target,7,12825);
            check(f.p.getInventory().getItem(7).getAmount()==20&&Native950Familiars.specialPoints(f.p)==60&&target.getHitpoints()==hp,"paused familiar scroll spends nothing boss="+boss);
            for(int i=1;i<10;i++){
                f.step();check(Native950DefensiveAbilities.effectRemaining(f.p,18)==10-i&&target.getHitpoints()==hp,"familiar remains paused through tick"+i+" boss="+boss);
            }
            f.step();check(!Native950DefensiveAbilities.ceasing(f.p)&&target.getHitpoints()<hp,"familiar resumes on exact tenth tick boss="+boss);
            target.setHitpoints(target.getMaxHitpoints());f.cease();check(Native950DefensiveAbilities.ceasing(f.p),"second Cease activates boss="+boss);
            f.attack(target);check(!Native950DefensiveAbilities.ceasing(f.p)&&f.combat.familiarTarget(f.p,familiar)==target,"explicit owner attack immediately cancels familiar pause boss="+boss);
            f.place(familiar,target,true);f.input.beginTick();f.scroll(target,7,12825);
            check(f.p.getInventory().getItem(7).getAmount()==19&&Native950Familiars.specialPoints(f.p)==42,"resumed familiar can spend one real scroll boss="+boss);
            f.retireTarget();Native950Familiars.clear(f.p);f.p.getInventory().items.set(7,null);Native950Familiars.restoreSpecial(f.p,60);
        }finally{Native950Abilities.close(f.p);}
    }
    private static void refusals(Fixture f){
        NPC familiar=f.summon(12790);NPC target=f.target(112);
        f.place(familiar,target,true);f.publish();f.attack(target);f.step();
        f.p.getInventory().items.set(7,new Item(12825,20));f.input.afterMovement();f.drain();
        Native950Familiars.restoreSpecial(f.p,60);
        int hp=target.getHitpoints();
        f.p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canHit(Entity target){return false;}});
        f.input.beginTick();f.scroll(target,7,12825);
        check(f.p.getInventory().getItem(7).getAmount()==20&&Native950Familiars.specialPoints(f.p)==60&&target.getHitpoints()==hp,"controller rejection consumes nothing");
        f.p.getControlerManager().forceStop();
        for(int mutation=0;mutation<3;mutation++){
            final int kind=mutation;
            f.p.getControlerManager().startControler(new Controller(){
                boolean changed;public void start(){}
                public boolean canHit(Entity victim){
                    if(!changed){changed=true;
                        if(kind==0)player.getInventory().items.set(7,new Item(12825,20));
                        else if(kind==1)player.setNextWorldTile(new WorldTile(3217,3258,0));
                        else target.setNextWorldTile(new WorldTile(target.getX()+1,target.getY(),0));
                    }return true;
                }
            });
            f.input.beginTick();f.scroll(target,7,12825);
            check(f.p.getInventory().getItem(7).getAmount()==20&&Native950Familiars.specialPoints(f.p)==60&&target.getHitpoints()==hp,"controller mutation rejects exact slot/teleport before payment");
            f.p.getControlerManager().forceStop();f.p.setNextWorldTile(null);target.setNextWorldTile(null);
        }
        f.combat.stop(f.p);f.input.beginTick();f.scroll(target,7,12825);
        check(f.p.getInventory().getItem(7).getAmount()==20&&Native950Familiars.specialPoints(f.p)==60,"no target spends no scroll/points");
        f.attack(target);f.combat.familiarStrike(f.p,familiar,target,0,0);
        WorldTile heldPosition=new WorldTile(familiar);familiar.setLocation(new WorldTile(target.getX()-15,target.getY(),0));World.updateEntityRegion(familiar);
        check(Native950FamiliarCombat.special(f.p,familiar,7,12825).contains("range")||Native950Familiars.specialPoints(f.p)==60,"out of reach cast rejected");
        check(f.p.getInventory().getItem(7).getAmount()==20&&Native950Familiars.specialPoints(f.p)==60,"out of reach spends nothing");
        familiar.setLocation(heldPosition);World.updateEntityRegion(familiar);familiar.resetMasks();
        f.p.getInventory().items.set(7,new Item(12828,20));f.input.afterMovement();f.drain();f.input.beginTick();f.scroll(target,7,12828);
        check(f.p.getInventory().getItem(7).getAmount()==20&&Native950Familiars.specialPoints(f.p)==60,"wrong familiar's scroll stays untouched");
        f.p.getInventory().items.set(7,new Item(12825,20));Native950Familiars.restoreSpecial(f.p,17);f.input.afterMovement();f.drain();f.input.beginTick();f.scroll(target,7,12825);
        check(f.p.getInventory().getItem(7).getAmount()==20&&Native950Familiars.specialPoints(f.p)==17,"insufficient points spends nothing");
        Native950Familiars.restoreSpecial(f.p,60);
        EmbeddedChannel otherChannel=new EmbeddedChannel();Player other=Player.createNative950("famother",f.p.transform(0,1,0),otherChannel);
        other.setActive(true);World.addNative950Player(other,2);World.updateEntityRegion(other);
        Native950Containers otherItems=new Native950Containers(other,new Native950ItemCatalog(Collections.emptyList()).withLegacyDrops());Native950Skilling.attach(other,otherItems);
        other.getSkills().setXpWithoutRefresh(Skills.SUMMONING,Skills.getXPForLevel(Skills.SUMMONING,99));other.getSkills().setLevelWithoutRefresh(Skills.SUMMONING,99);
        try{
            other.getInventory().items.set(0,new Item(12790));check(Native950Familiars.summon(other,0,Native950Familiars.profile(12790))==null,"second real owner summons");
            NPC otherFamiliar=Native950Familiars.current(other);f.publish();f.input.beginTick();f.scroll(otherFamiliar,7,12825);
            check(f.p.getInventory().getItem(7).getAmount()==20&&Native950Familiars.specialPoints(f.p)==60&&Native950Familiars.specialPoints(other)==60,"encrypted foreign familiar command cannot spend or damage");
        }finally{Native950Familiars.clear(other);Native950Skilling.detach(other);World.removeNative950Player(other);otherChannel.finishAndReleaseAll();}
        f.p.setHitpoints(0);check(f.combat.familiarTarget(f.p,familiar)==null,"dead owner cannot command damage");f.p.setHitpoints(f.p.getMaxHitpoints());
        f.p.lock();check(f.combat.familiarTarget(f.p,familiar)==null,"locked owner cannot command damage");f.p.unlock();
        f.p.setNextWorldTile(new WorldTile(3217,3258,0));check(f.combat.familiarTarget(f.p,familiar)==null,"pending teleport cannot command damage");f.p.setNextWorldTile(null);
        f.p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canSummonFamiliar(){return false;}});
        int life=Native950Familiars.snapshot(f.p)[1];Native950Familiars.tick(f.p);
        check(!World.containsNPC(familiar)&&Native950Familiars.current(f.p)==null&&Native950Familiars.snapshot(f.p)[1]==life,"restricted area removes combat entity and pauses timer");
        f.p.getControlerManager().forceStop();Native950Familiars.tick(f.p);NPC restored=Native950Familiars.current(f.p);
        check(restored!=null&&restored!=familiar&&Native950Familiars.specialPoints(f.p)==60,"area exit restores exact owned profile and points");
        f.retireTarget();Native950Familiars.onLogout(f.p);
        check(!World.containsNPC(restored)&&Native950Familiars.owner(restored)==null,"logout removes owner mapping and world entity");
        f.p.setActive(false);int points=Native950Familiars.specialPoints(f.p);for(int i=0;i<60;i++)Native950Familiars.tick(f.p);
        check(Native950Familiars.specialPoints(f.p)==points&&Native950Familiars.current(f.p)==null,"offline ticks neither respawn nor regenerate");
        f.p.setActive(true);Native950Familiars.clear(f.p);
        NPC noncombat=f.summon(12021);check(noncombat.getNative950CombatProfile()==null,"beaver retains noncombat lifecycle without fabricated combat");
        Native950Familiars.clear(f.p);
    }
    private static final class Fixture implements AutoCloseable{
        final int[] in={9,5,1,7},out={59,55,51,57};
        final Native950Isaac client=new Native950Isaac(in),server=new Native950Isaac(out);
        final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(in),new Native950Isaac(out),Thread.currentThread());
        final EmbeddedChannel channel=new EmbeddedChannel(transport);
        final Player p;final Native950Interactions input;final Native950NpcView view=new Native950NpcView(null,null);
        final Native950MeleeCombat combat;NPC target;int roll;
        Fixture(){
            p=Player.createNative950("famcombat",new WorldTile(3259,3235,0),channel);
            p.setActive(true);p.setRunning(false);Native950World.installVarpSink(p);
            World.addNative950Player(p,1);World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();
            for(int skill:new int[]{Skills.SUMMONING,Skills.HITPOINTS}){p.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,99));p.getSkills().setLevelWithoutRefresh(skill,99);}
            p.setHitpoints(p.getMaxHitpoints());p.addFoodDelay(1000000);
            Native950ItemCatalog items=new Native950ItemCatalog(Collections.emptyList()).withLegacyDrops();
            Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
            input=new Native950Interactions(p,channel,new Native950Content(items,bank),null,view);input.bootstrap();
            combat=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){
                public boolean accurate(long a,long b){return true;}public int damage(int max){roll=-1;return 0;}
                public double unit(){return (roll++&1)==0?0:1;}
            });combat.attach(p);drain();clearMasks();
        }
        NPC summon(int pouch){
            p.resetWalkSteps();p.resetMasks();p.getSkills().restoreSummoning();p.getInventory().items.set(0,new Item(pouch));
            input.afterMovement();drain();input.beginTick();
            int hash=(1473<<16)|5;ByteBuf b=Unpooled.buffer();b.writeByte((18+client.getAsInt())&255).writeMedium(pouch);
            b.writeByte(hash>>>16).writeByte(hash>>>24).writeByte(hash).writeByte(hash>>>8).writeShort(0);send(b);
            NPC familiar=Native950Familiars.current(p);check(familiar!=null&&p.getInventory().getItem(0)==null,"encrypted exact pouch summon "+pouch);publish();return familiar;
        }
        NPC target(int id){
            retireTarget();Native950NpcCombatProfile profile=Native950NpcCombatCatalog.fromRunningCache(id);check(profile!=null,"real target profile "+id);
            WorldTile home=null;
            for(int radius=0;radius<=12&&home==null;radius++)for(int dx=-radius;dx<=radius&&home==null;dx++)for(int dy=-radius;dy<=radius;dy++){
                int x=3258+dx,y=3235+dy;
                if(Native950MeleeReach.clearFootprint(new WorldTile(x,y,0),profile.size)&&Native950MeleeReach.clearFootprint(new WorldTile(x+profile.size,y,0),1)){home=new WorldTile(x,y,0);break;}
            }
            check(home!=null,"real clear target footprint");p.setLocation(new WorldTile(home.getX()+profile.size,home.getY(),0));World.updateEntityRegion(p);p.resetMasks();
            target=NPC.createNative950(id,home,profile.size);World.addNative950Npc(target);World.updateEntityRegion(target);combat.register(target);
            check(combat.supports(target),"real target registered "+id);publish();return target;
        }
        void place(NPC familiar,NPC opponent,boolean adjacent){
            for(int dx=-7;dx<=7;dx++)for(int dy=-7;dy<=7;dy++){
                int x=opponent.getX()+dx,y=opponent.getY()+dy;if(!World.isFloorFree(0,x,y,familiar.getSize()))continue;
                if(x<=p.getX()&&x+familiar.getSize()>p.getX()&&y<=p.getY()&&y+familiar.getSize()>p.getY())continue;
                familiar.setLocation(new WorldTile(x,y,0));World.updateEntityRegion(familiar);familiar.resetMasks();familiar.resetWalkSteps();
                if(adjacent?Native950FamiliarCombat.reach(familiar,opponent,0):
                    Math.max(Math.abs(dx),Math.abs(dy))>=4&&Native950FamiliarCombat.reach(familiar,opponent,1))return;
            }
            throw new AssertionError("No verified clear familiar position");
        }
        void attack(NPC npc){input.beginTick();ByteBuf b=Unpooled.buffer();b.writeByte((92+client.getAsInt())&255).writeByte(0).writeByte(npc.getIndex()>>>8).writeByte(npc.getIndex()+128);send(b);}
        void scroll(NPC npc,int slot,int id){roll=0;ByteBuf b=Unpooled.buffer();b.writeByte((19+client.getAsInt())&255).writeShort(npc.getIndex()).writeMediumLE(id).writeByte(0).writeShortLE(slot).writeInt((1473<<16)|5);send(b);}
        void cease(){Native950ActionBar.command(p,new String[]{"1","Cease"});input.beginTick();int hash=(1430<<16)|66;ByteBuf b=Unpooled.buffer();b.writeByte((18+client.getAsInt())&255).writeMedium(-1).writeByte(hash>>>16).writeByte(hash>>>24).writeByte(hash).writeByte(hash>>>8).writeShort(-1);send(b);}
        void send(ByteBuf b){channel.writeInbound(b);channel.runPendingTasks();check(transport.drainActions(a->{inputs++;input.handle(a);})==1,"one encrypted action decoded");drain();}
        void step(){
            clearMasks();input.beginTick();if(Native950Abilities.attached(p))Native950Abilities.tick(p);combat.beforeMovement();p.processMovement();Native950Familiars.tick(p);
            if(target!=null)target.processNative950Movement();NPC familiar=Native950Familiars.current(p);if(familiar!=null)familiar.processNative950Movement();
            combat.afterMovement();input.afterMovement();publish();ticks++;
        }
        void publish(){
            NPC familiar=Native950Familiars.current(p);if(familiar!=null&&familiar.getNextAnimation()!=null){
                long refused=Native950EntityMasks.refusals();
                com.rs.network.protocol.modern950.Native950NpcMasks.Update update=Native950EntityMasks.npcMasks(familiar,false,p);
                check(update!=null&&(update.mask()&8)!=0&&Native950EntityMasks.refusals()==refused,"native familiar animation mask accepted");animations++;
            }
            view.synchronize(p,channel,15,false);drain();
        }
        void clearMasks(){p.resetMasks();if(target!=null)target.resetMasks();NPC familiar=Native950Familiars.current(p);if(familiar!=null)familiar.resetMasks();}
        void retireTarget(){combat.stop(p);if(target!=null){World.removeNative950Npc(target);target=null;}}
        void drain(){
            channel.flush();channel.runPendingTasks();Object message;
            while((message=channel.readOutbound())!=null)try{
                check(message instanceof ByteBuf,"actual encoded frame");ByteBuf b=(ByteBuf)message;
                while(b.isReadable()){
                    int opcode=(b.readUnsignedByte()-server.getAsInt())&255;if(opcode>=128)opcode=((opcode-128)<<8)|((b.readUnsignedByte()-server.getAsInt())&255);
                    ServerPacket type=null;for(ServerPacket t:ServerPacket.values())if(t.opcode()==opcode){type=t;break;}check(type!=null,"known encrypted frame");
                    int n=type.size();if(n==-1)n=b.readUnsignedByte();else if(n==-2)n=b.readUnsignedShort();check(n>=0&&n<=b.readableBytes(),"verified frame boundary");b.skipBytes(n);frames++;
                }
            }finally{ReferenceCountUtil.release(message);}
            channel.checkException();check(transport.terminalFailure()==null,"transport healthy");
        }
        public void close(){p.getControlerManager().forceStop();retireTarget();Native950Familiars.clear(p);combat.clear();input.close();view.close();World.removeNative950Player(p);channel.finishAndReleaseAll();}
    }
}
