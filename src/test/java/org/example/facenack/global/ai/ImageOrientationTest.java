package org.example.facenack.global.ai;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

class ImageOrientationTest {

    private static final int RED = 0xFF0000;

    @ParameterizedTest
    @CsvSource({"1,II", "6,II", "8,MM", "3,MM"})
    void readsExifOrientationFromJpeg(int orientation, String byteOrder) throws IOException {
        assertThat(ImageOrientation.read(withExif(jpeg(), orientation, byteOrder.equals("II")))).isEqualTo(orientation);
    }

    @Test
    void returnsOneWhenNoExifOrNotJpeg() throws IOException {
        assertThat(ImageOrientation.read(jpeg())).isEqualTo(1);
        assertThat(ImageOrientation.read(new byte[]{1, 2, 3})).isEqualTo(1);
    }

    /** 4x2 이미지의 왼쪽 위 (0,0)에 빨간 점을 찍고, 회전 후 그 점이 어디로 가는지 본다. */
    @ParameterizedTest
    @CsvSource({
            "1, 4, 2, 0, 0",
            "2, 4, 2, 3, 0",
            "3, 4, 2, 3, 1",
            "4, 4, 2, 0, 1",
            "5, 2, 4, 0, 0",
            "6, 2, 4, 1, 0",
            "7, 2, 4, 1, 3",
            "8, 2, 4, 0, 3"
    })
    void rotatesOrFlipsByOrientation(int orientation, int width, int height, int redX, int redY) {
        BufferedImage src = new BufferedImage(4, 2, BufferedImage.TYPE_INT_RGB);
        src.setRGB(0, 0, RED);

        BufferedImage dst = ImageOrientation.apply(src, orientation);

        assertThat(dst.getWidth()).isEqualTo(width);
        assertThat(dst.getHeight()).isEqualTo(height);
        assertThat(dst.getRGB(redX, redY) & 0xFFFFFF).isEqualTo(RED);
    }

    private static byte[] jpeg() throws IOException {
        var out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(4, 2, BufferedImage.TYPE_INT_RGB), "jpg", out);
        return out.toByteArray();
    }

    /** SOI 바로 뒤에 Orientation 태그 하나만 있는 EXIF(APP1)를 끼워 넣는다. */
    private static byte[] withExif(byte[] jpeg, int orientation, boolean little) {
        byte[] tiff = little
                ? new byte[]{'I', 'I', 42, 0, 8, 0, 0, 0, 1, 0, 0x12, 0x01, 3, 0, 1, 0, 0, 0, (byte) orientation, 0, 0, 0, 0, 0, 0, 0}
                : new byte[]{'M', 'M', 0, 42, 0, 0, 0, 8, 0, 1, 0x01, 0x12, 0, 3, 0, 0, 0, 1, 0, (byte) orientation, 0, 0, 0, 0, 0, 0};
        int length = 2 + 6 + tiff.length;
        var out = new ByteArrayOutputStream();
        out.write(0xFF);
        out.write(0xD8);
        out.write(0xFF);
        out.write(0xE1);
        out.write(length >> 8);
        out.write(length & 0xFF);
        out.writeBytes(new byte[]{'E', 'x', 'i', 'f', 0, 0});
        out.writeBytes(tiff);
        out.write(jpeg, 2, jpeg.length - 2);
        return out.toByteArray();
    }
}
