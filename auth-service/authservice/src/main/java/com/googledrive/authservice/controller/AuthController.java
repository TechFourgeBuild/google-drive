package com.googledrive.authservice.controller;

import com.googledrive.authservice.dto.LoginRequest;
import com.googledrive.authservice.dto.RegisterRequest;
import com.googledrive.authservice.entity.User;
import com.googledrive.authservice.security.jwt.JwtUtil;
import com.googledrive.authservice.service.RefreshTokenService;
import com.googledrive.authservice.service.UserService;
import com.googledrive.authservice.util.CookieUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final RefreshTokenService refreshTokenService;
    private final CookieUtil cookieUtil;
    private final UserService userService;

    @PostMapping("/register")
    public ResponseEntity<?> register (@RequestBody RegisterRequest request) {
        userService.register(request.getName(), request.getEmail(), request.getPassword(), request.getSecretCode());
        return ResponseEntity.ok("User registered successfully! Please login.");
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request, HttpServletResponse response) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(),request.getPassword())
        );

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        User user = userService.getUserByEmail(userDetails.getUsername());

        String accessToken = jwtUtil.generateAccessToken(userDetails,user);
        String refreshToken = refreshTokenService.createNewRefreshToken(user);

        cookieUtil.addRefreshTokenCookie(response,refreshToken);

        return ResponseEntity.ok(Map.of(
                "accessToken", accessToken,
                "email", user.getEmail(),
                "name", user.getName()
        ));
    }

    @PostMapping("/refresh-token")
    public ResponseEntity<?> refreshToken(HttpServletRequest request, HttpServletResponse response) {
        String oldRefreshToken = cookieUtil.getRefreshTokenFromCookie(request);
        if(oldRefreshToken==null){
            throw new RuntimeException("Session expired. Please sign in again");
        }

        RefreshTokenService.RotationResult result = refreshTokenService.rotateRefreshToken(oldRefreshToken);

        UserDetails userDetails = org.springframework.security.core.userdetails.User.builder()
                .username(result.user.getEmail())
                .password(result.user.getPassword())
                .authorities(new SimpleGrantedAuthority("ROLE_"+result.user.getRole().name()))
                .build();

        User user = userService.getUserByEmail(userDetails.getUsername());
        String newAccessToken = jwtUtil.generateAccessToken(userDetails, user);
        cookieUtil.addRefreshTokenCookie(response,result.newRefreshToken);
        return ResponseEntity.ok(Map.of("accessToken",newAccessToken));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest request, HttpServletResponse response) {
        String refreshToken = cookieUtil.getRefreshTokenFromCookie(request);
        if(refreshToken != null) {
            refreshTokenService.revokeToken(refreshToken);
        }

        cookieUtil.clearRefreshTokenCookie(response);
        return ResponseEntity.ok().build();
    }
}
