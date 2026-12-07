import com.rs.cache.Cache;
import com.rs.game.player.client.Native950QuestCatalog;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.*;

public final class QuestVarSurvey {
    @SuppressWarnings("unchecked")
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950QuestCatalog.verify();
        Field fv = Native950QuestCatalog.Quest.class.getDeclaredField("varps"); fv.setAccessible(true);
        Field fb = Native950QuestCatalog.Quest.class.getDeclaredField("varbits"); fb.setAccessible(true);
        int both = 0, none = 0, onevarp = 0;
        Map<String,Integer> shapes = new TreeMap<>();
        for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all()) {
            List<int[]> vp = (List<int[]>) fv.get(q), vb = (List<int[]>) fb.get(q);
            if (vp.isEmpty() && vb.isEmpty()) none++;
            if (!vp.isEmpty() && !vb.isEmpty()) both++;
            if (vp.size() == 1 && vb.isEmpty()) onevarp++;
            StringBuilder sb = new StringBuilder();
            for (int[] r : vp) sb.append(" varp{" + r[0] + "," + r[1] + "," + r[2] + "}");
            for (int[] r : vb) sb.append(" varbit{" + r[0] + "," + r[1] + "," + r[2] + "}");
            if (q.key <= 12 || q.key == 1) System.out.println("key=" + q.key + " id=" + q.id + " " + q.name + " pts=" + q.points + " ->" + sb);
            for (int[] r : vp) shapes.merge("varp started=" + r[1], 1, Integer::sum);
            for (int[] r : vb) shapes.merge("varbit started=" + r[1], 1, Integer::sum);
        }
        System.out.println("quests=" + Native950QuestCatalog.all().size() + " novars=" + none + " bothkinds=" + both + " singleVarp=" + onevarp);
        System.out.println("started-value histogram: " + shapes);
        // distribution of completed values
        Map<Integer,Integer> comp = new TreeMap<>();
        for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all()) {
            List<int[]> vp = (List<int[]>) fv.get(q), vb = (List<int[]>) fb.get(q);
            for (int[] r : vp) comp.merge(r[2], 1, Integer::sum);
            for (int[] r : vb) comp.merge(r[2], 1, Integer::sum);
        }
        System.out.println("completed-value histogram: " + comp);
    }
}
