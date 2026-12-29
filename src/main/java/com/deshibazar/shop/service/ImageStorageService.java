package com.deshibazar.shop.service;

import com.deshibazar.shop.config.ShopProperties;
import com.deshibazar.shop.exception.ShopException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Stores uploaded JPEG and PNG images under random names. The file content decides the type, not its name. */
@Service
public class ImageStorageService {

    private static final long MAX_BYTES = 5 * 1024 * 1024;
    private static final int MAX_SIDE = 8000;

    private final Path folder;

    public ImageStorageService(ShopProperties properties) {
        this.folder = Path.of(properties.uploadDir()).toAbsolutePath().normalize();
    }

    /** Checks all files first, so that nothing is stored when one of them is refused. */
    public List<String> storeAll(List<MultipartFile> files) {
        try {
            List<byte[]> contents = new ArrayList<>();
            List<String> names = new ArrayList<>();
            for (MultipartFile file : files) {
                if (file.getSize() > MAX_BYTES) {
                    throw new ShopException("removeImages", "Each image can be up to 5 MB");
                }
                byte[] content = file.getBytes();
                contents.add(content);
                names.add(UUID.randomUUID() + extension(content));
            }
            Files.createDirectories(folder);
            for (int i = 0; i < names.size(); i++) {
                Files.write(folder.resolve(names.get(i)), contents.get(i));
            }
            return names.stream().map(name -> "/uploads/" + name).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String extension(byte[] content) {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(content))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (readers.hasNext()) {
                ImageReader reader = readers.next();
                try {
                    reader.setInput(input);
                    String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                    boolean sizeOk = reader.getWidth(0) <= MAX_SIDE && reader.getHeight(0) <= MAX_SIDE;
                    if (sizeOk && format.equals("png")) {
                        return ".png";
                    }
                    if (sizeOk && (format.equals("jpeg") || format.equals("jpg"))) {
                        return ".jpg";
                    }
                } finally {
                    reader.dispose();
                }
            }
        } catch (IOException e) {
            // Not a readable image; refused below.
        }
        throw new ShopException("removeImages", "Images must be JPEG or PNG files, up to 8000 pixels wide and high");
    }
}
