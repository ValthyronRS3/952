package modern947;

import com.rs.game.player.client.Native950Passwords;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class Native950PasswordsTest {
    @Rule public final TemporaryFolder temporary = new TemporaryFolder();

    @Test public void theFirstPasswordIsRequiredAfterwards() throws Exception {
        Path directory = temporary.getRoot().toPath().resolve("players");
        assertFalse(Native950Passwords.accept(directory, "Harry", ""));
        assertFalse(Files.exists(directory));
        assertTrue(Native950Passwords.accept(directory, "Harry", "first-secret"));
        assertTrue(Native950Passwords.accept(directory, "harry", "first-secret"));
        assertFalse(Native950Passwords.accept(directory, "Harry", "someone-else"));
        assertTrue(Native950Passwords.accept(directory, "Harry", "first-secret"));
        assertTrue(Native950Passwords.accept(directory, "Lani", "other-secret"));
        assertFalse(Native950Passwords.accept(directory, "Lani", "first-secret"));
    }
}
