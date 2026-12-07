package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * BOSSES foundation (C0 skeleton; rewards fills): boss loot policies and allocation (FOUNDATION 2.13, DECISIONS #6).
 * The default policy is {@link Policy#mostDamage()} ("older, traditional bosses"); others: each participant above a
 * share of max LP, damage-ranked rolls, top-N rare (Giant Mole), a reward container wrapping an inner policy, or a
 * custom allocator over named table groups (Vorago piles, AoD ranks, Telos trove, QBD coffer, RotS chests, Jad cape).
 *
 * <p><b>C0 behaviour.</b> The {@link Policy} factories build complete, validated value objects; {@link #drop} answers an
 * empty list and {@link #dropExtra} null (nothing is dropped until rewards lands).
 */
final class Native950BossLoot {
    enum Kind { MOST_DAMAGE, EACH_PARTICIPANT, DAMAGE_RANKED, TOP_N_RARE, CONTAINER, CUSTOM }
    enum Destination { GROUND, BACKPACK, BANK, CONTAINER }

    static final class Policy {
        final Kind kind;
        final double minShareOfMaxLp, rareChance;
        final int[] rollsByRank;
        final int n;
        final String rareGroup;
        final Native950BossRewardContainers.Kind containerKind;
        final Policy inner;
        final Allocator allocator;

        private Policy(Kind kind, double minShare, int[] rollsByRank, int n, double rareChance, String rareGroup,
                       Native950BossRewardContainers.Kind containerKind, Policy inner, Allocator allocator) {
            this.kind = kind; this.minShareOfMaxLp = minShare; this.rollsByRank = rollsByRank; this.n = n; this.rareChance = rareChance;
            this.rareGroup = rareGroup; this.containerKind = containerKind; this.inner = inner; this.allocator = allocator;
        }

        private static final Policy MOST_DAMAGE = new Policy(Kind.MOST_DAMAGE, 0.0D, new int[0], 0, 0.0D, null, null, null, null);

        /** Default ("older, traditional bosses"). */
        static Policy mostDamage() { return MOST_DAMAGE; }
        static Policy eachParticipant(double minShareOfMaxLp) {
            if (!(minShareOfMaxLp >= 0.0D && minShareOfMaxLp <= 1.0D)) throw new IllegalArgumentException("minShareOfMaxLp must be in [0,1]");
            return new Policy(Kind.EACH_PARTICIPANT, minShareOfMaxLp, new int[0], 0, 0.0D, null, null, null, null);
        }
        static Policy damageRanked(int... rollsByRank) {
            if (rollsByRank == null || rollsByRank.length == 0) throw new IllegalArgumentException("damageRanked needs rolls per rank");
            for (int r : rollsByRank) if (r < 0) throw new IllegalArgumentException("rolls per rank must be >= 0");
            return new Policy(Kind.DAMAGE_RANKED, 0.0D, rollsByRank.clone(), 0, 0.0D, null, null, null, null);
        }
        /** Giant Mole. */
        static Policy topNRare(int n, double rareChance, String rareGroup) {
            if (n < 1 || !(rareChance >= 0.0D && rareChance <= 1.0D) || rareGroup == null || rareGroup.isEmpty())
                throw new IllegalArgumentException("topNRare needs n >= 1, a chance in [0,1] and a group");
            return new Policy(Kind.TOP_N_RARE, 0.0D, new int[0], n, rareChance, rareGroup, null, null, null);
        }
        static Policy container(Native950BossRewardContainers.Kind kind, Policy inner) {
            if (kind == null || inner == null || inner.kind == Kind.CONTAINER) throw new IllegalArgumentException("container needs a kind and a non-container inner policy");
            return new Policy(Kind.CONTAINER, 0.0D, new int[0], 0, 0.0D, null, kind, inner, null);
        }
        /** Vorago piles, AoD ranks, Telos trove, QBD coffer, RotS chests, Jad cape. */
        static Policy custom(Allocator allocator) {
            if (allocator == null) throw new IllegalArgumentException("custom needs an allocator");
            return new Policy(Kind.CUSTOM, 0.0D, new int[0], 0, 0.0D, null, null, null, allocator);
        }
        @Override public String toString() { return "Policy[" + kind + "]"; }
    }

    interface Allocator { void allocate(Native950BossBattle b, NPC killedOrNull, Kit kit); }

    interface Kit {
        List<Item> roll(String group);
        List<Item> roll(String group, double rateMultiplier);
        List<Item> rollRow(String group, String row, int numerator, int denominator);
        List<Item> always(String group);
        /** Private 100 ticks, public 200 (C/Native950Loot.java:42). */
        void dropAt(Player owner, WorldTile tile, List<Item> items);
        /** Fire cape and tokkul straight to the player. */
        void award(Player p, List<Item> items, Destination d);
        /** Authored composite encounters retain their chosen drop tile for charms and pets. */
        void awardAt(Player p, WorldTile tile, List<Item> items);
        /** Bank, worn, backpack, containers, collection log (journals "in order"). */
        boolean owns(Player p, int itemId);
        Native950BossRandom random();
        /** Damage ranking. */
        Map<Player, Integer> ranking();
    }

    private Native950BossLoot() { }

    static List<FloorItem> drop(Native950BossBattle b,NPC killed,Player credited) {
        if(b==null||b.closed()||b.practice()||b.key()==null)return Collections.emptyList();
        LootKit kit=new LootKit(b,killed);
        allocate(b.lootPolicy(),kit,Destination.GROUND);
        kit.finishCharms();
        kit.finishPets();
        return Collections.unmodifiableList(kit.created);
    }
    private static void allocate(Policy policy,LootKit kit,Destination destination) {
        if(policy.kind==Kind.CONTAINER){allocate(policy.inner,kit,Destination.CONTAINER);return;}
        if(policy.kind==Kind.CUSTOM){policy.allocator.allocate(kit.battle,kit.killed,kit);return;}
        List<Player> ranked=new java.util.ArrayList<Player>(kit.ranking.keySet());
        if(ranked.isEmpty())return;
        if(policy.kind==Kind.MOST_DAMAGE||policy.kind==Kind.TOP_N_RARE)kit.award(ranked.get(0),kit.roll("main"),destination);
        else if(policy.kind==Kind.EACH_PARTICIPANT){
            int maxLp=kit.killed==null?1:Math.max(1,kit.killed.getMaxHitpoints()*Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP);
            for(Player p:ranked)if(kit.ranking.get(p)>=maxLp*policy.minShareOfMaxLp)kit.award(p,kit.roll("main"),destination);
        }else if(policy.kind==Kind.DAMAGE_RANKED){
            for(int rank=0;rank<ranked.size()&&rank<policy.rollsByRank.length;rank++)for(int roll=0;roll<policy.rollsByRank[rank];roll++)kit.award(ranked.get(rank),kit.roll("main"),destination);
        }
        if(policy.kind==Kind.TOP_N_RARE)for(int i=0;i<Math.min(policy.n,ranked.size());i++)if(kit.random().chance(policy.rareChance))kit.award(ranked.get(i),kit.roll(policy.rareGroup),destination);
    }
    static FloorItem dropExtra(Native950BossBattle battle,Player owner,WorldTile tile,int itemId,int amount){
        if(battle==null||battle.closed()||battle.practice()||battle.key()==null||owner==null||tile==null||amount<1)return null;
        return dropAuthored(battle.key().key,owner,tile,new Item(itemId,amount));
    }
    static FloorItem dropExtra(Player owner,WorldTile tile,int itemId,int amount) {
        if(owner==null||tile==null||amount<1||!Native950DropTables.pinnedItem(itemId))return null;
        return ground(owner,tile,new Item(itemId,amount));
    }
    /** Authored minigame completion: each item is pinned; full backpacks place the reward outside the arena. */
    static void completion(Native950BossBattle battle,Player player,WorldTile fallback,List<Item> rewards){
        if(battle==null||battle.closed()||battle.practice()||player==null||rewards==null)return;
        String resource=Native950BossDataTable.path(battle.key().key,"pins.properties");Native950QuestPinFile.verify(resource);
        java.util.Properties pins=new java.util.Properties();try(java.io.InputStream in=Native950BossLoot.class.getResourceAsStream(resource)){pins.load(in);}catch(java.io.IOException e){throw new IllegalStateException(e);}
        LootKit kit=new LootKit(battle,null);
        for(Item item:rewards){if(item==null||item.getAmount()<1||!pins.containsKey(Native950QuestPinFile.itemKey(item.getId())))throw new IllegalArgumentException("Unpinned completion reward");
            if(Native950Skilling.giveItems(player,new Item[]{item}))kit.record(player,item);else kit.dropAt(player,fallback,Collections.singletonList(item));}
    }
    static FloorItem dropAuthored(String key,Player owner,WorldTile tile,Item item){
        String path=Native950BossDataTable.path(key,"pins.properties");Native950QuestPinFile.verify(path);java.util.Properties pins=new java.util.Properties();
        try(java.io.InputStream in=Native950BossLoot.class.getResourceAsStream(path)){pins.load(in);}catch(java.io.IOException e){throw new IllegalStateException(e);}
        if(item==null||item.getAmount()<1||!pins.containsKey(Native950QuestPinFile.itemKey(item.getId())))throw new IllegalArgumentException("Unpinned authored item");return ground(owner,tile,item);
    }
    private static FloorItem ground(Player owner,WorldTile tile,Item item){
        com.rs.game.World.getRegion(tile.getRegionId(),true);
        FloorItem floor=com.rs.game.World.addGroundItem(item,tile,owner,true,Native950Loot.PRIVATE_SECONDS,2,Native950Loot.PUBLIC_SECONDS,false);
        if(floor!=null)floor.setPublicTransferAllowed(com.rs.game.player.content.ItemConstants.isTradeable(item));
        return floor;
    }
    static Map<Player,Integer> ranking(Native950BossBattle battle){return ranking(battle,null);}
    static Map<Player,Integer> ranking(Native950BossBattle battle,NPC killed){
        Map<Player,Integer> damage=battle.participants();
        if(killed!=null){
            damage=new java.util.LinkedHashMap<Player,Integer>();
            if(killed.getReceivedDamage()!=null)for(Map.Entry<com.rs.game.Entity,Integer> row:killed.getReceivedDamage().entrySet())
                if(row.getKey() instanceof Player&&row.getValue()!=null&&row.getValue()>0)damage.put((Player)row.getKey(),(int)Math.min(Integer.MAX_VALUE,(long)row.getValue()*Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP));
        }
        java.util.List<Map.Entry<Player,Integer>> entries=new java.util.ArrayList<Map.Entry<Player,Integer>>(damage.entrySet());
        entries.removeIf(row->row.getKey()==null||row.getKey().hasFinished()||!row.getKey().isNative950()||row.getValue()==null||row.getValue()<=0||battle.arena()!=null&&!battle.arena().contains(row.getKey()));
        entries.sort((a,b)->{int order=Integer.compare(b.getValue(),a.getValue());return order!=0?order:a.getKey().getUsername().compareTo(b.getKey().getUsername());});
        Map<Player,Integer> ranked=new java.util.LinkedHashMap<Player,Integer>();for(Map.Entry<Player,Integer> row:entries)ranked.put(row.getKey(),row.getValue());return Collections.unmodifiableMap(ranked);
    }
    private static final class LootKit implements Kit {
        final Native950BossBattle battle;final NPC killed;final Map<Player,Integer> ranking;
        final java.util.List<FloorItem> created=new java.util.ArrayList<FloorItem>();
        final Native950DropTables.Rolls rolls;
        final Map<Player,Destination> recipients=new java.util.LinkedHashMap<Player,Destination>();
        final Map<Player,WorldTile> groundTiles=new java.util.IdentityHashMap<Player,WorldTile>();
        LootKit(Native950BossBattle battle,NPC killed){this.battle=battle;this.killed=killed;this.ranking=Native950BossLoot.ranking(battle,killed);
            rolls=new Native950DropTables.Rolls(){public double unit(){return battle.random().unit();}public int between(int low,int high){return battle.random().between(low,high);}};}
        private Native950DropTables.Table table(String group){
            Native950DropTables.Table table="main".equals(group)?Native950BossDropTables.table(battle.key().key,killed==null?battle.key().killIds[0]:killed.getId(),battle.hardMode()):Native950BossDropTables.group(battle.key().key,group,battle.hardMode());
            if(table==null)throw new IllegalStateException("No verified boss loot group "+battle.key().key+"/"+group);return table;
        }
        public List<Item> roll(String group){return Native950DropTables.roll(table(group),rolls,false);}
        public List<Item> roll(String group,double multiplier){
            if(!Double.isFinite(multiplier)||multiplier<0)throw new IllegalArgumentException("Invalid loot rate multiplier");
            if(multiplier==1)return roll(group);
            throw new UnsupportedOperationException("Rate multipliers require an authored boss drop allocator");
        }
        public List<Item> rollRow(String group,String name,int numerator,int denominator){
            if(numerator<0||denominator<1||numerator>denominator)throw new IllegalArgumentException("Invalid drop probability");
            Native950DropTables.Row selected=null;
            for(Native950DropTables.Row row:table(group).rows())if(name.equals(row.name)){if(selected!=null)throw new IllegalStateException("Ambiguous drop row "+name);selected=row;}
            if(selected==null)throw new IllegalArgumentException("Missing boss drop row "+name);
            if(!random().chance((double)numerator/denominator))return Collections.emptyList();
            return one(selected);
        }
        public List<Item> always(String group){List<Item> items=new java.util.ArrayList<Item>();for(Native950DropTables.Row row:table(group).rows())if(row.kind==Native950DropTables.Kind.ALWAYS)items.addAll(one(row));return items;}
        private List<Item> one(Native950DropTables.Row row){if(row.itemId<1)return Collections.emptyList();int low=row.low,high=row.high;if(row.choices!=null){int[] range=row.choices[random().between(0,row.choices.length-1)];low=range[0];high=range[1];}int amount=random().between(low,high);return amount>0?Collections.singletonList(new Item(row.itemId,amount)):Collections.emptyList();}
        public void dropAt(Player owner,WorldTile tile,List<Item> items){
            for(Item original:items){if(Native950DropCleaners.consume(owner,original)){record(owner,original);continue;}if(Native950InventionSpringCleaner.consume(owner,original,tile)){record(owner,original);continue;}/* BIG8P2 invention: spring cleaner */Item item=Native950Loot.goldenTouch(owner,original);FloorItem floor=ground(owner,tile,item);if(floor==null)throw new IllegalStateException("Boss ground reward placement failed");created.add(floor);record(owner,original);Native950RuneMetrics.drop(owner,item.getId(),item.getAmount());}
        }
        private void record(Player owner,Item item){Native950BossRecords.Boss records=Native950BossRecords.BOSSES.get(battle.key().beastsStruct);if(item.getId()!=25311&&(records!=null||killed!=null))Native950BossRecords.recordDrop(owner,records==null?killed.getId():records.npc,item.getId(),item.getAmount());}
        public void awardAt(Player player,WorldTile tile,List<Item> items){
            if(player==null||tile==null)throw new IllegalArgumentException("Ground award requires a player and tile");
            groundTiles.put(player,new WorldTile(tile));award(player,items,Destination.GROUND);
        }
        public void award(Player player,List<Item> items,Destination destination){
            recipients.put(player,destination);
            java.util.List<Item> permitted=new java.util.ArrayList<Item>();
            for(Item item:items)if(Native950DropSocialSettings.receivesClue(player,item.getId()))permitted.add(item);
            items=permitted;
            if(items.isEmpty())return;
            if(destination==Destination.GROUND){WorldTile tile=groundTiles.containsKey(player)?groundTiles.get(player):killed==null?battle.arena()==null?new WorldTile(player):battle.arena().anchor():new WorldTile(killed.getCoordFaceX(killed.getSize()),killed.getCoordFaceY(killed.getSize()),killed.getPlane());dropAt(player,tile,items);return;}
            if(destination==Destination.CONTAINER){if(!Native950BossRewardContainers.deposit(player,battle.key().key,items))throw new IllegalStateException("Boss reward container is full");for(Item item:items)record(player,item);return;}
            if(destination==Destination.BACKPACK){if(!Native950Skilling.giveItems(player,items.toArray(new Item[0])))throw new IllegalStateException("Backpack cannot hold boss reward");for(Item item:items)record(player,item);return;}
            throw new UnsupportedOperationException("Automatic bank rewards require an authored transactional route");
        }
        void finishCharms(){
            if(killed==null)return;
            for(Map.Entry<Player,Destination> recipient:new java.util.ArrayList<Map.Entry<Player,Destination>>(recipients.entrySet())){
                Player player=recipient.getKey();List<Item> charms=new java.util.ArrayList<Item>();
                java.util.Properties authored=new java.util.Properties();
                try(java.io.InputStream in=Native950BossLoot.class.getResourceAsStream(Native950BossDataTable.path(battle.key().key,"charms.properties"))){if(in!=null)authored.load(in);}catch(java.io.IOException failure){throw new IllegalStateException(failure);}
                if(!authored.isEmpty()){
                    int quantity=Integer.parseInt(authored.getProperty("quantity"));if(quantity<1||quantity>100)throw new IllegalStateException("Invalid boss charm quantity");
                    int roll=random().between(0,999999),sum=0;String[] colours={"gold","green","crimson","blue"};
                    for(int i=0;i<colours.length;i++){int rate=Integer.parseInt(authored.getProperty(colours[i]));if(rate<0||rate>1000000)throw new IllegalStateException("Invalid boss charm rate");sum+=rate;
                        if(roll>=0&&roll<sum){int id=Native950SummoningCharms.CHARM_IDS[i];if(!Native950CraftingAssets.item(id))throw new IllegalStateException("Unverified charm "+id);charms.add(new Item(id,quantity+Native950PotionBuffs.extraCharms(player)));roll=-1;}}
                    if(sum>1000000)throw new IllegalStateException("Boss charm probabilities exceed one");
                }else{
                    Native950SummoningCharms.Row row=Native950SummoningCharms.row(killed.getId());if(row!=null){Native950SummoningCharms.verifyCacheBindings();int sum=0;for(int value:row.chances())sum+=value;
                        int roll=sum<=Native950SummoningCharms.SCALE?random().between(0,Native950SummoningCharms.SCALE-1):-1,total=0;
                        for(int i=0;i<4;i++){total+=row.chance(i);boolean hit=sum>Native950SummoningCharms.SCALE?random().between(0,Native950SummoningCharms.SCALE-1)<row.chance(i):roll>=0&&roll<total;
                            if(hit){charms.add(new Item(Native950SummoningCharms.CHARM_IDS[i],1+Native950PotionBuffs.extraCharms(player)));if(sum<=Native950SummoningCharms.SCALE)break;}}
                    }
                }
                if(!charms.isEmpty())award(player,charms,recipient.getValue());
            }
        }
        void finishPets(){for(Map.Entry<Player,Destination> recipient:new java.util.ArrayList<Map.Entry<Player,Destination>>(recipients.entrySet())){List<Item> tokens=Native950BossPets.selectAll(recipient.getKey(),battle.key(),killed==null?-1:killed.getId(),battle.hardMode(),1D,random());if(!tokens.isEmpty())award(recipient.getKey(),tokens,recipient.getValue());}}
        public boolean owns(Player p,int itemId){
            for(Item item:p.getInventory().items.getItems())if(item!=null&&item.getId()==itemId&&item.getAmount()>0)return true;
            for(Item item:p.getEquipment().getItems().getItems())if(item!=null&&item.getId()==itemId&&item.getAmount()>0)return true;
            for(Item[] tab:p.getBank().bankTabs)for(Item item:tab)if(item!=null&&item.getId()==itemId&&item.getAmount()>0)return true;
            for(Item item:Native950BossRewardContainers.contents(p,battle.key().key))if(item.getId()==itemId)return true;
            return Native950BossRecords.collected(p,itemId)>0;
        }
        public Native950BossRandom random(){return battle.random();}
        public Map<Player,Integer> ranking(){return ranking;}
    }
}
