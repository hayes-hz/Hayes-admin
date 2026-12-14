package com.suqian.hayes.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.suqian.hayes.common.BizException;
import com.suqian.hayes.common.PageUtil;
import com.suqian.hayes.entity.SysConfig;
import com.suqian.hayes.mapper.SysConfigMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 参数配置。读走本地缓存，写时失效单条：改参数不必重启，也不至于每次读都打库。
 */
@Slf4j
@Service
public class ConfigService {

    private final SysConfigMapper configMapper;
    private final Map<String, String> cache = new ConcurrentHashMap<>();

    public ConfigService(SysConfigMapper configMapper) {
        this.configMapper = configMapper;
    }

    public Page<SysConfig> page(Long page, Long size, String keyword) {
        var wrapper = Wrappers.<SysConfig>lambdaQuery()
                .and(keyword != null && !keyword.isBlank(),
                        w -> w.like(SysConfig::getCfgKey, keyword).or().like(SysConfig::getName, keyword))
                .orderByAsc(SysConfig::getId);
        return configMapper.selectPage(PageUtil.of(page, size), wrapper);
    }

    public String get(String key) {
        return get(key, null);
    }

    public String get(String key, String defaultValue) {
        String cached = cache.get(key);
        if (cached != null) {
            return cached;
        }
        SysConfig row = configMapper.selectOne(Wrappers.<SysConfig>lambdaQuery()
                .eq(SysConfig::getCfgKey, key));
        if (row == null || row.getCfgValue() == null) {
            return defaultValue;
        }
        cache.put(key, row.getCfgValue());
        return row.getCfgValue();
    }

    public int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(get(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    @Transactional
    public void create(SysConfig config) {
        validate(config);
        Long exists = configMapper.selectCount(Wrappers.<SysConfig>lambdaQuery()
                .eq(SysConfig::getCfgKey, config.getCfgKey()));
        if (exists != null && exists > 0) {
            throw new BizException("参数键已存在：" + config.getCfgKey());
        }
        config.setId(null);
        configMapper.insert(config);
        cache.remove(config.getCfgKey());
    }

    @Transactional
    public void update(Long id, SysConfig config) {
        SysConfig old = requireExists(id);
        config.setId(id);
        config.setCfgKey(null); // 键不允许改，避免引用方静默失效
        configMapper.updateById(config);
        cache.remove(old.getCfgKey());
    }

    @Transactional
    public void delete(Long id) {
        SysConfig old = requireExists(id);
        configMapper.deleteById(id);
        cache.remove(old.getCfgKey());
    }

    private void validate(SysConfig config) {
        if (config.getCfgKey() == null || config.getCfgKey().isBlank()) {
            throw new BizException("参数键不能为空");
        }
        if (config.getName() == null || config.getName().isBlank()) {
            throw new BizException("参数名不能为空");
        }
    }

    private SysConfig requireExists(Long id) {
        SysConfig config = configMapper.selectById(id);
        if (config == null) {
            throw new BizException(404, "参数不存在：" + id);
        }
        return config;
    }
}
