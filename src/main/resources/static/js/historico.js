import { api } from "/js/api.js";
import { aoCarregar } from "/js/fluxo-acesso.js";
import { iniciarPrivacidade } from "/js/historico-privacidade.js";

function elemento(tag, classe = "", texto = "") {
  const no = document.createElement(tag);
  if (classe) no.className = classe;
  if (texto !== "") no.textContent = texto;
  return no;
}

function cartaoNumero(titulo, valor) {
  const cartao = elemento("div", "card elev-md");
  cartao.style.flex = "1";
  cartao.style.minWidth = "180px";
  const numero = elemento("div", "", String(valor));
  numero.style.fontSize = "32px";
  numero.style.fontWeight = "600";
  numero.style.fontVariantNumeric = "tabular-nums";
  cartao.append(numero, elemento("p", "text-muted", titulo));
  return cartao;
}

function formatarData(iso) {
  return new Date(iso).toLocaleString("pt-BR", { dateStyle: "short", timeStyle: "short" });
}

aoCarregar(async () => {
  const pagina = document.querySelector(".app-content") || document.body;
  const secao = elemento("section");
  secao.id = "conteudo";
  secao.style.padding = "16px";
  const titulo = elemento("h1", "", "Meu histórico");
  const aviso = elemento("p", "text-muted", "Só você vê estes números. Nenhuma comparação com colegas.");
  const erro = elemento("p", "form-error");
  erro.setAttribute("role", "alert");
  erro.hidden = true;
  secao.append(titulo, aviso, erro);
  pagina.append(secao);
  iniciarPrivacidade();

  try {
    const turmas = await api("GET", "/api/eu/turmas");
    if (!turmas.length) {
      secao.append(elemento("p", "text-muted", "Você ainda não entrou em nenhuma turma."));
      return;
    }
    const pedida = new URLSearchParams(window.location.search).get("turmaId");
    const turma = turmas.find((t) => String(t.id) === pedida) || turmas[0];
    const h = await api("GET", `/api/eu/turmas/${encodeURIComponent(turma.id)}/historico`);

    const linha = elemento("div");
    linha.style.display = "flex";
    linha.style.gap = "12px";
    linha.style.flexWrap = "wrap";
    linha.style.margin = "16px 0";
    linha.append(
      cartaoNumero("Dúvidas enviadas", h.duvidasEnviadas),
      cartaoNumero("Apoios dados", h.apoiosDados),
      cartaoNumero("Termômetros respondidos", h.termometrosRespondidos)
    );

    const lista = elemento("ul");
    lista.style.paddingLeft = "20px";
    if (!h.duvidas.length) {
      secao.append(linha, elemento("p", "text-muted", "Você ainda não enviou dúvidas nesta turma."));
      return;
    }
    h.duvidas.forEach((d) => {
      const modo = d.anonima ? "anônima" : "com seu nome";
      const item = elemento(
        "li",
        "",
        `Aula ${d.aulaNumero} · ${formatarData(d.criadaEm)} · ${modo} · ${d.apoios} apoio(s): ${d.texto}`
      );
      item.style.marginBottom = "8px";
      lista.append(item);
    });
    secao.append(linha, elemento("h2", "", "Minhas dúvidas"), lista);
  } catch (falha) {
    erro.textContent = falha.message || "Não foi possível carregar o histórico.";
    erro.hidden = false;
  }
});
