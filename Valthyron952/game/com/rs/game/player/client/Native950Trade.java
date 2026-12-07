package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Current two-screen player trade. Inventory stays owned until one durable bilateral commit. */
public final class Native950Trade {
    private static final Object KEY=new Object();
    private static final Map<Integer,String> BASES=loadBases();
    private static Object verified;
    private final Player player;
    private final Channel channel;
    private final Native950Frames frames;
    private final Runnable beforeOpen,refresh;
    private final Thread owner=Thread.currentThread();
    private Player requested;
    private int requestAge,ticks;
    private boolean retired,advertised,requesting;
    private Deal deal;
    private Pending pending;
    private long openedAt;
    public Native950Trade(Player p,Channel c,Native950Frames f,Runnable closeOtherOwners,Runnable refreshContainers) {
        player=Objects.requireNonNull(p);channel=Objects.requireNonNull(c);frames=Objects.requireNonNull(f);
        beforeOpen=Objects.requireNonNull(closeOtherOwners);refresh=Objects.requireNonNull(refreshContainers);
        if(p.getTemporaryAttributtes().containsKey(KEY))throw new IllegalStateException("Trade owner already attached");
        p.getTemporaryAttributtes().put(KEY,this);
    }
    private static Native950Trade of(Player p){Object o=p==null?null:p.getTemporaryAttributtes().get(KEY);return o instanceof Native950Trade?(Native950Trade)o:null;}
    public void bootstrap(){checkThread();verify();advertise();}
    private void advertise(){boolean enabled=owned()&&Native950TradePersistence.available(player);if(enabled==advertised)return;
        advertised=enabled;channel.write(Native950Packets.playerOption(enabled?"Trade with":"null",4,false,-1));}
    public void tick(){checkThread();if(retired)return;ticks++;advertise();
        if(requested!=null&&++requestAge>100)requested=null;
        if(deal!=null&&!deal.valid())deal.close("The trade was cancelled because a participant or inventory changed.");
        if(pending!=null&&ticks-pending.opened>100)cancelQuantity();
    }
    private void checkThread(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Trade belongs to its native world thread");}
    private boolean owned(){return !retired&&of(player)==this&&player.getRealChannel()==channel&&channel.isActive();}
    private boolean ready(){return owned()&&player.isNative950()&&player.isActive()&&!player.hasFinished()&&!player.isDead()&&!player.isLocked()
        &&!player.closeInterfaceLocked&&!player.hasWalkSteps()&&player.getNextWorldTile()==null&&!player.isNative950ForceMovementActive()
        &&player.getNextForceMovement()==null&&player.getAttackedByDelay()<com.rs.utils.Utils.currentTimeMillis()
        &&!player.isIronMan()&&!player.isHCIronMan()&&!player.isNoviceIronMan()&&!player.isExpertIronMan()&&!player.isIntermediateIronMan()
        &&!player.isGroupIronman()&&!player.isKingOfTheSkillGameMode()&&Native950TradePersistence.available(player);}
    private boolean adjacent(Native950Trade other){return other!=null&&other!=this&&owner==other.owner&&ready()&&other.ready()
        &&World.getPlayers().get(player.getIndex())==player&&World.getPlayers().get(other.player.getIndex())==other.player
        &&player.getPlane()==other.player.getPlane()&&player.withinDistance(other.player,2)
        &&frames.canInteract(player,other.player)&&other.frames.canInteract(other.player,player);}
    /** Both players explicitly choose the published slot4 option; requests expire and never bind an index alone. */
    public boolean request(Native950Actions.PlayerAction action){checkThread();if(action.option()!=4)return false;
        if(!ready()||deal!=null||requesting)return true;
        Player target=action.index()>0&&action.index()<2048?World.getPlayers().get(action.index()):null;
        Native950Trade other=of(target);if(!adjacent(other)||other.deal!=null||other.requesting){message("Stand next to an available player to trade.");return true;}
        if(!Native950Social.allowsTrade(target,player)){message("That player is not accepting trade requests from you.");return true;}
        requesting=other.requesting=true;
        try {
        Object a=player.getControlerManager().getControler(),b=target.getControlerManager().getControler();
        if(!player.getControlerManager().processPlayerOption4(target)||!target.getControlerManager().processPlayerOption4(player))return true;
        if(!adjacent(other)||!Native950Social.allowsTrade(target,player)||deal!=null||other.deal!=null||a!=player.getControlerManager().getControler()||b!=target.getControlerManager().getControler())return true;
        if(other.requested!=player){requested=target;requestAge=0;message("Sending trade offer...");other.message(player.getDisplayName()+" wishes to trade with you. Choose Trade with to accept.");return true;}
        beforeOpen.run();other.beforeOpen.run();
        if(!adjacent(other)||!Native950Social.allowsTrade(target,player)||deal!=null||other.deal!=null||a!=player.getControlerManager().getControler()||b!=target.getControlerManager().getControler())return true;
        Deal next;
        try{next=new Deal(this,other);}catch(IllegalArgumentException|IllegalStateException invalid){message("Your inventories cannot be traded right now.");return true;}
        requested=null;other.requested=null;deal=next;other.deal=next;next.show(false);return true;
        } finally {requesting=other.requesting=false;}
    }
    public boolean isOpen(){return deal!=null&&deal.current()&&mounted(deal.confirm?334:335);}
    private boolean mounted(int face){return player.getInterfaceManager().getInterfaceParentId(face)==(1477<<16|736)
        &&player.getInterfaceManager().getInterfaceParentId(336)==(1477<<16|741);}
    /** Only owned trade widgets are consumed. Other backpack actions are cancelled by the central router. */
    public boolean handle(Native950Actions.InterfaceAction a){checkThread();int face=a.interfaceId();if(face!=334&&face!=335&&face!=336)return false;
        Deal d=deal;if(d==null||d.busy)return true;
        if(!d.valid()){d.close("The trade changed. Please start again.");return true;}
        if(face!=(d.confirm?334:335)&&face!=336)return true;
        int component=a.componentId(),option=a.option();boolean item=face==336&&component==0||face==335&&(component==14||component==17);
        if(item){if(d.confirm||a.slot()<0||a.slot()>=28||option<1||option>10)return true;
            // COINS64: the offer grids show the DISPLAY arrays (all offered coins merged into one 995 stack).
            Item selected=face==336?player.getInventory().getItem(a.slot()):(component==14?d.display(this):d.display(d.other(this)))[a.slot()];
            if(selected==null||selected.getId()!=a.itemId())return true;
            if(option==10){message(Native950Production.name(selected.getId()));return true;}
            if(component==17||option>5)return true;
        }else if(option!=1||a.slot()!=-1||a.itemId()!=-1||!(component==6||face==335&&(component==48||component==50||component==27||component==POUCH_BUTTON)||face==334&&(component==44||component==49)))return true;
        d.busy=true;
        try{
            Object policy=player.getControlerManager().getControler();
            if(!player.getControlerManager().processButtonClick(face,component,a.slot(),a.itemId(),Native950ActionRouter.packetIdFor(option)))return true;
            if(!d.valid()||policy!=player.getControlerManager().getControler()){d.close("The trade changed. Please start again.");return true;}
            if(!item&&(component==6||component==50||component==49)){d.close("Trade declined.");return true;}
            if(!item&&(component==48||component==44)){d.accept(this);return true;}
            if(component==27){d.all(this);return true;}
            if(!item&&component==POUCH_BUTTON){pouchPrompt(d);return true;}
            boolean remove=face==335;
            // COINS64: the merged coin stack in my offer removes pouch coins first, then backpack coins.
            boolean coinStack=remove&&a.itemId()==Native950Coins.COINS&&a.slot()==d.coinSlot(this);
            if(option==5){if(pending!=null)return true;Native950QuantityInput.verify();pending=new Pending(d,d.revision,a.slot(),remove,ticks,coinStack?Pending.COIN_STACK:Pending.ITEM);
                channel.write(Native950Packets.openSub(1477,750,1418,true));channel.write(Native950Packets.openSub(1418,2,1469,true));
                channel.write(Native950Packets.hideInterface(1477,748,false));channel.write(Native950Packets.runClientScript(17396,remove?"How many would you like to remove?":"How many would you like to offer?"));return true;}
            long amount=option==1?1:option==2?5:option==3?10:Long.MAX_VALUE;
            if(coinStack){d.removeCoins(this,amount);return true;}
            change(d,a.slot(),remove,(int)Math.min(Integer.MAX_VALUE,amount));return true;
        }finally{d.busy=false;}
    }
    private void change(Deal d,int slot,boolean remove,int amount){int old=d.counts(this)[slot];Item current=player.getInventory().getItem(slot);
        if(current==null||!eligible(current)){message("That item is not supported by player trading yet.");return;}
        long next=remove?Math.max(0,(long)old-amount):Math.min(current.getAmount(),(long)old+amount);d.amount(this,slot,(int)next);
    }
    public boolean quantity(Native950Actions.CountDialogueAction a){checkThread();Pending claim=pending;if(claim==null)return false;cancelQuantity();
        boolean coins=claim.kind!=Pending.ITEM;
        if(a.count()<1||!coins&&a.count()>Integer.MAX_VALUE||deal!=claim.deal||claim.revision!=deal.revision||deal.confirm||deal.busy||!deal.valid())return true;
        if(claim.kind==Pending.POUCH){deal.addPouch(this,a.count());return true;}
        if(claim.kind==Pending.COIN_STACK){if(claim.slot==deal.coinSlot(this))deal.removeCoins(this,a.count());return true;}
        change(deal,claim.slot,claim.remove,(int)a.count());return true;
    }
    /** COINS64: 335:29 "Add from pouch" - the wiki's "offer a user-entered amount of coins from the money pouch". */
    private void pouchPrompt(Deal d){
        if(pending!=null)return;
        if(Native950MoneyPouch.total(player)-d.pouch(this)<1){message("Your money pouch has no more coins to offer.");return;}
        if(d.coinSlot(this)<0&&d.freeDisplaySlot(this)<0){message("You have no room in the trade for coins.");return;}
        Native950QuantityInput.verify();pending=new Pending(d,d.revision,-1,false,ticks,Pending.POUCH);
        channel.write(Native950Packets.openSub(1477,750,1418,true));channel.write(Native950Packets.openSub(1418,2,1469,true));
        channel.write(Native950Packets.hideInterface(1477,748,false));
        channel.write(Native950Packets.runClientScript(17396,"Your money pouch contains "+Native950Coins.exact(Native950MoneyPouch.total(player))+" coins.<br>How many would you like to offer?"));
    }
    /** The "Add from pouch" button of the offer screen (cache: op "Add from pouch", optionMask 2). */
    static final int POUCH_BUTTON=29;
    private void cancelQuantity(){if(pending==null)return;pending=null;for(Native950Packets.Packet p:new Native950QuantityInput().cancelPackets())channel.write(p);}
    public boolean cancelInput(){checkThread();if(pending==null)return false;cancelQuantity();return true;}
    public boolean closeModal(){checkThread();if(!isOpen())return false;
        if(com.rs.utils.Utils.currentTimeMillis()-openedAt<1500L)return true;close();return true;}
    /** Walking or another action cancels both offers. No held items need returning. */
    public void close(){checkThread();requested=null;cancelQuantity();if(deal!=null)deal.close("Trade cancelled.");}
    public void retire(){close();retired=true;if(of(player)==this)player.getTemporaryAttributtes().remove(KEY);if(advertised&&channel.isActive())channel.write(Native950Packets.playerOption("null",4,false,-1));advertised=false;}
    private void message(String text){if(channel.isActive())channel.write(Native950Packets.gameMessage(0,text));}
    private void show(boolean confirm){int face=confirm?334:335,old=confirm?335:334;
        player.getInterfaceManager().unregisterNativeOpen(old);
        channel.write(Native950Packets.openSub(1477,736,face,false));player.getInterfaceManager().registerNativeOpen(face,1477,736);
        channel.write(Native950Packets.hideInterface(1477,733,false));
        if(!confirm){channel.write(Native950Packets.openSub(1477,741,336,true));player.getInterfaceManager().registerNativeOpen(336,1477,741);channel.write(Native950Packets.hideInterface(1477,738,false));
            grid(336,0,93,false,"Offer","Offer-5","Offer-10","Offer-All","Offer-X");grid(335,14,90,false,"Remove","Remove-5","Remove-10","Remove-All","Remove-X");grid(335,17,90,true);
            for(int c:new int[]{24,25,26})channel.write(Native950Packets.hideInterface(335,c,true));
            // COINS64: the money-pouch offer button (wiki Trading: "offer a user-entered amount of coins from the money pouch").
            channel.write(Native950Packets.hideInterface(335,POUCH_BUTTON,false));channel.write(Native950Packets.interfaceEvents(335,POUCH_BUTTON,-1,-1,2));
            channel.write(Native950Packets.interfaceEvents(335,27,-1,-1,2));
        }else channel.write(Native950Packets.hideInterface(1477,738,true));
        channel.write(Native950Packets.varcString(2519,deal.other(this).player.getDisplayName()));
        for(int c:new int[]{6,confirm?44:48,confirm?49:50})channel.write(Native950Packets.interfaceEvents(face,c,-1,-1,2));
        openedAt=com.rs.utils.Utils.currentTimeMillis();channel.write(Native950Packets.runClientScript(1364));
    }
    private void grid(int face,int component,int container,boolean secondary,String... options){Object[] args=new Object[secondary?15:16];
        args[0]=face<<16|component;args[1]=container;args[2]=4;args[3]=7;args[4]=0;args[5]=-1;
        for(int i=0;i<9;i++)args[6+i]=i<options.length?options[i]:"";if(!secondary)args[15]=0;
        channel.write(Native950Packets.runClientScript(secondary?695:150,args));channel.write(Native950Packets.interfaceEvents(face,component,0,27,secondary?1024:1086));
    }
    private void publish(){if(deal==null)return;items(90,false,deal.display(this));items(90,true,deal.display(deal.other(this)));
        // COINS64: client scripts 17402/17403 read an offer's coins as inv_total(626,54830)*1e9 + inv_total(626,995)
        // + inv_total(90,995), and the 626 inv config has 2 slots: [995 remainder, 54830 billions].
        items(626,false,deal.extension(this));items(626,true,deal.extension(deal.other(this)));
        Item[] remaining=new Item[28];int[] counts=deal.counts(this);
        for(int i=0;i<28;i++){Item value=player.getInventory().getItem(i);if(value!=null&&value.getAmount()>counts[i])remaining[i]=new Item(value.getId(),value.getAmount()-counts[i]);}
        items(93,false,remaining);
        if(!deal.confirm)channel.write(Native950Packets.interfaceText(335,1,"has "+deal.other(this).player.getInventory().getFreeSlots()+" free<br>inventory slots"));
        status();
    }
    private void items(int key,boolean secondary,Item[] values){int[] ids=new int[values.length],amounts=new int[values.length];Arrays.fill(ids,-1);
        for(int i=0;i<values.length;i++)if(values[i]!=null){ids[i]=values[i].getId();amounts[i]=values[i].getAmount();}channel.write(Native950Packets.inventoryFull(key,secondary,ids,amounts));}
    private void status(){if(deal==null)return;String s=deal.accepted(this)?"Waiting for the other player...":deal.accepted(deal.other(this))?"The other player has accepted.":deal.confirm?"Check both offers, then accept to complete the trade.":"Choose items to offer. Both players must accept.";
        channel.write(Native950Packets.interfaceText(deal.confirm?334:335,deal.confirm?11:21,s));}
    private void clearUi(){cancelQuantity();for(int face:new int[]{334,335})if(player.getInterfaceManager().getInterfaceParentId(face)==(1477<<16|736)){
        player.getInterfaceManager().unregisterNativeOpen(face);channel.write(Native950Packets.closeSub(1477,736));channel.write(Native950Packets.hideInterface(1477,733,true));}
        if(player.getInterfaceManager().getInterfaceParentId(336)==(1477<<16|741)){player.getInterfaceManager().unregisterNativeOpen(336);channel.write(Native950Packets.closeSub(1477,741));channel.write(Native950Packets.hideInterface(1477,738,true));}
        if(channel.isActive()){items(93,false,player.getInventory().items.getItems());
            // A policy that corrupts the native metadata whitelist cannot make trade cleanup publish a save.
            for(Item item:player.getInventory().items.getItems())if(item!=null&&!Native950ItemState.supported(item)){channel.close();return;}
            refresh.run();channel.write(Native950Packets.runClientScript(8389));channel.write(Native950Packets.runClientScript(1364));}
    }
    static boolean eligible(Item item){return Native950TradeEligibility.eligible(item);}
    private static final class Claim {
        final Native950Containers containers;final Item[] references,values;final Object policy;final com.rs.game.WorldTile origin;
        /** COINS64: the pouch total when the deal opened; any change (spent, received) cancels the deal like an inventory change. */
        final long pouch;
        Claim(Native950Trade t){containers=Native950Skilling.containers(t.player);if(containers==null||!containers.ownsInventory(t.player))throw new IllegalStateException();
            policy=t.player.getControlerManager().getControler();origin=new com.rs.game.WorldTile(t.player);pouch=Native950MoneyPouch.total(t.player);references=t.player.getInventory().items.getItems().clone();values=new Item[28];for(int i=0;i<28;i++)values[i]=Native950ItemState.copy(references[i]);}
        boolean fresh(Native950Trade t){if(!origin.matches(t.player)||Native950Skilling.containers(t.player)!=containers||!containers.ownsInventory(t.player)||policy!=t.player.getControlerManager().getControler()||Native950MoneyPouch.total(t.player)!=pouch)return false;
            for(int i=0;i<28;i++){Item item=t.player.getInventory().getItem(i);if(item!=references[i]||!Native950ItemState.same(item,values[i]))return false;}return true;}
    }
    private static final class Deal {
        final Native950Trade a,b;final Claim ca,cb;final int[] qa=new int[28],qb=new int[28];
        /** COINS64: coins offered from each side's money pouch (0..that pouch), long since the Max Cash Update. */
        long pa,pb;
        boolean confirm,closed,busy;int revision=1,acceptedA=-1,acceptedB=-1,changedA,changedB;
        Deal(Native950Trade a,Native950Trade b){this.a=a;this.b=b;ca=new Claim(a);cb=new Claim(b);changedA=a.ticks;changedB=b.ticks;}
        Native950Trade other(Native950Trade t){return t==a?b:a;}int[] counts(Native950Trade t){return t==a?qa:qb;}
        boolean current(){return !closed&&a.deal==this&&b.deal==this;}
        boolean valid(){try{return current()&&a.adjacent(b)&&ca.fresh(a)&&cb.fresh(b)&&a.mounted(confirm?334:335)&&b.mounted(confirm?334:335);}catch(IllegalArgumentException|IllegalStateException invalid){return false;}}
        boolean accepted(Native950Trade t){return (t==a?acceptedA:acceptedB)==revision;}
        Item[] offer(Native950Trade t){Item[] result=new Item[28];int[] q=counts(t);Item[] source=t==a?ca.values:cb.values;
            for(int i=0;i<28;i++)if(q[i]>0)result[i]=Native950ItemState.capture(source[i]).materialize(source[i].getId(),q[i]);return result;}
        void amount(Native950Trade t,int slot,int amount){if(confirm||!valid()||amount==counts(t)[slot])return;Item item=t.player.getInventory().getItem(slot);if(!eligible(item)||amount<0||amount>item.getAmount())return;
            int old=counts(t)[slot];counts(t)[slot]=amount;
            if(!displayable(t)){counts(t)[slot]=old;t.message("You have no room in the trade for coins.");return;}
            changed();}
        void all(Native950Trade t){if(confirm||!valid())return;boolean modified=false;int[] q=counts(t);int[] before=q.clone();
            for(int i=0;i<28;i++){Item value=t.player.getInventory().getItem(i);if(eligible(value)&&q[i]!=value.getAmount()){q[i]=value.getAmount();modified=true;}}
            if(modified&&!displayable(t)){System.arraycopy(before,0,q,0,28);t.message("You have no room in the trade for coins.");return;}
            if(modified)changed();}
        // ---- COINS64: money-pouch offers ------------------------------------------------------------------------
        long pouch(Native950Trade t){return t==a?pa:pb;}
        private void setPouch(Native950Trade t,long v){if(t==a)pa=v;else pb=v;}
        /** Add {@code requested} pouch coins to t's offer, capped by what the pouch holds beyond what is already offered. */
        void addPouch(Native950Trade t,long requested){if(confirm||!valid()||requested<1)return;
            long have=(t==a?ca:cb).pouch,next=Math.min(have,Native950Coins.add(pouch(t),requested));
            if(next==pouch(t)){t.message("Your money pouch has no more coins to offer.");return;}
            long old=pouch(t);setPouch(t,next);if(!displayable(t)){setPouch(t,old);t.message("You have no room in the trade for coins.");return;}
            changed();}
        /** Remove up to {@code requested} coins from t's merged coin stack: pouch coins first, then backpack coins. */
        void removeCoins(Native950Trade t,long requested){if(confirm||!valid()||requested<1)return;
            long fromPouch=Math.min(requested,pouch(t)),left=requested-fromPouch;boolean modified=fromPouch>0;setPouch(t,pouch(t)-fromPouch);
            int[] q=counts(t);Item[] source=t==a?ca.values:cb.values;
            for(int i=0;i<28&&left>0;i++)if(q[i]>0&&source[i]!=null&&source[i].getId()==Native950Coins.COINS){int take=(int)Math.min(left,q[i]);q[i]-=take;left-=take;modified=true;}
            if(modified)changed();}
        /** Backpack coins t offers (ordinary 995 stacks), without the pouch part. */
        long backpackCoins(Native950Trade t){return coinsOffered(t)-pouch(t);}
        /** Every coin t offers: backpack coin stacks plus pouch coins. */
        long coinsOffered(Native950Trade t){long n=pouch(t);int[] q=counts(t);Item[] source=t==a?ca.values:cb.values;
            for(int i=0;i<28;i++)if(q[i]>0&&source[i]!=null&&source[i].getId()==Native950Coins.COINS)n+=q[i];return n;}
        /** The slot the merged coin stack is shown in: the first offered backpack coin slot, else the first free offer slot, else -1. */
        int coinSlot(Native950Trade t){if(coinsOffered(t)<=0)return -1;int[] q=counts(t);Item[] source=t==a?ca.values:cb.values;
            for(int i=0;i<28;i++)if(q[i]>0&&source[i]!=null&&source[i].getId()==Native950Coins.COINS)return i;return freeDisplaySlot(t);}
        int freeDisplaySlot(Native950Trade t){int[] q=counts(t);for(int i=0;i<28;i++)if(q[i]<=0)return i;return -1;}
        private boolean displayable(Native950Trade t){return pouch(t)==0||coinSlot(t)>=0;}
        /** Container 90: the offer with all coins merged into one 995 stack of min(total, 2^31-1). */
        Item[] display(Native950Trade t){Item[] r=offer(t);long total=coinsOffered(t);if(total<=0)return r;int at=coinSlot(t);
            for(int i=0;i<28;i++)if(r[i]!=null&&r[i].getId()==Native950Coins.COINS)r[i]=null;
            if(at>=0)r[at]=new Item(Native950Coins.COINS,(int)Math.min(Integer.MAX_VALUE,total));return r;}
        /** Container 626 (2 slots): the part of the coin total above what container 90's stack shows. */
        Item[] extension(Native950Trade t){long total=coinsOffered(t);long rest=total-Math.min(Integer.MAX_VALUE,total);if(rest<=0)return new Item[0];
            int[] s=Native950Coins.split(rest);return new Item[]{s[0]>0?new Item(Native950Coins.COINS,s[0]):null,s[1]>0?new Item(Native950Coins.BILLION_COIN,s[1]):null};}
        /** Coins t receives go to t's money pouch (wiki: traded coins arrive in the pouch) when the pouch may take them all. */
        boolean coinsToPouch(Native950Trade t){long received=coinsOffered(other(t));if(received<=0)return false;
            long base=(t==a?ca:cb).pouch-pouch(t);return received<=Native950Coins.room(base)&&t.player.getControlerManager().processMoneyPouch();}
        /** t's pouch after the trade. */
        long futurePouch(Native950Trade t,boolean pouched){long n=(t==a?ca:cb).pouch-pouch(t);return pouched?n+coinsOffered(other(t)):n;}
        void changed(){revision++;acceptedA=acceptedB=-1;changedA=a.ticks;changedB=b.ticks;a.cancelQuantity();b.cancelQuantity();a.publish();b.publish();}
        void show(boolean finalScreen){confirm=finalScreen;acceptedA=acceptedB=-1;changedA=a.ticks;changedB=b.ticks;a.show(finalScreen);b.show(finalScreen);a.publish();b.publish();}
        Native950Containers.EquipmentChange plan(Native950Trade t,boolean pouched){List<Integer> slots=new ArrayList<>();int[] q=counts(t);Item[] source=t==a?ca.values:cb.values;
            for(int i=0;i<28;i++)if(q[i]>0)slots.add(i);int[] s=new int[slots.size()],ids=new int[s.length],n=new int[s.length];
            for(int i=0;i<s.length;i++){s[i]=slots.get(i);ids[i]=source[s[i]].getId();n[i]=q[s[i]];}
            List<Item> output=new ArrayList<>();for(Item item:offer(other(t)))if(item!=null&&!(pouched&&item.getId()==Native950Coins.COINS))output.add(item);
            Native950Containers c=t==a?ca.containers:cb.containers;return s.length==0&&output.isEmpty()?c.prepareStateCheck():c.prepareItemExchange(s,ids,n,output.toArray(new Item[output.size()]));}
        void accept(Native950Trade t){if(!valid()||t.ticks-(t==a?changedA:changedB)<3)return;
            // COINS64: where received coins go is decided ONCE, so the item plan and the pouch totals always agree.
            final boolean routeA=coinsToPouch(a),routeB=coinsToPouch(b);
            Native950Containers.EquipmentChange left=plan(a,routeA),right=plan(b,routeB);
            if(left.result.moved==0||right.result.moved==0){a.message("Both players need enough backpack space for the unchanged offer.");b.message("Both players need enough backpack space for the unchanged offer.");return;}
            // COINS64: pouch coins can only land in a pouch; a receiver whose pouch cannot take them refuses the offer.
            for(Native950Trade side:new Native950Trade[]{a,b})if(pouch(other(side))>0&&!(side==a?routeA:routeB)){String m=side.player.getDisplayName()+"'s money pouch cannot receive those coins here.";a.message(m);b.message(m);return;}
            if(t==a)acceptedA=revision;else acceptedB=revision;a.status();b.status();if(!accepted(a)||!accepted(b))return;
            if(!confirm){revision++;show(true);return;}
            // All policy callbacks run before a renewed complete two-owner/claim check.
            for(Native950Trade side:new Native950Trade[]{a,b}){
                if(!side.player.getControlerManager().processPlayerOption4(other(side).player)){close("Trade refused.");return;}
                for(Item item:offer(side))if(item!=null&&(!eligible(item)||!side.player.getControlerManager().canDeleteInventoryItem(item.getId(),item.getAmount()))){close("Trade refused.");return;}
                boolean pouched=side==a?routeA:routeB;
                for(Item item:offer(other(side)))if(item!=null&&!(pouched&&item.getId()==Native950Coins.COINS)&&!side.player.getControlerManager().canAddInventoryItem(item.getId(),item.getAmount())){close("Trade refused.");return;}
                if(pouch(side)>0&&!side.player.getControlerManager().processMoneyPouch()){close("Trade refused.");return;}
            }
            if(!valid()||!accepted(a)||!accepted(b)){close("The trade changed. Please start again.");return;}
            long intoPouches=(routeA?backpackCoins(b):0)+(routeB?backpackCoins(a):0);
            boolean success=Native950TradePersistence.commit(a.player,b.player,left,right,futurePouch(a,routeA),futurePouch(b,routeB),intoPouches);
            close(success?"Accepted trade.":"The trade could not complete. No further trade actions are accepted.");
        }
        void close(String reason){if(closed)return;closed=true;if(a.deal==this)a.deal=null;if(b.deal==this)b.deal=null;
            a.clearUi();b.clearUi();a.message(reason);b.message(reason);}
    }
    private static final class Pending {static final int ITEM=0,POUCH=1,COIN_STACK=2;final Deal deal;final int revision,slot,opened,kind;final boolean remove;
        Pending(Deal d,int r,int s,boolean remove,int opened,int kind){deal=d;revision=r;slot=s;this.remove=remove;this.opened=opened;this.kind=kind;}}
    private static Map<Integer,String> loadBases(){Map<Integer,String> rows=new LinkedHashMap<>();
        try(BufferedReader in=new BufferedReader(new InputStreamReader(Native950Trade.class.getResourceAsStream("/native950/trade-items-950.tsv"),StandardCharsets.UTF_8))){String line;
            while((line=in.readLine())!=null)if(!line.startsWith("#")&&!line.isEmpty()){String[] p=line.split("\t");if(rows.put(Integer.parseInt(p[0]),p[1])!=null)throw new IOException("Duplicate trade item");}
        }catch(IOException e){throw new IllegalStateException(e);}return Collections.unmodifiableMap(rows);}
    public static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;if(!Cache.isFlatReadOnly())throw new IllegalStateException("Trade requires the paired cache");
        Native950TradeEligibility.verify();
        try(InputStream in=Native950Trade.class.getResourceAsStream("/native950/trade-950.properties")){Properties p=new Properties();p.load(in);
            for(String key:p.stringPropertyNames()){String[] n=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(n[0])].getFile(Integer.parseInt(n[1]),Integer.parseInt(n[2]));
                if(raw==null)throw new IOException("Missing trade asset "+key);StringBuilder sha=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))sha.append(String.format("%02x",b&255));if(!sha.toString().equals(p.getProperty(key)))throw new IOException("Trade cache drift "+key);}
            for(Map.Entry<Integer,String> row:BASES.entrySet()){ItemDefinitions d=Native950CacheItems.definition(row.getKey());if(d==null||!row.getValue().equals(d.name)||!eligible(new Item(row.getKey(),1)))throw new IOException("Trade base identity");
                if(row.getKey()!=995){ItemDefinitions note=Native950CacheItems.definition(row.getKey()+1);if(note==null||!note.noted||note.certId!=row.getKey()||d.certId!=note.getId()||!eligible(new Item(note.getId(),1)))throw new IOException("Trade certificate identity "+row.getKey());}}
        }catch(Exception e){throw new IllegalStateException("Trade verification failed",e);}verified=Cache.STORE;
    }
}
