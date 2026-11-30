package com.lostandfound.io.lostfound.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.springframework.web.multipart.MultipartFile;

public final class ReportPhotoStorage {
    private ReportPhotoStorage() {}

    public static String store(MultipartFile file, Path directory) throws IOException {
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
        Files.createDirectories(directory);
        String name = UUID.randomUUID() + extension;
        try (var bytes = file.getInputStream()) {
            Files.copy(bytes, directory.resolve(name));
        }
        return "/uploads/items/" + name;
    }

    private static IllegalArgumentException invalidImage() {
        return new IllegalArgumentException("Choose a valid JPG, PNG, or GIF image.");
    }
}
