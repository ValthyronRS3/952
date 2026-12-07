package com.rs.game.player.client;
import com.rs.game.Animation;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;

/** A bounded ordinary recipe loop on the original910 ActionManager and Skills pipeline. */
public class Native950ProductionAction extends Action {
    protected final Native950Production.Recipe recipe;
    private int remaining;
    protected boolean reported;
    public Native950ProductionAction(Native950Production.Recipe recipe,int repetitions) {
        if(recipe==null||repetitions<1||repetitions>10000)throw new IllegalArgumentException("Invalid production amount");
        this.recipe=recipe;this.remaining=repetitions;
    }
    protected boolean environment(Player player){return true;}
    /** Subclasses may apply a hidden level boost (crystal saw) to the requirement check only. */
    protected int effectiveLevel(Player player){return player.getSkills().getLevel(recipe.skill);}
    @Override public boolean start(Player player) {
        String refusal=recipe.refusal(player,effectiveLevel(player));
        if(refusal!=null){player.sendMessage(refusal);return false;}
        if(!environment(player))return false;
        setActionDelay(player,1);return true;
    }
    @Override public boolean process(Player player) {
        if(remaining<1||!environment(player))return false;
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
        if(!complete(player)){if(!reported){player.sendMessage("You cannot use these materials here.");reported=true;}return -1;}
        Native950CookingItems.produced(player,recipe);
        Native950FiremakingProduction.produced(player,recipe);
        Native950FletchingPerks.produced(player,recipe); // crystal knife effects, Fletching cape perk
        Native950ArchaeologyRelicEffects.produced(player,recipe); // BIG8P2 archaeology: Spirit Weaver relic (+50% pouch XP)
        remaining--;
        if(recipe.animation>=0)player.setNextAnimation(new Animation(recipe.animation));
        if(Native950ArchaeologyRelicEffects.spiritWeaver(player,recipe))return 4; // BIG8P2 archaeology: Spirit Weaver, one pouch every 4 ticks
        return delay(player);
    }
    @Override public void stop(Player player) {
        player.setNextAnimation(new Animation(-1));setActionDelay(player,1);
    }
}
