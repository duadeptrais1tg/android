package com.nhom.foodtrip.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * (Phần A) Băm và kiểm tra mật khẩu.
 *
 * KHÔNG BAO GIỜ lưu mật khẩu gốc vào CSDL. Ta lưu chuỗi dạng "salt:hash":
 *  - salt: 16 byte ngẫu nhiên, khác nhau cho mỗi người dùng
 *    -> 2 người cùng mật khẩu "123456" vẫn có hash khác nhau, chống tra bảng hash có sẵn.
 *  - hash: SHA-256(salt + mật khẩu), viết dạng hex.
 * Khi đăng nhập: lấy lại salt từ chuỗi đã lưu, băm mật khẩu vừa nhập rồi so sánh.
 */
public final class PasswordUtils {
    private static final int SALT_LENGTH = 16;
    private static final String SEPARATOR = ":";

    private PasswordUtils() {
    }

    /** Băm mật khẩu với salt ngẫu nhiên mới. Kết quả lưu vào cột password_hash. */
    public static String hash(String password) {
        byte[] salt = new byte[SALT_LENGTH];
        new SecureRandom().nextBytes(salt);
        return toHex(salt) + SEPARATOR + toHex(sha256(salt, password));
    }

    /** Kiểm tra mật khẩu người dùng nhập có khớp với chuỗi đã lưu không. */
    public static boolean verify(String password, String stored) {
        if (password == null || stored == null) return false;
        String[] parts = stored.split(SEPARATOR);
        if (parts.length != 2) return false;

        byte[] salt = fromHex(parts[0]);
        byte[] expected = fromHex(parts[1]);
        byte[] actual = sha256(salt, password);
        // So sánh thời gian hằng định, tránh lộ thông tin qua thời gian so sánh
        return MessageDigest.isEqual(expected, actual);
    }

    private static byte[] sha256(byte[] salt, String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt);
            md.update(password.getBytes(StandardCharsets.UTF_8));
            return md.digest();
        } catch (NoSuchAlgorithmException e) {
            // Mọi thiết bị Android đều hỗ trợ SHA-256, không thể xảy ra
            throw new IllegalStateException(e);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private static byte[] fromHex(String hex) {
        int len = hex.length();
        byte[] out = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            out[i / 2] = (byte) Integer.parseInt(hex.substring(i, i + 2), 16);
        }
        return out;
    }
}
