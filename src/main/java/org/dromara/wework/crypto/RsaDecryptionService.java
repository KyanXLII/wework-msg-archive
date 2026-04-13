package org.dromara.wework.crypto;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bouncycastle.asn1.pkcs.PKCSObjectIdentifiers;
import org.bouncycastle.asn1.pkcs.PrivateKeyInfo;
import org.bouncycastle.asn1.pkcs.RSAPrivateKey;
import org.bouncycastle.asn1.x509.AlgorithmIdentifier;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;

@Slf4j
@Service
@RequiredArgsConstructor
public class RsaDecryptionService {

    private final WecomConfig wecomConfig;

    private PrivateKey privateKey;

    @PostConstruct
    void init() {
        byte[] keyBytes = loadKeyBytes();
        this.privateKey = parsePrivateKey(keyBytes);
        log.info("RSA private key loaded: keySize={}bits, format={}",
                privateKey.getEncoded().length * 8, privateKey.getFormat());
    }

    public String decryptEncryptRandomKey(String encryptRandomKey) {
        try {
            byte[] encrypted = Base64.getDecoder().decode(encryptRandomKey);
            Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
            cipher.init(Cipher.DECRYPT_MODE, privateKey);
            byte[] decrypted = cipher.doFinal(encrypted);
            return new String(decrypted);
        } catch (Exception e) {
            throw new RuntimeException("Failed to decrypt encrypt_random_key: " + e.getMessage(), e);
        }
    }

    public boolean supportsKeyVersion(int publicKeyVer) {
        return true;
    }

    private byte[] loadKeyBytes() {
        if (wecomConfig.getRsaKeyPath() != null && !wecomConfig.getRsaKeyPath().isBlank()) {
            log.info("Loading RSA private key from file: {}", wecomConfig.getRsaKeyPath());
            return loadKeyFromFile(wecomConfig.getRsaKeyPath());
        }
        if (wecomConfig.getRsaKeyBase64() != null && !wecomConfig.getRsaKeyBase64().isBlank()) {
            log.info("Loading RSA private key from base64 configuration");
            return Base64.getDecoder().decode(wecomConfig.getRsaKeyBase64().trim());
        }
        throw new IllegalStateException(
                "No RSA private key configured. Set either wecom.rsa-key-path or wecom.rsa-key-base64");
    }

    private byte[] loadKeyFromFile(String path) {
        try {
            String content = Files.readString(Path.of(path));
            return parsePemContent(content);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read RSA key file: " + path, e);
        }
    }

    private byte[] parsePemContent(String content) {
        String trimmed = content.trim();
        if (trimmed.contains("-----BEGIN")) {
            return stripPemHeaders(trimmed);
        }
        return Base64.getDecoder().decode(trimmed);
    }

    private byte[] stripPemHeaders(String pem) {
        String base64 = pem
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replace("-----BEGIN RSA PRIVATE KEY-----", "")
                .replace("-----END RSA PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        return Base64.getDecoder().decode(base64);
    }

    private PrivateKey parsePrivateKey(byte[] keyBytes) {
        // Try PKCS#8 first (standard Java)
        try {
            PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(keyBytes);
            KeyFactory factory = KeyFactory.getInstance("RSA");
            return factory.generatePrivate(spec);
        } catch (Exception ignored) {
            log.debug("PKCS#8 parsing failed, trying PKCS#1 via Bouncy Castle");
        }

        // Try PKCS#1: convert to PKCS#8 using Bouncy Castle ASN1, then parse with standard Java
        try {
            RSAPrivateKey rsaKey = RSAPrivateKey.getInstance(keyBytes);
            PrivateKeyInfo pki = new PrivateKeyInfo(
                    new AlgorithmIdentifier(PKCSObjectIdentifiers.rsaEncryption),
                    rsaKey);
            PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(pki.getEncoded());
            KeyFactory factory = KeyFactory.getInstance("RSA");
            return factory.generatePrivate(spec);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to parse RSA private key (tried PKCS#8 and PKCS#1)", e);
        }
    }
}
