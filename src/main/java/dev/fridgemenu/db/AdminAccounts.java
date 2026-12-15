package dev.fridgemenu.db;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.sql.DataSource;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Base64;

public final class AdminAccounts {
    private static final int ITERATIONS = 600_000;
    private static final SecureRandom RANDOM = new SecureRandom();
    private final DataSource source;

    public AdminAccounts(DataSource source) {
        this.source = source;
    }

    public boolean initialize(String username, String password) throws SQLException {
        try (Connection conn = source.getConnection();
             PreparedStatement check = conn.prepareStatement("SELECT 1 FROM admin_user LIMIT 1");
             ResultSet rows = check.executeQuery()) {
            if (rows.next()) return true;
            if (password == null || password.isBlank()) return false;
            String name = username == null || username.isBlank() ? "admin" : username.strip();
            byte[] salt = new byte[16];
            RANDOM.nextBytes(salt);
            Base64.Encoder encoder = Base64.getEncoder();
            String hash = "pbkdf2-sha256$" + ITERATIONS + "$" + encoder.encodeToString(salt)
                    + "$" + encoder.encodeToString(derive(password, salt, ITERATIONS));
            // 并发启动时保留最先创建的账号，重启不会重设密码。
            String sql = """
                    INSERT INTO admin_user (username, password_hash)
                    SELECT ?, ? WHERE NOT EXISTS (SELECT 1 FROM admin_user)
                    ON DUPLICATE KEY UPDATE id = id
                    """;
            try (PreparedStatement insert = conn.prepareStatement(sql)) {
                insert.setString(1, name);
                insert.setString(2, hash);
                insert.executeUpdate();
            }
            return true;
        }
    }

    public boolean verify(String username, String password) throws SQLException {
        String stored;
        try (Connection conn = source.getConnection();
             PreparedStatement query = conn.prepareStatement(
                     "SELECT password_hash FROM admin_user WHERE username = ?")) {
            query.setString(1, username);
            try (ResultSet rows = query.executeQuery()) {
                stored = rows.next() ? rows.getString(1) : null;
            }
        }
        if (stored == null) {
            derive(password, new byte[16], ITERATIONS);
            return false;
        }
        String[] fields = stored.split("\\$");
        if (fields.length != 4 || !"pbkdf2-sha256".equals(fields[0])) return false;
        Base64.Decoder decoder = Base64.getDecoder();
        byte[] candidate = derive(password, decoder.decode(fields[2]), Integer.parseInt(fields[1]));
        return MessageDigest.isEqual(decoder.decode(fields[3]), candidate);
    }

    private static byte[] derive(String password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("无法计算密码哈希", exception);
        } finally {
            spec.clearPassword();
        }
    }
}
