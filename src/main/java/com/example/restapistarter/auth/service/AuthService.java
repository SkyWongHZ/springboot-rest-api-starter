package com.example.restapistarter.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.restapistarter.auth.dao.AccountDao;
import com.example.restapistarter.auth.model.domain.AccountDO;
import com.example.restapistarter.auth.model.dto.IssuedTokenDTO;
import com.example.restapistarter.auth.model.form.LoginForm;
import com.example.restapistarter.auth.model.vo.CurrentUserVO;
import com.example.restapistarter.auth.model.vo.LoginVO;
import com.example.restapistarter.common.BaseStatusCodeEnum;
import com.example.restapistarter.config.AuthProperties;
import com.example.restapistarter.exception.BaseException;
import com.example.restapistarter.web.auth.AuthContext;
import com.example.restapistarter.web.auth.CurrentUser;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

@Service
public class AuthService {

    private static final String LOGIN_FAILURE_PREFIX = "rest-api-starter:auth:login-failure:";
    private static final String LOGIN_LOCK_PREFIX = "rest-api-starter:auth:login-lock:";

    private final AccountDao accountDao;
    private final AuthTokenService authTokenService;
    private final PasswordEncoder passwordEncoder;
    private final AuthProperties authProperties;
    private final RedisService redisService;
    private final String dummyPasswordHash;

    public AuthService(
            AccountDao accountDao,
            AuthTokenService authTokenService,
            PasswordEncoder passwordEncoder,
            AuthProperties authProperties,
            RedisService redisService) {
        this.accountDao = accountDao;
        this.authTokenService = authTokenService;
        this.passwordEncoder = passwordEncoder;
        this.authProperties = authProperties;
        this.redisService = redisService;
        this.dummyPasswordHash = passwordEncoder.encode("invalid-password-placeholder");
    }

    @Transactional(noRollbackFor = BaseException.class)
    public LoginVO login(LoginForm form, String clientIp) {
        String username = form.getUsername().trim();
        String normalizedUsername = username.toLowerCase(Locale.ROOT);
        String failureKey = LOGIN_FAILURE_PREFIX + normalizedUsername;
        String lockKey = LOGIN_LOCK_PREFIX + normalizedUsername;
        if (redisService.exists(lockKey)) {
            throw new BaseException(BaseStatusCodeEnum.TOO_MANY_PASSWORD_ERRORS);
        }

        AccountDO account = accountDao.getOne(new LambdaQueryWrapper<AccountDO>()
                .eq(AccountDO::getUsername, username)
                .last("LIMIT 1 FOR UPDATE"));
        if (account == null || !Integer.valueOf(1).equals(account.getStatus())) {
            passwordEncoder.matches(form.getPassword(), dummyPasswordHash);
            recordFailedLogin(failureKey, lockKey);
            throw new BaseException(BaseStatusCodeEnum.ACCOUNT_OR_PASSWORD_ERROR);
        }

        if (!passwordEncoder.matches(form.getPassword(), account.getPasswordHash())) {
            recordFailedLogin(failureKey, lockKey);
            throw new BaseException(BaseStatusCodeEnum.ACCOUNT_OR_PASSWORD_ERROR);
        }

        redisService.clearRateLimit(failureKey);
        redisService.delete(lockKey);
        LocalDateTime now = LocalDateTime.now();
        account.setLastLoginIp(clientIp);
        account.setLastLoginTime(now);
        account.setGmtModify(now);
        accountDao.updateById(account);

        IssuedTokenDTO issuedToken = authTokenService.issueToken(account.getId());
        return new LoginVO(
                issuedToken.getToken(),
                account.getId(),
                account.getUsername(),
                account.getDisplayName(),
                issuedToken.getExpiresAt());
    }

    public CurrentUserVO currentUser() {
        return CurrentUserVO.from(AuthContext.requireCurrentUser());
    }

    public boolean logout() {
        CurrentUser currentUser = AuthContext.requireCurrentUser();
        return authTokenService.revoke(currentUser.getId(), currentUser.getToken());
    }

    private void recordFailedLogin(String failureKey, String lockKey) {
        boolean withinLimit = redisService.recordWithinLimit(
                failureKey,
                authProperties.getMaxFailedAttempts() - 1,
                authProperties.getFailureWindowMinutes(),
                TimeUnit.MINUTES);
        if (!withinLimit) {
            redisService.set(
                    lockKey,
                    Boolean.TRUE,
                    authProperties.getLockMinutes(),
                    TimeUnit.MINUTES);
        }
    }
}
