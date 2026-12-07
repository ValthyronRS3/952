package com.rs.game.player.client;
import com.rs.game.player.Player;
import com.rs.game.player.content.Pots;
import java.util.function.DoubleSupplier;

/** Ordinary juju Woodcutting: 10% per cut log, thirty seconds of banking, lost at logout. */
public final class Native950WoodcuttingJuju {
    private static final Object KEY=new Object();
    static DoubleSupplier rolls=()->java.util.concurrent.ThreadLocalRandom.current().nextDouble();
    private Native950WoodcuttingJuju(){ }
    private static final class State {final Object channel;final long until;State(Player p,long until){channel=p.getRealChannel();this.until=until;}}
    private static State state(Player p){
        Object raw=p.getTemporaryAttributtes().get(KEY);if(!(raw instanceof State))return null;State s=(State)raw;
        if(p.getRealChannel()!=s.channel||p.getRealChannel()==null||!p.getRealChannel().isActive()||Native950Abilities.clock(p)>=s.until){p.getTemporaryAttributtes().remove(KEY);return null;}return s;
    }
    public static boolean active(Player p){return p!=null&&state(p)!=null;}
    static void forget(Player p){if(p!=null)p.getTemporaryAttributtes().remove(KEY);}
    static final class Offer {
        final Player p;final State before;final Object channel,manager;final long tick;final boolean triggered,banking;
        Offer(Player p,int logs,boolean roll){
            this.p=p;before=state(p);channel=p.getRealChannel();manager=p.jujuPotions;tick=Native950Abilities.clock(p);
            boolean trigger=false;
            if(before==null&&roll&&p.jujuPotions!=null&&p.jujuPotions.isActive(Pots.Effects.WOODCUTTING_JUJU))
                for(int i=0;i<logs&&!trigger;i++)trigger=rolls.getAsDouble()<.1;
            triggered=trigger;banking=logs>0&&(before!=null||trigger);
        }
        boolean current(){return p.getRealChannel()==channel&&Native950Abilities.clock(p)==tick&&p.getTemporaryAttributtes().get(KEY)==before&&(!triggered||p.jujuPotions==manager&&p.jujuPotions.isActive(Pots.Effects.WOODCUTTING_JUJU));}
        void complete(){if(triggered){p.getTemporaryAttributtes().put(KEY,new State(p,tick+50));p.sendMessage("A wood spirit appears and offers to carry your next few logs to the bank.",true);}}
    }
    static Offer prepare(Player p,int logs,boolean roll){return new Offer(p,logs,roll);}
}
