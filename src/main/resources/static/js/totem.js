// Totem de autoatendimento. Os códigos E01 a E17 são os de docs/catalogo-de-erros.md.

import { icone, iconeDaCategoria } from "./icones.js";
import { chacoalhar, esperarFim, pulsar, recolher, textoDe, trocarNumero } from "./movimento.js";

const MAXIMO_POR_ITEM = 10;
const SEGUNDOS_INATIVO = 30;
const SEGUNDOS_CONTAGEM = 15;
const SEGUNDOS_PROCESSANDO = 4;
const SEGUNDOS_CONFIRMADO = 10;
const SEGUNDOS_ATUALIZAR_CARDAPIO = 15;
const LIMITE_REQUISICAO_MS = 10000;
const MAXIMO_LETRAS = 20;
const MAXIMO_CARACTERES = 25;
const MS_FOLHA = 380;
const MS_AVISO_SAINDO = 200;

const FORMAS = [
    { id: "PIX", nome: "Pix", icone: "pix", texto: "Simulação de pagamento por Pix." },
    { id: "CARTAO_CREDITO", nome: "Cartão de crédito", icone: "cartao", texto: "Simulação de cartão de crédito." },
    { id: "CARTAO_DEBITO", nome: "Cartão de débito", icone: "cartao", texto: "Simulação de cartão de débito." },
];
const TIPOS = { COMER_AQUI: "Comer aqui", LEVAR: "Levar" };
const VITRINES = [
    { id: "mais-pedidos", nome: "Mais pedidos", legenda: "Os favoritos da casa" },
    { id: "novidades", nome: "Novidades", legenda: "Chegaram agora" },
];
// Ordem do fluxo, para a tela nova entrar do lado certo
const ORDEM = ["espera", "cardapio", "sacola", "nome", "tipo", "resumo", "pagamento", "processando", "confirmado"];
const TELAS_SEM_INATIVIDADE = new Set(["espera", "processando", "confirmado", "indisponivel"]);

const elementos = {
    tela: document.getElementById("tela"),
    cabecalho: document.getElementById("cabecalho"),
    tipo: document.getElementById("tipo-atual"),
    demo: document.getElementById("demo-inatividade"),
    aviso: document.getElementById("aviso"),
    dialogo: document.getElementById("dialogo"),
    semConexao: document.getElementById("sem-conexao"),
};

const moeda = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });

let cardapio = { categorias: [], produtos: [], maisPedidos: [], novidades: [] };
let estado = novoEstado();
let ultimoToque = Date.now();
let contagem = null;
let temporizador = null;
let temporizadorAviso = null;
let ultimaAtualizacao = 0;
let detalhe = null;
let telaDesenhada = null;
let folhaFechando = false;

// Um pedido novo começa sem nada do cliente anterior (RN22)
function novoEstado() {
    return {
        tela: "espera",
        sacola: new Map(),
        nome: "",
        erroNome: "",
        tipo: null,
        forma: "PIX",
        chave: crypto.randomUUID ? crypto.randomUUID() : gerarUuid(),
        pedido: null,
        simularFalha: false,
        secaoAtual: VITRINES[0].id,
        secaoTocada: false,
        rolagem: 0,
        erro: null,
    };
}

// crypto.randomUUID só existe em HTTPS ou localhost
function gerarUuid() {
    const bytes = crypto.getRandomValues(new Uint8Array(16));
    bytes[6] = (bytes[6] & 0x0f) | 0x40;
    bytes[8] = (bytes[8] & 0x3f) | 0x80;
    const hex = Array.from(bytes, (b) => b.toString(16).padStart(2, "0")).join("");
    return [hex.slice(0, 8), hex.slice(8, 12), hex.slice(12, 16), hex.slice(16, 20), hex.slice(20)].join("-");
}

