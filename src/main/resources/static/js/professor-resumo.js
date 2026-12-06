import { api } from "/js/api.js";

function elemento(tag, classe = "", texto = "") {
  const no = document.createElement(tag);
  if (classe) no.className = classe;
  if (texto !== "") no.textContent = texto;
  return no;
}

function formatoData(valor) {
  return new Intl.DateTimeFormat("pt-BR", { dateStyle: "short", timeStyle: "short" }).format(new Date(valor));
}

function numeroGrande(rotulo, valor) {
  const bloco = elemento("div");
  const n = elemento("div", "", String(valor));
  n.style.fontSize = "28px";
  n.style.fontWeight = "600";
  bloco.append(n, elemento("span", "text-muted", rotulo));
  return bloco;
}

async function iniciar() {
  await window.ParticipaShell.pronto;
  const main = document.querySelector(".app-content");
  const pagina = elemento("div", "teacher-page");
  main.replaceChildren(pagina);

  const titulo = elemento("h1", "", "Resumo da aula");
  titulo.id = "titulo-pagina";
  const erro = elemento("p", "form-error");
  erro.setAttribute("role", "alert");
  erro.hidden = true;
  pagina.append(titulo, erro);

  const aulaId = new URLSearchParams(location.search).get("aulaId");
  if (!aulaId) {
    pagina.append(elemento("p", "text-muted", "Aula não informada."));
    return;
  }

  try {
    const r = await api("GET", `/api/professor/aulas/${encodeURIComponent(aulaId)}/resumo`);

    const faixa = elemento(
      "p",
      "tag tag-accent",
      r.tipo === "FINAL"
        ? `Resumo final${r.geradoEm ? ` · gerado em ${formatoData(r.geradoEm)}` : ""}`
        : `Prévia · o prazo termina em ${r.prazo ? formatoData(r.prazo) : "—"}`
    );

    const totais = elemento("section", "card elev-md");
    totais.style.margin = "16px 0";
    const linha = elemento("div");
    linha.style.display = "flex";
    linha.style.gap = "24px";
    linha.style.flexWrap = "wrap";
    linha.append(
      numeroGrande("Dúvidas", r.totais.duvidas),
      numeroGrande("Apoios", r.totais.apoios),
      numeroGrande("Pós-aula", r.totais.posAula)
    );
    totais.append(elemento("h2", "card-title", "Totais"), linha);

    const temas = elemento("section", "card elev-md");
    temas.style.marginBottom = "16px";
    temas.append(elemento("h2", "card-title", "Dúvidas por tema"));
    r.temas.forEach((t) =>
      temas.append(elemento("p", "", `${t.nome}: ${t.duvidas} dúvida(s) · ${t.apoios} apoio(s)`))
    );

    const termos = elemento("section", "card elev-md");
    termos.append(elemento("h2", "card-title", "Termômetros"));
    if (!r.termometros.length) termos.append(elemento("p", "text-muted", "Nenhum termômetro nesta aula."));
    r.termometros.forEach((t) =>
      termos.append(
        elemento(
          "p",
          "",
          `Nº ${t.numero}: entendi ${t.entendi} · em parte ${t.parcial} · não entendi ${t.naoEntendi} (${t.respostas} respostas)`
        )
      )
    );

    const imprimir = elemento("button", "btn btn-secondary", "Imprimir");
    imprimir.type = "button";
    imprimir.style.marginTop = "16px";
    imprimir.addEventListener("click", () => window.print());

    pagina.append(faixa, totais, temas, termos, imprimir);
  } catch (falha) {
    erro.textContent = falha.message || "Não foi possível carregar o resumo.";
    erro.hidden = false;
  }
}

iniciar();