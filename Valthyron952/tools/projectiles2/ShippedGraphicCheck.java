package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.GraphicDefinitions;

import java.nio.file.Paths;

/**
 * Stream projectiles2 (TOP50 round 4). The last link between "the server sent the id" and "the
 * client draws something": every graphic a shipped row names must decode, on THIS cache, to a
 * spot-animation with a model. A projectile id that resolves to a definition with no model is a
 * packet the client parses and then draws nothing for - exactly the symptom the user reported -
 * and would be indistinguishable from a coverage gap without this check.
 *
 * <p>Also prints, per graphic, whether the 910/950 player-effect identity table calls its raw
 * index-21 definition byte-identical between the two revisions, which is what lets an impact
 * graphic go out on the target's own update mask.</p>
 *
 * <p>Read-only: boots the flat cache, prints to stdout, opens no world and no session.</p>
 *
 * Usage: ShippedGraphicCheck &lt;cache&gt;
 */
public final class ShippedGraphicCheck {
    private ShippedGraphicCheck() { }

    public static void main(String[] args) throws Exception {
        if (args.length < 1) throw new IllegalArgumentException("Usage: ShippedGraphicCheck <cache>");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int modelled = 0, modelless = 0;
        for (Native950Projectiles.Row row : Native950Projectiles.rows().values()) {
            boolean flying = report(row.npcId, row.npcName, "projectile", row.projectile);
            modelled += flying ? 1 : 0; modelless += flying ? 0 : 1;
            if (row.impact > 0) {
                boolean ok = report(row.npcId, row.npcName, "impact", row.impact);
                modelled += ok ? 1 : 0; modelless += ok ? 0 : 1;
            }
            if (row.cast > 0) {
                boolean ok = report(row.npcId, row.npcName, "cast", row.cast);
                modelled += ok ? 1 : 0; modelless += ok ? 0 : 1;
            }
        }
        System.out.println("modelled=" + modelled + " modelless=" + modelless);
        if (modelless > 0) throw new IllegalStateException("A shipped graphic has no model on this cache");
    }

    private static boolean report(int npcId, String npcName, String role, int graphic) {
        GraphicDefinitions definitions = GraphicDefinitions.getGraphicDefinitions(graphic);
        boolean modelled = definitions != null && definitions.modelId > 0;
        boolean identical = Native950PlayerEffects.isVerifiedGraphic(graphic);
        System.out.println(npcId + " " + npcName + " " + role + " graphic " + graphic
                + ": model=" + (definitions == null ? "<no definition>" : String.valueOf(definitions.modelId))
                + " animation=" + (definitions == null ? "-" : String.valueOf(definitions.emoteId))
                + " identicalTo910=" + identical);
        return modelled;
    }
}
