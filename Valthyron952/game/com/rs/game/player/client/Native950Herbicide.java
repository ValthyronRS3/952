package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.ByteBuffer;
import java.util.*;

/** Individual Herbicide choices and its Farmers' Market collector, retaining cleaner tag48 v1 state. */
public final class Native950Herbicide {
    static final int ITEM=19675, VERSION=2, BYTES=25, ALL=(1<<17)-1, UPGRADED=1, COLLECT=2, COST=25000;
    static final String UPGRADE_NAME="Herbicide collector upgrade";
    static final int[] HERBS={199,201,203,205,207,3049,12174,209,14836,211,213,3051,215,2485,217,219,21626};
    static final int[] COMPONENTS={12,161,162,163,164,165,166,167,168,169,170,171,172,173,174,175,176};
    private static Object verified;
    private Native950Herbicide() { }
    static final class State {
        final byte[] before;final int[] legacy=new int[4];int herbs,flags;boolean extended,valid=true;
        State(byte[] raw){before=raw;}
        byte[] encode(){return ByteBuffer.allocate(BYTES).put((byte)VERSION).putInt(legacy[0]).putInt(legacy[1]).putInt(legacy[2]).putInt(legacy[3]).putInt(herbs).putInt(flags).array();}
        boolean unchanged(Player p){return valid&&Arrays.equals(before,Native950FeatureState.stored(p).get(Native950DropCleaners.TAG));}
    }
    static State decode(byte[] raw){
        State s=new State(raw);if(raw==null)return s;
        if(raw.length!=17&&raw.length!=BYTES||raw.length==17&&raw[0]!=1||raw.length==BYTES&&raw[0]!=VERSION){s.valid=false;return s;}
        ByteBuffer b=ByteBuffer.wrap(raw);b.get();for(int i=0;i<4;i++)s.legacy[i]=b.getInt();
        if((s.legacy[0]&~7)!=0||(s.legacy[1]&~7)!=0||(s.legacy[2]&~31)!=0||(s.legacy[3]&~511)!=0){s.valid=false;return s;}
        s.extended=raw.length==BYTES;s.herbs=s.extended?b.getInt():expand(s.legacy[2]);s.flags=s.extended?b.getInt():0;
        s.valid=(s.herbs&~ALL)==0&&(s.flags&~3)==0&&((s.flags&COLLECT)==0||(s.flags&UPGRADED)!=0);return s;
    }
    static State state(Player p){return decode(Native950FeatureState.stored(p).get(Native950DropCleaners.TAG));}
    public static boolean validSaved(byte[] raw){return decode(raw).valid;}
    static int index(int id){for(int i=0;i<HERBS.length;i++)if(HERBS[i]==id)return i;return -1;}
    static int expand(int bands){int mask=0;for(int i=0;i<HERBS.length;i++){Native950DropCleaners.Row row=Native950DropCleaners.row(HERBS[i]);if(row!=null&&(bands&(1<<row.category))!=0)mask|=1<<i;}return mask;}
    private static int bands(int mask){int result=0;for(int band=0;band<5;band++){int section=expand(1<<band);if((mask&section)==section)result|=1<<band;}return result;}
    static boolean upgraded(Player p){State s=state(p);return s.valid&&(s.flags&UPGRADED)!=0;}
    static void save(Player p,State s){if(!s.valid)throw new IllegalStateException("Invalid Herbicide state");s.legacy[2]=bands(s.herbs);Native950FeatureState.put(p,Native950DropCleaners.TAG,s.encode());Native950HerbicideUi.sync(p);}
    /** Writes existing bone/seed/belt state without losing the newer individual herb choices. */
    static boolean saveLegacy(Player p,int[] legacy){
        State s=state(p);if(!s.valid)return true;if(!s.extended)return false;
        System.arraycopy(legacy,0,s.legacy,0,4);save(p,s);return true;
    }
    static boolean selectBands(Player p,int mask){State s=state(p);if(!s.valid)return true;if(!s.extended)return false;s.herbs=expand(mask&31);save(p,s);return true;}
    static boolean select(Player p,int index){
        if(index< -1||index>=HERBS.length)return false;State s=state(p);if(!s.valid)return false;
        s.herbs=index<0?(s.herbs==ALL?0:ALL):s.herbs^(1<<index);save(p,s);return true;
    }
    static boolean toggleCollector(Player p){State s=state(p);if(!s.valid||(s.flags&UPGRADED)==0)return false;s.flags^=COLLECT;save(p,s);return true;}
    static boolean owns(Player p){return Native950DropCleaners.carried(p,Native950DropCleaners.Kind.HERB)||p.getBank()!=null&&p.getBank().getItem(ITEM)!=null;}
    static String upgradeRefusal(Player p){State s=state(p);return !s.valid?"Your saved Herbicide settings are unavailable.":(s.flags&UPGRADED)!=0?"You already own the herbicide collector upgrade.":!owns(p)?"You need to own a herbicide to buy this upgrade.":null;}
    /** Purchase is one exact inventory exchange and bean-pouch debit; controller vetoes precede both. */
    static String buyUpgrade(Player p,Native950PofState farm){return buyUpgrade(p,farm,()->true);}
    static String buyUpgrade(Player p,Native950PofState farm,java.util.function.BooleanSupplier live){
        String reason=upgradeRefusal(p);if(reason!=null)return reason;
        if(!Native950HerbloreBag.live(p)||farm==null||!live.getAsBoolean())return "You cannot buy an upgrade right now.";
        State s=state(p);byte[] farmBefore=farm.encode(),storedFarm=Native950FeatureState.stored(p).get(Native950PofState.TAG);
        int pouch=Math.min(COST,farm.beans),needed=COST-pouch;
        List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();
        for(int slot=0;slot<28&&needed>0;slot++){Item i=p.getInventory().getItem(slot);if(i==null||i.getId()!=Native950PofData.BEANS||!Native950ItemState.capture(i).isEmpty())continue;int n=Math.min(needed,i.getAmount());slots.add(slot);ids.add(i.getId());amounts.add(n);needed-=n;}
        if(needed>0)return "You need "+COST+" beans to buy that.";
        Native950Containers c=Native950Skilling.containers(p);Native950Containers.EquipmentChange change=slots.isEmpty()?c.prepareStateCheck():c.prepareItemExchange(ints(slots),ints(ids),ints(amounts),new Item[0]);
        Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();WorldTile origin=new WorldTile(p);
        for(int n:amounts)if(!p.getControlerManager().canDeleteInventoryItem(Native950PofData.BEANS,n))return "You cannot spend these beans here.";
        if(!Native950HerbloreBag.live(p)||!live.getAsBoolean()||p.getControlerManager().getControler()!=controller||p.getRealChannel()!=channel||!origin.matches(p)
                ||!s.unchanged(p)||!Arrays.equals(farmBefore,farm.encode())||!Arrays.equals(storedFarm,Native950FeatureState.stored(p).get(Native950PofState.TAG))||upgradeRefusal(p)!=null)return "Your upgrade purchase has changed; try again.";
        s.flags|=UPGRADED;Native950FeatureState.stored(p).with(Native950DropCleaners.TAG,s.encode());
        if(change.commit().moved==0)return "Your backpack changed before the upgrade was purchased.";
        farm.beans-=pouch;Native950PofState.save(p,farm);save(p,s);
        return "You buy the herbicide collector upgrade for "+COST+" beans. Enable auto-pickup in its Inspect settings.";
    }
    private static int[] ints(List<Integer> list){int[] out=new int[list.size()];for(int i=0;i<out.length;i++)out[i]=list.get(i);return out;}
    /** Selected cleanable herbs burn; the unlocked enabled collector receives remaining unnoted herbs. */
    static boolean consume(Player p,Item item){
        if(p==null||item==null||item.getAmount()<1||Native950HerbloreBag.index(item.getId())<0||!Native950ItemState.capture(item).isEmpty()
                ||!Native950DropCleaners.carried(p,Native950DropCleaners.Kind.HERB))return false;
        State s=state(p);if(!s.valid)return false;int i=index(item.getId());Native950DropCleaners.Row row=Native950DropCleaners.row(item.getId());
        if(i>=0&&(s.herbs&(1<<i))!=0&&row!=null&&p.getSkills().getLevel(Skills.HERBLORE)>=row.level){
            double xp=row.xp*item.getAmount()*(1+Native950HerbloreBoosts.outfitBonus(p));p.getSkills().addXp(Skills.HERBLORE,xp);
            Native950DgTasks.mark(p,570,1);
            p.sendFilteredMessage("Your herbicide burns the "+row.name.toLowerCase(java.util.Locale.ROOT)+(item.getAmount()>1?" ("+item.getAmount()+")":"")+".");return true;
        }
        if((s.flags&(UPGRADED|COLLECT))!=(UPGRADED|COLLECT))return false;
        Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();WorldTile origin=new WorldTile(p);
        if(!Native950HerbloreBag.receiveHarvest(p,item.getId(),item.getAmount(),new Item[]{item},()->s.unchanged(p)&&origin.matches(p)
                &&controller==p.getControlerManager().getControler()&&channel==p.getRealChannel()
                &&Native950DropCleaners.carried(p,Native950DropCleaners.Kind.HERB)))return false;
        Native950DgTasks.mark(p,570,1);
        p.sendFilteredMessage("Your herbicide collects the "+Native950Production.name(item.getId()).toLowerCase(java.util.Locale.ROOT)+".");return true;
    }
    public static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;Native950QuestPinFile.verify("/native950/herbicide-950.properties");for(int i=0;i<HERBS.length;i++)if((com.rs.cache.loaders.ClientScriptMap.getMap(6512).getIntValue(i)&65535)!=COMPONENTS[i])throw new IllegalStateException("Changed Herbicide checkbox order");verified=Cache.STORE;}
}
