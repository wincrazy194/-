package com.hydro.common.utils;

import com.hydro.common.context.UserContext;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

@Component
public class JwtUtils {

    @Value("${hydro.jwt.secret:default-jwt-secret-key-must-be-overridden-in-prod}")
    private String secret;

    private Key signingKey;

    @PostConstruct
    public void init() {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(UserContext.LoginUser user) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .setId(java.util.UUID.randomUUID().toString())
                .setIssuedAt(new Date(now))
                .setNotBefore(new Date(now))
                .claim("userId", user.getUserId())
                .claim("tenantId", user.getTenantId())
                .claim("username", user.getUsername())
                .claim("roleCode", user.getRoleCode())
                .claim("enterpriseType", user.getEnterpriseType())
                .setExpiration(new Date(now + EXPIRE_TIME))
                .signWith(signingKey)
                .compact();
    }

    public UserContext.LoginUser parseToken(String token) {
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(signingKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();

            UserContext.LoginUser user = new UserContext.LoginUser();
            user.setUserId(claims.get("userId", Long.class));
            user.setTenantId(claims.get("tenantId", Long.class));
            user.setUsername(claims.get("username", String.class));
            user.setRoleCode(claims.get("roleCode", String.class));
            user.setEnterpriseType(claims.get("enterpriseType", String.class));
            return user;
        } catch (Exception e) {
            return null;
        }
    }

    private static final long EXPIRE_TIME = 24 * 60 * 60 * 1000; // 24 hours
}
