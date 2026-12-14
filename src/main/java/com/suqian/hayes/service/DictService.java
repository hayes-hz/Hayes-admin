package com.suqian.hayes.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.suqian.hayes.common.BizException;
import com.suqian.hayes.common.PageUtil;
import com.suqian.hayes.entity.SysDict;
import com.suqian.hayes.mapper.SysDictMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class DictService {

    private final SysDictMapper dictMapper;

    public DictService(SysDictMapper dictMapper) {
        this.dictMapper = dictMapper;
    }

    public Page<SysDict> page(Long page, Long size, String type, String label) {
        var wrapper = Wrappers.<SysDict>lambdaQuery()
                .eq(type != null && !type.isBlank(), SysDict::getType, type)
                .like(label != null && !label.isBlank(), SysDict::getLabel, label)
                .orderByAsc(SysDict::getType).orderByAsc(SysDict::getSort);
        return dictMapper.selectPage(PageUtil.of(page, size), wrapper);
    }

    /** 前端下拉：只要启用的，按 sort 排 */
    public List<SysDict> listByType(String type) {
        return dictMapper.selectList(Wrappers.<SysDict>lambdaQuery()
                .eq(SysDict::getType, type)
                .eq(SysDict::getStatus, 1)
                .orderByAsc(SysDict::getSort).orderByAsc(SysDict::getId));
    }

    /** 已存在的字典类型列表，前端做筛选下拉 */
    public List<String> types() {
        QueryWrapper<SysDict> wrapper = new QueryWrapper<>();
        wrapper.select("DISTINCT type").eq("is_deleted", 0).orderByAsc("type");
        return dictMapper.selectObjs(wrapper).stream()
                .filter(Objects::nonNull)
                .map(String::valueOf)
                .toList();
    }

    @Transactional
    public void create(SysDict dict) {
        validate(dict);
        Long exists = dictMapper.selectCount(Wrappers.<SysDict>lambdaQuery()
                .eq(SysDict::getType, dict.getType())
                .eq(SysDict::getCode, dict.getCode()));
        if (exists != null && exists > 0) {
            throw new BizException("同一类型下 code 已存在：" + dict.getType() + "/" + dict.getCode());
        }
        dict.setId(null);
        dictMapper.insert(dict);
    }

    @Transactional
    public void update(Long id, SysDict dict) {
        requireExists(id);
        validate(dict);
        dict.setId(id);
        dictMapper.updateById(dict);
    }

    @Transactional
    public void delete(Long id) {
        requireExists(id);
        dictMapper.deleteById(id);
    }

    private void validate(SysDict dict) {
        if (dict.getType() == null || dict.getType().isBlank()) {
            throw new BizException("字典类型不能为空");
        }
        if (dict.getCode() == null || dict.getCode().isBlank()) {
            throw new BizException("字典值不能为空");
        }
        if (dict.getLabel() == null || dict.getLabel().isBlank()) {
            throw new BizException("字典显示名不能为空");
        }
        if (dict.getSort() == null) {
            dict.setSort(0);
        }
        if (dict.getStatus() == null) {
            dict.setStatus(1);
        }
    }

    private SysDict requireExists(Long id) {
        SysDict dict = dictMapper.selectById(id);
        if (dict == null) {
            throw new BizException(404, "字典不存在：" + id);
        }
        return dict;
    }
}
