package com.pm.bookmyshow.DTO;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateOrderRequestDTO {

    private Long amount;

    private String currency;

    private String receipt;
}
