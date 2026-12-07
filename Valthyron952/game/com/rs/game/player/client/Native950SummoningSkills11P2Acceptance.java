package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.*;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS11P2 summoning acceptance (29 Sep 2026). Real current cache (2721), the production encrypted action/frame codecs and
 * real world ticks (the Native950FamiliarCombatAcceptance fixture; combat rolls pinned so every landed hit is the maximum).
 * <ul>
 * <li>The 37 new familiar combat profiles against each familiar page's {{Infobox Monster}} (LP, levels, style) and summoned
 * with those life points.</li>
 * <li>Eight newly profiled familiars cast their combat scroll by an encrypted scroll-on-opponent click on a real Moss giant:
 * each scroll page's maximum hit / hit count / effect, and its exact special-point cost and Summoning XP.</li>
 * <li>Scroll storage: 500 stored by an encrypted scroll-on-familiar click, the 501st refused; "seconds" autofire on the exact
 * tick interval; "familiar attacks" autofire on the familiar's own swing; a familiar that cannot autofire refuses; stored
 * scrolls return on dismissal; the tag 115 save block validation.</li>
 * <li>Multichop on a real map tree (0-3 logs, no Woodcutting XP), Dig for Soil, Venom Shot.</li>
 * <li>Pass-1 fixes: Egg Spawn 8 eggs (was 5), Ring of Fire extra targets, the ring of charos (a) cape price, the spirit cape's
 * -20% special cost, the summoning potion's 15 special move points on the native familiar.</li>
 * </ul>
 * On master f15ca7d the new familiars have no combat profile and the scroll store does not exist, so this program fails there.
 */
