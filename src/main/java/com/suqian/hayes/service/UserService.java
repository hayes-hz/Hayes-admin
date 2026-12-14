package com.suqian.hayes.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.suqian.hayes.common.BizException;
import com.suqian.hayes.common.PageUtil;
import com.suqian.hayes.entity.SysUser;
import com.suqian.hayes.entity.SysUserRole;
import com.suqian.hayes.mapper.SysUserMapper;
import com.suqian.hayes.mapper.SysUserRoleMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public UserService(SysUserMapper userMapper, SysUserRoleMapper userRoleMapper) {
        this.userMapper = userMapper;
        this.userRoleMapper = userRoleMapper;
    }

    public Page<SysUser> page(Long page, Long size, String keyword, Integer status) {
        var wrapper = Wrappers.<SysUser>lambdaQuery()
                .and(keyword != null && !keyword.isBlank(),
                        w -> w.like(SysUser::getUsername, keyword).or().like(SysUser::getNickname, keyword))
                .eq(status != null, SysUser::getStatus, status)
                .orderByDesc(SysUser::getId);
        Page<SysUser> result = userMapper.selectPage(PageUtil.of(page, size), wrapper);
        result.getRecords().forEach(u -> u.setPassword(null));
        return result;
    }

    public SysUser detail(Long id) {
        SysUser user = requireExists(id);
        user.setPassword(null);
        return user;
    }

    /** 导出用：单次上限 5000 条，防止把整库拉进内存 */
    public List<SysUser> listForExport() {
        List<SysUser> list = userMapper.selectList(Wrappers.<SysUser>lambdaQuery()
                .orderByDesc(SysUser::getId)
                .last("LIMIT 5000"));
        list.forEach(u -> u.setPassword(null));
        return list;
    }

    @Transactional
    public void create(SysUser user, List<Long> roleIds) {
        if (user.getUsername() == null || user.getUsername().isBlank()) {
            throw new BizException("用户名不能为空");
        }
        if (user.getPassword() == null || user.getPassword().isBlank()) {
            throw new BizException("密码不能为空");
        }
        Long exists = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, user.getUsername()));
        if (exists != null && exists > 0) {
            throw new BizException("用户名已存在：" + user.getUsername());
        }
        user.setId(null);
        user.setPassword(encoder.encode(user.getPassword()));
        if (user.getStatus() == null) {
            user.setStatus(1);
        }
        userMapper.insert(user);
        replaceRoles(user.getId(), roleIds);
    }

    @Transactional
    public void update(Long id, SysUser user, List<Long> roleIds) {
        requireExists(id);
        user.setId(id);
        user.setUsername(null); // 登录名不允许改
        if (user.getPassword() != null && !user.getPassword().isBlank()) {
            user.setPassword(encoder.encode(user.getPassword()));
        } else {
            user.setPassword(null); // null 字段不参与 update
        }
        userMapper.updateById(user);
        if (roleIds != null) {
            replaceRoles(id, roleIds);
        }
    }

    @Transactional
    public void delete(Long id, Long currentUserId) {
        requireExists(id);
        if (id == 1L) {
            throw new BizException("内置 admin 不允许删除");
        }
        if (id.equals(currentUserId)) {
            throw new BizException("不能删除自己");
        }
        userMapper.deleteById(id);
        userRoleMapper.delete(Wrappers.<SysUserRole>lambdaQuery().eq(SysUserRole::getUserId, id));
    }

    @Transactional
    public void updateStatus(Long id, Integer status) {
        requireExists(id);
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException("状态只能是 0 或 1");
        }
        SysUser patch = new SysUser();
        patch.setId(id);
        patch.setStatus(status);
        userMapper.updateById(patch);
    }

    public SysUser requireExists(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException(404, "用户不存在：" + id);
        }
        return user;
    }

    private void replaceRoles(Long userId, List<Long> roleIds) {
        userRoleMapper.delete(Wrappers.<SysUserRole>lambdaQuery().eq(SysUserRole::getUserId, userId));
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        for (Long roleId : roleIds.stream().distinct().toList()) {
            SysUserRole link = new SysUserRole();
            link.setUserId(userId);
            link.setRoleId(roleId);
            userRoleMapper.insert(link);
        }
    }
}
