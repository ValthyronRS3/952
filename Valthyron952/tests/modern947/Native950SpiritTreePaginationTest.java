package modern947;
import com.rs.game.player.content.SpiritTree;
import com.rs.game.player.dialogue.impl.Native950SpiritTreeD;
import org.junit.Test;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import static org.junit.Assert.*;
public final class Native950SpiritTreePaginationTest {
    @Test public void everyDestinationIsVisibleExactlyOnceAcrossPages() {
        Captured dialogue = new Captured();
        List<String> shown = new ArrayList<>();
        dialogue.start();
        for (int page = 0; page < 8; page++) {
            String[] options = dialogue.options;
            boolean more = "More destinations...".equals(options[options.length - 1]);
            shown.addAll(Arrays.asList(options).subList(0, options.length - (more ? 1 : 0)));
            if (!more) break;
            dialogue.run(1188, 8 + 5 * (options.length - 1));
        }
        assertEquals(Arrays.asList(SpiritTree.names()), shown);
    }
    private static final class Captured extends Native950SpiritTreeD {
        String[] options;
        @Override public boolean sendOptionsDialogue(String title, String... options) {
            this.options = options.clone();
            return true;
        }
    }
}