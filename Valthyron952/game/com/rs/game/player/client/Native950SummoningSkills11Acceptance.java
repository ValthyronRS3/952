package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS11 summoning: the special moves, passives, foragers and Summoning cape added in the 28 Sep wiki pass, against
 * the real 950 cache with an encrypted native transport and real engine ticks (the Native950SummoningAcceptance fixture).
 * Every cost and XP asserted is the scroll page's own "gives X experience and costs Y special move points".
 * On master every new move refuses "has not been ported yet", so this program fails there.
 */
public final class Native950SummoningSkills11Acceptance {
    private static int ticks,frames,checks;
    private static void require(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}

    public static void main(String[] a) throws Exception {
        require(a.length==1,"Usage: Native950SummoningSkills11Acceptance <950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950World.getInstance().execute(()->{Native950Summoning.verifyCacheBindings();try(Fixture f=new Fixture()){run(f);}return null;}).get(600,TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failed");
        System.out.println("PASS Summoning skills11: "+checks+" actual-cache checks, "+ticks+" engine ticks, "+frames+" decoded native frames.");
    }

    private static void run(Fixture f){
        try{
            familiars(f);
            boosts(f);
            producers(f);
            restores(f);
            targeted(f);
            travel(f);
            passives(f);
            foragers(f);
            cape(f);
        }finally{Native950FamiliarSpecialMoves.rolls=com.rs.utils.Utils::random;Native950FamiliarForaging.rolls=com.rs.utils.Utils::random;Native950SummoningCape.rolls=com.rs.utils.Utils::random;}
        require(f.channel.isActive(),"Transport closed");
    }

    // ---- helpers --------------------------------------------------------------------------------------------------
    static NPC summon(Fixture f,int pouch){
        Native950Familiars.clear(f.p);
        Native950Familiars.Profile profile=Native950Familiars.profile(pouch);require(profile!=null,"No profile "+pouch);
        f.clear();f.level(Skills.SUMMONING,99);f.p.getSkills().restoreSummoning();f.give(pouch,1);
        require(Native950Familiars.summon(f.p,f.p.getInventory().items.lookupSlot(pouch),profile)==null,"Cannot summon "+pouch);
        return Native950Familiars.current(f.p);
    }
    /** Fires one scroll at the familiar with a full bar; asserts one scroll, the wiki cost and the wiki XP exactly. */
    static String fire(Fixture f,NPC npc,int scroll,int wikiCost,double wikiXp){
        if(f.amount(scroll)==0)f.give(scroll,1);
        int before=f.amount(scroll);Native950Familiars.restoreSpecial(f.p,Native950Familiars.MAX_SPECIAL);double xp=f.xp(Skills.SUMMONING);
        String message=Native950FamiliarSpecials.use(f.p,npc,f.p.getInventory().items.lookupSlot(scroll),scroll);
        require(f.amount(scroll)==before-1,"Scroll "+scroll+" not consumed exactly once: "+message);
        require(Native950Familiars.specialPoints(f.p)==Native950Familiars.MAX_SPECIAL-wikiCost,"Scroll "+scroll+" cost "+(Native950Familiars.MAX_SPECIAL-Native950Familiars.specialPoints(f.p))+" wiki "+wikiCost);
        require(Math.abs(f.xp(Skills.SUMMONING)-xp-wikiXp)<1e-6,"Scroll "+scroll+" XP "+(f.xp(Skills.SUMMONING)-xp)+" wiki "+wikiXp);
        return message;
    }
    static void refusedUntouched(Fixture f,NPC npc,int scroll,String expected){
        if(f.amount(scroll)==0)f.give(scroll,1);
        int before=f.amount(scroll);Native950Familiars.restoreSpecial(f.p,Native950Familiars.MAX_SPECIAL);
        String message=Native950FamiliarSpecials.use(f.p,npc,f.p.getInventory().items.lookupSlot(scroll),scroll);
        require(message.contains(expected)&&f.amount(scroll)==before&&Native950Familiars.specialPoints(f.p)==Native950Familiars.MAX_SPECIAL,"Scroll "+scroll+" should refuse ("+expected+"): "+message);
    }

