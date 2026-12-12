package com.ruoyi.framework.web.service;

import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.redis.CacheStore;
import com.ruoyi.common.utils.ServletUtils;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 若依 JWT Token 验证与缓存服务
 */
@Component
public class TokenService {

    @Value("${token.header:Authorization}")
    private String header;

    @Value("${token.secret:wfit-ruoyi-credit-secret-key-2026-change-in-production}")
    private String secret;

    /** 令牌有效期（默认 30 天 = 43200 分钟，与原系统对齐） */
    @Value("${token.expireTime:43200}")
    private int expireTime;

    private static final long MILLIS_MINUTE = 60_000L;
    private static final long MILLIS_MINUTE_TEN = 20 * 60_000L;

    private final CacheStore cacheStore;

    public TokenService(CacheStore cacheStore) {
        this.cacheStore = cacheStore;
    }

    public LoginUser getLoginUser(HttpServletRequest request) {
        String token = getToken(request);
        if (StringUtils.hasText(token)) {
            try {
                Claims claims = parseToken(token);
                String uuid = (String) claims.get(Constants.LOGIN_USER_KEY);
                String userKey = getTokenKey(uuid);
                return cacheStore.get(userKey, LoginUser.class);
            } catch (Exception ignored) {
                return null;
            }
        }
        return null;
    }

    public void setLoginUser(LoginUser loginUser) {
        if (loginUser != null && StringUtils.hasText(loginUser.getToken())) {
            refreshToken(loginUser);
        }
    }

    public void delLoginUser(String token) {
        if (StringUtils.hasText(token)) {
            cacheStore.delete(getTokenKey(token));
        }
    }

    public String createToken(LoginUser loginUser) {
        String uuid = UUID.randomUUID().toString().replace("-", "");
        loginUser.setToken(uuid);
        loginUser.setIpaddr(ServletUtils.getClientIp(ServletUtils.getRequest()));
        refreshToken(loginUser);

        Map<String, Object> claims = new HashMap<>();
        claims.put(Constants.LOGIN_USER_KEY, uuid);
        claims.put("sub", loginUser.getUsername());
        return Jwts.builder()
                .claims(claims)
                .signWith(signingKey())
                .compact();
    }

    public void verifyToken(LoginUser loginUser) {
        long expireAt = loginUser.getExpireTime() == null ? 0L : loginUser.getExpireTime();
        long currentTime = System.currentTimeMillis();
        if (expireAt - currentTime <= MILLIS_MINUTE_TEN) {
            refreshToken(loginUser);
        }
    }

    public void refreshToken(LoginUser loginUser) {
        loginUser.setLoginTime(System.currentTimeMillis());
        loginUser.setExpireTime(loginUser.getLoginTime() + expireTime * MILLIS_MINUTE);
        String userKey = getTokenKey(loginUser.getToken());
        cacheStore.set(userKey, loginUser, expireTime, TimeUnit.MINUTES);
    }

    private Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(signingKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private String getToken(HttpServletRequest request) {
        String token = request.getHeader(header);
        if (StringUtils.hasText(token) && token.startsWith(Constants.TOKEN_PREFIX)) {
            token = token.substring(Constants.TOKEN_PREFIX.length()).trim();
        }
        return token;
    }

    private String getTokenKey(String uuid) {
        return CacheConstants.LOGIN_TOKEN_KEY + uuid;
    }

    private SecretKey signingKey() {
        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            byte[] keyBytes = sha256.digest(secret.getBytes(StandardCharsets.UTF_8));
            return Keys.hmacShaKeyFor(keyBytes);
        } catch (Exception e) {
            throw new IllegalStateException("初始化 JWT 密钥失败", e);
        }
    }
}
