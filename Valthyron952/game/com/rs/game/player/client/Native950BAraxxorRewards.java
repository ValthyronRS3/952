package com.rs.game.player.client;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import java.util.*;

/** Current Araxxi corpse table: guaranteed, food, one of17 equal main rolls and independent uniques. */
final class Native950BAraxxorRewards {
    static final String KEY="araxxor";
    static final String[] PETS={"Dave","Steve","Pete","Gavin","Lana","Bill","Barry","Mallory"};
    static final int[] LOG={31748,31749,31750,31751,31752,31753,33809,33810};
    static final List<int[]> MAIN=new ArrayList<>();
    static {for(Map<String,String> r:Native950BossDataTable.load(KEY,"coffer.tsv"))MAIN.add(new int[]{Integer.parseInt(r.get("itemId")),Integer.parseInt(r.get("low")),Integer.parseInt(r.get("high"))});if(MAIN.size()!=17)throw new IllegalStateException("Araxxi main table needs17 equal slots");}
    static void verify(){Native950QuestPinFile.verify(Native950BossDataTable.path(KEY,"pins.properties"));}
    static List<Item> roll(Native950BAraxxorEncounter e,Player p,Native950BossLoot.Kit kit){
        Native950BossRandom rng=kit.random();List<Item> out=new ArrayList<>();
        double guaranteed=rng.unit(),pheromone=1D/Math.max(1D,50-Math.min(300,e.rage())/20D);
        if(guaranteed<pheromone)out.add(new Item(33870));
        else if(guaranteed<pheromone+1D/18D){int fragment=28547;while(fragment<28549&&kit.owns(p,fragment))fragment++;out.add(new Item(fragment));}
        else out.add(new Item(31737,rng.between(70,90)));
        if(rng.chance(1D/128D))out.add(new Item(18778));
        int food=rng.between(0,14);if(food<5)out.add(new Item(23351,rng.between(9,15)));else if(food<10)out.add(new Item(23399,rng.between(2,5)));else if(food==14&&p.getSkills().getLevelForXp(Skills.HERBLORE)>=90)out.add(new Item(23531,rng.between(2,5)));else out.add(new Item(15272,rng.between(8,11)));
        int choice=rng.between(0,16);int[] row=MAIN.get(choice);out.add(new Item(row[0],rng.between(row[1],row[2])));if(choice==1)out.add(new Item(5298,6));if(choice==5)out.add(new Item(44812,20));
        if(rng.chance(1D/(e.duo()?70:40)))out.add(new Item(31717+e.path));
        if(rng.chance(1D/(e.duo()?200:120))){int preferred=e.startForm==19457?31722:e.startForm==19462?31723:31724;int item=preferred;int roll=rng.between(0,3);if(roll>=2){int[] others=new int[2];int at=0;for(int id=31722;id<=31724;id++)if(id!=preferred)others[at++]=id;item=others[roll-2];}out.add(new Item(item));}
        int charms=rng.between(0,99);if(charms<94){int item=charms<7?12158:charms<15?12159:charms<55?12160:12163;out.add(new Item(item,rng.between(10,20)));}
        if((bits(p)&63)==63&&(bits(p)&128)==0&&!kit.owns(p,33835)&&rng.chance((1D+Math.min(9,Native950BossKillCount.kills(p,KEY)/200))/500D))out.add(new Item(33835));
        if(rng.chance(1D/500D))out.add(new Item(63041));
        if(Native950PofDrops.araxyteEgg(p)&&rng.chance(1D/Native950PofDrops.ARAXYTE_EGG_DENOMINATOR))out.add(new Item(Native950PofDrops.ARAXYTE_EGG)); // BIG8P2 pof: farm spider perk active -> Araxyte spider egg (unchecked)
        return out;
    }
    static int bits(Player p){byte[] b=Native950BossState.get(p,KEY,14);return b==null||b.length!=1?0:b[0]&255;}
    static boolean grant(Player p,int bit){int previous=bits(p);if((previous&(1<<bit))!=0)return false;if(!Native950BossState.set(p,KEY,14,new byte[]{(byte)(previous|(1<<bit))}))throw new IllegalStateException("Araxyte pet ownership could not be saved");Native950BossRecords.recordDrop(p,19464,LOG[bit],1);p.sendMessage("You have unlocked the pet: "+PETS[bit]+".");return true;}
    /** BOSSAUTH araxxor: Araxyte pet "starts at 1/1,000 ... For every 1% enrage that Araxxi gains, the denominator decreases by 1, to cap at a
     *  drop rate of 1/500" (the enrage from the start of a kill does not count). */
    static int petDenominator(int rage,int startRage){return Math.max(500,1000-Math.max(0,rage-startRage));}
    static boolean rollPet(Native950BAraxxorEncounter e,Player p,int multiplier){if((bits(p)&63)!=0)return false;int denominator=petDenominator(e.rage(),e.baseRage); /* BOSSAUTH araxxor: "For every 1% enrage that Araxxi gains, the denominator decreases by 1" - every gain incl. Araxxi's acid (Araxyte pet) */return e.battle.random().chance(multiplier/(double)denominator)&&grant(p,e.startForm==19457?0:e.startForm==19463?1:2);}
    static void onKill(Native950BAraxxorEncounter e,Player p){if(e.battle.practice())return;int old=bits(p);if((old&63)==0){rollPet(e,p,1);return;}if(e.duo())return;grant(p,e.startForm==19457?0:e.startForm==19463?1:2);if(e.gavin)grant(p,3);if(e.roofHealed>=160000)grant(p,4);if(e.path!=2&&e.araxxiAcid>=100&&e.carriersSpawned>=4)grant(p,5);}
    static void gamble(Native950BAraxxorEncounter e,Player p){if((bits(p)&63)!=0){p.sendMessage("You already have an araxyte pet.");return;}if(Native950BossRewardContainers.contents(p,KEY).isEmpty()){p.sendMessage("There are no rewards left to sacrifice.");return;}if(Native950BossRewardContainers.discard(p,KEY)&&!rollPet(e,p,2))p.sendMessage("You sacrifice the rewards, but no araxyte pet appears.");}
    static void inspectEgg(Player p,int slot){int own=bits(p);if((own&63)!=63){p.sendMessage("Unlock the six araxyte pets before inspecting this egg.");return;}if((own&128)!=0){p.sendMessage("You have already unlocked both araxyte egg pets.");return;}int bit=(own&64)==0?6:7;Native950BossState.Prepared prepared=Native950BossState.prepare(p,KEY,14,new byte[]{(byte)(own|(1<<bit))});if(!Native950Skilling.exchangeSlot(p,slot,33835,1,new Item[0]))return;prepared.next.commit(p);Native950BossRecords.recordDrop(p,19464,LOG[bit],1);p.sendMessage("You have unlocked the pet: "+PETS[bit]+".");}
    private Native950BAraxxorRewards(){}
}
