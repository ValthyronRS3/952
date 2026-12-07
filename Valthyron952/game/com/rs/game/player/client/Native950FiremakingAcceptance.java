package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.firemaking.defs.Log;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Fourth-pass Firemaking acceptance: the whole log table, lighting, bonfires (experience, cadence,
 * group bonus, life-point boost and its save round-trip), the "Add to bonfire" choice, the ground
 * "Light" option, gnomish firelighters, damaged driftwood and the incense-stick production chain,
 * all on the read-only 950 cache, original engine ticks and the encrypted local transport.
 */
public final class Native950FiremakingAcceptance {
    private static int frames,ticks;
    public static void main(String[] args) throws Exception {
        require(args.length==1,"Usage: Native950FiremakingAcceptance <950-flat-cache-directory>");
        require(NativeCacheVerification.isEnforced(),"Cache verification must stay enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world=Native950World.getInstance();
        world.execute(() -> {
            require(World.getPlayers().isEmpty()&&World.getNPCs().isEmpty(),"Fresh isolated world required");
            try(Fixture f=new Fixture("fire-probe",1)) {
                catalogue();
                lighting(f);
                bonfire(f);
                boost(f);
                extras(f);
                spirits(f);
                incense(f);
                wikiPass(f);
            }
            return null;
        }).get(240,TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed()==0,"Scheduler recorded a failure");
        System.out.println("PASS: "+ticks+" original engine ticks, "+frames+" parsed encrypted 950 frames; no account save, listener or authentication");
        System.out.println("LIMIT: real client rendering, multi-player bonfire crowds and fire-spirit visuals remain manual checks.");
    }

    // ---------------------------------------------------------------- catalogue

    private static void catalogue() {
        Native950FiremakingCatalog.verifyCacheBindings();
        List<Native950FiremakingCatalog.Row> rows=Native950FiremakingCatalog.rows();
        require(rows.size()>=25,"Firemaking log table lost rows: "+rows.size());
        java.util.Set<Integer> seen=new java.util.HashSet<Integer>();
        for(Native950FiremakingCatalog.Row row:rows) {
            require(seen.add(row.itemId),"Duplicate firemaking row "+row.itemId);
            require(Native950Firemaking.isSupportedLog(row.itemId),"Unsupported row "+row.itemId);
            Log log=Log.forId(row.itemId);
            require(log!=null&&log.getLevel()==row.level,"Level mismatch for "+row.name);
            require(Math.abs(log.getExperience()-row.lightXp)<1e-9,"Light XP mismatch for "+row.name);
            require(log.getFireId()==row.fireObjectId,"Fire object mismatch for "+row.name);
            require(log.getLife()==row.burnTicks()*600,"Burn time mismatch for "+row.name);
            require(row.boostMinutes>=6&&row.boostMinutes<=Native950Bonfire.MAX_BOOST_MINUTES,"Boost minutes out of range for "+row.name);
            require(row.bonfireTicks==11||row.bonfireTicks==7||row.bonfireTicks==6,"Unexpected bonfire cadence for "+row.name);
        }
        for(int excluded:new int[]{3239,42297,2511,53457})
            require(Native950FiremakingCatalog.row(excluded)==null&&!Native950Firemaking.isSupportedLog(excluded),
                    "Excluded item admitted as a log: "+excluded);
        // Spot values from the wiki tables, per row, after the fourth-pass corrections.
        assertRow(1511,1,40,50,11,70755,120,6);
        assertRow(2862,1,40,50,11,70756,120,6);
        assertRow(1521,15,60,85,7,70757,140,12);
        assertRow(1519,30,90,105,7,70758,170,18);
        assertRow(6333,35,105,120,6,70759,190,24);
        assertRow(10810,42,125,130,6,70760,200,30);
        assertRow(1517,45,135,141,6,70761,210,36);
        assertRow(40285,47,140,180,6,114143,230,38); // 26 Sep wiki pass: Acadia logs page bonfirexp 180 (was 167.6).
        assertRow(6332,50,157.5,180,6,70762,240,42);
        assertRow(12581,58,193.5,195,6,70763,270,48);
        assertRow(1515,60,202.5,220,6,70764,300,54);
        assertRow(1513,75,303.8,309.5,6,70765,330,60);
        assertRow(40338,75,319,335.2,6,70765,330,30);
        assertRow(21600,76,303.5,309.5,6,70766,330,60); // 26 Sep wiki pass: Blisterwood logs page xp 303.5 (was 303.8).
        assertRow(13567,75,303.8,309.5,6,70771,330,60); // 26 Sep wiki pass: Cursed magic logs page level 75 (was 82).
        assertRow(29556,90,434.3,449,6,87548,360,66);
        assertRow(37759,92,454,563.5,6,70755,120,66);
        assertRow(58250,100,552,553,6,131890,390,72);
        // Bonfire experience scales between the only published endpoints; every other row is flat.
        require(near(Native950Bonfire.baseExperience(Native950FiremakingCatalog.row(1517),45),141),"Maple bonfire XP at 45");
        require(near(Native950Bonfire.baseExperience(Native950FiremakingCatalog.row(1517),99),175),"Maple bonfire XP at 99");
        require(near(Native950Bonfire.baseExperience(Native950FiremakingCatalog.row(1517),110),175),"Maple bonfire XP above 99");
        require(near(Native950Bonfire.baseExperience(Native950FiremakingCatalog.row(1515),60),220),"Yew bonfire XP at 60");
        require(near(Native950Bonfire.baseExperience(Native950FiremakingCatalog.row(1515),99),259.8),"Yew bonfire XP at 99");
        require(near(Native950Bonfire.baseExperience(Native950FiremakingCatalog.row(40285),47),180),"Acadia bonfire XP at 47 (item page, flat)");
        require(near(Native950Bonfire.baseExperience(Native950FiremakingCatalog.row(40285),99),180),"Acadia bonfire XP at 99");
        require(near(Native950Bonfire.baseExperience(Native950FiremakingCatalog.row(1511),99),50),"Normal logs must not scale");
        for(int players=1;players<=7;players++)
            require(near(Native950Bonfire.groupMultiplier(players),1+0.01*Math.min(4,players-1)),"Group bonus for "+players+" players");
        System.out.println("PASS: "+rows.size()+" verified log rows, per-row level/XP/fire/burn-time/cadence, bonfire XP scaling and the group bonus table");
    }
    private static void assertRow(int itemId,int level,double lightXp,double bonfireXp,int cadence,int fire,int burnSeconds,int boostMinutes) {
        Native950FiremakingCatalog.Row row=Native950FiremakingCatalog.row(itemId);
        require(row!=null,"Missing row "+itemId);
        require(row.level==level&&near(row.lightXp,lightXp)&&near(row.bonfireXp,bonfireXp)&&row.bonfireTicks==cadence
                &&row.fireObjectId==fire&&row.burnSeconds==burnSeconds&&row.boostMinutes==boostMinutes,
                "Wiki values changed for "+row.name);
    }

    // ---------------------------------------------------------------- lighting

    private static void lighting(Fixture f) {
        level(f,1);
        f.clearBackpack();
        require(Native950Skilling.giveItem(f.player,1515,1),"Yew log grant failed");
        double before=f.player.getSkills().getXp(Skills.FIREMAKING);
        f.lightOption(1515);
        for(int i=0;i<6;i++)f.tick();
        require(f.inventoryAmount(1515)==1&&f.player.getSkills().getXp(Skills.FIREMAKING)==before,
                "Level 1 player lit yew logs");
        level(f,110);
        for(int itemId:new int[]{1511,10810,40285,21600,29556,58250,37902}) {
            f.clearBackpack();
            Native950FiremakingCatalog.Row row=Native950FiremakingCatalog.row(itemId);
            require(Native950Skilling.giveItem(f.player,itemId,1),"Log grant failed for "+row.name);
            require(Native950Skilling.giveItem(f.player,590,1),"Tinderbox grant failed");
            f.settle();
            double xpBefore=f.player.getSkills().getXp(Skills.FIREMAKING);
            WorldTile origin=new WorldTile(f.player);
            f.lightOption(itemId);
            for(int i=0;i<12&&World.getObjectWithSlot(origin,Region.OBJECT_SLOT_FLOOR)==null;i++)f.tick();
            WorldObject fire=World.getObjectWithSlot(origin,Region.OBJECT_SLOT_FLOOR);
            require(fire!=null&&fire.getId()==row.fireObjectId,"Wrong fire object for "+row.name+": "+(fire==null?"none":fire.getId()));
            require(Native950Firemaking.isFireObject(fire),"Fire object not verified for "+row.name);
            require(f.inventoryAmount(itemId)==0,"Lighting consumed the wrong number of "+row.name);
            double gained=f.player.getSkills().getXp(Skills.FIREMAKING)-xpBefore;
            require(near(gained,row.lightXp*rate(f.player)),"Light XP for "+row.name+": "+gained);
            // Burn time: the fire must outlive burnTicks-2 ticks and be gone a little after it.
            for(int i=0;i<row.burnTicks()-2;i++)f.tick();
            require(World.getObjectWithSlot(origin,Region.OBJECT_SLOT_FLOOR)==fire,row.name+" fire expired early");
            for(int i=0;i<20&&World.getObjectWithSlot(origin,Region.OBJECT_SLOT_FLOOR)==fire;i++)f.tick();
            require(World.getObjectWithSlot(origin,Region.OBJECT_SLOT_FLOOR)==null,row.name+" fire never expired");
            FloorItem ashes=null;
            for(FloorItem item:World.getRegion(origin.getRegionId()).getGroundItemsSafe())
                if(item.getId()==592&&item.getTile().matches(origin))ashes=item;
            require(ashes!=null,"Expired "+row.name+" fire left no ashes");
            f.created.add(ashes);
            World.removeGroundItem(ashes);
        }
        System.out.println("PASS: level gate without consumption, then six log rows lit for their exact base XP, fire object, burn time and ashes");
    }

    // ---------------------------------------------------------------- bonfire

    private static void bonfire(Fixture f) {
        level(f,110);
        for(int itemId:new int[]{1511,1521,6333,29556,58250}) {
            Native950FiremakingCatalog.Row row=Native950FiremakingCatalog.row(itemId);
            f.clearBackpack();
            require(Native950Skilling.giveItem(f.player,itemId,3),"Bonfire log grant failed for "+row.name);
            WorldObject fire=f.spawnFire(row.fireObjectId);
            Native950Bonfire.forget(f.player);
            double xpBefore=f.player.getSkills().getXp(Skills.FIREMAKING);
            Log log=Log.forId(itemId);
            require(Native950Bonfire.start(f.player,log,fire),"Bonfire action refused for "+row.name);
            int burnt=0,spent=0;
            while(burnt<3&&spent<200) {
                f.tick();spent++;
                int now=3-f.inventoryAmount(itemId);
                if(now>burnt)burnt=now;
            }
            require(burnt==3,row.name+" bonfire never burnt three logs");
            double expected=Native950Bonfire.baseExperience(row,f.player.getSkills().getLevelForXp(Skills.FIREMAKING))*3*rate(f.player);
            require(near(f.player.getSkills().getXp(Skills.FIREMAKING)-xpBefore,expected),
                    "Bonfire XP for "+row.name+": "+(f.player.getSkills().getXp(Skills.FIREMAKING)-xpBefore)+" expected "+expected);
            // Three logs cost two intervals of walking-free ticks plus the opening tick.
            require(spent>=2*row.bonfireTicks&&spent<=2*row.bonfireTicks+4,
                    row.name+" bonfire cadence was "+spent+" ticks for three logs, expected about "+(2*row.bonfireTicks));
            f.player.getActionManager().forceStop();
            World.removeObject(fire);
            f.tick();
        }
        // "Add to bonfire" must offer a choice when several usable log types are in the backpack.
        f.clearBackpack();
        require(Native950Skilling.giveItem(f.player,1511,2)&&Native950Skilling.giveItem(f.player,1521,2),"Two-type grant failed");
        WorldObject fire=f.spawnFire(70755);
        require(Native950Bonfire.usable(f.player,fire).size()==2,"Two usable log types expected");
        require(Native950Bonfire.choices(f.player,fire).size()==2,"Add-to-bonfire choice list must list both log types");
        level(f,1);
        require(Native950Bonfire.usable(f.player,fire).size()==1,"Only normal logs are usable at level 1");
        level(f,110);
        // A stale fire object is refused.
        World.removeObject(fire);f.tick();
        require(!Native950Bonfire.start(f.player,Log.NORMAL,fire),"Stale fire accepted a log");
        System.out.println("PASS: per-log bonfire XP and cadence on five rows, the add-to-bonfire choice list, its level gate and stale-fire refusal");
    }

    // ---------------------------------------------------------------- life-point boost

    private static void boost(Fixture f) {
        level(f,99);
        f.clearBackpack();
        Native950Bonfire.forget(f.player);
        f.player.setLastBonfire(0);
        require(Native950Bonfire.boostTenths(f.player)==50,"Level 99 boost must be 5.0 %");
        level(f,110);
        require(Native950Bonfire.boostTenths(f.player)==Native950Bonfire.MAX_BOOST_TENTHS,"Level 110 boost must be 5.6 %");
        require(Native950Skilling.giveItem(f.player,1511,4)&&Native950Skilling.giveItem(f.player,1513,5),"Boost log grant failed");
        WorldObject fire=f.spawnFire(70755);
        for(int i=0;i<4;i++)require(Native950Firemaking.burnBonfireLog(f.player,Log.NORMAL,fire)>0,"Normal log "+i+" refused");
        require(f.player.getLastBonfire()==0,"Four logs must not grant the boost");
        // Switching type resets the run: five magic logs then grant the magic duration, not the normal one.
        for(int i=0;i<5;i++)require(Native950Firemaking.burnBonfireLog(f.player,Log.MAGIC,fire)>0,"Magic log "+i+" refused");
        require(f.player.getLastBonfire()==60*100,"Five magic logs must grant a 60-minute boost, got "+f.player.getLastBonfire());
        require(near(Native950Bonfire.boostFraction(f.player),Native950Bonfire.MAX_BOOST_TENTHS/1000.0),"Boost size at level 110");
        require(f.player.getEquipment().getEquipmentHpIncrease()>0,"Boosted maximum life points were not applied");
        long[] snapshot=Native950Bonfire.snapshot(f.player);
        require(snapshot[1]==Native950Bonfire.MAX_BOOST_TENTHS&&snapshot[2]==60&&snapshot[0]>System.currentTimeMillis(),
                "Bonfire boost snapshot is wrong: "+java.util.Arrays.toString(snapshot));
        Native950SkillProgress progress=Native950SkillProgress.capture(f.player);
        require(sameBoost(progress.bonfireBoost(),snapshot),"Boost missing from the skill-progress snapshot");
        Native950SkillProgress decoded=decode(progress);
        require(java.util.Arrays.equals(decoded.bonfireBoost(),progress.bonfireBoost()),"Boost did not survive encode/decode");
        Native950Bonfire.forget(f.player);f.player.setLastBonfire(0);
        decoded.restore(f.player);
        require(f.player.getLastBonfire()>0&&f.player.getLastBonfire()<=60*100,"Restored boost ticks out of range: "+f.player.getLastBonfire());
        require(near(Native950Bonfire.boostFraction(f.player),Native950Bonfire.MAX_BOOST_TENTHS/1000.0),"Restored boost size");
        Native950Bonfire.pushRestoredBoost(f.player);
        // A stale saved expiry decodes as "no boost" rather than refusing the character.
        Native950SkillProgress stale=new Native950SkillProgress(new int[128],new int[64],
                Collections.<Native950Farming.Plot>emptyList(),0,0,false,new int[2],0,new boolean[12],new int[2],new int[0],
                Native950SkillProgress.V5.create().bonfireBoost(new long[]{System.currentTimeMillis()+365L*24*3600*1000,50,60}));
        require(stale.bonfireBoost()[0]==0,"An impossible saved expiry must decode as no boost");
        Native950Bonfire.forget(f.player);f.player.setLastBonfire(0);f.player.getEquipment().refreshConfigs(false);
        World.removeObject(fire);f.tick();
        System.out.println("PASS: five-in-a-row rule, log-type reset, 5.0 %/5.6 % boost sizes, applied life points, save round-trip and stale-expiry rejection");
    }

    // ---------------------------------------------------------------- firelighters, ground light, driftwood

    private static void extras(Fixture f) {
        level(f,110);
        f.clearBackpack();
        require(Native950Skilling.giveItem(f.player,1511,1)&&Native950Skilling.giveItem(f.player,7329,1),"Firelighter grant failed");
        require(Native950FiremakingCatalog.firelighterProduct(7329,1511)==7404,"Red firelighter must make red logs");
        require(Native950FiremakingCatalog.firelighterProduct(1511,10327)==10328,"White firelighter must make white logs");
        require(Native950FiremakingCatalog.firelighterProduct(1511,1521)==0,"Two logs are not a firelighter pair");
        f.useItems(7329,1511);
        f.tick();
        require(f.inventoryAmount(7404)==1&&f.inventoryAmount(1511)==0&&f.inventoryAmount(7329)==0,
                "Firelighter exchange was not atomic");
        double before=f.player.getSkills().getXp(Skills.FIREMAKING);
        WorldTile origin=new WorldTile(f.player);
        f.lightOption(7404);
        for(int i=0;i<12&&World.getObjectWithSlot(origin,Region.OBJECT_SLOT_FLOOR)==null;i++)f.tick();
        WorldObject red=World.getObjectWithSlot(origin,Region.OBJECT_SLOT_FLOOR);
        require(red!=null&&red.getId()==70769,"Red logs must light a red fire");
        require(near(f.player.getSkills().getXp(Skills.FIREMAKING)-before,50*rate(f.player)),"Red logs award 50 base XP");
        World.removeObject(red);f.tick();

        // Ground "Light": the pile already on the floor is used, nothing leaves the backpack.
        f.clearBackpack();
        require(Native950Skilling.giveItem(f.player,590,1),"Tinderbox grant failed");
        WorldTile tile=new WorldTile(f.player);
        FloorItem pile=f.drop(1511,1,tile);
        before=f.player.getSkills().getXp(Skills.FIREMAKING);
        require(f.player.getActionManager().setAction(new com.rs.game.player.actions.firemaking.Firemaking(Log.NORMAL,pile)),
                "Ground Light refused an owned pile");
        for(int i=0;i<12&&World.getObjectWithSlot(tile,Region.OBJECT_SLOT_FLOOR)==null;i++)f.tick();
        WorldObject groundFire=World.getObjectWithSlot(tile,Region.OBJECT_SLOT_FLOOR);
        require(groundFire!=null&&groundFire.getId()==70755,"Ground Light did not create the fire");
        require(near(f.player.getSkills().getXp(Skills.FIREMAKING)-before,40*rate(f.player)),"Ground Light XP");
        require(f.inventoryAmount(1511)==0,"Ground Light must not consume a backpack log");
        World.removeObject(groundFire);f.tick();

        // Driftwood: cancelling the attempt leaves damaged driftwood on the floor.
        f.clearBackpack();
        require(Native950Skilling.giveItem(f.player,37759,1)&&Native950Skilling.giveItem(f.player,590,1),"Driftwood grant failed");
        WorldTile driftTile=new WorldTile(f.player);
        Native950Firemaking.Attempt attempt=Native950Firemaking.begin(f.player,Log.DRIFTWOOD);
        require(attempt!=null,"Driftwood attempt refused");
        attempt.stop();
        boolean damaged=false;
        for(FloorItem item:World.getRegion(driftTile.getRegionId()).getGroundItemsSafe())
            if(item.getId()==37902&&item.getTile().matches(driftTile)){damaged=true;f.created.add(item);}
        require(damaged,"Cancelled driftwood was not damaged");
        for(FloorItem item:new ArrayList<FloorItem>(World.getRegion(driftTile.getRegionId()).getGroundItemsSafe()))
            if(item.getTile().matches(driftTile))World.removeGroundItem(item);

        // Equipment and familiar experience rules.
        require(near(com.rs.game.player.actions.firemaking.Firemaking.increasedExperience(f.player,100),100),"Bare hands must not change XP");
        require(near(Native950Firemaking.lightingExperience(f.player,Log.NORMAL),40),"No familiar or axe means no flat bonus");
        System.out.println("PASS: gnomish firelighter conversion and its coloured fire, ground Light on an owned pile, damaged driftwood on cancel");
    }

    // ---------------------------------------------------------------- fire spirits

    private static void spirits(Fixture f) {
        require(Native950FireSpirit.available(),"Fire spirit NPC 15451 is not pinned in this cache");
        level(f,110);
        f.clearBackpack();
        Native950FireSpirit.forget(f.player);
        Native950Bonfire.forget(f.player);
        require(Native950Skilling.giveItem(f.player,1513,3),"Magic logs for the spirit test");
        WorldObject fire=f.spawnFire(70765);
        com.rs.game.npc.NPC spirit=Native950FireSpirit.spawn(f.player,fire);
        require(spirit!=null&&spirit.getId()==Native950FireSpirit.NPC_ID,"Fire spirit did not spawn beside the fire");
        require(Native950FireSpirit.handles(spirit,1),"Fire spirit must expose its cached Collect reward option");
        int rewardsBefore=spiritRewardsHeld(f);
        require(Native950FireSpirit.collect(f.player,spirit,1),"Collect reward refused");
        require(Native950FireSpirit.boostedLogs(f.player)>=1&&Native950FireSpirit.boostedLogs(f.player)<=Native950FireSpirit.MAX_BOOSTED_LOGS,
                "Spirit must boost one to five sets of logs, got "+Native950FireSpirit.boostedLogs(f.player));
        // 26 Sep 2026 wiki pass: the full published table, delivered bank first (Fire spirit); the fourth pass paid
        // only coins/fire runes/ashes into the backpack, which is what this assertion used to check.
        require(spiritRewardsHeld(f)>rewardsBefore,"Fire spirit paid no reward");
        require(!Native950FireSpirit.handles(spirit,1),"A collected spirit must be gone");
        // The next bonfire log is worth 50 % more base experience.
        int owed=Native950FireSpirit.boostedLogs(f.player);
        double xpBefore=f.player.getSkills().getXp(Skills.FIREMAKING);
        require(Native950Firemaking.burnBonfireLog(f.player,Log.MAGIC,fire)>0,"Boosted bonfire log refused");
        double base=Native950FiremakingCatalog.row(1513).bonfireXp;
        require(near(f.player.getSkills().getXp(Skills.FIREMAKING)-xpBefore,base*1.5*rate(f.player)),
                "Fire spirit boost did not raise the base XP by 50 %");
        require(Native950FireSpirit.boostedLogs(f.player)==owed-1,"One set of logs must consume one boosted charge");
        Native950FireSpirit.forget(f.player);
        require(Native950FireSpirit.boostedLogs(f.player)==0,"Boost must clear");
        xpBefore=f.player.getSkills().getXp(Skills.FIREMAKING);
        require(Native950Firemaking.burnBonfireLog(f.player,Log.MAGIC,fire)>0,"Unboosted bonfire log refused");
        require(near(f.player.getSkills().getXp(Skills.FIREMAKING)-xpBefore,base*rate(f.player)),"Unboosted log must pay the plain base XP");
        f.player.getActionManager().forceStop();
        World.removeObject(fire);f.tick();
        System.out.println("PASS: fire spirit spawn beside a bonfire, owner-only Collect reward, its reward items and the 50 % base-XP boost countdown");
    }

    /** Every fire-spirit reward item held in the bank or the backpack (noted ashes included). */
    private static int spiritRewardsHeld(Fixture f) {
        int total=0;
        java.util.List<int[]> rows=new java.util.ArrayList<int[]>(java.util.Arrays.asList(Native950FireSpirit.MAIN));
        rows.addAll(java.util.Arrays.asList(Native950FireSpirit.CHARMS));
        for(int[] row:rows) {
            total+=f.inventoryAmount(row[0]);
            Item banked=f.player.getBank().getItem(row[0]);
            if(banked!=null)total+=banked.getAmount();
        }
        return total+f.inventoryAmount(593);
    }

    // ---------------------------------------------------------------- incense sticks

    private static void incense(Fixture f) {
        Native950FiremakingProduction.verifyCacheBindings();
        List<Native950FiremakingProduction.Row> rows=Native950FiremakingProduction.rows();
        require(rows.size()==32,"Incense chain must expose 32 records, got "+rows.size());
        require(Native950FiremakingProduction.craftRecipes(1511,"Craft").size()==1,"Logs must offer the wooden incense cut");
        require(Native950FiremakingProduction.craftRecipes(1511,"Light").isEmpty(),"Only the Craft option makes incense sticks");
        require(Native950FiremakingProduction.handles(47685,"Coat"),"Wooden incense sticks must accept Coat");
        require(Native950FiremakingProduction.handles(47692,"Add herb"),"Impious incense sticks must accept Add herb");
        require(!Native950FiremakingProduction.handles(47699,"Light"),"Lighting a finished stick is a separate buff system");

        level(f,110);
        f.clearBackpack();
        require(Native950Skilling.giveItem(f.player,1511,2),"Two logs for the incense cut");
        double before=f.player.getSkills().getXp(Skills.FIREMAKING);
        Native950Production.Recipe cut=Native950FiremakingProduction.craftRecipes(1511,"Craft").get(0);
        require(cut.level==1&&near(cut.xp,16),"Wooden incense sticks: level 1, 16 XP");
        f.player.getActionManager().setAction(new Native950ProductionAction(cut,1));
        for(int i=0;i<15&&f.inventoryAmount(47685)==0;i++)f.tick();
        require(f.inventoryAmount(47685)==1&&f.inventoryAmount(1511)==0,"Cut did not exchange two logs for one stick");
        require(near(f.player.getSkills().getXp(Skills.FIREMAKING)-before,16*rate(f.player)),"Cut experience");

        require(Native950Skilling.giveItem(f.player,20264,2),"Two impious ashes");
        before=f.player.getSkills().getXp(Skills.FIREMAKING);
        double prayerBefore=f.player.getSkills().getXp(Skills.PRAYER);
        List<Native950ProductionMenu.Choice> coat=Native950FiremakingProduction.choices(f.player,47685,"Coat");
        require(coat.size()==1,"One coating recipe per wooden stick");
        coat.get(0).start(1);
        for(int i=0;i<15&&f.inventoryAmount(47692)==0;i++)f.tick();
        require(f.inventoryAmount(47692)==1&&f.inventoryAmount(47685)==0&&f.inventoryAmount(20264)==0,"Coat did not exchange the stick and two ashes");
        require(near(f.player.getSkills().getXp(Skills.FIREMAKING)-before,16*rate(f.player)),"Coat Firemaking experience");
        require(near(f.player.getSkills().getXp(Skills.PRAYER)-prayerBefore,8*rate(f.player,Skills.PRAYER)),
                "Coat must also pay the ashes' 8 Prayer XP, got "+(f.player.getSkills().getXp(Skills.PRAYER)-prayerBefore));

        require(Native950Skilling.giveItem(f.player,249,1),"One clean guam");
        before=f.player.getSkills().getXp(Skills.FIREMAKING);
        List<Native950ProductionMenu.Choice> herb=Native950FiremakingProduction.choices(f.player,47692,"Add herb");
        require(herb.size()==3,"Impious sticks accept guam, tarromin and marrentill");
        Native950ProductionMenu.Choice guam=null;
        for(Native950ProductionMenu.Choice choice:herb)if(choice.recipe()!=null&&choice.recipe().usesInput(249))guam=choice;
        require(guam!=null,"Guam incense recipe missing");
        guam.start(1);
        for(int i=0;i<15&&f.inventoryAmount(47699)==0;i++)f.tick();
        require(f.inventoryAmount(47699)==1&&f.inventoryAmount(47692)==0&&f.inventoryAmount(249)==0,"Add herb did not exchange the stick and herb");
        require(near(f.player.getSkills().getXp(Skills.FIREMAKING)-before,24*rate(f.player)),"Guam incense experience");
        require(f.player.getSkills().getXp(Skills.PRAYER)-prayerBefore<=8*rate(f.player,Skills.PRAYER)+1e-6,"Only the coating stage pays Prayer XP");
        System.out.println("PASS: incense sticks cut, coated (with Prayer experience) and finished with a herb, every value read from the cache");
    }

    // ---------------------------------------------------------------- 26 Sep 2026 wiki pass

    /**
     * 26 Sep 2026 wiki pass: measured cadence, the corrected log values, every new boost and feature through
     * the real handlers (encrypted item options where the router owns the click).
     */
    private static void wikiPass(Fixture f) {
        measuredCadence(f);
        correctedValues(f);
        experienceBoosts(f);
        spiritTable(f);
        firelighterBuff(f);
        crystalTinderbox(f);
        buffBar(f);
        rebornPhoenix(f);
        portableBrazier(f);
        proteanLogs(f);
        lightSources(f);
        deathPersistence(f);
        Native950Firemaking.rolls=com.rs.utils.Utils::random;
        System.out.println("PASS: wikiPass");
    }

    /** Cursed magic at level 75, blisterwood 303.5, acadia's flat 180 on a bonfire - lit and burnt for real. */
    private static void correctedValues(Fixture f) {
        clearFloorFires(f);
        for(int[] row:new int[][]{{13567,3038,75},{21600,3035,76}}) { // light XP x10 and the level: cursed magic, blisterwood
            level(f,row[2]);
            f.clearBackpack();
            require(Native950Skilling.giveItem(f.player,row[0],1)&&Native950Skilling.giveItem(f.player,590,1),"Grant "+row[0]);
            WorldTile origin=new WorldTile(f.player);
            double before=f.player.getSkills().getXp(Skills.FIREMAKING);
            f.lightOption(row[0]);
            for(int i=0;i<12&&World.getObjectWithSlot(origin,Region.OBJECT_SLOT_FLOOR)==null;i++)f.tick();
            require(World.getObjectWithSlot(origin,Region.OBJECT_SLOT_FLOOR)!=null,"Level "+row[2]+" could not light "+row[0]);
            require(near(f.player.getSkills().getXp(Skills.FIREMAKING)-before,row[1]/10.0*rate(f.player)),
                    "Light XP for "+row[0]+": "+(f.player.getSkills().getXp(Skills.FIREMAKING)-before));
            World.removeObject(World.getObjectWithSlot(origin,Region.OBJECT_SLOT_FLOOR));f.tick();
        }
        level(f,47);
        f.clearBackpack();
        require(Native950Skilling.giveItem(f.player,40285,1),"Acadia grant");
        WorldObject fire=f.spawnFire(114143);
        Native950Bonfire.forget(f.player);
        double before=f.player.getSkills().getXp(Skills.FIREMAKING);
        require(Native950Firemaking.burnBonfireLog(f.player,Log.ACADIA,fire)>0,"Acadia bonfire log refused");
        require(near(f.player.getSkills().getXp(Skills.FIREMAKING)-before,180*rate(f.player)),"Acadia bonfire XP at level 47 must be 180");
        World.removeObject(fire);f.tick();
        System.out.println("PASS: corrected values - cursed magic lit at level 75, blisterwood 303.5, acadia bonfire 180 at level 47");
    }

    /** Dwarven army axe carried, brawling gloves charges and disintegration, Firemaking cape family. */
    private static void experienceBoosts(Fixture f) {
        level(f,110);
        f.clearBackpack();
        require(Native950Skilling.giveItem(f.player,21340,1)&&Native950Skilling.giveItem(f.player,1511,2)&&Native950Skilling.giveItem(f.player,590,1),"Axe grant");
        require(near(Native950Firemaking.lightingExperience(f.player,Log.NORMAL),43),"Carried dwarven army axe must add 3 to normal logs");
        require(near(Native950Firemaking.lightingExperience(f.player,Log.WILLOW),90),"The axe must not touch willow logs");
        WorldObject fire=f.spawnFire(70755);
        Native950Bonfire.forget(f.player);
        double before=f.player.getSkills().getXp(Skills.FIREMAKING);
        require(Native950Firemaking.burnBonfireLog(f.player,Log.NORMAL,fire)>0,"Axe bonfire log refused");
        require(near(f.player.getSkills().getXp(Skills.FIREMAKING)-before,53*rate(f.player)),
                "Bonfire normal log with the axe carried must be 50 + 3 base XP (Calculator:Firemaking/Burning logs: 53)");
        World.removeObject(fire);f.tick();
        // Brawling gloves: +50 %, one charge per experience drop, disintegrate on the last.
        f.clearBackpack();
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HANDS,new Item(13851,1));
        require(Native950FiremakingBoosts.brawlingCharges(f.player)==Native950FiremakingBoosts.BRAWLING_CHARGES,"Fresh gloves carry 1,277 charges");
        require(Native950Skilling.giveItem(f.player,1511,1)&&Native950Skilling.giveItem(f.player,590,1),"Glove log grant");
        WorldTile origin=new WorldTile(f.player);
        before=f.player.getSkills().getXp(Skills.FIREMAKING);
        f.lightOption(1511);
        for(int i=0;i<12&&World.getObjectWithSlot(origin,Region.OBJECT_SLOT_FLOOR)==null;i++)f.tick();
        require(near(f.player.getSkills().getXp(Skills.FIREMAKING)-before,60*rate(f.player)),"Brawling gloves must give 40 x 1.5");
        require(Native950FiremakingBoosts.brawlingCharges(f.player)==1276,"One glove charge per experience drop, got "+Native950FiremakingBoosts.brawlingCharges(f.player));
        World.removeObject(World.getObjectWithSlot(origin,Region.OBJECT_SLOT_FLOOR));f.tick();
        Item worn=f.player.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_HANDS);
        worn.setCharges(1);
        require(Native950ItemState.decode(Native950ItemState.capture(worn).encode()).isEmpty()==false,"Glove charges must be a persisted item state");
        fire=f.spawnFire(70755);
        f.clearBackpack();
        require(Native950Skilling.giveItem(f.player,1511,1),"Last-charge log");
        require(Native950Firemaking.burnBonfireLog(f.player,Log.NORMAL,fire)>0,"Last-charge bonfire log refused");
        require(f.player.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_HANDS)==null,"Gloves must disintegrate on their last charge");
        World.removeObject(fire);f.tick();
        // Firemaking cape family joins the shared passive-cape catalogue.
        Native950SkillcapePerks.verifyCacheBindings();
        f.player.getSkills().setXpWithoutRefresh(Skills.FIREMAKING,104273167); // Master capes need 120 (virtual) Firemaking.
        for(int cape:new int[]{9804,9805,31289,34286,34287,53789,53816,53845}) {
            f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_CAPE,new Item(cape,1));
            require(Native950SkillcapePerks.firemaking(f.player)&&!Native950SkillcapePerks.thieving(f.player),"Firemaking cape family not recognised: "+cape);
        }
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_CAPE,null);
        require(!Native950SkillcapePerks.firemaking(f.player),"No cape, no perk");
        level(f,110);
        System.out.println("PASS: dwarven army axe carried (+3 lit and on a bonfire), brawling gloves x1.5 with charges and disintegration, Firemaking cape family");
    }

    /** The full fire-spirit table, reward multipliers, per-log clue fractions, the cape's -75 and bank-first delivery. */
    private static void spiritTable(Fixture f) {
        level(f,110);
        f.clearBackpack();
        java.util.Set<Integer> main=new java.util.HashSet<Integer>();
        for(int[] row:Native950FireSpirit.MAIN){main.add(row[0]);require(Native950FiremakingCatalog.pinned("item",row[0]),"Unpinned reward "+row[0]);}
        require(Native950FireSpirit.MAIN.length==32&&Native950FireSpirit.CHARMS.length==4,"The published table has 32 main rows and 4 charms");
        // A scripted roll of 0 picks the first main row (copper stone spirit) and its minimum; 99 skips every charm.
        final int[] script={0,0,99,99,99,99};
        final int[] at={0};
        List<Item> rewards=Native950FireSpirit.rewards(f.player,null,n -> script[Math.min(at[0]++,script.length-1)]%n);
        require(rewards.size()==1&&rewards.get(0).getId()==44799&&rewards.get(0).getAmount()==1,"Scripted main roll: "+rewards);
        // Brooch (+20 %) and firelighter buff (+30 %) multiply quantities by 1.5 together: fire runes 120 -> 180.
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_POCKET,new Item(50464,1));
        require(Native950FiremakingBoosts.brooch(f.player)&&near(Native950FiremakingBoosts.spiritRewardMultiplier(f.player),1.2),"Brooch multiplier");
        require(Native950Skilling.giveItem(f.player,7329,1),"Firelighter");
        f.itemOption(7329,1);
        require(Native950FiremakingBoosts.firelighterActive(f.player)&&near(Native950FiremakingBoosts.spiritRewardMultiplier(f.player),1.5),"Brooch + firelighter = 1.5");
        int fireRune=-1,weight=0;
        for(int i=0;i<Native950FireSpirit.MAIN.length;i++){if(Native950FireSpirit.MAIN[i][0]==554){fireRune=weight;break;}weight+=Native950FireSpirit.MAIN[i][3];}
        final int pick=fireRune;
        final int[] step={0};
        rewards=Native950FireSpirit.rewards(f.player,null,n -> step[0]++==0?pick:n-1);
        require(rewards.get(0).getId()==554&&rewards.get(0).getAmount()==180,"Fire runes 120 x 1.5 = 180, got "+rewards);
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_POCKET,null);
        Native950FiremakingBoosts.forgetFirelighter(f.player);
        // Clue fractions: magic logs 3/263 easy, 2/263 medium, 1/263 hard, 1/263 elite; cape wearers roll over 188.
        int[] rolled={0};
        require(Native950FireSpirit.clue(f.player,Log.MAGIC,n -> {rolled[0]=n;return 0;})==42006&&rolled[0]==263,"Magic easy clue over 263");
        require(Native950FireSpirit.clue(f.player,Log.MAGIC,n -> 3)==42007&&Native950FireSpirit.clue(f.player,Log.MAGIC,n -> 5)==42008
                &&Native950FireSpirit.clue(f.player,Log.MAGIC,n -> 6)==42009&&Native950FireSpirit.clue(f.player,Log.MAGIC,n -> 7)==0,"Magic clue tiers");
        require(Native950FireSpirit.clue(f.player,Log.ELDER,n -> 0)==42007&&Native950FireSpirit.clue(f.player,Log.OAK,n -> 0)==0
                &&Native950FireSpirit.clue(f.player,Log.WILLOW,n -> {rolled[0]=n;return 0;})==42006&&rolled[0]==257,"Elder/oak/willow clue rules");
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_CAPE,new Item(9804,1));
        Native950FireSpirit.clue(f.player,Log.MAGIC,n -> {rolled[0]=n;return 0;});
        require(rolled[0]==188,"Firemaking cape must reduce the magic denominator 263 by 75, got "+rolled[0]);
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_CAPE,null);
        // Bank first, then the backpack (ashes noted), then the floor.
        f.player.getBank().clearBank();
        require("bank".equals(Native950FireSpirit.deliver(f.player,new Item(592,4)))&&f.player.getBank().getItem(592).getAmount()==4,"Rewards go to the bank first");
        f.player.getBank().clearBank();
        for(int id=1;f.player.getBank().hasBankSpace()&&id<20000;id++)
            if(Native950CacheItems.entry(id)!=null&&id!=592&&id!=593)f.player.getBank().addItem(new Item(id,1),false);
        require(!f.player.getBank().hasBankSpace(),"Could not fill the bank for the delivery test");
        require("backpack".equals(Native950FireSpirit.deliver(f.player,new Item(592,4)))&&f.inventoryAmount(593)==4,"A full bank sends noted ashes to the backpack");
        for(int slot=0;slot<28;slot++)f.player.getInventory().items.set(slot,new Item(1511,1));
        require("floor".equals(Native950FireSpirit.deliver(f.player,new Item(592,4))),"A full bank and backpack drop the reward");
        for(FloorItem item:new ArrayList<FloorItem>(World.getRegion(f.player.getRegionId()).getGroundItemsSafe()))
            if(item.getId()==593&&item.getTile().matches(f.player))World.removeGroundItem(item);
        f.player.getBank().clearBank();
        f.clearBackpack();
        System.out.println("PASS: fire-spirit table (32 main rows, 4 separate charms, per-log clue fractions, cape -75), brooch/firelighter x1.5, bank-first delivery");
    }

    /** Strike through the real backpack option: 5 minutes, 60-minute cap, spirits auto-collected. */
    private static void firelighterBuff(Fixture f) {
        f.clearBackpack();
        Native950FiremakingBoosts.forgetFirelighter(f.player);
        require(Native950Skilling.giveItem(f.player,7331,13),"Firelighters");
        require(Native950FiremakingBoosts.strike(f.player,27,7331),"Recognised stale-slot strike");
        require(f.inventoryAmount(7331)==13&&!Native950FiremakingBoosts.firelighterActive(f.player),
                "A stale selected slot must not consume another firelighter stack or grant a buff");
        f.itemOption(7331,1);
        int ticks=Native950FiremakingBoosts.firelighterTicks(f.player);
        require(f.inventoryAmount(7331)==12&&ticks>=Native950FiremakingBoosts.FIRELIGHTER_TICKS-5&&ticks<=Native950FiremakingBoosts.FIRELIGHTER_TICKS,
                "Strike must consume one firelighter for five minutes, got "+ticks);
        for(int i=0;i<11;i++)f.itemOption(7331,1);
        ticks=Native950FiremakingBoosts.firelighterTicks(f.player);
        require(f.inventoryAmount(7331)==1&&ticks>5900&&ticks<=6000,"Twelve strikes reach the 60-minute cap, got "+ticks+" and "+f.inventoryAmount(7331)+" left");
        f.itemOption(7331,1);
        require(f.inventoryAmount(7331)==1,"A 13th strike past 60 minutes must not consume the firelighter");
        f.player.getBank().clearBank();
        int held=spiritRewardsHeld(f);
        WorldObject fire=f.spawnFire(70765);
        com.rs.game.npc.NPC spirit=Native950FireSpirit.spawn(f.player,fire,Log.MAGIC);
        require(spirit!=null&&!Native950FireSpirit.handles(spirit,1)&&spiritRewardsHeld(f)>held&&Native950FireSpirit.boostedLogs(f.player)>=1,
                "The firelighter buff must collect the spirit as it appears");
        Native950FireSpirit.forget(f.player);
        f.player.getBank().clearBank();
        World.removeObject(fire);f.tick();
        System.out.println("PASS: firelighter Strike (encrypted option) - 5 minutes each, 60-minute cap, spirits auto-collected");
    }

    /** 3.57 % charge per spirit from the cached 5600: 28 spirits, then the crystal tool seed. */
    private static void crystalTinderbox(Fixture f) {
        f.clearBackpack();
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON,new Item(32637,1));
        require(Native950FiremakingBoosts.crystalTinderbox(f.player)&&Native950FiremakingBoosts.crystalCharge(f.player)==5600,"New tinderbox charge");
        Native950FiremakingBoosts.degradeCrystalTinderbox(f.player);
        Item used=f.player.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_WEAPON);
        require(used!=null&&used.getId()==32638&&Native950FiremakingBoosts.crystalCharge(f.player)==5400,"One spirit costs 200 of 5600");
        int spirits=1;
        while(f.player.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_WEAPON)!=null&&spirits<40){Native950FiremakingBoosts.degradeCrystalTinderbox(f.player);spirits++;}
        require(spirits==28&&f.inventoryAmount(32208)==1,"The tinderbox must last 28 spirits and revert to a crystal tool seed, got "+spirits);
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON,new Item(39657,1));
        require(Native950FiremakingBoosts.crystalTinderbox(f.player)&&Native950FiremakingBoosts.crystalCharge(f.player)==-1,"Augmented: x5, no seed degradation");
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON,null);
        f.clearBackpack();
        System.out.println("PASS: crystal tinderbox 28 spirits (200/5600 each) then a crystal tool seed; augmented keeps the x5 without degrading");
    }

    /** Bonfire Boost Active (31989) and the firelighter buff (6957) on the real 950 buff bar. */
    private static void buffBar(Fixture f) {
        Native950BuffBar.verifyCacheBindings();
        require(Native950BuffBar.driven(31989)&&Native950BuffBar.driven(6957)&&Native950BuffBar.route(31989)==Native950BuffBar.ROUTE_DURATION,
                "Bonfire and firelighter structs must be driven through script 4252");
        Native950BuffBar.attach(f.player);Native950BuffBar.bootstrap(f.player);
        require(Native950BuffBar.mounted(f.player),"Buff bar did not mount");
        f.clearBackpack();
        level(f,99);
        Native950Bonfire.forget(f.player);f.player.setLastBonfire(0);
        require(Native950Skilling.giveItem(f.player,1511,5),"Boost logs");
        WorldObject fire=f.spawnFire(70755);
        f.output.clear();
        for(int i=0;i<5;i++)require(Native950Firemaking.burnBonfireLog(f.player,Log.NORMAL,fire)>0,"Boost log "+i);
        f.tick();
        require(Native950BuffBar.shown(f.player,31989)==600,"Bonfire Boost Active must be on the bar for 6 minutes, got "+Native950BuffBar.shown(f.player,31989));
        require(scriptSent(f,10624,31989)&&scriptSent(f,4252,31989),"Scripts 10624/4252 must carry struct 31989");
        f.player.setLastBonfire(1);f.tick();
        require(Native950BuffBar.shown(f.player,31989)==-1,"The entry must leave the bar when the boost runs out");
        // A boost restored at login is published once the bar is mounted (the next world tick).
        Native950Bonfire.restore(f.player,new long[]{System.currentTimeMillis()+120000L,50,6});
        Native950Bonfire.pushRestoredBoost(f.player);
        f.tick();
        require(Native950BuffBar.shown(f.player,31989)>0,"A restored boost must reappear on the bar");
        Native950Bonfire.forget(f.player);f.player.setLastBonfire(0);Native950BuffBar.clear(f.player,31989);f.player.getEquipment().refreshConfigs(false);
        require(Native950Skilling.giveItem(f.player,7330,1),"Firelighter");
        f.itemOption(7330,1);
        require(Native950BuffBar.shown(f.player,6957)>0,"Firelighter buff must be on the bar");
        Native950FireSpirit.restoreBoost(f.player,4);
        Native950FeatureState saved=Native950FeatureState.capture(f.player);
        Native950FireSpirit.forget(f.player);
        require(Native950BuffBar.shown(f.player,6957)==-1,"Logout cleanup must remove the old firelighter HUD entry");
        try {
            java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
            saved.encode(new java.io.DataOutputStream(bytes));
            Native950FeatureState.decode(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray()))).restore(f.player);
        } catch(java.io.IOException failure) { throw new AssertionError("Firemaking checkpoint round-trip",failure); }
        Native950FiremakingBoosts.pushRestoredFirelighter(f.player);f.tick();
        require(Native950BuffBar.shown(f.player,6957)>490&&Native950FireSpirit.boostedLogs(f.player)==4,
                "Restored firelighter timer and unspent spirit XP must survive reconnect and replay on the HUD");

        Native950FireSpirit.forget(f.player);
        require(Native950BuffBar.shown(f.player,6957)==-1,"Firelighter cleanup must clear the restored entry");
        World.removeObject(fire);f.tick();
        System.out.println("PASS: buff bar - Bonfire Boost Active 31989, firelighter 6957, checkpoint/reconnect and real death-reset persistence");
    }
    /** Death clears the interaction fixture's transient bindings, so exercise it after all item routes. */
    private static void deathPersistence(Fixture f) {
        Native950FiremakingState.restore(f.player,Native950FiremakingState.encode(300000,4));
        Native950Bonfire.restore(f.player,new long[]{com.rs.utils.Utils.currentTimeMillis()+120000L,50,6});
        int bonfireTicks=f.player.getLastBonfire();
        f.player.reset(true);
        require(Native950FiremakingBoosts.firelighterTicks(f.player)>490&&Native950FireSpirit.boostedLogs(f.player)==4,
                "The real death reset must preserve Firemaking effects");
        Native950BuffBar.attach(f.player);Native950BuffBar.bootstrap(f.player);f.tick();
        require(Native950BuffBar.shown(f.player,6957)>490,"The reset Firemaking buff must replay on the mounted HUD");
        require(f.player.getLastBonfire()>=bonfireTicks-3&&f.player.getLastBonfire()<=bonfireTicks,
                "Death must preserve remaining bonfire time without refreshing it");
        require(near(Native950Bonfire.boostFraction(f.player),0.05)&&Native950BuffBar.shown(f.player,31989)>190,
                "Death must preserve the granted bonfire percentage and replay the life-point HUD");
        Native950Bonfire.forget(f.player);f.player.setLastBonfire(0);
        Native950FireSpirit.forget(f.player);
        require(Native950BuffBar.shown(f.player,6957)==-1,"Death-restored firelighter cleanup");
        System.out.println("PASS: real Player.reset(true) preserves firelighter time, spirit XP and bonfire life points, with HUD replay");
    }
    private static boolean scriptSent(Fixture f,int script,int struct) {
        for(Frame frame:f.output) {
            if(frame.kind!=ServerPacket.RUNCLIENTSCRIPT)continue;
            byte[] raw=frame.body;
            boolean hasScript=false,hasStruct=false;
            for(int i=0;i+4<=raw.length;i++) {
                int v=((raw[i]&255)<<24)|((raw[i+1]&255)<<16)|((raw[i+2]&255)<<8)|(raw[i+3]&255);
                int le=((raw[i+3]&255)<<24)|((raw[i+2]&255)<<16)|((raw[i+1]&255)<<8)|(raw[i]&255);
                if(v==script||le==script)hasScript=true;
                if(v==struct||le==struct)hasStruct=true;
            }
            if(hasScript&&hasStruct)return true;
        }
        return false;
    }

    /** Reborn phoenix: 7 % chance to burn two logs at once, both paying bonfire experience. */
    private static void rebornPhoenix(Fixture f) {
        int pouch=0;
        for(Native950Familiars.Profile profile:Native950Familiars.profiles())if(profile.npcId==21092)pouch=profile.pouchId;
        require(pouch>0,"Reborn phoenix pouch not in the Summoning catalogue");
        Native950Familiars.restore(f.player,new int[]{pouch,3000});
        require(Native950FiremakingBoosts.rebornPhoenix(f.player)&&Native950FiremakingBoosts.doubleLog(f.player,6)&&!Native950FiremakingBoosts.doubleLog(f.player,7),
                "Reborn phoenix 7 % window");
        level(f,110);f.clearBackpack();
        require(Native950Skilling.giveItem(f.player,1513,4),"Phoenix logs");
        WorldObject fire=f.spawnFire(70765);
        Native950Bonfire.forget(f.player);
        Native950Firemaking.rolls=n -> 0;
        double before=f.player.getSkills().getXp(Skills.FIREMAKING);
        require(Native950Firemaking.burnBonfireLog(f.player,Log.MAGIC,fire)>0,"Phoenix bonfire log refused");
        require(f.inventoryAmount(1513)==2&&near(f.player.getSkills().getXp(Skills.FIREMAKING)-before,2*309.5*rate(f.player)),
                "Reborn phoenix must burn two logs for two logs' experience");
        Native950Firemaking.rolls=n -> n-1;
        require(Native950Firemaking.burnBonfireLog(f.player,Log.MAGIC,fire)>0&&f.inventoryAmount(1513)==1,"A failed roll burns one log");
        Native950Familiars.restore(f.player,new int[]{0,0});
        World.removeObject(fire);f.tick();
        System.out.println("PASS: reborn phoenix double log (two logs, two experience drops) and its single-log miss");
    }

    /** Portable brazier: Deploy/Extend through the real item options, +14.4 %, saved logs, 66-minute boost, expiry. */
    private static void portableBrazier(Fixture f) {
        require(Native950PortableBrazier.available(),"Portable brazier identities not pinned");
        level(f,110);f.clearBackpack();clearFloorFires(f);
        Native950Bonfire.forget(f.player);f.player.setLastBonfire(0);
        require(Native950Skilling.giveItem(f.player,35228,2)&&Native950Skilling.giveItem(f.player,1513,5),"Brazier grant");
        WorldTile front=Native950PortableBrazier.inFront(f.player);
        f.itemOption(35228,1); // Deploy
        WorldObject brazier=World.getObjectWithSlot(front,Region.OBJECT_SLOT_FLOOR);
        require(brazier!=null&&brazier.getId()==Native950PortableBrazier.OBJECT&&Native950PortableBrazier.isBrazier(brazier)
                &&f.inventoryAmount(35228)==1,"Deploy must place scenery 106601 in front of the player");
        int left=Native950PortableBrazier.remaining(brazier);
        require(left>=Native950PortableBrazier.LIFETIME_TICKS-3&&left<=Native950PortableBrazier.LIFETIME_TICKS,"Five minutes, got "+left);
        require(Native950FiremakingCatalog.addsLogs(brazier,1)&&!Native950FiremakingCatalog.addsLogs(brazier,2),"Cached option 1 is Add logs");
        f.itemOption(35228,2); // Extend existing
        require(Native950PortableBrazier.remaining(brazier)>left+400&&f.inventoryAmount(35228)==0,"Extend must add five minutes");
        // Magic logs: 309.5 x 1.1 x 1.04 = 354.068 base; a saved log still pays in full.
        Native950Firemaking.rolls=n -> n-1;
        double before=f.player.getSkills().getXp(Skills.FIREMAKING);
        require(Native950Firemaking.burnBonfireLog(f.player,Log.MAGIC,brazier)>0,"Brazier log refused");
        require(f.inventoryAmount(1513)==4&&near(f.player.getSkills().getXp(Skills.FIREMAKING)-before,309.5*1.1*1.04*rate(f.player)),
                "Brazier XP must be bonfire x 1.144");
        require(f.player.getLastBonfire()==Native950PortableBrazier.BOOST_MINUTES*100,"One brazier log grants the 66-minute boost");
        Native950Firemaking.rolls=n -> 9;
        before=f.player.getSkills().getXp(Skills.FIREMAKING);
        require(Native950Firemaking.burnBonfireLog(f.player,Log.MAGIC,brazier)>0&&f.inventoryAmount(1513)==4,"Roll 9 of 100 saves the log");
        require(near(f.player.getSkills().getXp(Skills.FIREMAKING)-before,309.5*1.144*rate(f.player)),"A saved log grants full experience");
        Native950Firemaking.rolls=n -> 10;
        require(Native950Firemaking.burnBonfireLog(f.player,Log.MAGIC,brazier)>0&&f.inventoryAmount(1513)==3,"Roll 10 without a brooch burns the log");
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_POCKET,new Item(50462,1));
        require(Native950Firemaking.burnBonfireLog(f.player,Log.MAGIC,brazier)>0&&f.inventoryAmount(1513)==3,"The brooch doubles the save chance to 20 %");
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_POCKET,null);
        f.player.setLastBonfire(1000);
        Native950Firemaking.rolls=n -> n-1;
        require(Native950Firemaking.burnBonfireLog(f.player,Log.MAGIC,brazier)>0&&f.player.getLastBonfire()==6600,"Every brazier log refreshes the boost");
        // The real Bonfire action runs on the brazier too.
        require(Native950Bonfire.start(f.player,Log.MAGIC,brazier),"Bonfire action refused on a brazier");
        int logs=f.inventoryAmount(1513);
        for(int i=0;i<20&&f.inventoryAmount(1513)==logs;i++)f.tick();
        require(f.inventoryAmount(1513)==logs-1,"The Bonfire action did not burn on the brazier");
        f.player.getActionManager().forceStop();
        int remaining=Native950PortableBrazier.remaining(brazier);
        for(int i=0;i<remaining+2;i++)f.tick();
        require(World.getObjectWithSlot(front,Region.OBJECT_SLOT_FLOOR)==null&&Native950PortableBrazier.remaining(brazier)==-1,"The brazier must expire");
        Native950Bonfire.forget(f.player);f.player.setLastBonfire(0);f.player.getEquipment().refreshConfigs(false);
        System.out.println("PASS: portable brazier - Deploy/Extend (encrypted options), x1.144 XP, 10 %/20 % saved logs with full XP, 66-minute refreshed boost, Bonfire action, expiry");
    }

    /** Light sources: the backpack "Light" swaps the unlit item for the lit one at the published level, no XP. */
    private static void lightSources(Fixture f) {
        f.clearBackpack();
        level(f,48);
        require(Native950Skilling.giveItem(f.player,36,1)&&Native950Skilling.giveItem(f.player,4548,1)&&Native950Skilling.giveItem(f.player,590,1),"Light source grant");
        double before=f.player.getSkills().getXp(Skills.FIREMAKING);
        f.itemOption(36,lightOption(36));
        f.itemOption(4548,lightOption(4548));
        require(f.inventoryAmount(33)==1&&f.inventoryAmount(36)==0,"The white candle must light");
        require(f.inventoryAmount(4548)==1&&f.inventoryAmount(4550)==0,"A bullseye lantern needs 49 Firemaking");
        require(f.player.getSkills().getXp(Skills.FIREMAKING)==before,"Lighting a light source gives no experience");
        level(f,49);
        before=f.player.getSkills().getXp(Skills.FIREMAKING);
        f.itemOption(4548,lightOption(4548));
        require(f.inventoryAmount(4550)==1&&f.inventoryAmount(4548)==0,"The bullseye lantern must light at 49");
        require(f.player.getSkills().getXp(Skills.FIREMAKING)==before,"Lighting a light source gives no experience");
        for(int[] row:Native950LightSources.SOURCES)require(Native950LightSources.row(row[0])!=null,"Light source identity changed: "+row[0]);
        f.clearBackpack();
        System.out.println("PASS: light sources - twelve verified unlit/lit pairs, level gate (bullseye 49), encrypted Light option, no experience");
    }
    private static int lightOption(int id) {
        String[] options=com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).inventoryOptions;
        for(int i=0;i<options.length;i++)if("Light".equalsIgnoreCase(options[i]))return i+1;
        throw new AssertionError("No Light option on "+id);
    }

    /** Protean logs: the Light option pays the level band, the fire is 96599, a bonfire pays its band every 8 ticks. */
    private static void proteanLogs(Fixture f) {
        require(Native950Firemaking.isSupportedLog(34528),"Protean logs must now be lightable");
        require(!Native950Firemaking.isSupportedLog(53457),"Protean logs (Firemaking) still has no Light option");
        require(near(Native950ProteanLogs.lineExperience(1),70)&&near(Native950ProteanLogs.lineExperience(45),236.2)
                &&near(Native950ProteanLogs.lineExperience(81),531.6)&&near(Native950ProteanLogs.lineExperience(99),760),"Protean line bands");
        require(near(Native950ProteanLogs.bonfireExperience(60),455)&&near(Native950ProteanLogs.bonfireExperience(82),787.5),"Protean bonfire bands");
        level(f,90);f.clearBackpack();clearFloorFires(f);
        require(Native950Skilling.giveItem(f.player,34528,20)&&Native950Skilling.giveItem(f.player,590,1),"Protean grant");
        WorldTile origin=new WorldTile(f.player);
        double before=f.player.getSkills().getXp(Skills.FIREMAKING);
        f.itemOption(34528,2);
        for(int i=0;i<12&&World.getObjectWithSlot(origin,Region.OBJECT_SLOT_FLOOR)==null;i++)f.tick();
        WorldObject fire=World.getObjectWithSlot(origin,Region.OBJECT_SLOT_FLOOR);
        require(fire!=null&&fire.getId()==96599&&f.inventoryAmount(34528)==19,"Protean Light must burn one log into fire 96599");
        require(near(f.player.getSkills().getXp(Skills.FIREMAKING)-before,760*rate(f.player)),"Protean line XP at level 90 is 760");
        f.settle();
        Native950Bonfire.forget(f.player);
        require(Native950Bonfire.usable(f.player,fire).contains(Log.PROTEAN),"Protean logs must be offered for the bonfire");
        List<Integer> drops=new ArrayList<Integer>();
        require(Native950Bonfire.start(f.player,Log.PROTEAN,fire),"Protean bonfire refused");
        double xp=f.player.getSkills().getXp(Skills.FIREMAKING);
        for(int tick=0;tick<40&&drops.size()<3;tick++){f.tick();double now=f.player.getSkills().getXp(Skills.FIREMAKING);if(now>xp){drops.add(tick);xp=now;}}
        require(drops.size()==3&&gaps(drops,8),"Protean logs on a bonfire: 8 ticks per log, got "+drops);
        f.player.getActionManager().forceStop();
        before=f.player.getSkills().getXp(Skills.FIREMAKING);
        require(Native950Firemaking.burnBonfireLog(f.player,Log.PROTEAN,fire)>0,"Protean bonfire log");
        require(near(f.player.getSkills().getXp(Skills.FIREMAKING)-before,787.5*rate(f.player)),"Protean bonfire XP at 90 is 787.5");
        World.removeObject(fire);f.tick();
        Native950Bonfire.forget(f.player);f.player.setLastBonfire(0);f.player.getEquipment().refreshConfigs(false);
        f.clearBackpack();
        System.out.println("PASS: protean logs - Light (encrypted option) for the level band, fire 96599, bonfire band and 8-tick cadence");
    }

    /** Ticks between consecutive experience drops, clicking the next log on the first idle tick. */
    private static void measuredCadence(Fixture f) {
        level(f,110);
        f.clearBackpack();
        require(Native950Skilling.giveItem(f.player,1511,4)&&Native950Skilling.giveItem(f.player,590,1),"Line logs");
        WorldTile row=openRow();
        f.player.setNextWorldTile(row);f.tick();f.tick();
        List<Integer> drops=new ArrayList<Integer>();
        double xp=f.player.getSkills().getXp(Skills.FIREMAKING);
        int clicks=0;
        for(int tick=0;tick<80&&drops.size()<4;tick++) {
            boolean idle=f.player.getActionManager().getAction()==null&&!f.player.hasWalkSteps()
                    &&f.player.getTemporaryAttributtes().get("native950.firemaking.pending")==null;
            if(idle&&clicks==drops.size()&&f.inventoryAmount(1511)>0){f.lightOptionNow(1511);clicks++;}
            f.tick();
            double now=f.player.getSkills().getXp(Skills.FIREMAKING);
            if(now>xp){drops.add(tick);xp=now;}
        }
        System.out.println("MEASURE line lighting XP ticks: "+drops);
        require(drops.size()==4&&gaps(drops,4),"Line lighting must be 4 ticks per log (Game tick/Ticks per action), got "+drops);
        for(WorldObject fire:new ArrayList<WorldObject>(f.fires))if(World.getObjectWithType(fire,fire.getType())!=null)World.removeObject(fire);
        clearFloorFires(f);
        f.clearBackpack();
        require(Native950Skilling.giveItem(f.player,1513,4),"Bonfire logs");
        WorldObject fire=f.spawnFire(70765);
        Native950Bonfire.forget(f.player);
        require(Native950Bonfire.start(f.player,Log.MAGIC,fire),"Bonfire refused");
        drops.clear();xp=f.player.getSkills().getXp(Skills.FIREMAKING);
        for(int tick=0;tick<60&&drops.size()<4;tick++){f.tick();double now=f.player.getSkills().getXp(Skills.FIREMAKING);if(now>xp){drops.add(tick);xp=now;}}
        System.out.println("MEASURE bonfire magic XP ticks: "+drops);
        require(drops.size()==4&&gaps(drops,6),"Magic logs on a bonfire must be 6 ticks per log, got "+drops);
        f.player.getActionManager().forceStop();World.removeObject(fire);f.tick();
        // Incense: stage 1 (cut) and stage 3 (add herb) through the real production action.
        f.clearBackpack();
        require(Native950Skilling.giveItem(f.player,1511,6),"Incense logs");
        List<Integer> cut=productionDrops(f,Native950FiremakingProduction.craftRecipes(1511,"Craft").get(0),47685,3);
        System.out.println("MEASURE incense cut ticks: "+cut);
        require(cut.size()==3&&gaps(cut,5),"Wooden incense sticks: Infobox Recipe ticks = 5, got "+cut);
        f.clearBackpack();
        require(Native950Skilling.giveItem(f.player,47692,3)&&Native950Skilling.giveItem(f.player,249,3),"Incense herb stage");
        Native950Production.Recipe guam=null;
        for(Native950ProductionMenu.Choice choice:Native950FiremakingProduction.choices(f.player,47692,"Add herb"))if(choice.recipe()!=null&&choice.recipe().usesInput(249))guam=choice.recipe();
        List<Integer> herb=productionDrops(f,guam,47699,3);
        System.out.println("MEASURE incense herb ticks: "+herb);
        require(herb.size()==3&&gaps(herb,6),"Guam incense sticks: Infobox Recipe ticks = 6, got "+herb);
        System.out.println("PASS: measured cadence - line lighting 4, bonfire (magic) 6, incense cut 5 and herb 6 ticks per item");
    }
    private static boolean gaps(List<Integer> ticks,int gap) {
        for(int i=1;i<ticks.size();i++)if(ticks.get(i)-ticks.get(i-1)!=gap)return false;
        return true;
    }
    private static List<Integer> productionDrops(Fixture f,Native950Production.Recipe recipe,int product,int count) {
        require(f.player.getActionManager().setAction(new Native950ProductionAction(recipe,count)),"Cannot start "+recipe.label);
        List<Integer> drops=new ArrayList<Integer>();int have=f.inventoryAmount(product);
        for(int tick=0;tick<60&&drops.size()<count;tick++){f.tick();int now=f.inventoryAmount(product);if(now>have){drops.add(tick);have=now;}}
        f.player.getActionManager().forceStop();
        return drops;
    }
    /** A tile with five fire-clear tiles to its west, near the fixture's home, for a line of fires. */
    private static WorldTile openRow() {
        for(int y=3250;y<=3266;y++)for(int x=3212;x<=3230;x++){
            boolean ok=true;
            for(int dx=0;dx>=-5&&ok;dx--)ok=World.canMoveNPC(0,x+dx,y,1)&&World.getObjectWithSlot(new WorldTile(x+dx,y,0),Region.OBJECT_SLOT_FLOOR)==null;
            if(ok)return new WorldTile(x,y,0);
        }
        throw new AssertionError("No open row for a line of fires near the fixture");
    }
    private static void clearFloorFires(Fixture f) {
        for(int dx=-6;dx<=6;dx++)for(int dy=-6;dy<=6;dy++){
            WorldObject o=World.getObjectWithSlot(new WorldTile(3217+dx,3258+dy,0),Region.OBJECT_SLOT_FLOOR);
            if(o!=null&&Native950Firemaking.isFireObject(o))World.removeObject(o);
        }
        f.tick();
    }

    // ---------------------------------------------------------------- helpers

    private static Native950SkillProgress decode(Native950SkillProgress progress) {
        try {
            return Native950SkillProgress.decode(new java.io.DataInputStream(
                    new java.io.ByteArrayInputStream(progress.encode())));
        } catch(java.io.IOException error) { throw new AssertionError("Skill progress did not decode: "+error); }
    }
    private static void level(Fixture f,int level) {
        f.player.getSkills().setXpWithoutRefresh(Skills.FIREMAKING,Skills.getXPForLevel(Skills.FIREMAKING,level));
        f.player.getSkills().setLevelWithoutRefresh(Skills.FIREMAKING,level);
    }
    /** Base XP reaches addXp; the account rate lives inside Skills and is not this skill's to change. */
    private static double rate(Player player) { return rate(player,Skills.FIREMAKING); }
    private static double rate(Player player,int skill) {
        double before=player.getSkills().getXp(skill);
        player.getSkills().addXp(skill,100);
        double gained=player.getSkills().getXp(skill)-before;
        player.getSkills().setXpWithoutRefresh(skill,before);
        return gained/100.0;
    }
    private static boolean near(double actual,double expected) { return Math.abs(actual-expected)<0.05; }
    /** Two snapshots taken a few milliseconds apart carry the same boost but not the same expiry to the millisecond. */
    private static boolean sameBoost(long[] first,long[] second) {
        return first.length==3&&second.length==3&&first[1]==second[1]&&first[2]==second[2]&&Math.abs(first[0]-second[0])<5000;
    }
    private static void require(boolean value,String message) { if(!value)throw new AssertionError(message); }

    private static final class Fixture implements AutoCloseable {
        final int[] incoming={9,5,0,2},outgoing={59,55,50,52};
        final Native950Isaac clientCipher=new Native950Isaac(incoming),cipher=new Native950Isaac(outgoing);
        final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(incoming),new Native950Isaac(outgoing),Thread.currentThread());
        final EmbeddedChannel channel=new EmbeddedChannel(transport);
        final Native950GroundItemsView view=new Native950GroundItemsView(Thread.currentThread(),packet -> channel.write(packet));
        final Native950ObjectsView objects=new Native950ObjectsView(Thread.currentThread(),packet -> channel.write(packet));
        final Native950EntityFrames entities=new Native950EntityFrames();
        final List<Frame> output=new ArrayList<Frame>();final List<FloorItem> created=new ArrayList<FloorItem>();
        final List<WorldObject> fires=new ArrayList<WorldObject>();
        final Player player;final Native950Interactions input;
        Fixture(String name,int index) {
            player=Player.createNative950(name,new WorldTile(3217,3258,0),channel);
            player.setActive(true);player.setRunning(true);Native950World.installVarpSink(player);
            World.addNative950Player(player,index);World.updateEntityRegion(player);player.loadMapRegions();player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog=new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
            input=new Native950Interactions(player,channel,new Native950Content(catalog,bank),null,null);
            input.attachGroundItems(view);
            for(int slot=0;slot<28;slot++)player.getInventory().items.set(slot,null);
            input.bootstrap();
            player.getAppearence().generateAppearenceData();
            Native950World.SceneConfig scene=new Native950World.SceneConfig(player.getX(),player.getY(),0,1,7,0,0,0);
            for(Native950Packets.Packet packet:entities.admit(player,scene,Collections.singletonList(player)))channel.write(packet);
            drain();output.clear();
        }
        void tick() {
            ticks++;
            int x=player.getX(),y=player.getY(),plane=player.getPlane();
            WorldTasksManager.processTasks();input.beginTick();
            player.processEntity();player.processEntityUpdate();input.afterMovement();
            view.refresh(player);objects.refresh(player);
            entities.beginFrames(Collections.singletonList(player));
            entities.encode(new Native950Frames.Frame(player,channel,Collections.singletonList(player),Collections.emptyList(),null,false,7,x,y,plane));
            channel.write(Native950Packets.tickEnd());drain();player.resetMasks();
        }
        /** Lighting steps the player aside, so wait for the walk before choosing the next tile. */
        void settle() { for(int i=0;i<20&&player.hasWalkSteps();i++)tick(); tick(); }
        /** Every scenario starts on the one tile the fixture proved is free of scenery and floor objects. */
        void home() {
            player.resetWalkSteps();
            if(player.getX()!=3217||player.getY()!=3258||player.getPlane()!=0)player.setNextWorldTile(new WorldTile(3217,3258,0));
            tick();tick();
        }
        void clearBackpack() {
            player.getActionManager().forceStop();
            Native950Firemaking.cancelPending(player);
            home();
            for(int slot=0;slot<28;slot++)player.getInventory().items.set(slot,null);
            player.getInventory().refresh();
            tick();
        }
        /** The cache "Light" backpack option, through the encrypted transport and the real router. */
        void lightOption(int id) {
            tick();tick(); // One tick publishes the grant, the next leaves no slot marked as changed.
            lightOptionNow(id);
        }
        /** The same click without the two settling ticks, for cadence measurements. */
        void lightOptionNow(int id) {
            Native950FiremakingCatalog.Row row=Native950FiremakingCatalog.row(id);
            itemOptionNow(id,row==null?2:row.lightOption);
        }
        /** Any cached backpack option (1..5) through the encrypted transport and the real router. */
        void itemOption(int id,int option) { tick();tick();itemOptionNow(id,option); }
        void itemOptionNow(int id,int option) {
            int slot=-1;
            for(int i=0;i<28;i++)if(player.getInventory().items.get(i)!=null&&player.getInventory().items.get(i).getId()==id){slot=i;break;}
            require(slot>=0,"Missing backpack item: "+id);
            // IF_BUTTON opcodes for UI operations 1,2,3,7,8, which map to cache options 1..5.
            int[] opcodes={18,122,89,49,66};
            int hash=(1473<<16)|5;
            ByteBuf b=Unpooled.buffer(10);b.writeByte((opcodes[option-1]+clientCipher.getAsInt())&255);b.writeMedium(id);
            b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);send(b);
        }
        void useItems(int source,int target) {
            tick();tick();
            int src=-1,dst=-1,hash=(1473<<16)|5;
            for(int i=0;i<28;i++)if(player.getInventory().items.get(i)!=null) {
                if(player.getInventory().items.get(i).getId()==source&&src<0)src=i;
                else if(player.getInventory().items.get(i).getId()==target&&dst<0)dst=i;
            }
            require(src>=0&&dst>=0,"Missing item-use endpoint "+source+"/"+target);
            ByteBuf b=Unpooled.buffer(19);b.writeByte((69+clientCipher.getAsInt())&255);
            b.writeByte(src>>>8);b.writeByte(src+128);b.writeByte(source>>>16);b.writeByte(source);b.writeByte(source>>>8);
            b.writeByte(hash>>>8);b.writeByte(hash);b.writeByte(hash>>>24);b.writeByte(hash>>>16);b.writeShort(dst);
            b.writeByte(hash>>>8);b.writeByte(hash);b.writeByte(hash>>>24);b.writeByte(hash>>>16);b.writeMediumLE(target);send(b);
        }
        WorldObject spawnFire(int id) {
            WorldTile tile=new WorldTile(player.getX()+1,player.getY(),player.getPlane());
            WorldObject fire=new WorldObject(id,10,0,tile.getX(),tile.getY(),tile.getPlane());
            World.spawnObject(fire,true);
            fires.add(fire);
            tick();
            WorldObject placed=World.getObjectWithSlot(tile,Region.OBJECT_SLOT_FLOOR);
            require(placed!=null&&placed.getId()==id&&Native950Firemaking.isFireObject(placed),"Fire "+id+" was not spawned");
            return placed;
        }
        FloorItem drop(int id,int amount,WorldTile tile) {
            FloorItem item=World.addGroundItem(new Item(id,amount),tile,player,true,60,0,false);
            require(item!=null&&item.isNative950(),"Native FloorItem lifecycle marker missing");created.add(item);return item;
        }
        void send(ByteBuf bytes) {
            channel.writeInbound(bytes);channel.runPendingTasks();
            require(transport.drainActions(input::handle)==1,"Encrypted 950 click failed to reach the router");
        }
        int inventoryAmount(int id){int amount=0;for(Item item:player.getInventory().items.getItems())if(item!=null&&item.getId()==id)amount+=item.getAmount();return amount;}
        void drain(){
            channel.flush();channel.runPendingTasks();Object message;
            while((message=channel.readOutbound())!=null)try{
                require(message instanceof ByteBuf,"950 transport did not produce bytes");ByteBuf bytes=(ByteBuf)message;
                while(bytes.isReadable()) {
                    int opcode=(bytes.readUnsignedByte()-cipher.getAsInt())&255;
                    if(opcode>=128)opcode=((opcode-128)<<8)|((bytes.readUnsignedByte()-cipher.getAsInt())&255);
                    ServerPacket kind=null;for(ServerPacket row:ServerPacket.values())if(row.opcode()==opcode){kind=row;break;}
                    require(kind!=null,"Unknown 950 reward opcode/cipher mismatch "+opcode);
                    int length=kind.size();if(length==-1)length=bytes.readUnsignedByte();else if(length==-2)length=bytes.readUnsignedShort();
                    require(length>=0&&length<=bytes.readableBytes(),"Invalid 950 frame length for "+kind);
                    byte[] body=new byte[length];bytes.readBytes(body);output.add(new Frame(kind,body));frames++;
                }
            }finally{ReferenceCountUtil.release(message);}
            channel.checkException();require(channel.isActive()&&transport.terminalFailure()==null,"950 reward transport disconnected");
        }
        public void close(){
            for(WorldObject fire:fires)if(World.getObjectWithType(fire,fire.getType())!=null)World.removeObject(fire);
            for(FloorItem item:created)World.getRegion(item.getTile().getRegionId()).getGroundItemsSafe().removeIf(value -> value==item);
            input.close();entities.release(player);World.removeNative950Player(player);channel.finishAndReleaseAll();
        }
    }
    private static final class Frame { final ServerPacket kind;final byte[] body;Frame(ServerPacket kind,byte[] body){this.kind=kind;this.body=body;} }
}
