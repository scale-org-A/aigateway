package com.aigateway.controlplane.util;

import java.util.Base64;

/**
 * base64 데이터의 매직 바이트로 실제 MIME 타입을 감지
 * 클라이언트 입력값과 무관하게 파일 내용 기반으로 판단
 */
public class FileTypeDetector {

    private FileTypeDetector() {}

    /**
     * base64 문자열을 디코딩하여 MIME 타입 감지
     * 감지 실패 시 클라이언트가 제공한 fallbackMimeType 반환
     */
    public static String detect(String base64, String fallbackMimeType) {
        if (base64 == null || base64.isBlank()) return fallbackMimeType;
        try {
            byte[] bytes = Base64.getDecoder().decode(base64);
            String detected = fromMagicBytes(bytes);
            return detected != null ? detected : fallbackMimeType;
        } catch (Exception e) {
            return fallbackMimeType;
        }
    }

    private static String fromMagicBytes(byte[] b) {
        if (b.length < 4) return null;

        // JPEG: FF D8 FF
        if (b[0] == (byte) 0xFF && b[1] == (byte) 0xD8 && b[2] == (byte) 0xFF) {
            return "image/jpeg";
        }
        // PNG: 89 50 4E 47
        if (b[0] == (byte) 0x89 && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47) {
            return "image/png";
        }
        // GIF: 47 49 46 38 (GIF8)
        if (b[0] == 0x47 && b[1] == 0x49 && b[2] == 0x46 && b[3] == 0x38) {
            return "image/gif";
        }
        // WebP: RIFF....WEBP
        if (b.length >= 12
                && b[0] == 0x52 && b[1] == 0x49 && b[2] == 0x46 && b[3] == 0x46
                && b[8] == 0x57 && b[9] == 0x45 && b[10] == 0x42 && b[11] == 0x50) {
            return "image/webp";
        }
        // PDF: %PDF
        if (b[0] == 0x25 && b[1] == 0x50 && b[2] == 0x44 && b[3] == 0x46) {
            return "application/pdf";
        }
        // BMP: BM
        if (b[0] == 0x42 && b[1] == 0x4D) {
            return "image/bmp";
        }
        // TIFF LE: II*\0
        if (b[0] == 0x49 && b[1] == 0x49 && b[2] == 0x2A && b[3] == 0x00) {
            return "image/tiff";
        }
        // TIFF BE: MM\0*
        if (b[0] == 0x4D && b[1] == 0x4D && b[2] == 0x00 && b[3] == 0x2A) {
            return "image/tiff";
        }

        return null;
    }
}
