package com.qzh.adx.nika.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class NikaSocketMessageRequest {

    @NotBlank(message = "senderId不能为空")
    private String senderId;

    private String userId;

    private String account;

    private List<String> userIds;

    private String message;

    private Object payload;
}
