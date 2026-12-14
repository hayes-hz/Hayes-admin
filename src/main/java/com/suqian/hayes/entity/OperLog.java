package com.suqian.hayes.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 操作日志：不继承 BaseEntity，没有逻辑删除也没有 update_time。
 */
@Getter
@Setter
@TableName("oper_log")
public class OperLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;
    private String username;
    private String module;
    private String action;
    private String method;
    private String uri;
    private String params;
    private String ip;
    private String ua;
    private Integer costMs;
    private Integer success;
    private String errorMsg;
    private LocalDateTime createTime;
}
