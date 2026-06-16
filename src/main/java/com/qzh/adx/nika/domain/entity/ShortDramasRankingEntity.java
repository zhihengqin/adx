package com.qzh.adx.nika.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("short_dramas_ranking")
public class ShortDramasRankingEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long playletId;

    private String playletName;

    private String playletSource;

    private Integer playletRanking;

    private String messageId;

    /** 1=时速榜，2=热力榜 */
    private Integer rankingCategory;

    /** ADX 抓取状态：PENDING/SUCCESS/NO_RESULT/FAILED */
    private String adxCrawlStatus;

    private Long createUser;

    private String createUserName;

    private Date createTime;

    private Long updateUser;

    private String updateUserName;

    private Date updateTime;
}
