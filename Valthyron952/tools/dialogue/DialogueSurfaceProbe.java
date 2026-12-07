package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.game.player.Skills;
import java.nio.file.Paths;

/**
 * Establishes the real limits of the native dialogue surface from the client's own components,
 * and prints the identity tables the harvester's condition compiler needs.
 *
 * <p>1188 is the option page. {@code Native950Dialogues.options} writes RUNCLIENTSCRIPT 5589 with
 * one int (the option count) and six strings (title + five labels); the decoded 950 script (see
 * reports/r2-dialogue2-option-script-950.txt) loads exactly {@code sload 1..5} and pushes exactly
 * five 1188 component hashes, so five is the client's own limit, not a server bound. This probe
 * prints every 1188 component so that claim can be checked against the interface itself.
 *
 * Run: t5_probe dialogue2 tools/dialogue/DialogueSurfaceProbe.java com.rs.game.player.client.DialogueSurfaceProbe
 */
public final class DialogueSurfaceProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        IComponentDefinitions[] options = IComponentDefinitions.getInterface(1188);
        System.out.println("interface 1188 components=" + options.length);
        for (int i = 0; i < options.length; i++) {
            IComponentDefinitions c = options[i];
            if (c == null) { System.out.println("  1188:" + i + " null"); continue; }
            System.out.println("  1188:" + i + " type=" + c.type + " font=" + c.fontId + " base=" + c.baseWidth + "x"
                    + c.baseHeight + " pos=" + c.positionX + "," + c.positionY + " parent=" + c.parentLayer
                    + " hidden=" + c.hidden + " text='" + (c.text == null ? "" : c.text) + "'");
        }
        for (int id : new int[] { 5589, 3882, 9554 }) {
            byte[] raw = Cache.STORE.getIndexes()[12].getFile(id, 0);
            System.out.println("script " + id + " bytes=" + (raw == null ? -1 : raw.length));
        }
        System.out.println("--- quest catalogue (key, name, reportsState) ---");
        for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all())
            System.out.println("quest\t" + q.key + "\t" + q.name + "\t" + Native950QuestRegistry.reportsState(q.key));
        System.out.println("--- skills ---");
        for (int i = 0; i < Skills.SKILL_NAME.length; i++) System.out.println("skill\t" + i + "\t" + Skills.SKILL_NAME[i]);
    }
}
