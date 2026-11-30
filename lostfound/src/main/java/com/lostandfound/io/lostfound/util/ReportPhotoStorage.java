package com.lostandfound.io.lostfound.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.springframework.web.multipart.MultipartFile;

@Component
public final class ReportPhotoStorage {
    private final JdbcTemplate jdbc;
    private final boolean databaseStorage;

    public ReportPhotoStorage(JdbcTemplate jdbc,
            @Value("${app.uploads.database:false}") boolean databaseStorage) {
        this.jdbc = jdbc;
        this.databaseStorage = databaseStorage;
    }

    public record StoredPhoto(byte[] bytes, String contentType) {}

    public Optional<StoredPhoto> read(String name) {
        if (!databaseStorage) return Optional.empty();
        return jdbc.query("select contents, content_type from uploaded_photos where name = ?",
                (row, index) -> new StoredPhoto(row.getBytes("contents"), row.getString("content_type")), name)
                .stream().findFirst();
    }

    public String store(MultipartFile file, Path directory) throws IOException {
        if (file.getSize() > 5L * 1024 * 1024) {
            throw new IllegalArgumentException("Choose an image no larger than 5 MB.");
        }
        String extension;
        try (var bytes = file.getInputStream(); var input = ImageIO.createImageInputStream(bytes)) {
            if (input == null) throw invalidImage();
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw invalidImage();
            var reader = readers.next();
            try {
                reader.setInput(input, true, true);
                extension = switch (reader.getFormatName().toLowerCase(Locale.ROOT)) {
                    case "jpeg", "jpg" -> ".jpg";
                    case "png" -> ".png";
                    case "gif" -> ".gif";
                    default -> throw invalidImage();
                };
                if ((long) reader.getWidth(0) * reader.getHeight(0) > 30_000_000L) {
                    throw new IllegalArgumentException("Choose an image smaller than 30 megapixels.");
                }
                reader.read(0);
            } catch (IOException invalid) {
                throw invalidImage();
            } finally {
                reader.dispose();
            }
        }
        String name = UUID.randomUUID() + extension;
        if (databaseStorage) {
            String contentType = switch (extension) {
                case ".jpg" -> "image/jpeg";
                case ".png" -> "image/png";
                default -> "image/gif";
            };
            jdbc.update("insert into uploaded_photos (name, content_type, contents) values (?, ?, ?)",
                    name, contentType, file.getBytes());
            return "/uploads/stored/" + name;
        }

        Files.createDirectories(directory);
        try (var bytes = file.getInputStream()) {
            Files.copy(bytes, directory.resolve(name));
        }
        return "/uploads/" + directory.getFileName() + "/" + name;
    }

    private static IllegalArgumentException invalidImage() {
        return new IllegalArgumentException("Choose a valid JPG, PNG, or GIF image.");
    }
}
