package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import io.netty.channel.Channel;
import java.util.Arrays;

/** The current scripture transcript uses Yes/No and an item result, not a product chooser. */
final class Native950CraftingScripture {
    static final int SCRAPS=40651;
    private static final int[] ORDER={40652,40654,40653}; // Sand, Sea, Sky (2 October 2017).
    private Native950CraftingScripture(){}
    static boolean handles(int id,String option){return id==SCRAPS&&"Restore".equalsIgnoreCase(option);}
    static boolean recipe(Native950Production.Recipe r){return r!=null&&r.label.startsWith("Restore:")&&r.usesInput(SCRAPS);}
    /** Wiki says 'have' but does not identify containers: backpack and bank are the explicit port interpretation. */
    static long[] counts(Player p){
        long[] count=new long[ORDER.length];
        for(Item item:p.getInventory().items.getItems())count(item,count);
        if(p.getBank()!=null&&p.getBank().bankTabs!=null)for(Item[] tab:p.getBank().bankTabs)if(tab!=null)for(Item item:tab)count(item,count);
        return count;
    }
    private static void count(Item item,long[] count){if(item!=null&&item.getAmount()>0)for(int n=0;n<ORDER.length;n++)if(item.getId()==ORDER[n])count[n]+=item.getAmount();}
    static int next(long[] counts){int best=0;for(int n=1;n<ORDER.length;n++)if(counts[n]<counts[best])best=n;return ORDER[best];}
    static void open(Player p,int slot){
        if(!Native950QuestExchange.ready(p)||slot<0||slot>=28)return;
        Item item=p.getInventory().getItem(slot);
        if(item==null||item.getId()!=SCRAPS||item.getAmount()<1||!Native950QuestExchange.ordinary(item))return;
        for(int id:new int[]{SCRAPS,40652,40653,40654})if(!Native950CraftingAssets.item(id))return;
        p.getDialogueManager().startDialogue(new Restore(p,slot,item));
    }
    private static final class Restore extends Dialogue {
        final int slot,amount;final Item item;final Channel owner;final Object controller;final WorldTile origin;final long[] owned;
        boolean result;
        Restore(Player p,int slot,Item item){this.slot=slot;this.item=item;amount=item.getAmount();owner=p.getRealChannel();controller=p.getControlerManager().getControler();origin=new WorldTile(p);owned=counts(p);}
        private boolean live(){return Native950QuestExchange.ready(player)&&player.getRealChannel()==owner&&player.getControlerManager().getControler()==controller
                &&player.getDialogueManager().getDialogue()==this&&origin.matches(player)&&player.getInventory().getItem(slot)==item
                &&item.getId()==SCRAPS&&item.getAmount()==amount&&Native950QuestExchange.ordinary(item)&&Arrays.equals(owned,counts(player));}
        @Override public void start(){
            if(!live()){end();return;}
            if(amount<100){show(SCRAPS,"You need 100 scraps of scripture to restore a blessing.");return;}
            if(player.getSkills().getLevel(Skills.CRAFTING)<92){show(SCRAPS,"You need a Crafting level of 92 to restore a blessing.");return;}
            sendOptionsDialogue("Restore scraps of scripture?","Yes.","No.");
        }
        private void show(int id,String text){result=true;Native950QuestPresentation.itemDialogue(player,id,text);}
        @Override public void run(int face,int component){
            if(player.getDialogueManager().getDialogue()!=this||player.getRealChannel()!=owner)return;
            if(result){if(face==1189&&component==20)end();return;}
            if(face!=1188||(component!=OPTION_1&&component!=OPTION_2))return;
            if(component==OPTION_2||!live()||player.getSkills().getLevel(Skills.CRAFTING)<92){end();return;}
            int output=next(owned);Item[] consumed={new Item(SCRAPS,100)},produced={new Item(output)};
            Native950Containers c=Native950Skilling.containers(player);
            if(c==null||!c.canExchangeItems(consumed,produced)){player.sendMessage("You don't have enough inventory space to do that.");end();return;}
            boolean done=Native950QuestExchange.exchange(player,consumed,produced,()->0,
                    ()->live()&&player.getSkills().getLevel(Skills.CRAFTING)>=92,()->{
                        player.getSkills().addXp(Skills.CRAFTING,1000);
                        Native950SkillingPets.experience(player,Skills.CRAFTING,1000);
                        Native950CraftingBoosts.experience(player,1000);
                    });
            if(player.getDialogueManager().getDialogue()!=this)return;
            if(done)show(output,"You restore the scraps of scripture to create:<br>"+Native950Production.name(output));else end();
        }
        @Override public void finish(){}
    }
}
