const el = (id) => document.getElementById(id);

const MESES = ["Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
    "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"];
const CORES = ["#2563eb", "#f97316", "#a855f7", "#14b8a6", "#e11d48", "#eab308", "#64748b", "#22c55e", "#0ea5e9", "#d946ef"];

const hoje = new Date();
const estado = {
    token: lerLocal("financas-token"),
    nome: lerLocal("financas-nome"),
    ano: hoje.getFullYear(),
    mes: hoje.getMonth() + 1,
    filtro: "",
    categorias: [],
    lancamentos: [],
    editando: null,
    tipoModal: "DESPESA",
    modoEntrar: "login"
};

// ===== APOIO =====
function lerLocal(chave) {
    try {
        return localStorage.getItem(chave);
    } catch {
        return null;
    }
}

function salvarLocal(chave, valor) {
    try {
        if (valor === null) localStorage.removeItem(chave);
        else localStorage.setItem(chave, valor);
    } catch {
        // sem armazenamento: o login dura só enquanto a página estiver aberta
    }
}

function dinheiro(valor) {
    return Number(valor).toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
}

function dataCurta(iso) {
    const [ano, mes, dia] = iso.split("-");
    return `${dia}/${mes}`;
}

function hojeIso() {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
}

function escapar(texto) {
    const div = document.createElement("div");
    div.textContent = texto ?? "";
    return div.innerHTML;
}

function aviso(texto) {
    const toast = el("toast");
    toast.textContent = texto;
    toast.hidden = false;
    clearTimeout(aviso.timer);
    aviso.timer = setTimeout(() => (toast.hidden = true), 2600);
}

function mostrarErro(id, texto) {
    el(id).textContent = texto || "";
    el(id).hidden = !texto;
}

class ErroApi extends Error {
    constructor(mensagem, status, campos) {
        super(mensagem);
        this.status = status;
        this.campos = campos;
    }
}

function mensagemDoErro(erro) {
    if (erro.campos) return Object.values(erro.campos)[0];
    return erro.message || "Algo deu errado. Tente de novo.";
}

// ===== CHAMADAS À API =====
async function api(caminho, opcoes = {}) {
    const cabecalhos = { ...(opcoes.corpo ? { "Content-Type": "application/json" } : {}) };
    if (estado.token) cabecalhos.Authorization = `Bearer ${estado.token}`;

    let resposta;
    try {
        resposta = await fetch(caminho, {
            method: opcoes.metodo || "GET",
            headers: cabecalhos,
            body: opcoes.corpo ? JSON.stringify(opcoes.corpo) : undefined
        });
    } catch {
        throw new ErroApi("Sem conexão com a API. Ela está rodando?", 0);
    }

    if (resposta.status === 401 && estado.token) {
        sair("Sua sessão expirou. Entre de novo.");
        throw new ErroApi("Sessão expirada.", 401);
    }
    if (resposta.status === 204) return null;

    const dados = await resposta.json().catch(() => null);
    if (!resposta.ok) {
        throw new ErroApi(dados?.mensagem || "Algo deu errado. Tente de novo.", resposta.status, dados?.campos);
    }
    return dados;
}

// ===== ENTRAR / SAIR =====
function mostrarTela() {
    const logado = Boolean(estado.token);
    el("tela-entrar").hidden = logado;
    el("tela-app").hidden = !logado;
    if (logado) {
        el("nome-usuario").textContent = `Olá, ${(estado.nome || "").split(" ")[0]}`;
        carregarTudo();
    }
}

function trocarModoEntrar(modo) {
    estado.modoEntrar = modo;
    document.querySelectorAll(".aba-entrar").forEach((b) => b.classList.toggle("ativa", b.dataset.modo === modo));
    el("campo-nome").hidden = modo !== "cadastro";
    el("dica-senha").hidden = modo !== "cadastro";
    el("senha").autocomplete = modo === "cadastro" ? "new-password" : "current-password";
    el("botao-entrar").textContent = modo === "cadastro" ? "Criar conta" : "Entrar";
    mostrarErro("erro-entrar", "");
}

