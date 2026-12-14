package com.suqian.hayes.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/**
 * 用户-角色关联（无独立主键，联合主键在表上）。
 */
@Getter
@Setter
@TableName("sys_user_role")
public class SysUserRole {

    private Long userId;
    private Long roleId;
}
