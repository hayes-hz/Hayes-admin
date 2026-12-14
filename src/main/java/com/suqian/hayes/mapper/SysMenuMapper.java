package com.suqian.hayes.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.suqian.hayes.entity.SysMenu;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface SysMenuMapper extends BaseMapper<SysMenu> {

    /**
     * 用户通过角色拿到的权限码集合。
     */
    @Select("""
            SELECT DISTINCT m.perms
              FROM sys_menu m
              INNER JOIN sys_role_menu rm ON rm.menu_id = m.id
              INNER JOIN sys_user_role ur ON ur.role_id = rm.role_id
              INNER JOIN sys_role r ON r.id = rm.role_id
             WHERE ur.user_id = #{userId}
               AND m.is_deleted = 0
               AND r.is_deleted = 0
               AND r.status = 1
               AND m.perms IS NOT NULL
               AND m.perms <> ''
            """)
    List<String> selectPermsByUserId(@Param("userId") Long userId);
}
