package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** combatmath r6: how many resolved melee weapons have an accuracy on the tier curve; param 23 for the rest. */
public final class R6CmTierProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int resolved=0,onCurve=0,off=0,p23=0,p23agree=0;List<String> offs=new ArrayList<>();
        int ranged=0,rangedTier=0,magic=0,magicTier=0;
        int n=Cache.STORE.getIndexes()[19].getLastArchiveId()*256+255;
        for(int id=0;id<n;id++){
            ItemDefinitions d;
            try{d=ItemDefinitions.getItemDefinitions(id);}catch(RuntimeException e){continue;}
            if(d==null||!d.loaded)continue;
            Native950MeleeWeapons.Profile p;
            try{p=Native950MeleeWeapons.resolve(id);}catch(RuntimeException e){continue;}
            if(p==null)continue;
            resolved++;
            int t=Native950MeleeFormulas.tierFromAccuracy(p.accuracy);
            int param23=d.getCSOpcode(23,-1);
            if(param23>0)p23++;
            if(t>0){onCurve++;if(param23==t)p23agree++;}
            else {off++;if(p.accuracy>0&&offs.size()<60)offs.add(id+" "+p.name+" acc="+p.accuracy+" dmg="+p.damage641+" p23="+param23+" hand="+p.hand);}
        }
        System.out.println("melee resolved="+resolved+" accuracyOnTierCurve="+onCurve+" off="+off+" withParam23="+p23+" param23==curveTier="+p23agree);
        for(String s:offs)System.out.println("  off-curve: "+s);
        System.exit(0);
    }
}
