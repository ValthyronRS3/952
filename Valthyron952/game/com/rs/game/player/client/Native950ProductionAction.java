package com.rs.game.player.client;
import com.rs.game.Animation;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;

/** A bounded ordinary recipe loop on the original910 ActionManager and Skills pipeline. */
public class Native950ProductionAction extends Action {
    protected final Native950Production.Recipe recipe;
    private int remaining;
    protected boolean reported;
    // SKILLS15 coordinator: the retail Make-X progress window (1251) follows every run; XP shown = the skill's real gain since start.
    private int made;
    private boolean windowOpened;
    private double xpBefore, secondaryXpBefore;
    public Native950ProductionAction(Native950Production.Recipe recipe,int repetitions) {
        if(recipe==null||repetitions<1||repetitions>10000)throw new IllegalArgumentException("Invalid production amount");
        this.recipe=recipe;this.remaining=repetitions;
    }
    /** Widens Make-X when Production Master batch processing is active. */
    public Native950ProductionAction(Player player,Native950Production.Recipe recipe,int repetitions) {
        this(recipe,Native950LeagueRelics.productionBatchSize(player,recipe,repetitions));
    }
    protected boolean environment(Player player){return true;}
    /**
     * Whether this run opens Make-X progress interface 1251. Skilling Make-X does; Magic utility casts
     * (High/Low Alchemy, Superheat, enchant, ...) are animation-only on retail and must not.
     */
    protected boolean showsProgress(){return true;}
    /**
     * Whether {@link #processWithDelay} plays the recipe animation after each completion.
     * Magic utility casts play their animation when the cast starts (and between repeats) instead.
     */
    protected boolean animatesOnComplete(){return true;}
    /** Subclasses may apply a hidden level boost (crystal saw) to the requirement check only. */
    protected int effectiveLevel(Player player){return Native950LeagueRelics.productionLevel(player,recipe.skill,player.getSkills().getLevel(recipe.skill));}
    @Override public boolean start(Player player) {
        String refusal=recipe.refusal(player,effectiveLevel(player));
        if(refusal!=null){player.sendMessage(refusal);return false;}
        if(!environment(player))return false;
        // SKILLS15 coordinator: the first product lands after the recipe's full tick count (RS3 Make-X), not one tick after Make;
        // the engine delay is ticks-1 (ActionManager counts the delay down, then processes on the next tick).
        setActionDelay(player,delay(player));
        xpBefore=player.getSkills().getXp(recipe.skill);secondaryXpBefore=recipe.secondarySkill()>=0?player.getSkills().getXp(recipe.secondarySkill()):0;
        return true;
    }
    @Override public boolean process(Player player) {
        if(remaining<1||!environment(player))return false;
        // SKILLS15 coordinator: the progress window opens on the run's first manager-driven tick (after the Make-X window has
        // closed its host); a run driven by hand (tests calling start/processWithDelay directly) never opens or leaks it.
        if(showsProgress()&&!windowOpened&&player.getActionManager().getAction()==this){windowOpened=true;
            Native950ProductionProgress.open(player,this,recipe.produced().length>0?recipe.produced()[0].getId():-1,remaining,delay(player)+1);}
        String reason=recipe.refusal(player,effectiveLevel(player));
        if(reason!=null&&!reported&&Native950Production.Recipe.ready(player)){player.sendMessage(reason);reported=true;}
        return reason==null;
    }
    /** Subclasses may widen one completion's material exchange; the default is the recipe's own. */
    protected boolean complete(Player player){return recipe.complete(player,effectiveLevel(player));}
    /** Subclasses may make one completion's timing depend on the player (level-gated speed milestones). */
    protected int delay(Player player){return recipe.skill==com.rs.game.player.Skills.HERBLORE?Native950HerbloreSkills11P2.delay(player,recipe,recipe.delay):Native950FiremakingProduction.adjustDelay(player,recipe,recipe.delay);} // SKILLS11P2 herblore: Wasteless Herblore 1-in-8 speed-up
    @Override public int processWithDelay(Player player) {
        if(!process(player))return -1;
        if(!Native950FletchingMasterwork.prepare(player,recipe))return -1;
        int batch=Native950LeagueRelics.productionBatchTick(player,recipe)?Math.min(remaining,Math.max(1,player.getInventory().getFreeSlots()+1)):1;
        for(int b=0;b<batch;b++){
            if(!complete(player)){if(!reported){player.sendMessage("You cannot use these materials here.");reported=true;}
                return player.getActionManager().getAction()!=null&&player.getActionManager().getAction()!=this?0:-1;
            }
            Native950LeagueRelics.productionSpiritRoll(player,recipe.skill);
            Native950CookingItems.produced(player,recipe);
            Native950FiremakingProduction.produced(player,recipe);
            Native950FletchingPerks.produced(player,recipe);
            Native950ArchaeologyRelicEffects.produced(player,recipe);
            remaining--;made++;
            if(remaining<1)break;
        }
        Native950ProductionProgress.progress(player,this,remaining,player.getSkills().getXp(recipe.skill)-xpBefore,
                recipe.secondarySkill()>=0?player.getSkills().getXp(recipe.secondarySkill())-secondaryXpBefore:0);
        if(animatesOnComplete()&&recipe.animation>=0)player.setNextAnimation(new Animation(Native950FletchingSkills15.animation(player,recipe)));
        if(Native950ArchaeologyRelicEffects.spiritWeaver(player,recipe))return 4;
        return delay(player);
    }
    @Override public void stop(Player player) {
        Native950ProductionProgress.close(player,this); // SKILLS15 coordinator
        player.setNextAnimation(new Animation(-1));setActionDelay(player,1);
    }
}