    // ---- the three M-5 familiars at their wiki level, time and point cost -----------------------------------------
    static void familiars(Fixture f){
        // [[Jackalope pouch]] 30 / 16 min; [[Holy scarab pouch]] 80 / 64 min; [[Reborn phoenix pouch]] 84 / 32 min / "costs 80 Summoning points".
        int[][] rows={{60472,30,16},{52825,80,64},{34852,84,32}};
        for(int[] r:rows){Native950Familiars.Profile p=Native950Familiars.profile(r[0]);
            require(p!=null&&p.level==r[1]&&p.durationTicks==r[2]*100,"Familiar "+r[0]+" level/time "+(p==null?"missing":p.level+"/"+p.durationTicks));
            NPC npc=summon(f,r[0]);require(npc!=null&&npc.getId()==p.npcId,"Familiar "+r[0]+" did not appear");}
        require(Native950Familiars.profile(34852).pointCost==8,"Reborn phoenix point cost");
        Native950Familiars.clear(f.p);
        System.out.println("PASS: jackalope, holy scarab and reborn phoenix summon with their wiki level and duration");
    }

    // ---- level boosts -----------------------------------------------------------------------------------------------
    static void boosts(Fixture f){
        NPC magpie=summon(f,12041);f.level(Skills.THIEVING,50);
        fire(f,magpie,12426,12,0.9);require(f.p.getSkills().getLevel(Skills.THIEVING)==52,"Thieving Fingers +2");
        refusedUntouched(f,magpie,12426,"already boosted");
        NPC ant=summon(f,12087);f.level(Skills.AGILITY,61);f.p.setRunEnergy(10);
        fire(f,ant,12431,12,0.6);require(f.p.getRunEnergy()==40,"Unburden restores half of Agility 61 (30): "+f.p.getRunEnergy());
        f.p.setRunEnergy(100);refusedUntouched(f,ant,12431,"already full");
        NPC badger=summon(f,12065);f.level(Skills.ATTACK,80);f.level(Skills.STRENGTH,80);f.level(Skills.DEFENCE,80);
        fire(f,badger,12433,12,1.6);
        require(f.p.getSkills().getLevel(Skills.ATTACK)==100&&f.p.getSkills().getLevel(Skills.STRENGTH)==100&&f.p.getSkills().getLevel(Skills.DEFENCE)==40,
            "Insane Ferocity +25%/+25%/-50%: "+f.p.getSkills().getLevel(Skills.ATTACK)+"/"+f.p.getSkills().getLevel(Skills.STRENGTH)+"/"+f.p.getSkills().getLevel(Skills.DEFENCE));
        refusedUntouched(f,badger,12433,"already enraged");
        NPC titan=summon(f,12802);f.level(Skills.DEFENCE,80);f.p.setHitpoints(f.p.getMaxHitpoints());
        fire(f,titan,12824,20,7.9);int six=f.p.getMaxHitpoints()*6/100;
        require(f.p.getSkills().getLevel(Skills.DEFENCE)==92,"Titan's Constitution 4 + 10% of 80: "+f.p.getSkills().getLevel(Skills.DEFENCE));
        require(f.p.getHitpoints()==f.p.getMaxHitpoints()+six,"Titan's Constitution overheals 6%: "+f.p.getHitpoints()+" of "+f.p.getMaxHitpoints());
        f.p.setHitpoints(f.p.getMaxHitpoints());
        Native950Familiars.clear(f.p);
        System.out.println("PASS: Thieving Fingers, Unburden, Insane Ferocity and Titan's Constitution at their wiki values");
    }

