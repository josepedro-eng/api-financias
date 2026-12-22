package com.josepedro.financas.transacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.josepedro.financas.comum.TipoTransacao;
import com.josepedro.financas.resumo.TotalPorCategoria;

public interface TransacaoRepository extends JpaRepository<Transacao, Long> {

    @Query("""
            select t from Transacao t join fetch t.categoria
            where t.usuario.id = :usuarioId and t.data between :inicio and :fim
            order by t.data desc, t.id desc
            """)
    List<Transacao> buscarDoPeriodo(@Param("usuarioId") Long usuarioId,
                                    @Param("inicio") LocalDate inicio,
                                    @Param("fim") LocalDate fim);

    @Query("select t from Transacao t join fetch t.categoria where t.id = :id and t.usuario.id = :usuarioId")
    Optional<Transacao> buscarDoUsuario(@Param("id") Long id, @Param("usuarioId") Long usuarioId);

    boolean existsByCategoriaId(Long categoriaId);

    @Query("""
            select sum(t.valor) from Transacao t
            where t.usuario.id = :usuarioId and t.tipo = :tipo and t.data between :inicio and :fim
            """)
    BigDecimal somar(@Param("usuarioId") Long usuarioId,
                     @Param("tipo") TipoTransacao tipo,
                     @Param("inicio") LocalDate inicio,
                     @Param("fim") LocalDate fim);

    @Query("""
            select count(t) from Transacao t
            where t.usuario.id = :usuarioId and t.data between :inicio and :fim
            """)
    long contar(@Param("usuarioId") Long usuarioId,
                @Param("inicio") LocalDate inicio,
                @Param("fim") LocalDate fim);

    @Query("""
            select new com.josepedro.financas.resumo.TotalPorCategoria(t.categoria.nome, sum(t.valor))
            from Transacao t
            where t.usuario.id = :usuarioId and t.tipo = :tipo and t.data between :inicio and :fim
            group by t.categoria.nome
            order by sum(t.valor) desc
            """)
    List<TotalPorCategoria> totalPorCategoria(@Param("usuarioId") Long usuarioId,
                                              @Param("tipo") TipoTransacao tipo,
                                              @Param("inicio") LocalDate inicio,
                                              @Param("fim") LocalDate fim);
}
