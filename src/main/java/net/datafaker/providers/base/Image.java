package net.datafaker.providers.base;

import java.awt.Color;

import static java.util.Objects.requireNonNull;
import static net.datafaker.providers.base.Image.ImageType.BMP;
import static net.datafaker.providers.base.Image.ImageType.GIF;
import static net.datafaker.providers.base.Image.ImageType.JPEG;
import static net.datafaker.providers.base.Image.ImageType.PNG;
import static net.datafaker.providers.base.Image.ImageType.SVG;
import static net.datafaker.providers.base.Image.ImageType.TIFF;

/**
 * Generates base64 encoded raster and vector images.
 *
 * @since 2.3.0
 */
public class Image extends AbstractProvider<BaseProviders> {

    private static final int DEFAULT_WIDTH = 256;
    private static final int DEFAULT_HEIGHT = 256;

    public enum ImageType {
        // See https://developer.mozilla.org/en-US/docs/Web/HTTP/Basics_of_HTTP/MIME_types/Common_types
        BMP("image/bmp"),
        GIF("image/gif"),
        JPEG("image/jpeg"),
        PNG("image/png"),
        SVG("image/svg+xml"),
        TIFF("image/tiff");

        private final String mimeType;

        ImageType(String mimeType) {
            this.mimeType = mimeType;
        }

        public String getMimeType() {
            return mimeType;
        }
    }

    protected Image(BaseProviders faker) {
        super(faker);
    }

    public String base64BMP() {
        return base64(ImageBuilder.builder().type(BMP).build());
    }

    public String base64GIF() {
        return base64(ImageBuilder.builder().type(GIF).build());
    }

    public String base64JPG() {
        return base64JPEG();
    }

    public String base64JPEG() {
        return base64(ImageBuilder.builder().type(JPEG).build());
    }

    public String base64PNG() {
        return base64(ImageBuilder.builder().type(PNG).build());
    }

    public String base64SVG() {
        return base64(ImageBuilder.builder().type(SVG).build());
    }

    public String base64TIFF() {
        return generateBase64RasterImage(TIFF, DEFAULT_WIDTH, DEFAULT_HEIGHT);
    }

    public String base64(Base64ImageRuleConfig config) {
        if (config.imageType == SVG) {
            return generateBase64VectorImage(config.imageType(), config.width(), config.height());
        } else {
            return generateBase64RasterImage(config.imageType(), config.width(), config.height());
        }
    }

    public record Base64ImageRuleConfig(ImageType imageType, int width, int height) { }

    public static class ImageBuilder {
        private ImageType imageType = PNG;
        private int width = DEFAULT_WIDTH;
        private int height = DEFAULT_HEIGHT;

        private ImageBuilder() {
        }

        public static ImageBuilder builder() {
            return new ImageBuilder();
        }

        public Base64ImageRuleConfig build() {
            return new Base64ImageRuleConfig(imageType, width, height);
        }

        public ImageBuilder type(ImageType imageType) {
            this.imageType = requireNonNull(imageType, "Image type cannot be null");
            return this;
        }

        public ImageBuilder width(int width) {
            if (width <= 0) {
                throw new IllegalArgumentException("Width must be greater than 0");
            }

            this.width = width;
            return this;
        }

        public ImageBuilder height(int height) {
            if (height <= 0) {
                throw new IllegalArgumentException("Height must be greater than 0");
            }

            this.height = height;
            return this;
        }
    }

    private String generateBase64RasterImage(ImageType imageType, int width, int height) {
        return ImageBase64Renderer.renderRaster(imageType, width, height, this::randomColor);
    }

    private String generateBase64VectorImage(ImageType imageType, int width, int height) {
        // Preserve existing behavior: SVG output always uses the default dimensions.
        return ImageBase64Renderer.renderVector(imageType, DEFAULT_WIDTH, DEFAULT_HEIGHT, this::randomColor);
    }

    private Color randomColor() {
        // Convert the bytes to unsigned integers (0-255) for RGB
        byte[] randomBytes = faker.random().nextRandomBytes(3);
        int red = randomBytes[0] & 0xFF;
        int green = randomBytes[1] & 0xFF;
        int blue = randomBytes[2] & 0xFF;
        return new Color(red, green, blue);
    }
}
