import { api } from "/js/api.js";

const $ = (selector, root = document) => root.querySelector(selector);
const rootShell = $(`[data-page="moderacao"]`);
const perfil = rootShell?.dataset.profile === "monitor" ? "Monitor" : "Professor";
const aulaSolicitada = new URLSearchParams(location.search).get("aulaId");

function el(tag, className = "", text = "") {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text !== "") node.textContent = text;
  return node;
}

function hora(valor) {
  return valor ? new Intl.DateTimeFormat("pt-BR", { dateStyle: "short", timeStyle: "short" }).format(new Date(valor)) : "";
}

function mainContainer() {
  const main = $(".app-content");
  main.replaceChildren();
  main.setAttribute("aria-labelledby", "titulo-pagina");
  const page = el("div", "moderacao-page");
  const heading = el("header", "moderacao-heading");
  heading.append(el("h6", "app-page-kicker", perfil));
  const title = el("h1", "app-page-title", "Moderação do canal anônimo");
  title.id = "titulo-pagina";
  heading.append(title, el("p", "moderacao-intro", "Dúvidas com termos da lista ficam retidas aqui e não aparecem para a turma. O autor de dúvida anônima nunca é exibido."));
  const error = el("p", "moderacao-message form-error");
  error.setAttribute("role", "alert");
  error.hidden = true;
  const live = el("p", "moderacao-message");
  live.setAttribute("role", "status");
  live.setAttribute("aria-live", "polite");
  const selection = el("section", "card moderacao-selection elev-sm");
  selection.setAttribute("aria-label", "Selecionar turma e aula");
  page.append(heading, error, live, selection);
  main.append(page);
  return { page, error, live, selection };
}

function showError(errorBox, error) {
  errorBox.textContent = error?.message || "Não foi possível carregar a moderação.";
  errorBox.hidden = false;
}

function montarFiltroTurma(turmas, selection, aoSelecionar) {
  const turmaGroup = el("div", "field");
  const turmaLabel = el("label", "", "Turma");
  turmaLabel.htmlFor = "moderacao-turma";
  const turmaSelect = el("select", "input");
  turmaSelect.id = "moderacao-turma";
  turmaSelect.append(new Option("Selecione uma turma", ""));
  turmas.forEach((turma) => turmaSelect.append(new Option(turma.nome, turma.id)));
  turmaGroup.append(turmaLabel, turmaSelect);

  const aulaGroup = el("div", "field");
  const aulaLabel = el("label", "", "Aula");
  aulaLabel.htmlFor = "moderacao-aula";
  const aulaSelect = el("select", "input");
  aulaSelect.id = "moderacao-aula";
  aulaGroup.append(aulaLabel, aulaSelect);

  function atualizarAulas() {
    aulaSelect.replaceChildren();
    const turma = turmas.find((item) => String(item.id) === turmaSelect.value);
    aulaSelect.append(new Option(turma?.aulas.length ? "Selecione uma aula" : "Nenhuma aula nesta turma", ""));
    (turma?.aulas || []).forEach((aula) => aulaSelect.append(new Option(`Aula ${aula.numero} · ${aula.titulo}`, aula.id)));
    aulaSelect.disabled = !turma?.aulas.length;
    if (turma?.aulas.length) {
      const inicial = turma.aulas.find((aula) => String(aula.id) === aulaSolicitada) || turma.aulas[0];
      aulaSelect.value = String(inicial.id);
      void aoSelecionar(inicial.id);
    } else void aoSelecionar(null);
  }

  turmaSelect.addEventListener("change", atualizarAulas);
  aulaSelect.addEventListener("change", () => aulaSelect.value && void aoSelecionar(aulaSelect.value));
  selection.replaceChildren(turmaGroup, aulaGroup);
  if (turmas.length) {
    turmaSelect.value = String(turmas.find((turma) => turma.aulas.some((aula) => String(aula.id) === aulaSolicitada))?.id || turmas[0].id);
    atualizarAulas();
  } else {
    turmaSelect.disabled = true;
    aulaSelect.disabled = true;
    selection.append(el("p", "text-muted", "Nenhuma turma está disponível para moderação nesta conta."));
  }
}

function montarDuvida(duvida, onAction) {
  const card = el("article", "card elev-sm moderacao-pendente");
  const text = el("p", "moderacao-duvida-texto", duvida.texto);
  const meta = el("div", "moderacao-meta");
  meta.append(el("span", "", duvida.anonima ? "Anônima" : (duvida.autorNome || "Identificada")));
  meta.append(el("span", "", hora(duvida.criadaEm)));
  meta.append(el("span", "tag tag-accent", `Termo retido: ${duvida.termoRetido || "—"}`));
  const actions = el("div", "moderacao-actions");
  const publish = el("button", "btn btn-primary", "Publicar");
  publish.type = "button";
  publish.prepend(window.ParticipaIcones.criar("check"));
  publish.addEventListener("click", () => onAction(duvida.id, "publicar"));
  const hide = el("button", "btn btn-secondary", "Ocultar");
  hide.type = "button";
  hide.prepend(window.ParticipaIcones.criar("eye-slash"));
  hide.addEventListener("click", () => onAction(duvida.id, "ocultar"));
  actions.append(publish, hide);
  card.append(text, meta, actions);
  return card;
}