    // ---- item producers -----------------------------------------------------------------------------------------------
    static void producers(Fixture f){
        Native950FamiliarSpecialMoves.rolls=n->0;
        NPC rat=summon(f,12067);
        fire(f,rat,12430,6,2.3);
        int cheese=0;for(Item i:Native950FamiliarStorage.contents(f.p))if(i.getId()==1985)cheese+=i.getAmount();
        require(cheese==4,"Cheese Feast made "+cheese+" cheese in the rat");
        NPC bat=summon(f,12033);
        String fruit=fire(f,bat,12423,6,1.4);require(fruit.contains("drops")&&!fruit.contains(" 0 "),"Fruitfall: "+fruit);
        NPC ibis=summon(f,12531);f.level(Skills.FISHING,50);
        String fish=fire(f,ibis,12424,12,1.1);require(fish.contains("rains"),"Fish Rain: "+fish);
        NPC macaw=summon(f,12071);
        String herb=fire(f,macaw,12422,12,0.8);require(herb.contains("guam"),"Herbcall with the lowest roll: "+herb);
        refusedUntouched(f,macaw,12422,"still recovering");
        f.famTicks(Native950FamiliarSpecialMoves.HERBCALL_TICKS);
        fire(f,macaw,12422,12,0.8);
        NPC scarab=summon(f,52825);Native950FamiliarSpecialMoves.rolls=n->n==3000?1:0;
        fire(f,scarab,52827,15,6.4);require(f.amount(526)==1,"Bone Conjure lowest roll gives bones");
        NPC muspah=summon(f,31328);f.level(Skills.DIVINATION,99);Native950FamiliarSpecialMoves.rolls=n->0;
        fire(f,muspah,31332,6,1.6);
        require(Native950FamiliarStorage.carries(f.p,31312)&&Native950FamiliarStorage.carries(f.p,29324),"Siphon Self gives elder and incandescent energy at 99 Divination");
        Native950Familiars.clear(f.p);
        System.out.println("PASS: Cheese Feast, Fruitfall, Fish Rain, Herbcall (and its wait), Bone Conjure and Siphon Self (wiki cost 6)");
    }

    // ---- restores ---------------------------------------------------------------------------------------------------
    static void restores(Fixture f){
        NPC leech=summon(f,12061);f.level(Skills.ATTACK,80);f.p.getSkills().set(Skills.ATTACK,50);f.p.getPoison().makePoisoned(5);
        int hp=f.p.getHitpoints();
        fire(f,leech,12444,6,2.4);
        require(f.p.getSkills().getLevel(Skills.ATTACK)==54,"Blood Drain restores ceil(5% of 80): "+f.p.getSkills().getLevel(Skills.ATTACK));
        require(!f.p.getPoison().isPoisoned()&&f.p.getHitpoints()==hp-10,"Blood Drain cures poison and costs 100 life points");
        f.p.setHitpoints(f.p.getMaxHitpoints());
        NPC mammoth=summon(f,36060);
        refusedUntouched(f,mammoth,36063,"not carrying any food");
        require(Native950FamiliarStorage.forage(f.p,385,1)==1,"Shark stored on the mammoth");
        f.p.setHitpoints(f.p.getMaxHitpoints()/2);hp=f.p.getHitpoints();
        String feast=fire(f,mammoth,36063,20,5.0);
        require(feast.contains("sends you the health")&&f.p.getHitpoints()>hp&&!Native950FamiliarStorage.carries(f.p,385),"Mammoth Feast: "+feast);
        f.p.setHitpoints(f.p.getMaxHitpoints());
        Native950Familiars.clear(f.p);
        System.out.println("PASS: Blood Drain and Mammoth Feast");
    }

