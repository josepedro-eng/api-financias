package com.josepedro.financas.categoria;

import com.josepedro.financas.comum.TipoTransacao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CategoriaRequest(
        @NotBlank(message = "Informe o nome da categoria.")
        @Size(max = 40, message = "O nome pode ter no máximo 40 caracteres.")
        String nome,

        @NotNull(message = "Informe o tipo: RECEITA ou DESPESA.")
        TipoTransacao tipo) {
}