function montarTermos(termos, live, reload) {
  const section = el("section", "card elev-sm moderacao-termos");
  section.append(el("h2", "card-title", "Termos filtrados"));
  const list = el("ul", "moderacao-termo-lista");
  list.setAttribute("aria-label", "Termos filtrados cadastrados");
  termos.forEach((termo) => {
    const item = el("li", "tag tag-neutral moderacao-termo");
    item.append(el("span", "", termo.termo));
    const remove = el("button", "moderacao-remover-termo", "×");
    remove.type = "button";
    remove.setAttribute("aria-label", `Remover termo ${termo.termo}`);
    remove.addEventListener("click", async () => {
      try {
        await api("DELETE", `/api/moderacao/termos/${encodeURIComponent(termo.id)}`);
        live.textContent = `Termo “${termo.termo}” removido.`;
        await reload();
      } catch (error) {
        live.textContent = error.message;
      }
    });
    item.append(remove);
    list.append(item);
  });
  const form = el("form", "moderacao-adicionar-termo");
  const group = el("div", "field");
  const label = el("label", "", "Adicionar termo");
  label.htmlFor = "moderacao-novo-termo";
  const input = el("input", "input");
  input.id = "moderacao-novo-termo";
  input.name = "termo";
  input.maxLength = 80;
  input.required = true;
  group.append(label, input);
  const add = el("button", "btn btn-secondary", "Adicionar");
  add.type = "submit";
  form.append(group, add);
  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      await api("POST", "/api/moderacao/termos", { termo: input.value.trim() });
      input.value = "";
      live.textContent = "Termo adicionado à lista.";
      await reload();
    } catch (error) {
      live.textContent = error.message;
    }
  });
  section.append(list, form);
  return section;
}

async function iniciar() {
  await window.ParticipaShell.pronto;
  const ui = mainContainer();
  let termos = [];
  async function atualizarTermos() {
    termos = await api("GET", "/api/moderacao/termos");
    ui.page.querySelector(".moderacao-termos")?.remove();
    ui.page.append(montarTermos(termos, ui.live, atualizarTermos));
  }
  async function carregarAula(aulaId) {
    if (!aulaId) {
      ui.page.querySelector(".moderacao-conteudo")?.remove();
      return;
    }
    const fila = await api("GET", `/api/moderacao/aulas/${encodeURIComponent(aulaId)}/pendentes`);
    const publicadas = await api("GET", `/api/moderacao/aulas/${encodeURIComponent(aulaId)}/publicadas`);
    ui.page.querySelector(".moderacao-conteudo")?.remove();
    const content = el("div", "moderacao-conteudo");
    const pendingSection = el("section", "moderacao-secao");
    const pendingHeading = el("h2", "", `Retidas pelo filtro · ${fila.length}`);
    const pendingList = el("div", "moderacao-pendentes");
    pendingList.setAttribute("aria-live", "polite");
    if (fila.length) fila.forEach((duvida) => pendingList.append(montarDuvida(duvida, async (id, action) => {
      try {
        await api("PATCH", `/api/moderacao/duvidas/${encodeURIComponent(id)}/${action}`);
        ui.live.textContent = action === "publicar" ? "Dúvida publicada para a turma." : "Dúvida ocultada.";
        await carregarAula(aulaId);
      } catch (error) { showError(ui.error, error); }
    })));
    else pendingList.append(el("p", "moderacao-vazia", "Fila vazia. Nada aguardando revisão."));
    pendingSection.append(pendingHeading, pendingList);

    const publishedSection = el("section", "moderacao-secao");
    publishedSection.append(el("h2", "", "Publicadas"));
    if (publicadas.duvidas.length) {
      const wrap = el("div", "moderacao-table-wrap");
      const table = el("table", "table moderacao-table");
      const thead = document.createElement("thead");
      const head = document.createElement("tr");
      ["Dúvida", "Autor", "Ação"].forEach((text) => head.append(el("th", "", text)));
      thead.append(head);
      const tbody = document.createElement("tbody");
      publicadas.duvidas.forEach((duvida) => {
        const row = document.createElement("tr");
        row.append(el("td", "", duvida.texto));
        row.append(el("td", "", duvida.anonima ? "Anônima" : (duvida.autorNome || "Identificada")));
        const actionCell = document.createElement("td");
        const hide = el("button", "btn btn-ghost", "Ocultar");
        hide.type = "button";
        hide.prepend(window.ParticipaIcones.criar("eye-slash"));
        hide.addEventListener("click", async () => {
          try {
            await api("PATCH", `/api/moderacao/duvidas/${encodeURIComponent(duvida.id)}/ocultar`);
            ui.live.textContent = "Dúvida ocultada.";
            await carregarAula(aulaId);
          } catch (error) { showError(ui.error, error); }
        });
        actionCell.append(hide);
        row.append(actionCell);
        tbody.append(row);
      });
      table.append(thead, tbody);
      wrap.append(table);
      publishedSection.append(wrap);
    } else publishedSection.append(el("p", "moderacao-vazia", "Nenhuma dúvida publicada nesta aula."));
    publishedSection.append(el("p", "moderacao-ocultadas", `${publicadas.ocultadas} dúvidas ocultadas nesta aula.`));
    content.append(pendingSection, publishedSection);
    ui.page.insertBefore(content, ui.page.querySelector(".moderacao-termos"));
    ui.error.hidden = true;
  }

  try {
    const [turmas] = await Promise.all([api("GET", "/api/moderacao/turmas"), atualizarTermos()]);
    montarFiltroTurma(turmas, ui.selection, carregarAula);
  } catch (error) { showError(ui.error, error); }
}

if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", () => void iniciar());
else void iniciar();