    // ---- scroll-on-item moves --------------------------------------------------------------------------------------------
    static void targeted(Fixture f){
        NPC cobra=summon(f,12015);f.give(1944,1);f.give(12436,1);
        Native950Familiars.restoreSpecial(f.p,Native950Familiars.MAX_SPECIAL);double xp=f.xp(Skills.SUMMONING);
        String hatch=Native950FamiliarSpecials.useOnItem(f.p,f.p.getInventory().items.lookupSlot(12436),12436,f.p.getInventory().items.lookupSlot(1944),1944);
        require(f.amount(12109)==1&&f.amount(1944)==0&&f.amount(12436)==0,"Ophidian Incubation egg -> cockatrice egg: "+hatch);
        require(Native950Familiars.specialPoints(f.p)==57&&Math.abs(f.xp(Skills.SUMMONING)-xp-3.1)<1e-6,"Ophidian Incubation cost 3 / 3.1 XP");
        NPC yak=summon(f,12093);f.give(1511,1);
        refusedUntouched(f,yak,12435,"Use the scroll on");
        f.give(12435,1);Native950Familiars.restoreSpecial(f.p,Native950Familiars.MAX_SPECIAL);
        String banked=Native950FamiliarSpecials.useOnItem(f.p,f.p.getInventory().items.lookupSlot(1511),1511,f.p.getInventory().items.lookupSlot(12435),12435);
        require(f.amount(1511)==0&&f.p.getBank().getItem(1511)!=null&&Native950Familiars.specialPoints(f.p)==48,"Winter Storage (item first) banks the log: "+banked);
        NPC bunyip=summon(f,12029);f.level(Skills.COOKING,70);f.give(383,1);
        refusedUntouched(f,bunyip,12438,"raw fish you could cook");
        f.level(Skills.COOKING,80);f.p.setHitpoints(f.p.getMaxHitpoints()/2);int hp=f.p.getHitpoints();
        String swallowed=fire(f,bunyip,12438,3,1.4);
        require(f.amount(383)==0&&f.p.getHitpoints()>hp,"Swallow Whole eats the raw shark at Cooking 80: "+swallowed);
        f.p.setHitpoints(f.p.getMaxHitpoints());
        Native950Familiars.clear(f.p);
        System.out.println("PASS: Ophidian Incubation and Winter Storage by scroll-on-item, Swallow Whole with its Cooking gate");
    }

    // ---- Call to Arms -----------------------------------------------------------------------------------------------------
    static void travel(Fixture f){
        NPC spinner=summon(f,12780);
        fire(f,spinner,12443,3,0.7);
        f.run(8);
        WorldTile at=Native950FamiliarSpecialMoves.CallToArms.OUTPOST;
        require(f.p.getX()==at.getX()&&f.p.getY()==at.getY()&&f.p.getPlane()==at.getPlane(),"Call to Arms arrival "+f.p.getX()+","+f.p.getY());
        Native950Familiars.clear(f.p);f.p.setNextWorldTile(new WorldTile(3217,3258,0));f.run(2);
        System.out.println("PASS: Call to Arms teleports to the Void Knights' Outpost");
    }

    // ---- passives ---------------------------------------------------------------------------------------------------------
    static void passives(Fixture f){
        require(Native950FamiliarPassives.invisibleLevels(f.p,Skills.HUNTER)==0,"Hunter boost without a familiar");
        summon(f,12810);require(Native950FamiliarPassives.invisibleLevels(f.p,Skills.HUNTER)==5,"Spirit graahk +5 Hunter");
        summon(f,12057);require(Native950FamiliarPassives.invisibleLevels(f.p,Skills.HUNTER)==7,"Arctic bear +7 Hunter");
        Native950Familiars.clear(f.p);require(Native950FamiliarPassives.invisibleLevels(f.p,Skills.HUNTER)==0,"Hunter boost survived dismissal");
        summon(f,12818);require(Native950MiningBoosts.swingDamage(f.p)==4,"Void ravager +3 damage +1 level");
        summon(f,12792);require(Native950MiningBoosts.swingDamage(f.p)==7,"Obsidian golem +7 Mining damage");
        summon(f,52825);require(Native950FamiliarPassives.prayerDrainInterval(f.p,1200)==2400,"Holy scarab halves prayer drain");
        NPC spinner=summon(f,12780);f.p.setHitpoints(f.p.getMaxHitpoints()-5);int hp=f.p.getHitpoints();
        f.famTicks(Native950FamiliarPassives.HEAL_TICKS);
        require(f.p.getHitpoints()==hp+1,"Void spinner heals 10 life points per 15 seconds: "+(f.p.getHitpoints()-hp));
        f.p.setHitpoints(f.p.getMaxHitpoints());
        Native950Familiars.clear(f.p);require(Native950MiningBoosts.swingDamage(f.p)==0,"Mining damage survived dismissal");
        System.out.println("PASS: Hunter levels, Mining damage, holy scarab drain and void spinner heal apply only while summoned");
    }

