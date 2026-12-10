package com.pm.bookmyshow.DTO;

import com.pm.bookmyshow.Enum.PaymentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class PaymentRequestDTO {

    @NotEmpty
    private List<Long> registrationIds;

    @NotNull
    private PaymentType paymentType;

    @NotBlank
    private String idempotencyKey;
}
