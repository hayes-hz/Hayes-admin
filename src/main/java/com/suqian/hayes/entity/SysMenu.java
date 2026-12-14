package com.suqian.hayes.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@TableName("sys_menu")
public class SysMenu extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long parentId;

    private String name;

    /** 0 目录 1 菜单 2 按钮 */
    private Integer type;

    private String path;
    private String component;

    /** 权限码 模块:资源:动作 */
    private String perms;

    private String icon;
    private Integer sort;

    /** 1 显示 0 隐藏 */
    private Integer visible;

    @TableField(exist = false)
    private List<SysMenu> children = new ArrayList<>();
}