    // ---- foragers -----------------------------------------------------------------------------------------------------------
    static void foragers(Fixture f){
        summon(f,12021);Native950FamiliarForaging.rolls=n->0;
        f.famTicks(Native950FamiliarForaging.ROLL_TICKS);
        require(Native950FamiliarStorage.carries(f.p,1511),"Beaver foraged no logs: "+Native950FamiliarStorage.contents(f.p));
        f.give(1521,1);
        require(Native950FamiliarStorage.refusal(f.p,new Item(1521,1))!=null&&Native950FamiliarStorage.storeBackpack(f.p)==0,"A forager accepted an item from the player");
        f.clear();int back=Native950FamiliarStorage.withdrawAll(f.p);require(back>=1&&f.amount(1511)>=1,"Withdraw from the forager");
        summon(f,12009);f.famTicks(Native950FamiliarForaging.ROLL_TICKS);
        require(Native950FamiliarStorage.used(f.p)==0,"Granite crab foraged while the player was not fishing");
        summon(f,12796);f.give(1511,1);
        require(Native950FamiliarStorage.refusal(f.p,new Item(1511,1))!=null&&Native950FamiliarStorage.refusal(f.p,new Item(7936,1))==null,"Abyssal titan carries only essence");
        Native950Familiars.clear(f.p);Native950FamiliarForaging.rolls=com.rs.utils.Utils::random;
        System.out.println("PASS: beaver forages into its 30 slots, foragers refuse Store, fishing foragers wait for fishing, abyssal familiars carry essence only");
    }

    // ---- Summoning cape ----------------------------------------------------------------------------------------------------
    static void cape(Fixture f){
        f.clear();f.level(Skills.SUMMONING,99);f.give(995,99000);
        for(int id:Native950SummoningCape.FAMILY)require(Native950SummoningCape.verified(id),"Summoning cape identity "+id);
        require(Native950SummoningCape.buyCape(f.p)&&f.amount(995)==0&&(f.amount(12169)==1||f.amount(12170)==1)&&f.amount(12171)==1,"Buying the Summoning cape and hood");
        int cape=f.amount(12169)==1?12169:12170;
        f.clear();f.p.getEquipment().getItems().set(Equipment.SLOT_CAPE,new Item(cape));
        Native950Production.Recipe wolf=null;for(Native950Production.Recipe r:Native950Summoning.recipes())if(r.produced()[0].getId()==12047&&r.produced()[0].getAmount()==1){wolf=r;break;}
        require(wolf!=null,"Spirit wolf pouch record");
        Native950SummoningCape.rolls=n->1;Native950SummoningCape.afterInfusion(f.p,wolf);require(f.amount(Native950Summoning.GOLD_CHARM)==1,"Cape perk 2% (roll 1 of 100) did not save the charm");
        Native950SummoningCape.rolls=n->2;Native950SummoningCape.afterInfusion(f.p,wolf);require(f.amount(Native950Summoning.GOLD_CHARM)==1,"Cape perk saved a charm on roll 2 of 100");
        f.p.getEquipment().getItems().set(Equipment.SLOT_CAPE,null);Native950SummoningCape.rolls=n->0;Native950SummoningCape.afterInfusion(f.p,wolf);
        require(f.amount(Native950Summoning.GOLD_CHARM)==1,"Cape perk applied without the cape");
        System.out.println("PASS: Summoning cape and hood for 99,000 and its 2% charm-save perk while worn");
    }

