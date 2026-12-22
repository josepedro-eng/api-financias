package com.josepedro.financas.transacao;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TransacaoRequest(
        @NotBlank(message = "Informe a descrição.")
        @Size(max = 100, message = "A descrição pode ter no máximo 100 caracteres.")
        String descricao,

        @NotNull(message = "Informe o valor.")
        @DecimalMin(value = "0.01", message = "O valor precisa ser maior que zero.")
        @Digits(integer = 10, fraction = 2, message = "Use no máximo 2 casas decimais.")
        BigDecimal valor,

        @NotNull(message = "Informe a data (AAAA-MM-DD).")
        LocalDate data,

        @NotNull(message = "Informe a categoria.")
        Long categoriaId) {
}
