package com.qzh.adx.material.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("adx_capture_batch")
public class CaptureBatchEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String batchNo;
    private String batchStatus;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private Integer totalFetched;
    private Integer newFetched;
    private Integer duplicateFiltered;
    private String remark;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