    // ---- fixture (Native950SummoningAcceptance's, with the extra items this program hands out) ---------------------------
    private static final class Fixture implements AutoCloseable {
        final int[] in={9,5,0,3},out={59,55,50,53};
        final Native950Isaac cipher=new Native950Isaac(out);
        final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(in),new Native950Isaac(out),Thread.currentThread());
        final EmbeddedChannel channel=new EmbeddedChannel(transport);
        final Player p;
        Fixture(){
            p=Player.createNative950("summon-s11",new WorldTile(3217,3258,0),channel);p.setActive(true);
            Native950World.installVarpSink(p);World.addNative950Player(p,1);World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();
            Map<Integer,Native950ItemCatalog.Entry> entries=new HashMap<>();
            for(Native950Production.Recipe r:Native950Summoning.recipes()){
                for(Item i:r.consumed())entries.put(i.getId(),catalog(i.getId()));
                for(Item i:r.produced())entries.put(i.getId(),catalog(i.getId()));
            }
            for(int extra:new int[]{995,1436,7936,7937,1511,1521,1944,12109,383,385,526,4034,3125,1985,12169,12170,12171,31292,199})entries.put(extra,catalog(extra));
            for(int wearable:new int[]{12169,12170,12171,31292}){Native950ItemCatalog.Entry e=Native950CacheItems.entry(wearable);Native950EquipmentTypes.Type t=Native950EquipmentTypes.resolve(wearable);
                int option=0;for(int c=1;c<=5&&t!=null;c++)if(t.isWearOption(c)){option=c;break;}
                entries.put(wearable,t==null?e:new Native950ItemCatalog.Entry(wearable,e.name,e.stackable,Native950CacheItems.definition(wearable).inventoryOptions,t.slot,option));}
            entries.values().removeAll(Collections.singleton(null));
            Native950Skilling.attach(p,new Native950Containers(p,new Native950ItemCatalog(new ArrayList<>(entries.values()))));
            clear();p.resetMasks();drain();
        }
        Native950ItemCatalog.Entry catalog(int id){
            ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
            return d==null||!d.loaded||d.name==null?null:new Native950ItemCatalog.Entry(id,d.name,d.isStackable(),new String[5]);
        }
        void level(int skill,int n){p.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,n));p.getSkills().setLevelWithoutRefresh(skill,n);}
        double xp(int skill){return p.getSkills().getXp(skill);}
        void clear(){p.getActionManager().forceStop();p.resetWalkSteps();p.resetMasks();for(int i=0;i<28;i++)p.getInventory().items.set(i,null);}
        int amount(int id){return p.getInventory().items.getNumberOf(id);}
        void give(int id,int n){require(Native950Skilling.giveItem(p,id,n),"Cannot provide "+id+"x"+n);}
        /** Familiar lifecycle ticks only (as Native950FamiliarAcceptance's bunyip check), so natural regeneration cannot blur a heal. */
        void famTicks(int n){for(int i=0;i<n;i++){ticks++;Native950Familiars.tick(p);NPC fam=Native950Familiars.current(p);if(fam!=null){fam.processNative950Movement();fam.resetMasks();}p.resetMasks();}drain();}
        void run(int n){for(int i=0;i<n;i++){ticks++;p.processEntity();Native950Familiars.tick(p);NPC fam=Native950Familiars.current(p);if(fam!=null){fam.processNative950Movement();fam.resetMasks();}p.processEntityUpdate();channel.write(Native950Packets.tickEnd());drain();p.resetMasks();}}
        void drain(){
            channel.flush();channel.runPendingTasks();Object message;
            while((message=channel.readOutbound())!=null)try{
                require(message instanceof ByteBuf,"Non-byte transport");ByteBuf b=(ByteBuf)message;
                while(b.isReadable()){
                    int op=(b.readUnsignedByte()-cipher.getAsInt())&255;
                    if(op>=128)op=((op-128)<<8)|((b.readUnsignedByte()-cipher.getAsInt())&255);
                    ServerPacket kind=null;for(ServerPacket k:ServerPacket.values())if(k.opcode()==op){kind=k;break;}
                    require(kind!=null,"Unknown950 output "+op);
                    int len=kind.size();if(len==-1)len=b.readUnsignedByte();else if(len==-2)len=b.readUnsignedShort();
                    require(len>=0&&len<=b.readableBytes(),"Invalid950 output length");b.skipBytes(len);frames++;
                }
            }finally{ReferenceCountUtil.release(message);}
            channel.checkException();require(transport.terminalFailure()==null,"Transport failed");
        }
        public void close(){
            Native950Familiars.clear(p);p.getActionManager().forceStop();
            Native950Skilling.detach(p);World.removeNative950Player(p);channel.finishAndReleaseAll();
        }
    }
}
