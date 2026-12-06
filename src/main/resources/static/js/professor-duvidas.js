import { api } from "/js/api.js";

function elemento(tag, classe = "", texto = "") {
  const no = document.createElement(tag);
  if (classe) no.className = classe;
  if (texto !== "") no.textContent = texto;
  return no;
}

function formatoHora(valor) {
  return new Intl.DateTimeFormat("pt-BR", { hour: "2-digit", minute: "2-digit" }).format(new Date(valor));
}

let iniciado = false;
let aulaId = null;
let duvidasAtuais = [];
let chaveRenderizada = null;
let nomesTemas = new Map();

let listaEl;

async function alternarRespondida(duvida, botao) {
  botao.disabled = true;
  try {
    const resultado = await api("PATCH", `/api/professor/duvidas/${encodeURIComponent(duvida.id)}/respondida`, {
      respondida: !duvida.respondida
    });
    chaveRenderizada = null;
    await atualizar();
    void resultado;
  } catch (falha) {
    window.ParticipaUI.mostrarToast(falha.message || "Não foi possível atualizar a dúvida.");
    botao.disabled = false;
  }
}

function montarItem(duvida) {
  const item = elemento("li", "duvidas-item");

  const colApoios = elemento("div", "prof-duvidas-apoios");
  colApoios.append(window.ParticipaIcones.criar("hand-heart"), elemento("span", "", String(duvida.apoios)));
  colApoios.setAttribute("aria-label", `${duvida.apoios} apoios`);

  const corpo = elemento("div", "duvidas-item-corpo");
  corpo.append(elemento("p", "duvidas-item-texto", duvida.texto));

  const meta = elemento("div", "duvidas-item-meta");
  meta.append(elemento("span", "", duvida.anonima ? "Anônima" : duvida.autorNome || "Identificada"));
  meta.append(elemento("span", "", `· ${formatoHora(duvida.criadaEm)}`));
  if (duvida.posAula) meta.append(elemento("span", "tag tag-neutral", "Pós-aula"));
  const nomeTema = duvida.temaId != null ? nomesTemas.get(duvida.temaId) : null;
  if (nomeTema) meta.append(elemento("span", "tag tag-accent", `Tema: ${nomeTema}`));
  corpo.append(meta);

  const botaoRespondida = elemento("button", `btn ${duvida.respondida ? "btn-secondary" : "btn-primary"}`);
  botaoRespondida.type = "button";
  botaoRespondida.append(
    window.ParticipaIcones.criar(duvida.respondida ? "check" : "check-circle"),
    elemento("span", "", duvida.respondida ? "✓ Respondida" : "Marcar respondida")
  );
  botaoRespondida.addEventListener("click", () => alternarRespondida(duvida, botaoRespondida));

  item.append(colApoios, corpo, botaoRespondida);
  return item;
}

function desenharLista() {
  listaEl.replaceChildren();
  if (duvidasAtuais.length === 0) {
    listaEl.append(elemento("li", "duvidas-vazia", "Nenhuma dúvida ainda."));
    return;
  }
  for (const duvida of duvidasAtuais) {
    listaEl.append(montarItem(duvida));
  }
}

async function atualizar() {
  const [estado, temas] = await Promise.all([
    api("GET", `/api/aulas/${encodeURIComponent(aulaId)}/estado`),
    api("GET", `/api/professor/aulas/${encodeURIComponent(aulaId)}/temas`)
  ]);
  nomesTemas = new Map(temas.map((t) => [t.id, t.nome]));
  duvidasAtuais = estado.duvidas;
  const chave = JSON.stringify([estado.duvidas, temas]);
  if (chave !== chaveRenderizada) {
    chaveRenderizada = chave;
    desenharLista();
  }
}

function montar() {
  const cartao = elemento("section", "card elev-md");
  cartao.id = "duvidas";
  cartao.setAttribute("aria-label", "Dúvidas da aula");
  cartao.style.marginBottom = "16px";

  const cabecalho = elemento("div", "duvidas-lista-head");
  cabecalho.append(elemento("h2", "card-title", "Dúvidas da aula"));
  cabecalho.append(elemento("span", "text-muted", "Mais apoiadas primeiro · respondidas no fim · atualiza a cada 3 s"));

  const organizar = elemento("a", "btn btn-secondary", "Organizar por tema →");
  organizar.href = `/pages/professor/painel.html?aulaId=${encodeURIComponent(aulaId)}`;
  cabecalho.append(organizar);

  listaEl = document.createElement("ul");
  listaEl.className = "duvidas-lista";
  listaEl.setAttribute("aria-live", "polite");

  cartao.append(cabecalho, listaEl);

  const reservada = document.querySelector(".teacher-aula-placeholder");
  if (reservada) reservada.before(cartao);
  else (document.querySelector(".teacher-page") || document.querySelector(".app-content")).append(cartao);
}

function iniciar(aula) {
  if (iniciado) return;
  iniciado = true;
  aulaId = aula.id;
  montar();

  const polling = window.ParticipaPolling.criar(atualizar, {
    intervaloMs: 3000,
    aoFalhar: (erro) => console.error(erro)
  });
  polling.iniciar({ imediato: true });
}

document.addEventListener("participa:aula-carregada", (evento) => iniciar(evento.detail.aula));
if (window.ParticipaAulaAtual) iniciar(window.ParticipaAulaAtual);