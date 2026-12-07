package com.rs.game.player.client;
import com.rs.game.Animation;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.*;
/**
 * Inventory Crafting loop. One atomic exchange per completion, plus the three Crafting-specific
 * mechanics the shared production loop does not have: a thread spool that lasts five completions
 * (four for hard-leather products, RS Wiki: Thread), the semi-precious gem crush roll below Crafting
 * 50 (RS Wiki: Crushed gem), and the urn rune step whose single experience point belongs to the
 * urn's own skill rather than to Crafting.
 */
public final class Native950CraftingAction extends Action {
    /** The former session key is read once for compatibility; partial spools now share the character checkpoint. */
    static final String THREAD_KEY="native950.crafting.threadUsesLeft";
    public static final int THREAD_TAG=203;
    static java.util.function.IntSupplier capeRolls=()->com.rs.utils.Utils.random(10000);
    private final Native950Production.Recipe recipe;private int remaining;private boolean reported;
    public Native950CraftingAction(Native950Production.Recipe recipe,int quantity){if(recipe==null||quantity<1||quantity>10000)throw new IllegalArgumentException();this.recipe=recipe;remaining=quantity;}
    public static boolean validThreadSaved(byte[] data){return data!=null&&data.length==2&&data[0]==1&&data[1]>=0&&data[1]<=5;}
    static int threadLeft(Player p){
        byte[] data=Native950FeatureState.stored(p).get(THREAD_TAG);
        if(data!=null)return validThreadSaved(data)?data[1]:0;
        Object value=p.getTemporaryAttributtes().get(THREAD_KEY);
        if(!(value instanceof Integer))return 0;
        int left=Math.max(0,Math.min(5,(Integer)value));try{setThreadLeft(p,left);}catch(IllegalArgumentException full){ }return left;
    }
    static void setThreadLeft(Player p,int left){
        byte[] old=Native950FeatureState.stored(p).get(THREAD_TAG);if(old!=null&&!validThreadSaved(old))return;
        left=Math.max(0,Math.min(5,left));Native950FeatureState.put(p,THREAD_TAG,left==0?null:new byte[]{1,(byte)left});
        p.getTemporaryAttributtes().remove(THREAD_KEY);
    }
    /** Reserve the field before material callbacks, so successful crafting can always save its remainder. */
    private boolean canSaveThread(Player p,int left){
        byte[] old=Native950FeatureState.stored(p).get(THREAD_TAG);if(old!=null&&!validThreadSaved(old))return false;
        try{Native950FeatureState.stored(p).with(THREAD_TAG,new byte[]{1,(byte)left});if(old==null)Native950FeatureState.put(p,THREAD_TAG,new byte[]{1,0});return true;}
        catch(IllegalArgumentException full){return false;}
    }
    /** The last use of a spool also consumes the reel itself, so it joins the atomic exchange. */
    private Native950Production.Recipe current(Player p){
        // Crafting cape perk: "provides unlimited thread and removes the need for thread" (Crafting wiki pass).
        if(Native950SkillcapePerks.crafting(p))return Native950CraftingWikiPass.withoutThread(recipe);
        if(!Native950CraftingFourthPass.usesThread(recipe))return recipe;
        byte[] saved=Native950FeatureState.stored(p).get(THREAD_TAG);
        if(saved!=null&&!validThreadSaved(saved))return recipe.withGate(player->"Your saved thread-spool state is unavailable.");
        int left=threadLeft(p);
        if(left<=0)left=Native950CraftingFourthPass.threadUses(recipe);
        if(!canSaveThread(p,left-1))return recipe.withGate(player->"Your thread-spool progress cannot be saved right now.");
        if(left>1)return recipe;
        // withExtraInput keeps the interchangeable inputs and the secondary skill gate of the row;
        // rebuilding the recipe by hand dropped both on exactly the spool-exhausting completion.
        return recipe.withExtraInput(new Item(Native950CraftingFourthPass.THREAD,1));
    }
    private void advanceThread(Player p){
        if(!Native950CraftingFourthPass.usesThread(recipe)||Native950SkillcapePerks.crafting(p))return;
        int left=threadLeft(p);
        if(left<=0)left=Native950CraftingFourthPass.threadUses(recipe);
        setThreadLeft(p,left-1);
    }
    /** A failed semi-precious cut still consumes the gem, produces a crushed gem and awards its XP. */
    private Native950Production.Recipe crushed(Native950Production.Recipe base){
        return new Native950Production.Recipe(base.label,base.skill,base.level,
                Native950CraftingFourthPass.crushedXp(base.consumed()[0].getId()),base.animation,base.delay,
                base.consumed(),new Item[]{new Item(Native950CraftingFourthPass.CRUSHED_GEM,1)},base.tools());
    }
    private Native950Production.Recipe rolled(Player p,Native950Production.Recipe base){
        if(!Native950CraftingFourthPass.crushable(base))return base;
        int uncut=base.consumed()[0].getId();
        if(Native950CraftingFourthPass.cutSucceeds(uncut,p.getSkills().getLevel(Skills.CRAFTING),com.rs.utils.Utils.random(2550001)))return base;
        return crushed(base);
    }
    @Override public boolean start(Player p){String refusal=current(p).refusal(p);if(refusal!=null){p.sendMessage(refusal);return false;}setActionDelay(p,1);return true;}
    @Override public boolean process(Player p){if(remaining<1)return false;String reason=current(p).refusal(p);if(reason!=null&&!reported&&Native950Production.Recipe.ready(p)){p.sendMessage(reason);reported=true;}return reason==null;}
    @Override public int processWithDelay(Player p){
        if(!process(p))return -1;
        Native950Production.Recipe use=Native950CraftingWikiPass.atCompletion(p,rolled(p,current(p)));
        if(!use.complete(p))return -1;
        remaining--;advanceThread(p);
        if(use.produced().length>0&&use.produced()[0].getId()==21526)p.sendFilteredMessage("You string the teeth onto a necklace. It looks snazzy.");
        int reward=Native950CraftingFourthPass.rewardSkill(recipe);
        if(reward>=0){double xp=Native950CraftingFourthPass.rewardXp(recipe);if(xp>0)p.getSkills().addXp(reward,xp);}
        if(use.produced().length>0&&use.produced()[0].getId()==Native950CraftingFourthPass.CRUSHED_GEM)p.sendMessage("You accidentally crush the gem.");
        else{
            Native950CraftingChisel.completed(p,use);
            Native950PortableCrafter.completed(p,use); // beside an attuned portable crafter: +10% XP and saves
            if(recipe.label.startsWith("Cut gem:")&&Native950SkillcapePerks.crafting(p)&&capeRolls.getAsInt()<Native950CraftingWikiPass.CAPE_CUT_ALL_IN_10000)
                remaining-=Native950CraftingWikiPass.cutAll(p,recipe);
        }
        p.setNextAnimation(new Animation(Native950CraftingSkills15.sequence(p,recipe))); // SKILLS15 crafting: crystal-chisel gem sequences
        return Native950Skilling.cadence(recipe.delay);
    }
    @Override public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}
}
