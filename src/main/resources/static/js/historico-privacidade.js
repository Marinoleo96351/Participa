import { api } from "/js/api.js";

const elemento = (tag, classe = "", texto = "") => {
  const no = document.createElement(tag);
  if (classe) no.className = classe;
  if (texto) no.textContent = texto;
  return no;
};

export function iniciarPrivacidade() {
  const main = document.querySelector(".app-content");
  if (!main) return;

  const pagina = elemento("div", "privacy-history");
  const secao = elemento("section", "card privacy-delete-card");
  secao.setAttribute("aria-labelledby", "titulo-excluir-contribuicoes");
  const tituloSecao = elemento("h2", "card-title", "Excluir minhas contribuições");
  tituloSecao.id = "titulo-excluir-contribuicoes";
  const descricao = elemento("p", "text-muted", "Apaga suas dúvidas, apoios e respostas ao termômetro desta turma. Os totais da turma diminuem junto. Não dá para desfazer.");
  const controles = elemento("div", "privacy-delete-controls");
  const label = elemento("label", "field");
  label.htmlFor = "turma-para-excluir";
  label.append(elemento("span", "", "Turma"));
  const seletor = elemento("select", "input");
  seletor.id = "turma-para-excluir";
  seletor.setAttribute("aria-label", "Escolha a turma para excluir suas contribuições");
  label.append(seletor);
  const botao = elemento("button", "btn btn-secondary", "Excluir contribuições");
  botao.type = "button";
  botao.disabled = true;
  controles.append(label, botao);
  const estado = elemento("p", "privacy-history-status");
  estado.setAttribute("role", "status");
  estado.setAttribute("aria-live", "polite");
  secao.append(tituloSecao, descricao, controles, estado);
  pagina.append(secao);
  main.append(pagina);

  function atualizarBotao() {
    botao.disabled = !seletor.value;
  }

  async function abrirConfirmacao() {
    const turmaId = seletor.value;
    const nomeTurma = seletor.selectedOptions[0]?.textContent || "esta turma";
    const conteudo = elemento("div", "privacy-confirm-content");
    conteudo.append(elemento("p", "", `Serão apagadas suas dúvidas de ${nomeTurma}. Os apoios e respostas também serão removidos. Não dá para desfazer.`));
    const erro = elemento("p", "form-error");
    erro.setAttribute("role", "alert");
    erro.hidden = true;
    conteudo.append(erro);

    window.ParticipaUI.abrirDialogo({
      titulo: "Excluir suas contribuições?",
      role: "alertdialog",
      conteudo,
      acoes: [
        { rotulo: "Cancelar", classe: "btn-secondary", aoClicar: ({ fechar }) => fechar() },
        { rotulo: "Excluir", classe: "btn-primary", aoClicar: async ({ fechar }) => {
          erro.hidden = true;
          try {
            const resultado = await api("DELETE", `/api/eu/turmas/${encodeURIComponent(turmaId)}/contribuicoes`);
            fechar();
            window.ParticipaUI.mostrarToast(`Suas contribuições foram excluídas. ${resultado.duvidasApagadas} dúvidas removidas.`);
            estado.textContent = `Foram apagadas ${resultado.duvidasApagadas} dúvidas desta turma.`;
          } catch (falha) {
            erro.textContent = falha.message || "Não foi possível excluir suas contribuições.";
            erro.hidden = false;
          }
        } }
      ]
    });
  }

  botao.addEventListener("click", abrirConfirmacao);
  seletor.addEventListener("change", atualizarBotao);
  api("GET", "/api/eu/turmas").then((turmas) => {
    seletor.append(new Option("Selecione uma turma", ""));
    for (const turma of turmas) seletor.append(new Option(turma.nome, turma.id));
    atualizarBotao();
    if (!turmas.length) estado.textContent = "Você ainda não está matriculado em uma turma.";
  }).catch((falha) => {
    estado.textContent = falha.message || "Não foi possível carregar suas turmas.";
  });
}

