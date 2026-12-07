package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import io.netty.channel.Channel;
import java.security.MessageDigest;
import java.util.Arrays;

/** Wiki Wood spirits: extra logs without XP, including paired-log porter charges and chainaxe resource mode. */
public final class Native950WoodcuttingSpirits {
    private static final int[] LOGS={1511,1521,1519,6333,1517,40285,6332,1515,1513,29556,58250};
    private static final int[] SPIRITS={54915,54916,54917,54918,54919,54920,54921,54922,54923,54924,58255};
    private static final String[] NAMES={"Wood spirit","Oak wood spirit","Willow wood spirit","Teak wood spirit","Maple wood spirit","Acadia wood spirit","Mahogany wood spirit","Yew wood spirit","Magic wood spirit","Elder wood spirit","Eternal magic wood spirit"};
    private static final String[] PINS={"0357a6e61eac106fce83754a6d953fce3f4c67325f9b43176452d82a93a9733c","412fd7dc898ec488befb5bc0fc399bce8d538e9482e94fd5e556e46b089c980f","4ff4c178561f127c0e406d053539a03d9c605101c8c0bcaf6e222495d906ffd2","37ef6ba02fb00493cce5e440e61aa56d1985740bf276494ff99e65907360206a","de30bce98b9640a973aea866f937133c99eca1145b841b0a94559699de80f6a9","ea80040342e776a4883f57c51861f241444932a7fa3be4922ef0a1029c5f42f6","1ebf31b8269a27f00fb6650d48d2809e7c0174dfed347c09957f8000fc5a060e","a1ab68edcb71c64db789b5becc33d59a758e82b6b3922e397c29d3931ec4acf2","839aaed309e125889719ef4406efbbbccc638c628576414a2cb7f46ebc8e3913","05a59cd1418810ca16fece9002782af2e893a7deebedfae4eb649aa41109b669","4e4c7762b1c99532c28c30d4c15f31d42a1ce87ca6fc75aded2a23ab606f2c2b"};
    private static Object verified;
    private Native950WoodcuttingSpirits(){ }
    public static int spirit(int log){for(int i=0;i<LOGS.length;i++)if(LOGS[i]==log)return SPIRITS[i];return -1;}
    private static boolean live(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&p.getNextWorldTile()==null&&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&Native950Skilling.containers(p)!=null;}
    private static int slot(Player p,int spirit){
        if(spirit<0)return -1;for(int slot=0;slot<28;slot++){Item i=p.getInventory().getItem(slot);if(i!=null&&i.getId()==spirit&&i.getAmount()>0&&Native950ItemState.capture(i).isEmpty())return slot;}return -1;
    }
    private static Item[] output(int log,int amount){
        if(amount==0)return new Item[0];if(Native950CacheItems.definition(log).isStackable())return new Item[]{new Item(log,amount)};
        Item[] out=new Item[amount];for(int i=0;i<amount;i++)out[i]=new Item(log);return out;
    }
    private static boolean bankRoom(Player p,int log,int amount){
        if(p.getBank()==null||p.getBank().bankTabs==null||p.getBank().bankTabs.length!=1||p.getBank().bankTabs[0]==null)return false;
        Item old=p.getBank().getItem(log);return old==null?p.getBank().hasBankSpace():(long)old.getAmount()+amount<=Integer.MAX_VALUE;
    }
    private static final class Plan {
        final Native950GracePorter.Quote grace;
        final Player p;final Native950Containers containers;final Native950GatheringDwarvenTools.Claim chain;
        final int log,base,spirit,slot,used,inventoryUsed,total,banked,porterCost,tier;final Item[] kept;final Native950WoodcuttingBox.Debit boxDebit;
        final Native950Containers.EquipmentChange change;final Object controller,action;final Channel channel;final WorldTile tile;
        final byte[] porter;final Item[][] tabs;final Item[] bankArray;final Item oldBank;final int oldAmount;final boolean evil,juju;final Native950WoodcuttingJuju.Offer jujuOffer;
        Plan(Player p,int log,int sourceLog,int base,int slot,int used,Native950GatheringDwarvenTools.Claim chain,Native950WoodcuttingJuju.Offer jujuOffer){
            this.jujuOffer=jujuOffer;this.p=p;this.log=log;this.base=base;this.chain=chain;this.slot=slot;this.used=used;spirit=spirit(sourceLog);total=base+used;inventoryUsed=slot<0?0:Math.min(used,p.getInventory().getItem(slot).getAmount());boxDebit=used>inventoryUsed?Native950WoodcuttingBox.debit(p,spirit,used-inventoryUsed):null;
            containers=Native950Skilling.containers(p);controller=p.getControlerManager().getControler();action=p.getActionManager().getAction();channel=p.getRealChannel();tile=new WorldTile(p);
            porter=Native950FeatureState.stored(p).get(Native950DivinationPorter.TAG);int[] state=Native950DivinationPorter.state(p);tier=state[0];
            evil=Native950DndEvilTree.hasBuff(p)&&bankRoom(p,log,total);juju=jujuOffer.banking&&bankRoom(p,log,total);
            grace=Native950GracePorter.quote(p);
            int primaries=evil||juju?base:"Woodcutting".equals(Native950DivinationPorter.category(log))?Math.min(base,grace==null?state[1]:grace.charges):0;
            int bank=primaries+Math.min(primaries,used);if(bank>0&&!bankRoom(p,log,bank)){bank=0;primaries=0;}
            banked=bank;porterCost=evil||juju?0:primaries;kept=output(log,total-banked);
            tabs=banked>0?p.getBank().bankTabs:null;bankArray=banked>0?tabs[0]:null;oldBank=banked>0?p.getBank().getItem(log):null;oldAmount=oldBank==null?0:oldBank.getAmount();
            change=chain!=null?chain.combined(kept,slot,spirit,inventoryUsed):inventoryUsed>0?containers.prepareItemExchange(new int[]{slot},new int[]{spirit},new int[]{inventoryUsed},kept)
                    :kept.length==0?containers.prepareStateCheck():containers.prepareItemExchange(new int[0],new int[0],new int[0],kept);
        }
        boolean possible(){return (used==inventoryUsed||boxDebit!=null)&&change!=null&&change.result.moved>0;}
        boolean current(){
            return (grace==null||grace.current())&&jujuOffer.current()&&live(p)&&Native950Skilling.containers(p)==containers&&p.getControlerManager().getControler()==controller&&p.getActionManager().getAction()==action
                    &&(boxDebit==null||boxDebit.current())&&p.getRealChannel()==channel&&tile.matches(p)&&Arrays.equals(porter,Native950FeatureState.stored(p).get(Native950DivinationPorter.TAG))
                    &&(banked==0||p.getBank().bankTabs==tabs&&tabs[0]==bankArray&&p.getBank().getItem(log)==oldBank&&(oldBank==null||oldBank.getAmount()==oldAmount)
                    &&bankRoom(p,log,banked)&&(!evil||Native950DndEvilTree.hasBuff(p)));
        }
        boolean commit(){
            Native950DivinationCacheBoost.Offer boost=Native950DivinationCacheBoost.prepare(p,porterCost,true);
            if(porterCost>0&&grace!=null)grace.debit(change,boost.cost(porterCost));
            if(!possible()||!current()||!p.getControlerManager().canAddInventoryItem(log,total))return false;
            if(chain==null){if(inventoryUsed>0&&!p.getControlerManager().canDeleteInventoryItem(spirit,inventoryUsed))return false;if(!current()||!boost.current(p,porterCost)||change.commit().moved==0)return false;}
            else if(!chain.commitCombined(change,kept,spirit,inventoryUsed,()->current()&&boost.current(p,porterCost)))return false;
            if(boxDebit!=null)boxDebit.apply();
            if(banked>0){
                // No callback occurs between committing custody and the already validated bank addition.
                p.getBank().addItem(new Item(log,banked),false);
                if(p.getBank().getItem(log)==null||p.getBank().getItem(log).getAmount()!=oldAmount+banked)throw new IllegalStateException("Committed wood spirit bank output missing");
                if(chain!=null)chain.banked=banked;
                if(porterCost>0){boost.complete(p,porterCost);if(grace!=null)grace.publish();else{int remaining=Native950DivinationPorter.charges(p)-boost.cost(porterCost);Native950DivinationPorter.save(p,tier,remaining);if(remaining==0)Native950DivinationPorter.expire(p,tier);}}
                else if(evil)p.sendMessage("Your logs are magically escorted to your bank.",true);
            }
            jujuOffer.complete();p.getInventory().refresh();return true;
        }
    }
    private static Plan plan(Player p,int log,int sourceLog,int base,Native950GatheringDwarvenTools.Claim chain,boolean roll){
        if(!live(p)||log<=0||base<1||base>14||chain!=null&&chain.mode!=Native950GatheringDwarvenTools.RESOURCE)return null;
        int spirit=spirit(sourceLog),slot=slot(p,spirit),available=(int)Math.min(base,(slot<0?0L:p.getInventory().getItem(slot).getAmount())+(long)Native950WoodcuttingBox.spiritCount(p,spirit));
        if(available>0)verify();
        Native950WoodcuttingJuju.Offer offer=Native950WoodcuttingJuju.prepare(p,sourceLog>0?base:0,roll);
        for(int used=available;used>=0;used--){Plan plan=new Plan(p,log,sourceLog,base,slot,used,chain,offer);if(plan.possible())return plan;}
        return null;
    }
    public static boolean canReceive(Player p,int log,int base,Native950GatheringDwarvenTools.Claim chain){return plan(p,log,log,base,chain,false)!=null;}
    public static int receive(Player p,int log,int base,Native950GatheringDwarvenTools.Claim chain){return receive(p,log,log,base,chain);}
    public static int receive(Player p,int log,int sourceLog,int base,Native950GatheringDwarvenTools.Claim chain){Plan plan=plan(p,log,sourceLog,base,chain,true);return plan!=null&&plan.commit()?plan.total:-1;}
    static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Wood spirits require paired cache");
        try{for(int i=0;i<SPIRITS.length;i++){
            byte[] raw=Cache.STORE.getIndexes()[19].getFile(SPIRITS[i]>>>8,SPIRITS[i]&255);StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
            ItemDefinitions d=ItemDefinitions.getItemDefinitions(SPIRITS[i]);if(!PINS[i].equals(hash.toString())||!NAMES[i].equals(d.name)||!d.isStackable())throw new IllegalStateException("Changed wood spirit "+SPIRITS[i]);
        }verified=Cache.STORE;}catch(RuntimeException e){throw e;}catch(Exception e){throw new IllegalStateException("Wood spirit cache",e);}
    }
}
