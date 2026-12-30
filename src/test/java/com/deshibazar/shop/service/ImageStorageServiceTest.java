package com.deshibazar.shop.service;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

class ImageStorageServiceTest {

    /** A blue photo with a red square in the middle. */
    private static byte[] photo(int width, int height, String format) throws IOException {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.BLUE);
        g.fillRect(0, 0, width, height);
        g.setColor(Color.RED);
        int side = Math.min(width, height) / 2;
        g.fillRect((width - side) / 2, (height - side) / 2, side, side);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, format, out);
        return out.toByteArray();
    }

    private static BufferedImage framed(byte[] photo) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(ImageStorageService.frame(photo)));
    }

    private static void assertColour(BufferedImage image, int x, int y, Color expected) {
        Color c = new Color(image.getRGB(x, y));
        assertThat(Math.abs(c.getRed() - expected.getRed()) + Math.abs(c.getGreen() - expected.getGreen())
                + Math.abs(c.getBlue() - expected.getBlue())).as("%s at %d,%d", c, x, y).isLessThan(40);
    }

    @Test
    void everyShapeFillsTheFrameWithoutStretching() throws IOException {
        for (int[] size : new int[][]{{3000, 4000}, {4000, 3000}, {500, 500}, {300, 2400}, {4000, 200}}) {
            BufferedImage image = framed(photo(size[0], size[1], "jpg"));
            assertThat(image.getWidth()).isEqualTo(1000);
            assertThat(image.getHeight()).isEqualTo(1250);
            assertColour(image, 500, 625, Color.RED);
            for (int[] corner : new int[][]{{3, 3}, {996, 3}, {3, 1246}, {996, 1246}}) {
                assertColour(image, corner[0], corner[1], Color.BLUE);
            }
            int width = 0;
            int height = 0;
            for (int x = 0; x < 1000; x++) {
                width += new Color(image.getRGB(x, 625)).getRed() > 128 ? 1 : 0;
            }
            for (int y = 0; y < 1250; y++) {
                height += new Color(image.getRGB(500, y)).getRed() > 128 ? 1 : 0;
            }
            assertThat(Math.abs(width - height)).as("the square stays a square").isLessThanOrEqualTo(6);
        }
    }

    @Test
    void transparentPicturesGetAWhiteBackground() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(400, 500, BufferedImage.TYPE_INT_ARGB), "png", out);
        assertColour(framed(out.toByteArray()), 500, 600, Color.WHITE);
    }

    @Test
    void turnsPhonePhotosUpright() {
        // Red marks the corner of the stored image that belongs at the top left of the upright photo.
        int[][] corner = {{0, 0}, {3, 0}, {3, 1}, {0, 1}, {0, 0}, {0, 1}, {3, 1}, {3, 0}};
        for (int orientation = 1; orientation <= 8; orientation++) {
            BufferedImage stored = new BufferedImage(4, 2, BufferedImage.TYPE_INT_RGB);
            stored.setRGB(corner[orientation - 1][0], corner[orientation - 1][1], 0xFF0000);
            BufferedImage upright = ImageStorageService.turnUpright(stored, orientation);
            assertThat(upright.getWidth()).isEqualTo(orientation >= 5 ? 2 : 4);
            assertThat(upright.getRGB(0, 0) & 0xFFFFFF).as("orientation " + orientation).isEqualTo(0xFF0000);
        }
    }

    @Test
    void readsTheOrientationFromTheFile() throws IOException {
        byte[] jpeg = photo(400, 200, "jpg");
        // An EXIF block that only says "turn 90 degrees" (orientation 6).
        byte[] exif = {(byte) 0xFF, (byte) 0xE1, 0, 34, 'E', 'x', 'i', 'f', 0, 0, 'M', 'M', 0, 42, 0, 0, 0, 8,
                0, 1, 0x01, 0x12, 0, 3, 0, 0, 0, 1, 0, 6, 0, 0, 0, 0, 0, 0};
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(jpeg, 0, 2);
        out.write(exif);
        out.write(jpeg, 2, jpeg.length - 2);
        // Upright it is 200 x 400: the red square of 100 becomes 312 pixels wide instead of 250.
        BufferedImage image = framed(out.toByteArray());
        assertColour(image, 500 - 140, 625, Color.RED);
        assertColour(framed(jpeg), 500 - 140, 625, Color.BLUE);
    }
}
