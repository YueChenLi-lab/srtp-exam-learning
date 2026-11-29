package com.project.platform.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class InitialAdmin implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    private final String firstPassword;

    public InitialAdmin(JdbcTemplate jdbc, @Value("${INITIAL_ADMIN_PASSWORD:}") String firstPassword) {
        this.jdbc = jdbc;
        this.firstPassword = firstPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (firstPassword.isBlank() || jdbc.queryForObject("SELECT COUNT(*) FROM admin", Integer.class) > 0) return;
        if (firstPassword.length() < 12 || firstPassword.length() > 25) {
            throw new IllegalArgumentException("INITIAL_ADMIN_PASSWORD 须为 12–25 个字符");
        }
        jdbc.update("INSERT INTO admin(username,password,nickname,status) VALUES('admin',?,'管理员','启用')", firstPassword);
    }
}
