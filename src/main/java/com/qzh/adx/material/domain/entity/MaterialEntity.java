package com.qzh.adx.material.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("adx_material")
public class MaterialEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String materialExternalId;
    private String adxId;
    private Long dramaId;
    private String dramaExternalId;
    private String dramaName;
    private String dramaType;
    private LocalDateTime onlineTime;
    private String videoLink;
    private Integer videoWidth;
    private Integer videoHeight;
    private String copyrightOwner;
    private String sourceType;
    private Integer rankingCategory;
    private Integer playletRanking;
    private String batchNo;
    private Long exposure;
    private String reviewAccount;
    private LocalDateTime uploadedAt;
    private String auditStatus;
    private LocalDateTime cleanedAt;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
