package com.deshibazar.shop.service;

import com.deshibazar.shop.config.ShopProperties;
import com.deshibazar.shop.exception.ShopException;
import com.drew.imaging.ImageMetadataReader;
import com.drew.imaging.ImageProcessingException;
import com.drew.metadata.MetadataException;
import com.drew.metadata.exif.ExifIFD0Directory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.AffineTransformOp;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Turns every uploaded photo into the frame of the shop: 1000 x 1250 pixels, upright, as JPEG.
 * A photo with nearly the right shape is cropped a little. Any other photo is shown completely, and the
 * colours along its edges continue into the space beside it, so that the border is hard to see. Hidden data such as the GPS position is dropped.
 */
@Service
public class ImageStorageService {

    static final int WIDTH = 1000;
    static final int HEIGHT = 1250;
    private static final long MAX_BYTES = 15 * 1024 * 1024;
    private static final int MAX_SIDE = 12000;
    /** Up to this share of the photo may be cut off to fill the frame. */
    private static final double MAX_CROP = 0.12;

    private final Path folder;

    public ImageStorageService(ShopProperties properties) {
        this.folder = Path.of(properties.uploadDir()).toAbsolutePath().normalize();
    }

    /** Prepares all files first, so that nothing is stored when one of them is refused. */
    public List<String> storeAll(List<MultipartFile> files) {
        try {
            List<byte[]> frames = new ArrayList<>();
            for (MultipartFile file : files) {
                if (file.getSize() > MAX_BYTES) {
                    throw new ShopException("images", "Each image can be up to 15 MB");
                }
                frames.add(frame(file.getBytes()));
            }
            Files.createDirectories(folder);
            List<String> urls = new ArrayList<>();
            for (byte[] frame : frames) {
                String name = UUID.randomUUID() + ".jpg";
                Files.write(folder.resolve(name), frame);
                urls.add("/uploads/" + name);
            }
            return urls;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static byte[] frame(byte[] content) throws IOException {
        BufferedImage photo = turnUpright(read(content), orientation(content));
        double fill = Math.max((double) WIDTH / photo.getWidth(), (double) HEIGHT / photo.getHeight());
        double fit = Math.min((double) WIDTH / photo.getWidth(), (double) HEIGHT / photo.getHeight());
        double scale = 1 - fit / fill <= MAX_CROP ? fill : fit;
        int w = Math.max(1, (int) Math.round(photo.getWidth() * scale));
        int h = Math.max(1, (int) Math.round(photo.getHeight() * scale));

        BufferedImage result = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = result.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        int left = (WIDTH - w) / 2;
        int top = (HEIGHT - h) / 2;
        // One pixel of overlap hides rounding gaps.
        if (top > 0) {
            g.drawImage(edge(photo, true, true), 0, 0, WIDTH, top + 1, null);
            g.drawImage(edge(photo, true, false), 0, top + h - 1, WIDTH, HEIGHT - top - h + 1, null);
        }
        if (left > 0) {
            g.drawImage(edge(photo, false, true), 0, 0, left + 1, HEIGHT, null);
            g.drawImage(edge(photo, false, false), left + w - 1, 0, WIDTH - left - w + 1, HEIGHT, null);
        }
        g.drawImage(photo, left, top, w, h, null);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(result, "jpg", out);
        return out.toByteArray();
    }

    /** Reads a JPEG or PNG; the content decides, not the file name. Very large photos are read in a smaller size. */
    private static BufferedImage read(byte[] content) {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(content))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (readers.hasNext()) {
                ImageReader reader = readers.next();
                try {
                    reader.setInput(input);
                    String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                    int width = reader.getWidth(0);
                    int height = reader.getHeight(0);
                    if (List.of("png", "jpeg", "jpg").contains(format) && Math.max(width, height) <= MAX_SIDE) {
                        int step = Math.max(1, Math.min(width, height) / (HEIGHT * 2));
                        ImageReadParam param = reader.getDefaultReadParam();
                        param.setSourceSubsampling(step, step, 0, 0);
                        return onWhite(reader.read(0, param));
                    }
                } finally {
                    reader.dispose();
                }
            }
        } catch (IOException | RuntimeException e) {
            // Not a readable image; refused below.
        }
        throw new ShopException("images", "Images must be JPEG or PNG files, up to 12000 pixels wide and high");
    }

    private static BufferedImage onWhite(BufferedImage image) {
        BufferedImage rgb = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.drawImage(image, 0, 0, Color.WHITE, null);
        g.dispose();
        return rgb;
    }

    /** Phones store photos sideways and add how to turn them. */
    private static int orientation(byte[] content) {
        try {
            ExifIFD0Directory exif = ImageMetadataReader.readMetadata(new ByteArrayInputStream(content))
                    .getFirstDirectoryOfType(ExifIFD0Directory.class);
            return exif != null && exif.containsTag(ExifIFD0Directory.TAG_ORIENTATION)
                    ? exif.getInt(ExifIFD0Directory.TAG_ORIENTATION) : 1;
        } catch (ImageProcessingException | IOException | MetadataException e) {
            return 1;
        }
    }

    static BufferedImage turnUpright(BufferedImage image, int orientation) {
        int w = image.getWidth();
        int h = image.getHeight();
        AffineTransform t = switch (orientation) {
            case 2 -> new AffineTransform(-1, 0, 0, 1, w, 0);
            case 3 -> new AffineTransform(-1, 0, 0, -1, w, h);
            case 4 -> new AffineTransform(1, 0, 0, -1, 0, h);
            case 5 -> new AffineTransform(0, 1, 1, 0, 0, 0);
            case 6 -> new AffineTransform(0, 1, -1, 0, h, 0);
            case 7 -> new AffineTransform(0, -1, -1, 0, h, w);
            case 8 -> new AffineTransform(0, -1, 1, 0, 0, w);
            default -> null;
        };
        if (t == null) {
            return image;
        }
        BufferedImage turned = orientation >= 5 ? new BufferedImage(h, w, BufferedImage.TYPE_INT_RGB)
                : new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        return new AffineTransformOp(t, AffineTransformOp.TYPE_NEAREST_NEIGHBOR).filter(image, turned);
    }

    /** The colours along one edge of the photo as a tiny image, which becomes a soft gradient when it is enlarged. */
    private static BufferedImage edge(BufferedImage photo, boolean horizontal, boolean first) {
        int parts = 8;
        int length = horizontal ? photo.getWidth() : photo.getHeight();
        int across = horizontal ? photo.getHeight() : photo.getWidth();
        int depth = Math.max(1, across / 100);
        int from = first ? 0 : across - depth;
        BufferedImage result = horizontal ? new BufferedImage(parts, 1, BufferedImage.TYPE_INT_RGB)
                : new BufferedImage(1, parts, BufferedImage.TYPE_INT_RGB);
        for (int part = 0; part < parts; part++) {
            int start = Math.min(length - 1, length * part / parts);
            int end = Math.max(start + 1, length * (part + 1) / parts);
            long r = 0;
            long g = 0;
            long b = 0;
            long n = 0;
            for (int i = start; i < end; i++) {
                for (int d = from; d < from + depth; d++) {
                    int rgb = horizontal ? photo.getRGB(i, d) : photo.getRGB(d, i);
                    r += rgb >> 16 & 255;
                    g += rgb >> 8 & 255;
                    b += rgb & 255;
                    n++;
                }
            }
            result.setRGB(horizontal ? part : 0, horizontal ? 0 : part, new Color((int) (r / n), (int) (g / n), (int) (b / n)).getRGB());
        }
        return result;
    }
}
