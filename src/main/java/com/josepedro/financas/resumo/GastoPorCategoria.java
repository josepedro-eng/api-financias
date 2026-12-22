package com.josepedro.financas.resumo;

import java.math.BigDecimal;

public record GastoPorCategoria(String categoria, BigDecimal total, BigDecimal percentual) {
}
