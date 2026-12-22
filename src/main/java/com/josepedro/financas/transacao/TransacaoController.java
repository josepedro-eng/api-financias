package com.josepedro.financas.transacao;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.josepedro.financas.comum.Periodo;
import com.josepedro.financas.comum.TipoTransacao;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/transacoes")
@Tag(name = "Lançamentos")
public class TransacaoController {

    private final TransacaoService transacaoService;

    public TransacaoController(TransacaoService transacaoService) {
        this.transacaoService = transacaoService;
    }

    @GetMapping
    @Operation(summary = "Lista os lançamentos de um mês (padrão: mês atual), com filtro opcional por tipo e categoria")
    public List<TransacaoResponse> listar(@AuthenticationPrincipal Jwt jwt,
                                          @RequestParam(required = false) Integer ano,
                                          @RequestParam(required = false) Integer mes,
                                          @RequestParam(required = false) TipoTransacao tipo,
                                          @RequestParam(required = false) Long categoriaId) {
        return transacaoService.listar(usuarioId(jwt), Periodo.doMes(ano, mes), tipo, categoriaId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria um lançamento. O tipo (receita ou despesa) vem da categoria escolhida")
    public TransacaoResponse criar(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody TransacaoRequest dados) {
        return transacaoService.criar(usuarioId(jwt), dados);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Altera um lançamento")
    public TransacaoResponse atualizar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                       @Valid @RequestBody TransacaoRequest dados) {
        return transacaoService.atualizar(usuarioId(jwt), id, dados);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui um lançamento")
    public void excluir(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        transacaoService.excluir(usuarioId(jwt), id);
    }

    private Long usuarioId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
