package com.googledrive.authservice.security.jwt;

import com.googledrive.authservice.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtUtil {

    @Value("${jwt.access.secret}")
    private String accessTokenSecret;

    @Value("${jwt.refresh.secret}")
    private String refreshTokenSecret;

    @Value("${jwt.access.expiration}")
    private long accessTokenExpiry;

    @Value("${jwt.refresh.expiration}")
    private long refreshTokenExpiry;

    private SecretKey getAccessSigninKey() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(accessTokenSecret));
    }

    private SecretKey getRefreshSigninKey() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(refreshTokenSecret));
    }

    public String generateAccessToken(UserDetails userDetails, User user) {
        return Jwts.builder()
                .subject(userDetails.getUsername())
                .claim("type","access")
                .claim("userId", user.getId())
                .claim("role", user.getRole().name())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis()+accessTokenExpiry))
                .signWith(getAccessSigninKey())
                .compact();
    }

    public Date convertToDate(LocalDateTime localDateTime) {
        return Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant());
    }

    public String generateRefreshToken(String username, String familyId, LocalDateTime absoluteExpiry) {
        return Jwts.builder()
                .subject(username)
                .claim("type","refresh")
                .claim("familyId",familyId)
                .issuedAt(new Date())
                .expiration(convertToDate(absoluteExpiry))
                .signWith(getRefreshSigninKey())
                .compact();
    }

    public String generateSessionFamilyId() {
        return UUID.randomUUID().toString();
    }

    private Claims extractClaims(String token, boolean isRefreshToken) {
        SecretKey key = !isRefreshToken ? getAccessSigninKey() : getRefreshSigninKey();
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractUsername(String token, boolean isRefreshToken) {
        return extractClaims(token,isRefreshToken).getSubject();
    }

    public String extractFamilyId(String token) {
        return extractClaims(token,true).get("familyId",String.class);
    }

    public boolean isTokenExpired(String token, boolean isRefreshToken) {
        return extractClaims(token,isRefreshToken).getExpiration().before(new Date());
    }

    public boolean validateAccessToken(String token,UserDetails userDetails) {
        try {
            return extractUsername(token,false).equals(userDetails.getUsername()) && !isTokenExpired(token,false);
        } catch (Exception e) {
            return false;
        }
    }

    public boolean validateRefreshToken(String token) {
        try {
            extractUsername(token,true);
            return !isTokenExpired(token,true);
        } catch (Exception e) {
            return false;
        }
    }
}