async function entrar(evento) {
    evento.preventDefault();
    mostrarErro("erro-entrar", "");
    const cadastro = estado.modoEntrar === "cadastro";
    const corpo = { email: el("email").value.trim(), senha: el("senha").value };
    if (cadastro) corpo.nome = el("nome").value.trim();

    const botao = el("botao-entrar");
    botao.disabled = true;
    try {
        const resposta = await api(cadastro ? "/api/auth/cadastro" : "/api/auth/login", { metodo: "POST", corpo });
        estado.token = resposta.token;
        estado.nome = resposta.nome;
        salvarLocal("financas-token", resposta.token);
        salvarLocal("financas-nome", resposta.nome);
        el("senha").value = "";
        mostrarTela();
        if (cadastro) aviso("Conta criada! Já deixamos algumas categorias prontas.");
    } catch (erro) {
        mostrarErro("erro-entrar", mensagemDoErro(erro));
    } finally {
        botao.disabled = false;
    }
}

function sair(mensagem) {
    estado.token = null;
    estado.nome = null;
    salvarLocal("financas-token", null);
    salvarLocal("financas-nome", null);
    fecharModal();
    mostrarTela();
    if (mensagem) mostrarErro("erro-entrar", mensagem);
}

// ===== CARREGAR DADOS =====
async function carregarTudo() {
    try {
        estado.categorias = await api("/api/categorias");
        desenharCategorias();
        await carregarMes();
    } catch (erro) {
        if (erro.status !== 401) aviso(mensagemDoErro(erro));
    }
}

async function carregarMes() {
    el("titulo-mes").textContent = `${MESES[estado.mes - 1]} de ${estado.ano}`;
    const consulta = `ano=${estado.ano}&mes=${estado.mes}`;
    try {
        const [resumo, lancamentos] = await Promise.all([
            api(`/api/resumo?${consulta}`),
            api(`/api/transacoes?${consulta}`)
        ]);
        estado.lancamentos = lancamentos;
        desenharResumo(resumo);
        desenharLancamentos();
    } catch (erro) {
        if (erro.status !== 401) aviso(mensagemDoErro(erro));
    }
}

function trocarMes(passo) {
    estado.mes += passo;
    if (estado.mes === 0) {
        estado.mes = 12;
        estado.ano--;
    } else if (estado.mes === 13) {
        estado.mes = 1;
        estado.ano++;
    }
    carregarMes();
}

// ===== RESUMO E GRÁFICO =====
function desenharResumo(resumo) {
    el("total-receitas").textContent = dinheiro(resumo.totalReceitas);
    el("total-despesas").textContent = dinheiro(resumo.totalDespesas);
    el("saldo").textContent = dinheiro(resumo.saldo);
    el("cartao-saldo").classList.toggle("negativo", Number(resumo.saldo) < 0);
    desenharGrafico(resumo.despesasPorCategoria, Number(resumo.totalDespesas));
}

