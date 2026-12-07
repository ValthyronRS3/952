package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import java.security.MessageDigest;

/** Practical milk/flour instructions for the current ordinary Cook's Assistant ingredients. */
public final class Native950IngredientGuides {
    public static final int MILLIE=3806,GILLIE=3807;
    private static Object verifiedStore;
    private Native950IngredientGuides(){}
    public static synchronized void verifyCacheBindings(){
        if(verifiedStore==Cache.STORE)return;if(!Cache.isFlatReadOnly())throw new IllegalStateException("Selected cache required");
        int[] ids={MILLIE,GILLIE};String[] names={"Millie Miller","Gillie Groats"};
        String[] hashes={"afc972b3d394621566d1a45d480f252aecfd32dfc3e3551ae9abc8b73c2d8e35","ff962590d8f6020e74a65fb4de2ce1ffa4079a67355754448a5d402c0bb57d04"};
        try{for(int i=0;i<ids.length;i++){
            byte[] bytes=Cache.STORE.getIndexes()[18].getFile(ids[i]>>>7,ids[i]&127);if(bytes==null)throw new IllegalStateException("Missing ingredient guide");
            StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))hash.append(String.format("%02x",b&255));
            NPCDefinitions d=NPCDefinitions.decodeStrict947(ids[i],bytes,null);
            if(!hashes[i].equals(hash.toString())||!names[i].equals(d.name)||d.transformTo!=null||!"Talk to".equals(d.menuOptions[0]))throw new IllegalStateException("Changed ingredient guide "+ids[i]);
        }}catch(Exception e){throw new IllegalStateException("Ingredient guide cache verification failed",e);}verifiedStore=Cache.STORE;
    }
    /** True when this exact (id, tile) is the miller {@link #populateRegion} authors. */
    static boolean isAuthoredRow(int npcId,int x,int y,int plane){
        return npcId==MILLIE&&plane==0&&x==3169&&y==3306;
    }
    /** Millie is absent from the old spawn JSON and the Lumbridge overlay. The current wiki anchor3167,3306 is blocked; the archived3169,3306 mill pin is clear in this cache. */
    public static int populateRegion(int region){
        WorldTile tile=new WorldTile(3169,3306,0);if(region!=tile.getRegionId())return 0;verifyCacheBindings();
        for(NPC n:World.getNPCs())if(n!=null&&!n.hasFinished()&&n.getId()==MILLIE&&n.getPlane()==0&&n.withinDistance(tile,8))return 0;
        if(!World.isFloorFree(0,tile.getX(),tile.getY()))throw new IllegalStateException("Millie's pinned tile is blocked");
        NPC npc=NPC.createNative950Diagnostic(MILLIE,tile);return Native950AuthoredSources.placeAuthored(npc,null,0,"ingredientGuides")?1:0;
    }
    public static boolean handles(NPC npc,int option){return npc!=null&&npc.isNative950()&&(npc.getId()==MILLIE||npc.getId()==GILLIE)&&option==1&&"Talk to".equals(npc.getNative950MenuOption(option));}
    static boolean ready(Player p,NPC n){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&!p.closeInterfaceLocked
        &&p.getNextWorldTile()==null&&!p.isNative950ForceMovementActive()&&p.getNextForceMovement()==null&&!p.hasWalkSteps()
        &&handles(n,1)&&World.containsNPC(n)&&!n.hasFinished()&&!n.isDead()&&!n.isCantInteract()&&p.getPlane()==n.getPlane()&&p.withinDistance(n,3)
        &&RouteFinder.findRoute(0,p.getX(),p.getY(),p.getPlane(),p.getSize(),new EntityStrategy(n),false)==0&&!RouteFinder.lastIsAlternative();}
    public static void interact(Player p,NPC npc,int option){if(!handles(npc,option)||!ready(p,npc))return;verifyCacheBindings();p.getDialogueManager().startDialogue(new Guide(npc));}
    static final class Guide extends Dialogue {
        final NPC npc;WorldTile origin;boolean speech;String lastText;
        Guide(NPC n){npc=n;}
        @Override public void start(){origin=new WorldTile(player);menu();}
        private void menu(){speech=false;lastText=null;
            if(npc.getId()==GILLIE)sendOptionsDialogue("Gillie Groats","How do I collect milk?","Where do I get a bucket?","Who are you?","Goodbye");
            else sendOptionsDialogue("Millie Miller","How do I make flour?","Where do I find the supplies?","Where do I collect my flour?","Goodbye");}
        @Override public void run(int face,int component){
            if(!ready(player,npc)||!origin.matches(player)){end();return;}
            if(speech){if(face==1184&&component==15)menu();return;}
            if(face!=1188||component<8||component>23||(component-8)%5!=0)return;int choice=(component-8)/5;if(choice==3){end();return;}
            if(npc.getId()==GILLIE)lastText=choice==0?"Bring an empty bucket to a dairy cow. Choose Milk, or use the bucket on the cow, to fill it. The tied cows with bells are the ones to milk."
                :choice==1?"Look near the dairy cows for an empty bucket, or buy one from a general store. Keep it empty until you milk the cow."
                :"I help my family by tending and milking the cows. If you need milk for the cook, you can fill a bucket yourself at a dairy cow.";
            else lastText=choice==0?"Pick wheat from the nearby field and take it to the top floor. Fill the hopper with the wheat, then operate the hopper controls. Your flour will fall into the bin downstairs."
                :choice==1?"Pick wheat from the field beside the mill. Bring an empty pot to hold the flour; you can find one in the mill or buy one from a general store."
                :"Return to the ground floor after operating the hopper controls. Use an empty pot on the flour bin, or choose Empty while carrying a pot. Each pot holds one batch of flour.";
            speech=true;sendNPCDialogue(npc.getId(),CALM,lastText);
        }
        @Override public void finish(){}
    }
}