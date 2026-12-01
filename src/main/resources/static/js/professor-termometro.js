import { api } from "/js/api.js";

function elemento(tag, classe = "", texto = "") {
  const no = document.createElement(tag);
  if (classe) no.className = classe;
  if (texto !== "") no.textContent = texto;
  return no;
}

function formatarContagem(segundos) {
  const total = Math.max(0, Math.ceil(segundos));
  const minutos = Math.floor(total / 60);
  const resto = String(total % 60).padStart(2, "0");
  return `${minutos}:${resto}`;
}

function percentual(parte, total) {
  return total > 0 ? Math.round((parte * 100) / total) : 0;
}

let iniciado = false;
let aulaId = null;
let termometro = null;
let aulaAberta = true;
let diferencaRelogio = 0;
let temporizador = null;

let tituloCartao;
let areaAbrir;
let campoDuracao;
let areaAberto;
let textoContagem;
let areaResultado;
let textoRespondidos;
let blocoBarras;
let botaoProjetar;
let mensagemErro;

// Modo projeção
let sobreposicao = null;
let projecaoContagem;
let projecaoRespondidos;
let projecaoBarras;
let botaoQuePediu = null;

const OPCOES = [
  ["Entendi", "entendi", "var(--color-success, #2e9d5b)"],
  ["Entendi em parte", "parcial", "var(--color-warning, #d99a1e)"],
  ["Não entendi", "naoEntendi", "var(--color-danger, #d64545)"]
];

function restanteSegundos() {
  const fim = Date.parse(termometro.abertoEm) + termometro.duracaoSegundos * 1000;
  return (fim - (Date.now() + diferencaRelogio)) / 1000;
}

function estaAtivo() {
  return Boolean(termometro && termometro.aberto && restanteSegundos() > 0);
}

function mostrarErro(texto) {
  mensagemErro.textContent = texto;
  mensagemErro.hidden = !texto;
}

// Desenha as barras num contêiner. "grande" é usado no modo projeção.
// Rótulo e percentual ficam sempre em texto, então a informação não depende só da cor.
function desenharBarras(destino, r, grande) {
  const altura = grande ? "28px" : "12px";
  const fonte = grande ? "28px" : "inherit";
  destino.replaceChildren(
    ...OPCOES.map(([rotulo, chave, cor]) => {
      const valor = r[chave];
      const pct = percentual(valor, r.respostas);

      const linha = elemento("div");
      linha.style.marginTop = grande ? "20px" : "10px";

      const texto = elemento("div", "", `${rotulo}: ${pct}% (${valor})`);
      texto.style.fontSize = fonte;
      texto.style.fontVariantNumeric = "tabular-nums";
      texto.style.marginBottom = "4px";

      const trilho = elemento("div");
      trilho.style.height = altura;
      trilho.style.borderRadius = "999px";
      trilho.style.background = "var(--color-border, #e3e3e3)";
      trilho.style.overflow = "hidden";
      trilho.setAttribute("role", "img");
      trilho.setAttribute("aria-label", `${rotulo}: ${pct}%`);

      const preenchimento = elemento("div");
      preenchimento.style.height = "100%";
      preenchimento.style.width = `${pct}%`;
      preenchimento.style.background = cor;
      preenchimento.style.transition = "width .4s";

      trilho.append(preenchimento);
      linha.append(texto, trilho);
      return linha;
    })
  );
}

function desenhar() {
  const ativo = estaAtivo();

  areaAbrir.hidden = ativo || !aulaAberta;
  areaAberto.hidden = !ativo;
  areaResultado.hidden = !termometro;

  if (!termometro) {
    tituloCartao.textContent = "Termômetro";
    if (sobreposicao && !sobreposicao.hidden) fecharProjecao();
    return;
  }

  tituloCartao.textContent = `Termômetro nº ${termometro.numero}`;
  if (ativo) textoContagem.textContent = `Aberto · restam ${formatarContagem(restanteSegundos())}`;

  const r = termometro.resultado;
  if (!r) return;

  const resumo =
    `${r.respostas} de ${r.matriculados} estudantes responderam${ativo ? "" : " · encerrado"}`;
  textoRespondidos.textContent = resumo;
  desenharBarras(blocoBarras, r, false);

  if (sobreposicao && !sobreposicao.hidden) {
    projecaoContagem.textContent = ativo ? formatarContagem(restanteSegundos()) : "Encerrado";
    projecaoRespondidos.textContent = resumo;
    desenharBarras(projecaoBarras, r, true);
  }
}

