package com.zepto.qc.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PlaceOrderRequest {

    @NotNull
    private Long userId;

    @NotNull
    private Long darkStoreId;

    /** Client-generated UUID, same value on retry of the same logical checkout attempt. */
    @NotBlank
    private String idempotencyKey;
}
