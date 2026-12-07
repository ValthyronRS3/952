package com.rs.game.player.client;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Account-bound Ring of forging uses, including the actual Superheat Item cast. */
public final class Native950SmithingForgingRing {
    private Native950SmithingForgingRing() { }
    public static boolean handles(int id,String option){return id==2568&&"Check".equalsIgnoreCase(option);}
    static void verify(){
        Native950QuestPinFile.verify("/native950/smithing-forging-ring-950.properties");
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(2568);
        if(!"Ring of forging".equals(d.name)||!"Check".equalsIgnoreCase(d.getEquipmentOptions()[1]))throw new IllegalStateException("Changed Ring of forging Check action");
    }
    public static void check(Player p){
        if(!Native950HerbloreBag.live(p)||!Native950SmithingBoosts.ringWorn(p))return;verify();
        byte[] state=Native950FeatureState.stored(p).get(Native950SmithingBoosts.TAG);
        if(state!=null&&!Native950SmithingBoosts.validSaved(state)){p.sendMessage("Your ring's saved charge count is unavailable.");return;}
        int left=140-Native950SmithingBoosts.ringCharges(p);
        p.sendMessage("Your ring of forging can smelt "+left+" more iron bar"+(left==1?"":"s")+" before it disintegrates.");
    }
    static Native950ProductionMenu.Choice choice(Player p,Native950Magic.Spell spell,Native950Production.Recipe original){
        verify();Native950Production.Recipe effective=Native950SmithingBoosts.smeltRecipe(p,original);
        if(effective==original)return null;
        Native950Production.Recipe recipe=Native950MagicUtility.recipe(p,spell,effective.consumed(),original.produced(),spell.castExperience(),Skills.MAGIC,spell.level);
        if(recipe==null)return null;Anchor anchor=new Anchor(p);int supply=Native950Magic.elementSupply(p.getEquipment().getWeaponId());
        return new Native950ProductionMenu.Choice("Superheat "+original.label+" (Smithing "+original.level+", "+original.xp+" Smithing XP)",recipe,n->p.getActionManager().setAction(new Native950MagicUtility.Cast(recipe,spell,supply,spell.graphic,Skills.SMITHING,original.level,original.xp,n){
            @Override protected boolean environment(Player player){return anchor.current()&&super.environment(player);}
            @Override protected boolean complete(Player player){return anchor.complete(recipe);}
        }));
    }
    /** The furnace consumes one ore and one account use in the same custody-checked transaction. */
    static boolean smelt(Player p,Native950Production.Recipe recipe){
        verify();Anchor anchor=new Anchor(p);if(!anchor.current()||recipe.refusal(p)!=null)return false;
        Item[] inputs=recipe.consumed(p),outputs=recipe.produced();
        if(inputs.length!=1||inputs[0].getId()!=440||inputs[0].getAmount()!=1||outputs.length!=1||outputs[0].getId()!=2351||outputs[0].getAmount()!=1)return false;
        byte[] bankBefore=Native950FeatureState.stored(p).get(Native950MetalBank.TAG);
        java.util.Map<Integer,Integer> balances=Native950MetalBank.balances(p);int slot=-1;
        for(int i=0;i<28;i++){Item item=p.getInventory().getItem(i);if(item!=null&&item.getId()==440&&Native950MetalBank.ordinary(item)){slot=i;break;}}
        if(slot<0){int ore=balances.getOrDefault(440,0);if(ore<1)return false;if(ore==1)balances.remove(440);else balances.put(440,ore-1);}
        Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        Native950Containers.EquipmentChange plan=c.prepareItemExchange(slot<0?new int[0]:new int[]{slot},slot<0?new int[0]:new int[]{440},slot<0?new int[0]:new int[]{1},outputs);
        if(plan.result.moved==0)return false;int used=Native950SmithingBoosts.ringCharges(p)+1;boolean last=used==140;
        if(last)plan.nextEquipment[Equipment.SLOT_RING]=null;
        if(slot>=0&&!p.getControlerManager().canDeleteInventoryItem(440,1)||!p.getControlerManager().canAddInventoryItem(2351,1))return false;
        if(!anchor.current()||!Arrays.equals(bankBefore,Native950FeatureState.stored(p).get(Native950MetalBank.TAG)))return false;
        byte[] bankAfter=Native950MetalBank.encode(balances),ringAfter=last?null:new byte[]{1,(byte)used};
        // Reserve both saved fields before any item or XP is committed; retain unrelated callback changes.
        Native950FeatureState state=Native950FeatureState.stored(p).with(Native950MetalBank.TAG,bankAfter).with(Native950SmithingBoosts.TAG,ringAfter);
        if(plan.commit().moved==0)return false;
        Native950FeatureState.put(p,Native950MetalBank.TAG,state.get(Native950MetalBank.TAG));
        Native950FeatureState.put(p,Native950SmithingBoosts.TAG,state.get(Native950SmithingBoosts.TAG));
        Native950MetalBank.publish(p);
        if(last){p.getEquipment().refresh(Equipment.SLOT_RING);p.getAppearence().generateAppearenceData();p.sendMessage("Your ring of forging uses up its last charge and disintegrates.");}
        if(recipe.xp>0){Native950ProductionGloves.award(p,Skills.SMITHING,Native950SmithingBoosts.experience(p,recipe.xp));Native950SkillingPets.experience(p,Skills.SMITHING,recipe.xp);}
        Native950InventionSkillDevices.smithed(p,outputs,recipe.xp);
        Native950Tutorial.produced(p,Skills.SMITHING,inputs,outputs);return true;
    }
    private static final class Anchor {
        final Player p;final Item ring;final Native950ItemState ringState;final Object controller,channel;final WorldTile tile;
        byte[] saved;
        Anchor(Player p){this.p=p;ring=p.getEquipment().getItem(Equipment.SLOT_RING);ringState=Native950ItemState.capture(ring);controller=p.getControlerManager().getControler();channel=p.getRealChannel();tile=new WorldTile(p);saved=Native950FeatureState.stored(p).get(Native950SmithingBoosts.TAG);}
        boolean current(){return Native950HerbloreBag.live(p)&&Native950Production.Recipe.ready(p)&&p.getEquipment().getItem(Equipment.SLOT_RING)==ring&&ring!=null&&ring.getId()==2568&&ring.getAmount()==1&&ringState.equals(Native950ItemState.capture(ring))&&controller==p.getControlerManager().getControler()&&channel==p.getRealChannel()&&tile.matches(p)&&(saved==null||Native950SmithingBoosts.validSaved(saved))&&Arrays.equals(saved,Native950FeatureState.stored(p).get(Native950SmithingBoosts.TAG));}
        boolean complete(Native950Production.Recipe recipe){
            if(!current()||recipe.refusal(p)!=null)return false;
            Item[] inputs=recipe.consumed(p),outputs=recipe.produced();List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();
            for(Item wanted:inputs){int remaining=wanted.getAmount();for(int slot=0;slot<28&&remaining>0;slot++){Item held=p.getInventory().getItem(slot);if(held==null||held.getId()!=wanted.getId())continue;if(!Native950ItemState.capture(held).isEmpty())return false;int n=Math.min(remaining,held.getAmount());slots.add(slot);ids.add(held.getId());amounts.add(n);remaining-=n;}if(remaining!=0)return false;}
            Native950Containers.EquipmentChange plan=Native950Skilling.containers(p).prepareItemExchange(ints(slots),ints(ids),ints(amounts),outputs);
            if(plan.result.moved==0)return false;int used=Native950SmithingBoosts.ringCharges(p)+1;boolean last=used==140;
            if(last)plan.nextEquipment[Equipment.SLOT_RING]=null;
            for(Item input:inputs)if(!p.getControlerManager().canDeleteInventoryItem(input.getId(),input.getAmount()))return false;
            for(Item output:outputs)if(!p.getControlerManager().canAddInventoryItem(output.getId(),output.getAmount()))return false;
            if(!current()||plan.commit().moved==0)return false;
            saved=last?null:new byte[]{1,(byte)used};Native950FeatureState.put(p,Native950SmithingBoosts.TAG,saved);
            if(last){p.getEquipment().refresh(Equipment.SLOT_RING);p.getAppearence().generateAppearenceData();p.sendMessage("Your ring of forging uses up its last charge and disintegrates.");}
            p.getSkills().addXp(Skills.MAGIC,recipe.xp);Native950SkillingPets.experience(p,Skills.MAGIC,recipe.xp);Native950Tutorial.produced(p,Skills.MAGIC,inputs,outputs);return true;
        }
    }
    private static int[] ints(List<Integer> values){int[] result=new int[values.size()];for(int i=0;i<result.length;i++)result[i]=values.get(i);return result;}
}
