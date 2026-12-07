package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/** Earned Fletch Quest: ten actual production milestones, not possession or martial donations. */
public final class Native950FletchingMasterwork {
    public static final int TAG=205;
    static final int[] STEPS={58099,58064,58070,58090,58088,58092,58046,58052,58055,58061};
    static final int ALL=(1<<STEPS.length)-1;
    private Native950FletchingMasterwork() { }
    public static boolean validSaved(byte[] raw) {
        return raw!=null&&raw.length==3&&raw[0]==1&&(((raw[1]&255)<<8|raw[2]&255)&~ALL)==0;
    }
    static int bits(Player p) {
        if(p==null)return 0;
        byte[] raw=Native950FeatureState.stored(p).get(TAG);
        return raw!=null&&validSaved(raw)?(raw[1]&255)<<8|raw[2]&255:0;
    }
    public static boolean unlocked(Player p) { return bits(p)==ALL; }
    public static int progress(Player p) { return Integer.bitCount(bits(p)); }
    static int bit(int product) {for(int i=0;i<STEPS.length;i++)if(STEPS[i]==product)return 1<<i;return 0;}
    static byte[] encode(int bits) {return new byte[]{1,(byte)(bits>>>8),(byte)bits};}
    /** Reserve the bounded achievement field before an earned product can commit. */
    static boolean prepare(Player p,int product) {
        if(bit(product)==0)return true;
        if(p==null)return false;
        byte[] raw=Native950FeatureState.stored(p).get(TAG);
        if(raw!=null&&!validSaved(raw)){p.sendMessage("Your saved Fletch Quest progress is unavailable.");return false;}
        try {if(raw==null)Native950FeatureState.put(p,TAG,encode(0));return true;}
        catch(IllegalArgumentException full){p.sendMessage("Your Fletch Quest progress cannot be saved right now.");return false;}
    }
    static boolean prepare(Player p,Native950Production.Recipe recipe) {
        if(recipe==null||recipe.skill!=Skills.FLETCHING)return true;
        for(Item item:recipe.produced())if(!prepare(p,item.getId()))return false;
        return true;
    }
    static void completed(Player p,int product) {
        int bit=bit(product);if(bit==0||p==null)return;
        byte[] raw=Native950FeatureState.stored(p).get(TAG);
        if(raw==null||!validSaved(raw))return;
        int before=bits(p),after=before|bit;if(before==after)return;
        Native950FeatureState.put(p,TAG,encode(after));
        publish(p);
        if(after==ALL)p.sendMessage("You have completed Fletch Quest. You can now create masterwork bows.");
        else p.sendMessage("Fletch Quest: "+Integer.bitCount(after)+"/10 production steps completed.");
    }
    /** Cache achievement3613 reads these ten flags; the saved earned mask remains authoritative. */
    public static void publish(Player p) {
        if(p==null||!p.isNative950()||com.rs.cache.Cache.STORE==null||!com.rs.cache.Cache.isFlatReadOnly())return;
        Native950QuestPinFile.verify("/native950/fletching-masterwork-achievement-950.properties");
        int current=p.getVarsManager().getValue(11997);
        Native950ArchaeologyUi.varp(p,11997,(current&~ALL)|bits(p));
    }
    static String refusal(Player p) {return unlocked(p)?null:"You need to complete Fletch Quest to make this.";}
}
