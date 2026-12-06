import { api } from "/js/api.js";

function elemento(tag, classe = "", texto = "") {
  const no = document.createElement(tag);
  if (classe) no.className = classe;
  if (texto !== "") no.textContent = texto;
  return no;
}

let iniciado = false;

async function iniciar(aula) {
  if (iniciado) return;
  iniciado = true;

  const cartao = elemento("section", "card elev-md");
  cartao.id = "participacao";
  cartao.setAttribute("aria-label", "Participação da turma");
  cartao.style.marginBottom = "16px";
  cartao.append(elemento("h2", "card-title", "Participação da turma"));

  const linha = elemento("div");
  linha.style.display = "flex";
  linha.style.gap = "24px";
  linha.style.flexWrap = "wrap";
  linha.style.marginTop = "12px";
  const nota = elemento("p", "text-muted", "Números da turma inteira. Nenhum dado por estudante.");
  const erro = elemento("p", "form-error");
  erro.setAttribute("role", "alert");
  erro.hidden = true;
  cartao.append(linha, nota, erro);

  const reservada = document.querySelector(".teacher-aula-placeholder");
  if (reservada) reservada.before(cartao);
  else (document.querySelector(".teacher-page") || document.querySelector(".app-content")).append(cartao);

  async function atualizar() {
    try {
      const p = await api("GET", `/api/professor/aulas/${encodeURIComponent(aula.id)}/participacao`);
      linha.replaceChildren(
        ...[
          ["Dúvidas", p.duvidas],
          ["Apoios", p.apoios],
          ["Respostas do termômetro", p.respostasTermometro]
        ].map(([rotulo, valor]) => {
          const bloco = elemento("div");
          const numero = elemento("div", "", String(valor));
          numero.style.fontSize = "28px";
          numero.style.fontWeight = "600";
          numero.style.fontVariantNumeric = "tabular-nums";
          bloco.append(numero, elemento("span", "text-muted", rotulo));
          return bloco;
        })
      );
      erro.hidden = true;
    } catch (falha) {
      erro.textContent = falha.message || "Não foi possível carregar a participação.";
      erro.hidden = false;
    }
  }

  await atualizar();
  window.setInterval(atualizar, 10000);
}

document.addEventListener("participa:aula-carregada", (e) => iniciar(e.detail.aula));
if (window.ParticipaAulaAtual) iniciar(window.ParticipaAulaAtual);