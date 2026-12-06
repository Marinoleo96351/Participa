import { api } from "/js/api.js";

function elemento(tag, classe = "", texto = "") {
  const no = document.createElement(tag);
  if (classe) no.className = classe;
  if (texto !== "") no.textContent = texto;
  return no;
}

async function localizarAulaId() {
  const pedida = new URLSearchParams(location.search).get("aulaId");
  if (pedida) return pedida;
  const turmas = await api("GET", "/api/professor/turmas");
  for (const turma of turmas) {
    const aulas = await api("GET", `/api/professor/turmas/${encodeURIComponent(turma.id)}/aulas`);
    const aula = aulas.find((a) => a.situacao === "ABERTA") || aulas[0];
    if (aula) return String(aula.id);
  }
  return null;
}

async function iniciar() {
  await window.ParticipaShell.pronto;
  const main = document.querySelector(".app-content");
  const pagina = elemento("div", "teacher-page");
  main.replaceChildren(pagina);

  const titulo = elemento("h1", "", "Painel por tema");
  titulo.id = "titulo-pagina";
  const erro = elemento("p", "form-error");
  erro.setAttribute("role", "alert");
  erro.hidden = true;

  const aulaId = await localizarAulaId();
  if (!aulaId) {
    pagina.append(titulo, elemento("p", "text-muted", "Nenhuma aula encontrada."));
    return;
  }

  // Novo tema
  const form = elemento("form");
  form.style.display = "flex";
  form.style.gap = "12px";
  form.style.alignItems = "flex-end";
  form.style.margin = "16px 0";
  const campo = elemento("div", "field");
  const rotulo = elemento("label", "", "Novo tema");
  rotulo.htmlFor = "novo-tema";
  const entrada = elemento("input", "input");
  entrada.id = "novo-tema";
  entrada.maxLength = 60;
  campo.append(rotulo, entrada);
  const botao = elemento("button", "btn btn-primary", "Adicionar");
  botao.type = "submit";
  form.append(campo, botao);

  const colunas = elemento("div");
  colunas.style.display = "flex";
  colunas.style.gap = "16px";
  colunas.style.flexWrap = "wrap";
  colunas.style.alignItems = "flex-start";

  pagina.append(titulo, form, erro, colunas);

  let grupos = [];

  async function mover(duvidaId, valor) {
    erro.hidden = true;
    try {
      const temaId = valor === "" ? null : Number(valor);
      await api("PATCH", `/api/professor/duvidas/${encodeURIComponent(duvidaId)}/tema`, { temaId });
      const nome = temaId === null ? "Sem tema" : grupos.find((g) => g.temaId === temaId).nome;
      window.ParticipaUI.mostrarToast(`Dúvida movida para ${nome}.`);
      await carregar();
    } catch (falha) {
      erro.textContent = falha.message || "Não foi possível mover a dúvida.";
      erro.hidden = false;
    }
  }

  function desenhar() {
    colunas.replaceChildren(
      ...grupos.map((g) => {
        const col = elemento("section", "card elev-md");
        col.style.flex = "1";
        col.style.minWidth = "260px";
        col.append(
          elemento("h2", "card-title", g.nome),
          elemento("p", "text-muted", `${g.duvidas} dúvida(s) · ${g.apoios} apoio(s)`)
        );
        g.itens.forEach((d) => {
          const item = elemento("div");
          item.style.marginTop = "12px";
          item.append(elemento("p", "", d.texto));
          item.append(elemento("span", "text-muted", `${d.apoios} apoio(s) · ${d.anonima ? "Anônima" : d.autorNome}`));

          const seletor = document.createElement("select");
          seletor.className = "input";
          seletor.style.display = "block";
          seletor.style.marginTop = "6px";
          seletor.setAttribute("aria-label", `Mover dúvida para outro tema`);
          const semTema = new Option("Sem tema", "");
          seletor.append(semTema);
          grupos.filter((x) => x.temaId !== null).forEach((x) => seletor.append(new Option(x.nome, String(x.temaId))));
          seletor.value = g.temaId === null ? "" : String(g.temaId);
          seletor.addEventListener("change", () => mover(d.id, seletor.value));
          item.append(seletor);
          col.append(item);
        });
        return col;
      })
    );
  }

  async function carregar() {
    grupos = await api("GET", `/api/professor/aulas/${encodeURIComponent(aulaId)}/painel`);
    desenhar();
  }

  form.addEventListener("submit", async (evento) => {
    evento.preventDefault();
    erro.hidden = true;
    try {
      await api("POST", `/api/professor/aulas/${encodeURIComponent(aulaId)}/temas`, { nome: entrada.value });
      entrada.value = "";
      await carregar();
    } catch (falha) {
      erro.textContent = falha.message || "Não foi possível criar o tema.";
      erro.hidden = false;
    }
  });

  try {
    await carregar();
  } catch (falha) {
    erro.textContent = falha.message || "Não foi possível carregar o painel.";
    erro.hidden = false;
  }
}

iniciar();