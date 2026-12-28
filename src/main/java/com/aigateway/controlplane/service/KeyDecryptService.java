package com.aigateway.controlplane.service;

import com.aigateway.controlplane.exception.BizException;
import com.aigateway.controlplane.exception.ServerErrorCode;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Slf4j
@Service
@RequiredArgsConstructor
public class KeyDecryptService {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH = 128;
    private static final int IV_LENGTH = 12;

    @Value("${ai.api-key.crypto.secret}")
    private String secret; // 최소 32바이트 문자열 (환경변수로)

    private SecretKey secretKey;

    public String decryptKey(String encryptedKey) {
        return decrypt(encryptedKey);  // 동기 메서드
    }

    @PostConstruct
    void init() {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalArgumentException("ai.api-key.crypto.secret 는 최소 32바이트 이상이어야 합니다.");
        }
        byte[] use = new byte[32];
        System.arraycopy(keyBytes, 0, use, 0, 32);
        this.secretKey = new SecretKeySpec(use, "AES");
    }
    private String decrypt(String cipherBase64) {
        if (cipherBase64 == null) return null;
        try {
            byte[] combined = Base64.getDecoder().decode(cipherBase64);
            byte[] iv = new byte[IV_LENGTH];
            byte[] cipherBytes = new byte[combined.length - IV_LENGTH];
            System.arraycopy(combined, 0, iv, 0, IV_LENGTH);
            System.arraycopy(combined, IV_LENGTH, cipherBytes, 0, cipherBytes.length);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH, iv));

            byte[] plainBytes = cipher.doFinal(cipherBytes);
            return new String(plainBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("API Key 복호화 실패: {}", e.getMessage());
            throw new BizException(ServerErrorCode.API_KEY_DECRYPT_FAIL);
        }
    }
}
