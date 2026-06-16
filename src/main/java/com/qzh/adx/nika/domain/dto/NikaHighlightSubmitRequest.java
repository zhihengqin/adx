package com.qzh.adx.nika.domain.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class NikaHighlightSubmitRequest {

    @NotEmpty(message = "shortDramaList不能为空")
    private List<String> shortDramaList;

    @NotEmpty(message = "highlightCutsList不能为空")
    @Valid
    private List<NikaHighlightCutsRequest> highlightCutsList;

    private String template;

    @NotNull(message = "title不能为空")
    private String title;

    @NotNull(message = "hint不能为空")
    private String hint;

    @NotEmpty(message = "cutMode不能为空")
    private List<String> cutMode;

    private String taskName;

    private Boolean withStoryboard;

    private List<Integer> releaseMode;
}
