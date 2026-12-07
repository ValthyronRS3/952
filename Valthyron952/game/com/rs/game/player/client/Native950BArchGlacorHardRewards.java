package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.function.BiFunction;

/** Frozen Vault863/906; durable challenge and reward custody share one full-save-checked commit. */
final class Native950BArchGlacorHardRewards {
    static final String KEY="arch-glacor",VIEW="native950.glacor.vault";
    static final Object BUSY=new Object(),ATTEMPT=new Object();
    static final int FACE=863,INVENTORY=906,META=1,READY=0,OPEN=1,FAILED=2,CLAIMING=3;
    static final Set<Native950BArchGlacorEncounter> USED=Collections.newSetFromMap(new WeakHashMap<Native950BArchGlacorEncounter,Boolean>());
    static final class Meta {
        int status,enrage,lastEnrage,nextIncrease,streak,best,bestStreak;
        Meta(){} Meta(Meta m){status=m.status;enrage=m.enrage;lastEnrage=m.lastEnrage;nextIncrease=m.nextIncrease;streak=m.streak;best=m.best;bestStreak=m.bestStreak;}
    }
    static final class Row {
        final int id,base,weight;final String name;
        Row(Map<String,String> r){id=n(r,"item");base=n(r,"base");weight=n(r,"weight");name=r.get("name");if(id<1||base<1||weight<1)throw new IllegalArgumentException("Invalid hard loot row");}
    }
    static final List<Row> COMMON=new ArrayList<>();static int COMMON_WEIGHT;
    static {for(Map<String,String> row:Native950BossDataTable.load(KEY,"hard-loot.tsv")){Row r=new Row(row);COMMON.add(r);COMMON_WEIGHT+=r.weight;}}
    static int n(Map<String,String> r,String k){return Native950BossDataTable.integer(r,k);}
    static Meta meta(Player p){byte[] data=Native950BossState.get(p,KEY,META);Meta m=new Meta();if(data==null)return m;
        if(data.length!=29||data[0]!=1)throw new IllegalArgumentException("Unrecognised Frozen Vault state");ByteBuffer b=ByteBuffer.wrap(data);b.get();m.status=b.getInt();m.enrage=b.getInt();m.lastEnrage=b.getInt();m.nextIncrease=b.getInt();m.streak=b.getInt();m.best=b.getInt();m.bestStreak=b.getInt();validate(m);return m;}
    static void validate(Meta m){if(m.status<0||m.status>3||m.enrage<0||m.enrage>4000||m.lastEnrage<0||m.lastEnrage>4000||m.nextIncrease<0||m.nextIncrease>20||m.streak<0||m.streak>200||m.best<0||m.best>4000||m.bestStreak<0||m.bestStreak>200)throw new IllegalArgumentException("Invalid Frozen Vault state");}
    static byte[] encode(Meta m){validate(m);return ByteBuffer.allocate(29).put((byte)1).putInt(m.status).putInt(m.enrage).putInt(m.lastEnrage).putInt(m.nextIncrease).putInt(m.streak).putInt(m.best).putInt(m.bestStreak).array();}
    static int enrage(Player p){return meta(p).enrage;}static int streak(Player p){return meta(p).streak;}static int best(Player p){return meta(p).best;}static int bestStreak(Player p){return meta(p).bestStreak;}
    static Native950FeatureState plan(Native950FeatureState base,Meta m,List<Item> loot){return Native950BossState.apply(Native950BossRewardContainers.replaced(base,KEY,loot),KEY,META,encode(m));}
    static boolean fits(Player p,Native950FeatureState next){return Native950FarmingPlanterPurchase.saveFits(p,next,26,40,41,301);}
    static boolean shrinks(Native950FeatureState before,Native950FeatureState after){for(int tag:new int[]{40,41}){byte[] a=before.get(tag),b=after.get(tag);if((b==null?0:b.length)>(a==null?0:a.length))return false;}return true;}
    static List<Item> contents(Player p){return Native950BossRewardContainers.contents(p,KEY);}
    static Native950BArchGlacor module(){return (Native950BArchGlacor)Native950BossRegistry.module(KEY);}
    static boolean live(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&p.getNextWorldTile()==null;}
    static boolean venue(Player p){if(!live(p))return false;Native950BArchGlacorEncounter e=module().encounter(p);return e!=null?e.hard&&e.complete&&e.player==p&&e.present(p):Native950Instances.of(p)==null&&p.getPlane()==0&&(p.withinDistance(Native950BArchGlacor.PORTAL,3)||p.withinDistance(Native950BArchGlacor.CHEST,3));} // BOSSAUTH fronts: or at the Frozen Chest
    static String entryRefusal(Player p){Meta m=meta(p);return m.status!=READY?"Claim your Frozen Vault rewards or choose Continue Challenge first.":m.streak>=200?"Your maximum killstreak must be claimed first.":null;}
    /** Selecting a new starting enrage cannot alter an existing streak or pending reward decision. */
    static boolean select(Player p,int value){if(value<0||value>4000||!live(p)||Native950Instances.of(p)!=null||p.getTemporaryAttributtes().containsKey(BUSY)||Native950BossState.getInt(p,KEY,0,1)!=1)return false;
        Meta m=meta(p);if(m.status!=READY||m.streak!=0||!contents(p).isEmpty())return false;m.enrage=value;try{Native950FeatureState next=plan(Native950FeatureState.stored(p),m,Collections.emptyList());if(!fits(p,next))return false;next.commit(p);refresh(p);return true;}catch(IllegalArgumentException full){return false;}}
    static List<Item> merge(List<Item> a,List<Item> b){TreeMap<Integer,Integer> rows=new TreeMap<>();for(List<Item> list:Arrays.asList(a,b))for(Item i:list){long value=(long)rows.getOrDefault(i.getId(),0)+i.getAmount();if(value>Integer.MAX_VALUE)throw new IllegalArgumentException("Frozen Vault stack limit");rows.put(i.getId(),(int)value);}if(rows.size()>64)throw new IllegalArgumentException("Frozen Vault item limit");List<Item> out=new ArrayList<>();for(Map.Entry<Integer,Integer> r:rows.entrySet())out.add(new Item(r.getKey(),r.getValue()));return out;}
    /** Wiki player-derived equation after July2025. It is not presented as a confirmed server formula. */
    static double uniqueChance(int enrage,int totalKills){if(enrage<0||enrage>4000||totalKills<1||totalKills>200)throw new IllegalArgumentException("Invalid reward roll");return (1500D+15D*enrage+25D*totalKills)/1000000D;}
    static int quantity(int base,int totalKills){if(base<1||totalKills<1||totalKills>200)throw new IllegalArgumentException("Invalid quantity");return (int)Math.min(Integer.MAX_VALUE,(long)base*(10+totalKills-1)/10);}
    static Item primary(int enrage,int totalKills,Native950BossRandom rng){double sample=rng.unit(),unique=uniqueChance(enrage,totalKills);if(sample<unique){int roll=rng.between(0,99);return new Item(roll<24?52020:roll<62?52115:52021);}
        if(sample<unique+.01)return new Item(52019,2+totalKills/5);int roll=rng.between(0,COMMON_WEIGHT-1);for(Row row:COMMON){if(roll<row.weight)return new Item(row.id,quantity(row.base,totalKills));roll-=row.weight;}throw new IllegalStateException("Frozen Vault weights");}
    static Native950FeatureState logPlan(Player p,Native950FeatureState state,List<Item> rewards){Native950BossRecords.State log=Native950BossRecords.decode(state.get(26));for(Item item:rewards)for(int id:Native950BossRecords.items(4493))if(id==item.getId())log.items.put(id,(int)Math.min(Integer.MAX_VALUE,(long)log.items.getOrDefault(id,0)+item.getAmount()));return state.with(26,Native950BossRecords.encode(log));}
    /** Only an actual completed owned hard attempt can mint a one-use saved reward. */
    static boolean won(Native950BArchGlacorEncounter e,Native950BossLoot.Kit kit,BiFunction<Native950FeatureState,Integer,Native950FeatureState> achievementPlan){
        if(e==null||kit==null||!e.hard||!e.complete||e.battle.practice()||e.battle.closed()||e.battle.state(Object.class)!=e||e.boss==null||!e.boss.isDead()||e.fight==null||e.battle.fight(e.boss)!=e.fight||e.fight.encounter()!=e||Native950AchievementImpact.failed(e.fight)||USED.contains(e))return false;
        Player p=e.player;if(p==null||!e.present(p)||e.invalid.contains(p)||e.entrants.get(p)!=p.getRealChannel()||!kit.ranking().containsKey(p)||p.getTemporaryAttributtes().containsKey(BUSY))return false;
        Meta old=meta(p);if(old.status!=READY||old.streak>=200||old.enrage!=e.enrage)return false;USED.add(e);p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{Native950FeatureState before=Native950FeatureState.stored(p);Meta m=new Meta(old);m.status=OPEN;m.streak++;m.lastEnrage=e.enrage;m.best=Math.max(m.best,e.enrage);m.bestStreak=Math.max(m.bestStreak,m.streak);m.nextIncrease=m.streak==200?0:kit.random().between(5,20);
            List<Item> reward=Arrays.asList(primary(e.enrage,m.streak,kit.random()),new Item(51809,kit.random().between(100,160)));
            Native950FeatureState next=logPlan(p,plan(before,m,merge(contents(p),reward)),reward);if(achievementPlan!=null)next=achievementPlan.apply(next,m.streak);
            if(Native950FeatureState.stored(p)!=before||!e.present(p)||e.entrants.get(p)!=p.getRealChannel()||!fits(p,next))throw new IllegalArgumentException("Complete character checkpoint is full");next.commit(p);Native950BossRecords.publish(p,p.getRealChannel());Native950AchievementEvents.publish(p);refresh(p);
            List<Item> extra=new ArrayList<>();Native950BossRandom rng=kit.random();int kills=Native950BossKillCount.kills(p,KEY)+Native950BossKillCount.hardModeKills(p,KEY);
            if(!Native950BossPets.owned(p,45609)&&!Native950BossPets.hasToken(p,52120))for(int i=0;i<3;i++)if(rng.chance(Native950BossPets.chanceWithThreshold(kills,0,1000,500))){extra.add(new Item(52120));break;}
            if(rng.chance(.01))extra.add(new Item(53278));if(rng.chance(1D/500))extra.add(new Item(63098));
            // Wiki lists three effigy rolls in the HM tertiary table; they are not streak-multiplied.
            for(int i=0;i<3;i++)if(rng.chance(Native950BKerapacMechanics.effigyChance(Native950BKerapacRewards.effigies(p)+count(extra,18778),256)))extra.add(new Item(18778));
            if(!extra.isEmpty())kit.dropAt(p,new WorldTile(p),extra);
            if(m.streak==200)p.sendMessage("You have reached the maximum killstreak of 200. Claim your Frozen Vault rewards.");return true;
        }catch(IllegalArgumentException full){p.sendMessage("Your Frozen Vault reward and achievement progress could not fit in your character's saved storage. Existing rewards are preserved.");return false;}finally{p.getTemporaryAttributtes().remove(BUSY);}}
    static int count(List<Item> items,int id){int n=0;for(Item i:items)if(i.getId()==id)n+=i.getAmount();return n;}
    static List<Item> retained(List<Item> items,int streak){List<Item> result=new ArrayList<>();int percent=Math.min(75,Math.max(0,streak)*5);for(Item i:items){int amount=(int)((long)i.getAmount()*percent/100);if(amount>0)result.add(new Item(i.getId(),amount));}return result;}
    static void started(Native950BArchGlacorEncounter e){if(e==null||!e.hard||!e.started||e.battle.practice()||e.complete||e.player==null||module().encounter(e.player)!=e||e.entrants.get(e.player)!=e.player.getRealChannel())return;e.player.getTemporaryAttributtes().put(ATTEMPT,e);}
    static void died(Player p,Native950BArchGlacorEncounter e){if(p==null||e==null||!e.hard||!e.started||e.complete||e.battle.practice()||e.player!=p||USED.contains(e)||p.getTemporaryAttributtes().get(ATTEMPT)!=e||e.entrants.get(p)!=p.getRealChannel()||e.battle.closed()||e.battle.state(Object.class)!=e||e.fight==null||e.fight.encounter()!=e||e.fight.battle()!=e.battle||e.battle.fight(e.boss)!=e.fight)return;Native950BArchGlacorEncounter current=module().encounter(p);if(current!=null&&current!=e)return;Meta m=meta(p);if(m.status!=READY||m.enrage!=e.enrage)return;USED.add(e);List<Item> keep=retained(contents(p),m.streak);m.status=FAILED;m.enrage=0;m.lastEnrage=e.enrage;m.nextIncrease=0;m.streak=0;
        try{Native950FeatureState before=Native950FeatureState.stored(p),next=plan(before,m,keep);if(!fits(p,next)&&!shrinks(before,next))return;next.commit(p);close(p);refresh(p);p.sendMessage("Your killstreak has ended. The Frozen Vault retains the surviving portion of your rewards.");}catch(IllegalArgumentException full){p.sendMessage("Your Frozen Vault could not update its saved challenge state.");}}
    static boolean continueChallenge(Player p){if(!venue(p)||p.getTemporaryAttributtes().containsKey(BUSY))return false;Meta prior=meta(p);if(prior.status!=OPEN||prior.streak>=200)return false;Meta m=new Meta(prior);m.status=READY;m.enrage=Math.min(4000,m.lastEnrage+m.nextIncrease);
        Native950FeatureState next;try{next=plan(Native950FeatureState.stored(p),m,contents(p));if(!fits(p,next))return false;}catch(IllegalArgumentException full){return false;}
        byte[] staged=encode(m);p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);try{next.commit(p);close(p);boolean started;try{started=module().startHard(p,m.enrage);}catch(RuntimeException failed){started=false;}if(started){refresh(p);return true;}
            if(Arrays.equals(staged,Native950BossState.get(p,KEY,META))){Native950FeatureState rollback=Native950BossState.apply(Native950FeatureState.stored(p),KEY,META,encode(prior));if(fits(p,rollback))rollback.commit(p);}refresh(p);return false;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}}
    static final class View {
        final Channel channel;final Object controller;final WorldTile at;final byte[] meta,chest;
        View(Player p){channel=p.getRealChannel();controller=p.getControlerManager().getControler();at=new WorldTile(p);meta=Native950BossState.get(p,KEY,META);chest=Native950FeatureState.stored(p).get(41);}
        boolean current(Player p){return p.getTemporaryAttributtes().get(VIEW)==this&&venue(p)&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&at.matches(p)&&Arrays.equals(meta,Native950BossState.get(p,KEY,META))&&Arrays.equals(chest,Native950FeatureState.stored(p).get(41));}
    }
    static int bankAmount(Player p,int id){for(Item i:p.getBank().bankTabs[0])if(i!=null&&i.getId()==id)return Native950QuestExchange.ordinary(i)?i.getAmount():Integer.MAX_VALUE;return 0;}
    static Native950FeatureState debit(Player p,int item,int amount){List<Item> after=new ArrayList<>();boolean found=false;for(Item i:contents(p))if(i.getId()==item){if(amount<1||amount>i.getAmount())throw new IllegalArgumentException("Invalid Frozen Vault debit");found=true;if(i.getAmount()>amount)after.add(new Item(item,i.getAmount()-amount));}else after.add(i);if(!found)throw new IllegalArgumentException("Missing Frozen Vault stack");return Native950BossRewardContainers.replaced(Native950FeatureState.stored(p),KEY,after);}
    static void claim(Player p){if(!venue(p)||p.getTemporaryAttributtes().containsKey(BUSY))return;Meta m=meta(p);if(m.status==READY&&contents(p).isEmpty())return;
        Channel channel=p.getRealChannel();Object controller=p.getControlerManager().getControler(),view=p.getTemporaryAttributtes().get(VIEW);WorldTile at=new WorldTile(p);p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{m.status=CLAIMING;m.streak=0;m.enrage=0;m.nextIncrease=0;Native950FeatureState phase=plan(Native950FeatureState.stored(p),m,contents(p));if(!fits(p,phase))return;phase.commit(p);
            for(Item item:new ArrayList<>(contents(p))){if(!venue(p)||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||p.getTemporaryAttributtes().get(VIEW)!=view||!at.matches(p))break;int id=item.getId(),amount=item.getAmount();Native950FeatureState next;
                if(id==995){int n=(int)Math.min(amount,Native950MoneyPouch.room(p));if(n>0){next=debit(p,id,n);if(!fits(p,next))break;p.setMoneyPouchValue(Native950MoneyPouch.total(p)+n);next.commit(p);amount-=n;}if(amount==0)continue;}
                ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);int bankId=d.isNoted()?d.certId:id;if(bankId<1)continue;int toBank=(int)Math.min(amount,(long)Integer.MAX_VALUE-bankAmount(p,bankId));Native950Containers c=Native950Skilling.containers(p);if(c==null)break;
                if(toBank>0){next=debit(p,id,toBank);if(!fits(p,next))break;if(c.receiveBankItem(new Item(bankId,toBank)).moved==toBank){next.commit(p);amount-=toBank;}}
                if(amount==0)continue;int output=id;if(!d.isNoted()&&!d.isStackable()&&d.certId>0)output=d.certId;int low=0,high=amount;while(low<high){int mid=(int)(low+((long)high-low+1)/2);if(Native950Skilling.hasSpace(p,output,mid))low=mid;else high=mid-1;}if(low==0)continue;
                final Native950FeatureState before=Native950FeatureState.stored(p),after=debit(p,id,low);if(!fits(p,after))break;
                Native950QuestExchange.exchange(p,new Item[0],new Item[]{new Item(output,low)},()->0L,()->venue(p)&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&p.getTemporaryAttributtes().get(VIEW)==view&&at.matches(p)&&Native950FeatureState.stored(p)==before&&fits(p,after),()->after.commit(p));
            }
            if(contents(p).isEmpty()){m=meta(p);m.status=READY;m.lastEnrage=0;Native950FeatureState next=plan(Native950FeatureState.stored(p),m,Collections.emptyList());if(fits(p,next))next.commit(p);close(p);p.sendMessage("Your Frozen Vault rewards have been claimed.");}
            else{p.sendMessage("Your remaining rewards stay in the vault. Make space and claim them before logging out.");open(p);}refresh(p);
        }catch(IllegalArgumentException invalid){p.sendMessage("Your remaining Frozen Vault rewards have been preserved.");}finally{p.getTemporaryAttributtes().remove(BUSY);}}
    /** Wiki: only leftovers after an actual claim was initiated are lost on logout. */
    static void onLogout(Player p){close(p);p.getTemporaryAttributtes().remove(ATTEMPT);Meta m=meta(p);if(m.status!=CLAIMING)return;m.status=READY;m.enrage=0;m.lastEnrage=0;m.streak=0;m.nextIncrease=0;Native950FeatureState before=Native950FeatureState.stored(p),next=plan(before,m,Collections.emptyList());if(fits(p,next)||shrinks(before,next))next.commit(p);}
    static void verify(){Native950QuestPinFile.verify("/native950/bosses/arch-glacor/hard-reward-pins.properties");for(Row row:COMMON)if(!row.name.equals(ItemDefinitions.getItemDefinitions(row.id).getName()))throw new IllegalStateException("Hard loot identity drift "+row.id);}
    static void bit(Player p,int id,int value){p.getVarsManager().setVarBit(id,value);p.getRealChannel().write(Native950Packets.varbitLarge(id,value));}
    static int displayStreak(Player p){Meta m=meta(p);return Math.max(0,m.streak-(m.status==OPEN?1:0));}
    static void refresh(Player p){if(p==null||p.getRealChannel()==null||!p.getRealChannel().isActive())return;Meta m=meta(p);bit(p,50177,m.best);bit(p,50178,m.best);bit(p,50186,displayStreak(p));bit(p,50146,m.nextIncrease);bit(p,50184,1);Native950BossLairState.set(p,50180,m.status!=READY||!contents(p).isEmpty()?1:0);}
    static void open(Player p){if(!venue(p))return;Meta m=meta(p);if(m.status==READY&&contents(p).isEmpty()){p.sendMessage("The Frozen Vault is empty.");return;}verify();refresh(p);p.getTemporaryAttributtes().put(VIEW,new View(p));p.getRealChannel().write(Native950Packets.openSub(1477,736,FACE,false));p.getInterfaceManager().registerNativeOpen(FACE,1477,736);p.getRealChannel().write(Native950Packets.hideInterface(1477,733,false));
        List<Item> loot=contents(p);int[] ids=new int[loot.size()],amounts=new int[loot.size()];for(int i=0;i<loot.size();i++){ids[i]=loot.get(i).getId();amounts[i]=loot.get(i).getAmount();}p.getRealChannel().write(Native950Packets.inventoryFull(INVENTORY,false,ids,amounts));
        for(int c:new int[]{20,43,45,46,47})p.getRealChannel().write(Native950Packets.hideInterface(FACE,c,true));p.getRealChannel().write(Native950Packets.hideInterface(FACE,36,false));p.getRealChannel().write(Native950Packets.hideInterface(FACE,100,m.status!=OPEN||m.streak>=200));for(int c:new int[]{53,105,114})p.getRealChannel().write(Native950Packets.interfaceEvents(FACE,c,-1,-1,2));
        p.getRealChannel().write(Native950Packets.interfaceText(FACE,15,m.lastEnrage+"%"));p.getRealChannel().write(Native950Packets.interfaceText(FACE,18,Integer.toString(displayStreak(p))));p.getRealChannel().write(Native950Packets.interfaceText(FACE,97,""));p.getRealChannel().write(Native950Packets.runClientScript(16063,(FACE<<16)|41,(FACE<<16)|42));p.getRealChannel().flush();}
    static boolean handleButton(Player p,Native950Actions.InterfaceAction a){if(a==null||a.interfaceId()!=FACE)return false;if(a.option()!=1||a.itemId()!=-1||a.slot()!=-1||p.getTemporaryAttributtes().containsKey(BUSY))return true;Object raw=p.getTemporaryAttributtes().get(VIEW);if(!(raw instanceof View)||p.getInterfaceManager().getInterfaceParentId(FACE)!=((1477<<16)|736))return true;if(!((View)raw).current(p)){close(p);return true;}if(a.componentId()==53)close(p);else if(a.componentId()==105)continueChallenge(p);else if(a.componentId()==114)claim(p);return true;}
    static void close(Player p){p.getTemporaryAttributtes().remove(VIEW);if(p.getRealChannel()!=null&&p.getInterfaceManager().getInterfaceParentId(FACE)==((1477<<16)|736)){p.getRealChannel().write(Native950Packets.closeSub(1477,736));p.getInterfaceManager().unregisterNativeOpen(FACE);p.getRealChannel().write(Native950Packets.hideInterface(1477,733,true));}}
    private Native950BArchGlacorHardRewards(){}
}
