package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.npc.NPC;
import java.io.*;
import java.util.*;

/**
 * Bounded native death escrow, checkpointed with the same inventory/equipment snapshot.
 * Ordinary AND typed items (charged, degradable, Invention-augmented: their Native950ItemState
 * travels with the row). Unsupported metadata stays with the player. No timer destroys escrow.
 * The fee uses the published 0.1%, minimum100/stack formula. r6 deathrules: items are valued the wiki's
 * way (Native950DeathRules: Grand Exchange guide price of the base form, else the cache value), and the
 * wiki's per-item rule decides first (never kept: destroyed; drop on death: to the ground).
 * Safe deaths are decided once, in Native950DeathPolicy; gravestones (Native950Gravestones) are a
 * free, degrading retrieval window over rows this ledger already holds.
 * Feature tag 2, codec version 5 (spotlight eligibility captured on the death row); versions1-4 still
 * decode. Version4 introduced long unit values; versions1 and2 have no row flags.
 *
 * <h2>Overflow storage (round 2)</h2>
 * Wiki "Death (mechanic)" #From Death: "If a player dies again while Death still has reclaimable items,
 * they will be moved into overflow storage where they will cost 1% of their value to reclaim instead. The
 * overflow storage can hold up to 50 items." 1% is ten times the ordinary 0.1%, so an overflow row's fee is
 * {@link #OVERFLOW_MULTIPLIER} times its ordinary fee (which also scales the 100-coin per-stack minimum to
 * 1,000; the wiki states the multiplier and the base minimum, not how they combine, and both readings are
 * recorded in the report; r6 deathrules: wiki "Items Kept on Death" #Overflow Storage says "10 times the
 * normal reclaim cost", which settles it). Round 2 refused a death once 50 were held. r6 deathrules (user
 * decision, 22 September 2026): the wiki rule now applies - "If the overflow storage becomes full, cheaper
 * items will be permanently destroyed in priority to make room for the more expensive ones"
 * ({@link Native950DeathRules#overflow}); every destroyed row is logged and named to the player. Only an
 * engine capacity failure (the 16,384-byte feature field) still keeps the loadout, and says so.
 */
public final class Native950DeathLedger {
    public static final int TAG=2, MAX_ROWS=188, DEATH_NPC=30288;
    /** Wiki: overflow costs 1% instead of 0.1% of value, and holds at most 50 items. */
    public static final int OVERFLOW_MULTIPLIER=10, MAX_OVERFLOW_ROWS=50;
    /** Row flag bits: the row sits in overflow storage / the row was covered by an armed Death's deal. */
    public static final int FLAG_OVERFLOW=1, FLAG_DEATHS_DEAL=2, FLAG_ED_SPOTLIGHT=4, FLAG_MASK=7;
    static final int MAX_BYTES=Native950FeatureState.MAX_FIELD_BYTES;
    private static final int VERSION=5, LONG_VALUE_VERSION=4, FLAGS_VERSION=3, STATE_VERSION=2, LEGACY_VERSION=1;
    private static final Object DURABLE=new Object();
    private Native950DeathLedger() { }

    /** Session calls this only after restoring all feature fields and binding the atomic save store. */
    public static void binding(Player player,boolean durable) {
        player.getTemporaryAttributtes().put(DURABLE,durable);
    }
    public static boolean durable(Player player) {
        return Boolean.TRUE.equals(player.getTemporaryAttributtes().get(DURABLE));
    }

    public static final class Row {
        public final int id,amount,flags;
        /** r6 deathrules: a long - wiki guide prices reach 214,000,000,000 (Christmas cracker). */
        public final long unitValue;
        public final Native950ItemState state;
        public Row(int id,int amount,long unitValue) { this(id,amount,unitValue,Native950ItemState.EMPTY,0); }
        public Row(int id,int amount,long unitValue,Native950ItemState state) { this(id,amount,unitValue,state,0); }
        public Row(int id,int amount,long unitValue,Native950ItemState state,int flags) {
            if(id<0||id>Native950ItemCatalog.MAX_ITEM_ID||id==995||amount<1||unitValue<1||state==null
                    ||flags<0||flags>FLAG_MASK
                    ||(!state.isEmpty()&&amount!=1)||Native950DeathLedger.fee(unitValue,amount)>Integer.MAX_VALUE)
                throw new IllegalArgumentException("Invalid death escrow row");
            this.id=id;this.amount=amount;this.unitValue=unitValue;this.state=state;this.flags=flags;
        }
        /** The ordinary 0.1%/minimum-100 fee for this stack, before overflow, tier and Death's deal. */
        public int baseFee(){return (int)Native950DeathLedger.fee(unitValue,amount);}
        /** The stack's own cost: ten times the ordinary fee once it has moved to overflow storage. */
        public int fee(){return overflow()?(int)Math.min(Integer.MAX_VALUE,(long)baseFee()*OVERFLOW_MULTIPLIER):baseFee();}
        public long value(){return unitValue>Long.MAX_VALUE/amount?Long.MAX_VALUE:unitValue*amount;}
        public boolean typed(){return !state.isEmpty();}
        public boolean overflow(){return (flags&FLAG_OVERFLOW)!=0;}
        public boolean deathsDeal(){return (flags&FLAG_DEATHS_DEAL)!=0;}
        public boolean eliteDungeonSpotlight(){return (flags&FLAG_ED_SPOTLIGHT)!=0;}
        Row withFlags(int next){return next==flags?this:new Row(id,amount,unitValue,state,next);}
        int encodedSize(){return 18+state.encode().length;}
        @Override public boolean equals(Object other) {
            if(!(other instanceof Row))return false;Row row=(Row)other;
            return id==row.id&&amount==row.amount&&unitValue==row.unitValue&&flags==row.flags&&state.equals(row.state);
        }
        @Override public int hashCode(){return (((id*31+amount)*31+Long.hashCode(unitValue))*31+flags)*31+state.hashCode();}
    }

