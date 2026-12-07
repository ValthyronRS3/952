package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.function.BooleanSupplier;

/** One independently replayable diamond branch; all durable state stays in the quest row. */
abstract class Native950QDesertBranch implements Native950QuestModule {
    final Native950QDesertTreasure q;
    final int shift, width, mask, completeState;
    Native950QDesertBranch(Native950QDesertTreasure q,int shift,int width) {
        this.q=q;this.shift=shift;this.width=width;completeState=(1<<width)-1;mask=completeState<<shift;
    }
    @Override public final int key(){return Native950QDesertTreasure.KEY;}
    @Override public final int status(Player p){return q.status(p);}
    @Override public final boolean start(Player p){return false;}
    @Override public void publish(Player p) { }
    final boolean ready(Player p){return q.ready(p);}
    final int state(Player p){return q.stage(p)<Native950QDesertTreasure.MIRRORS?0:(q.flags(p)&mask)>>>shift;}
    boolean validState(int state){return state>=0&&state<=completeState;}
    abstract int diamondId();
    final int flags(Player p,int next){if(!validState(next))throw new IllegalArgumentException("Desert branch state "+next);return (q.flags(p)&~mask)|(next<<shift);}
    final void state(Player p,int next){q.set(p,q.stage(p),flags(p,next));}
    final boolean finished(Player p){return q.valid(p)&&state(p)==completeState;}
    final boolean exchange(Player p,Item[] take,Item[] give,int next,BooleanSupplier guard){
        int nextFlags=flags(p,next);if(!q.legalRow(q.stage(p),nextFlags))return false;
        return Native950QuestExchange.exchange(p,take,give,()->q.word(p),()->ready(p)&&guard.getAsBoolean(),()->q.set(p,q.stage(p),nextFlags));
    }
    final boolean reclaimDiamond(Player p,BooleanSupplier guard){
        if(!finished(p)||q.installed(p,diamondId())||Native950QuestExchange.owns(p,diamondId()))return false;
        boolean done=Native950QuestExchange.exchange(p,new Item[0],new Item[]{new Item(diamondId())},()->q.word(p),()->finished(p)&&!q.installed(p,diamondId())&&!Native950QuestExchange.owns(p,diamondId())&&guard.getAsBoolean(),()->{});
        if(done)Native950QDesertStranger.received(p,q,diamondId(),true);else p.sendMessage("Make room in your backpack for the diamond.");return done;
    }
}
