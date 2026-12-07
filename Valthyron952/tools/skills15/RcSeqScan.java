import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.GraphicDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** SKILLS15 runecrafting: find sequences whose frame sounds include any of the given sound ids (sound=a,b), and spot
 * animations whose own sequence is one of seqs found or listed (spotseq=a,b). Read-only cache scan. */
public class RcSeqScan {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Set<Integer> sounds = new HashSet<>(), spotSeqs = new HashSet<>();
        for (int i = 1; i < args.length; i++) {
            String[] kv = args[i].split("=", 2);
            for (String s : kv[1].split(",")) { if (s.isEmpty()) continue; int v = Integer.parseInt(s.trim());
                if (kv[0].equals("sound")) sounds.add(v); else if (kv[0].equals("spotseq")) spotSeqs.add(v); }
        }
        com.rs.cache.filestore.store.Index seqIdx = Cache.STORE.getIndexes()[20];
        int last = seqIdx.getLastArchiveId();
        for (int a = 0; a <= last && !sounds.isEmpty(); a++) {
            if (!seqIdx.archiveExists(a)) continue;
            for (int f = 0; f < 128; f++) {
                int id = (a << 7) | f;
                byte[] raw = seqIdx.getFile(a, f); if (raw == null) continue;
                AnimationDefinitions d;
                try { d = AnimationDefinitions.getAnimationDefinitions(id); } catch (Throwable t) { continue; }
                if (d == null || d.handledSounds == null) continue;
                StringBuilder sb = new StringBuilder(); boolean hit = false;
                for (int fr = 0; fr < d.handledSounds.length; fr++) {
                    int[] v = d.handledSounds[fr]; if (v == null) continue;
                    for (int x : v) { int s = x >>> 8; sb.append(" f").append(fr).append(':').append(s); if (sounds.contains(s)) hit = true; }
                }
                if (hit) { System.out.println("seq\t" + id + "\tms=" + d.getEmoteTime() + "\tsounds:" + sb); spotSeqs.add(id); }
            }
        }
        com.rs.cache.filestore.store.Index spIdx = Cache.STORE.getIndexes()[21];
        int lastSp = spIdx.getLastArchiveId();
        for (int a = 0; a <= lastSp && !spotSeqs.isEmpty(); a++) {
            if (!spIdx.archiveExists(a)) continue;
            for (int f = 0; f < 256; f++) {
                int id = (a << 8) | f;
                byte[] raw = spIdx.getFile(a, f); if (raw == null) continue;
                GraphicDefinitions g;
                try { g = GraphicDefinitions.getGraphicDefinitions(id); } catch (Throwable t) { continue; }
                if (g != null && spotSeqs.contains(g.emoteId)) System.out.println("spot\t" + id + "\tmodel=" + g.modelId + "\tseq=" + g.emoteId);
            }
        }
    }
}
