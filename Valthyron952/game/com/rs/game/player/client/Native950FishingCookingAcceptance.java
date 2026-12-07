package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Fishing;
import com.rs.game.player.actions.Cooking;
import com.rs.game.player.actions.Cooking.Cookables;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.concurrent.TimeUnit;
/** Actual-cache/action/atomic-inventory probe in a fresh JVM with no save or listening socket. */
public final class Native950FishingCookingAcceptance {
    public static void main(String[] args)throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("Usage: Native950FishingCookingAcceptance <cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950World owner=Native950World.getInstance();
        owner.execute(()->{try(Fixture f=new Fixture()){f.check();}return null;}).get(240,TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failed");
        System.out.println("PASS: paired950 Fishing/Cooking assets, originalActionManager catches/consumption/XP, no-tool/bait/level/full-bag checks, cooking full-bag exchange and scene cancellation");
    }
    private static final class Fixture implements AutoCloseable {
        final EmbeddedChannel channel=new EmbeddedChannel();
        final Player player=Player.createNative950("fishcook",new WorldTile(3217,3258,0),channel);
        final Native950Containers items;
        final NPC npc;
        NPC extra;
        WorldObject fire;
        Fixture(){
            player.setActive(true);player.setRunning(true);Native950World.installVarpSink(player);
            World.addNative950Player(player,1);World.updateEntityRegion(player);player.loadMapRegions();player.setClientHasLoadedMapRegion();
            items=new Native950Containers(player,new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops());
            Native950Skilling.attach(player,items);
            npc=NPC.createNative950(327,player.transform(1,0,0),1);World.addNative950Npc(npc);World.updateEntityRegion(npc);
        }
        void check()throws Exception{
            checkTables();
            checkBoosts();
            checkLifecycle();
            int fishing=Native950Fishing.admitted(),cooking=0;
            for(Cookables c:Cookables.values())if(Native950Cooking.supports(c))cooking++;
            require(fishing==Native950FishingTables.rows().size(),"Some fourth-pass Fishing rows are refused by the actual950 cache: "+fishing);
            require(cooking>=40,"Too few ordinaryCooking recipes: "+cooking);
            System.out.println("PASS: "+fishing+" fishing methods, "+cooking+" cooking recipes admitted by actual950 assets ("+Native950FishingTables.summary()+")");
            require(Native950Fishing.definition(npc,1)==Native950FishingTables.row(327,1),"Net slot mismatch");
            require(Native950Fishing.definition(npc,3)==Native950FishingTables.row(327,3)&&Native950Fishing.definition(npc,2)==null,"NativeBait slot must be3");
            // The tool belt seeds a small net for every native character, so a tool-less scenario must empty it too.
            clear();emptyBelt();
            require(!Native950Fishing.start(player,npc,1),"Fishing started without any net in the backpack or on the belt");
            restoreBelt();give(303,1);
            player.getSkills().setLevelWithoutRefresh(Skills.FISHING,99);player.getSkills().setXpWithoutRefresh(Skills.FISHING,13034431);
            require(Native950Fishing.start(player,npc,1),"Net refused");require(player.getActionManager().getAction() instanceof Fishing,"OriginalFishing action not reused");
            double fishingXp=player.getSkills().getXp(Skills.FISHING);
            for(int i=0;i<250&&player.getSkills().getXp(Skills.FISHING)==fishingXp;i++)tick();
            require(player.getSkills().getXp(Skills.FISHING)>fishingXp,"No Fishing XP/catch");
            require(player.getInventory().containsItem(317,1)||player.getInventory().containsItem(321,1),"No fish in authoritative backpack");
            player.getActionManager().forceStop();clear();give(307,1);
            player.getSkills().setLevelWithoutRefresh(Skills.FISHING,1);require(!Native950Fishing.start(player,npc,3),"Bait level gate missing");
            player.getSkills().setLevelWithoutRefresh(Skills.FISHING,99);require(!Native950Fishing.start(player,npc,3),"Missing bait accepted");give(313,1);
            require(Native950Fishing.start(player,npc,3),"Bait refused");
            for(int i=0;i<250&&player.getInventory().containsItem(313,1);i++)tick();
            require(!player.getInventory().containsItem(313,1),"Successful catch did not consume bait");tick();
            require(!player.getActionManager().hasSkillWorking(),"Missing bait did not retire action");
            clear();give(303,1);for(int i=1;i<28;i++)player.getInventory().items.set(i,new Item(1511,1));
            require(!Native950Fishing.start(player,npc,1),"Full backpack accepted Fishing");clear();give(303,1);
            require(Native950Fishing.start(player,npc,1),"Net restart refused");fishingXp=player.getSkills().getXp(Skills.FISHING);
            player.setNextWorldTile(player.transform(2,0,0));tick();
            require(!player.getActionManager().hasSkillWorking()&&player.getSkills().getXp(Skills.FISHING)==fishingXp,"Movement did not cancel catch before reward");
            checkFourthPassMethods();
            fire=new WorldObject(70755,10,0,npc.getX(),npc.getY(),npc.getPlane());World.spawnObject(fire);
            require(Native950Cooking.isCookingObject(fire),"Actual950 ordinary fire has no admitted Cook menu");
            clear();for(int i=0;i<28;i++)player.getInventory().items.set(i,new Item(317,1));
            player.getSkills().setLevelWithoutRefresh(Skills.COOKING,99);player.getSkills().setXpWithoutRefresh(Skills.COOKING,13034431);
            double xp=player.getSkills().getXp(Skills.COOKING);
            require(Native950Cooking.start(player,fire,317,1),"Full-bag1-for1 Cooking incorrectly refused");
            require(player.getActionManager().getAction() instanceof Cooking,"OriginalCooking action not reused");
            player.getActionManager().setActionDelay(0);for(int i=0;i<5&&player.getActionManager().hasSkillWorking();i++)tick();
            require(player.getInventory().getAmountOf(317)==27&&player.getInventory().getAmountOf(315)==1,"Cooking exchange/quantity wrong");
            require(player.getSkills().getXp(Skills.COOKING)>xp,"Cooking XP missing");
            require(Native950Cooking.start(player,fire,317,5),"Cooking restart refused");xp=player.getSkills().getXp(Skills.COOKING);
            World.removeObject(fire);fire=null;tick();require(!player.getActionManager().hasSkillWorking()&&player.getSkills().getXp(Skills.COOKING)==xp,"Removed fire continued cooking");
            checkSave();
        }

        /** The tables themselves: wiki values, attempt order, identity and the extra spawn rows. */
        void checkTables(){
            Native950FishingTables.verifyCacheBindings();
            expect("CRAYFISH",13435,1,10,200,256);expect("SHRIMPS",317,1,10,48,256);expect("ANCHOVIES",321,15,40,24,128);
            expect("SARDINE",327,5,20,32,192);expect("HERRING",345,10,30,24,128);expect("TROUT",335,20,50,32,192);
            expect("SALMON",331,30,70,16,96);expect("PIKE",349,25,60,16,96);expect("RAINBOW_FISH",10138,38,80,8,64);
            expect("LOBSTER",377,40,90,6,95);expect("TUNA",359,35,80,8,64);expect("SWORDFISH",371,50,100,4,48);
            expect("SHARK",383,76,110,3,40);expect("GREAT_WHITE_SHARK",34727,80,130,3,40);expect("MONKFISH",7944,62,120,48,90);
            expect("KARAMBWAN",3142,65,105,100,250);expect("KARAMBWANJI",3150,5,5,100,250);expect("CAVEFISH",15264,85,300,1,36);
            expect("ROCKTAIL",15270,90,380,1,32);expect("DESERT_SOLE",40287,52,60,28,170);expect("CATFISH",40289,60,85,18,80);
            expect("BELTFISH",40291,72,92,7,62);expect("LAVA_EEL",2148,53,60,16,96);expect("MINNOW",30076,1,12,200,256);
            expect("SMALL_URCHIN",35721,93,310,10,55);expect("LARGE_URCHIN",35723,97,350,10,55);
            expect("LEAPING_TROUT",11328,48,50,32,192);expect("LEAPING_STURGEON",11332,70,80,8,64);
            expect("TUNA_BAREHAND",359,55,80,8,64);expect("SHARK_BAREHAND",383,96,110,3,40);
            // A1: 6267 is the crayfish spot on every wiki spot page, not a lobster spot.
            Native950FishingTables.Spot crayfish=Native950FishingTables.row(6267,1);
            require(crayfish!=null&&crayfish.tool==13431&&crayfish.modes.length==1&&crayfish.modes[0].bait==0
                    &&crayfish.modes[0].fish.length==1&&crayfish.modes[0].fish[0].itemId==13435,"6267 Cage must be the crayfish method");
            // A2: the Lure/Bait "Bait" option catches pike only.
            Native950FishingTables.Spot pike=Native950FishingTables.row(329,3);
            require(pike!=null&&pike.modes.length==1&&pike.modes[0].fish.length==1&&pike.modes[0].fish[0].itemId==349,"329 Bait must be pike only");
            // A3/A6: no spot yields sea turtle, manta ray or a bare great white shark row.
            for(Native950FishingTables.Spot spot:Native950FishingTables.rows())
                for(Native950FishingTables.Mode mode:spot.modes)
                    for(Native950FishingTables.Catch fish:mode.fish)
                        require(fish.itemId!=395&&fish.itemId!=389||spot.npcId==25216||spot.npcId==25217,"Trawler-only fish reachable at "+spot); // SKILLS15 fishing: the Deep Sea Fishing magical spots (Magical fishing spot) now exist
            // A4: the big net's full module contents and attempt order.
            Native950FishingTables.Spot bigNet=Native950FishingTables.row(313,1);
            int[] order={1061,401,1059,353,407,405,341,363};
            require(bigNet!=null&&bigNet.modes[0].fish.length==order.length,"Big net contents wrong");
            for(int i=0;i<order.length;i++)require(bigNet.modes[0].fish[i].itemId==order[i],"Big net attempt order wrong at "+i);
            // A5: shark then the toggled great white at a Net/Harpoon Harpoon option.
            Native950FishingTables.Spot harpoon=Native950FishingTables.row(313,3);
            require(harpoon!=null&&harpoon.delay==5&&harpoon.modes[0].fish[0].itemId==383
                    &&harpoon.modes[0].fish[1].itemId==34727&&harpoon.modes[0].fish[1].greatWhiteToggle,"313 Harpoon order/toggle wrong");
            require(harpoon.barehand.length==1&&harpoon.barehand[0].level==96,"313 Harpoon barehanded row wrong");
            // Bait priority: stripy feathers before ordinary feathers at a Lure option.
            Native950FishingTables.Spot lure=Native950FishingTables.row(328,1);
            require(lure!=null&&lure.modes.length==2&&lure.modes[0].bait==10087&&lure.modes[1].bait==314,"Lure bait priority wrong");
            require(lure.modes[0].fish[0].itemId==10138&&lure.modes[1].fish[0].itemId==331,"Lure fish per bait wrong");
            // Barbarian Fishing bait priority: bait, feathers, offcuts, caviar, roe.
            Native950FishingTables.Spot otto=Native950FishingTables.row(2722,1);
            int[] baits={313,314,11334,11326,11324};
            require(otto!=null&&otto.modes.length==baits.length,"Otto bait priority length wrong");
            for(int i=0;i<baits.length;i++)require(otto.modes[i].bait==baits[i],"Otto bait priority wrong at "+i);
            require(otto.modes[0].fish[0].extraSkill.length==2,"Leaping fish must also train Strength and Agility");
            // Karambwan: the loaded vessel is the tool and a catch hands the empty vessel back.
            Native950FishingTables.Spot karambwan=Native950FishingTables.row(1176,1);
            require(karambwan!=null&&karambwan.tool==3159&&karambwan.modes[0].bait==3159&&karambwan.baitReturn==3157,"Karambwan vessel row wrong");
            // Identity overrides only ever apply to pinned, still-matching rows.
            for(int id:new int[]{1176,1177,1178,19298,21778,21779,21780})
                require(Native950FishingTables.pinnedSpot(id),"Wiki-attributed spot "+id+" must be admitted by pin plus menu text");
            for(int id:new int[]{6996,22344,1,327+1000000})
                require(!Native950FishingTables.pinnedSpot(id),"Non-table id "+id+" must never be admitted");
            require(Native950FishingTables.verifiedOtto(2725,com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(2725)),"Otto 2725 not verified");
            require(!Native950FishingTables.verifiedOtto(2724,com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(2724)),"A fishing spot must not pass the Otto gate");
            // Extra natural spawns: rows exist outside the Lumbridge scope and merge into the region list.
            int catherby=((2846>>6)<<8)+(3431>>6);
            require(!Native950FishingTables.spawnRows(catherby).isEmpty(),"No Catherby fishing spawn rows");
            require(Native950FishingTables.withFishingSpawns(catherby,
                    com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser.native947Spawns(catherby)).size()
                    >com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser.native947Spawns(catherby).size(),"Catherby spawn merge added nothing");
            for(Native950FishingTables.SpawnRow row:Native950FishingTables.spawnRows(catherby))
                require(row.npcId==2725||Native950SkillNpcPopulation.verified(row.npcId,
                        com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(row.npcId)),"Catherby spawn row "+row.npcId+" refused by the population gate");
            // The catch curve: the wiki's jagexInterpolation, unclamped level, chance clamped to 0..256.
            require(Native950Fishing.catchRoll(50,200,256)==228,"Crayfish at 50 must be 228");
            require(Native950Fishing.catchRoll(50,24,128)==76,"Anchovies at 50 must be 76");
            require(Native950Fishing.catchRoll(50,48,256)==152,"Shrimps at 50 must be 152");
            require(Native950Fishing.catchRoll(1,-11,59)==0,"A negative lowchance must clamp to an impossible catch");
            require(Native950Fishing.catchRoll(99,-11,59)==59,"A negative lowchance fish still reaches its highchance at 99");
            require(Native950Fishing.catchRoll(99,48,256)==256,"A 256 interpolation is a certainty");
            System.out.println("PASS: fourth-pass Fishing tables match the wiki catch table, attempt order, bait priority and spot identity");
        }
        void expect(String key,int item,int level,double xp,int low,int high){
            Native950FishingTables.Catch fish=Native950FishingTables.fish(key);
            require(fish!=null&&fish.itemId==item&&fish.level==level&&fish.xp==xp&&fish.low==low&&fish.high==high,
                    "Wiki catch row mismatch for "+key);
        }

        /** Every fourth-pass method that the Draynor fixture cannot exercise, driven on its own spot NPC. */
        void checkFourthPassMethods()throws Exception{
            player.getActionManager().forceStop();
            // The movement-cancel case above teleported the character; settle it back beside the fixture spot.
            player.setNextWorldTile(new WorldTile(3217,3258,0));tick();tick();
            level(Skills.FISHING,99);level(Skills.STRENGTH,99);level(Skills.AGILITY,99);
            // Crayfish at the Lumbridge cage spot: level 1, no bait, raw crayfish out.
            clear();emptyBelt();give(13431,1);
            catches(6267,1,13435,"crayfish cage");
            level(Skills.FISHING,1);clear();give(13431,1);catches(6267,1,13435,"crayfish at level 1");
            level(Skills.FISHING,99);
            // Big net: the module's incidental items are reachable, including the casket.
            clear();give(305,1);catches(313,1,-1,"big net");
            // Great white shark only while the toggle is on.
            Native950FishingTables.restoreFlags(player,0);
            clear();give(311,1);
            require(!Native950FishingTables.has(player,Native950FishingTables.FLAG_GWS),"GWS toggle should start off");
            Native950FishingTables.setFlag(player,Native950FishingTables.FLAG_GWS,true);
            require(Native950FishingTables.has(player,Native950FishingTables.FLAG_GWS),"GWS toggle did not set");
            catches(313,3,-1,"harpoon with the great white toggle on");
            // Bare-handed: no harpoon anywhere, Otto taught it, tuna at a Cage/Harpoon spot.
            Native950FishingTables.restoreFlags(player,0);clear();emptyBelt();
            require(!started(312,3),"Harpoon option accepted with no harpoon and no bare-handed unlock");
            Native950FishingTables.setFlag(player,Native950FishingTables.FLAG_BAREHAND_LEARNED,true);
            Native950FishingTables.setFlag(player,Native950FishingTables.FLAG_BAREHAND_ACTIVE,true);
            level(Skills.STRENGTH,99);
            double strength=player.getSkills().getXp(Skills.STRENGTH);
            catches(312,3,-1,"bare-handed harpoon spot");
            require(player.getSkills().getXp(Skills.STRENGTH)>strength,"Bare-handed catch gave no Strength XP");
            level(Skills.STRENGTH,1);
            require(!started(312,3),"Bare-handed accepted below the Strength requirement");
            level(Skills.STRENGTH,99);
            // Barbarian rod at Otto's Grotto: bait priority and Strength/Agility XP.
            Native950FishingTables.restoreFlags(player,0);clear();give(11323,1);
            require(!started(2722,1),"Barbarian rod accepted with no bait at all");
            give(11334,5);
            strength=player.getSkills().getXp(Skills.STRENGTH);double agility=player.getSkills().getXp(Skills.AGILITY);
            catches(2722,1,-1,"barbarian rod on fish offcuts");
            require(player.getSkills().getXp(Skills.STRENGTH)>strength&&player.getSkills().getXp(Skills.AGILITY)>agility,
                    "Leaping fish gave no Strength/Agility XP");
            level(Skills.AGILITY,1);level(Skills.STRENGTH,1);
            require(!started(2722,1),"Barbarian rod accepted below the Strength/Agility requirement");
            level(Skills.AGILITY,99);level(Skills.STRENGTH,99);
            // Karambwan: load the vessel, fish with it, and get the empty vessel back with the fish.
            clear();give(3157,1);give(3150,5);
            require(Native950Fishing.loadVessel(player),"Karambwan vessel refused to load");
            require(player.getInventory().containsItem(3159,1)&&player.getInventory().getAmountOf(3150)==4,"Vessel load exchange wrong");
            catches(1176,1,3142,"karambwan vessel");
            require(player.getInventory().containsItem(3157,1),"A karambwan catch must hand the empty vessel back");
            level(Skills.FISHING,64);clear();give(3157,1);give(3150,1);
            require(!Native950Fishing.loadVessel(player),"Vessel loaded below Fishing 65");
            level(Skills.FISHING,99);
            // Menaphos, Piscatoris, Prifddinas and the Ashdale minnow spot.
            clear();give(307,1);give(313,20);catches(24571,1,-1,"Menaphos bait");
            clear();give(303,1);catches(3848,1,7944,"Piscatoris monkfish");
            clear();give(307,1);catches(21778,1,35721,"Prifddinas small urchin (no bait)");
            clear();give(307,1);catches(19298,1,30076,"Ashdale minnow");
            // Cavefish and rocktail keep working, with their 5-tick cadence.
            clear();give(307,1);give(313,20);catches(8841,1,15264,"cavefish shoal");
            require(Native950FishingTables.row(8841,1).delay==5&&Native950FishingTables.row(8842,1).delay==5,"Shoal cadence must be 5 ticks");
            // A wielded crystal fishing rod substitutes for the fly rod and the rod-o-matic does not work on eels.
            // The belt seeds every basic fishing tool, so it has to be empty for a substitute test to mean anything.
            clear();emptyBelt();give(35719,1);give(314,20);
            require(Native950Fishing.start(player,spotNpc(328,1),1),"Crystal fishing rod refused at a Lure spot");
            player.getActionManager().forceStop();
            clear();give(36953,1);give(313,20);
            require(!started(1236,1),"The fishing rod-o-matic must not work at a slimy eel spot");
            clear();give(307,1);give(313,20);
            require(started(1236,1),"Ordinary rod refused at a slimy eel spot");
            player.getActionManager().forceStop();clear();restoreBelt();
            Native950FishingTables.restoreFlags(player,0);
            System.out.println("PASS: crayfish, big net, great white toggle, bare-handed, barbarian rod, karambwan vessel, Menaphos, Piscatoris, Prifddinas, minnow, shoals and wielded tool substitutes");
        }

        /** Drives one method to a real catch and asserts the reward, the XP and the atomic exchange. */
        void catches(int npcId,int slot,int expectedItem,String what)throws Exception{
            NPC spot=spotNpc(npcId,slot);
            double before=player.getSkills().getXp(Skills.FISHING);
            require(Native950Fishing.start(player,spot,slot),"Start refused: "+what);
            for(int i=0;i<400&&player.getSkills().getXp(Skills.FISHING)==before;i++)tick();
            require(player.getSkills().getXp(Skills.FISHING)>before,"No catch or XP: "+what);
            if(expectedItem>0)require(player.getInventory().containsItem(expectedItem,1),"Expected item "+expectedItem+" from "+what);
            player.getActionManager().forceStop();
        }
        boolean started(int npcId,int slot){
            player.getActionManager().forceStop();
            boolean ok=Native950Fishing.start(player,spotNpc(npcId,slot),slot);
            if(ok)player.getActionManager().forceStop();
            return ok;
        }
        /** A throwaway spot NPC beside the player; the previous one is always removed first. */
        NPC spotNpc(int npcId,int slot){
            if(extra!=null){World.removeNative950Npc(extra);extra=null;}
            extra=NPC.createNative950(npcId,player.transform(1,0,0),1);
            World.addNative950Npc(extra);World.updateEntityRegion(extra);
            require(Native950Fishing.definition(extra,slot)==Native950FishingTables.row(npcId,slot),
                    "Spot "+npcId+"/"+slot+" is not admitted by the actual950 cache");
            return extra;
        }
        /** 26 Sep 2026 wiki pass: outfits, familiars' and the ring's invisible levels, outfit experience. */
        void checkBoosts(){
            require(Native950FishingBoosts.drifted().isEmpty(),"Fishing boost items renamed in the 950 cache: "+Native950FishingBoosts.drifted());
            wear();
            require(Native950FishingBoosts.sharkSet(player)==0&&Native950FishingBoosts.experiencePercent(player)==0
                    &&java.util.Arrays.equals(Native950FishingBoosts.chances(player,48,256,1.0),new int[]{48,256}),"Bare player has a Fishing boost");
            wear(34215,34216,34217,34218,34219);
            require(Native950FishingBoosts.experiencePercent(player)==0,"Unowned fishing outfit granted inherited XP");
            wear(24423,24424,24425,24426);
            require(Native950FishingBoosts.experiencePercent(player)==5,"Full fishing outfit is not 5%");
            wear(34200,34206,34212,34218,34204);
            require(Native950FishingBoosts.sharkSet(player)==0,"Different base shark colours incorrectly combine");
            wear(34200,34201,34217,34218,34204);
            require(Native950FishingBoosts.sharkSet(player)==1&&Native950FishingBoosts.experiencePercent(player)==5
                    &&java.util.Arrays.equals(Native950FishingBoosts.chances(player,48,256,1.0),new int[]{48,268}),"Fury pieces must substitute into a matching base shark set: set="+Native950FishingBoosts.sharkSet(player)+", XP="+Native950FishingBoosts.experiencePercent(player)+", chance="+java.util.Arrays.toString(Native950FishingBoosts.chances(player,48,256,1.0)) + ", saved=" + java.util.Arrays.toString(Native950FeatureState.stored(player).get(Native950SkillingOutfitHistory.TAG)));
            wear(34215,34216,34217,34218,34219,39431);
            require(Native950FishingBoosts.sharkSet(player)==2&&java.util.Arrays.equals(Native950FishingBoosts.chances(player,48,256,1.0),new int[]{54,279}),
                    "Fury shark x1.07 (256->273) and Ring of Whispers +3 invisible levels (+6 to both) should give 54/279");
            require(Native950FishingBoosts.furyExtraFish(player,0.09)&&!Native950FishingBoosts.furyExtraFish(player,0.11)
                    &&Native950FishingBoosts.furySavesBait(player,0.0,0.49)&&!Native950FishingBoosts.furySavesBait(player,1.0,0.61),"Fury extra fish 10%, bait save 50-60%");
            clear();
            level(Skills.FISHING,99);
            Native950FishingTables.Catch fish=Native950FishingTables.row(327,1).modes[0].fish[0];
            double before=player.getSkills().getXp(Skills.FISHING);
            int caught=player.getFishCaught();
            require(Native950Fishing.awardFuryCatch(player,fish,0.0),"Guaranteed fury extra catch refused");
            double gained=player.getSkills().getXp(Skills.FISHING)-before;
            require(player.getInventory().containsItem(fish.itemId,1)&&player.getFishCaught()==caught+1,"Extra fury fish missing");
            level(Skills.FISHING,99); before=player.getSkills().getXp(Skills.FISHING);
            player.getSkills().addXp(Skills.FISHING,fish.xp*1.05);
            require(Math.abs(gained-(player.getSkills().getXp(Skills.FISHING)-before))<0.01,"Fury extra fish did not award full Fishing XP");
            clear(); for(int i=0;i<28;i++)player.getInventory().items.set(i,new Item(1511,1));
            before=player.getSkills().getXp(Skills.FISHING); caught=player.getFishCaught();
            require(!Native950Fishing.awardFuryCatch(player,fish,0.0)&&player.getSkills().getXp(Skills.FISHING)==before
                    &&player.getFishCaught()==caught,"Full bag awarded an unreceived fury fish");
            clear();
            wear();
            System.out.println("PASS: Fishing boosts - fishing outfit 5%, shark x1.05 / fury x1.07 with extra fish and bait saving, Ring of Whispers invisible levels");
        }
        void wear(int... ids){
            for(int s=0;s<player.getEquipment().getItems().getSize();s++)player.getEquipment().getItems().set(s,null);
            for(int id:ids){int slot=com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).getEquipSlot();
                require(slot>=0&&player.getEquipment().getItems().get(slot)==null,"No free wear slot for "+id);
                player.getEquipment().getItems().set(slot,new Item(id,1));}
        }
        void checkSave()throws Exception{
            Native950FishingTables.restoreFlags(player,Native950FishingTables.FLAG_ROD_LEARNED
                    |Native950FishingTables.FLAG_BAREHAND_LEARNED|Native950FishingTables.FLAG_GWS);
            Native950Save save=Native950PlayerBinder.capture(player,items.saveSnapshot("fishcook",player.getX(),player.getY(),player.getPlane()),System.currentTimeMillis());
            require(save.skills().xp(Skills.FISHING)==player.getSkills().getXp(Skills.FISHING)&&save.skills().xp(Skills.COOKING)==player.getSkills().getXp(Skills.COOKING),"Skill save capture mismatch");
            Native950SkillProgress progress=Native950SkillProgress.capture(player);
            require(progress.fishingFlags==(Native950FishingTables.FLAG_ROD_LEARNED
                    |Native950FishingTables.FLAG_BAREHAND_LEARNED|Native950FishingTables.FLAG_GWS),"Fishing flags not captured");
            byte[] encoded=progress.encode();
            Native950SkillProgress decoded=Native950SkillProgress.decode(
                    new java.io.DataInputStream(new java.io.ByteArrayInputStream(encoded)));
            require(decoded.fishingFlags==progress.fishingFlags,"Fishing flags did not survive the save round trip");
            require(java.util.Arrays.equals(encoded,decoded.encode()),"Version-5 skill progress round trip changed bytes");
            Native950FishingTables.restoreFlags(player,0);
            decoded.restore(player);
            require(Native950FishingTables.flags(player)==progress.fishingFlags,"Restoring the save did not put the Fishing flags back");
            boolean refused=false;
            try{Native950FishingTables.validateFlags(16);}catch(IllegalArgumentException bounded){refused=true;}
            require(refused,"Out-of-range Fishing flags must be refused");
            Native950FishingTables.restoreFlags(player,0);
            System.out.println("PASS: version-5 Fishing flag byte captures, encodes, decodes, restores and stays bounded");
        }
        void checkLifecycle()throws Exception{
            clear();give(303,1);player.resetMasks();player.getSkills().setLevelWithoutRefresh(Skills.FISHING,99);
            Native950FishingTables.Spot net=Native950FishingTables.row(327,1);
            Native950Fishing.Journey cancelled=new Native950Fishing.Journey(net,npc);require(cancelled.start(player),"Fishing cancellation setup");cancelled.stop(player);double xp=player.getSkills().getXp(Skills.FISHING);
            require(cancelled.catchFish(player)==-1&&player.getSkills().getXp(Skills.FISHING)==xp,"Stopped fishing journey awarded");
            Native950Fishing.Journey changed=new Native950Fishing.Journey(net,npc);require(changed.start(player),"Fishing controller setup");
            java.lang.reflect.Field field=com.rs.game.player.ControlerManager.class.getDeclaredField("controler");field.setAccessible(true);field.set(player.getControlerManager(),new com.rs.game.player.controllers.Controller(){public void start(){}});
            require(changed.catchFish(player)==-1&&player.getSkills().getXp(Skills.FISHING)==xp,"Changed controller continued fishing");changed.stop(player);field.set(player.getControlerManager(),null);
            Native950Fishing.Journey attacked=new Native950Fishing.Journey(net,npc);require(attacked.start(player),"Fishing combat setup");player.setAttackedBy(npc);player.setAttackedByDelay(com.rs.utils.Utils.currentTimeMillis()+10000);
            require(attacked.catchFish(player)==-1&&player.getSkills().getXp(Skills.FISHING)==xp,"Combat continued fishing");attacked.stop(player);player.setAttackedBy(null);player.setAttackedByDelay(0);clear();player.resetMasks();
            System.out.println("PASS:stopped fishing callback, controller change and combat cannot grant catches or XP");
        }
        void level(int skill,int level){player.getSkills().setLevelWithoutRefresh(skill,level);player.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,level));}
        void emptyBelt(){Native950Toolbelt.state(player).clear();}
        void restoreBelt(){Native950Toolbelt.restore(player,new int[0]);}
        void give(int id,int n){require(Native950Skilling.giveItem(player,id,n),"Cannot grant probe item "+id);}
        void clear(){player.getActionManager().forceStop();for(int i=0;i<28;i++)player.getInventory().items.set(i,null);}
        void tick(){player.processEntity();player.processEntityUpdate();player.resetMasks();channel.flush();channel.runPendingTasks();while(channel.readOutbound()!=null){}channel.checkException();}
        public void close(){player.getActionManager().forceStop();if(fire!=null)World.removeObject(fire);if(extra!=null)World.removeNative950Npc(extra);World.removeNative950Npc(npc);World.removeNative950Player(player);Native950Skilling.detach(player);channel.finishAndReleaseAll();}
    }
    private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}
