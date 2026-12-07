package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

/** Modified diviner headwear: 5% chance to retain half the energy while weaving/transmuting, excluding divine charges. */
public final class Native950DivinationWeaving extends Native950ProductionAction {
    static IntUnaryOperator rolls=bound->java.util.concurrent.ThreadLocalRandom.current().nextInt(bound);
    public Native950DivinationWeaving(Native950Production.Recipe recipe,int count){super(recipe,count);if(recipe.skill!=Skills.DIVINATION)throw new IllegalArgumentException("Divination recipe required");}
    @Override protected boolean complete(Player p){boolean done=complete(p,recipe);if(done)p.setNextGraphics(new com.rs.game.Graphics(Native950DivinationProducts.WEAVE_SPOT));return done;} // SKILLS15 divination: weave spot animation (INFERRED)
    static boolean modifier(Player p){
        if(Native950DivinationBoosts.wearing(p,32279))return true;
        for(int id:new int[]{35963,35968,35973,35978})if(Native950DivinationBoosts.wearing(p,id))return Native950SkillingOutfitHistory.modifiedDivinerOwned(p);
        return false;
    }
    static boolean energy(int id){return Native950DivinationProducts.weaveEnergies().contains(id);}
    static boolean charge(Native950Production.Recipe r){for(Item item:r.produced())if(item.getId()==36390)return true;return false;}
    static boolean complete(Player p,Native950Production.Recipe r){
        if(r==null||r.skill!=Skills.DIVINATION||r.refusal(p)!=null)return false;
        Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        WorldTile origin=new WorldTile(p);Object controller=p.getControlerManager().getControler();Object channel=p.getRealChannel();
        Item[] inputs=r.consumed(p),products=r.produced();
        // Equilibrium Divine Druid: weaving costs half the usual energy (rounded down).
        if(Native950LeagueRelics.divineDruid(p)){
            List<Item> halved=new ArrayList<>();
            for(Item item:inputs){
                if(energy(item.getId()))halved.add(new Item(item.getId(),Native950LeagueRelics.weaveEnergyCost(p,item.getAmount())));
                else halved.add(item);
            }
            inputs=halved.toArray(new Item[0]);
        }
        boolean modified=modifier(p);int percent=Native950DivinationBoosts.experiencePercent(p);
        boolean saved=modified&&!charge(r)&&rolls.applyAsInt(100)<5;
        List<Item> outputs=new ArrayList<>();
        for(Item item:Native950DropSocialSettings.productionOutputs(p,r.skill,inputs,products)){
            Native950ItemCatalog.Entry type=Native950Skilling.itemType(p,item.getId());if(type==null)return false;
            if(type.stackable)outputs.add(item);else for(int i=0;i<item.getAmount();i++){if(outputs.size()>=28)return false;outputs.add(new Item(item.getId()));}
        }
        int savedEnergy=0;
        if(saved)for(Item item:inputs)if(energy(item.getId())&&item.getAmount()>1){int n=item.getAmount()/2;savedEnergy+=n;outputs.add(new Item(item.getId(),n));}
        List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();
        for(Item input:inputs){
            int remaining=input.getAmount();
            for(int slot=0;slot<28&&remaining>0;slot++){
                Item held=p.getInventory().getItem(slot);if(held==null||held.getId()!=input.getId())continue;
                if(!Native950ItemState.capture(held).isEmpty())return false;
                int n=Math.min(held.getAmount(),remaining);slots.add(slot);ids.add(input.getId());amounts.add(n);remaining-=n;
            }
            if(remaining>0)return false;
        }
        Native950Containers.EquipmentChange change=c.prepareItemExchange(array(slots),array(ids),array(amounts),outputs.toArray(new Item[0]));
        if(change.result.moved==0)return false;
        for(Item item:inputs)if(!p.getControlerManager().canDeleteInventoryItem(item.getId(),item.getAmount()))return false;
        for(Item item:outputs)if(!p.getControlerManager().canAddInventoryItem(item.getId(),item.getAmount()))return false;
        if(!origin.matches(p)||controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel()
                ||modifier(p)!=modified||Native950DivinationBoosts.experiencePercent(p)!=percent||r.refusal(p)!=null||change.commit().moved==0)return false;
        p.getInventory().refresh();
        if(r.xp>0){double xp=Native950DivinationBoosts.experience(p,r.xp);p.getSkills().addXp(r.skill,xp);Native950SkillingPets.experience(p,r.skill,xp);}
        if(r.secondarySkill()>=0&&r.secondaryXp()>0)p.getSkills().addXp(r.secondarySkill(),r.secondaryXp());
        Native950Tutorial.produced(p,r.skill,inputs,products);
        Native950AchievementEvents.produced(p,r.skill,inputs,products);
        if(savedEnergy>0)p.sendMessage("Your modified diviner's headwear saves some of your divine energy.");
        return true;
    }
    private static int[] array(List<Integer> values){int[] out=new int[values.size()];for(int i=0;i<out.length;i++)out[i]=values.get(i);return out;}
}
