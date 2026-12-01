import { api } from "/js/api.js";
import { abrirDestinoDoUsuario } from "/js/fluxo-acesso.js";

const formulario = document.querySelector("#form-termo");
const caixa = document.querySelector("#aceite-termo");
const botao = document.querySelector("#aceitar-termo");
const erro = document.querySelector("#erro-termo");

document.querySelectorAll(".privacy-icon").forEach((icone, indice) => {
  const nomes = ["database", "mask-happy", "chart-bar", "hourglass-medium"];
  icone.append(window.ParticipaIcones.criar(nomes[indice]));
});

function mostrarErro(mensagem = "") {
  erro.textContent = mensagem;
  erro.hidden = !mensagem;
}

caixa.addEventListener("change", () => {
  botao.disabled = !caixa.checked;
  mostrarErro();
});

async function iniciar() {
  try {
    const usuario = await api("GET", "/api/eu", undefined, { redirecionar401: false });
    if (usuario.aceiteTermo) {
      await abrirDestinoDoUsuario(usuario);
      return;
    }
  } catch (falha) {
    if (falha.status === 401) window.location.replace("/login.html");
    else mostrarErro(falha.message || "Não foi possível carregar o termo.");
    return;
  }

  formulario.addEventListener("submit", async (evento) => {
    evento.preventDefault();
    if (!caixa.checked) return;
    mostrarErro();
    botao.disabled = true;
    botao.textContent = "Registrando aceite…";
    try {
      await api("POST", "/api/eu/aceite-termo");
      sessionStorage.removeItem("participa.termo-provisorio");
      const usuario = await api("GET", "/api/eu");
      await abrirDestinoDoUsuario(usuario);
    } catch (falha) {
      mostrarErro(falha.message || "Não foi possível registrar seu aceite. Tente novamente.");
      botao.disabled = !caixa.checked;
      botao.textContent = "Aceito";
    }
  });
}

iniciar();