function abrirProjecao(botao) {
  if (!termometro || !termometro.resultado) return;
  botaoQuePediu = botao;
  sobreposicao.hidden = false;
  desenhar();
  sobreposicao.querySelector("button").focus();
}

function fecharProjecao() {
  sobreposicao.hidden = true;
  if (botaoQuePediu) botaoQuePediu.focus();
}

function montarProjecao() {
  sobreposicao = elemento("div");
  sobreposicao.hidden = true;
  sobreposicao.setAttribute("role", "dialog");
  sobreposicao.setAttribute("aria-modal", "true");
  sobreposicao.setAttribute("aria-label", "Resultado do termômetro em modo projeção");
  sobreposicao.style.position = "fixed";
  sobreposicao.style.inset = "0";
  sobreposicao.style.zIndex = "1000";
  sobreposicao.style.background = "var(--color-bg, #fff)";
  sobreposicao.style.padding = "40px";
  sobreposicao.style.overflow = "auto";

  const botaoFechar = elemento("button", "btn btn-secondary", "Fechar (Esc)");
  botaoFechar.type = "button";
  botaoFechar.addEventListener("click", fecharProjecao);

  projecaoContagem = elemento("div");
  projecaoContagem.style.fontSize = "56px";
  projecaoContagem.style.fontWeight = "600";
  projecaoContagem.style.fontVariantNumeric = "tabular-nums";
  projecaoContagem.style.margin = "24px 0 8px";

  projecaoRespondidos = elemento("p", "text-muted");
  projecaoRespondidos.style.fontSize = "24px";
  projecaoRespondidos.setAttribute("aria-live", "polite");

  projecaoBarras = elemento("div");

  sobreposicao.append(botaoFechar, projecaoContagem, projecaoRespondidos, projecaoBarras);
  document.body.append(sobreposicao);

  // Esc fecha; Tab fica preso dentro da sobreposição (só há um botão).
  document.addEventListener("keydown", (evento) => {
    if (sobreposicao.hidden) return;
    if (evento.key === "Escape") fecharProjecao();
    if (evento.key === "Tab") {
      evento.preventDefault();
      sobreposicao.querySelector("button").focus();
    }
  });
}

async function atualizar() {
  const estado = await api("GET", `/api/aulas/${encodeURIComponent(aulaId)}/estado`);
  diferencaRelogio = Date.parse(estado.servidorAgora) - Date.now();
  termometro = estado.termometro;
  aulaAberta = estado.aula.situacao === "ABERTA";
  desenhar();
}

async function abrirTermometro(botao) {
  mostrarErro("");
  const duracao = Number(campoDuracao.value);
  if (!Number.isInteger(duracao) || duracao < 15 || duracao > 600) {
    mostrarErro("A duração deve ficar entre 15 e 600 segundos.");
    return;
  }
  botao.disabled = true;
  try {
    await api("POST", `/api/professor/aulas/${encodeURIComponent(aulaId)}/termometros`, {
      duracaoSegundos: duracao
    });
    await atualizar();
  } catch (falha) {
    mostrarErro(falha.message || "Não foi possível abrir o termômetro.");
  } finally {
    botao.disabled = false;
  }
}

async function encerrarAgora(botao) {
  mostrarErro("");
  botao.disabled = true;
  try {
    await api("PATCH", `/api/professor/termometros/${encodeURIComponent(termometro.id)}/encerrar`);
    await atualizar();
  } catch (falha) {
    mostrarErro(falha.message || "Não foi possível encerrar o termômetro.");
  } finally {
    botao.disabled = false;
  }
}