function desenharGrafico(itens, total) {
    if (!itens.length) {
        el("grafico").innerHTML = `<p class="vazio">Nenhuma despesa neste mês.</p>`;
        return;
    }

    const raio = 70;
    const circunferencia = 2 * Math.PI * raio;
    let deslocamento = 0;

    const fatias = itens.map((item, i) => {
        const tamanho = (Number(item.total) / total) * circunferencia;
        const fatia = `<circle r="${raio}" cx="90" cy="90" fill="none" stroke="${CORES[i % CORES.length]}"
            stroke-width="28" stroke-dasharray="${tamanho} ${circunferencia - tamanho}"
            stroke-dashoffset="${-deslocamento}" transform="rotate(-90 90 90)"></circle>`;
        deslocamento += tamanho;
        return fatia;
    }).join("");

    const legenda = itens.map((item, i) => `
        <li>
            <span class="bolinha" style="background:${CORES[i % CORES.length]}"></span>
            <span class="legenda-nome">${escapar(item.categoria)}</span>
            <span class="legenda-valor">${dinheiro(item.total)}</span>
            <span class="legenda-pct">${Number(item.percentual).toLocaleString("pt-BR")}%</span>
        </li>`).join("");

    el("grafico").innerHTML = `
        <svg viewBox="0 0 180 180" class="rosca" role="img" aria-label="Gráfico de despesas por categoria">
            ${fatias}
            <text x="90" y="86" text-anchor="middle" class="rosca-rotulo">Total</text>
            <text x="90" y="106" text-anchor="middle" class="rosca-valor">${dinheiro(total)}</text>
        </svg>
        <ul class="legenda">${legenda}</ul>`;
}

// ===== LANÇAMENTOS =====
function desenharLancamentos() {
    const lista = estado.lancamentos.filter((l) => !estado.filtro || l.tipo === estado.filtro);
    el("qtd-lancamentos").textContent = `(${lista.length})`;

    if (!lista.length) {
        el("lista-lancamentos").innerHTML = `<li class="vazio">Nenhum lançamento ${estado.filtro ? "desse tipo " : ""}neste mês.</li>`;
        return;
    }

    el("lista-lancamentos").innerHTML = lista.map((l) => `
        <li>
            <button type="button" class="lancamento" data-id="${l.id}">
                <span class="lancamento-data">${dataCurta(l.data)}</span>
                <span class="lancamento-info">
                    <strong>${escapar(l.descricao)}</strong>
                    <small>${escapar(l.categoria)}</small>
                </span>
                <span class="lancamento-valor ${l.tipo === "RECEITA" ? "receita" : "despesa"}">
                    ${l.tipo === "RECEITA" ? "+" : "−"} ${dinheiro(l.valor)}
                </span>
            </button>
        </li>`).join("");
}

// ===== MODAL DE LANÇAMENTO =====
function abrirModal(lancamento) {
    estado.editando = lancamento || null;
    el("titulo-modal").textContent = lancamento ? "Editar lançamento" : "Novo lançamento";
    el("descricao").value = lancamento?.descricao || "";
    el("valor").value = lancamento ? Number(lancamento.valor).toFixed(2) : "";
    el("data").value = lancamento?.data || dataPadrao();
    el("excluir-lancamento").hidden = !lancamento;
    mostrarErro("erro-lancamento", "");
    escolherTipo(lancamento?.tipo || "DESPESA", lancamento?.categoriaId);
    el("fundo").hidden = false;
    el("modal").hidden = false;
    el("descricao").focus();
}

function dataPadrao() {
    const noMesAtual = estado.ano === hoje.getFullYear() && estado.mes === hoje.getMonth() + 1;
    return noMesAtual ? hojeIso() : `${estado.ano}-${String(estado.mes).padStart(2, "0")}-01`;
}

function fecharModal() {
    el("fundo").hidden = true;
    el("modal").hidden = true;
}

function escolherTipo(tipo, categoriaId) {
    estado.tipoModal = tipo;
    document.querySelectorAll(".tipo").forEach((b) => b.classList.toggle("ativo", b.dataset.tipo === tipo));
    const opcoes = estado.categorias.filter((c) => c.tipo === tipo);
    el("categoria").innerHTML = opcoes.length
        ? opcoes.map((c) => `<option value="${c.id}">${escapar(c.nome)}</option>`).join("")
        : `<option value="">Crie uma categoria de ${tipo === "RECEITA" ? "receita" : "despesa"} primeiro</option>`;
    if (categoriaId) el("categoria").value = categoriaId;
}

