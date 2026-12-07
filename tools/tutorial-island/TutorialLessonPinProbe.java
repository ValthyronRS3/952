import com.rs.cache.Cache;import java.nio.file.Paths;import com.rs.game.player.client.Native950TutorialIslandLessons;
public class TutorialLessonPinProbe{public static void main(String[]a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));Native950TutorialIslandLessons.verify();System.out.println("PASS: all 48 lesson asset pins");System.exit(0);}}
