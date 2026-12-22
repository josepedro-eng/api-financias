package com.josepedro.financas.comum;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErroResponse(int status, String mensagem, Map<String, String> campos) {

    public ErroResponse(int status, String mensagem) {
        this(status, mensagem, null);
    }
}
