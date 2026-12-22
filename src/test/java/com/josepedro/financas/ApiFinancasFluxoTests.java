package com.josepedro.financas;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
class ApiFinancasFluxoTests {

    @Autowired
    private WebApplicationContext contexto;

    private MockMvc mvc;

    @BeforeEach
    void configurar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void cadastroCriaCategoriasPadraoELoginDevolveToken() throws Exception {
        String token = cadastrar("Ana", "ana@teste.com", "123456");

        mvc.perform(get("/api/categorias").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(10)));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ANA@teste.com\",\"senha\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void loginComSenhaErradaDevolve401() throws Exception {
        cadastrar("Bia", "bia@teste.com", "123456");

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"bia@teste.com\",\"senha\":\"errada\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void emailRepetidoDevolve409() throws Exception {
        cadastrar("Caio", "caio@teste.com", "123456");

        mvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Outro\",\"email\":\"caio@teste.com\",\"senha\":\"123456\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void cadastroComDadosInvalidosDevolve400ComOsCampos() throws Exception {
        mvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"\",\"email\":\"nao-e-email\",\"senha\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nome").exists())
                .andExpect(jsonPath("$.campos.email").exists())
                .andExpect(jsonPath("$.campos.senha").exists());
    }

    @Test
    void semTokenNaoAcessaOsDados() throws Exception {
        mvc.perform(get("/api/transacoes")).andExpect(status().isUnauthorized());
    }

    @Test
    void lancamentosEntramNoResumoDoMes() throws Exception {
        String token = cadastrar("Duda", "duda@teste.com", "123456");
        Long salario = categoriaPorNome(token, "Salário");
        Long alimentacao = categoriaPorNome(token, "Alimentação");
        Long transporte = categoriaPorNome(token, "Transporte");

        lancar(token, "Salário de dezembro", "3000.00", "2026-12-05", salario);
        lancar(token, "Mercado", "450.50", "2026-12-10", alimentacao);
        lancar(token, "Ônibus", "149.50", "2026-12-12", transporte);
        lancar(token, "Mercado de novembro", "999.00", "2026-11-20", alimentacao);

        mvc.perform(get("/api/resumo").param("ano", "2026").param("mes", "12")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalReceitas").value(3000.00))
                .andExpect(jsonPath("$.totalDespesas").value(600.00))
                .andExpect(jsonPath("$.saldo").value(2400.00))
                .andExpect(jsonPath("$.quantidadeLancamentos").value(3))
                .andExpect(jsonPath("$.despesasPorCategoria[0].categoria").value("Alimentação"))
                .andExpect(jsonPath("$.despesasPorCategoria[0].percentual").value(75.1));

        mvc.perform(get("/api/transacoes").param("ano", "2026").param("mes", "12").param("tipo", "DESPESA")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void valorNegativoOuZeroNaoEAceito() throws Exception {
        String token = cadastrar("Edu", "edu@teste.com", "123456");
        Long lazer = categoriaPorNome(token, "Lazer");

        mvc.perform(post("/api/transacoes").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Cinema", "-10", "2026-12-01", lazer)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.valor").exists());
    }

    @Test
    void umUsuarioNaoMexeNosDadosDoOutro() throws Exception {
        String tokenFabio = cadastrar("Fábio", "fabio@teste.com", "123456");
        String tokenGabi = cadastrar("Gabi", "gabi@teste.com", "123456");
        Long categoriaDoFabio = categoriaPorNome(tokenFabio, "Lazer");
        Long lancamentoDoFabio = lancar(tokenFabio, "Show", "200.00", "2026-12-15", categoriaDoFabio);

        mvc.perform(delete("/api/transacoes/" + lancamentoDoFabio).header("Authorization", "Bearer " + tokenGabi))
                .andExpect(status().isNotFound());

        mvc.perform(post("/api/transacoes").header("Authorization", "Bearer " + tokenGabi)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Usando categoria alheia", "10.00", "2026-12-15", categoriaDoFabio)))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/transacoes").param("ano", "2026").param("mes", "12")
                        .header("Authorization", "Bearer " + tokenGabi))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void categoriaComLancamentosNaoPodeSerExcluida() throws Exception {
        String token = cadastrar("Hugo", "hugo@teste.com", "123456");
        Long saude = categoriaPorNome(token, "Saúde");
        lancar(token, "Farmácia", "35.90", "2026-12-03", saude);

        mvc.perform(delete("/api/categorias/" + saude).header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());
    }

    private String cadastrar(String nome, String email, String senha) throws Exception {
        String resposta = mvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"" + nome + "\",\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.token");
    }

    private Long categoriaPorNome(String token, String nome) throws Exception {
        String resposta = mvc.perform(get("/api/categorias").header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getContentAsString();
        List<Number> ids = JsonPath.read(resposta, "$[?(@.nome == '" + nome + "')].id");
        return ids.get(0).longValue();
    }

    private Long lancar(String token, String descricao, String valor, String data, Long categoriaId) throws Exception {
        String resposta = mvc.perform(post("/api/transacoes").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(descricao, valor, data, categoriaId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(resposta, "$.id");
        return id.longValue();
    }

    private String json(String descricao, String valor, String data, Long categoriaId) {
        return "{\"descricao\":\"" + descricao + "\",\"valor\":" + valor + ",\"data\":\"" + data
                + "\",\"categoriaId\":" + categoriaId + "}";
    }
}
