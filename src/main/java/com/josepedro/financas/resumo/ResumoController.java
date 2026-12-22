package com.josepedro.financas.resumo;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.josepedro.financas.comum.Periodo;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/resumo")
@Tag(name = "Resumo")
public class ResumoController {

    private final ResumoService resumoService;

    public ResumoController(ResumoService resumoService) {
        this.resumoService = resumoService;
    }

    @GetMapping
    @Operation(summary = "Resumo do mês: receitas, despesas, saldo e gastos por categoria (padrão: mês atual)")
    public ResumoResponse doMes(@AuthenticationPrincipal Jwt jwt,
                                @RequestParam(required = false) Integer ano,
                                @RequestParam(required = false) Integer mes) {
        return resumoService.doMes(Long.valueOf(jwt.getSubject()), Periodo.doMes(ano, mes));
    }
}
