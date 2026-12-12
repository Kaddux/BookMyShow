package com.pm.bookmyshow.DTO;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

public record RegistrationsPageDTO(
        List<RegistrationResponseDTO> content,
        boolean last,
        long totalElements,
        int number,
        int size) {

    public static RegistrationsPageDTO of(Page<RegistrationResponseDTO> page) {
        return new RegistrationsPageDTO(
                page.getContent(),
                page.isLast(),
                page.getTotalElements(),
                page.getNumber(),
                page.getSize());
    }

    public Page<RegistrationResponseDTO> toPage() {
        return new PageImpl<>(
                content,
                PageRequest.of(number, size),
                totalElements);
    }
}
