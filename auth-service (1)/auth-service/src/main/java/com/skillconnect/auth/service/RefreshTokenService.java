package com.skillconnect.auth.service;

import com.skillconnect.auth.exception.ApiException;
import com.skillconnect.auth.model.RefreshToken;
import com.skillconnect.auth.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository repository;
    private final long refreshDays;
    private final SecureRandom random = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository repository,
                               @Value("${jwt.refresh-expiration-days}") long refreshDays) {
        this.repository = repository;
        this.refreshDays = refreshDays;
    }

    /** Creates a refresh token and returns the RAW value. Only its hash is saved. */
    public String issue(Long userId) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        repository.save(new RefreshToken(userId, hash(raw), Instant.now().plus(refreshDays, ChronoUnit.DAYS)));
        return raw;
    }

    /**
     * Validates a refresh token and marks it as used (rotation). Returns the user it belongs to.
     * noRollbackFor matters: on reuse we revoke all sessions AND throw. Without it, the exception
     * would roll the revocation back and the protection would silently do nothing.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public Long consume(String raw) {
        RefreshToken token = repository.findByTokenHash(hash(raw))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

        if (token.isRevoked()) {
            // A revoked token came back: it may have been stolen, so end every session of this user
            repository.revokeAllForUser(token.getUserId());
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token reuse detected. Please log in again");
        }
        if (token.getExpiresAt().isBefore(Instant.now())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token expired. Please log in again");
        }
        token.revoke();
        repository.save(token);
        return token.getUserId();
    }

    @Transactional
    public void revoke(String raw) {
        repository.findByTokenHash(hash(raw)).ifPresent(t -> {
            t.revoke();
            repository.save(t);
        });
    }

    @Transactional
    public void revokeAll(Long userId) {
        repository.revokeAllForUser(userId);
    }

    private String hash(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
