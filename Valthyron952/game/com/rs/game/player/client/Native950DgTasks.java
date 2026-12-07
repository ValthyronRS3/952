package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.utils.Utils;
import java.util.Arrays;

/** Earned Daemonheim tasks551..597. Unimplemented task events remain incomplete. */
final class Native950DgTasks {
    static final int TAG=213,EASY=0,MEDIUM=1,HARD=2,ELITE=3,FIRST=551,COUNT=47,BYTES=1+COUNT*2;
    static final int[] FULL=new int[COUNT];
    static {Arrays.fill(FULL,1);int[][] multiple={{551,31},{571,3},{576,15},{577,3},{579,3},{588,3},{590,15},{591,31},{592,1023},{593,7},{594,3},{596,3}};for(int[] r:multiple)FULL[r[0]-FIRST]=r[1];}
    private Native950DgTasks(){}
    private static int override(){String v=System.getProperty("native950.dungeoneering.tasks","");return "elite".equalsIgnoreCase(v)?ELITE:"hard".equalsIgnoreCase(v)?HARD:"medium".equalsIgnoreCase(v)?MEDIUM:"easy".equalsIgnoreCase(v)?EASY:-1;}
    static boolean validSaved(byte[] b){if(b==null||b.length!=BYTES||b[0]!=1)return false;for(int i=0;i<COUNT;i++)if((value(b,i)&~FULL[i])!=0)return false;return true;}
    static int value(byte[] b,int i){return (b[1+i*2]&255)<<8|b[2+i*2]&255;}
    static byte[] bytes(Player p){return p==null?null:Native950FeatureState.stored(p).get(TAG);}
    static int progress(Player p,int task){byte[] b=bytes(p);return task>=FIRST&&task<FIRST+COUNT&&validSaved(b)?value(b,task-FIRST):0;}
    static boolean done(Player p,int task){return task>=FIRST&&task<FIRST+COUNT&&progress(p,task)==FULL[task-FIRST];}
    static boolean complete(Player p,int set){if(p==null||set<EASY||set>ELITE)return false;if(override()>=set)return true;int[] bounds={551,567,580,592,598};for(int task=bounds[set];task<bounds[set+1];task++)if(!done(p,task))return false;return true;}
    static boolean easyComplete(Player p){return complete(p,EASY);}static boolean mediumComplete(Player p){return complete(p,MEDIUM);}
    static boolean hardComplete(Player p){return complete(p,HARD);}static boolean eliteComplete(Player p){return complete(p,ELITE);}
    static int completedTasks(Player p){int n=0;for(int task=FIRST;task<FIRST+COUNT;task++)if(done(p,task))n++;return n;}
    static boolean prepare(Player p){byte[] b=bytes(p);if(b!=null)return validSaved(b);byte[] empty=new byte[BYTES];empty[0]=1;
        try{Native950FeatureState next=Native950FeatureState.stored(p).with(TAG,empty);if(!Native950FarmingPlanterPurchase.saveFits(p,next,TAG))return false;next.commit(p);return true;}catch(RuntimeException full){return false;}}
    static void mark(Player p,int task,int steps){if(p==null||!p.isNative950()||!p.isActive()||p.hasFinished()||task<FIRST||task>=FIRST+COUNT||steps<=0||(steps&~FULL[task-FIRST])!=0||!prepare(p))return;
        byte[] before=bytes(p),next=before.clone();int i=task-FIRST,old=value(before,i),after=old|steps;if(old==after)return;next[1+2*i]=(byte)(after>>>8);next[2+2*i]=(byte)after;
        try{Native950FeatureState state=Native950FeatureState.stored(p).with(TAG,next);if(!Native950FarmingPlanterPurchase.saveFits(p,state,TAG))return;state.commit(p);publish(p);}catch(RuntimeException full){return;}
    }
    static void verify(){Native950QuestPinFile.verify("/native950/dg-task-bindings-950.properties");}
    static void publish(Player p){if(p==null||!p.isNative950()||p.getRealChannel()==null||!p.getRealChannel().isActive()||!Cache.isFlatReadOnly())return;verify();
        byte[] b=bytes(p);boolean valid=validSaved(b);for(int i=0;i<COUNT;i++)Native950ArchaeologyUi.varbit(p,20482+i,valid?value(b,i):0);}
    static boolean inDungeon(Player p){Native950Dungeoneering.Run r=p==null?null:Native950Dungeoneering.run(p);return r!=null&&r.generated!=null&&!r.generated.ended&&!p.isDead()&&!p.hasFinished()&&Native950DgBinds.costContext(p);}
    /** Only a completed genuine generated floor can award these task events. */
    static void completedFloor(Player p,Native950Dungeoneering.Run r,int deaths){if(r==null||r.generated==null||!r.bossDefeated)return;
        if(p.isATypeOfIronman()){if(r.size==Native950DungeoneeringRewards.MEDIUM&&r.complexity==Native950DungeoneeringRewards.COMPLEXITY_HIGH)mark(p,552,1);}
        else if(r.partySize>1)mark(p,552,1);
        if(r.partySize!=1)return;mark(p,554,1);if(deaths==0)mark(p,562,1);
        if(r.floor>=12&&r.floor<=17||r.floor>=30&&r.floor<=35)mark(p,555,1);
        if(r.floor>=18&&r.floor<=29)mark(p,567,1);if(r.floor>=36&&r.floor<=47)mark(p,580,1);
        long elapsed=Utils.currentTimeMillis()-r.taskStartMillis;if(r.complexity==Native950DungeoneeringRewards.COMPLEXITY_HIGH&&elapsed>=0&&elapsed<360000)mark(p,569,1);
    }
    static void bossDefeated(Player p,Native950Dungeoneering.Run r){if(r!=null&&r.generated!=null&&r.floor==1&&r.partySize==1&&r.bossDefeated)mark(p,559,1);}
    static void switched(Player p,Native950DgRewardState state,int set){if(!inDungeon(p))return;Native950Dungeoneering.Run r=Native950Dungeoneering.run(p);
        int count=0;for(int id:state.pool)if(id>0)count++;int[] loadout=loadout(state,set);if(count>=2&&r.taskLastLoadout>=0&&(r.taskLastLoadout!=set||!Arrays.equals(r.taskLastBindings,loadout)))mark(p,557,1);
        r.taskLastLoadout=set;r.taskLastBindings=loadout;}
    static int[] loadout(Native950DgRewardState state,int set){int[] ids=new int[state.sets[set].length];for(int i=0;i<ids.length;i++)ids[i]=state.sets[set][i]<0?0:state.pool[state.sets[set][i]];return ids;}
    static void boundAtStart(Player p){Native950Dungeoneering.Run r=Native950Dungeoneering.run(p);if(r==null)return;Native950DgRewardState s=Native950DgRewardState.read(p);
        r.taskLastLoadout=s.selected;r.taskLastBindings=loadout(s,s.selected);
        if(r.partySize==1&&Native950DgBinds.ammoCap(p)>=225)for(int i=0;i<s.ammo.length;i++)if(s.ammo[i]>0&&s.amount[i]>=225&&Native950DgBinds.held(p,s.ammo[i])>=225)r.taskAmmo225=true;}
    /** Checklist bits are earned by committed production, never by possession. */
    static void produced(Player p,int id){if(!inDungeon(p))return;
        int[][] pieces={{16691,17041,16735,61247},{17239,16713,17173,17217,61291},{16669,16647,17319,27871,16845,27724,61269},{16273,17195,17151,61225},{16339,17297,16911,61203}};
        for(int slot=0;slot<pieces.length;slot++)for(int item:pieces[slot])if(id==item){mark(p,551,1<<slot);return;}
        if(id==17668)mark(p,594,1);else if(id==16709)mark(p,594,2);
        else if(id==17486)mark(p,593,1);else if(id==27955)mark(p,593,2);
    }
    static void cooked(Player p,int id){if(inDungeon(p)&&id>=18159&&id<=18177&&(id-18159)%2==0)mark(p,592,1<<((id-18159)/2));}
    static int ordinaryId(Item item){if(item==null||item.getAmount()!=1)return -1;Native950DgRewardData.Binding b=Native950DgRewardData.BOUND.get(item.getId());return b==null?item.getId():b.item;}
    static boolean fashion(Player p){int[] slots={Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_HANDS,Equipment.SLOT_FEET};
        int[][] families={{16691,17239,16669,16273,16339},{17041,17173,17319,17195,17297},{16735,17217,16845,17151,16911}};
        for(int family=0;family<families.length;family++){boolean all=true;for(int i=0;i<slots.length;i++){int id=ordinaryId(p.getEquipment().getItem(slots[i]));if(id!=families[family][i]&&!(family==0&&(i==1&&id==16713||i==2&&id==16647)))all=false;}if(all)return true;}return false;}
    static int wornBoundCount(Player p){int n=0;boolean main=false,offWeapon=false;for(int slot=0;slot<p.getEquipment().getItems().getItems().length;slot++){Item item=p.getEquipment().getItem(slot);if(item==null||item.getAmount()!=1)continue;Native950DgRewardData.Binding b=Native950DgRewardData.BOUND.get(item.getId());if(b==null||b.ammo)continue;
        Native950DgRewardState state=Native950DgRewardState.read(p);boolean owned=false;for(int id:state.pool)if(id==item.getId())owned=true;if(!owned)continue;
        Native950EquipmentTypes.Type type=Native950EquipmentTypes.resolve(item.getId());if(type==null||type.slot!=slot)continue;
        n++;if(slot==Equipment.SLOT_WEAPON)main=true;if(slot==Equipment.SLOT_SHIELD)offWeapon=!Native950CacheItems.definition(item.getId()).isShield();}
        return n-(main&&offWeapon?1:0);}
    static void tick(Player p){if(!inDungeon(p)||!Native950QuestExchange.ready(p))return;Native950Dungeoneering.Run r=Native950Dungeoneering.run(p);
        if(!r.taskCoinsPaid){if(r.taskStartingCoins==0)r.taskCoinsPaid=true;else Native950QuestExchange.exchange(p,new Item[0],new Item[]{new Item(Native950DgStart.RUSTY_COINS,r.taskStartingCoins)},()->r.taskCoinsPaid?1:0,
            ()->Native950Dungeoneering.run(p)==r&&inDungeon(p)&&!r.taskCoinsPaid,()->r.taskCoinsPaid=true);}
        if(ordinaryId(p.getEquipment().getItem(Equipment.SLOT_SHIELD))==27955)mark(p,593,4);
        if(r.taskAmmo225)mark(p,581,1);if(fashion(p))mark(p,563,1);if(p.getSkills().getLevelForXp(com.rs.game.player.Skills.DUNGEONEERING)>=90&&wornBoundCount(p)>=4)mark(p,595,1);
    }
}
