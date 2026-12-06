package com.gitui.data;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.PosixFilePermission;
import java.util.EnumSet;
import java.util.Set;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 凭据安全：AES/GCM + 每用户随机密钥文件 + SHA-256 加盐校验。
 * 数据库复制到其他账户或设备后无法单独解密。密钥文件限制为当前用户可读写。
 */
public final class CryptoUtil {

    private static final String LEGACY_KEY_TEXT = "GitUI::LocalVault::2026";
    private static volatile byte[] key;
    private static final SecureRandom RANDOM = new SecureRandom();

    private CryptoUtil() {
    }

    public static String encrypt(String plain) {
        if (plain == null) {
            return null;
        }
        try {
            byte[] iv = new byte[12];
            RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key(), "AES"), new GCMParameterSpec(128, iv));
            byte[] encrypted = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            ByteBuffer buffer = ByteBuffer.allocate(4 + iv.length + encrypted.length);
            buffer.putInt(iv.length);
            buffer.put(iv);
            buffer.put(encrypted);
            return "v2:" + Base64.getEncoder().encodeToString(buffer.array());
        } catch (Exception e) {
            throw new IllegalStateException("凭据加密失败", e);
        }
    }

    public static String decrypt(String encoded) {
        if (encoded == null || encoded.isEmpty()) {
            return "";
        }
        try {
            boolean current = encoded.startsWith("v2:");
            byte[] data = Base64.getDecoder().decode(current ? encoded.substring(3) : encoded);
            ByteBuffer buffer = ByteBuffer.wrap(data);
            int ivLength = buffer.getInt();
            byte[] iv = new byte[ivLength];
            buffer.get(iv);
            byte[] encrypted = new byte[buffer.remaining()];
            buffer.get(encrypted);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            byte[] decryptKey = current ? existingKey() : sha256(LEGACY_KEY_TEXT.getBytes(StandardCharsets.UTF_8));
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(decryptKey, "AES"), new GCMParameterSpec(128, iv));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }

    private static byte[] key() throws Exception {
        byte[] value = key;
        if (value != null) return value;
        synchronized (CryptoUtil.class) {
            if (key != null) return key;
            String base = System.getProperty("user.home", ".");
            Path dir = Paths.get(base, ".gitui");
            Path file = dir.resolve("vault.key");
            Files.createDirectories(dir);
            if (Files.exists(file)) {
                byte[] loaded = Files.readAllBytes(file);
                if (loaded.length != 32) throw new IllegalStateException("凭据密钥文件格式无效：" + file);
                key = loaded;
                return key;
            }
            byte[] generated = new byte[32];
            RANDOM.nextBytes(generated);
            try {
                Files.createFile(file);
                restrictToOwner(file);
                Files.write(file, generated);
                restrictToOwner(file);
            } catch (java.nio.file.FileAlreadyExistsException race) {
                byte[] loaded = Files.readAllBytes(file);
                if (loaded.length != 32) throw new IllegalStateException("凭据密钥文件格式无效：" + file);
                generated = loaded;
            }
            key = generated;
            return key;
        }
    }

    private static byte[] existingKey() throws Exception {
        if (key != null) return key;
        synchronized (CryptoUtil.class) {
            if (key != null) return key;
            Path file = Paths.get(System.getProperty("user.home", "."), ".gitui", "vault.key");
            if (!Files.isRegularFile(file)) throw new IllegalStateException("凭据密钥文件不存在");
            byte[] loaded = Files.readAllBytes(file);
            if (loaded.length != 32) throw new IllegalStateException("凭据密钥文件格式无效");
            key = loaded;
            return key;
        }
    }

    private static void restrictToOwner(Path path) {
        try {
            Set<PosixFilePermission> permissions = EnumSet.of(PosixFilePermission.OWNER_READ,
                    PosixFilePermission.OWNER_WRITE);
            Files.setPosixFilePermissions(path, permissions);
        } catch (Exception unsupported) {
            java.io.File file = path.toFile();
            file.setReadable(false, false);
            file.setWritable(false, false);
            file.setReadable(true, true);
            file.setWritable(true, true);
        }
    }

    public static String hashSecret(String secret) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        byte[] hash = sha256(concat(salt, (secret == null ? "" : secret).getBytes(StandardCharsets.UTF_8)));
        return Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(hash);
    }

    public static boolean verifySecret(String secret, String stored) {
        if (stored == null || !stored.contains(":")) {
            return false;
        }
        try {
            String[] parts = stored.split(":", 2);
            byte[] salt = Base64.getDecoder().decode(parts[0]);
            byte[] expected = Base64.getDecoder().decode(parts[1]);
            byte[] actual = sha256(concat(salt, (secret == null ? "" : secret).getBytes(StandardCharsets.UTF_8)));
            return MessageDigest.isEqual(expected, actual);
        } catch (Exception e) {
            return false;
        }
    }

    private static byte[] concat(byte[] a, byte[] b) {
        byte[] out = new byte[a.length + b.length];
        System.arraycopy(a, 0, out, 0, a.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }

    private static byte[] sha256(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(data);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
