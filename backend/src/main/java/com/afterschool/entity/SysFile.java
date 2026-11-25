package com.afterschool.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 文件表：上传后的统一登记，业务表只存 URL。
 */
@Data
@TableName("sys_file")
public class SysFile {
    @TableId
    private Long id;
    private String bizType;
    private String originName;
    private String storagePath;
    private Long fileSize;
    private String mimeType;
    private Long uploaderId;
    private LocalDateTime createTime;
}
