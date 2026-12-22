package com.josepedro.financas.categoria;

import com.josepedro.financas.comum.TipoTransacao;

public record CategoriaResponse(Long id, String nome, TipoTransacao tipo) {

    public static CategoriaResponse de(Categoria categoria) {
        return new CategoriaResponse(categoria.getId(), categoria.getNome(), categoria.getTipo());
    }
}
