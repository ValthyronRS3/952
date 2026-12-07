package com.rs.game.player.client;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Arrays;
import java.util.Objects;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * The password typed on the first accepted login is stored as a salted hash beside that
 * character. A later login for the same name is accepted only when it matches. The character
 * profile itself still holds no password.
 */
public final class Native950Passwords {
    private static final byte[] MAGIC = new byte[] {'N', '9', '5', '0', 'P', 'W', 'D', '\n'};
    private static final int VERSION = 1;
    private static final int ITERATIONS = 20000;
    private static final int SALT_LENGTH = 16;
    private static final int HASH_LENGTH = 32;
    private static final int RECORD_LENGTH = MAGIC.length + 4 + 4 + SALT_LENGTH + HASH_LENGTH;
    private static final int MAX_PASSWORD_LENGTH = 128;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Object LOCK = new Object();

    private Native950Passwords() {}

    /**
     * @return true when this password may log the character in. A name with no stored password
     *         stores this one. An empty password is refused and stores nothing.
     */
    public static boolean accept(Path directory, String username, String password) throws IOException {
        Objects.requireNonNull(directory, "directory");
        Objects.requireNonNull(password, "password");
        if (password.isEmpty() || password.length() > MAX_PASSWORD_LENGTH) return false;
        String canonical = Native950Save.canonicalUsername(username);
        synchronized (LOCK) {
            Files.createDirectories(directory);
            Path destination = directory.resolve(fileName(canonical));
            if (Files.exists(destination, LinkOption.NOFOLLOW_LINKS)) return matches(destination, password);
            byte[] record = encode(password);
            Path temporary = Files.createTempFile(directory, ".pwd-", ".tmp");
            try {
                writeForced(temporary, record);
                try {
                    Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE);
                } catch (FileAlreadyExistsException taken) {
                    return matches(destination, password);
                } catch (AtomicMoveNotSupportedException unsupported) {
                    throw new IOException("Password file could not be stored atomically", unsupported);
                }
            } finally {
                Files.deleteIfExists(temporary);
            }
            return true;
        }
    }

    private static boolean matches(Path destination, String password) throws IOException {
        byte[] stored = readRecord(destination);
        int iterations = ByteBuffer.wrap(stored, MAGIC.length + 4, 4).getInt();
        if (iterations != ITERATIONS) throw new IOException("Password record uses an unexpected cost");
        byte[] salt = Arrays.copyOfRange(stored, MAGIC.length + 8, MAGIC.length + 8 + SALT_LENGTH);
        byte[] expected = Arrays.copyOfRange(stored, MAGIC.length + 8 + SALT_LENGTH, RECORD_LENGTH);
        return MessageDigest.isEqual(expected, derive(password, salt, iterations));
    }

    private static byte[] encode(String password) {
        byte[] salt = new byte[SALT_LENGTH];
        RANDOM.nextBytes(salt);
        byte[] hash = derive(password, salt, ITERATIONS);
        ByteBuffer record = ByteBuffer.allocate(RECORD_LENGTH);
        record.put(MAGIC);
        record.putInt(VERSION);
        record.putInt(ITERATIONS);
        record.put(salt);
        record.put(hash);
        return record.array();
    }

    private static byte[] derive(String password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, HASH_LENGTH * 8);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException failure) {
            throw new IllegalStateException("Password hash is unavailable", failure);
        } finally {
            spec.clearPassword();
        }
    }

    private static byte[] readRecord(Path destination) throws IOException {
        if (!Files.readAttributes(destination, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS).isRegularFile())
            throw new IOException("Password record is not a regular file");
        ByteBuffer bytes = ByteBuffer.allocate(RECORD_LENGTH + 1);
        try (FileChannel channel = FileChannel.open(destination, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS)) {
            while (bytes.hasRemaining() && channel.read(bytes) != -1) { }
            if (channel.position() != RECORD_LENGTH || bytes.position() != RECORD_LENGTH)
                throw new IOException("Password record length is invalid");
        }
        byte[] record = Arrays.copyOf(bytes.array(), RECORD_LENGTH);
        if (!Arrays.equals(Arrays.copyOf(record, MAGIC.length), MAGIC))
            throw new IOException("Unrecognized password record");
        if (ByteBuffer.wrap(record, MAGIC.length, 4).getInt() != VERSION)
            throw new IOException("Unsupported password record");
        return record;
    }

    private static void writeForced(Path temporary, byte[] record) throws IOException {
        try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE,
                StandardOpenOption.TRUNCATE_EXISTING, LinkOption.NOFOLLOW_LINKS)) {
            ByteBuffer data = ByteBuffer.wrap(record);
            while (data.hasRemaining()) channel.write(data);
            channel.force(true);
        }
    }

    private static String fileName(String canonical) {
        byte[] hash;
        try { hash = MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.US_ASCII)); }
        catch (NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
        StringBuilder name = new StringBuilder(hash.length * 2 + 4);
        for (byte value : hash) {
            name.append(Character.forDigit((value >>> 4) & 15, 16)).append(Character.forDigit(value & 15, 16));
        }
        return name.append(".pwd").toString();
    }
}