public final class Native950SummoningSkills11P2Acceptance {
    private static int checks,inputs,frames,ticks,animations;
    private static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);
        System.out.println("PASS Summoning skills11 pass 2: "+checks+" checks, "+inputs+" encrypted inputs, "+frames+" decoded frames, "+ticks+" world ticks, "+animations+" familiar animation masks.");
    }

    /** {pouch, wiki LP, attack, ranged, magic, defence, primary style 0/1/2} from each familiar page's {{Infobox Monster}}. */
    static final int[][] WIKI_ROWS={
        {12019,3500,12,12,12,11,1},{12808,3200,20,20,20,18,2},{12063,9500,23,23,23,20,0},{12800,3900,27,27,27,24,0},
        {12053,4100,28,28,28,25,0},{12051,5200,38,38,38,34,1},{12095,5300,39,39,39,35,2},{12097,5300,39,39,39,35,2},
        {12099,5300,39,39,39,35,2},{12101,5300,39,39,39,35,2},{12103,5300,39,39,39,35,2},{12105,5300,39,39,39,35,2},
        {12107,5300,39,39,39,35,2},{12035,24000,49,49,49,44,2},{12027,6500,50,50,50,44,0},{12812,6700,52,52,52,46,0},
        {12784,6700,52,52,52,46,0},{12810,6700,52,52,52,46,0},{12023,6800,53,53,53,47,1},{12085,7100,55,55,55,49,2},
        {12045,9000,72,72,72,64,0},{12123,7600,60,60,60,53,0},{12057,8100,64,64,64,57,0},{14623,8200,65,65,65,58,2},
        {34852,9400,76,76,76,68,2},{12069,8400,67,67,67,60,0},{12011,8500,68,68,68,60,0},{12782,8600,69,69,69,61,1},
        {12794,8700,70,70,70,62,0},{12013,8800,71,71,71,63,0},{12017,9300,75,75,75,67,0},{12788,9300,75,75,75,67,0},
        {12776,9500,77,77,77,68,0},{31410,20000,80,75,75,80,0},{31412,20000,75,80,75,75,1},{31414,20000,75,75,80,80,2},
        {12786,9900,81,81,81,72,1}};

    private static void run(){
        Native950Familiars.verifyCacheBindings();
        check(Native950FamiliarCombat.size()==63&&Native950FamiliarCombat.CATALOGUE==63,"63 familiar combat profiles (25 + 37 + Hellhound)");
        try(Fixture f=new Fixture()){
            catalogue(f);
            strikes(f);
            storage(f);
            autofireSeconds(f);
            autofireAttacks(f);
            objects(f);
            passOneFixes(f);
        }
    }

    private static void catalogue(Fixture f){
        check(WIKI_ROWS.length==37,"37 new rows");
        for(int[] w:WIKI_ROWS){
            Native950FamiliarCombat.Profile c=Native950FamiliarCombat.profile(w[0]);
            check(c!=null,"combat profile for pouch "+w[0]);
            check(c.row.lifePoints==w[1]&&c.row.levels[0]==w[2]&&c.row.levels[1]==w[3]&&c.row.levels[2]==w[4]&&c.row.defence==w[5]&&c.row.style==w[6],"wiki infobox row "+w[0]);
        }
        check(Native950FamiliarCombat.profile(31416)==null,"ice nihil (Necromancy style) stays without a profile");
        for(int pouch:new int[]{12019,12794,31410,34852}){
            NPC familiar=f.summon(pouch);
            check(familiar.getMaxHitpoints()==Native950FamiliarCombat.profile(pouch).row.lifePoints/10,"summoned with the wiki life points "+pouch);
            Native950Familiars.clear(f.p);
        }
    }

    /** One scroll-on-opponent cast; returns the damage dealt to the target (engine hit points). */
    static int cast(Fixture f,int pouch,int scroll,int cost,double xp,NPC[] out){
        NPC familiar=f.summon(pouch);NPC target=f.target(112);out[0]=target;
        boolean melee=Native950FamiliarCombatScrolls.spec(scroll).style==0;
        f.place(familiar,target,melee);f.publish();f.attack(target);f.step();
        if(!Native950FamiliarCombat.reach(familiar,target,melee?0:2)){f.place(familiar,target,melee);f.publish();}
        target.setHitpoints(target.getMaxHitpoints());target.resetMasks();familiar.resetMasks();
        f.p.getInventory().items.set(7,new Item(scroll,20));Native950Familiars.restoreSpecial(f.p,60);
        f.input.afterMovement();f.drain();f.input.beginTick();
        int hp=target.getHitpoints();double before=f.p.getSkills().getXp(Skills.SUMMONING);
        f.scroll(target,7,scroll);
        check(f.p.getInventory().getItem(7).getAmount()==19,"exactly one scroll spent "+scroll);
        check(Native950Familiars.specialPoints(f.p)==60-cost,"wiki cost "+cost+" for "+scroll+" got "+(60-Native950Familiars.specialPoints(f.p)));
        check(Math.abs(f.p.getSkills().getXp(Skills.SUMMONING)-before-xp)<1e-6,"wiki XP "+xp+" for "+scroll);
        return hp-target.getHitpoints();
    }
    static void done(Fixture f){f.retireTarget();Native950Familiars.clear(f.p);f.p.getInventory().items.set(7,null);Native950Familiars.restoreSpecial(f.p,60);}

    private static void strikes(Fixture f){
        NPC[] t=new NPC[1];
        check(Native950NpcCombatCatalog.fromRunningCache(112).hp>=330,"Moss giant survives the tests' largest cast");
        // [[Thorny Snail scroll (Slime Spray)]] "up to 80 life points": 8 engine hit points at the pinned maximum roll.
        check(cast(f,12019,12459,3,0.2,t)==8,"Slime Spray wiki cap 80");done(f);
        // [[Spirit Jelly scroll (Dissolve)]] "up to 720 magic damage".
        check(cast(f,12027,12453,6,5.5,t)==72,"Dissolve wiki cap 720");done(f);
        // [[Talon Beast scroll (Deadly Claw)]] "hits 3 times, each hit dealing up to 1,008 damage".
        check(cast(f,12794,12831,6,11.4,t)==300&&t[0].getNextHits().size()==3,"Deadly Claw 3 x 1,008");done(f);
        // [[Spirit Dagannoth scroll (Spike Shot)]] "stunning them for 2 ticks and dealing up to 1,080 magic damage".
        check(cast(f,12017,12456,6,4.1,t)==108&&t[0].isStunned(),"Spike Shot 1,080 and stun");done(f);
        // [[Spirit Kyatt scroll (Ambush)]] "up to 300% damage of a regular attack": 3 x 748.8.
        check(cast(f,12812,12836,3,5.7,t)==224,"Ambush 3 x regular maximum");done(f);
        // [[Spirit Graahk scroll (Goad)]] "strikes the target twice": 2 x 748.8.
        check(cast(f,12810,12835,3,5.7,t)==148&&t[0].getNextHits().size()==2,"Goad two hits");done(f);
        // [[Vampyre Bat scroll (Vampyre Touch)]] "healing the player for 50% of the damage dealt" (403.2 -> 40, heal 20).
        f.p.setHitpoints(500);
        int dealt=cast(f,12053,12447,4,1.5,t);
        check(dealt==40&&f.p.getHitpoints()==520,"Vampyre Touch heals half: dealt "+dealt+" hp "+f.p.getHitpoints());done(f);f.p.setHitpoints(f.p.getMaxHitpoints());
        // [[Abyssal Parasite scroll (Abyssal Drain)]] "restores the player's prayer points by up to 50".
        f.p.getSkills().setXpWithoutRefresh(Skills.PRAYER,Skills.getXPForLevel(Skills.PRAYER,99));f.p.getSkills().setLevelWithoutRefresh(Skills.PRAYER,99);
        f.p.getPrayer().setPrayerpoints(100);
        check(cast(f,12035,12454,6,1.1,t)==70&&f.p.getPrayer().getPrayerpoints()==150,"Abyssal Drain 705.6 damage and +50 prayer: "+f.p.getPrayer().getPrayerpoints());done(f);
        // A scroll used on a creature the familiar is not fighting spends nothing.
        NPC familiar=f.summon(12019);NPC target=f.target(112);f.place(familiar,target,true);f.publish();
        f.p.getInventory().items.set(7,new Item(12459,5));f.input.afterMovement();f.drain();f.input.beginTick();
        f.scroll(target,7,12459);
        check(f.p.getInventory().getItem(7).getAmount()==5&&Native950Familiars.specialPoints(f.p)==60,"no fight: scroll untouched");
        done(f);
    }

    private static void storage(Fixture f){
        NPC bird=f.summon(12007);f.publish();f.publish();
        f.p.getInventory().items.set(7,new Item(12441,520));f.input.afterMovement();f.drain();f.input.beginTick();
        f.scroll(bird,7,12441);
        check(Native950FamiliarScrollStore.stored(f.p)==500&&f.p.getInventory().getItem(7).getAmount()==20,"500 scrolls stored by an encrypted scroll-on-familiar click: stored "+Native950FamiliarScrollStore.stored(f.p)+" held "+f.p.getInventory().getItem(7));
        check(Native950Familiars.specialPoints(f.p)==60,"storing casts nothing");
        f.input.beginTick();f.scroll(bird,7,12441);
        check(Native950FamiliarScrollStore.stored(f.p)==500&&f.p.getInventory().getItem(7).getAmount()==20,"the 501st scroll is refused");
        byte[] saved=Native950FeatureState.stored(f.p).get(Native950FamiliarScrollStore.TAG);
        check(Native950FamiliarScrollStore.validSaved(saved)&&saved.length==8,"tag 115 block");
        byte[] bad=saved.clone();bad[5]=1;bad[6]=(byte)245; // 501
        check(!Native950FamiliarScrollStore.validSaved(bad),"501 stored scrolls is a corrupt save");
        bad=saved.clone();bad[7]=31;check(!Native950FamiliarScrollStore.validSaved(bad),"a 31 s autofire is a corrupt save");
        check(Native950FamiliarScrollStore.setAutofire(f.p,31).contains("0 to 30"),"autofire range 0-30 s");
        check(Native950FamiliarScrollStore.takeAll(f.p).contains("take")&&Native950FamiliarScrollStore.stored(f.p)==0,"take all");
        f.p.getInventory().items.set(7,new Item(12441,40));clearOthers(f,12441,7);
        check(Native950FamiliarScrollStore.store(f.p,bird,12441).contains("40")&&Native950FamiliarScrollStore.stored(f.p)==40,"store again");
        f.p.getInventory().items.set(7,new Item(12441,500));
        // "If a familiar despawns or dies while holding summoning scrolls, the scrolls will appear in the player's inventory."
        Native950Familiars.dismiss(f.p,bird);
        check(Native950FamiliarScrollStore.stored(f.p)==0&&f.amount(12441)==540,"dismissal returns stored scrolls: "+f.amount(12441));
        clearBag(f,12441);
        // A familiar whose infobox says autofire "none" stores its scrolls but refuses an interval.
        NPC beaver=f.summon(12021);
        check(Native950FamiliarScrollStore.setAutofire(f.p,5).contains("cannot autofire"),"beaver cannot autofire");
        f.p.getInventory().items.set(7,new Item(12429,3));
        check(Native950FamiliarScrollStore.store(f.p,beaver,12429).contains("cannot autofire")&&Native950FamiliarScrollStore.stored(f.p)==3,"non-autofire familiars still store scrolls");
        Native950Familiars.clear(f.p);clearBag(f,12429);
    }
    static void clearBag(Fixture f,int id){for(int i=0;i<28;i++){Item it=f.p.getInventory().getItem(i);if(it!=null&&it.getId()==id)f.p.getInventory().items.set(i,null);}}
    static void clearOthers(Fixture f,int id,int keep){for(int i=0;i<28;i++){Item it=f.p.getInventory().getItem(i);if(i!=keep&&it!=null&&it.getId()==id)f.p.getInventory().items.set(i,null);}}

    /** Spirit terrorbird (autofire "seconds"): 3 seconds = 5 ticks between casts from its store. */
    private static void autofireSeconds(Fixture f){
        NPC bird=f.summon(12007);
        f.p.getInventory().items.set(7,new Item(12441,10));Native950FamiliarScrollStore.store(f.p,bird,12441);
        check(Native950FamiliarScrollStore.stored(f.p)==10,"ten stored");
        f.p.getSkills().setXpWithoutRefresh(Skills.AGILITY,0);f.p.getSkills().setLevelWithoutRefresh(Skills.AGILITY,1);
        f.p.setRunEnergy(0);
        check(Native950FamiliarScrollStore.setAutofire(f.p,3).contains("every 3 seconds"),"interval set");
        check(Native950FamiliarScrollStore.intervalTicks(3)==5,"3 s = 5 ticks");
        List<Integer> fired=new ArrayList<>();int last=10;
        for(int tick=1;tick<=11;tick++){f.step();int now=Native950FamiliarScrollStore.stored(f.p);if(now<last){fired.add(tick);last=now;}}
        check(fired.equals(Arrays.asList(1,6,11)),"autofire on ticks 1, 6, 11: "+fired);
        check(Native950Familiars.specialPoints(f.p)==60-3*8,"8 points per autofired Tireless Run: "+Native950Familiars.specialPoints(f.p));
        Native950FamiliarScrollStore.setAutofire(f.p,0);int held=Native950FamiliarScrollStore.stored(f.p);
        for(int i=0;i<10;i++)f.step();
        check(Native950FamiliarScrollStore.stored(f.p)==held,"autofire 0 = never");
        Native950Familiars.clear(f.p);clearBag(f,12441);
    }

    /** Thorny snail (autofire "familiar attacks"): the stored Slime Spray replaces its own swing. */
    private static void autofireAttacks(Fixture f){
        NPC snail=f.summon(12019);NPC target=f.target(112);
        f.p.getInventory().items.set(7,new Item(12459,5));Native950FamiliarScrollStore.store(f.p,snail,12459);
        Native950FamiliarScrollStore.setAutofire(f.p,1);
        f.place(snail,target,false);f.publish();f.attack(target);
        int hp=target.getHitpoints();
        for(int i=0;i<20&&Native950FamiliarScrollStore.stored(f.p)==5;i++)f.step();
        check(Native950FamiliarScrollStore.stored(f.p)==4,"autofired from the store on the familiar's attack: hp "+hp+" -> "+target.getHitpoints()+" points "+Native950Familiars.specialPoints(f.p)+" autofire "+Native950FamiliarScrollStore.autofireSeconds(f.p)+" due "+Native950FamiliarScrollStore.due(f.p,Native950FamiliarScrollStore.Mode.FAMILIAR_ATTACKS));
        check(hp-target.getHitpoints()>=8,"Slime Spray landed from the store");
        f.retireTarget();Native950FamiliarScrollStore.setAutofire(f.p,0);Native950Familiars.clear(f.p);clearBag(f,12459);
    }

    private static void objects(Fixture f){
        // Multichop on a real map tree near the fixture (Lumbridge).
        NPC beaver=f.summon(12021);
        WorldTile home=new WorldTile(f.p);
        WorldObject tree=null;
        for(int regionX=(home.getX()>>6)-1;regionX<=(home.getX()>>6)+1&&tree==null;regionX++)
            for(int regionY=(home.getY()>>6)-1;regionY<=(home.getY()>>6)+1&&tree==null;regionY++)
                for(WorldObject o:World.getRegion((regionX<<8)|regionY).getAllObjects()){
                    Native950WoodcuttingTables.Tree row=Native950Woodcutting.row(f.p,o);
                    if(row!=null&&row.family()!=null&&Native950FamiliarScrollTargets.MULTICHOP_FAMILIES.contains(row.family().name)&&stand(f,o)){tree=o;break;}
                }
        check(tree!=null,"a real Multichop tree in the loaded map");
        Native950WoodcuttingTables.Family family=Native950Woodcutting.row(f.p,tree).family();
        java.util.function.IntUnaryOperator rolls=Native950FamiliarSpecialMoves.rolls;
        Native950FamiliarSpecialMoves.rolls=n->n-1;
        try{
            f.p.getInventory().items.set(7,new Item(12429,5));Native950Familiars.restoreSpecial(f.p,60);
            double wc=f.p.getSkills().getXp(Skills.WOODCUTTING),sum=f.p.getSkills().getXp(Skills.SUMMONING);
            check(Native950FamiliarScrollTargets.acceptsItemOnObject(f.p,tree,12429),"Multichop admitted on "+tree.getDefinitions().name);
            int logs=f.amount(family.logId);
            String chopped=Native950FamiliarSpecials.useOnObject(f.p,7,12429,tree);
            check(f.amount(family.logId)-logs==3,"Multichop cut 3 logs at the top roll: "+chopped+" log "+family.logId+" bag "+Arrays.toString(f.p.getInventory().items.getItems())+" free "+f.p.getInventory().getFreeSlots());
            check(f.p.getSkills().getXp(Skills.WOODCUTTING)==wc,"Multichop gives no Woodcutting XP");
            check(Math.abs(f.p.getSkills().getXp(Skills.SUMMONING)-sum-0.7)<1e-6&&Native950Familiars.specialPoints(f.p)==57&&f.amount(12429)==4,"Multichop cost 3 / XP 0.7");
            check(Native950FamiliarSpecials.use(f.p,beaver,7,12429).contains("tree")&&f.amount(12429)==4,"Multichop from the menu only explains itself");
        }finally{Native950FamiliarSpecialMoves.rolls=rolls;}
        clearBag(f,family.logId);clearBag(f,12429);Native950Familiars.clear(f.p);
        f.p.setLocation(home);World.updateEntityRegion(f.p);
        // Dig for Soil: soil chance x1.1 for one minute.
        NPC jackalope=f.summon(60472);
        int soil=Native950ArchaeologyBoosts.soilChance(f.p);
        f.p.getInventory().items.set(7,new Item(60474,1));
        Native950FamiliarSpecials.use(f.p,jackalope,7,60474);
        check(Native950ArchaeologyBoosts.soilChance(f.p)==Math.round(soil*1.1),"Dig for Soil +10% soil chance: "+soil+" -> "+Native950ArchaeologyBoosts.soilChance(f.p));
        Native950Familiars.clear(f.p);
        // Venom Shot: weapon poison for 30 seconds.
        NPC scorpion=f.summon(12055);
        f.p.getInventory().items.set(7,new Item(12432,1));
        Native950FamiliarSpecials.use(f.p,scorpion,7,12432);
        check(Native950WeaponPoison.tierActive(f.p)==1&&Native950WeaponPoison.ticksLeft(f.p)==50,"Venom Shot: weapon poison for 30 s");
        Native950WeaponPoison.reset(f.p);Native950Familiars.clear(f.p);
    }
    /** Puts the player on a free tile touching the loc; true when the tree is then in reach. */
    static boolean stand(Fixture f,WorldObject o){
        int sx=o.getDefinitions().sizeX,sy=o.getDefinitions().sizeY;
        for(int x=o.getX()-1;x<=o.getX()+sx;x++)for(int y=o.getY()-1;y<=o.getY()+sy;y++){
            if(!World.isFloorFree(o.getPlane(),x,y,1))continue;
            f.p.setLocation(new WorldTile(x,y,o.getPlane()));World.updateEntityRegion(f.p);
            if(Native950Woodcutting.inReach(f.p,o))return true;
        }
        return false;
    }

    private static void passOneFixes(Fixture f){
        // [[Spirit Spider scroll (Egg Spawn)]] "creates up to 8 red spider eggs" (pass 1 spawned 5).
        NPC spider=f.summon(12059);f.p.getInventory().items.set(7,new Item(12428,1));
        check(Native950FamiliarSpecials.use(f.p,spider,7,12428).contains("scatters 8"),"Egg Spawn 8 eggs");
        Native950Familiars.clear(f.p);
        // [[Lesser Demon scroll (Ring of Fire)]] "up to 6 targets within 4 game squares".
        Native950FamiliarCombatScrolls.Spec ring=Native950FamiliarCombatScrolls.spec(34146);
        check(ring!=null&&ring.extraTargets==6&&ring.radius==4,"Ring of Fire hits 6 more");
        // [[Summoning cape]]: 92,000 with a ring of charos (a).
        check(Native950SummoningCape.price(f.p)==99000,"cape 99,000");
        f.p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(6465));
        check(Native950SummoningCape.price(f.p)==92000,"cape 92,000 with ring of charos (a)");
        f.p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(15016));
        check(Native950SummoningCape.price(f.p)==92000,"cape 92,000 with ring of charos (a)(i)");
        f.p.getEquipment().getItems().set(Equipment.SLOT_RING,null);
        // [[Spirit cape]]: special move cost -20%.
        check(Native950SummoningPerks.specialCost(f.p,20)==20,"no spirit cape");
        f.p.getInventory().items.set(20,new Item(Native950SummoningPerks.SPIRIT_CAPE));
        check(Native950SummoningPerks.specialCost(f.p,20)==16&&Native950SummoningPerks.specialCost(f.p,6)==5,"spirit cape -20%");
        NPC bird=f.summon(12007);f.p.setRunEnergy(0);f.p.getInventory().items.set(7,new Item(12441,1));Native950Familiars.restoreSpecial(f.p,60);
        Native950FamiliarSpecials.use(f.p,bird,7,12441);
        check(Native950Familiars.specialPoints(f.p)==60-6,"Tireless Run costs 8 -> 6 with the spirit cape: "+Native950Familiars.specialPoints(f.p));
        f.p.getInventory().items.set(20,null);
        // [[Summoning potion]]: "15 special move points per dose", drunk with an encrypted backpack click.
        Native950Familiars.restoreSpecial(f.p,30);
        f.p.getInventory().items.set(3,new Item(12140,1));f.click(3,12140);
        check(Native950Familiars.specialPoints(f.p)==45,"summoning potion +15 special move points: "+Native950Familiars.specialPoints(f.p));
        Native950Familiars.clear(f.p);
        // [[Summoning]] forbidden areas: "Familiars cannot be summoned at a big obelisk".
        WorldObject obelisk=new WorldObject(67036,10,0,f.p.getX()+2,f.p.getY(),f.p.getPlane());World.spawnObject(obelisk);
        try{
            f.p.getInventory().items.set(0,new Item(12047));
            String refused=Native950Familiars.summon(f.p,0,Native950Familiars.profile(12047));
            check(refused!=null&&refused.contains("obelisk")&&f.amount(12047)==1,"no summoning at a big obelisk: "+refused);
        }finally{World.removeObject(obelisk);f.p.getInventory().items.set(0,null);}
        check(Native950SummoningAreas.summonRefusal(f.p)==null,"away from the obelisk summoning is allowed");
        // [[Geyser titan]] "1 + 3% (rounded down) Ranged level boost" when spoken with; a second request is refused.
        f.p.getSkills().setXpWithoutRefresh(Skills.RANGE,Skills.getXPForLevel(Skills.RANGE,99));f.p.getSkills().setLevelWithoutRefresh(Skills.RANGE,99);
        f.summon(12786);
        check(Native950FamiliarInteractions.requestBoost(f.p).contains("102")&&f.p.getSkills().getLevel(Skills.RANGE)==102,"geyser titan Ranged 99 -> 102");
        check(Native950FamiliarInteractions.requestBoost(f.p).equals("Your stat cannot be boosted this way right now."),"no second boost while boosted");
        Native950Familiars.clear(f.p);f.p.getSkills().setLevelWithoutRefresh(Skills.RANGE,99);
        // [[Bunyip]]: raw fish used on the bunyip -> up to (cooked heal / 100) water runes; "raw sharks makes 1-20".
        check(Native950FamiliarInteractions.maxRunes(383)==20,"raw shark gives up to 20 water runes: "+Native950FamiliarInteractions.maxRunes(383));
        check(Native950FamiliarInteractions.maxRunes(13435)==0,"raw crayfish (13435) refused");
        NPC bunyip=f.summon(12029);f.publish();f.publish();
        java.util.function.IntUnaryOperator rolls=Native950FamiliarSpecialMoves.rolls;Native950FamiliarSpecialMoves.rolls=n->n-1;
        try{
            f.p.getInventory().items.set(5,new Item(383,1));f.input.afterMovement();f.drain();f.input.beginTick();
            f.scroll(bunyip,5,383);
            check(f.amount(383)==0&&f.amount(555)==20,"encrypted raw shark on the bunyip -> 20 water runes: "+f.amount(555));
        }finally{Native950FamiliarSpecialMoves.rolls=rolls;clearBag(f,555);}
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
            p=Player.createNative950("summp2",new WorldTile(3259,3235,0),channel);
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
        /** An encrypted backpack op-1 click (opcode 18 on 1473:5). */
        void click(int slot,int id){
            input.afterMovement();drain();input.beginTick();
            int hash=(1473<<16)|5;ByteBuf b=Unpooled.buffer();b.writeByte((18+client.getAsInt())&255).writeMedium(id);
            b.writeByte(hash>>>16).writeByte(hash>>>24).writeByte(hash).writeByte(hash>>>8).writeShort(slot);send(b);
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
        void send(ByteBuf b){channel.writeInbound(b);channel.runPendingTasks();check(transport.drainActions(a->{inputs++;input.handle(a);})==1,"one encrypted action decoded");drain();}
        void step(){
            clearMasks();input.beginTick();combat.beforeMovement();p.processMovement();Native950Familiars.tick(p);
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
        int amount(int id){int n=0;for(Item i:p.getInventory().items.getItems())if(i!=null&&i.getId()==id)n+=i.getAmount();return n;}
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
