package com.example.restapistarter.auth.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.restapistarter.auth.dao.AccountDao;
import com.example.restapistarter.auth.dao.AuthTokenDao;
import com.example.restapistarter.auth.model.domain.AccountDO;
import com.example.restapistarter.auth.model.domain.AuthTokenDO;
import com.example.restapistarter.auth.model.dto.IssuedTokenDTO;
import com.example.restapistarter.common.BaseStatusCodeEnum;
import com.example.restapistarter.config.AuthProperties;
import com.example.restapistarter.exception.BaseException;
import com.example.restapistarter.web.auth.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class AuthTokenService {

    private static final int MAX_TOKEN_LENGTH = 128;
    private static final String TOKEN_CACHE_PREFIX = "rest-api-starter:auth:token:";

    private final AuthTokenDao authTokenDao;
    private final AccountDao accountDao;
    private final AuthProperties authProperties;
    private final RedisService redisService;

    public AuthTokenService(
            AuthTokenDao authTokenDao,
            AccountDao accountDao,
            AuthProperties authProperties,
            RedisService redisService) {
        this.authTokenDao = authTokenDao;
        this.accountDao = accountDao;
        this.authProperties = authProperties;
        this.redisService = redisService;
    }

    @Transactional
    public IssuedTokenDTO issueToken(long userId) {
        List<AuthTokenDO> existingTokens = authTokenDao.list(
                new LambdaQueryWrapper<AuthTokenDO>().eq(AuthTokenDO::getUserId, userId));
        for (AuthTokenDO existingToken : existingTokens) {
            redisService.delete(cacheKey(existingToken.getToken()));
            authTokenDao.removeById(existingToken.getId());
        }

        String rawToken = UUID.randomUUID().toString().replace("-", "");
        LocalDateTime now = LocalDateTime.now();
        AuthTokenDO token = new AuthTokenDO();
        token.setUserId(userId);
        token.setToken(rawToken);
        token.setGmtCreate(now);
        token.setGmtModify(now);
        token.setDeleted(0);
        authTokenDao.save(token);

        redisService.set(
                cacheKey(rawToken),
                userId,
                authProperties.getTokenTtlDays(),
                TimeUnit.DAYS);
        return new IssuedTokenDTO(rawToken, now.plusDays(authProperties.getTokenTtlDays()));
    }

    public CurrentUser authenticate(String rawToken) {
        if (StrUtil.isBlank(rawToken) || rawToken.length() > MAX_TOKEN_LENGTH) {
            throw new BaseException(BaseStatusCodeEnum.USER_NOT_LOGGED_IN);
        }

        AuthTokenDO token = authTokenDao.getOne(new LambdaQueryWrapper<AuthTokenDO>()
                .eq(AuthTokenDO::getToken, rawToken)
                .last("LIMIT 1"));
        if (token == null) {
            throw new BaseException(BaseStatusCodeEnum.USER_NOT_LOGGED_IN);
        }

        Long cachedUserId = toLong(redisService.get(cacheKey(rawToken)));
        if (cachedUserId == null || !cachedUserId.equals(token.getUserId())) {
            throw new BaseException(BaseStatusCodeEnum.LOGIN_EXPIRED);
        }

        AccountDO account = accountDao.getById(cachedUserId);
        if (account == null || !Integer.valueOf(1).equals(account.getStatus())) {
            throw new BaseException(BaseStatusCodeEnum.LOGIN_EXPIRED);
        }

        redisService.set(
                cacheKey(rawToken),
                cachedUserId,
                authProperties.getTokenTtlDays(),
                TimeUnit.DAYS);
        return new CurrentUser(
                account.getId(),
                account.getUsername(),
                account.getDisplayName(),
                rawToken);
    }

    @Transactional
    public boolean revoke(long userId, String rawToken) {
        if (StrUtil.isBlank(rawToken) || rawToken.length() > MAX_TOKEN_LENGTH) {
            return true;
        }

        AuthTokenDO token = authTokenDao.getOne(new LambdaQueryWrapper<AuthTokenDO>()
                .eq(AuthTokenDO::getUserId, userId)
                .eq(AuthTokenDO::getToken, rawToken)
                .last("LIMIT 1"));
        redisService.delete(cacheKey(rawToken));
        if (token != null) {
            authTokenDao.removeById(token.getId());
        }
        return true;
    }

    private String cacheKey(String rawToken) {
        return TOKEN_CACHE_PREFIX + rawToken;
    }

    private Long toLong(Object value) {
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        if (value instanceof String) {
            try {
                return Long.valueOf((String) value);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
