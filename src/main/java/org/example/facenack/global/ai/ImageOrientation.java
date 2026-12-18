package org.example.facenack.global.ai;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/**
 * 폰 사진의 EXIF 회전 정보(Orientation)를 읽어 사진을 바로 세운다.
 * ImageIO는 이 정보를 무시해서, 세로로 찍은 사진이 옆으로 누운 채 읽힌다.
 */
final class ImageOrientation {

    private ImageOrientation() {
    }

    /** JPEG의 EXIF Orientation 값(1~8). 없거나 읽을 수 없으면 1(그대로). */
    static int read(byte[] jpeg) {
        try {
            if (jpeg.length < 4 || (jpeg[0] & 0xFF) != 0xFF || (jpeg[1] & 0xFF) != 0xD8) return 1;
            int pos = 2;
            while (pos + 4 <= jpeg.length) {
                if ((jpeg[pos] & 0xFF) != 0xFF) return 1;
                int marker = jpeg[pos + 1] & 0xFF;
                if (marker == 0xDA || marker == 0xD9) return 1; // 이미지 데이터 시작 전까지 EXIF가 없으면 끝
                int length = u16(jpeg, pos + 2, false);
                if (marker == 0xE1 && length >= 8 && startsWithExif(jpeg, pos + 4)) {
                    return orientationFromTiff(jpeg, pos + 10, pos + 2 + length);
                }
                pos += 2 + length;
            }
        } catch (IndexOutOfBoundsException e) {
            // 깨진 EXIF는 무시
        }
        return 1;
    }

    /** Orientation 값에 맞게 돌리거나 뒤집은 이미지. 1이면 원본 그대로. */
    static BufferedImage apply(BufferedImage src, int orientation) {
        if (orientation < 2 || orientation > 8) return src;
        int w = src.getWidth(), h = src.getHeight();
        boolean swap = orientation >= 5; // 5~8은 가로세로가 바뀜
        // 원본 좌표 (x, y) -> 결과 좌표 (x', y'). 인자 순서: m00, m10, m01, m11, m02, m12
        AffineTransform t = switch (orientation) {
            case 2 -> new AffineTransform(-1, 0, 0, 1, w, 0);   // 좌우 반전: x'=w-x, y'=y
            case 3 -> new AffineTransform(-1, 0, 0, -1, w, h);  // 180도: x'=w-x, y'=h-y
            case 4 -> new AffineTransform(1, 0, 0, -1, 0, h);   // 상하 반전: x'=x, y'=h-y
            case 5 -> new AffineTransform(0, 1, 1, 0, 0, 0);    // 대각 반전: x'=y, y'=x
            case 6 -> new AffineTransform(0, 1, -1, 0, h, 0);   // 시계 90도: x'=h-y, y'=x
            case 7 -> new AffineTransform(0, -1, -1, 0, h, w);  // 반대 대각 반전: x'=h-y, y'=w-x
            default -> new AffineTransform(0, -1, 1, 0, 0, w);  // 8, 반시계 90도: x'=y, y'=w-x
        };
        BufferedImage dst = new BufferedImage(swap ? h : w, swap ? w : h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = dst.createGraphics();
        g.drawImage(src, t, null);
        g.dispose();
        return dst;
    }

    private static boolean startsWithExif(byte[] b, int p) {
        return b[p] == 'E' && b[p + 1] == 'x' && b[p + 2] == 'i' && b[p + 3] == 'f' && b[p + 4] == 0 && b[p + 5] == 0;
    }

    private static int orientationFromTiff(byte[] b, int tiff, int end) {
        boolean little = b[tiff] == 'I' && b[tiff + 1] == 'I';
        int ifd = tiff + u32(b, tiff + 4, little);
        if (ifd + 2 > end) return 1;
        int count = u16(b, ifd, little);
        for (int i = 0; i < count; i++) {
            int entry = ifd + 2 + i * 12;
            if (entry + 12 > end) return 1;
            if (u16(b, entry, little) == 0x0112) {
                int value = u16(b, entry + 8, little);
                return value >= 1 && value <= 8 ? value : 1;
            }
        }
        return 1;
    }

    private static int u16(byte[] b, int p, boolean little) {
        int a = b[p] & 0xFF, c = b[p + 1] & 0xFF;
        return little ? (c << 8) | a : (a << 8) | c;
    }

    private static int u32(byte[] b, int p, boolean little) {
        return little
                ? (b[p] & 0xFF) | (b[p + 1] & 0xFF) << 8 | (b[p + 2] & 0xFF) << 16 | (b[p + 3] & 0xFF) << 24
                : (b[p] & 0xFF) << 24 | (b[p + 1] & 0xFF) << 16 | (b[p + 2] & 0xFF) << 8 | (b[p + 3] & 0xFF);
    }
}
