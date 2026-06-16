package com.qzh.adx.material.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("adx_drama")
public class DramaEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** NiKa playletId，无则 NAME:剧名 */
    private String dramaExternalId;
    /** NiKa playletName */
    private String dramaName;
    /** NiKa playletSource 等 */
    private String dramaType;

    /** 以下来自 ADX 最高曝光素材 */
    private LocalDateTime onlineTime;
    private String videoLink;
    private Integer videoWidth;
    private Integer videoHeight;
    private String copyrightOwner;
    private String materialExternalId;
    private Long exposure;
    private String batchNo;

    /** NiKa 排行信息 */
    private Integer rankingCategory;
    private Integer playletRanking;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