function montar() {
  const cartao = elemento("section", "card elev-md");
  cartao.id = "termometro";
  cartao.setAttribute("aria-label", "Termômetro de compreensão");
  cartao.style.marginBottom = "16px";

  const cabecalho = elemento("div");
  cabecalho.style.display = "flex";
  cabecalho.style.alignItems = "center";
  cabecalho.style.gap = "12px";
  tituloCartao = elemento("h2", "card-title", "Termômetro");
  cabecalho.append(window.ParticipaIcones.criar("thermometer-simple"), tituloCartao);

  areaAbrir = elemento("div");
  areaAbrir.style.display = "flex";
  areaAbrir.style.alignItems = "flex-end";
  areaAbrir.style.gap = "12px";
  areaAbrir.style.flexWrap = "wrap";
  areaAbrir.style.marginTop = "12px";
  const campo = elemento("div", "field");
  const rotulo = elemento("label", "", "Duração (segundos)");
  rotulo.htmlFor = "termometro-duracao";
  campoDuracao = elemento("input", "input");
  campoDuracao.id = "termometro-duracao";
  campoDuracao.type = "number";
  campoDuracao.min = "15";
  campoDuracao.max = "600";
  campoDuracao.step = "15";
  campoDuracao.value = "60";
  campo.append(rotulo, campoDuracao);
  const botaoAbrir = elemento("button", "btn btn-primary", "Abrir termômetro");
  botaoAbrir.type = "button";
  botaoAbrir.addEventListener("click", () => abrirTermometro(botaoAbrir));
  areaAbrir.append(campo, botaoAbrir);

  areaAberto = elemento("div");
  areaAberto.style.display = "flex";
  areaAberto.style.alignItems = "center";
  areaAberto.style.gap = "12px";
  areaAberto.style.flexWrap = "wrap";
  areaAberto.style.marginTop = "12px";
  areaAberto.hidden = true;
  textoContagem = elemento("span", "tag tag-accent");
  textoContagem.style.fontVariantNumeric = "tabular-nums";
  const botaoEncerrar = elemento("button", "btn btn-secondary", "Encerrar agora");
  botaoEncerrar.type = "button";
  botaoEncerrar.addEventListener("click", () => encerrarAgora(botaoEncerrar));
  areaAberto.append(textoContagem, botaoEncerrar);

  // Resultado em barras + botão do modo projeção
  areaResultado = elemento("div");
  areaResultado.style.marginTop = "12px";
  areaResultado.hidden = true;
  textoRespondidos = elemento("p", "text-muted");
  textoRespondidos.setAttribute("aria-live", "polite");
  blocoBarras = elemento("div");
  botaoProjetar = elemento("button", "btn btn-secondary", "Projetar resultado");
  botaoProjetar.type = "button";
  botaoProjetar.style.marginTop = "16px";
  botaoProjetar.addEventListener("click", () => abrirProjecao(botaoProjetar));
  areaResultado.append(textoRespondidos, blocoBarras, botaoProjetar);

  mensagemErro = elemento("p", "form-error");
  mensagemErro.setAttribute("role", "alert");
  mensagemErro.hidden = true;

  cartao.append(cabecalho, areaAbrir, areaAberto, areaResultado, mensagemErro);

  const reservada = document.querySelector(".teacher-aula-placeholder");
  if (reservada) reservada.before(cartao);
  else (document.querySelector(".teacher-page") || document.querySelector(".app-content")).append(cartao);

  montarProjecao();
}

function iniciar(aula) {
  if (iniciado) return;
  iniciado = true;
  aulaId = aula.id;
  aulaAberta = aula.situacao === "ABERTA";
  montar();

  temporizador = window.setInterval(() => {
    if (termometro) desenhar();
  }, 1000);

  const polling = window.ParticipaPolling.criar(atualizar, {
    intervaloMs: 3000,
    aoFalhar: (erro) => console.error(erro)
  });
  polling.iniciar({ imediato: true });
}

document.addEventListener("participa:aula-carregada", (evento) => iniciar(evento.detail.aula));
if (window.ParticipaAulaAtual) iniciar(window.ParticipaAulaAtual);