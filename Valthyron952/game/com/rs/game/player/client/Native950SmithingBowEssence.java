package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.game.player.dialogue.Dialogue;

/** Wiki-confirmed weapon breakdown. Relight My Fire/WGS progression remains an existing unimplemented prerequisite. */
public final class Native950SmithingBowEssence {
    static final int ANVIL=40200,USE_MODE=187;
    // New, used, broken, augmented, essence. No dyed, noted, lent or broken variant is admitted.
    static final int[][] ROWS={{28437,28439,28440,36705,58221},{28441,28443,28444,36707,58221},
        {31725,31727,31728,36715,58219},{31729,31731,31732,36713,58219},{31733,31735,31736,36717,58219}};
    private static final Object PENDING=new Object();private static Object verified;
    private Native950SmithingBowEssence() { }
    static int[] row(int id){for(int[] row:ROWS)if(id==row[0]||id==row[1]||id==row[3])return row;return null;}
    public static boolean accepts(WorldObject object,int id){return object!=null&&object.getId()==ANVIL&&row(id)!=null;}
    static synchronized void verify(){if(verified!=null&&verified==Cache.STORE)return;Native950QuestPinFile.verify("/native950/smithing-bow-essence-950.properties");
        for(int[] row:ROWS){for(int at:new int[]{0,1,3}){ItemDefinitions d=ItemDefinitions.getItemDefinitions(row[at]);if(d.isNoted()||d.getCSOpcode(7809,0)!=row[4])throw new IllegalStateException("Changed bow essence weapon");}
            Integer[] degraded=ItemDefinitions.getItemDefinitions(row[0]).getItemDegradeData();if(degraded==null||degraded.length!=2||degraded[0]!=row[1]||degraded[1]!=row[2]||ItemDefinitions.getItemDefinitions(row[0]).getMaxCharges()!=60000||ItemDefinitions.getItemDefinitions(row[3]).getCSOpcode(5525,0)!=row[0])throw new IllegalStateException("Changed bow weapon family");}
        if(!"Dragonkin anvil".equals(ObjectDefinitions.getObjectDefinitions(ANVIL).name))throw new IllegalStateException("Changed dragonkin anvil");verified=Cache.STORE;}
    static int amount(Item item){if(item==null||item.getAmount()!=1||row(item.getId())==null||!Native950ItemState.supported(item))return 0;int[] row=row(item.getId());InventionData invention=item.getInventionData();ChargesData data=item.getChargesData();
        if(item.getId()==row[3])return invention!=null&&invention.getOriginalItemId()==row[0]&&data==null&&item.getCharges()==0?2:0;
        if(invention!=null)return 0;
        if(data!=null){if(item.getCharges()!=0||data.getOrignalId()!=row[0]||data.getWornId()!=row[1]||data.getBrokenId()!=row[2]||data.getMaxCharges()!=60000||data.getChargesLeft()<1||data.getChargesLeft()>60000)return 0;return data.getChargesLeft()<30000?1:2;}
        // Older supported instances used the top-level charge field; zero with no charge record means full, as ChargesManagerNew does.
        int left=item.getCharges();if(left<0||left>60000||item.getId()==row[0]&&left!=0)return 0;return left>0&&left<30000?1:2;
    }
    static final class Selected {
        final Player p;final WorldObject anvil;final int slot,id,count,output;final Item item;final Native950ItemState state;final Object controller,channel;
        Selected(Player p,WorldObject anvil,int slot){this.p=p;this.anvil=anvil;this.slot=slot;item=p.getInventory().getItem(slot);id=item.getId();count=amount(item);output=row(id)[4];state=Native950ItemState.capture(item);controller=p.getControlerManager().getControler();channel=p.getRealChannel();}
        boolean custody(){try{return p.getRealChannel()!=null&&p.getRealChannel().isActive()&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&p.getInventory().getItem(slot)==item&&item.getId()==id&&item.getAmount()==1&&state.equals(Native950ItemState.capture(item))&&amount(item)==count;}catch(IllegalArgumentException invalid){return false;}}
        boolean ready(){return count>0&&custody()&&Native950QuestExchange.ready(p)&&p.getSkills().getLevel(Skills.SMITHING)>=99&&com.rs.game.World.getObjectWithId(anvil,ANVIL)==anvil&&Native950Mining.inReach(p,anvil);}
    }
    public static boolean capture(Player p,WorldObject anvil,int slot){if(p==null||slot<0||slot>=28)return false;Item item=p.getInventory().getItem(slot);if(item==null||!accepts(anvil,item.getId()))return false;verify();
        if(amount(item)<1){p.sendMessage("That weapon's saved condition is unavailable for this process.");return false;}Selected selected=new Selected(p,anvil,slot);if(!selected.custody())return false;p.getTemporaryAttributtes().put(PENDING,selected);return true;}
    public static void open(Player p,WorldObject anvil,int slot){Object value=p.getTemporaryAttributtes().remove(PENDING);if(!(value instanceof Selected))return;Selected selected=(Selected)value;
        if(selected.p!=p||selected.anvil!=anvil||selected.slot!=slot||!selected.custody()||!Native950QuestExchange.ready(p)||com.rs.game.World.getObjectWithId(anvil,ANVIL)!=anvil||!Native950Mining.inReach(p,anvil))return;
        if(p.getSkills().getLevel(Skills.SMITHING)<99){p.sendMessage("You need level 99 Smithing to break this weapon down.");return;}p.getDialogueManager().startDialogue(new BreakDown(selected));}
    static final class BreakDown extends Dialogue {
        final Selected selected;final WorldTile origin;int stage;BreakDown(Selected selected){this.selected=selected;origin=new WorldTile(selected.p);}
        boolean live(){return player.getDialogueManager().getDialogue()==this&&origin.matches(player)&&selected.ready()&&player.getActionManager().getAction()==null;}
        String sentence(){return "You break down 1x "+Native950Production.name(selected.id)+" into "+selected.count+"x "+Native950Production.name(selected.output)+".";}
        public void start(){if(!live()){end();return;}Native950QuestPresentation.itemDialogue(player,selected.id,"Would you like to break down 1x "+Native950Production.name(selected.id)+" and receive "+selected.count+"x "+Native950Production.name(selected.output)+"?");}
        public void run(int face,int component){if(player.getDialogueManager().getDialogue()!=this)return;if(stage==2){if(face==1189&&component==20)end();return;}if(!live()){end();return;}
            if(stage==0){if(face!=1189||component!=20)return;if(player.getInventory().getFreeSlots()<selected.count-1){stage=2;Native950QuestPresentation.itemDialogue(player,selected.output,"You need at least "+(selected.count-1)+" inventory space to break down your : "+Native950Production.name(selected.id)+".");return;}stage=1;sendOptionsDialogue("Break down your "+Native950Production.name(selected.id)+"?","Yes","No");return;}
            if(face!=1188||(component!=OPTION_1&&component!=OPTION_2))return;if(component==OPTION_2){end();return;}
            Native950Containers c=Native950Skilling.containers(player);if(c==null||!c.ownsInventory(player)){end();return;}Item[] products=new Item[selected.count];for(int i=0;i<products.length;i++)products[i]=new Item(selected.output);
            Native950Containers.EquipmentChange change=c.prepareItemExchange(new int[]{selected.slot},new int[]{selected.id},new int[]{1},products);boolean allowed=change.result.moved>0&&player.getControlerManager().canDeleteInventoryItem(selected.id,1);
            if(allowed)allowed=player.getControlerManager().canAddInventoryItem(selected.output,selected.count);
            if(!allowed||!live()||Native950Skilling.containers(player)!=c||change.commit().moved<1){if(player.getDialogueManager().getDialogue()==this)end();return;}
            String message=sentence();end();player.sendMessage(message);Native950GatheringPopups.centre(player,message);
        }
        public void finish() { }
    }
}
