import com.rs.cache.Cache;
import com.rs.game.player.client.Native950CookingAssets;
import com.rs.game.player.client.Native950CookingTable;
import java.nio.file.Paths;
public class CookingTableProbe {
  public static void main(String[] a) throws Exception {
    Cache.initFlatReadOnly(Paths.get(a[0]));
    java.util.List<Native950CookingTable.Row> rows=Native950CookingTable.rows();
    System.out.println("rows="+rows.size());
    for(Native950CookingTable.Row r:rows)
      System.out.println(r.raw+" -> "+r.product+" burnt="+r.burnt+" lvl="+r.level+" xp="+r.xp+" st="+r.station+" t="+r.ticks
        +" stops R"+r.stopRange+"/G"+r.stopGauntlets+"/F"+r.stopFire+"/FG"+r.stopFireGauntlets+"/L"+r.stopLumbridge
        +" extra="+java.util.Arrays.toString(r.extra())+" | "+r.note);
    System.out.println("churns="+Native950CookingTable.churns().size());
    for(Native950CookingTable.Churn c:Native950CookingTable.churns())
      System.out.println(c.input+" -> "+c.product+" ret="+c.returns+" lvl="+c.level+" xp="+c.xp+" t="+c.ticks);
    Native950CookingAssets.verifyCacheBindings();
    System.out.println("verifyCacheBindings OK");
  }
}
