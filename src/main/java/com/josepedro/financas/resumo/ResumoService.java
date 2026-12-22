package com.josepedro.financas.resumo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.josepedro.financas.comum.Periodo;
import com.josepedro.financas.comum.TipoTransacao;
import com.josepedro.financas.transacao.TransacaoRepository;

@Service
public class ResumoService {

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    private final TransacaoRepository transacoes;

    public ResumoService(TransacaoRepository transacoes) {
        this.transacoes = transacoes;
    }

    @Transactional(readOnly = true)
    public ResumoResponse doMes(Long usuarioId, Periodo periodo) {
        BigDecimal receitas = somar(usuarioId, TipoTransacao.RECEITA, periodo);
        BigDecimal despesas = somar(usuarioId, TipoTransacao.DESPESA, periodo);
        long quantidade = transacoes.contar(usuarioId, periodo.inicio(), periodo.fim());

        List<GastoPorCategoria> porCategoria = transacoes
                .totalPorCategoria(usuarioId, TipoTransacao.DESPESA, periodo.inicio(), periodo.fim())
                .stream()
                .map(item -> new GastoPorCategoria(item.categoria(), dinheiro(item.total()), percentual(item.total(), despesas)))
                .toList();

        return new ResumoResponse(periodo.ano(), periodo.mes(), dinheiro(receitas), dinheiro(despesas),
                dinheiro(receitas.subtract(despesas)), quantidade, porCategoria);
    }

    private BigDecimal somar(Long usuarioId, TipoTransacao tipo, Periodo periodo) {
        BigDecimal total = transacoes.somar(usuarioId, tipo, periodo.inicio(), periodo.fim());
        return total != null ? total : BigDecimal.ZERO;
    }

    private BigDecimal dinheiro(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal percentual(BigDecimal parte, BigDecimal total) {
        if (total.signum() == 0) {
            return BigDecimal.ZERO.setScale(1);
        }
        return parte.multiply(CEM).divide(total, 1, RoundingMode.HALF_UP);
    }
}