async function salvarLancamento(evento) {
    evento.preventDefault();
    mostrarErro("erro-lancamento", "");

    const corpo = {
        descricao: el("descricao").value.trim(),
        valor: el("valor").value,
        data: el("data").value,
        categoriaId: el("categoria").value
    };
    if (!corpo.descricao) return mostrarErro("erro-lancamento", "Informe a descrição.");
    if (!(Number(corpo.valor) > 0)) return mostrarErro("erro-lancamento", "Informe um valor maior que zero.");
    if (!corpo.data) return mostrarErro("erro-lancamento", "Informe a data.");
    if (!corpo.categoriaId) return mostrarErro("erro-lancamento", "Escolha uma categoria.");

    const botao = el("salvar-lancamento");
    botao.disabled = true;
    try {
        const editando = estado.editando;
        await api(editando ? `/api/transacoes/${editando.id}` : "/api/transacoes", {
            metodo: editando ? "PUT" : "POST",
            corpo: { ...corpo, valor: Number(corpo.valor), categoriaId: Number(corpo.categoriaId) }
        });
        fecharModal();
        aviso(editando ? "Lançamento atualizado" : "Lançamento salvo");
        irParaMesDa(corpo.data);
    } catch (erro) {
        mostrarErro("erro-lancamento", mensagemDoErro(erro));
    } finally {
        botao.disabled = false;
    }
}

function irParaMesDa(dataIso) {
    const [ano, mes] = dataIso.split("-").map(Number);
    estado.ano = ano;
    estado.mes = mes;
    carregarMes();
}

async function excluirLancamento() {
    const botao = el("excluir-lancamento");
    if (botao.dataset.confirmar !== "sim") {
        botao.dataset.confirmar = "sim";
        botao.textContent = "Confirmar exclusão";
        setTimeout(() => {
            botao.dataset.confirmar = "";
            botao.textContent = "Excluir";
        }, 3000);
        return;
    }
    try {
        await api(`/api/transacoes/${estado.editando.id}`, { metodo: "DELETE" });
        fecharModal();
        aviso("Lançamento excluído");
        carregarMes();
    } catch (erro) {
        mostrarErro("erro-lancamento", mensagemDoErro(erro));
    }
}

// ===== CATEGORIAS =====
function desenharCategorias() {
    ["RECEITA", "DESPESA"].forEach((tipo) => {
        const lista = estado.categorias.filter((c) => c.tipo === tipo);
        el(tipo === "RECEITA" ? "categorias-receita" : "categorias-despesa").innerHTML = lista.length
            ? lista.map((c) => `
                <li data-id="${c.id}">
                    <span class="categoria-nome">${escapar(c.nome)}</span>
                    <button type="button" class="botao-link" data-renomear="${c.id}">Renomear</button>
                    <button type="button" class="botao-link perigo" data-excluir="${c.id}">Excluir</button>
                </li>`).join("")
            : `<li class="vazio">Nenhuma categoria.</li>`;
    });
}

async function criarCategoria(evento) {
    evento.preventDefault();
    mostrarErro("erro-categoria", "");
    try {
        await api("/api/categorias", {
            metodo: "POST",
            corpo: { nome: el("nova-categoria").value.trim(), tipo: el("tipo-categoria").value }
        });
        el("nova-categoria").value = "";
        estado.categorias = await api("/api/categorias");
        desenharCategorias();
        aviso("Categoria criada");
    } catch (erro) {
        mostrarErro("erro-categoria", mensagemDoErro(erro));
    }
}

function iniciarRenomear(id) {
    const categoria = estado.categorias.find((c) => c.id === id);
    const item = document.querySelector(`li[data-id="${id}"]`);
    item.innerHTML = `
        <form class="renomear" data-form-renomear="${id}">
            <input type="text" value="${escapar(categoria.nome)}" maxlength="40" required aria-label="Novo nome">
            <button type="submit" class="botao-link">Salvar</button>
            <button type="button" class="botao-link" data-cancelar>Cancelar</button>
        </form>`;
    item.querySelector("input").select();
}

