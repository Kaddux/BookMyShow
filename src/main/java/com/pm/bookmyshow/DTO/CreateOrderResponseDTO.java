package com.pm.bookmyshow.DTO;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CreateOrderResponseDTO {

    @JsonProperty("order_id")
    private String orderId;

    private Long amount;

    private String currency;

    @JsonProperty("key_id")
    private String keyId;

    private String receipt;
}
