package com.suqian.hayes.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.suqian.hayes.entity.SysRole;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface SysRoleMapper extends BaseMapper<SysRole> {

    /**
     * 用户持有的角色标识。原生 SQL 不走逻辑删除插件，需手写 is_deleted。
     */
    @Select("""
            SELECT DISTINCT r.code
              FROM sys_role r
              INNER JOIN sys_user_role ur ON ur.role_id = r.id
             WHERE ur.user_id = #{userId}
               AND r.is_deleted = 0
               AND r.status = 1
            """)
    List<String> selectRoleCodesByUserId(@Param("userId") Long userId);
}
