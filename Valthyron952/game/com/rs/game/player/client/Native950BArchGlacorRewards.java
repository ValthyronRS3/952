package com.rs.game.player.client;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.*;

/** Wiki Arch-Glacor oldid37193665: three ranked piles, exact200-part normal tables and per-pile rolls. */
final class Native950BArchGlacorRewards {
    static final String KEY="arch-glacor";
    static final List<Row> ROWS=new ArrayList<>();
    static final class Row {final int mechanics,item,low,high,weight;Row(Map<String,String> r){mechanics=n(r,"mechanics");item=n(r,"item");low=n(r,"low");high=n(r,"high");weight=n(r,"weight");}Item roll(Native950BossRandom r){return new Item(item,r.between(low,high));}}
    static int n(Map<String,String> r,String k){return Native950BossDataTable.integer(r,k);}
    static {for(Map<String,String> r:Native950BossDataTable.load(KEY,"loot.tsv"))ROWS.add(new Row(r));for(int m=0;m<6;m++){int total=0;for(Row r:ROWS)if(r.mechanics==m)total+=r.weight;if(total!=(m<2?200:181))throw new IllegalStateException("Arch-Glacor table "+m);}}
    static int[] owners(int count){return count<=0?new int[0]:count==1?new int[]{0,0,0}:count==2?new int[]{0,1,0}:new int[]{0,1,2};}
    /** BOSSAUTH fronts: "The 0 and 1 mechanic fights now have a separate shared drop table and only give 1 drop per kill instead of 3"
     *  (Arch-Glacor 37193665, update 14 July 2025) - that one drop goes to the top damager. */
    static int[] owners(int count,int mechanics){return mechanics<2?(count<=0?new int[0]:new int[]{0}):owners(count);}
    static void allocate(Native950BArchGlacorEncounter e,Native950BossLoot.Kit kit){
        List<Player> ranked=new ArrayList<>(kit.ranking().keySet());Set<Player> pets=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
        for(int rank:owners(ranked.size(),e.mechanics)){Player p=ranked.get(rank);List<Item> items=pile(e.mechanics,p,kit,pets);kit.dropAt(p,e.real(1760+rank,1068),items);
            for(Item item:items)if(item.getId()==58573)Native950AchievementEvents.mark(p,4034,0);}
    }
    static List<Item> pile(int m,Player p,Native950BossLoot.Kit kit,Set<Player> pets){
        Native950BossRandom r=kit.random();List<Item> items=new ArrayList<>();items.add(new Item(51809,r.between(30,50)));
        Item unique=null;if(m==5){if(r.chance(1D/500))unique=new Item(52021);else if(r.chance(1D/500))unique=new Item(52115);}
        items.add(unique==null?common(m,r):unique);
        if(r.chance(1D/25))items.add(new Item(51817));
        if(r.chance(1D/100)){int id=28547;for(int candidate:new int[]{28547,28548,28549})if(!kit.owns(p,candidate)){id=candidate;break;}items.add(new Item(id));}
        if(r.chance(1D/100))items.add(new Item(r.chance(.01)?42010:42009)); // BOSSAUTH fronts: the upgrade is a SEALED master clue (42010; 41791 was an unsealed scroll)
        Item charm=charm(m,r);if(charm!=null)items.add(charm);
        if(r.chance(Native950BKerapacMechanics.effigyChance(Native950BKerapacRewards.effigies(p),256)))items.add(new Item(18778));
        if(r.chance(10D/7500))items.add(new Item(53278));
        int kills=Native950BossKillCount.kills(p,KEY)+Native950BossKillCount.hardModeKills(p,KEY);
        if(!pets.contains(p)&&!Native950BossPets.owned(p,45609)&&!Native950BossPets.hasToken(p,52120)
            &&r.chance(Native950BossPets.chanceWithThreshold(kills,0,18000-3000*m,500))){items.add(new Item(52120));pets.add(p);}
        if(!kit.owns(p,58573)&&(kills>=16||r.chance(.1)))items.add(new Item(58573));
        if(r.chance(1D/500))items.add(new Item(63098));
        return items;
    }
    static Item common(int m,Native950BossRandom random){int roll=random.between(0,199);for(Row row:ROWS)if(row.mechanics==m){if(roll<row.weight)return row.roll(random);roll-=row.weight;}
        if(m<2)throw new IllegalStateException("Arch-Glacor common roll");
        if(roll<18){int rate=m==2?11:m==3?20:35;if(random.between(0,999)<rate)return new Item(52019);return new Item(52018,m==2?11:m==3?20:m==4?35:75);}
        // BOSSAUTH fronts: the rare row is Hydrix bolt tips x100 (31867; 9194 is Onyx bolt tips)
        int rare=random.between(0,79),count=m==2?2:m==3?3:4;if(rare<count)return new Item(31867,100);rare-=count;if(rare<count)return new Item(6571);rare-=count;if(rare<40)return new Item(1632,20);return new Item(52018,random.between(m==2?52:m==5?183:105,m==2?87:m==5?306:175));
    }
    /**
     * BOSSAUTH fronts: one charm stack per drop (CharmDropTable gold 86.958 / green 89.967 / crimson 375.011 / blue 376.7 per 1000,
     * charms.properties); "Drops 1 charm in 0 and 1 mechanic fights. Drops 3-9 charms in 2+ mechanic fights" (update 14 July 2025;
     * the 3-9 spread is drawn uniformly - APPROXIMATED). The custom allocator drops on the ground, so the kit's own charm stack
     * (recipients of award()) never applied here.
     */
    static final java.util.Properties CHARMS=new java.util.Properties();
    static{try(java.io.InputStream in=Native950BArchGlacorRewards.class.getResourceAsStream(Native950BossDataTable.path(KEY,"charms.properties"))){if(in==null)throw new IllegalStateException("Arch-Glacor charms.properties missing");CHARMS.load(in);}catch(java.io.IOException failure){throw new IllegalStateException(failure);}}
    static Item charm(int m,Native950BossRandom r){int roll=r.between(0,999999);String[] colours={"gold","green","crimson","blue"};
        for(int i=0;i<4;i++){int rate=Integer.parseInt(CHARMS.getProperty(colours[i]));if(roll<rate)return new Item(Native950SummoningCharms.CHARM_IDS[i],m<2?1:r.between(3,9));roll-=rate;}return null;}
    private Native950BArchGlacorRewards(){}
}
