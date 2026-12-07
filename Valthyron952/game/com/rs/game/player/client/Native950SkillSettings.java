package com.rs.game.player.client;

import com.rs.game.player.Player;

/** Bridges native skill preferences to existing server-side skill state. */
final class Native950SkillSettings {
    private Native950SkillSettings() { }
    static Integer current(Player p,int struct) {
        if(p==null)return null;
        if(struct==41752)return p.getSkills().virtualLeveling()?1:0;
        if(struct==1450)return Native950FishingTables.has(p,Native950FishingTables.FLAG_BAREHAND_ACTIVE)?0:1;
        if(struct==41544&&!Native950GameSettings.has(p,struct))return (Native950FishingTables.flags(p)&Native950FishingTables.FLAG_GWS)!=0?1:0;
        return null;
    }
    static boolean validate(Player p,int struct,int value) {
        if(struct==41544&&value!=0&&(Native950FishingTables.flags(p)&Native950FishingTables.FLAG_GWS)==0) {
            p.sendMessage("You must unlock the Aquarium's great white shark perk first.");return false;
        }
        if(struct==1450&&value==0&&!Native950FishingTables.has(p,Native950FishingTables.FLAG_BAREHAND_LEARNED)) {
            p.sendMessage("Otto Godblessed must teach you bare-handed fishing first.");return false;
        }
        return true;
    }
    static void changed(Player p,int struct,int old,int value) {
        if(struct==41752)p.getSkills().setVirtualLevels(value!=0);
        if(struct==1450)Native950FishingTables.setFlag(p,Native950FishingTables.FLAG_BAREHAND_ACTIVE,value==0);
        if(struct==42836&&value==0)p.getNextHitBars().add(com.rs.game.hitbar.impl.MiningHitBar.removeStamina());
    }
    static void bootstrap(Player p) {
        // These legacy fields are restored independently of the generic preference map.
        for(int struct:new int[]{41752,1450,41544}) {
            Integer value=Native950GameSettings.savedValue(p,struct);
            if(value!=null)changed(p,struct,0,value);
        }
    }
    static boolean geodeAllowed(Player p,int item) {
        if(item==44816)return Native950GameSettings.enabled(p,1908);
        if(item==44817)return Native950GameSettings.enabled(p,2540);
        if(item==44818)return Native950GameSettings.enabled(p,2540)&&Native950GameSettings.enabled(p,2813);
        return false;
    }
}
