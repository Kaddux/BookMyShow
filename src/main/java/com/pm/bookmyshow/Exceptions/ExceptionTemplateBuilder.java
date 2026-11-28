package com.pm.bookmyshow.Exceptions;

import lombok.Getter;
import lombok.Setter;
import org.springframework.http.HttpStatus;


@Setter
@Getter
public class ExceptionTemplateBuilder {
    private HttpStatus statusCode;
    private String errorMessage;

    public ExceptionTemplateBuilder(HttpStatus statusCode, String errorMessage) {
        this.statusCode = statusCode;
        this.errorMessage = errorMessage;
    }

}