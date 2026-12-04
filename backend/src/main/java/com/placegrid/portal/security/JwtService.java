package com.placegrid.portal.security;

import com.placegrid.portal.config.AppProperties;
import com.placegrid.portal.domain.entity.User;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class JwtService {

    private static final String HEADER_JSON = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private final byte[] secretBytes;
    private final long expirationMs;
    private final ObjectMapper objectMapper;

    public JwtService(AppProperties appProperties, ObjectMapper objectMapper) {
        this.secretBytes = appProperties.jwt().secret().getBytes(StandardCharsets.UTF_8);
        this.expirationMs = appProperties.jwt().expirationMs();
        this.objectMapper = objectMapper;
    }

    public String generateToken(User user) {
        long nowSec = Instant.now().getEpochSecond();
        long expSec = nowSec + Math.max(60, expirationMs / 1000);

        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("sub", user.getEmail());
        claims.put("uid", user.getId());
        claims.put("role", user.getRole().name());
        claims.put("name", user.getFullName());
        claims.put("iat", nowSec);
        claims.put("exp", expSec);

        String headerPart = base64UrlEncode(HEADER_JSON.getBytes(StandardCharsets.UTF_8));
        String payloadPart = base64UrlEncode(objectMapper.writeValueAsString(claims).getBytes(StandardCharsets.UTF_8));
        String signingInput = headerPart + "." + payloadPart;
        String signaturePart = sign(signingInput);
        return signingInput + "." + signaturePart;
    }

    public Optional<TokenClaims> parseAndValidate(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return Optional.empty();
        }
        try {
            String signingInput = parts[0] + "." + parts[1];
            String expectedSig = sign(signingInput);
            if (!MessageDigest.isEqual(
                    expectedSig.getBytes(StandardCharsets.UTF_8),
                    parts[2].getBytes(StandardCharsets.UTF_8))) {
                return Optional.empty();
            }
            byte[] decoded = Base64.getUrlDecoder().decode(parts[1]);
            Map<String, Object> claims = objectMapper.readValue(
                    new String(decoded, StandardCharsets.UTF_8),
                    new TypeReference<>() {}
            );
            Number expNum = (Number) claims.get("exp");
            if (expNum == null || Instant.now().getEpochSecond() >= expNum.longValue()) {
                return Optional.empty();
            }
            String email = String.valueOf(claims.get("sub"));
            long userId = ((Number) claims.get("uid")).longValue();
            String role = String.valueOf(claims.get("role"));
            return Optional.of(new TokenClaims(userId, email, role));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    private String sign(String input) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
            byte[] signature = mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
            return base64UrlEncode(signature);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to sign JWT token", ex);
        }
    }

    private String base64UrlEncode(byte[] data) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(data);
    }

    public record TokenClaims(long userId, String email, String role) {}
}
