package com.rs.game.player.client;
import com.rs.game.WorldTile;

/** Published RS3 Wiki arrivals, converted through the paired cache's world-map rectangles.
 * Surface map23.0.28 maps Havenhythe by(-704,-1792), Anachronia by(+1536,-1920).
 * Senntisten23.0.735 uses native coordinates directly. These are entrance anchors, never excavation hotspots.
 * Lowse's old surface map pin predates her January2026 move; retain the current verified interior actor anchor.
 */
public final class Native950ArchaeologyDestinations {
    private Native950ArchaeologyDestinations(){}
    static final String[] SITES={"Archaeology Campus","Kharid-et Dig Site","Infernal Source Dig Site","Everlight Dig Site","Senntisten Dig Site","Stormguard Citadel Dig Site","Warforge Dig Site","Orthen Dig Site","Daemonheim Dig Site","Moonrise Dig Site"};
    private static final int[][] TILES={{3336,3378,0},{3345,3194,0},{3271,3505,0},{3697,3207,0},{1784,1296,0},{2680,3403,0},{2409,2825,0},{5457,2339,0},{3428,3699,0},{3714,1651,0}};
    // Same saved indices as ArchaeologyTravel.COLLECTORS. Giles is not a listed teleport destination.
    private static final int[][] COLLECTORS={{3342,3384,0},{3183,3417,0},{2962,3346,0},{2923,9701,0},{2991,700,2},{2548,2852,0},{3213,2957,0},{2893,3415,0},{3088,3254,0},{5456,2346,0},null,{3257,3454,2},{2957,3511,0}};
    public static WorldTile site(String fullName){for(int i=0;i<SITES.length;i++)if(SITES[i].equals(fullName)){verify();return tile(TILES[i]);}return null;}
    public static WorldTile collector(int legacyIndex){if(legacyIndex<0||legacyIndex>=COLLECTORS.length||COLLECTORS[legacyIndex]==null)return null;verify();return tile(COLLECTORS[legacyIndex]);}
    private static WorldTile tile(int[] row){return new WorldTile(row[0],row[1],row[2]);}
    static void verify(){Native950QuestPinFile.verify("/native950/archaeology-destinations-950.properties");}
}
