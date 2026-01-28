package com.example.labequipment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UsageRequestDTO {
    @NotNull(message = "设备ID不能为空")
    private Long deviceId;
    @NotBlank(message = "使用用途不能为空")
    private String purpose;
}