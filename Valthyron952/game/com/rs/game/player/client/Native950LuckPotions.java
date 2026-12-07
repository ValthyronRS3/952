package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.utils.Utils;
import java.nio.ByteBuffer;

/** Wiki Luck potion 36972322 / Enhanced luck potion 36320838: one hour of in-game time. */
public final class Native950LuckPotions {
    static final int TAG=225, HOUR_TICKS=6000;
    private Native950LuckPotions() {}
    public static boolean handles(int id) { return id==37963 || id==39820; }
    static boolean valid(byte[] data) {
        if(data==null)return true;
        if(data.length!=9 || data[0]!=1)return false;
        ByteBuffer b=ByteBuffer.wrap(data);b.get();int low=b.getInt(),high=b.getInt();
        return low>=0&&low<=HOUR_TICKS&&high>=0&&high<=HOUR_TICKS;
    }
    static int[] state(Player p) {
        byte[] data=Native950FeatureState.stored(p).get(TAG);
        if(!valid(data))throw new IllegalArgumentException("Invalid luck potion timers");
        if(data==null)return new int[2];
        ByteBuffer b=ByteBuffer.wrap(data);b.get();return new int[]{b.getInt(),b.getInt()};
    }
    static byte[] encode(int[] remaining) {
        return remaining[0]==0&&remaining[1]==0?null:ByteBuffer.allocate(9).put((byte)1).putInt(remaining[0]).putInt(remaining[1]).array();
    }
    public static int tier(Player p) { if(p==null||!p.isNative950())return 0;int[] s=state(p);return s[1]>0?3:s[0]>0?2:0; }
    public static void start(Player p,int tier) {
        if(p==null||!p.isNative950()||tier<2||tier>3)return;
        int[] s=state(p);s[tier-2]=HOUR_TICKS;Native950FeatureState.put(p,TAG,encode(s));refresh(p,s);
    }
    /** Called once per active native game tick. Saved remaining ticks never advance while offline. */
    static void tick(Player p) {
        if(p==null||!p.isNative950()||!p.isActive()||p.hasFinished()||p.getRealChannel()==null||!p.getRealChannel().isActive())return;
        int[] s=state(p);boolean changed=false;
        for(int i=0;i<2;i++)if(s[i]>0){changed=true;if(--s[i]==0)p.sendMessage((i==0?"Your luck potion":"Your enhanced luck potion")+" has worn off.");}
        if(changed)Native950FeatureState.put(p,TAG,encode(s));
        refresh(p,s);
    }
    static void refresh(Player p,int[] s) {
        for(int i=0;i<2;i++)if(s[i]>0)Native950BuffBar.until(p,i==0?33985:34527,Native950Abilities.clock(p)+s[i]);else Native950BuffBar.clear(p,i==0?33985:34527);
    }
    /** NativePotions has already verified the pinned Drink definition, controller and drink gates. */
    static String drink(Player p,Native950Containers c,int slot,int id) {
        Item held=p.getInventory().getItem(slot);
        if(held==null||held.getId()!=id||held.getAmount()!=1)return "That potion is no longer available.";
        Native950Containers.EquipmentChange plan=c.prepareStateCheck();
        if(plan==null)return "That potion is no longer available.";
        boolean discard=Native950DropSocialSettings.discard(p,41563,229)||Native950DropSocialSettings.discard(p,41566,229);
        plan.nextInventory[slot]=discard?null:new Item(229);
        Native950FeatureState before=Native950FeatureState.stored(p);int[] s=state(p);s[id==37963?0:1]=HOUR_TICKS;
        if(!Native950GraceOfTheElves.commit(p,plan,before,before.with(TAG,encode(s)),new Item[]{new Item(id)},discard?new Item[0]:new Item[]{new Item(229)},
            ()->p.getInventory().getItem(slot)==held&&p.getPotDelay()<=Utils.currentTimeMillis(),()->{}))return "You cannot drink that potion right now.";
        refresh(p,s);
        p.addPotDelay(Native950PotionEffects.DRINK_DELAY_MILLIS);
        if(!p.isCantDoDefenceEmote())p.setNextAnimationForce(new Animation(p.isShadow()?28499:p.isUnderCombat()?18003:18000));
        p.getPackets().sendSound(4580,0,1);
        p.sendMessage("You drink the "+(id==37963?"luck potion":"enhanced luck potion")+".");
        Native950Onslaught.cancel(p);
        Native950AchievementEvents.drank(p,com.rs.game.player.content.Pots.getPot(id));
        return null;
    }
}
