package com.suqian.hayes.config;

import com.suqian.hayes.entity.SysUser;
import com.suqian.hayes.mapper.SysUserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * 启动两件事：
 * 1）把 init.sql 里的 PLACEHOLDER 密码换成 BCrypt(admin123)；
 * 2）打印三项自检（端口 / MySQL / Redis），作为三重验证的第一层证据。
 */
@Slf4j
@Component
public class StartupRunner implements ApplicationRunner {

    private static final String DEFAULT_PASSWORD = "admin123";

    private final SysUserMapper userMapper;
    private final DataSource dataSource;
    private final Environment env;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Value("${spring.data.redis.port:6379}")
    private int redisPort;

    public StartupRunner(SysUserMapper userMapper, DataSource dataSource, Environment env) {
        this.userMapper = userMapper;
        this.dataSource = dataSource;
        this.env = env;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            SysUser admin = userMapper.selectById(1L);
            if (admin == null) {
                log.warn("未找到 id=1 的 admin 用户，请先执行 db/init.sql");
                return;
            }
            String pwd = admin.getPassword();
            if (pwd == null || !pwd.startsWith("$2")) {
                admin.setPassword(encoder.encode(DEFAULT_PASSWORD));
                userMapper.updateById(admin);
                log.warn("admin 密码为占位值，已重置为 {}，请登录后立即修改", DEFAULT_PASSWORD);
            }
        } catch (Exception e) {
            log.error("初始化 admin 密码失败：{}", e.getMessage());
        }
    }

    /**
     * 端口号要等 Web 容器起来才拿得到，所以用 ApplicationReadyEvent。
     */
    @EventListener(ApplicationReadyEvent.class)
    public void selfCheck() {
        String port = env.getProperty("local.server.port", "unknown");
        boolean mysqlUp = probeMysql();
        boolean redisUp = probeRedis();

        log.info("========== hayes-admin 自检 ==========");
        log.info("[{}] 端口     {}  (http://127.0.0.1:{}/api/_ping)", port.equals("unknown") ? "WARN" : "PASS", port, port);
        log.info("[{}] MySQL    127.0.0.1:3306/hayes_admin", mysqlUp ? "PASS" : "FAIL");
        log.info("[{}] Redis    127.0.0.1:{}  {}", redisUp ? "PASS" : "WARN", redisPort,
                redisUp ? "" : "（未运行，会话使用内存存储，重启后需重新登录）");
        log.info("===================================");
    }

    private boolean probeMysql() {
        try (var conn = dataSource.getConnection()) {
            return conn.isValid(2);
        } catch (Exception e) {
            return false;
        }
    }

    private boolean probeRedis() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", redisPort), 200);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
