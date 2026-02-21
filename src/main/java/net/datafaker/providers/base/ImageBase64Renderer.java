package net.datafaker.providers.base;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.function.Supplier;

import static java.awt.Color.WHITE;

final class ImageBase64Renderer {
    private ImageBase64Renderer() {
    }

    static String renderRaster(Image.ImageType imageType, int width, int height, Supplier<Color> randomColorSupplier) {
        BufferedImage bufferedImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = bufferedImage.createGraphics();

        int boxSize = Math.max(1, width / 8);
        graphics.setColor(WHITE);
        graphics.fillRect(0, 0, width, height);

        for (int y = 0; y < height; y += boxSize) {
            for (int x = 0; x < width; x += boxSize) {
                graphics.setColor(randomColorSupplier.get());
                graphics.fillRect(x, y, boxSize, boxSize);
            }
        }
        graphics.dispose();

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ImageIO.write(bufferedImage, imageType.name(), baos);
            byte[] imageBytes = baos.toByteArray();
            return "data:" + imageType.getMimeType() + ";base64," + Base64.getEncoder().encodeToString(imageBytes);
        } catch (IOException e) {
            throw new RuntimeException("Failed to generate image %s of size %sx%s".formatted(imageType, width, height), e);
        }
    }

    static String renderVector(Image.ImageType imageType, int width, int height, Supplier<Color> randomColorSupplier) {
        StringBuilder svg = new StringBuilder();
        svg.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"").append(width).append("\" height=\"").append(height).append("\">");

        int boxSize = Math.max(1, width / 8);
        for (int y = 0; y < height; y += boxSize) {
            for (int x = 0; x < width; x += boxSize) {
                Color color = randomColorSupplier.get();
                String rgbHex = String.format("#%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue());
                svg.append("<rect x=\"").append(x)
                    .append("\" y=\"").append(y)
                    .append("\" width=\"").append(boxSize)
                    .append("\" height=\"").append(boxSize)
                    .append("\" fill=\"").append(rgbHex)
                    .append("\"/>");
            }
        }
        svg.append("</svg>");
        return "data:" + imageType.getMimeType() + ";base64,"
            + Base64.getEncoder().encodeToString(svg.toString().getBytes());
    }
}
