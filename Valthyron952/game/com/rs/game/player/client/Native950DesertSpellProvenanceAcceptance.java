package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.network.protocol.modern950.Native950NpcMasks;
import com.rs.network.protocol.modern950.Native950PlayerMasks;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Captured encounter spell identity through actual basic flights and reentrant ability damage; also preserves the AV flight regression. */
public final class Native950DesertSpellProvenanceAcceptance {
    private static int checks,casts;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    private static final Native950MeleeCombat.Rolls ROLLS=new Native950MeleeCombat.Rolls(){
        public boolean accurate(long a,long d){return true;}public boolean hits(double chance){return true;}
        public int damage(int max){return 0;}public double unit(){return .5;}public double round(){return 1;}
    };
    public static void main(String[]args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950DesertSpellProvenanceAcceptance: "+checks+" typed asset/serialized AV checks and "+casts+" actual spell flights");System.exit(0);
    }
    private static void run()throws Exception{
        Native950MagicBasicPresentation.verify();Native950CombatGraphics.verify();
        List<Native950Magic.Spell> spells=new ArrayList<>(Native950Magic.spells());spells.addAll(Native950MagicBooks.spells());
        int rows=0;
        for(Native950Magic.Spell spell:spells)if(Native950Magic.autocastable(spell)){
            rows++;GeneralRequirementMap struct=GeneralRequirementMap.getMap(spell.struct);
            for(int seq:new int[]{spell.animation,spell.altAnimation})if(seq>0){
                Native950AbilityPresentation.Visual v=Native950MagicBasicPresentation.resolve(spell,seq);
                Map<Integer,Object> p=AnimationDefinitions.getAnimationDefinitions(seq).clientScriptData;
                check(v.cast==expected(p,struct,2920)&&v.impact==expected(p,struct,2933)&&v.projectile==expected(p,struct,2940),"exact spell/SEQ typed roles "+spell.struct+":"+seq);
            }
        }
        check(rows>=40,"standard, Ancient, Aurora and Senntisten spell catalog covered");
        Native950AbilityPresentation.Visual earth=Native950MagicBasicPresentation.resolve(Native950Magic.spell(14743),37270);
        check(earth.cast==8921&&earth.projectile==8922&&earth.impact==8923,"Earth Strike's three authored roles");
        Native950AbilityPresentation.Visual emerald=Native950MagicBasicPresentation.resolve(Native950Magic.spell(32246),18305);
        check(emerald.projectile==5776&&emerald.impact==5780,"Emerald Aurora roles come from spell struct despite untyped body SEQ");
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Player p=f.player;Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),ROLLS);
            NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
            try{
                for(int skill:new int[]{Skills.MAGIC,Skills.DEFENCE,Skills.HITPOINTS,Skills.PRAYER})f.level(skill,99);
                c.attach(p);c.register(n);Native950Abilities.attach(p);Native950Abilities.bootstrap(p);
                p.getInterfaceManager().registerNativeOpen(1430,1477,71);Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);Native950GameSettings.set(p,41504,0);
                for(int rune:Native950Magic.RUNE_IDS)f.give(rune,10000);
                for(int weapon:new int[]{1381,58486})for(int id:new int[]{14738,14741,14743,14746}){
                    prepare(p,c,n,weapon,id);Native950Magic.Spell spell=Native950Magic.selected(p);
                    int seq=p.getEquipment().hasTwoHandedWeapon()&&spell.altAnimation>0?spell.altAnimation:spell.animation;
                    Native950AbilityPresentation.Visual visual=Native950MagicBasicPresentation.resolve(spell,seq);
                    f.drain();f.output.clear();
                    for(int t=0;t<10&&Native950Abilities.adrenaline(p)==0;t++)step(f,c,n);
                    check(Native950Abilities.adrenaline(p)==90&&n.getHitpoints()==50000,"basic spell launches exactly once before impact "+id+" weapon"+weapon);
                    check(p.getNextAnimation()!=null&&p.getNextAnimation().getIds()[0]==seq,"weapon-specific body SEQ at actual launch "+id);
                    if(visual.cast>0)check(effect(p,visual.cast),"typed caster graphic survives player serializer "+id);
                    check(f.output.contains(ServerPacket.MAP_PROJANIM)==(visual.projectile>0),"projectile packet follows exact spell role "+id);
                    check(!effectPresent(n,visual.impact),"target effect is not published before impact "+id);
                    // Selecting another book/spell after launch cannot mutate the immutable flight's AV.
                    Native950MagicBooks.setBook(p,Native950MagicBooks.STANDARD);Native950Magic.setAutocast(p,14746);
                    for(int t=0;t<8&&n.getHitpoints()==50000;t++)step(f,c,n);
                    check(n.getHitpoints()<50000,"actual spell reaches target "+id);
                    if(visual.impact>0)check(effect(n,visual.impact),"captured target effect survives NPC serializer after autocast switch "+id);
                    Graphics old=n.getNextGraphics1();n.resetMasks();
                    if(old!=null)check(!Native950CombatGraphics.allows(n,old),"expired impact identity loses admission "+id);
                    casts++;
                }
                c.stop(p);final List<Native950BossFight.Incoming> received=new ArrayList<>();final boolean[] nested={false};
                Native950BossFight fight=c.attachEncounter(n,n.getNative950CombatProfile(),new Native950BossEncounter(){
                    public boolean aggressive(Native950BossFight f){return false;}
                    public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){received.add(hit);if(nested[0]){nested[0]=false;c.abilityHit(p,n,20,true,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.MAGIC,(Native950AbilityBook.Ability)null,false,Native950Magic.spell(14741));Native950Magic.setAutocast(p,14746);}}
                },null);
                check(fight!=null,"real encounter installed for boss projectile timing");
                for(boolean manual:new boolean[]{false,true})for(int weapon:new int[]{1381,58486}){
                    prepare(p,c,n,weapon,14741);received.clear();p.setHitpoints(500);f.drain();f.output.clear();
                    Native950Magic.Spell spell=Native950Magic.selected(p);int seq=p.getEquipment().hasTwoHandedWeapon()?spell.altAnimation:spell.animation;
                    Native950AbilityPresentation.Visual v=Native950MagicBasicPresentation.resolve(spell,seq);
                    if(manual){Native950ActionBar.command(p,new String[]{"1","magic basic attack"});f.nativeButton(1430,66,-1,-1);f.drain();check(Native950OffensiveAbilities.pendingAbility(p)==Native950AbilityBook.byRow(6,258),"encrypted manual Magic basic queues exact row");}
                    for(int t=0;t<10&&Native950Abilities.adrenaline(p)==0;t++)step(f,c,n);
                    check(Native950Abilities.adrenaline(p)==90&&n.getHitpoints()==50000&&p.getHitpoints()==500,"boss "+(manual?"manual":"automatic")+" basic launches without immediate damage or spell damage");
                    check(p.getNextAnimation()!=null&&p.getNextAnimation().getIds()[0]==seq&&f.output.contains(ServerPacket.MAP_PROJANIM),"boss basic emits captured body and projectile");
                    Native950Magic.setAutocast(p,14746);
                    for(int t=0;t<8&&n.getHitpoints()==50000;t++)step(f,c,n);
                    check(n.getHitpoints()<50000&&!Native950AncientMagicks.smoked(n),"boss impact owns captured Water spell after selecting Fire hp="+n.getHitpoints()+" player="+p.getHitpoints()+" incoming="+received.size());
                    check(effect(n,v.impact),"boss spell impact survives actual NPC serialization");check(!received.isEmpty()&&received.get(0).spell()==spell,"Encounter sees the exact launched Water spell after autocast changed");casts++;
                }
                c.stop(p);check(c.attack(p,n)==null,"Reentrant target admitted");received.clear();Native950Magic.setAutocast(p,14746);nested[0]=true;
                c.abilityHit(p,n,20,true,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.MAGIC,(Native950AbilityBook.Ability)null,false,Native950Magic.spell(14743));
                java.lang.reflect.Method drain=Native950BossCombat.class.getDeclaredMethod("drainReentrant");drain.setAccessible(true);drain.invoke(null);
                check(received.size()==2&&received.get(0).spell()==Native950Magic.spell(14743)&&received.get(1).spell()==Native950Magic.spell(14741),"Reentrant damage keeps two distinct captured spell identities after selection changes");
                received.clear();c.abilityHit(p,n,20,false,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.MAGIC);
                check(received.size()==1&&received.get(0).spell()==null,"Nonspell effect cannot borrow selected Fire spell provenance");
                f.level(Skills.NECROMANCY,120);p.getEquipment().getItems().set(3,new Item(55540));p.getEquipment().getItems().set(5,new Item(55542));f.give(Native950Conjures.ECTOPLASM,3);Native950Conjures.dismissAll(p);
                check(c.attack(p,n)==null&&Native950Conjures.conjure(p,Native950Conjures.SPIRITS.get(1)),"Actual Putrid Zombie is summoned with paid ectoplasm");
                for(int t=0;t<6;t++)Native950Conjures.tick(p);received.clear();check(Native950Conjures.command(p,1),"Actual materialised zombie accepts its command");for(int t=0;t<4;t++)Native950Conjures.tick(p);
                check(!Native950Conjures.active(p,1)&&received.stream().filter(h->h.kind()==Native950BossFight.Kind.CONJURE&&"Command Putrid Zombie".equals(h.ability())&&h.spell()==null).count()==1,"Genuine four-tick explosion carries exclusive command provenance; separate poison ticks retain their own kind");
                check(received.stream().allMatch(h->h.spell()==null&&(h.ability()==null||"Command Putrid Zombie".equals(h.ability()))),"Zombie poison cannot fabricate a spell or another command");
                Native950Conjures.dismissAll(p);received.clear();check(Native950Conjures.conjure(p,Native950Conjures.SPIRITS.get(0)),"Real skeleton summoned for unrelated source regression");for(int t=0;t<8;t++)Native950Conjures.tick(p);
                check(received.stream().anyMatch(h->h.kind()==Native950BossFight.Kind.CONJURE)&&received.stream().allMatch(h->h.ability()==null&&h.spell()==null),"Ordinary skeleton strikes never inherit zombie command or selected spell");Native950Conjures.dismissAll(p);
                f.drain();check(f.transport.terminalFailure()==null,"actual spell AV transport remains healthy");
            }finally{Native950Abilities.close(p);c.detach(p);c.clear();World.removeNative950Npc(n);}
        }
    }
    private static int expected(Map<Integer,Object> p,GeneralRequirementMap struct,int key){Object x=p==null?null:p.get(key);if(!(x instanceof Integer))x=struct.getValue(key);return x instanceof Integer&&(Integer)x>0&&(Integer)x<65535?(Integer)x:-1;}
    private static boolean effectPresent(Entity e,int id){if(id<=0)return false;for(Graphics g:new Graphics[]{e.getNextGraphics1(),e.getNextGraphics2(),e.getNextGraphics3(),e.getNextGraphics4()})if(g!=null&&g.getId()==id)return true;return false;}
    private static boolean effect(Entity e,int id){
        for(Graphics g:new Graphics[]{e.getNextGraphics1(),e.getNextGraphics2(),e.getNextGraphics3(),e.getNextGraphics4()})if(g!=null&&g.getId()==id){
            check(Native950CombatGraphics.allows(e,g),"exact queued effect owns native permission "+id);
            if(e instanceof Player){Native950PlayerMasks.Builder b=Native950PlayerMasks.builder();check(Native950PlayerEffects.append((Player)e,b).graphicsCount()>0,"caster graphic reaches player mask");check((b.build().maskBits()&Native950PlayerMasks.SPOTANIM_LIST)!=0,"caster wire spot mask set");}
            else{Native950NpcMasks.Update u=Native950EntityMasks.npcMasks((NPC)e,false);check(u!=null&&(u.mask()&Native950NpcMasks.MASK_SPOTANIMS)!=0&&Native950NpcMasks.maskBlock(u).length>8,"target wire mask contains typed effect");}
            return true;
        }
        return false;
    }
    private static void prepare(Player p,Native950MeleeCombat c,NPC n,int weapon,int id){
        c.stop(p);Native950Abilities.reset(p);Native950TargetModifiers.clear(n);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();p.resetMasks();World.updateEntityRegion(p);p.setHitpoints(990);n.setHitpoints(50000);n.resetMasks();n.setFreezeDelay(-1);n.setStunDelay(0);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(weapon));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);
        Native950Magic.Spell spell=Native950Magic.spell(id);Native950MagicBooks.setBook(p,spell.book);Native950Magic.setAutocast(p,id);
        check(Native950Magic.selected(p)!=null&&Native950Magic.selected(p).struct==id,"exact basic spell selected "+id);Native950Abilities.setAdrenaline(p,0);check(c.attack(p,n)==null,"spell flight encounter admitted "+id);
    }
    private static void step(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){f.player.resetMasks();n.resetMasks();Native950Abilities.tick(f.player);c.beforeMovement();c.afterMovement();f.drain();}
}
