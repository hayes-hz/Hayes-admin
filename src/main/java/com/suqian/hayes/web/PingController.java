package com.suqian.hayes.web;

import com.suqian.hayes.common.R;
import com.suqian.hayes.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 免鉴权自检接口，作为三重验证里的「接口级证据」。
 * 判据：code=0 且 mysql=true。
 */
@RestController
public class PingController {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final DataSource dataSource;
    private final Environment env;
    private final SysUserMapper userMapper;

    @Value("${spring.data.redis.port:6379}")
    private int redisPort;

    public PingController(DataSource dataSource, Environment env, SysUserMapper userMapper) {
        this.dataSource = dataSource;
        this.env = env;
        this.userMapper = userMapper;
    }

    @GetMapping("/_ping")
    public R<Map<String, Object>> ping() {
        Map<String, Object> body = new LinkedHashMap<>(8);
        body.put("app", "hayes-admin");
        body.put("version", "0.2.0");
        body.put("port", env.getProperty("local.server.port", "unknown"));
        body.put("mysql", probeMysql());
        boolean redis = probeRedis();
        body.put("redis", redis);
        if (!redis) {
            body.put("redisNote", "Redis 未运行，会话走 Sa-Token 内存存储，重启后需重新登录");
        }
        body.put("users", countUsers());
        body.put("time", LocalDateTime.now().format(FMT));
        return R.ok(body);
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

    private Object countUsers() {
        try {
            return userMapper.selectCount(null);
        } catch (Exception e) {
            return -1;
        }
    }
}
