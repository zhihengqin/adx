package com.qzh.adx.nika.controller;

import com.qzh.adx.nika.domain.dto.ShortDramasRankingPageResponse;
import com.qzh.adx.nika.domain.dto.ShortDramasRankingQueryRequest;
import com.qzh.adx.nika.service.ShortDramasRankingQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/nika/ranking")
@RequiredArgsConstructor
public class ShortDramasRankingController {

    private final ShortDramasRankingQueryService shortDramasRankingQueryService;

    /**
     * 分页查询 NiKa 库 short_dramas_ranking 表。
     */
    @GetMapping("/page")
    public ShortDramasRankingPageResponse page(@ModelAttribute ShortDramasRankingQueryRequest request) {
        return shortDramasRankingQueryService.pageQuery(request);
    }
}
