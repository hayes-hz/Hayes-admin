package com.suqian.hayes.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("sys_dict")
public class SysDict extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 字典类型，如 channel / order_status */
    private String type;

    /** 存储值 */
    private String code;

    /** 显示名 */
    private String label;

    private Integer sort;
    private Integer status;
    private String remark;
}
