package dev.fridgemenu.web;

import jakarta.servlet.http.Part;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

public final class CoverStore {
    public static final long MAX_BYTES = 5L * 1024 * 1024;
    public static final String PREFIX = "uploads/";
    private static final Pattern KEY = Pattern.compile(
            PREFIX + "[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}\\.(jpg|png)");
    private static final String INVALID = "无法读取这张封面，请选择完整的 JPEG 或 PNG 图片。";
    private final Path directory;

    public CoverStore() {
        String configured = System.getenv("COVER_DIR");
        directory = configured == null || configured.isBlank()
                ? Path.of(System.getProperty("catalina.base"), "covers") : Path.of(configured);
    }

    public static class InvalidCover extends Exception {
        public InvalidCover(String message) {
            super(message);
        }
    }

    public static boolean isUpload(String key) {
        return key != null && KEY.matcher(key).matches();
    }

    Path path(String key) {
        if (!isUpload(key)) throw new IllegalArgumentException("无效的封面标识");
        return directory.resolve(key.substring(PREFIX.length()));
    }

    public String save(Part part) throws IOException, InvalidCover {
        if (part.getSize() > MAX_BYTES) throw new InvalidCover("封面不能超过 5 MB，请压缩后重新选择。");
        if (part.getSize() == 0) throw new InvalidCover("封面文件为空，请重新选择图片。");
        String extension = decode(part);
        String key = PREFIX + UUID.randomUUID() + extension;
        Files.createDirectories(directory);
        Path temp = Files.createTempFile(directory, ".cover-", ".part");
        try (InputStream data = part.getInputStream()) {
            Files.copy(data, temp, StandardCopyOption.REPLACE_EXISTING);
            Files.move(temp, path(key));
            return key;
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private String decode(Part part) throws InvalidCover, IOException {
        // 通过实际解码判断文件类型。保存原图，保留手机拍摄的方向信息。
        try (InputStream data = part.getInputStream();
             var input = new MemoryCacheImageInputStream(data)) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new InvalidCover(INVALID);
            ImageReader reader = readers.next();
            try {
                String extension = switch (reader.getFormatName().toLowerCase(Locale.ROOT)) {
                    case "jpeg" -> ".jpg";
                    case "png" -> ".png";
                    default -> throw new InvalidCover(INVALID);
                };
                reader.setInput(input, true, true);
                // JPEG 解码器可能补齐残缺的像素并只发出警告。
                var warnings = new ArrayList<String>();
                reader.addIIOReadWarningListener((source, warning) -> warnings.add(warning));
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if ((long) width * height > 50_000_000) {
                    throw new InvalidCover("封面分辨率过大，请缩小到 5000 万像素以内。");
                }
                // 校验大照片时按比例抽样，避免在内存中展开整张原图。
                int sample = Math.max(width, height) / 2048 + 1;
                var params = reader.getDefaultReadParam();
                params.setSourceSubsampling(sample, sample, 0, 0);
                reader.read(0, params);
                if (!warnings.isEmpty()) throw new InvalidCover(INVALID);
                return extension;
            } catch (IOException | IllegalArgumentException e) {
                throw new InvalidCover(INVALID);
            } finally {
                reader.dispose();
            }
        }
    }

    public void delete(String key) throws IOException {
        Files.deleteIfExists(path(key));
    }
}
