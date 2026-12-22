package com.josepedro.financas.comum;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;

public record Periodo(int ano, int mes, LocalDate inicio, LocalDate fim) {

    public static Periodo doMes(Integer ano, Integer mes) {
        YearMonth atual = YearMonth.now();
        try {
            YearMonth escolhido = YearMonth.of(ano != null ? ano : atual.getYear(), mes != null ? mes : atual.getMonthValue());
            return new Periodo(escolhido.getYear(), escolhido.getMonthValue(), escolhido.atDay(1), escolhido.atEndOfMonth());
        } catch (DateTimeException e) {
            throw new RegraDeNegocioException("Mês inválido. Use mes de 1 a 12.");
        }
    }
}
