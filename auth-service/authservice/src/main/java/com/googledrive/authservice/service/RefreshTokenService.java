package com.googledrive.authservice.service;

import com.googledrive.authservice.entity.RefreshToken;
import com.googledrive.authservice.entity.User;
import com.googledrive.authservice.repository.RefreshTokenRepository;
import com.googledrive.authservice.security.jwt.JwtUtil;
import com.googledrive.authservice.util.CookieUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

@Service
@RequiredArgsConstructor
@Slf4j
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtUtil jwtUtil;
    private final CookieUtil cookieUtil;

    @Value("${jwt.refresh.expiration}")
    private long refreshExpirationMs;

    private Date convertToDate(LocalDateTime localDateTime) {
        return Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant());
    }

    private LocalDateTime convertToLocalDateTime(Date date) {
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    public String createNewRefreshToken(User user) {
        String familyId = jwtUtil.generateSessionFamilyId();
        LocalDateTime absoluteExpiry = LocalDateTime.now().plus(Duration.ofMillis(refreshExpirationMs));

        String tokenString = jwtUtil.generateRefreshToken(user.getEmail(),familyId,absoluteExpiry);

        RefreshToken entity = new RefreshToken();
        entity.setToken(tokenString);
        entity.setSessionFamilyId(familyId);
        entity.setUser(user);
        entity.setAbsoluteExpiry(absoluteExpiry);
        entity.setRevoked(false);
        refreshTokenRepository.save(entity);

        return tokenString;
    }

    @Transactional
    public RotationResult rotateRefreshToken(String oldTokenString) {

        RefreshToken oldToken = refreshTokenRepository.findByToken(oldTokenString).orElseThrow(
                ()->new RuntimeException("Refresh token not found - please login again")
        );

        if(oldToken.isRevoked()) {
            refreshTokenRepository.revokeAllBySessionFamily(oldToken.getSessionFamilyId(), oldToken.getToken());
            throw new RuntimeException("Refresh token reuse detected - all sessions revoked. Please try again.");
        }

        if(oldToken.getAbsoluteExpiry().isBefore(LocalDateTime.now())){
            throw new RuntimeException("Refresh token expired - please login again");
        }

        oldToken.setRevoked(true);
        refreshTokenRepository.save(oldToken);

        User user = oldToken.getUser();

        String newTokenString = jwtUtil.generateRefreshToken(
                user.getEmail(),
                oldToken.getSessionFamilyId(),
                oldToken.getAbsoluteExpiry()
        );

        RefreshToken newTokenEntity = new RefreshToken();
        newTokenEntity.setToken(newTokenString);
        newTokenEntity.setSessionFamilyId(oldToken.getSessionFamilyId());
        newTokenEntity.setUser(user);
        newTokenEntity.setAbsoluteExpiry(oldToken.getAbsoluteExpiry());
        newTokenEntity.setRevoked(false);
        refreshTokenRepository.save(newTokenEntity);

        return new RotationResult(newTokenString,user);

    }

    public void revokeToken(String tokenString){
        refreshTokenRepository.findByToken(tokenString).ifPresent(token-> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }

    public static class RotationResult  {
        public final String newRefreshToken;
        public final User user;

        public RotationResult(String newRefreshToken, User user) {
            this.newRefreshToken = newRefreshToken;
            this.user = user;
        }
    }

}
