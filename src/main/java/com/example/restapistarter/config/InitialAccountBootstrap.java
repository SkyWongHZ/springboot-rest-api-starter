package com.example.restapistarter.config;

import cn.hutool.core.util.StrUtil;
import com.example.restapistarter.auth.dao.AccountDao;
import com.example.restapistarter.auth.model.domain.AccountDO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

@Component
public class InitialAccountBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(InitialAccountBootstrap.class);

    private final AccountDao accountDao;
    private final PasswordEncoder passwordEncoder;
    private final AuthProperties authProperties;

    public InitialAccountBootstrap(
            AccountDao accountDao,
            PasswordEncoder passwordEncoder,
            AuthProperties authProperties) {
        this.accountDao = accountDao;
        this.passwordEncoder = passwordEncoder;
        this.authProperties = authProperties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String username = StrUtil.trim(authProperties.getBootstrapUsername());
        String password = authProperties.getBootstrapPassword();
        boolean hasUsername = StrUtil.isNotBlank(username);
        boolean hasPassword = StrUtil.isNotBlank(password);

        if (accountDao.count() > 0) {
            log.info("Initial account bootstrap skipped because an account already exists");
            return;
        }
        if (!hasUsername && !hasPassword) {
            log.warn("No login account exists. Set AUTH_BOOTSTRAP_USERNAME and "
                    + "AUTH_BOOTSTRAP_PASSWORD on the first startup.");
            return;
        }
        if (!hasUsername || !hasPassword) {
            throw new IllegalStateException(
                    "AUTH_BOOTSTRAP_USERNAME and AUTH_BOOTSTRAP_PASSWORD must be set together");
        }
        validateCredentials(username, password);

        LocalDateTime now = LocalDateTime.now();
        AccountDO account = new AccountDO();
        account.setUsername(username);
        account.setDisplayName(defaultDisplayName(username));
        account.setPasswordHash(passwordEncoder.encode(password));
        account.setStatus(1);
        account.setGmtCreate(now);
        account.setGmtModify(now);
        account.setDeleted(0);
        accountDao.save(account);
        log.info("Bootstrapped the initial login account username={}", username);
    }

    private void validateCredentials(String username, String password) {
        if (username.length() < 2 || username.length() > 50) {
            throw new IllegalStateException("Bootstrap username must contain 2 to 50 characters");
        }
        if (password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException(
                    "Bootstrap password must contain at least 8 characters and at most 72 UTF-8 bytes");
        }
        int characterTypes = 0;
        characterTypes += password.matches(".*[a-z].*") ? 1 : 0;
        characterTypes += password.matches(".*[A-Z].*") ? 1 : 0;
        characterTypes += password.matches(".*\\d.*") ? 1 : 0;
        characterTypes += password.matches(".*[^A-Za-z0-9].*") ? 1 : 0;
        if (characterTypes < 3) {
            throw new IllegalStateException("Bootstrap password must contain at least three character types");
        }
    }

    private String defaultDisplayName(String username) {
        String displayName = StrUtil.trim(authProperties.getBootstrapDisplayName());
        displayName = StrUtil.isBlank(displayName) ? username : displayName;
        if (displayName.length() > 100) {
            throw new IllegalStateException("Bootstrap display name cannot exceed 100 characters");
        }
        return displayName;
    }
}
