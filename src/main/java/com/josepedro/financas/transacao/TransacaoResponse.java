package com.josepedro.financas.transacao;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.josepedro.financas.comum.TipoTransacao;

public record TransacaoResponse(
        Long id,
        String descricao,
        BigDecimal valor,
        LocalDate data,
        TipoTransacao tipo,
        Long categoriaId,
        String categoria) {

    public static TransacaoResponse de(Transacao t) {
        return new TransacaoResponse(t.getId(), t.getDescricao(), t.getValor(), t.getData(), t.getTipo(),
                t.getCategoria().getId(), t.getCategoria().getNome());
    }
}
