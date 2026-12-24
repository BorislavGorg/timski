package mk.znajko.avatar;

import mk.znajko.model.AvatarImage;
import mk.znajko.web.ApiException;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Iterator;

/**
 * Безбедна обработка на прикачена слика. Не му се верува на браузерот: типот се проверува по
 * содржината, димензиите се читаат пред декодирање (заштита од „бомби“), а сликата секогаш се
 * исцртува одново како JPEG, па метаподатоците (на пр. GPS) и скриената содржина не се зачувуваат.
 */
final class ImageProcessor {

    /** Сите аватари имаат исти димензии: доволно за остар приказ и на екрани со голема густина. */
    static final int SIZE = 320;
    static final int MAX_INPUT_BYTES = 1_048_576;
    private static final int MAX_DIMENSION = 6000;
    private static final long MAX_PIXELS = 24_000_000L;

    private ImageProcessor() {
    }

    /** @param dataUrl "data:image/jpeg;base64,..." од алатката за сечење во фронтендот */
    static byte[] process(String dataUrl) {
        return encode(square(decode(bytes(dataUrl))));
    }

    private static byte[] bytes(String dataUrl) {
        int comma = dataUrl.indexOf(',');
        if (!dataUrl.startsWith("data:image/") || comma < 0 || !dataUrl.substring(0, comma).endsWith(";base64")) {
            throw ApiException.badRequest("error.avatar.format");
        }
        // 4 знаци base64 = 3 бајти: големината се знае и пред декодирање
        if ((dataUrl.length() - comma) / 4L * 3L > MAX_INPUT_BYTES) {
            throw ApiException.badRequest("error.avatar.tooLarge");
        }
        try {
            return Base64.getDecoder().decode(dataUrl.substring(comma + 1));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("error.avatar.damaged");
        }
    }

    private static BufferedImage decode(byte[] bytes) {
        String format = sniff(bytes);
        if (format == null) {
            throw ApiException.badRequest("error.avatar.format");
        }
        ImageReader reader = ImageIO.getImageReadersByFormatName(format).next();
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            reader.setInput(in, true, true);
            int width = reader.getWidth(0);
            int height = reader.getHeight(0);
            if (width > MAX_DIMENSION || height > MAX_DIMENSION || (long) width * height > MAX_PIXELS) {
                throw ApiException.badRequest("error.avatar.tooLarge");
            }
            return reader.read(0);
        } catch (IOException | RuntimeException e) {
            if (e instanceof ApiException api) {
                throw api;
            }
            throw ApiException.badRequest("error.avatar.damaged");
        } finally {
            reader.dispose();
        }
    }

    /** Тип според првите бајти. WebP се претвора во JPEG уште во браузерот, при сечењето. */
    private static String sniff(byte[] b) {
        if (b.length > 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "jpeg";
        }
        if (b.length > 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == '\r' && b[5] == '\n' && b[6] == 0x1A && b[7] == '\n') {
            return "png";
        }
        return null;
    }

    /** Средишен квадрат, намален во чекори (секој најмногу двојно) за да остане остра сликата. */
    private static BufferedImage square(BufferedImage source) {
        int side = Math.min(source.getWidth(), source.getHeight());
        BufferedImage current = source.getSubimage((source.getWidth() - side) / 2, (source.getHeight() - side) / 2,
                side, side);
        while (current.getWidth() / 2 >= SIZE) {
            current = scale(current, current.getWidth() / 2);
        }
        return scale(current, SIZE);
    }

    private static BufferedImage scale(BufferedImage source, int size) {
        BufferedImage target = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = target.createGraphics();
        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, size, size);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(source, 0, 0, size, size, null);
        } finally {
            g.dispose();
        }
        return target;
    }

    private static byte[] encode(BufferedImage image) {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        ImageWriter writer = writers.next();
        try {
            for (float quality = 0.9f; ; quality -= 0.15f) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                try (ImageOutputStream ios = ImageIO.createImageOutputStream(out)) {
                    writer.setOutput(ios);
                    ImageWriteParam param = writer.getDefaultWriteParam();
                    param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                    param.setCompressionQuality(quality);
                    writer.write(null, new IIOImage(image, null, null), param);
                }
                if (out.size() <= AvatarImage.MAX_BYTES || quality < 0.4f) {
                    return out.toByteArray();
                }
            }
        } catch (IOException e) {
            throw ApiException.badRequest("error.avatar.damaged");
        } finally {
            writer.dispose();
        }
    }
}
