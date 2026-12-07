package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;

/** Completion rewards use the same exact cards as native656, never item ownership. */
public final class Native950PofBreedingRewards {
    private Native950PofBreedingRewards(){ }
    static final int TITLE=4234,APPEARANCE=485,UNLOCK=43321;
    private static boolean verified;
    static synchronized void verify(){if(verified)return;Native950QuestPinFile.verify("/native950/pof-breeding-rewards-950.properties");Native950PofBreedingLogUi.verify();verified=true;}
    /** species0 means the entire current catalogue; unknown/empty species are never complete. */
    static boolean complete(Native950PofState s,int species){if(s==null||species<0)return false;Native950PofBreedingLogUi.catalogue();boolean found=false;
        for(Native950PofBreedingLogUi.Row r:Native950PofBreedingLogUi.ROWS)if(species==0||r.species==species){found=true;if(!r.earned(s))return false;}return found;
    }
    public static boolean ownsTitle(Player p,int struct){return p!=null&&struct==TITLE&&Native950PofBreedingLogUi.validState(p)&&Native950PofState.of(p).has(Native950PofState.U_OLD_MC)&&complete(Native950PofState.of(p),0);}
    /** Called only after the sheepdog's exact identity/controller/custody checks have succeeded. */
    static void claim(Player p){if(!Native950PofBreedingLogUi.validState(p))return;Native950PofState s=Native950PofState.of(p);if(s.has(Native950PofState.U_OLD_MC)||!complete(s,0))return;verify();int before=s.unlocks;s.unlocks|=Native950PofState.U_OLD_MC;
        try{Native950FeatureState next=Native950FeatureState.stored(p).with(70,s.encode());if(!Native950FarmingPlanterPurchase.saveFits(p,next,70))throw new IllegalArgumentException();Native950PofState.save(p,s);}
        catch(IllegalArgumentException full){s.unlocks=before;p.sendMessage("Your breeding-log reward cannot be saved right now.");return;}
        p.sendMessage("You have unlocked the title '<col=077209>Old Mc</col>'.");p.sendMessage("You'll need to maintain this title as and when more animals are added to the player-owned farm breeding log.");publish(p);
    }
    /** CS6488 delegates title485 to CS2476, whose exact case reads varbit43321. */
    static void publish(Player p){if(p==null||!p.isNative950()||p.getRealChannel()==null||!p.getRealChannel().isActive()||Cache.STORE==null||!Cache.isFlatReadOnly())return;verify();boolean owned=ownsTitle(p,TITLE);Native950ArchaeologyUi.varbit(p,UNLOCK,owned?1:0);
        // Historical appearance data must not keep displaying a completion title whose requirements are now missing.
        if(!owned&&p.getAppearence().getTitleId()==APPEARANCE)p.getAppearence().setTitle(-1);
    }
}
