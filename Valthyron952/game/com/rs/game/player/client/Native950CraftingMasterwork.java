package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/** Earned +4 to +5 upgrades: task4040/4937 and their actual Make-X requirement323/324. */
public final class Native950CraftingMasterwork {
    public static final int TAG=212;
    static final int[] PRODUCTS={59036,59024,59048,59060,59072,60626,60614,60638,60650,60662};
    static final int ALL=1023,VARP=12230;
    private Native950CraftingMasterwork() { }
    /** Opaque future versions survive checkpoints, but never confer current permissions. */
    public static boolean validSaved(byte[] raw) {
        if(raw==null||raw.length<1||raw.length>Native950FeatureState.MAX_FIELD_BYTES)return false;
        if((raw[0]&255)>1)return true;
        return raw[0]==1&&raw.length==3&&((((raw[1]&255)<<8)|(raw[2]&255))&~ALL)==0;
    }
    static int bits(Player p) {
        if(p==null)return 0;byte[] raw=Native950FeatureState.stored(p).get(TAG);
        return raw!=null&&validSaved(raw)&&raw[0]==1?(raw[1]&255)<<8|raw[2]&255:0;
    }
    static byte[] encode(int bits){return new byte[]{1,(byte)(bits>>>8),(byte)bits};}
    static int bit(int product){for(int i=0;i<PRODUCTS.length;i++)if(PRODUCTS[i]==product)return 1<<i;return 0;}
    public static boolean unlocked(Player p,int requirement){int mask=requirement==323?31:requirement==324?992:0;return mask!=0&&(bits(p)&mask)==mask;}
    static String refusal(Player p,int requirement) {
        if(requirement!=323&&requirement!=324||unlocked(p,requirement))return null;
        return "You need to complete It Should Have Been Called "+(requirement==323?"Ancestral":"Chinskin")+" to make this.";
    }
    static int requirement(int product) {
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return 0;
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(product);int value=d.getCSOpcode(2646,0);
        return d.getCSOpcode(2641,0)==62&&(value==323||value==324)?value:0;
    }
    static int requirement(Native950Production.Recipe recipe) {
        if(Cache.STORE==null||!Cache.isFlatReadOnly()||recipe==null||recipe.skill!=Skills.CRAFTING||!Native950CraftingWikiPass.added(recipe))return 0;
        Item[] output=recipe.produced();return output.length==0?0:requirement(output[0].getId());
    }
    /** Revalidate the new earned gate after every inventory policy callback. Ordinary award code remains shared. */
    static boolean exchange(Player p,Native950Production.Recipe recipe,Item[] inputs,Item[] outputs) {
        Object action=p.getActionManager().getAction();
        return Native950QuestExchange.exchange(p,inputs,outputs,()->bits(p),
            ()->Native950Production.Recipe.ready(p)&&p.getActionManager().getAction()==action&&recipe.refusal(p)==null,()->{});
    }
    /** Prebuilt feature receipt cannot overflow or overwrite a callback's unrelated feature state. */
    static final class Completion {
        private final Player player;private final Native950FeatureState before,after;private final int oldBits,newBits;
        Completion(Player p,Native950FeatureState before,Native950FeatureState after,int oldBits,int newBits){player=p;this.before=before;this.after=after;this.oldBits=oldBits;this.newBits=newBits;}
        boolean current(){return Native950FeatureState.stored(player)==before;}
        void commit(){after.commit(player);publish(player);for(int requirement:new int[]{323,324}){int mask=requirement==323?31:992;
            if((oldBits&mask)!=mask&&(newBits&mask)==mask)player.sendMessage("You have completed It Should Have Been Called "+(requirement==323?"Ancestral":"Chinskin")+".");}}
    }
    static Completion prepare(Player p,int product) {
        int bit=bit(product);if(bit==0)return null;
        Native950FeatureState before=Native950FeatureState.stored(p);byte[] raw=before.get(TAG);
        if(raw!=null&&(raw.length==0||raw[0]!=1||!validSaved(raw)))return null;
        int old=bits(p),next=old|bit;
        try{return new Completion(p,before,before.with(TAG,encode(next)),old,next);}catch(IllegalArgumentException full){return null;}
    }
    public static void publish(Player p) {
        if(p==null||!p.isNative950()||Cache.STORE==null||!Cache.isFlatReadOnly())return;
        Native950QuestPinFile.verify("/native950/crafting-masterwork-achievements-950.properties");
        int current=p.getVarsManager().getValue(VARP);
        Native950ArchaeologyUi.varp(p,VARP,(current&~(ALL<<2))|(bits(p)<<2));
    }
}
