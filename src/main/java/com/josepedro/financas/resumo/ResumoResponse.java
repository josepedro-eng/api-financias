package com.josepedro.financas.resumo;

import java.math.BigDecimal;
import java.util.List;

public record ResumoResponse(
        int ano,
        int mes,
        BigDecimal totalReceitas,
        BigDecimal totalDespesas,
        BigDecimal saldo,
        long quantidadeLancamentos,
        List<GastoPorCategoria> despesasPorCategoria) {
}