async function renomear(id, nome) {
    const categoria = estado.categorias.find((c) => c.id === id);
    try {
        await api(`/api/categorias/${id}`, { metodo: "PUT", corpo: { nome, tipo: categoria.tipo } });
        estado.categorias = await api("/api/categorias");
        desenharCategorias();
        carregarMes();
        aviso("Categoria renomeada");
    } catch (erro) {
        aviso(mensagemDoErro(erro));
    }
}

async function excluirCategoria(botao) {
    if (botao.dataset.confirmar !== "sim") {
        botao.dataset.confirmar = "sim";
        botao.textContent = "Confirmar?";
        setTimeout(() => {
            botao.dataset.confirmar = "";
            botao.textContent = "Excluir";
        }, 3000);
        return;
    }
    try {
        await api(`/api/categorias/${botao.dataset.excluir}`, { metodo: "DELETE" });
        estado.categorias = await api("/api/categorias");
        desenharCategorias();
        aviso("Categoria excluída");
    } catch (erro) {
        aviso(mensagemDoErro(erro));
        desenharCategorias();
    }
}

// ===== EVENTOS =====
document.querySelectorAll(".aba-entrar").forEach((b) => b.addEventListener("click", () => trocarModoEntrar(b.dataset.modo)));
el("form-entrar").addEventListener("submit", entrar);
el("sair").addEventListener("click", () => sair());

document.querySelectorAll("[data-aba]").forEach((aba) => aba.addEventListener("click", () => {
    document.querySelectorAll("[data-aba]").forEach((a) => a.classList.toggle("ativa", a === aba));
    el("aba-painel").hidden = aba.dataset.aba !== "painel";
    el("aba-categorias").hidden = aba.dataset.aba !== "categorias";
}));

el("mes-anterior").addEventListener("click", () => trocarMes(-1));
el("mes-seguinte").addEventListener("click", () => trocarMes(1));

document.querySelectorAll("[data-filtro]").forEach((chip) => chip.addEventListener("click", () => {
    estado.filtro = chip.dataset.filtro;
    document.querySelectorAll("[data-filtro]").forEach((c) => c.classList.toggle("ativo", c === chip));
    desenharLancamentos();
}));

el("novo-lancamento").addEventListener("click", () => abrirModal(null));
el("lista-lancamentos").addEventListener("click", (e) => {
    const item = e.target.closest("[data-id]");
    if (item) abrirModal(estado.lancamentos.find((l) => l.id === Number(item.dataset.id)));
});
el("fechar-modal").addEventListener("click", fecharModal);
el("fundo").addEventListener("click", fecharModal);
document.addEventListener("keydown", (e) => e.key === "Escape" && !el("modal").hidden && fecharModal());
document.querySelectorAll(".tipo").forEach((b) => b.addEventListener("click", () => escolherTipo(b.dataset.tipo)));
el("form-lancamento").addEventListener("submit", salvarLancamento);
el("excluir-lancamento").addEventListener("click", excluirLancamento);

el("form-categoria").addEventListener("submit", criarCategoria);
document.querySelector(".grade-categorias").addEventListener("click", (e) => {
    const renomearBotao = e.target.closest("[data-renomear]");
    const excluirBotao = e.target.closest("[data-excluir]");
    if (renomearBotao) iniciarRenomear(Number(renomearBotao.dataset.renomear));
    if (excluirBotao) excluirCategoria(excluirBotao);
    if (e.target.closest("[data-cancelar]")) desenharCategorias();
});
document.querySelector(".grade-categorias").addEventListener("submit", (e) => {
    const form = e.target.closest("[data-form-renomear]");
    if (!form) return;
    e.preventDefault();
    const nome = form.querySelector("input").value.trim();
    if (nome) renomear(Number(form.dataset.formRenomear), nome);
});

trocarModoEntrar("login");
mostrarTela();
