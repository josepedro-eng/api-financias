package com.josepedro.financas.categoria;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.josepedro.financas.comum.RecursoNaoEncontradoException;
import com.josepedro.financas.comum.RegraDeNegocioException;
import com.josepedro.financas.comum.TipoTransacao;
import com.josepedro.financas.transacao.TransacaoRepository;
import com.josepedro.financas.usuario.Usuario;
import com.josepedro.financas.usuario.UsuarioRepository;

@Service
public class CategoriaService {

    private static final List<String> RECEITAS_PADRAO = List.of("Salário", "Freelance", "Outras receitas");
    private static final List<String> DESPESAS_PADRAO =
            List.of("Alimentação", "Moradia", "Transporte", "Saúde", "Educação", "Lazer", "Outras despesas");

    private final CategoriaRepository categorias;
    private final TransacaoRepository transacoes;
    private final UsuarioRepository usuarios;

    public CategoriaService(CategoriaRepository categorias, TransacaoRepository transacoes, UsuarioRepository usuarios) {
        this.categorias = categorias;
        this.transacoes = transacoes;
        this.usuarios = usuarios;
    }

    @Transactional
    public void criarCategoriasPadrao(Usuario usuario) {
        RECEITAS_PADRAO.forEach(nome -> categorias.save(new Categoria(nome, TipoTransacao.RECEITA, usuario)));
        DESPESAS_PADRAO.forEach(nome -> categorias.save(new Categoria(nome, TipoTransacao.DESPESA, usuario)));
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar(Long usuarioId) {
        return categorias.findByUsuarioIdOrderByTipoAscNomeAsc(usuarioId).stream()
                .map(CategoriaResponse::de)
                .toList();
    }

    @Transactional
    public CategoriaResponse criar(Long usuarioId, CategoriaRequest dados) {
        String nome = dados.nome().trim();
        if (categorias.existsByUsuarioIdAndNomeIgnoreCase(usuarioId, nome)) {
            throw new RegraDeNegocioException("Você já tem uma categoria com esse nome.", HttpStatus.CONFLICT);
        }
        Usuario usuario = usuarios.getReferenceById(usuarioId);
        return CategoriaResponse.de(categorias.save(new Categoria(nome, dados.tipo(), usuario)));
    }

    @Transactional
    public CategoriaResponse atualizar(Long usuarioId, Long id, CategoriaRequest dados) {
        Categoria categoria = buscarDoUsuario(usuarioId, id);
        String nome = dados.nome().trim();

        if (categorias.existsByUsuarioIdAndNomeIgnoreCaseAndIdNot(usuarioId, nome, id)) {
            throw new RegraDeNegocioException("Você já tem uma categoria com esse nome.", HttpStatus.CONFLICT);
        }
        if (categoria.getTipo() != dados.tipo() && transacoes.existsByCategoriaId(id)) {
            throw new RegraDeNegocioException(
                    "Não dá para mudar o tipo de uma categoria que já tem lançamentos.", HttpStatus.CONFLICT);
        }

        categoria.atualizar(nome, dados.tipo());
        return CategoriaResponse.de(categoria);
    }

    @Transactional
    public void excluir(Long usuarioId, Long id) {
        Categoria categoria = buscarDoUsuario(usuarioId, id);
        if (transacoes.existsByCategoriaId(id)) {
            throw new RegraDeNegocioException(
                    "Esta categoria tem lançamentos. Mova ou exclua os lançamentos antes.", HttpStatus.CONFLICT);
        }
        categorias.delete(categoria);
    }

    public Categoria buscarDoUsuario(Long usuarioId, Long id) {
        return categorias.findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria não encontrada."));
    }
}
