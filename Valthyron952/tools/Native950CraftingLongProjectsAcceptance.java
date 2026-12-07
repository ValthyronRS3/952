package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Native selection, exact cadence, saved unfinished items and adverse transaction callbacks. */
public final class Native950CraftingLongProjectsAcceptance {
    private static int checks;
    private static final int[][] ROWS={{59074,59075,125,1},{59077,59078,125,1},{59080,59081,250,1},{60528,60529,125,0},{60531,60532,125,0},{60534,60535,250,0},{59086,59087,125,0},{60539,60540,125,0},{60540,60541,125,0}};
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(300,TimeUnit.SECONDS);
        System.out.println("PASS: saved long Crafting "+checks+" checks");
    }
    private static Native950Production.Recipe recipe(int id){for(Native950Production.Recipe r:Native950Crafting.recipes())if(r.produced()[0].getId()==id)return r;throw new AssertionError("Missing "+id);}
    private static void supplies(Native950ProductionUiAcceptance.Fixture f,Native950Production.Recipe r,int quantity){f.clear();f.level(Skills.CRAFTING,110);for(Item item:r.consumed())f.give(item.getId(),item.getAmount()*quantity);for(int tool:r.tools())f.give(tool,1);f.run(2);}
    private static void choose(Native950ProductionUiAcceptance.Fixture f,int product,int quantity){
        check(f.menu().isNativeOpen(),"Authored native Make-X for "+product);Native950ProductionUiCatalog.Category category=Native950ProductionUiCatalog.byId(f.menu().currentCategoryId());int index=-1;
        for(int n=0;n<category.displayIds.length;n++)if(category.displayIds[n]==product)index=n;
        check(index>=0,"Actual selected category contains product "+product+" category="+category.id);
        f.nativeButton(1371,22,1+4*index,product);check(f.menu().selectedDisplayId()==product&&f.menu().maximumQuantity()>=quantity,"Live project native bounds "+product);
        f.nativeButton(1371,20,quantity-1,-1);f.response(1370,30);
    }
    private static void open(Native950ProductionUiAcceptance.Fixture f,int[] row,WorldObject loom,boolean resume){
        if(row[3]==1){f.object(loom,2);f.run(2);}else if(resume||row[0]==59086||row[0]==60539||row[0]==60540)f.button(row[0],1);
        else {Item[] in=recipe(row[1]).consumed();f.use(in[0].getId(),in[1].getId());}
    }
    private static Item held(Native950ProductionUiAcceptance.Fixture f,int id){return f.player.getInventory().getItem(f.slot(id));}
    private static void run(Native950ProductionUiAcceptance.Fixture f)throws Exception {
        Native950CraftingLongProjects.verify();Native950CraftingMasterworkAcceptance.earned(f);byte[] earned=Native950FeatureState.stored(f.player).get(212);
        for(int[] row:ROWS){Native950Production.Recipe recipe=recipe(row[1]);supplies(f,recipe,1);WorldObject loom=row[3]==1?f.station(787):null;double xp=f.xp(Skills.CRAFTING);
            open(f,row,loom,false);choose(f,row[1],1);f.run(3);
            check(f.xp(Skills.CRAFTING)==xp&&f.amount(row[1])==0,"No premature first progress or XP "+row[1]);f.run(1);
            check(Native950CraftingLongProjects.progress(held(f,row[0]))==1&&f.xp(Skills.CRAFTING)==xp+10,"Four-tick first receipt "+row[1]);
            for(Item input:recipe.consumed())if(input.getId()!=row[0])check(f.amount(input.getId())==0,"Initial material consumed exactly once "+input.getId());
            f.run(96);check(Native950CraftingLongProjects.progress(held(f,row[0]))==25&&f.xp(Skills.CRAFTING)==xp+250,"Twenty-five steps at100ticks "+row[1]);
            f.input.walking();Item saved=Native950ItemState.decode(Native950ItemState.capture(held(f,row[0])).encode()).materialize(row[0],1);
            check(Native950CraftingLongProjects.progress(saved)==25&&Arrays.equals(Native950ItemVariables.of(saved),new int[]{0,25}),"Saved typed state and native tooltip progress "+row[1]);
            Native950Containers c=Native950Skilling.containers(f.player);int slot=f.slot(row[0]);check(c.deposit(slot,row[0],1).moved==1,"Bank exact unfinished item "+row[0]);
            int bank=-1;for(int n=0;n<f.player.getBank().bankTabs[0].length;n++){Item item=f.player.getBank().bankTabs[0][n];if(item.getId()==row[0]&&Native950ItemState.same(item,saved)){bank=n;break;}}
            check(bank>=0&&c.withdraw(bank,row[0],1).moved==1,"Withdraw same saved project "+row[0]);f.run(2);
            if(row[1]==59075){
                java.util.List<com.rs.network.protocol.modern950.Native950Packets.Packet> packets=new java.util.ArrayList<>();
                f.channel.pipeline().addLast("long-wire",new io.netty.channel.ChannelOutboundHandlerAdapter(){public void write(io.netty.channel.ChannelHandlerContext ctx,Object msg,io.netty.channel.ChannelPromise promise)throws Exception{if(msg instanceof com.rs.network.protocol.modern950.Native950Packets.Packet)packets.add((com.rs.network.protocol.modern950.Native950Packets.Packet)msg);super.write(ctx,msg,promise);}});
                java.lang.reflect.Method send=Native950Interactions.class.getDeclaredMethod("sendInventory");send.setAccessible(true);send.invoke(f.input);f.drain();
                java.lang.reflect.Method last=Native950ItemVariablesAcceptance.class.getDeclaredMethod("last",List.class,int.class);last.setAccessible(true);
                @SuppressWarnings("unchecked") Map<Integer,int[]> wire=(Map<Integer,int[]>)last.invoke(null,packets,93);
                check(Arrays.equals(wire.get(f.slot(row[0])),new int[]{0,25}),"Actual inventory packet publishes authored55926 progress");f.channel.pipeline().remove("long-wire");
                while(f.player.getInventory().getFreeSlots()>0)f.give(1511,1);
            }

            if(row[3]==1){f.useObject(row[0],f.slot(row[0]),1473<<16|5,loom);f.run(2);}else open(f,row,loom,true);
            choose(f,row[1],1);f.run((row[2]-25)*4-1);check(f.amount(row[1])==0,"No early final output "+row[1]);f.run(1);
            check(f.amount(row[1])==1&&f.xp(Skills.CRAFTING)==xp+row[2]*10,"Exact final item and per-step total XP "+row[1]);
            check(held(f,row[1]).getCharges()==0&&held(f,row[1]).getAttributes()==null,"Finished item clears preceding project state "+row[1]);
        }
        int[] elastic=ROWS[3];Native950Production.Recipe elasticRecipe=recipe(elastic[1]);supplies(f,elasticRecipe,1);
        WorldObject crafter=f.station(106594);f.object(crafter,1);f.run(2);f.input.walking();
        Item[] elasticInputs=elasticRecipe.consumed();f.use(elasticInputs[0].getId(),elasticInputs[1].getId());choose(f,elastic[1],1);double portableXp=f.xp(Skills.CRAFTING);f.run(500);
        check(f.amount(elastic[1])==1&&f.xp(Skills.CRAFTING)==portableXp+1375,"Existing portable10percent bonus follows each committed long-project XP step");
        int[] white=ROWS[0];Native950Production.Recipe r=recipe(white[1]);supplies(f,r,2);WorldObject loom=f.station(787);double xp=f.xp(Skills.CRAFTING);
        open(f,white,loom,false);choose(f,white[1],2);f.run(1000);
        check(f.amount(white[1])==2&&f.xp(Skills.CRAFTING)==xp+2500,"Native Make2 spans two independent125-step projects");
        for(int mode=0;mode<9;mode++){
            supplies(f,r,1);Native950FeatureState.put(f.player,212,earned);WorldObject station=f.station(787);open(f,white,station,false);choose(f,white[1],1);
            final int test=mode;final boolean[] once={false};final Action[] original={f.player.getActionManager().getAction()};Action replacement=new Native950CraftingBowProjectsAcceptance.Replacement();
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){if(once[0])return true;once[0]=true;
                if(test==0)return false;if(test==1){int slot=player.getInventory().items.lookupSlot(59001);player.getInventory().items.set(slot,new Item(59001,50));}
                if(test==2)Native950FeatureState.put(player,212,new byte[]{1,0,0});if(test==3)player.getSkills().set(Skills.CRAFTING,109);
                if(test==4)player.setLocation(player.getX()+1,player.getY(),player.getPlane());if(test==5)player.getActionManager().setAction(replacement);
                if(test==6){World.removeObject(station);WorldObject copy=new WorldObject(station);World.spawnObject(copy);f.stations.add(copy);}
                if(test==7)player.getControlerManager().removeControlerWithoutCheck();
                if(test==8)check(original[0].processWithDelay(player)==0,"Recursive project receipt is refused");return true;}});
            // Capture the controller before constructing the action so callbacks, not an earlier owner change, exercise the guard.
            f.player.getActionManager().forceStop();check(Native950CraftingLongProjects.start(f.player,r,station,1),"Guarded fixture starts with its controller");original[0]=f.player.getActionManager().getAction();
            xp=f.xp(Skills.CRAFTING);f.run(4);
            if(mode==8)check(f.amount(white[0])==1&&Native950CraftingLongProjects.progress(held(f,white[0]))==1&&f.xp(Skills.CRAFTING)==xp+10,"Reentry produces one point only");
            else {check(f.amount(white[0])==0&&f.amount(white[1])==0&&f.xp(Skills.CRAFTING)==xp&&f.amount(52329)==10,"Callback refuses without material/XP receipt "+mode);if(mode==5)check(f.player.getActionManager().getAction()==replacement,"Replacement action survives refused old receipt");}
            f.player.getControlerManager().removeControlerWithoutCheck();
        }
        Native950FeatureState.put(f.player,212,earned);
        supplies(f,r,1);loom=f.station(787);open(f,white,loom,false);choose(f,white[1],1);f.run(4);f.input.walking();f.player.getSkills().set(Skills.CRAFTING,109);open(f,white,loom,true);
        check(f.menu().maximumQuantity()==0,"Drained110 requirement prevents resuming saved cloth");
    }
    private static void check(boolean value,String text){checks++;if(!value)throw new AssertionError(text);}
}
