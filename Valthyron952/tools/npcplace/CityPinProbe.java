import com.rs.cache.Cache;
import com.rs.game.player.client.Native950CityPopulations;

import java.nio.file.Paths;

/** Runs the eleven wiki overlays' pin verification exactly as Native950CachePreflight now does. */
public final class CityPinProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        long start = System.nanoTime();
        Native950CityPopulations.verifyCacheBindings();
        System.out.println("PASS: every wired overlay's pins still hash to the installed 950 cache ("
                + ((System.nanoTime() - start) / 1000000L) + " ms)");
        System.out.println("namedRows with every overlay off = " + Native950CityPopulations.namedRows());
    }
}
