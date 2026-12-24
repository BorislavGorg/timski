package mk.znajko.avatar;

import mk.znajko.TestImages;
import mk.znajko.model.AvatarImage;
import mk.znajko.web.ApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Секоја прикачена слика излегува како JPEG 320×320, а сè што не е слика се одбива. */
class ImageProcessorTest {

    @ParameterizedTest
    @CsvSource({"jpeg,320,320", "png,1200,700", "png,300,900", "jpeg,100,100", "png,2000,2000"})
    void everyPhotoBecomesASquareJpegOfTheSameSize(String format, int width, int height) {
        byte[] result = ImageProcessor.process(TestImages.dataUrl(format, width, height));

        assertThat(result.length).isLessThanOrEqualTo(AvatarImage.MAX_BYTES);
        assertThat(result[0] & 0xFF).isEqualTo(0xFF);
        assertThat(result[1] & 0xFF).isEqualTo(0xD8);
        BufferedImage image = TestImages.read(result);
        assertThat(image.getWidth()).isEqualTo(320);
        assertThat(image.getHeight()).isEqualTo(320);
        // се зема средишниот квадрат (зелен), не се растегнува целата слика (црвени рабови)
        for (int x : new int[]{10, 160, 309}) {
            Color c = new Color(image.getRGB(x, x));
            assertThat(c.getGreen()).isGreaterThan(200);
            assertThat(c.getRed()).isLessThan(60);
        }
    }

    @Test
    void rejectsAnythingThatIsNotAPhoto() {
        byte[] html = "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8);
        byte[] svg = "<svg xmlns='http://www.w3.org/2000/svg'/>".getBytes(StandardCharsets.UTF_8);
        byte[] brokenJpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2, 3, 4, 5, 6, 7};

        assertRejected("https://example.com/me.jpg", "error.avatar.format");
        assertRejected("data:text/html;base64,AAAA", "error.avatar.format");
        // типот што го тврди клиентот не е важен, се гледа содржината
        assertRejected(TestImages.dataUrl("png", html), "error.avatar.format");
        assertRejected(TestImages.dataUrl("svg+xml", svg), "error.avatar.format");
        assertRejected(TestImages.dataUrl("jpeg", brokenJpeg), "error.avatar.damaged");
        assertRejected("data:image/png;base64,***", "error.avatar.damaged");
        assertRejected(TestImages.dataUrl("jpeg", new byte[ImageProcessor.MAX_INPUT_BYTES + 10]), "error.avatar.tooLarge");
    }

    /** Мал фајл што тврди дека е огромна слика: се одбива според заглавието, без да се отвори. */
    @Test
    void rejectsAnImageWithHugeDimensionsWithoutDecodingIt() {
        assertRejected(TestImages.dataUrl("png", 7000, 10), "error.avatar.tooLarge");
    }

    private static void assertRejected(String dataUrl, String key) {
        assertThatThrownBy(() -> ImageProcessor.process(dataUrl))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getMessageKey()).isEqualTo(key));
    }
}
