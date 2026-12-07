package com.rs.game.player.client;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.*;

/** Five phase-role piles, one seismic per kill, and per-pile threshold pet rerolls. */
final class Native950BVoragoRewards {
    static final class Roles {
        final Map<Player,Integer> damage,blue;
        final Player tank;
        Roles(Map<Player,Integer> damage,Player tank,Map<Player,Integer> blue){this.damage=new LinkedHashMap<>(damage);this.tank=tank;this.blue=new IdentityHashMap<>(blue);}
        Player top(Map<Player,Integer> amounts,List<Player> alive){Player best=null;int max=0;for(Player p:alive){int value=amounts.getOrDefault(p,0);if(value>max){best=p;max=value;}}return best;}
        Player choose(List<Player> alive,Native950BossRandom rng){
            List<Player> roles=new ArrayList<>();Player d=top(damage,alive),b=top(blue,alive);
            if(d!=null)roles.add(d);if(tank!=null&&alive.contains(tank))roles.add(tank);if(b!=null)roles.add(b);
            return roles.isEmpty()?(alive.isEmpty()?null:alive.get(rng.between(0,alive.size()-1))):roles.get(rng.between(0,roles.size()-1));
        }
    }
    // A denominator of 22 preserves the two half-slots without floating-point rounding.
    static final int[][] MAIN={
        {28264,20,33,40,53,2},{15271,105,165,125,185,2},{47315,3,9,8,12,2},
        {5304,4,7,6,9,2},{5304,6,10,8,12,2},{57174,23,33,29,41,1},
        {1748,55,85,75,115,2},{9245,40,75,60,95,2},{1514,105,160,135,190,2},
        {58255,26,36,33,48,1},{31867,50,50,50,50,2},{28547,1,1,1,1,2}
    };
    static Item main(boolean hard,Player p,Native950BossLoot.Kit kit){int roll=kit.random().between(0,21);for(int[] row:MAIN){if(roll<row[5]){int id=row[0];if(id==28547){for(int fragment=28547;fragment<=28549;fragment++)if(!kit.owns(p,fragment)){id=fragment;break;}}return new Item(id,kit.random().between(row[hard?3:1],row[hard?4:2]));}roll-=row[5];}throw new IllegalStateException("Vorago main weights");}
    static int threshold(Player p){return 1+(int)Math.min(9L,((long)Native950BossKillCount.kills(p,"vorago")+Native950BossKillCount.hardModeKills(p,"vorago"))/1000L);}
    static boolean hasVitalis(Player p){return Native950BossPets.owned(p,34184)||Native950BossPets.hasToken(p,28626);}
    static void allocate(Native950BVoragoEncounter e,Native950BossLoot.Kit kit){
        List<Player> alive=e.players();if(alive.isEmpty())return;
        if(e.roles.size()!=5)throw new IllegalStateException("Vorago requires five completed phase roles, found "+e.roles.size());
        List<Player> winners=new ArrayList<>();for(Roles roles:e.roles)winners.add(roles.choose(alive,kit.random()));
        Set<Player> recipients=new LinkedHashSet<>(winners),petDelivered=new HashSet<>(),bombiDelivered=new HashSet<>();boolean weapon=false;
        int[][] normal={{3111,5985},{3113,5985},{3112,5984},{3111,5983},{3113,5983}};
        int[][] hard={{3092,5985},{3094,5985},{3093,5984},{3092,5983},{3094,5983}};
        for(int i=0;i<5;i++){
            Player p=winners.get(i);if(p==null)continue;int[] spot=(e.hard()?hard:normal)[i];WorldTile tile=e.tile(spot[0],spot[1]);List<Item> items=new ArrayList<>();
            if(kit.random().between(0,4)<4)items.add(new Item(28627,2));
            int unique=kit.random().between(0,e.hard()?199:399);
            if(!weapon&&unique<2){items.add(new Item(unique==0?28617:28621));weapon=true;}else items.add(main(e.hard(),p,kit));
            if(kit.random().between(0,499)==0)items.add(new Item(63101));
            int charm=kit.random().between(0,9999);int[] weights={790,395,6320,158},ids={12158,12159,12160,12163};for(int c=0;c<4;c++){if(charm<weights[c]){items.add(new Item(ids[c],5+Native950PotionBuffs.extraCharms(p)));break;}charm-=weights[c];}
            kit.dropAt(p,tile,items);
            int petRoll=kit.random().between(1,e.hard()?2500:5000);
            if(petRoll<=threshold(p)){
                Player recipient=p;
                if(hasVitalis(p)||petDelivered.contains(p)){List<Player> eligible=new ArrayList<>();for(Player q:recipients)if(!hasVitalis(q)&&!petDelivered.contains(q)&&petRoll<=threshold(q))eligible.add(q);recipient=eligible.isEmpty()?null:eligible.get(kit.random().between(0,eligible.size()-1));}
                if(recipient!=null){kit.dropAt(recipient,tile,Collections.singletonList(new Item(28626)));petDelivered.add(recipient);}
            }
            if(e.hard()&&(Native950BVorago.flags(p,2)&63)==63&&!Native950BossPets.owned(p,29840)&&!Native950BossPets.hasToken(p,33716)&&!bombiDelivered.contains(p)&&kit.random().between(0,49)==0){kit.dropAt(p,tile,Collections.singletonList(new Item(33716)));bombiDelivered.add(p);}
        }
        if(e.hard()&&e.mauler!=null){int[] omens={33712,33711,33713,33714,33709,33715};int item=omens[e.rotation];
            // BOSSAUTH vorago: Hard mode "Outfit of Omens" - "Unlocking a piece triggers the message Congratulations, you have unlocked [piece]
            // customisation override." (#A6F9FD); only "if not already unlocked". The first pass sent an invented line on every kill.
            String[] pieces={"Omens Torso","Omens Helm","Omens Legs","Omens Boots","Maul of Omens","Omens Gloves"};
            if(!kit.owns(e.mauler,item)){Native950BossRecords.recordDrop(e.mauler,17182,item,1);e.mauler.sendMessage("<col=a6f9fd>Congratulations, you have unlocked "+pieces[e.rotation]+" customisation override.");}}
    }
    private Native950BVoragoRewards(){}
}
