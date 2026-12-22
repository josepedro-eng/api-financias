package com.josepedro.financas.transacao;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.josepedro.financas.categoria.Categoria;
import com.josepedro.financas.categoria.CategoriaService;
import com.josepedro.financas.comum.Periodo;
import com.josepedro.financas.comum.RecursoNaoEncontradoException;
import com.josepedro.financas.comum.TipoTransacao;
import com.josepedro.financas.usuario.UsuarioRepository;

@Service
public class TransacaoService {

    private final TransacaoRepository transacoes;
    private final CategoriaService categoriaService;
    private final UsuarioRepository usuarios;

    public TransacaoService(TransacaoRepository transacoes, CategoriaService categoriaService, UsuarioRepository usuarios) {
        this.transacoes = transacoes;
        this.categoriaService = categoriaService;
        this.usuarios = usuarios;
    }

    @Transactional(readOnly = true)
    public List<TransacaoResponse> listar(Long usuarioId, Periodo periodo, TipoTransacao tipo, Long categoriaId) {
        return transacoes.buscarDoPeriodo(usuarioId, periodo.inicio(), periodo.fim()).stream()
                .filter(t -> tipo == null || t.getTipo() == tipo)
                .filter(t -> categoriaId == null || t.getCategoria().getId().equals(categoriaId))
                .map(TransacaoResponse::de)
                .toList();
    }

    @Transactional
    public TransacaoResponse criar(Long usuarioId, TransacaoRequest dados) {
        Categoria categoria = categoriaService.buscarDoUsuario(usuarioId, dados.categoriaId());
        Transacao transacao = new Transacao(dados.descricao().trim(), dados.valor(), dados.data(), categoria,
                usuarios.getReferenceById(usuarioId));
        return TransacaoResponse.de(transacoes.save(transacao));
    }

    @Transactional
    public TransacaoResponse atualizar(Long usuarioId, Long id, TransacaoRequest dados) {
        Transacao transacao = buscarDoUsuario(usuarioId, id);
        Categoria categoria = categoriaService.buscarDoUsuario(usuarioId, dados.categoriaId());
        transacao.atualizar(dados.descricao().trim(), dados.valor(), dados.data(), categoria);
        return TransacaoResponse.de(transacao);
    }

    @Transactional
    public void excluir(Long usuarioId, Long id) {
        transacoes.delete(buscarDoUsuario(usuarioId, id));
    }

    private Transacao buscarDoUsuario(Long usuarioId, Long id) {
        return transacoes.buscarDoUsuario(id, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Lançamento não encontrado."));
    }
}