    static final class State {
        final boolean warned;
        final List<Row> rows;
        State(boolean warned,List<Row> rows) {
            if(rows==null||rows.size()>MAX_ROWS)throw new IllegalArgumentException("Death escrow capacity");
            int size=4;for(Row row:rows)size+=row.encodedSize();
            if(size>MAX_BYTES)throw new IllegalArgumentException("Death escrow capacity");
            this.warned=warned;this.rows=Collections.unmodifiableList(new ArrayList<>(rows));
        }
    }
    static State read(Player player) {
        byte[] bytes=Native950FeatureState.stored(player).get(TAG);
        return bytes==null?new State(false,Collections.emptyList()):decode(bytes);
    }
    private static void write(Player player,State state) {
        Native950FeatureState.put(player,TAG,encode(state));
    }
    static byte[] encode(State state) {
        try {
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            DataOutputStream out=new DataOutputStream(bytes);
            out.writeByte(VERSION);out.writeBoolean(state.warned);out.writeShort(state.rows.size());
            for(Row row:state.rows) {
                out.writeInt(row.id);out.writeInt(row.amount);out.writeLong(row.unitValue);out.writeByte(row.flags);
                byte[] typed=row.state.encode();out.writeByte(typed.length);out.write(typed);
            }
            out.close();return bytes.toByteArray();
        } catch(IOException impossible){throw new AssertionError(impossible);}
    }
    static State decode(byte[] bytes) {
        if(bytes==null||bytes.length<4||bytes.length>MAX_BYTES)
            throw new IllegalArgumentException("Invalid death escrow length");
        try {
            DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes));
            int version=in.readUnsignedByte();
            if(version!=VERSION&&version!=LONG_VALUE_VERSION&&version!=FLAGS_VERSION&&version!=STATE_VERSION&&version!=LEGACY_VERSION)throw new IllegalArgumentException("Unknown death escrow version");
            int warned=in.readUnsignedByte(),count=in.readUnsignedShort();
            if(warned>1||count>MAX_ROWS||(version==LEGACY_VERSION&&in.available()!=12*count))
                throw new IllegalArgumentException("Invalid death escrow header");
            List<Row> rows=new ArrayList<>();
            for(int i=0;i<count;i++) {
                // Version 4 (r6 deathrules) stores the unit value as a long; versions 1-3 stored an int.
                int id=in.readInt(),amount=in.readInt(),flags=0;
                long unitValue=version>=LONG_VALUE_VERSION?in.readLong():in.readInt();
                Native950ItemState state=Native950ItemState.EMPTY;
                // Version 3 adds the row flag byte; version 2 rows are all ordinary, non-overflow rows.
                if(version>=FLAGS_VERSION)flags=in.readUnsignedByte();
                if(version<VERSION&&(flags&~3)!=0)throw new IllegalArgumentException("Invalid legacy death flags");
                if(version>=STATE_VERSION) {
                    int length=in.readUnsignedByte();
                    if(length>Native950ItemState.MAX_BYTES||length>in.available())throw new IllegalArgumentException("Invalid death escrow row state");
                    byte[] typed=new byte[length];in.readFully(typed);state=Native950ItemState.decode(typed);
                }
                rows.add(new Row(id,amount,unitValue,state,flags));
            }
            if(in.available()!=0)throw new IllegalArgumentException("Trailing death escrow bytes");
            return new State(warned==1,rows);
        }catch(IOException invalid){throw new IllegalArgumentException("Truncated death escrow",invalid);}
    }

    public static List<Row> rows(Player player){return read(player).rows;}
    public static boolean warned(Player player){return read(player).warned;}
    public static void acknowledge(Player player) {
        State old=read(player);write(player,new State(true,old.rows));
    }
    public static int keepCount(boolean skulled,boolean protectingItem) {
        return (skulled?0:3)+(protectingItem?1:0);
    }
    /**
     * Wiki "Death (mechanic)": three free items, "increased to five items by active effects"; wiki
     * "Fury shark": "a hard cap of being able to protect a maximum of 5 items on death".
     */
    public static int keepCount(boolean skulled,boolean protectingItem,int extras) {
        if(extras<0)throw new IllegalArgumentException("Invalid protection count");
        return Math.min(Native950DeathProtection.MAX_KEPT,keepCount(skulled,protectingItem)+extras);
    }
    /** Wiki "Death (mechanic)": "0.1% of their value, with a minimum cost of 100 coins per stack of items". */
    public static long fee(long unitValue,int amount) {
        if(unitValue<1||amount<1)throw new IllegalArgumentException("Invalid death valuation");
        if(unitValue>Long.MAX_VALUE/amount)return Long.MAX_VALUE; // no stack can be worth that; the row refuses it
        return Math.max(100,unitValue*amount/1000);
    }
    /**
     * What the character actually pays for one row: the row's own fee (already ten times over in overflow),
     * less the bought gravestone's claim reduction (wiki "Gravestone" #Types: 1%-5%) and less Death's deal's
     * 50% when that death was covered by an armed charge (wiki "Death's deal").
     */
    public static int reclaimFee(Player player,Row row) {
        if(row==null)throw new IllegalArgumentException("Invalid reclaim row");
        int fee=row.fee();
        if(row.deathsDeal())fee=fee/2;
        // The daily rotation is sampled at death; reclaiming after midnight preserves this discount.
        if(row.eliteDungeonSpotlight())fee=(int)((long)fee*80/100);
        Native950GravestoneTiers.Tier tier=null;
        try{tier=Native950GravestoneTiers.of(player);}catch(RuntimeException unavailable){/* no cache: no discount */}
        if(tier!=null&&tier.reductionPercent>0)fee=Native950GravestoneTiers.reduce(fee,tier.reductionPercent);
        return Math.max(0,fee);
    }

    interface Policy {
        long unitValue(Item item);
        /** r6 vitals: the production policy also needs to know whether the death is in the Wilderness. */
        default long unitValue(Item item,boolean wilderness){return unitValue(item);}
        /**
         * r6 deathrules: what a death here does with this item. A policy that only values items (the unit
         * tests) makes every valued item a reclaimable candidate and keeps the rest, as before.
         */
        default Native950DeathRules.Disposition disposition(Item item,boolean wilderness){
            return unitValue(item,wilderness)>=1?Native950DeathRules.Disposition.CANDIDATE:Native950DeathRules.Disposition.RETAINED;
        }
    }
    /** The item's base form: degraded and augmented items are valued as their ordinary counterpart (wiki). */
    static int baseId(Item item) {
        if(item.getInventionData()!=null&&item.getInventionData().getOriginalItemId()>0)return item.getInventionData().getOriginalItemId();
        if(item.getChargesData()!=null)return item.getChargesData().getOrignalId();
        return item.getId();
    }
    /**
     * The production policy. r6 deathrules: the wiki's own per-item rule decides first (Native950DeathRules:
     * always kept / never kept / dropped / reclaimable, a banknote following its item); only an item the wiki
     * table has no rule for falls back to the earlier local filters. Values are the wiki's (guide price of
     * the base form, else the cache value).
     */
    private static final Policy WIKI=new Policy(){public long unitValue(Item item){return unitValue(item,false);}
      public long unitValue(Item item,boolean wilderness){
        if(disposition(item,wilderness)!=Native950DeathRules.Disposition.CANDIDATE)return -1;
        long value=Native950DeathRules.unitValue(item);
        if(value>=1)return value;
        // A wiki-reclaimable item with neither a guide price nor a cache value still costs the per-stack
        // minimum to reclaim (wiki: "a minimum cost of 100 coins per stack"); it ranks below everything.
        return Native950DeathRules.rule(item)!=null?1:-1;
      }
      public Native950DeathRules.Disposition disposition(Item item,boolean wilderness){
        if(item==null||item.getId()==995||item.getAmount()<1)return Native950DeathRules.Disposition.RETAINED;
        // Unsupported metadata never enters escrow; the caller retains the whole loadout in that case.
        if(!Native950ItemState.supported(item))return Native950DeathRules.Disposition.RETAINED;
        Native950DeathRules.Disposition wiki=Native950DeathRules.disposition(Native950DeathRules.rule(item),wilderness);
        if(wiki!=null)return wiki;
        return localCandidate(item)?Native950DeathRules.Disposition.CANDIDATE:Native950DeathRules.Disposition.RETAINED;
      }};
    /**
     * The filters that decided every item before round 6, now used only for items the wiki kept_on_death
     * table has no rule for: notes, lent, bound and shard items, Destroy-option items, cache param 31, items
     * with no value, and the legacy {@code ItemConstants.keptOnDeath} list stay with the character.
     */
    private static boolean localCandidate(Item item) {
        int base=baseId(item);
        ItemDefinitions definition=Native950CacheItems.definition(base);
        if(definition==null||!definition.loaded||definition.certTemplateId!=-1
                ||definition.lendTemplateId!=-1||definition.bindTemplateId!=-1
                ||definition.shardTemplateId!=-1||definition.isDestroyItem()
                ||definition.getCSOpcode(31,0)!=0||Native950DeathRules.unitValueOf(base)<1)return false;
        // The legacy rule calls ANY attributed instance untradeable, so the base definition is judged on a
        // bare item: a charged or augmented item is lost like its ordinary counterpart (wiki).
        return !com.rs.game.player.content.ItemConstants.keptOnDeath(new Item(base,1));
    }

    /**
     * What one death did (r6 vitals, live defect D6): the message the player sees and how many stacks
     * THIS death escrowed. Death's office is owed for the latter, never for rows an earlier death left.
     */
    public static final class Outcome {
        public final String message; public final int escrowed;
        Outcome(String message,int escrowed){this.message=message;this.escrowed=escrowed;}
    }
    private static Outcome kept(String message){return new Outcome(message,0);}

    /** Called before closing prayers, so Protect Item is read at the actual lethal hit. */
    public static String onDeath(Player player) {
        return onDeath(player,WIKI,com.rs.utils.Utils.currentTimeMillis());
    }
    /** Legacy Player.sendDeath consumes its "safedeath" attribute before its task runs, so it passes the flag. */
    public static String onDeath(Player player,boolean declaredSafe) {
        return deathOutcome(player,declaredSafe).message;
    }
    /** The same decision, with the count of stacks this death escrowed (Native950Death reads it). */
    public static Outcome deathOutcome(Player player,boolean declaredSafe) {
        if(declaredSafe&&player!=null&&player.isNative950())return kept(Native950DeathPolicy.SAFE_AREA);
        return death(player,WIKI,com.rs.utils.Utils.currentTimeMillis(),()->refresh(player,true));
    }
    static String onDeath(Player player,Policy policy,long now) {
        return onDeath(player,policy,now,()->refresh(player,true));
    }
    static String onDeath(Player player,Policy policy,long now,Runnable refreshed) {
        return death(player,policy,now,refreshed).message;
    }
    static Outcome death(Player player,Policy policy,long now,Runnable refreshed) {
        String safe=Native950DeathPolicy.safeDeathReason(player,now);
        if(safe!=null)return kept(safe);
        State state;
        try{state=read(player);}catch(IllegalArgumentException invalid){
            return kept("Your items have been kept because your existing reclaim record needs repair.");
        }
        Native950Containers containers=Native950Skilling.containers(player);
        if(containers==null||!containers.ownsInventory(player))return kept("Your items have been kept because item reclamation is unavailable.");
        // Escrow must never create a character that its durable container store cannot encode.
        try {containers.saveSnapshot(player.getUsername(),player.getX(),player.getY(),player.getPlane());}
        catch(RuntimeException unsupported) {return kept("Your items have been kept because their current state cannot be saved safely.");}
        Item[] backpack=player.getInventory().items.getItems(),equipment=player.getEquipment().getItems().getItems();
        // Signs/portents of item protection, a worn sign of respite, and the powder/fury-shark buffs are
        // read once, at the lethal hit, with the same Protect Item reading the keep count uses.
        Native950DeathProtection.Plan protection;
        try{protection=Native950DeathProtection.plan(player,now);}
        catch(RuntimeException unavailable){protection=Native950DeathProtection.NOTHING;}
        // r6 deathrules: a skull changes a death only in the dangerous Wilderness (wiki "Skull (status)").
        boolean skulled=Native950DeathRules.skulledDeath(player);
        List<Candidate> candidates=new ArrayList<>(),lost=new ArrayList<>();
        try {
            boolean wilderness=Native950Wilderness.contains(player);
            collect(candidates,lost,backpack,false,policy,protection,false,wilderness,containers);
            collect(candidates,lost,equipment,true,policy,protection,true,wilderness,containers);
        } catch(RuntimeException invalid){return kept("Your items have been kept because a carried item's death policy is unavailable.");}
        rank(candidates);
        boolean protectingItem=player.getPrayer().getPrayerpoints()>0&&player.getPrayer().isProtectingItem();
        int base=keepCount(skulled,protectingItem);
        int keep=keepCount(skulled,protectingItem,protection.extraKept);
        List<Candidate> seized=candidates.size()>keep?new ArrayList<>(candidates.subList(keep,candidates.size())):new ArrayList<Candidate>();
        // Every slot this death empties must still hold the exact item that was ruled on and valued.
        for(Candidate candidate:seized)if(changed(candidate,backpack,equipment))return kept("Your items have been kept because your carried items changed.");
        for(Candidate candidate:lost)if(changed(candidate,backpack,equipment))return kept("Your items have been kept because your carried items changed.");
        if(skulled)return skulledWildernessDeath(player,seized,lost,refreshed);
        if(seized.isEmpty()&&lost.isEmpty()) {
            // A sign or portent is only consumed when it actually saved an item: with more carried stacks
            // than the base keep count, the extras are what kept this loadout whole.
            if(candidates.size()>base) {
                protection.consumeProtection(player);
                refreshed.run();
                return kept("Your items have been kept. Protected by: "+protection.note()+".");
            }
            return kept("Your items have been kept.");
        }
        List<Row> added=new ArrayList<>();
        Native950DeathRules.Overflow overflow=null;
        if(!seized.isEmpty()) {
            // Wiki "Death (mechanic)": everything Death already held moves into overflow storage, which holds at
            // most 50 items; once it would hold more, the cheapest are permanently destroyed to make room for the
            // more expensive ones. Wiki "Gravestone": this happens on a death that gives Death something new.
            overflow=Native950DeathRules.overflow(state.rows);
            List<Row> next=new ArrayList<>(overflow.kept);
            // Death's deal covers this one death: reclaim cost and gravestone degradation are halved for its rows.
            Native950DeathExtras.State extras;
            try{extras=Native950DeathExtras.read(player);}catch(IllegalArgumentException invalid){extras=Native950DeathExtras.DEFAULT;}
            int newFlags=extras.dealArmed()?FLAG_DEATHS_DEAL:0;
            if(Native950EliteDungeonSpotlight.deathDiscount(player))newFlags|=FLAG_ED_SPOTLIGHT;
            for(Candidate candidate:seized) {
                Row row=candidate.row.withFlags(newFlags);
                next.add(row);added.add(row);
            }
            // This may reject feature-state capacity (an engine limit, not a wiki rule). It must happen BEFORE any
            // carried item is removed or any overflow row is destroyed: both happen in this one write.
            try{write(player,new State(state.warned,next));}
            catch(IllegalArgumentException full){return kept("Your items have been kept because reclaim storage is unavailable.");}
            if(extras.dealArmed()) {
                try{Native950DeathExtras.write(player,extras.withDeal(false));}
                catch(IllegalArgumentException impossible){/* clearing a flag can never exceed the field */}
            }
            for(Candidate candidate:seized)clear(player,candidate);
            // Wiki "Gravestone": the earlier grave disappears once Death's holdings are replaced, grave or no new grave.
            Native950Gravestones.superseded(player);
        }
        // Wiki "Items Kept on Death": never-kept items "will immediately be lost"; drop-on-death items "will be
        // dropped on death and immediately visible to other players". Neither is ranked, protected or held.
        List<Item> destroyed=new ArrayList<>(),dropped=new ArrayList<>(),stayed=new ArrayList<>();
        com.rs.game.WorldTile fell=new com.rs.game.WorldTile(player);
        for(Candidate candidate:lost) {
            clear(player,candidate);
            if(candidate.disposition==Native950DeathRules.Disposition.NEVER)destroyed.add(candidate.original);
            else if(Native950DeathRules.drop(player,fell,candidate.original,true))dropped.add(candidate.original);
            else {restore(player,candidate);stayed.add(candidate.original);}
        }
        // Wiki: the sign/portents "disappear and will not count towards the 5 kept items". Consumption
        // happens only after the durable write, so an aborted death consumes nothing.
        if(candidates.size()>base)protection.consumeProtection(player);
        refreshed.run();
        // MESSAGE_GAME is a byte-sized frame (255 bytes), so each detail is its own short line instead of
        // one long sentence the writer would refuse and drop.
        if(overflow!=null&&overflow.moved>0)
            player.sendMessage("Your "+overflow.moved+" earlier stack"+(overflow.moved==1?"":"s")+" moved to overflow storage at "
                    +OVERFLOW_MULTIPLIER+" times the fee.");
        if(overflow!=null&&!overflow.destroyed.isEmpty())
            player.sendMessage("<col=7E2217>Overflow storage holds "+MAX_OVERFLOW_ROWS+" items; the cheapest "+overflow.destroyed.size()
                    +" were destroyed: "+Native950DeathRules.rowNames(overflow.destroyed)+".");
        if(!destroyed.isEmpty())player.sendMessage("<col=7E2217>Never kept on death, now gone: "+Native950DeathRules.names(destroyed)+".");
        if(!dropped.isEmpty())player.sendMessage("Dropped where you fell: "+Native950DeathRules.names(dropped)+".");
        if(!stayed.isEmpty())player.sendMessage("Kept because the ground there is unavailable: "+Native950DeathRules.names(stayed)+".");
        if(!protection.note().isEmpty())player.sendMessage("Protected by: "+protection.note()+".");
        System.out.println("[Valthyron952] Death rules player="+player.getIndex()+" at "+fell.getX()+","+fell.getY()+","+fell.getPlane()
                +" escrowed="+Native950DeathRules.logRows(added)+" overflowMoved="+(overflow==null?0:overflow.moved)
                +" overflowDestroyed="+(overflow==null?"[]":Native950DeathRules.logRows(overflow.destroyed))
                +" neverDestroyed="+Native950DeathRules.log(destroyed)+" dropped="+Native950DeathRules.log(dropped)
                +" keptGroundUnavailable="+Native950DeathRules.log(stayed));
        if(added.isEmpty())return kept("Your other items have been kept.");
        // Gravestones do not appear in the dangerous Wilderness (wiki "Gravestone"); a grave needs the paired cache.
        if(Native950Gravestones.eligible(player)&&com.rs.cache.Cache.STORE!=null&&com.rs.cache.Cache.isFlatReadOnly()) {
            String grave=Native950Gravestones.place(player,added,protection.respiteTicks);
            if(!grave.isEmpty())player.sendMessage(grave.trim());
            // A worn sign of respite disappears only once its seconds have reached a standing grave.
            if(protection.respiteTicks>0&&Native950Gravestones.active(player)) {
                protection.consumeRespite(player);
                refreshed.run();
            }
        }
        return new Outcome("Death holds "+seized.size()+" item stacks for you: right-click Death in his office and choose Reclaim items"
                +(Native950Gravestones.active(player)?", or reach your gravestone.":"."),seized.size());
    }
    /**
     * r6 deathrules, wiki "Skull (status)": "Skulled players who die in the area will not be given a grave and
     * won't be able to reclaim their items from Death. Instead, all their unprotected items will be dropped on
     * the ground". Death's storage and any gravestone already standing are untouched (wiki "Gravestone": "the
     * gravestone will remain active regardless"); what each unprotected item becomes on the ground is
     * {@link Native950DeathRules#skulledLoss}. Nothing is escrowed, so no office is owed.
     */
    private static Outcome skulledWildernessDeath(Player player,List<Candidate> unprotected,List<Candidate> lost,Runnable refreshed) {
        if(unprotected.isEmpty()&&lost.isEmpty())return kept("Your items have been kept.");
        com.rs.game.WorldTile fell=new com.rs.game.WorldTile(player);
        List<Item> onGround=new ArrayList<>(),gone=new ArrayList<>(),stayed=new ArrayList<>();
        for(Candidate candidate:unprotected) {
            Native950DeathRules.Loss loss=Native950DeathRules.skulledLoss(candidate.original);
            clear(player,candidate);
            if(loss.ground==null){gone.add(candidate.original);continue;}
            if(Native950DeathRules.drop(player,fell,loss.ground,loss.publicly))onGround.add(loss.ground);
            else {restore(player,candidate);stayed.add(candidate.original);}
        }
        for(Candidate candidate:lost) {
            clear(player,candidate);
            if(candidate.disposition==Native950DeathRules.Disposition.NEVER)gone.add(candidate.original);
            else if(Native950DeathRules.drop(player,fell,candidate.original,true))onGround.add(candidate.original);
            else {restore(player,candidate);stayed.add(candidate.original);}
        }
        refreshed.run();
        if(!onGround.isEmpty())player.sendMessage("Dropped where you fell: "+Native950DeathRules.names(onGround)+".");
        if(!gone.isEmpty())player.sendMessage("<col=7E2217>Lost for good: "+Native950DeathRules.names(gone)+".");
        if(!stayed.isEmpty())player.sendMessage("Kept because the ground there is unavailable: "+Native950DeathRules.names(stayed)+".");
        System.out.println("[Valthyron952] Death rules player="+player.getIndex()+" skulled Wilderness death at "+fell.getX()+","+fell.getY()+","+fell.getPlane()
                +" dropped="+Native950DeathRules.log(onGround)+" destroyed="+Native950DeathRules.log(gone)+" keptGroundUnavailable="+Native950DeathRules.log(stayed));
        return kept("You died skulled in the Wilderness: Death holds nothing from this death, and your unprotected items lie where you fell.");
    }
    private static void collect(List<Candidate> rows,List<Candidate> lost,Item[] items,boolean equipment,Policy policy,
            Native950DeathProtection.Plan protection,boolean wornSlots,boolean wilderness,Native950Containers containers) {
        for(int slot=0;slot<items.length;slot++) {
            Item item=items[slot];if(item==null||item.getId()==995)continue;
            // A protection item this death consumes is neither kept nor escrowed (wiki: it disappears).
            if(wornSlots?protection.consumesEquipment(slot):protection.consumesBackpack(slot))continue;
            Native950ItemState state=Native950ItemState.capture(item); // Unsupported metadata throws: the loadout is retained.
            Native950DeathRules.Disposition disposition=policy.disposition(item,wilderness);
            if(disposition==Native950DeathRules.Disposition.NEVER||disposition==Native950DeathRules.Disposition.DROPPED) {
                lost.add(new Candidate(equipment,slot,item,null,disposition));continue;
            }
            if(disposition!=Native950DeathRules.Disposition.CANDIDATE)continue;
            long value=policy.unitValue(item,wilderness);
            if(value<1||fee(value,item.getAmount())>Integer.MAX_VALUE)continue;
            // Items absent from the session catalog cannot be restored by its inventory transaction: they stay carried.
            if(containers!=null&&containers.itemType(item.getId())==null)continue;
            rows.add(new Candidate(equipment,slot,item,new Row(item.getId(),item.getAmount(),value,state),disposition));
        }
    }
    /**
     * Wiki: "The player's three most valuable items are free to retrieve"; "Death will now correctly sort items
     * to be reclaimed based on their reclaim cost". The fee is monotone in the stack's value, so both orders agree.
     */
    private static void rank(List<Candidate> candidates) {
        candidates.sort((a,b)->{
            int byFee=Integer.compare(b.row.fee(),a.row.fee());
            return byFee!=0?byFee:Long.compare(b.row.value(),a.row.value());
        });
    }
    private static boolean changed(Candidate candidate,Item[] backpack,Item[] equipment) {
        Item current=(candidate.equipment?equipment:backpack)[candidate.slot];
        return current!=candidate.original||current.getId()!=candidate.id||current.getAmount()!=candidate.amount;
    }
    private static void clear(Player player,Candidate candidate) {
        if(candidate.equipment)player.getEquipment().getItems().set(candidate.slot,null);
        else player.getInventory().items.set(candidate.slot,null);
    }
    private static void restore(Player player,Candidate candidate) {
        if(candidate.equipment)player.getEquipment().getItems().set(candidate.slot,candidate.original);
        else player.getInventory().items.set(candidate.slot,candidate.original);
    }
    /** What a death right now would take, in the order the death itself ranks it. */
    public static final class Preview {
        public final List<Row> rows; public final long totalFee;
        /** r6 deathrules: carried items the wiki destroys (never kept) or drops on the ground at a death here. */
        public final List<Item> neverKept,dropped;
        Preview(List<Row> rows,long totalFee){this(rows,totalFee,new ArrayList<Item>(),new ArrayList<Item>());}
        Preview(List<Row> rows,long totalFee,List<Item> neverKept,List<Item> dropped){
            this.rows=Collections.unmodifiableList(rows);this.totalFee=totalFee;
            this.neverKept=Collections.unmodifiableList(neverKept);this.dropped=Collections.unmodifiableList(dropped);
        }
    }
    /**
     * The "Items Kept on Death" answer: the stacks beyond the keep count, ranked exactly as
     * {@link #onDeath} ranks them, each priced as the character would actually pay. Reads nothing and
     * writes nothing; a policy or cache failure yields an empty preview rather than a wrong one.
     */
    public static Preview preview(Player player,int keep) {return preview(player,keep,WIKI);}
    static Preview preview(Player player,int keep,Policy policy) {
        List<Row> lost=new ArrayList<>();long total=0;
        if(player==null||!player.isNative950()||keep<0)return new Preview(lost,0);
        Native950DeathProtection.Plan protection;
        try{protection=Native950DeathProtection.plan(player);}
        catch(RuntimeException unavailable){protection=Native950DeathProtection.NOTHING;}
        List<Candidate> candidates=new ArrayList<>(),gone=new ArrayList<>();
        try {
            boolean wilderness=Native950Wilderness.contains(player);
            Native950Containers containers=Native950Skilling.containers(player);
            collect(candidates,gone,player.getInventory().items.getItems(),false,policy,protection,false,wilderness,containers);
            collect(candidates,gone,player.getEquipment().getItems().getItems(),true,policy,protection,true,wilderness,containers);
        }catch(RuntimeException invalid){return new Preview(lost,0);}
        rank(candidates);
        int flags=0;
        try{if(Native950DeathExtras.read(player).dealArmed())flags=FLAG_DEATHS_DEAL;}
        catch(IllegalArgumentException invalid){flags=0;}
        for(int i=keep;i<candidates.size();i++) {
            Row row=candidates.get(i).row.withFlags(flags);
            lost.add(row);total+=reclaimFee(player,row);
        }
        List<Item> never=new ArrayList<>(),dropped=new ArrayList<>();
        for(Candidate candidate:gone)(candidate.disposition==Native950DeathRules.Disposition.NEVER?never:dropped).add(candidate.original);
        return new Preview(lost,total,never,dropped);
    }

    private static final class Candidate {
        final boolean equipment;final int slot,id,amount;final Item original;final Row row;
        final Native950DeathRules.Disposition disposition;
        Candidate(boolean equipment,int slot,Item original,Row row,Native950DeathRules.Disposition disposition){
            this.equipment=equipment;this.slot=slot;this.original=original;this.row=row;this.disposition=disposition;
            this.id=original.getId();this.amount=original.getAmount();
        }
    }

    /** Confirmed exact row only: stale pages cannot reclaim a newly shifted item. No degradation from Death. */
    public static String reclaim(Player player,int index,Row expected) {
        return reclaim(player,index,expected,()->refresh(player,false));
    }
    static String reclaim(Player player,int index,Row expected,Runnable refreshed) {
        if(player==null||!player.isNative950()||player.isDead()||player.isLocked()||!durable(player))
            return "You cannot reclaim items right now.";
        State state;
        try {state=read(player);} catch(IllegalArgumentException invalid) {return "Your reclaim record needs repair; your held items have not changed.";}
        if(index<0||index>=state.rows.size())return "That reclaim item has changed.";
        Row current=state.rows.get(index);
        if(expected==null||!current.equals(expected))return "That reclaim item has changed.";
        Native950Containers containers=Native950Skilling.containers(player);
        if(containers==null)return "Your backpack is not available.";
        // Precompute and capacity-check the smaller replacement before the inventory transaction.
        List<Row> next=new ArrayList<>(state.rows);next.remove(index);
        byte[] encoded=encode(new State(state.warned,next));
        Native950FeatureState replacement=Native950FeatureState.stored(player).with(TAG,encoded);
        Item produced=current.state.materialize(current.id,current.amount);
        // The overflow multiplier, the bought gravestone's claim reduction and Death's deal all land here.
        // The 100-coin minimum, halved and then reduced by at most 5%, can never reach zero.
        int fee=Math.max(1,reclaimFee(player,current));
        boolean moved=current.typed()?exchangeTyped(player,containers,fee,produced)
                :Native950Skilling.exchange(player,new Item[]{new Item(995,fee)},new Item[]{produced});
        if(!moved)return "You need "+fee+" coins and enough backpack space to reclaim that stack.";
        Native950FeatureState.put(player,TAG,replacement.get(TAG));
        Native950Gravestones.released(player,current);
        refreshed.run();
        return "You reclaim "+current.amount+" x "+containers.itemType(current.id).name+".";
    }
    /** Typed products keep their state through the container's own typed-aware exchange. */
    private static boolean exchangeTyped(Player player,Native950Containers containers,int fee,Item produced) {
        if(!containers.ownsInventory(player))return false;
        Item[] items=player.getInventory().items.getItems();int coins=-1;
        for(int slot=0;slot<items.length&&coins<0;slot++)
            if(items[slot]!=null&&items[slot].getId()==995&&items[slot].getAmount()>=fee)coins=slot;
        if(coins<0)return false;
        Native950Containers.EquipmentChange change=containers.prepareItemExchange(new int[]{coins},new int[]{995},new int[]{fee},new Item[]{produced});
        if(change.result.moved==0)return false;
        if(!player.getControlerManager().canDeleteInventoryItem(995,fee)
                ||!player.getControlerManager().canAddInventoryItem(produced.getId(),produced.getAmount()))return false;
        return change.commit().moved>0;
    }
    /** Gravestone retrieval: the exact row leaves and the caller's (degraded) item lands atomically, free. */
    static String release(Player player,Row row,Item produced) {
        return release(player,row,produced,()->refresh(player,false));
    }
    static String release(Player player,Row row,Item produced,Runnable refreshed) {
        if(player==null||!player.isNative950()||player.isDead()||player.isLocked()||!durable(player))
            return "You cannot retrieve items right now.";
        State state;
        try {state=read(player);} catch(IllegalArgumentException invalid) {return "Your reclaim record needs repair; your held items have not changed.";}
        int index=row==null?-1:state.rows.indexOf(row);
        if(index<0)return "That item is no longer held for you.";
        if(produced==null||produced.getId()!=row.id||produced.getAmount()!=row.amount)return "That item has changed.";
        Native950Containers containers=Native950Skilling.containers(player);
        if(containers==null||!containers.ownsInventory(player))return "Your backpack is not available.";
        List<Row> next=new ArrayList<>(state.rows);next.remove(index);
        byte[] encoded=encode(new State(state.warned,next));
        Native950FeatureState replacement=Native950FeatureState.stored(player).with(TAG,encoded);
        Native950Containers.EquipmentChange change=containers.prepareItemExchange(new int[0],new int[0],new int[0],new Item[]{produced});
        if(change.result.moved==0||!player.getControlerManager().canAddInventoryItem(row.id,row.amount)||change.commit().moved==0)
            return "You need enough backpack space to retrieve that stack.";
        Native950FeatureState.put(player,TAG,replacement.get(TAG));
        refreshed.run();
        return "You retrieve "+row.amount+" x "+containers.itemType(row.id).name+".";
    }
    private static void refresh(Player player,boolean equipmentChanged) {
        player.getInventory().refresh();
        if(equipmentChanged) {
            player.getEquipment().refresh();
            Native950MeleeGear.refreshLifeBonus(player);
        }
    }
    /** This authored, cache-verified Death already exists in the Um population; no synthetic spawn.
     *  r6 vitals: the office Death (8867, {@link Native950DeathsOffice#DEATH_NPC}) answers "Talk to" and his
     *  own "Reclaim items" (option 4, wiki "Items Kept on Death": "right-clicking 'Reclaim items' on Death"). */
    public static boolean handles(NPC npc,String option) {
        if(npc==null||option==null)return false;
        String o=option.replace('-',' ');
        if(npc.getId()==DEATH_NPC)return "Talk to".equalsIgnoreCase(o);
        return npc.getId()==Native950DeathsOffice.DEATH_NPC
                &&("Talk to".equalsIgnoreCase(o)||Native950DeathsOffice.RECLAIM_ITEMS.equalsIgnoreCase(o));
    }
    /** True for the office Death's own "Reclaim items" option. */
    public static boolean reclaimOption(NPC npc,int option) {
        String o=npc==null?null:npc.getNative950MenuOption(option);
        return npc!=null&&npc.getId()==Native950DeathsOffice.DEATH_NPC&&o!=null&&Native950DeathsOffice.RECLAIM_ITEMS.equalsIgnoreCase(o);
    }
    private static boolean isDeath(NPC npc){return npc.getId()==DEATH_NPC||npc.getId()==Native950DeathsOffice.DEATH_NPC;}
    public static boolean handles(NPC npc,int option) {return npc!=null&&handles(npc,npc.getNative950MenuOption(option));}
    public static boolean near(Player player,NPC npc) {
        return player!=null&&player.isNative950()&&player.isActive()&&!player.hasFinished()
                &&npc!=null&&isDeath(npc)&&npc.getIndex()>=0&&!npc.hasFinished()&&!npc.isDead()
                &&!npc.isCantInteract()&&com.rs.game.World.getNPCs().get(npc.getIndex())==npc
                &&player.getPlane()==npc.getPlane()&&Native950MeleeCombat.distanceToFootprint(player,npc,npc.getSize())<=3
                &&player.getNextWorldTile()==null&&!player.isDead()&&!player.isLocked();
    }
}
