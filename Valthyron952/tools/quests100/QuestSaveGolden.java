import com.rs.game.player.client.*;
import java.util.*;

/**
 * Prints the Base64 of a fixed narrow skill-progress section (the quest block at its old limits: 64 rows,
 * 8-bit flags, plus the music and feature tail). Run against master's classes (out/base) to capture the
 * pre-foundation bytes that Native950QuestSaveCapacityTest pins; the foundation encoder must reproduce them.
 */
public final class QuestSaveGolden {
    public static void main(String[] args) throws Exception {
        System.out.println(Base64.getEncoder().encodeToString(profile().encode()));
        System.exit(0);
    }
    static Native950SkillProgress profile() {
        int[] rows = new int[64 * 3];
        for (int i = 0; i < 64; i++) { rows[i * 3] = 1 + i * 5; rows[i * 3 + 1] = 1 + (i * 7919) % 524288; rows[i * 3 + 2] = (i * 37) & 255; }
        Native950SkillProgress.V5 v5 = Native950SkillProgress.V5.create().moneyPouch(4242).quests(rows).musicTracks(new int[]{62, 400})
                .features(Native950FeatureState.EMPTY.with(1, new byte[]{1, 17}).with(25, new byte[]{9, 8, 7}));
        return new Native950SkillProgress(new int[128], new int[64], Collections.<Native950Farming.Plot>emptyList(), 3, 4, false,
                new int[]{1, 2}, 5, new boolean[Native950Divination.BOON_SLOTS], new int[]{12047, 200}, new int[]{1265, 1351}, v5);
    }
}