function escapar(texto) {
    const mapa = { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" };
    return String(texto ?? "").replace(/[&<>"']/g, (c) => mapa[c]);
}

// ---------------------------------------------------------------- Dados

const produtoPorId = (id) => cardapio.produtos.find((p) => p.id === id);

function itensDaSacola() {
    return [...estado.sacola].map(([id, item]) => {
        const atual = produtoPorId(id);
        return { id, produto: atual ?? item.produto, quantidade: item.quantidade, maximo: atual ? atual.maximo : 0 };
    });
}

const quantidadeTotal = () => itensDaSacola().reduce((soma, i) => soma + i.quantidade, 0);
const valorTotal = () => itensDaSacola().reduce((soma, i) => soma + Math.round(i.produto.preco * 100) * i.quantidade, 0) / 100;
const sacolaValida = () => estado.sacola.size > 0 && itensDaSacola().every((i) => i.quantidade <= i.maximo);

class ErroApi extends Error {
    constructor(status, corpo) {
        super(corpo?.erro ?? "Falha na requisição");
        this.status = status;
        this.regra = corpo?.regra;
    }
}

// O servidor entrega o token CSRF num cookie e o espera de volta no cabeçalho
function cabecalhoCsrf() {
    const cookie = document.cookie.split("; ").find((c) => c.startsWith("XSRF-TOKEN="));
    return cookie ? { "X-XSRF-TOKEN": decodeURIComponent(cookie.slice("XSRF-TOKEN=".length)) } : {};
}

async function chamarApi(caminho, corpo) {
    const opcoes = { signal: AbortSignal.timeout(LIMITE_REQUISICAO_MS) };
    if (corpo !== undefined) {
        opcoes.method = "POST";
        opcoes.headers = { "Content-Type": "application/json", ...cabecalhoCsrf() };
        opcoes.body = JSON.stringify(corpo);
    }
    const resposta = await fetch(caminho, opcoes);
    const texto = await resposta.text();
    let dados = null;
    try {
        dados = texto ? JSON.parse(texto) : null;
    } catch {
        dados = null;
    }
    if (!resposta.ok) {
        throw new ErroApi(resposta.status, dados);
    }
    return dados;
}

async function atualizarCardapio() {
    ultimaAtualizacao = Date.now();
    try {
        cardapio = await chamarApi("/totem/api/cardapio");
        elementos.semConexao.hidden = true;
        return true;
    } catch {
        elementos.semConexao.hidden = false;
        return false;
    }
}

// ---------------------------------------------------------------- Telas

function imagem(produto) {
    if (produto.imagemUrl) {
        return `<img src="${escapar(produto.imagemUrl)}" alt="" loading="lazy">`;
    }
    return `<span class="sem-foto" aria-hidden="true">${escapar(produto.nome.charAt(0))}</span>`;
}

function card(produto, selo) {
    const esgotado = produto.maximo === 0;
    const etiqueta = selo && !esgotado ? `<span class="selo">${selo}</span>` : "";
    return `
        <article class="card ${esgotado ? "card-esgotado" : ""}">
            <button class="card-toque" type="button" data-acao="detalhes" data-id="${produto.id}" aria-haspopup="dialog" ${esgotado ? "disabled" : ""}>
                ${etiqueta}
                <span class="card-foto">${imagem(produto)}${esgotado ? '<span class="tarja">Esgotado</span>' : ""}</span>
                <span class="card-nome">${escapar(produto.nome)}</span>
                <span class="card-preco">${moeda.format(produto.preco)}</span>
            </button>
        </article>`;
}

function botaoCategoria(secao) {
    const atual = secao.id === estado.secaoAtual;
    return `
        <button type="button" data-acao="ir-secao" data-secao="${secao.id}" class="${atual ? "atual" : ""}" ${atual ? 'aria-current="true"' : ""}>
            ${iconeDaCategoria(secao.nome)}<span>${escapar(secao.nome)}</span>
        </button>`;
}

// Barra da sacola presa ao rodapé do cardápio; ao tocar, ela sobe e mostra os itens
function barra() {
    const quantidade = quantidadeTotal();
    const vazia = quantidade === 0;
    return `
        <footer class="barra" id="barra" ${vazia ? "" : 'data-acao="ver-sacola"'}>
            <span class="barra-icone">${icone("sacola")}</span>
            <div class="barra-resumo">
                <strong>${vazia ? "Seu pedido está vazio" : "Seu pedido"}</strong>
                <span id="barra-quantidade">${vazia ? "Toque em um produto para escolher a quantidade." : resumoQuantidade()}</span>
            </div>
            ${vazia ? "" : `<button class="link com-icone" type="button" data-acao="recomecar">${icone("recomecar")}<span>Recomeçar pedido</span></button>`}
            <button class="botao barra-ver" type="button" data-acao="ver-sacola" aria-haspopup="dialog" ${vazia ? "disabled" : ""}>
                ${vazia ? "<span>Ver pedido</span>" : `${icone("sacola")}<span id="barra-total">${moeda.format(valorTotal())}</span><span class="barra-divisa"></span><span>Ver pedido</span><span class="contador" id="barra-contador">${quantidade}</span>`}
            </button>
        </footer>`;
}

function secoes() {
    const porIds = (ids) => ids.map(produtoPorId).filter(Boolean);
    const vitrines = [
        { ...VITRINES[0], produtos: porIds(cardapio.maisPedidos), selo: (indice) => (indice === 0 ? "Favorito" : "") },
        { ...VITRINES[1], produtos: porIds(cardapio.novidades), selo: () => "Novidade" },
    ];
    const categorias = cardapio.categorias.map((c) => ({
        id: `categoria-${c.id}`,
        nome: c.nome,
        legenda: "",
        produtos: cardapio.produtos.filter((p) => p.categoriaId === c.id),
        selo: () => "",
    }));
    return [...vitrines, ...categorias].filter((s) => s.produtos.length > 0);
}

function resumoQuantidade() {
    const total = quantidadeTotal();
    const itens = total === 1 ? "1 item" : `${total} itens`;
    return estado.tipo ? `${itens} · ${TIPOS[estado.tipo]}` : itens;
}

function folha(classe) {
    return `
        <div class="folha-fundo ${classe}" id="folha-fundo" data-acao="voltar-cardapio"></div>
        <section class="folha ${classe}" id="folha" role="dialog" aria-modal="true" aria-label="Seu pedido" tabindex="-1">${conteudoDaFolha()}</section>`;
}

function conteudoDaFolha() {
    const itens = itensDaSacola();
    const sugestoes = [...cardapio.maisPedidos.map(produtoPorId).filter(Boolean), ...cardapio.produtos]
        .filter((p, i, todos) => p.maximo > 0 && !estado.sacola.has(p.id) && todos.indexOf(p) === i)
        .slice(0, 3);
    return `
        <div class="sacola-topo">
            <span class="barra-icone">${icone("sacola")}</span><h1>Seu pedido</h1><span class="suave">${resumoQuantidade()}</span>
            <button class="redondo" type="button" data-acao="voltar-cardapio" aria-label="Voltar ao cardápio">${icone("baixar")}</button>
        </div>
        <div class="sacola-corpo">
            <div class="sacola-esquerda">
                <div class="sacola-itens" id="sacola-itens">
                    ${itens.length ? itens.map(itemDaSacola).join("") : `
                        <div class="caixa-vazia">${icone("sacola")}<h2>Sua sacola está vazia</h2><p>Escolha seus produtos no cardápio para continuar.</p></div>`}
                </div>
                ${sugestoes.length ? `
                    <div class="sugestoes"><h2>Combina com seu pedido!</h2><div class="sugestoes-grade">
                        ${sugestoes.map((p) => `
                            <button class="sugestao" type="button" data-acao="adicionar" data-id="${p.id}">
                                <span class="mais">${icone("mais")}</span>${imagem(p)}<span>${escapar(p.nome)}</span><strong>${moeda.format(p.preco)}</strong>
                            </button>`).join("")}
                    </div></div>` : ""}
            </div>
            <aside class="resumo">
                <h2>Resumo</h2>
                <div class="resumo-linhas">
                    ${itens.map((i) => `<div class="par"><span>${i.quantidade} × ${escapar(i.produto.nome)}</span><strong>${moeda.format(i.produto.preco * i.quantidade)}</strong></div>`).join("")}
                </div>
                <div class="par total"><span>Total</span><strong id="sacola-total">${moeda.format(valorTotal())}</strong></div>
                <button class="botao com-icone" type="button" data-acao="pagar" ${sacolaValida() ? "" : "disabled"}><span>Pagar pedido</span><span class="virado">${icone("voltar")}</span></button>
                <button class="botao botao-claro com-icone" type="button" data-acao="voltar-cardapio">${icone("voltar")}<span>Voltar ao cardápio</span></button>
                ${itens.length ? `<button class="link com-icone" type="button" data-acao="recomecar">${icone("recomecar")}<span>Recomeçar pedido</span></button>` : ""}
            </aside>
        </div>`;
}

const telas = {
    espera: () => `
        <section class="espera">
            <span class="logo logo-grande"><span class="logo-marca">S</span>SnackSys</span>
            <div class="banner"><h1>Feito na hora, do seu jeito</h1><p>Salgados, doces, cafés e bebidas</p></div>
            <button class="botao botao-grande" type="button" data-acao="comecar">Começar pedido</button>
            <p class="suave com-icone">${icone("toque")}<span>Toque para começar</span></p>
        </section>`,

    indisponivel: () => `
        <section class="central">
            <h1>Totem indisponível no momento</h1>
            <p class="destaque">Faça seu pedido no caixa.</p>
            <button class="botao" type="button" data-acao="comecar">Tentar de novo</button>
        </section>`,

    cardapio: () => {
        const lista = secoes();
        return `
            <div class="cardapio">
                <nav class="categorias" aria-label="Categorias"><div class="categorias-painel" id="categorias">
                    <span class="categoria-marca" id="categoria-marca" aria-hidden="true"></span>${lista.map(botaoCategoria).join("")}
                </div></nav>
                <div class="secoes" id="secoes">
                    ${lista.map((s) => `
                        <section id="${s.id}">
                            <h2>${escapar(s.nome)} <small>${s.legenda}</small></h2>
                            <div class="grade">${s.produtos.map((p, i) => card(p, s.selo(i))).join("")}</div>
                        </section>`).join("")}
                </div>
            </div>
            ${barra()}`;
    },

    // O cardápio continua atrás da sacola aberta
    sacola: () => `${telas.cardapio()}${folha("aberta")}`,

    nome: () => `
        <section class="central">
            <h1>Qual é o seu nome?</h1>
            <p class="suave">Vamos chamar você assim quando o pedido estiver pronto.</p>
            <div class="campo-nome" id="campo-nome" aria-live="polite"></div>
            <p class="erro-nome" id="erro-nome" role="alert"></p>
            <div class="teclado">
                ${["QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM"].map((linha, i) => `
                    <div>${[...linha].map((l) => `<button type="button" data-acao="tecla" data-tecla="${l}">${l}</button>`).join("")}
                    ${i === 2 ? `<button type="button" class="tecla-larga com-icone" data-acao="apagar">${icone("apagar")}<span>Apagar</span></button>` : ""}</div>`).join("")}
                <div>${[..."ÁÃÂÉÊÍÓÕÔÚÇ"].map((l) => `<button type="button" class="tecla-acento" data-acao="tecla" data-tecla="${l}">${l}</button>`).join("")}</div>
                <div><button type="button" class="tecla-espaco" data-acao="tecla" data-tecla=" ">espaço</button></div>
            </div>
            <div class="navegacao">
                <button class="botao botao-claro" type="button" data-acao="ver-sacola">Voltar</button>
                <button class="botao" type="button" data-acao="confirmar-nome">Continuar</button>
            </div>
        </section>`,

    tipo: () => `
        <section class="central">
            <h1>Onde você vai aproveitar?</h1>
            <p class="suave">Olá, ${escapar(estado.nome.trim())}! Escolha como quer receber seu pedido.</p>
            <div class="tipos">
                <button type="button" data-acao="tipo" data-tipo="COMER_AQUI">${icone("talheres")}<h2>Comer aqui</h2><p>Seu pedido sai na bandeja, para consumir no local.</p></button>
                <button type="button" data-acao="tipo" data-tipo="LEVAR">${icone("sacola")}<h2>Levar</h2><p>Seu pedido sai embalado, para levar com você.</p></button>
            </div>
            <div class="navegacao"><button class="botao botao-claro" type="button" data-acao="ver-sacola">Voltar à sacola</button></div>
        </section>`,

    resumo: () => `
        <section class="duas">
            <div class="duas-titulo"><h1>Confira seu pedido</h1><p class="suave">Revise os itens antes de pagar.</p></div>
            <div class="painel">
                <h2>Seu pedido</h2>
                ${itensDaSacola().map((i) => `<div class="par"><span>${i.quantidade} × ${escapar(i.produto.nome)}</span><strong>${moeda.format(i.produto.preco * i.quantidade)}</strong></div>
                    ${i.quantidade > i.maximo ? `<p class="alerta">${avisoEstoque(i)}</p>` : ""}`).join("")}
                <hr>
                <div class="par"><span>Nome</span><strong>${escapar(estado.nome.trim())}</strong></div>
                <div class="par"><span>Tipo de pedido</span><strong>${TIPOS[estado.tipo]}</strong></div>
            </div>
            <div class="painel painel-total">
                <div class="par total"><span>Total</span><strong>${moeda.format(valorTotal())}</strong></div>
                <button class="botao" type="button" data-acao="ir-pagamento" ${sacolaValida() ? "" : "disabled"}>Ir para o pagamento</button>
                <button class="botao botao-claro" type="button" data-acao="ver-sacola">Voltar à sacola</button>
            </div>
        </section>`,

    pagamento: () => `
        <section class="duas">
            <div class="duas-titulo"><h1>Como você quer pagar?</h1><p class="suave">Modo demonstração: escolha uma forma para simular o pagamento.</p></div>
            <div class="painel formas" role="radiogroup" aria-label="Forma de pagamento">
                ${FORMAS.map((f) => `
                    <button type="button" role="radio" aria-checked="${f.id === estado.forma}" data-acao="forma" data-forma="${f.id}">
                        <span class="bolinha" aria-hidden="true"></span><span><strong>${f.nome}</strong><small>${f.texto}</small></span>${icone(f.icone)}
                    </button>`).join("")}
            </div>
            <div class="painel painel-total">
                <div class="par total"><span>Total</span><strong>${moeda.format(valorTotal())}</strong></div>
                <button class="botao" type="button" data-acao="confirmar-pagamento">Confirmar pagamento</button>
                <button class="botao botao-claro" type="button" data-acao="voltar-resumo">Voltar</button>
            </div>
        </section>`,

    processando: () => `
        <section class="central">
            <div class="girando" aria-hidden="true"></div>
            <h1>Simulando o pagamento…</h1>
            <p class="suave">Modo demonstração: nenhum valor é cobrado.</p>
            <button class="link" type="button" data-acao="cancelar-pagamento">Cancelar pagamento</button>
            <div class="demos">
                ${estado.forma === "PIX" ? '<button class="demo" type="button" data-acao="simular-pix">Simular tempo esgotado (demo)</button>' : ""}
                <button class="demo" type="button" data-acao="simular-falha">Simular falha (demo)</button>
            </div>
        </section>`,

    recusado: () => `
        <section class="central">
            <div class="simbolo simbolo-erro">${icone("fechar")}</div>
            <h1>Pagamento não aprovado</h1>
            <p class="destaque">Nenhum valor foi cobrado.</p>
            <p class="suave">Seu pedido continua salvo. Você pode tentar de novo ou escolher outra forma de pagamento.</p>
            <div class="botoes">
                <button class="botao botao-claro" type="button" data-acao="outra-forma">Escolher outra forma</button>
                <button class="botao" type="button" data-acao="confirmar-pagamento">Tentar de novo</button>
            </div>
            <p class="suave pequeno">Modo demonstração: esta falha foi simulada.</p>
        </section>`,

    pixEsgotado: () => `
        <section class="central">
            <div class="simbolo simbolo-erro">${icone("alerta")}</div>
            <h1>O tempo do Pix acabou.</h1>
            <p class="suave">Seu pedido continua salvo e nenhum valor foi cobrado.</p>
            <div class="botoes">
                <button class="botao botao-claro" type="button" data-acao="outra-forma">Escolher outra forma</button>
                <button class="botao" type="button" data-acao="confirmar-pagamento">Gerar novo código</button>
            </div>
        </section>`,

    falhaRegistro: () => `
        <section class="central">
            <div class="simbolo simbolo-erro">${icone("alerta")}</div>
            <h1>Não conseguimos registrar seu pedido</h1>
            <p class="destaque">Nenhum valor foi cobrado.</p>
            <div class="botoes">
                <button class="botao botao-claro" type="button" data-acao="ajuda">Chamar atendente</button>
                <button class="botao" type="button" data-acao="confirmar-pagamento">Tentar de novo</button>
            </div>
        </section>`,

    estoqueAcabou: () => `
        <section class="central">
            <div class="simbolo simbolo-erro">${icone("alerta")}</div>
            <h1>Um item do seu pedido acabou</h1>
            <p class="destaque">Nenhum valor foi cobrado.</p>
            <p class="suave">Volte à sacola para remover o item e continuar.</p>
            <button class="botao" type="button" data-acao="ver-sacola">Voltar à sacola</button>
        </section>`,

    erro: () => `
        <section class="central">
            <div class="simbolo simbolo-erro">${icone("alerta")}</div>
            <h1>Algo deu errado.</h1>
            <p class="suave">Código do erro: ${escapar(estado.erro)}${estado.pedido ? `. Mostre ao atendente a senha #${estado.pedido.numeroChamada}.` : ""}</p>
            <button class="botao" type="button" data-acao="inicio">Voltar ao início</button>
        </section>`,

    confirmado: () => `
        <section class="central">
            <div class="simbolo simbolo-ok"><svg class="risco" viewBox="0 0 64 64" aria-hidden="true"><path pathLength="1" d="M18 33 L28 44 L47 20"/></svg></div>
            <h1>Pedido confirmado!</h1>
            <p class="destaque">Obrigado, ${escapar(estado.pedido.nomeChamada)}. Sua senha é #${estado.pedido.numeroChamada}.</p>
            <p class="instrucao">Fique de olho no painel. Vamos chamar você pelo nome assim que o pedido estiver pronto.</p>
            <p class="suave pequeno">Esta tela volta ao início sozinha em alguns segundos.</p>
        </section>`,
};

function avisoEstoque(item) {
    return item.maximo === 0
        ? "Este item acabou. Remova para continuar."
        : `Só há ${item.maximo} em estoque. Diminua para continuar.`;
}

function itemDaSacola(item) {
    const noLimite = item.quantidade >= Math.min(MAXIMO_POR_ITEM, item.maximo);
    let aviso = "";
    if (item.quantidade > item.maximo) {
        aviso = `<p class="alerta">${avisoEstoque(item)}</p>`;
    } else if (item.quantidade >= MAXIMO_POR_ITEM) {
        aviso = `<p class="alerta">Máximo de ${MAXIMO_POR_ITEM} unidades</p>`;
    } else if (noLimite) {
        aviso = `<p class="alerta">Só há ${item.maximo} em estoque</p>`;
    }
    const nome = escapar(item.produto.nome);
    return `
        <article class="item" data-item="${item.id}">
            <span class="item-foto">${imagem(item.produto)}</span>
            <div class="item-texto"><strong>${nome}</strong><small>${escapar(item.produto.descricao)}</small><strong>${moeda.format(item.produto.preco)}</strong>${aviso}</div>
            <div class="quantidade">
                <button type="button" class="remover" data-acao="remover" data-id="${item.id}" aria-label="Remover ${nome}">${icone("lixeira")}</button>
                <button type="button" data-acao="diminuir" data-id="${item.id}" aria-label="Diminuir ${nome}" ${item.quantidade === 1 ? "disabled" : ""}>${icone("menos")}</button>
                <span class="numero" aria-live="polite">${item.quantidade}</span>
                <button type="button" data-acao="aumentar" data-id="${item.id}" aria-label="Aumentar ${nome}" ${noLimite ? "disabled" : ""}>${icone("mais")}</button>
            </div>
        </article>`;
}

function desenhar() {
    const rolagemItens = document.getElementById("sacola-itens")?.scrollTop ?? 0;
    const trocouDeTela = telaDesenhada !== estado.tela;
    elementos.tela.dataset.tela = estado.tela;
    elementos.tela.innerHTML = telas[estado.tela]();
    const secoesNovas = document.getElementById("secoes");
    if (secoesNovas) {
        secoesNovas.scrollTop = estado.rolagem;
        secoesNovas.addEventListener("scroll", marcarSecaoAtual, { passive: true });
        ["pointerdown", "wheel", "keydown"].forEach((gesto) =>
            secoesNovas.addEventListener(gesto, () => { estado.secaoTocada = false; }, { passive: true }));
        posicionarMarca(false);
        prepararFolha(rolagemItens);
    }
    if (estado.tela === "nome") {
        atualizarNome();
    }
    if (trocouDeTela && estado.tela !== "sacola") {
        const voltando = ORDEM.indexOf(estado.tela) < ORDEM.indexOf(telaDesenhada);
        elementos.tela.firstElementChild.classList.add(voltando ? "entrando-voltando" : "entrando");
    }
    telaDesenhada = estado.tela;
    elementos.cabecalho.hidden = estado.tela === "espera" || estado.tela === "indisponivel";
    elementos.demo.hidden = TELAS_SEM_INATIVIDADE.has(estado.tela);
    // A escolha só aparece depois da tela própria (D-11)
    elementos.tipo.hidden = !estado.tipo;
    elementos.tipo.innerHTML = estado.tipo ? `${icone(estado.tipo === "LEVAR" ? "sacola" : "talheres")}<span>${TIPOS[estado.tipo]}</span>` : "";
}

// Com a sacola aberta, o que está atrás não recebe toque nem foco
function prepararFolha(rolagemItens) {
    const aberta = estado.tela === "sacola";
    document.querySelector(".cardapio").inert = aberta;
    document.getElementById("barra").inert = aberta;
    if (aberta) {
        document.getElementById("sacola-itens").scrollTop = rolagemItens;
    }
}

// A barra do rodapé cresce até cobrir o cardápio, em vez de trocar de tela
function abrirFolha() {
    estado.tela = "sacola";
    elementos.aviso.hidden = true;
    if (telaDesenhada !== "cardapio" || folhaFechando) {
        desenhar();
        return;
    }
    elementos.tela.dataset.tela = "sacola";
    elementos.tela.insertAdjacentHTML("beforeend", folha(""));
    telaDesenhada = "sacola";
    prepararFolha(0);
    const novas = [document.getElementById("folha-fundo"), document.getElementById("folha")];
    novas[1].offsetHeight; // aplica a posição inicial antes da transição
    novas.forEach((e) => e.classList.add("aberta"));
    novas[1].focus({ preventScroll: true });
}

async function fecharFolha() {
    if (folhaFechando) {
        return;
    }
    const sessao = estado;
    const aberta = document.getElementById("folha");
    folhaFechando = true;
    [aberta, document.getElementById("folha-fundo")].forEach((e) => e?.classList.remove("aberta"));
    await esperarFim(aberta, MS_FOLHA);
    folhaFechando = false;
    if (sessao === estado && estado.tela === "sacola") {
        estado.tela = "cardapio";
        telaDesenhada = "cardapio";
        elementos.tela.dataset.tela = "cardapio";
        aberta.remove();
        document.getElementById("folha-fundo").remove();
        atualizarBarra(0);
        prepararFolha(0);
    }
}

// Redesenha só a sacola aberta, mantendo a rolagem e o foco
function atualizarFolha(sentido, idAlterado) {
    const aberta = document.getElementById("folha");
    if (!aberta) {
        desenhar();
        return;
    }
    const rolagem = document.getElementById("sacola-itens").scrollTop;
    const { acao, id } = document.activeElement?.dataset ?? {};
    const totalAntigo = textoDe(document.getElementById("sacola-total"));
    const quantidadeAntiga = textoDe(aberta.querySelector(`[data-item="${idAlterado}"] .numero`));
    aberta.innerHTML = conteudoDaFolha();
    document.getElementById("sacola-itens").scrollTop = rolagem;
    girar(document.getElementById("sacola-total"), totalAntigo, sentido);
    const numero = aberta.querySelector(`[data-item="${idAlterado}"] .numero`);
    if (numero && quantidadeAntiga) {
        girar(numero, quantidadeAntiga, sentido);
    } else if (numero) {
        numero.closest(".item").classList.add("item-novo");
        numero.closest(".item").scrollIntoView({ behavior: "smooth", block: "nearest" });
    }
    if (acao && id) {
        aberta.querySelector(`[data-acao="${acao}"][data-id="${id}"]:not(:disabled)`)?.focus({ preventScroll: true });
    }
}

function girar(elemento, antigo, sentido) {
    const novo = elemento.textContent;
    elemento.textContent = antigo;
    trocarNumero(elemento, novo, sentido);
}

// Redesenha só a barra do rodapé, com o total e o contador animados
function atualizarBarra(sentido = 1) {
    const totalAntigo = textoDe(document.getElementById("barra-total"));
    document.getElementById("barra").outerHTML = barra();
    const total = document.getElementById("barra-total");
    if (!total) {
        return;
    }
    if (sentido === 0) {
        return;
    }
    if (totalAntigo) {
        girar(total, totalAntigo, sentido);
    }
    pulsar(document.getElementById("barra-contador"));
}

function posicionarMarca(animada) {
    const marca = document.getElementById("categoria-marca");
    const botao = document.querySelector(".categorias button.atual");
    if (!marca || !botao) {
        return;
    }
    marca.classList.toggle("parada", !animada);
    marca.style.transform = `translate(${botao.offsetLeft}px, ${botao.offsetTop}px)`;
    marca.style.width = `${botao.offsetWidth}px`;
    marca.style.height = `${botao.offsetHeight}px`;
}

function destacarSecao(id) {
    estado.secaoAtual = id;
    document.querySelectorAll(".categorias button").forEach((b) => {
        const atual = b.dataset.secao === id;
        b.classList.toggle("atual", atual);
        b.removeAttribute("aria-current");
        if (atual) {
            b.setAttribute("aria-current", "true");
            b.scrollIntoView({ block: "nearest", inline: "nearest" });
        }
    });
    posicionarMarca(true);
}

// As últimas seções não têm altura para chegar ao topo. Por isso, no fim da
// rolagem, a linha de referência desce até a base da lista e passa por todas.
function marcarSecaoAtual() {
    const container = document.getElementById("secoes");
    estado.rolagem = container.scrollTop;
    const rolavel = container.scrollHeight - container.clientHeight;
    if (estado.secaoTocada || rolavel <= 0) {
        return;
    }
    const margem = 80;
    const trecho = Math.min(container.clientHeight, rolavel);
    const restante = Math.max(0, rolavel - container.scrollTop);
    const avanco = Math.max(0, 1 - restante / trecho);
    const limite = container.getBoundingClientRect().top + margem + avanco * (container.clientHeight - margem);
    const atual = [...container.children].filter((s) => s.getBoundingClientRect().top <= limite).pop();
    if (atual && atual.id !== estado.secaoAtual) {
        destacarSecao(atual.id);
    }
}

function irPara(tela) {
    estado.tela = tela;
    desenhar();
}

function avisar(texto, tipo = "ok") {
    const marca = tipo === "ok" ? '<svg class="risco" viewBox="0 0 64 64" aria-hidden="true"><path pathLength="1" d="M14 33 L27 46 L51 18"/></svg>' : icone("alerta");
    elementos.aviso.innerHTML = `${marca}<span>${escapar(texto)}</span>`;
    elementos.aviso.className = `aviso aviso-${tipo}`;
    elementos.aviso.hidden = false;
    clearTimeout(temporizadorAviso);
    temporizadorAviso = setTimeout(() => {
        elementos.aviso.classList.add("aviso-saindo");
        temporizadorAviso = setTimeout(() => { elementos.aviso.hidden = true; }, MS_AVISO_SAINDO);
    }, 2200);
}

function abrirDialogo(html, classe = "") {
    if (!classe) {
        detalhe = null;
    }
    elementos.dialogo.className = classe;
    elementos.dialogo.innerHTML = html;
    if (!elementos.dialogo.open) {
        elementos.dialogo.showModal();
    }
}

function fecharDialogo() {
    detalhe = null;
    clearInterval(contagem);
    contagem = null;
    if (elementos.dialogo.open) {
        elementos.dialogo.close();
    }
}

// ---------------------------------------------------------------- Pedido e pagamento

// Cancela no servidor o pedido ainda não pago (D-19) e usa uma chave nova no próximo
function abandonarPedido() {
    if (estado.pedido || estado.tentouCriar) {
        fetch(`/totem/api/pedidos/${estado.chave}/cancelar`, { method: "POST", headers: cabecalhoCsrf(), keepalive: true })
            .catch(() => {});
    }
    estado.pedido = null;
    estado.tentouCriar = false;
    estado.chave = novoEstado().chave;
}

function reiniciar() {
    clearTimeout(temporizador);
    fecharDialogo();
    if (estado.tela !== "confirmado") {
        abandonarPedido();
    }
    estado = novoEstado();
    desenhar();
}

function corpoDoPedido() {
    return {
        chaveIdempotencia: estado.chave,
        nomeChamada: estado.nome.trim(),
        tipoConsumo: estado.tipo,
        itens: itensDaSacola().map((i) => ({ produtoId: i.id, quantidade: i.quantidade })),
    };
}

// Grava o pedido ao confirmar o pagamento; a chave impede gravação repetida (RN09)
async function confirmarPagamento() {
    const sessao = estado;
    estado.simularFalha = false;
    irPara("processando");
    try {
        if (!estado.pedido) {
            estado.tentouCriar = true;
            const criado = await chamarApi("/pedidos", corpoDoPedido());
            if (sessao !== estado) {
                return;
            }
            estado.pedido = criado;
        }
    } catch (erro) {
        if (sessao === estado) {
            await tratarFalhaRegistro(erro);
        }
        return;
    }
    if (estado.tela === "processando") {
        esperarPagamento();
    }
}

async function tratarFalhaRegistro(erro) {
    if (erro.regra === "RN13" || erro.regra === "RN14") {
        await itemAcabou();
    } else {
        irPara("falhaRegistro");
    }
}

async function itemAcabou() {
    abandonarPedido();
    await atualizarCardapio();
    irPara("estoqueAcabou");
}

function esperarPagamento() {
    clearTimeout(temporizador);
    temporizador = setTimeout(concluirPagamento, SEGUNDOS_PROCESSANDO * 1000);
}

async function concluirPagamento() {
    clearTimeout(temporizador);
    // Depois daqui o pagamento não pode mais ser interrompido
    fecharDialogo();
    const sessao = estado;
    if (!estado.pedido || estado.enviando) {
        return;
    }
    estado.enviando = true;
    document.querySelectorAll("#tela button").forEach((b) => { b.disabled = true; });
    const resultado = estado.simularFalha ? "RECUSADO" : "APROVADO";
    try {
        await chamarApi(`/pedidos/${estado.pedido.id}/pagamentos`, { forma: estado.forma, resultado });
        if (sessao !== estado) {
            return;
        }
        if (resultado === "RECUSADO") {
            irPara("recusado");
        } else {
            irPara("confirmado");
            temporizador = setTimeout(reiniciar, SEGUNDOS_CONFIRMADO * 1000);
        }
    } catch (erro) {
        if (erro.regra === "RN44" || erro.regra === "RN13") {
            await itemAcabou();
        } else {
            estado.erro = erro.regra ?? (erro.status ? `HTTP ${erro.status}` : "SEM CONEXÃO");
            irPara("erro");
        }
    } finally {
        sessao.enviando = false;
    }
}

// ---------------------------------------------------------------- Ações

function letras(nome) {
    return [...nome].filter((c) => /\p{L}/u.test(c)).length;
}

function digitar(caractere) {
    if (estado.nome.length < MAXIMO_CARACTERES) {
        const inicioDePalavra = estado.nome === "" || estado.nome.endsWith(" ");
        if (caractere === " " && inicioDePalavra) {
            return;
        }
        estado.nome += inicioDePalavra ? caractere.toLocaleUpperCase("pt-BR") : caractere.toLocaleLowerCase("pt-BR");
    }
    estado.erroNome = "";
    atualizarNome();
}

function apagar() {
    estado.nome = estado.nome.slice(0, -1);
    estado.erroNome = "";
    atualizarNome();
}

function atualizarNome() {
    const campo = document.getElementById("campo-nome");
    campo.classList.toggle("com-erro", estado.erroNome !== "");
    campo.innerHTML = `${estado.nome ? escapar(estado.nome) : '<span class="suave">Digite seu nome</span>'}<span class="cursor" aria-hidden="true"></span>`;
    document.getElementById("erro-nome").textContent = estado.erroNome;
    if (estado.erroNome) {
        chacoalhar(campo);
    }
}

function mudarQuantidade(id, diferenca) {
    const item = estado.sacola.get(id);
    item.quantidade += diferenca;
    atualizarFolha(diferenca, id);
}

const limiteDoProduto = (produto) => Math.min(MAXIMO_POR_ITEM, produto.maximo);

function avisoLimite(produto) {
    return produto.maximo < MAXIMO_POR_ITEM ? `Só há ${produto.maximo} em estoque` : `Máximo de ${MAXIMO_POR_ITEM} unidades`;
}

function abrirDetalhe(id) {
    const naSacola = estado.sacola.get(id);
    const produto = produtoPorId(id) ?? (naSacola && { ...naSacola.produto, maximo: 0 });
    if (!produto) {
        return;
    }
    const jaTem = naSacola?.quantidade ?? 0;
    const limite = Math.max(0, limiteDoProduto(produto) - jaTem);
    detalhe = { produto, jaTem, limite, quantidade: 1 };
    abrirDialogo(`
        <button class="produto-fechar" type="button" data-acao="fechar" aria-label="Fechar">${icone("fechar")}</button>
        <div class="produto-foto">${imagem(produto)}</div>
        <div class="produto-dados">
            <h2 id="produto-nome">${escapar(produto.nome)}</h2>
            <p class="produto-descricao">${escapar(produto.descricao ?? "")}</p>
            <p class="produto-preco">${moeda.format(produto.preco)}</p>
            <div id="produto-acoes"></div>
        </div>`, "produto");
    desenharAcoesDetalhe();
}

function desenharAcoesDetalhe() {
    const { produto, jaTem, limite, quantidade } = detalhe;
    const esgotado = produto.maximo === 0;
    let aviso = "";
    if (esgotado) {
        aviso = "Este item está esgotado no momento.";
    } else if (limite === 0) {
        aviso = `${avisoLimite(produto)}. Você já tem ${jaTem} na sacola.`;
    } else if (quantidade >= limite) {
        aviso = avisoLimite(produto);
    } else if (jaTem > 0) {
        aviso = `Você já tem ${jaTem} na sacola.`;
    }
    const total = moeda.format(Math.round(produto.preco * 100) * quantidade / 100);
    const seletor = limite === 0 ? "" : `
        <div class="quantidade produto-quantidade">
            <button type="button" data-acao="detalhe-menos" aria-label="Diminuir quantidade" ${quantidade <= 1 ? "disabled" : ""}>${icone("menos")}</button>
            <span class="numero" id="detalhe-quantidade" aria-live="polite">${quantidade}</span>
            <button type="button" data-acao="detalhe-mais" aria-label="Aumentar quantidade" ${quantidade >= limite ? "disabled" : ""}>${icone("mais")}</button>
        </div>`;
    const confirmar = esgotado ? "Esgotado" : `<span>Adicionar</span><span class="numero" id="detalhe-total">${total}</span>`;
    document.getElementById("produto-acoes").innerHTML = `
        ${seletor}
        <p class="produto-aviso" role="status">${aviso}</p>
        <button class="botao produto-confirmar" type="button" data-acao="detalhe-confirmar" ${limite === 0 ? "disabled" : ""}>${confirmar}</button>`;
}

function mudarDetalhe(diferenca) {
    detalhe.quantidade = Math.min(detalhe.limite, Math.max(1, detalhe.quantidade + diferenca));
    const acao = diferenca > 0 ? "detalhe-mais" : "detalhe-menos";
    const antes = ["detalhe-quantidade", "detalhe-total"].map((id) => [id, textoDe(document.getElementById(id))]);
    desenharAcoesDetalhe();
    antes.forEach(([id, texto]) => girar(document.getElementById(id), texto, diferenca));
    document.querySelector(`[data-acao="${acao}"]:not(:disabled)`)?.focus();
}

// O cardápio pode ter sido atualizado com o pop-up aberto, então o limite é conferido de novo
function confirmarDetalhe() {
    const { produto, quantidade } = detalhe;
    const atual = produtoPorId(produto.id);
    const jaTem = estado.sacola.get(produto.id)?.quantidade ?? 0;
    if (!atual || jaTem + quantidade > limiteDoProduto(atual)) {
        abrirDetalhe(produto.id);
        avisar(atual ? avisoLimite(atual) : "Este item acabou", "alerta");
        return;
    }
    estado.sacola.set(produto.id, { produto: atual, quantidade: jaTem + quantidade });
    fecharDialogo();
    atualizarBarra();
    avisar(quantidade === 1 ? "Item adicionado à sacola" : `${quantidade} itens adicionados à sacola`);
}

function confirmarRecomeco() {
    abrirDialogo(`
        <h2>Recomeçar o pedido?</h2>
        <p>Os itens da sacola serão apagados e você voltará ao início.</p>
        <div class="botoes"><button class="botao botao-claro" type="button" data-acao="fechar">Cancelar</button><button class="botao" type="button" data-acao="inicio">Recomeçar</button></div>`);
}

function abrirInatividade() {
    let restante = SEGUNDOS_CONTAGEM;
    abrirDialogo(`
        <div class="contagem" id="contagem">${restante}</div>
        <h2>Você ainda está aí?</h2>
        <p>Seu pedido será cancelado ao final da contagem. Toque em "Continuar pedido" para mantê-lo.</p>
        <div class="botoes"><button class="botao botao-claro" type="button" data-acao="inicio">Recomeçar</button><button class="botao" type="button" data-acao="fechar">Continuar pedido</button></div>`);
    clearInterval(contagem);
    contagem = setInterval(() => {
        restante -= 1;
        document.getElementById("contagem").textContent = restante;
        if (restante <= 0) {
            reiniciar();
        }
    }, 1000);
}

const acoes = {
    comecar: async () => {
        const carregou = await atualizarCardapio();
        irPara(carregou ? "cardapio" : "indisponivel");
    },
    "ir-secao": ({ secao }) => {
        estado.secaoTocada = true;
        destacarSecao(secao);
        document.getElementById(secao).scrollIntoView({ behavior: "smooth" });
    },
    adicionar: ({ id }) => {
        const produto = produtoPorId(Number(id));
        const atual = estado.sacola.get(produto.id)?.quantidade ?? 0;
        if (atual >= limiteDoProduto(produto)) {
            avisar(avisoLimite(produto), "alerta");
            return;
        }
        estado.sacola.set(produto.id, { produto, quantidade: atual + 1 });
        atualizarFolha(1, produto.id);
        avisar("Item adicionado à sacola");
    },
    detalhes: ({ id }) => abrirDetalhe(Number(id)),
    "detalhe-mais": () => mudarDetalhe(1),
    "detalhe-menos": () => mudarDetalhe(-1),
    "detalhe-confirmar": confirmarDetalhe,
    "ver-sacola": async () => {
        if (estado.pedido || estado.tentouCriar) {
            abandonarPedido();
        }
        abrirFolha();
        const antes = JSON.stringify(cardapio);
        await Promise.all([atualizarCardapio(), esperarFim(elementos.tela, MS_FOLHA)]);
        if (estado.tela === "sacola" && !folhaFechando && antes !== JSON.stringify(cardapio)) {
            desenhar();
        }
    },
    "voltar-cardapio": fecharFolha,
    aumentar: ({ id }) => mudarQuantidade(Number(id), 1),
    diminuir: ({ id }) => mudarQuantidade(Number(id), -1),
    remover: async ({ id }) => {
        const sessao = estado;
        await recolher(document.querySelector(`[data-item="${id}"]`));
        if (sessao === estado && estado.tela === "sacola") {
            estado.sacola.delete(Number(id));
            atualizarFolha(-1);
        }
    },
    recomecar: confirmarRecomeco,
    pagar: () => irPara("nome"),
    tecla: ({ tecla }) => digitar(tecla),
    apagar,
    "confirmar-nome": () => {
        const total = letras(estado.nome);
        if (total === 0) {
            estado.erroNome = "Digite seu nome para continuar";
        } else if (total < 2 || total > MAXIMO_LETRAS) {
            estado.erroNome = "Use de 2 a 20 letras.";
        }
        if (estado.erroNome) {
            atualizarNome();
        } else {
            irPara("tipo");
        }
    },
    tipo: ({ tipo }) => {
        estado.tipo = tipo;
        irPara("resumo");
    },
    "ir-pagamento": () => irPara("pagamento"),
    "voltar-resumo": () => {
        abandonarPedido();
        irPara("resumo");
    },
    forma: ({ forma }) => {
        estado.forma = forma;
        document.querySelectorAll("[data-forma]").forEach((b) => b.setAttribute("aria-checked", String(b.dataset.forma === forma)));
    },
    "confirmar-pagamento": confirmarPagamento,
    "outra-forma": () => irPara("pagamento"),
    "simular-falha": () => {
        estado.simularFalha = true;
        concluirPagamento();
    },
    "simular-pix": () => {
        if (estado.pedido && !estado.enviando) {
            clearTimeout(temporizador);
            irPara("pixEsgotado");
        }
    },
    "cancelar-pagamento": () => {
        if (!estado.pedido || estado.enviando) {
            return;
        }
        clearTimeout(temporizador);
        abrirDialogo(`
            <h2>Cancelar o pagamento?</h2>
            <p>Seu pedido continua salvo.</p>
            <div class="botoes"><button class="botao botao-claro" type="button" data-acao="confirmar-cancelamento">Cancelar</button><button class="botao" type="button" data-acao="continuar-pagando">Continuar pagando</button></div>`);
    },
    "continuar-pagando": () => {
        fecharDialogo();
        esperarPagamento();
    },
    "confirmar-cancelamento": () => {
        fecharDialogo();
        irPara("pagamento");
    },
    ajuda: () => {
        abrirDialogo(`
            <h2>Precisa de ajuda?</h2>
            <p>Um atendente virá até você.</p>
            <div class="botoes"><button class="botao botao-claro" type="button" data-acao="fechar">Fechar</button><button class="botao" type="button" data-acao="chamar">Chamar atendente</button></div>`);
    },
    chamar: () => {
        fecharDialogo();
        avisar("Atendente chamado. Aguarde um momento.");
    },
    "simular-inatividade": abrirInatividade,
    fechar: fecharDialogo,
    inicio: reiniciar,
};

// ---------------------------------------------------------------- Eventos

document.addEventListener("click", (evento) => {
    const botao = evento.target.closest("[data-acao]");
    if (botao && !botao.disabled) {
        acoes[botao.dataset.acao](botao.dataset);
    }
});

document.addEventListener("pointerdown", () => { ultimoToque = Date.now(); });

document.addEventListener("keydown", (evento) => {
    ultimoToque = Date.now();
    if (estado.tela !== "nome" || elementos.dialogo.open || evento.ctrlKey || evento.metaKey || evento.altKey) {
        return;
    }
    if (evento.key === "Backspace") {
        apagar();
    } else if (/^[\p{L} ]$/u.test(evento.key)) {
        evento.preventDefault();
        digitar(evento.key);
    }
});

// Tocar fora do pop-up do produto fecha sem adicionar
elementos.dialogo.addEventListener("click", (evento) => {
    if (evento.target === elementos.dialogo && elementos.dialogo.className === "produto") {
        fecharDialogo();
    }
});

// Fechar com Esc não pode deixar o pagamento parado nem a contagem correndo
elementos.dialogo.addEventListener("cancel", () => {
    fecharDialogo();
    if (estado.tela === "processando" && estado.pedido) {
        esperarPagamento();
    }
});

globalThis.addEventListener("resize", () => posicionarMarca(false));
document.fonts.ready.then(() => posicionarMarca(false));

document.addEventListener("keydown", (evento) => {
    if (evento.key === "Escape" && estado.tela === "sacola" && !elementos.dialogo.open) {
        fecharFolha();
    }
});

globalThis.addEventListener("offline", () => { elementos.semConexao.hidden = false; });
globalThis.addEventListener("online", atualizarCardapio);

// Fora do escopo do clique: erros inesperados (E16)
globalThis.addEventListener("unhandledrejection", () => {
    if (estado.tela !== "espera") {
        estado.erro = "TOTEM";
        irPara("erro");
    }
});

elementos.cabecalho.querySelector(".ajuda").insertAdjacentHTML("afterbegin", icone("ajuda"));

setInterval(async () => {
    const agora = Date.now();
    if (contagem || TELAS_SEM_INATIVIDADE.has(estado.tela)) {
        ultimoToque = agora;
    } else if (agora - ultimoToque > SEGUNDOS_INATIVO * 1000) {
        abrirInatividade();
    }
    const emCompra = ["cardapio", "sacola", "resumo"].includes(estado.tela);
    if (emCompra && agora - ultimaAtualizacao > SEGUNDOS_ATUALIZAR_CARDAPIO * 1000) {
        const antes = JSON.stringify(cardapio);
        await atualizarCardapio();
        if (antes !== JSON.stringify(cardapio) && !folhaFechando && ["cardapio", "sacola", "resumo"].includes(estado.tela)) {
            desenhar();
        }
    }
}, 1000);

desenhar();
