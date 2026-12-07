package com.rs.game.player.client;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Fishing;
import com.rs.game.player.actions.Fishing.Fish;
import com.rs.game.player.actions.Fishing.FishingSpots;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Native boundary around the Fishing action. The catch tables, spot roster and cadence come from
 * {@link Native950FishingTables} (this skill's wiki-sourced TSVs, pinned against the 950 cache); the original
 * {@code ActionManager} is still the only scheduler and {@code Native950Skilling} still owns every inventory move.
 */
public final class Native950Fishing {
    private Native950Fishing() { }

    public static boolean isFishingSpot(NPC npc,int option){return Native950DaemonheimResources.handlesFish(npc,option)||definition(npc,option)!=null||Native950FishingDeepSea.handlesSpot(npc,option);} // SKILLS15 fishing: + Deep Sea Fishing Fling / Throw bait / Scare away

    /**
     * The method this NPC's menu slot offers, or null. Three things must agree before a row is used: the table
     * has a row for (id, slot), the id's raw definition still hashes to its pin, and the live menu text in that
     * slot is still the row's option. Slot 2 is never a fishing option on any 950 spot definition.
     */
    public static Native950FishingTables.Spot definition(NPC npc,int option) {
        if(npc==null||option<1||option>5)return null;
        Native950FishingTables.Spot spot=Native950FishingTables.row(npc.getId(),option);
        if(spot==null||!supports(spot))return null;
        return spot.option.equalsIgnoreCase(npc.getNative950MenuOption(option))?spot:null;
    }

    public static boolean start(Player player,NPC npc,int option) {
        if(Native950DaemonheimResources.handlesFish(npc,option))return Native950DaemonheimResources.fish(player,npc,option);
        if(player!=null&&player.isNative950()&&Native950FishingDeepSea.handlesSpot(npc,option))return Native950FishingDeepSea.start(player,npc,option); // SKILLS15 fishing
        Native950FishingTables.Spot spot=definition(npc,option);
        return player!=null&&player.isNative950()&&spot!=null&&player.getActionManager().setAction(new Fishing(spot,npc));
    }

    /** Every id the row depends on is present, pinned and still means what the table says. */
    public static boolean supports(Native950FishingTables.Spot spot) {
        if(spot==null||!Native950FishingTables.pinnedSpot(spot.npcId)
                ||!Native950FishingTables.pinnedSequence(spot.animation)
                ||(spot.tool!=0&&!Native950FishingTables.pinnedItem(spot.tool))
                ||(spot.baitReturn!=0&&!Native950FishingTables.pinnedItem(spot.baitReturn)))return false;
        for(Native950FishingTables.Mode mode:spot.modes){
            if(mode.bait!=0&&!Native950FishingTables.pinnedItem(mode.bait))return false;
            for(Native950FishingTables.Catch fish:mode.fish)if(!Native950FishingTables.pinnedItem(fish.itemId))return false;
        }
        for(Native950FishingTables.Catch fish:spot.barehand)if(!Native950FishingTables.pinnedItem(fish.itemId))return false;
        return true;
    }

    /** How many table rows the selected cache actually admits; the acceptance program quotes it. */
    public static int admitted() {
        int count=0;for(Native950FishingTables.Spot spot:Native950FishingTables.rows())if(supports(spot))count++;return count;
    }

    /**
     * The wiki's catch roll: {@code floor(((99-level)*low + (level-1)*high)/98)}, rolled against 0..255
     * (Module:Fishing chance calculator {@code jagexInterpolation}). The boosted level is used unclamped, so a
     * boost above 99 keeps helping, and the result is clamped to 0..256 rather than 1..255: the module clamps the
     * resulting chance to {@code [0,1]}, so a fish whose interpolation reaches 256 is a certainty and one with a
     * negative lowchance can genuinely be impossible at low levels.
     */
    public static int catchRoll(int level,int low,int high) {
        int rolled=(int)Math.floor((((99-level)*(long)low)+((level-1)*(long)high))/98.0);
        return Math.max(0,Math.min(256,rolled));
    }
    static int catchRoll(int level,Native950FishingTables.Catch fish){return catchRoll(level,fish.low,fish.high);}

    /** Retained for the original 910 enum so the pre-existing unit test keeps measuring the same curve. */
    static int catchRoll(int level,Fish fish){return catchRoll(level,fish.getLowChance(),fish.getHighChance());}
    static int delay(FishingSpots spot) {
        switch(spot){case CAVEFISH_SHOAL:case ROCKTAIL_SHOAL:case NET2:case HARPOON:case HARPOON2:return 5;default:return 4;}
    }

    /**
     * Loading the karambwan vessel: raw karambwanji on an empty vessel, in either order (Karambwan vessel).
     * The loaded vessel is the tool the karambwan spots require; a catch empties it again.
     */
    public static boolean loadsVessel(int first,int second) {
        return (first==Native950FishingTables.KARAMBWANJI&&second==Native950FishingTables.VESSEL_EMPTY)
                ||(first==Native950FishingTables.VESSEL_EMPTY&&second==Native950FishingTables.KARAMBWANJI);
    }
    /** One atomic exchange through the usual container owner; nothing is consumed unless the swap succeeds. */
    public static boolean loadVessel(Player player) {
        if(player==null||!player.isNative950())return false;
        if(!Native950FishingTables.pinnedItem(Native950FishingTables.KARAMBWANJI)
                ||!Native950FishingTables.pinnedItem(Native950FishingTables.VESSEL_EMPTY)
                ||!Native950FishingTables.pinnedItem(Native950FishingTables.VESSEL_FULL)) {
            player.sendMessage("The karambwan vessel is not available in this cache.");return false;}
        if(player.getSkills().getLevel(Skills.FISHING)<65) {
            player.sendMessage("You need a Fishing level of 65 to use a karambwan vessel.");return false;}
        Item[] used={new Item(Native950FishingTables.KARAMBWANJI,1),new Item(Native950FishingTables.VESSEL_EMPTY,1)};
        if(!Native950Skilling.exchange(player,used,new Item[]{new Item(Native950FishingTables.VESSEL_FULL,1)})) {
            player.sendMessage("You need a karambwanji and an empty karambwan vessel.");return false;}
        player.sendMessage("You put the karambwanji into the vessel.");return true;
    }

    /** Otto Godblessed's conversation is the only non-spot NPC this skill handles. */
    public static boolean handlesOtto(NPC npc,int option) {
        if(npc==null||!npc.isNative950()||npc.hasFinished()||npc.isDead()||npc.isCantInteract()
                ||npc.getId()!=Native950FishingTables.OTTO_NPC)return false;
        return "Talk to".equalsIgnoreCase(npc.getNative950MenuOption(option))
                &&Native950FishingTables.verifiedOtto(npc.getId(),com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(npc.getId()));
    }
    public static void interactOtto(Player player,NPC npc,int option) {
        if(player==null||!player.isNative950()||!handlesOtto(npc,option)||!nearOtto(player,npc))return;
        player.getDialogueManager().startDialogue(new Native950BarbarianFishingDialogue(npc));
    }
    static boolean nearOtto(Player player,NPC npc) {
        return player!=null&&!player.hasFinished()&&!player.isDead()&&!player.isLocked()&&npc!=null
                &&player.getPlane()==npc.getPlane()&&player.withinDistance(npc,3)&&npc.getIndex()>=0
                &&World.getNPCs().get(npc.getIndex())==npc&&handlesOtto(npc,1);
    }

    /**
     * The fish, bait and tool one attempt would actually use. Barehanded fishing replaces the whole list at a
     * Harpoon option once Otto has taught it and the player has left it switched on (Barbarian Fishing).
     */
    static final class Attempt {
        final Native950FishingTables.Catch[] fish;final int bait,tool,baitReturn;
        Attempt(Native950FishingTables.Catch[] fish,int bait,int tool,int baitReturn){
            this.fish=fish;this.bait=bait;this.tool=tool;this.baitReturn=baitReturn;}
    }

    /** Null when no bait the row accepts is held, or no usable tool is held. */
    static Attempt attempt(Player player,Native950FishingTables.Spot spot) {
        if(spot.barehand.length>0&&Native950FishingTables.has(player,Native950FishingTables.FLAG_BAREHAND_LEARNED)
                &&Native950FishingTables.has(player,Native950FishingTables.FLAG_BAREHAND_ACTIVE))
            return new Attempt(spot.barehand,0,0,0);
        int tool=Native950FishingTables.usableTool(player,spot);
        if(tool<0)return null;
        boolean extractor=Native950GatheringDwarvenTools.extractor(player)!=null;
        boolean freeBait=Native950LeagueRelics.animalWrangler(player);
        for(Native950FishingTables.Mode mode:spot.modes)
            if(extractor||mode.bait==0||freeBait||player.getInventory().containsItem(mode.bait,1))
                return new Attempt(mode.fish,freeBait?0:mode.bait,tool,freeBait||mode.bait==0?0:spot.baitReturn);
        return null;
    }

    /** The fury outfit's extra catch awards Fishing XP, but no extra Invention item XP (Fury shark outfit). */
    static boolean awardFuryCatch(Player player, Native950FishingTables.Catch fish, double roll) {
        if (player == null || fish == null || !Native950FishingBoosts.furyExtraFish(player,roll)) return false;
        int caughtId=Native950HerbloreJuju.catchResult(player,fish.itemId);
        Item[] extra = {new Item(caughtId,1)};
        boolean consumed = Native950FishingOutfit.consumes(player,caughtId);
        if (!consumed && (!Native950Skilling.canGiveItems(player,extra) || !Native950Skilling.giveItems(player,extra))) return false;
        player.addFishCaught(1);
        Native950AchievementEvents.fished(player,fish.itemId,false);
        if(caughtId==Native950FishingDeepSea.MINNOWS){player.sendMessage("Your fury shark outfit lets you catch an extra fish.");return true;} /* SKILLS15 fishing: Magnetic minnow "Fury shark outfit's 10% extra fish chance works to catch 1 extra minnow, but does not increase experience." */ boolean effigy = Native950DndEffigy.filling(player,Skills.FISHING);
        double baseXp=Native950FishingBoosts.baseExperience(player,caughtId,fish.xp);
        Native950ProductionGloves.award(player,Skills.FISHING,baseXp * (1.0 + Native950FishingBoosts.experiencePercent(player) / 100.0));
        if (!effigy) Native950Urns.fill(player,Skills.FISHING,fish.level,baseXp);
        Native950ArchaeologyRelicEffects.baitAndSwitch(player,caughtId,consumed);
        player.sendMessage("Your fury shark outfit lets you catch an extra fish.");
        return true;
    }
    /** Owned by one original Fishing instance; ActionManager is still the only scheduler. */
    public static final class Journey {
        private final Native950FishingTables.Spot spot;
        private final NPC npc;
        private WorldTile spotTile;
        private WorldTile origin;private Object controller;private boolean stopped,chasing;
        private int chaseTicks;
        public Journey(Native950FishingTables.Spot spot,NPC npc){this.spot=spot;this.npc=npc;this.spotTile=npc==null?null:new WorldTile(npc);}
        public boolean start(Player player){
            if(!supports(spot)||npc==null||npc.getId()!=spot.npcId)return false;
            origin=new WorldTile(player);controller=player.getControlerManager().getControler();
            if(player.getNextWalkDirection()!=-1||player.hasTeleported())return false;
            if(!process(player))return false;
            int route=RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,player.getX(),player.getY(),player.getPlane(),player.getSize(),new EntityStrategy(npc),false);
            if(route!=0||RouteFinder.lastIsAlternative())return false;
            animate(player);player.sendMessage("You attempt to capture a fish...");return true;
        }
        public boolean process(Player player){
            if(followSpot(player))return true;
            return reachable(player)&&resolve(player)!=null;
        }
        /**
         * Endless Harvest: a spot that steps a few tiles is walked to, then the catch continues from
         * the new tile. A spot that vanishes, or jumps further than a normal move, ends the action.
         */
        private boolean followSpot(Player player){
            if(!Native950LeagueRelics.endlessHarvest(player)||npc==null||spotTile==null)return false;
            if(npc.hasFinished()||npc.isDead()||npc.getIndex()<1||World.getNPCs().get(npc.getIndex())!=npc)return false;
            if(npc.matches(spotTile)){chasing=false;chaseTicks=0;return false;}
            int dx=Math.abs(npc.getX()-spotTile.getX()),dy=Math.abs(npc.getY()-spotTile.getY());
            if(npc.getPlane()!=spotTile.getPlane()||dx>8||dy>8)return false;
            if(besideSpot(player)){
                spotTile=new WorldTile(npc);origin=new WorldTile(player);chasing=false;chaseTicks=0;animate(player);return false;
            }
            if(++chaseTicks>24)return false;
            if(!chasing){chasing=true;player.setNextAnimation(new Animation(-1));player.sendMessage("The fishing spot moves, and you follow it.");}
            if(!player.hasWalkSteps())player.addWalkSteps(npc.getX(),npc.getY(),8,true);
            return true;
        }
        /** Same adjacency and route as {@link #reachable}, measured against the spot's new tile. */
        private boolean besideSpot(Player player){
            if(stopped||controller!=player.getControlerManager().getControler()||!player.isActive()||player.hasFinished()||player.isDead()||player.isLocked()
                    ||player.getNextWorldTile()!=null||player.hasWalkSteps()||player.getNextWalkDirection()!=-1||player.hasTeleported()
                    ||player.getPlane()!=npc.getPlane()||player.getX()<npc.getX()-1||player.getX()>npc.getX()+npc.getSize()
                    ||player.getY()<npc.getY()-1||player.getY()>npc.getY()+npc.getSize()
                    ||(player.getX()==npc.getX()&&player.getY()==npc.getY()))return false;
            int route=RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,player.getX(),player.getY(),player.getPlane(),player.getSize(),new EntityStrategy(npc),false);
            return route==0&&!RouteFinder.lastIsAlternative();
        }
        /** Position, identity, controller and combat gates only; nothing here consumes or explains. */
        private boolean reachable(Player player){
            if(stopped||controller!=player.getControlerManager().getControler()||Native950Thieving.underCombat(player)||origin==null||!player.isActive()||player.hasFinished()||player.isDead()||player.isLocked()
                    ||player.getNextWorldTile()!=null||player.isNative950ForceMovementActive()||player.getNextForceMovement()!=null
                    ||player.hasWalkSteps()||!player.matches(origin)||npc.hasFinished()||npc.isDead()
                    ||npc.isCantInteract()||!npc.matches(spotTile)||npc.getIndex()<1||World.getNPCs().get(npc.getIndex())!=npc
                    ||player.getPlane()!=npc.getPlane()||player.getX()<npc.getX()-1||player.getX()>npc.getX()+npc.getSize()||player.getY()<npc.getY()-1||player.getY()>npc.getY()+npc.getSize())return false; // SKILLS15 fishing: size-2 spots (minnow shoal, swarm, calm sailfish) are fished from any side
            if(definition(npc,spot.slot)!=spot)return false;
            int route=RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,player.getX(),player.getY(),player.getPlane(),player.getSize(),new EntityStrategy(npc),false);
            return route==0&&!RouteFinder.lastIsAlternative();
        }
        /** The refusal messages live here so every gate explains itself exactly once per attempt. */
        private Attempt resolve(Player player){
            int level=player.getSkills().getLevel(Skills.FISHING);
            boolean barehanded=spot.barehand.length>0
                    &&Native950FishingTables.has(player,Native950FishingTables.FLAG_BAREHAND_LEARNED)
                    &&Native950FishingTables.has(player,Native950FishingTables.FLAG_BAREHAND_ACTIVE);
            if(!barehanded&&Native950FishingTables.usableTool(player,spot)<0){
                player.sendMessage("You need the right fishing tool in your backpack, on your tool belt or equipped.");return null;}
            String gate=Native950FishingSkills15.refusal(player,spot);if(gate!=null){player.sendMessage(gate);return null;} /* SKILLS15 fishing: quest/area gates */ Attempt attempt=Native950Fishing.attempt(player,spot);
            if(attempt==null){player.sendMessage("You have run out of bait.");return null;}
            Native950FishingTables.Catch first=null,sideBlocked=null;int lowest=Integer.MAX_VALUE;
            for(Native950FishingTables.Catch fish:attempt.fish){
                lowest=Math.min(lowest,fish.level);
                if(first==null&&catchable(player,fish,level))first=fish;
                // A barbarian/barehanded catch also needs Strength (and Agility); say so instead of blaming Fishing,
                // naming the easiest fish here that the side skills are holding back.
                if(level>=fish.level&&!fish.skillsAllow(player)
                        &&(!fish.greatWhiteToggle||Native950FishingTables.has(player,Native950FishingTables.FLAG_GWS))
                        &&(sideBlocked==null||sideSkillBar(fish)<sideSkillBar(sideBlocked)))
                    sideBlocked=fish;
            }
            if(first==null&&sideBlocked!=null){player.sendMessage(sideSkillRefusal(sideBlocked));return null;}
            if(first==null){
                player.sendMessage("You need a Fishing level of "+lowest+" to fish here"+(barehanded?" bare-handed.":"."));return null;}
            if(!canStore(player,attempt,first.itemId)){
                player.sendMessage("Your backpack has no room for another catch.");return null;}
            return attempt;
        }
        /** The highest side-skill level a catch asks for, so the refusal quotes the easiest fish at the spot. */
        private int sideSkillBar(Native950FishingTables.Catch fish){
            int bar=0;for(int need:fish.extraLevel)bar=Math.max(bar,need);return bar;
        }
        /** "You need Strength 15 and Agility 15 to catch anything here." - the wiki's own requirement wording. */
        private String sideSkillRefusal(Native950FishingTables.Catch fish){
            StringBuilder message=new StringBuilder("You need ");
            for(int i=0;i<fish.extraSkill.length;i++){
                if(i>0)message.append(i+1==fish.extraSkill.length?" and ":", ");
                message.append(Skills.SKILL_NAME[fish.extraSkill[i]]).append(' ').append(fish.extraLevel[i]);
            }
            return message.append(" to catch anything here.").toString();
        }
        private boolean catchable(Player player,Native950FishingTables.Catch fish,int level){
            return level>=fish.level&&fish.skillsAllow(player)
                    &&(!fish.greatWhiteToggle||Native950FishingTables.has(player,Native950FishingTables.FLAG_GWS));
        }
        private Item[] consumed(Attempt attempt){return attempt.bait>0?new Item[]{new Item(attempt.bait,1)}:new Item[0];}
        private Item[] produced(Player player,Attempt attempt,int fishId){
            if(Native950FishingOutfit.consumes(player,fishId))
                return attempt.baitReturn>0?new Item[]{new Item(attempt.baitReturn,1)}:new Item[0];
            return attempt.baitReturn>0?new Item[]{new Item(fishId,Native950FishingDeepSea.quantity(fishId)),new Item(attempt.baitReturn,1)}
                    :new Item[]{new Item(fishId,Native950FishingDeepSea.quantity(fishId))}; // SKILLS15 fishing: magnetic minnows 1-3
        }
        /** A baited catch is one atomic exchange; a bait-less one is a plain grant, as the container owner requires. */
        private boolean canStore(Player player,Attempt attempt,int fishId){
            Native950GatheringDwarvenTools.Claim extractor=Native950GatheringDwarvenTools.extractor(player);
            if(extractor!=null)return extractor.canReceive(extractor.mode==Native950GatheringDwarvenTools.XP?new Item[0]:new Item[]{new Item(fishId,2)});
            if(attempt.bait==0&&Native950FishingOutfit.consumes(player,fishId))return Native950Skilling.containers(player)!=null;
            return attempt.bait>0?Native950Skilling.canExchange(player,consumed(attempt),produced(player,attempt,fishId))
                    :Native950Skilling.canGiveItems(player,produced(player,attempt,fishId));
        }
        private boolean store(Player player,Attempt attempt,int fishId){
            if(attempt.bait==0&&Native950FishingOutfit.consumes(player,fishId))return Native950Skilling.containers(player)!=null;
            return attempt.bait>0?Native950Skilling.exchange(player,consumed(attempt),produced(player,attempt,fishId))
                    :Native950Skilling.giveItems(player,produced(player,attempt,fishId));
        }
        public int catchFish(Player player){
            if(chasing)return 1;
            if(!reachable(player))return -1;
            Attempt attempt=resolve(player);if(attempt!=null)attempt=Native950FishingDeepSea.swarmAttempt(player,spot,attempt); // SKILLS15 fishing: Deep Sea Fishing swarm
            if(attempt==null)return -1;
            Native950GatheringDwarvenTools.Claim extractor=Native950GatheringDwarvenTools.extractor(player);
            if(extractor==null&&!Native950InventionToolPerks.fishingUse(player,attempt.tool))return -1; // Extractor suppresses the augmented tool.
            int level=player.getSkills().getLevel(Skills.FISHING);
            int caughtBefore=player.getFishCaught(); // BIG8P2 invention: fishing accumulator
            int chompa=Native950FishingSkills15.skillchompa(player);Native950FishingTables.Catch firstTry=null; // SKILLS15 fishing: skillchompa used by this attempt
            boolean succeeded=false;
            double bonus=extractor!=null||attempt.tool==0?1.0:Native950FishingTables.toolBonus(attempt.tool);
            for(Native950FishingTables.Catch fish:attempt.fish){
                if(!catchable(player,fish,level))continue;if(firstTry==null)firstTry=fish;
                // Tool multiplier, then the outfit/familiar multipliers and invisible levels (Fishing "Buffs").
                int[] chance=Native950FishingBoosts.chances(player,fish.low,fish.high,bonus,spot); // SKILLS15 fishing: + skillchompa / Deep Sea Fishing / swift sailfish
                if(extractor==null)chance=Native950InventionToolPerks.honedChances(player,chance);
                if(ThreadLocalRandom.current().nextInt(256)>=catchRoll(level,chance[0],chance[1]))continue;if(Native950FishingDeepSea.blocksCatch(player,spot))return -1; // SKILLS15 fishing: electrified jellyfish
                if(extractor!=null){
                    if(!extract(player,fish,extractor))return -1;
                    succeeded=true;break;
                }
                // Fury shark outfit: "A 50-60% chance to save bait on each catch".
                boolean saveBait=attempt.bait>0&&Native950FishingBoosts.furySavesBait(player,ThreadLocalRandom.current().nextDouble(),ThreadLocalRandom.current().nextDouble());
                int xpId=Native950HerbloreJuju.catchResult(player,fish.itemId),caughtId=Native950FishingSkills15.bigFish(xpId,Native950FishingSkills15.rolls.getAsDouble()); // SKILLS15 fishing: big bass/swordfish/shark
                boolean consumed=Native950FishingOutfit.consumes(player,caughtId);
                Native950LeagueRelics.Yield gathered=Native950LeagueRelics.yield(player,Skills.FISHING,caughtId,Native950FishingDeepSea.quantity(caughtId));
                if(gathered.banked){
                    if(attempt.bait>0&&!saveBait){if(!player.getInventory().containsItem(attempt.bait,1))return -1;player.getInventory().deleteItem(attempt.bait,1);}
                    if(attempt.baitReturn>0)player.getInventory().addItem(attempt.baitReturn,1);
                    caughtId=gathered.id;
                }else if(gathered.id!=caughtId||gathered.amount!=Native950FishingDeepSea.quantity(caughtId)){
                    Item[] caughtFish=attempt.baitReturn>0?new Item[]{new Item(gathered.id,gathered.amount),new Item(attempt.baitReturn,1)}:new Item[]{new Item(gathered.id,gathered.amount)};
                    boolean stored=saveBait||attempt.bait==0?Native950Skilling.giveItems(player,caughtFish):Native950Skilling.exchange(player,consumed(attempt),caughtFish);
                    if(!stored)return -1;caughtId=gathered.id;
                }else if(saveBait?(!consumed&&!Native950Skilling.giveItems(player,new Item[]{new Item(caughtId,1)})):!store(player,attempt,caughtId))return -1;
                // The award completing an effigy still belongs to that effigy, so snapshot priority before XP.
                boolean effigy=Native950DndEffigy.filling(player,Skills.FISHING);
                // Fishing outfit (and the shark outfits that inherit it): 1% per piece, 1% set.
                double baseXp=Native950FishingBoosts.baseExperience(player,xpId,fish.xp)*Native950FishingSkills15.baseXpFactor(player,chompa>0); // SKILLS15 fishing: skillchompa +10%, Deep Sea Fishing XP boost +5%
                Native950ProductionGloves.award(player,Skills.FISHING,Native950InventionToolPerks.fishingXp(player,caughtId,(baseXp+Native950FishingGloves.caught(player,xpId))*(1.0+Native950FishingBoosts.experiencePercent(player)/100.0),consumed)); // BIG8 invention: Furnace/Imp Souled/Fortune + item XP
                if(!effigy) Native950Urns.fill(player,Skills.FISHING,fish.level,baseXp); // Crafting wiki pass: urns take base XP
                Native950Kingdom.gathered(player,caughtId); // NPCSPAWNS3 kingdom: Miscellania tuna/lobster/swordfish approval
                for(int i=0;i<fish.extraSkill.length;i++)player.getSkills().addXp(fish.extraSkill[i],fish.extraXp[i]);
                player.addFishCaught(1);
                Native950AchievementEvents.fished(player,fish.itemId,attempt.tool==0&&spot.barehand.length>0);
                player.sendMessage(Native950FishingSkills15.big(caughtId)?Native950FishingSkills15.bigMessage(caughtId):Native950FishingSkills15.catchMessage(caughtId)); // SKILLS15 fishing: "You catch a bass."
                if(!gathered.banked)Native950LeagueRelics.cookCaught(player,caughtId,gathered.amount);
                Native950ArchaeologyRelicEffects.baitAndSwitch(player,caughtId,consumed); // BIG8P2 archaeology: Bait and Switch relic
                // Fishing cape perk: "provides a 5% chance to gain an additional catch. No experience is given for the
                // additional catch." (Template:Skill cape perks). Only when there is room; bait is not spent again.
                if(Native950SkillcapeBoost.fishing(player)&&Native950SkillcapeBoost.perkRoll(100)<5){
                    Item[] extra={new Item(caughtId,1)};
                    if(consumed||(Native950Skilling.canGiveItems(player,extra)&&Native950Skilling.giveItems(player,extra))){
                        player.addFishCaught(1);Native950AchievementEvents.fished(player,fish.itemId,attempt.tool==0&&spot.barehand.length>0);
                        player.sendMessage("Your Fishing cape lets you catch an additional fish.");}
                }
                awardFuryCatch(player,fish,ThreadLocalRandom.current().nextDouble());Native950FishingDeepSea.afterCatch(player,spot,fish,caughtId,consumed); // SKILLS15 fishing: extra catch, Tavia's rod, hub loot, spot rules
                if(Native950LeagueRelics.animalWrangler(player)){
                    Native950LeagueRelics.Yield extra=Native950LeagueRelics.yield(player,Skills.FISHING,caughtId,1);
                    if(extra.banked||Native950Skilling.giveItems(player,new Item[]{new Item(extra.id,extra.amount)})){
                        player.addFishCaught(extra.amount);
                        player.sendMessage("Animal Wrangler catches an additional fish.");
                    }
                    Native950LeagueRelics.wranglerBonus(player,"fish");
                }
                break;
            }
            if(!succeeded&&player.getFishCaught()==caughtBefore)Native950InventionAccumulators.event(player,Skills.FISHING); // Failed attempts still charge accumulators.
            if(Native950FishingSkills15.afterAttempt(player,spot,chompa,firstTry,succeeded||player.getFishCaught()!=caughtBefore))return -1; // SKILLS15 fishing: skillchompa spend + miss XP; swarm snag, spot depletion, stun stop the action
            Native950SkillingPets.timed(player,Skills.FISHING,spot.delay);
            animate(player);return Native950Skilling.cadence(spot.delay);
        }
        private boolean extract(Player p,Native950FishingTables.Catch fish,Native950GatheringDwarvenTools.Claim tool){
            boolean experience=tool.mode==Native950GatheringDwarvenTools.XP;
            int caught=Native950HerbloreJuju.catchResult(p,fish.itemId);
            Item[] output=experience?new Item[0]:new Item[]{new Item(caught,2)};
            if(!tool.commitGathered(output))return false;
            boolean effigy=Native950DndEffigy.filling(p,Skills.FISHING);
            double base=Native950FishingBoosts.baseExperience(p,caught,fish.xp);
            if(experience)Native950ProductionGloves.award(p,Skills.FISHING,2*(base+Native950FishingGloves.caught(p,caught))*(1+Native950FishingBoosts.experiencePercent(p)/100.0));
            else if(effigy)Native950DndHooks.xpGained(p,Skills.FISHING,base);
            if(!effigy)Native950Urns.fill(p,Skills.FISHING,fish.level,base*(experience?2:1));
            for(int i=0;i<fish.extraSkill.length;i++)p.getSkills().addXp(fish.extraSkill[i],fish.extraXp[i]);
            if(experience){
                Native950ArchaeologyRelicEffects.baitAndSwitch(p,caught,true);
                p.sendMessage("Your dwarven fish extractor grants double Fishing experience instead of fish.");
            }else{
                p.addFishCaught(2);Native950Kingdom.gathered(p,caught);
                Native950AchievementEvents.fished(p,fish.itemId,false,2);
                for(int i=0;i<2;i++)Native950ArchaeologyRelicEffects.baitAndSwitch(p,caught,i>=2-tool.banked);
                p.sendMessage("Your dwarven fish extractor catches two "+Native950Skilling.itemType(p,caught).name.toLowerCase()+".");
                if(Native950SkillcapeBoost.fishing(p)&&Native950SkillcapeBoost.perkRoll(100)<5&&Native950Skilling.giveItems(p,new Item[]{new Item(caught)})){
                    p.addFishCaught(1);Native950AchievementEvents.fished(p,fish.itemId,false);
                }
            }
            return true;
        }
        private void animate(Player player){player.setNextAnimation(new Animation(Native950GatheringDwarvenTools.extractor(player)!=null?Native950GatheringDwarvenTools.animation(Native950GatheringDwarvenTools.EXTRACTOR):Native950FishingSkills15.animation(player,spot))); /* SKILLS15 fishing: tool/outfit-bound sequences */player.setNextFaceEntity(npc);}
        public int delay(){return spot.delay;}
        public void stop(Player player){stopped=true;player.setNextAnimation(new Animation(-1));player.setNextFaceEntity(null);player.fishingDelay=-1;}
    }
}
