import { api } from "/js/api.js";
import { abrirDestinoDoUsuario } from "/js/fluxo-acesso.js";

const tela = document.querySelector(".orientacao-page");
const tituloOrientacao = document.querySelector("#titulo-orientacao");
const passoEl = document.querySelector("#passo-orientacao");
const progressoEl = document.querySelector("#progresso-orientacao");
const proximo = document.querySelector("#proximo-passo");
const voltar = document.querySelector("#voltar-passo");
const pular = document.querySelector("#pular-orientacao");
const erro = document.querySelector("#erro-orientacao");
const ajuda = new URLSearchParams(window.location.search).get("ajuda") === "1";

const passos = [
  {
    icone: "paper-plane-tilt",
    titulo: "Mande sua dúvida na hora em que ela surgir.",
    texto: "Escreva até 500 caracteres. Ela aparece na lista da aula em até 3 segundos. Se um colega já perguntou o que você queria, toque em Apoiar."
  },
  {
    icone: "mask-happy",
    titulo: "Anônima por padrão.",
    texto: "A opção ‘Enviar como anônimo’ já vem marcada. Acima do botão de envio, um aviso diz sempre como a dúvida vai sair: anônima ou com seu nome. Você pode mudar até enviar."
  },
  {
    icone: "eye",
    titulo: "Quem vê o quê.",
    linhas: [
      ["Seu nome numa dúvida anônima", "Ninguém"],
      ["Seu nome numa dúvida identificada", "Turma e professor"],
      ["Quem apoiou uma dúvida", "Ninguém, só o total"],
      ["Sua resposta ao termômetro", "Ninguém, professor vê percentuais"],
      ["Seu histórico de participação", "Só você"]
    ]
  }
];

let usuario;
let indice = 0;
let salvando = false;

function elemento(tag, classe, texto) {
  const no = document.createElement(tag);
  if (classe) no.className = classe;
  if (texto !== undefined) no.textContent = texto;
  return no;
}

function desenharProgresso() {
  progressoEl.replaceChildren();
  progressoEl.setAttribute("aria-valuenow", String(indice + 1));
  progressoEl.setAttribute("aria-valuetext", `Passo ${indice + 1} de ${passos.length}`);
  passos.forEach((_, i) => {
    const traco = elemento("span", "orientacao-progresso-traco");
    if (i <= indice) traco.setAttribute("aria-current", "step");
    traco.setAttribute("aria-hidden", "true");
    progressoEl.append(traco);
  });
}

function desenharTabela(linhas) {
  const wrapper = elemento("div", "orientacao-tabela-wrap");
  const tabela = elemento("table", "table orientacao-tabela");
  tabela.setAttribute("aria-label", "Quem pode ver cada informação");
  const cabecalho = document.createElement("thead");
  const linhaCabecalho = document.createElement("tr");
  ["Informação", "Quem vê"].forEach((texto) => {
    const celula = elemento("th", "", texto);
    celula.scope = "col";
    linhaCabecalho.append(celula);
  });
  cabecalho.append(linhaCabecalho);
  const corpo = document.createElement("tbody");
  linhas.forEach(([informacao, visibilidade]) => {
    const linha = document.createElement("tr");
    linha.append(elemento("td", "", informacao), elemento("td", "", visibilidade));
    corpo.append(linha);
  });
  tabela.append(cabecalho, corpo);
  wrapper.append(tabela);
  return wrapper;
}

function desenharPasso() {
  const passo = passos[indice];
  tituloOrientacao.textContent = `Como funciona · ${indice + 1} de ${passos.length}`;
  const icone = window.ParticipaIcones.criar(passo.icone, { classe: "orientacao-icone" });
  icone.setAttribute("aria-hidden", "true");
  const titulo = elemento("h2", "", passo.titulo);
  titulo.id = "titulo-passo";
  passoEl.replaceChildren(icone, titulo);
  if (passo.texto) passoEl.append(elemento("p", "text-muted", passo.texto));
  if (passo.linhas) passoEl.append(desenharTabela(passo.linhas));

  desenharProgresso();
  voltar.hidden = indice === 0;
  proximo.textContent = indice === passos.length - 1
    ? (ajuda ? "Voltar para a aula" : "Começar")
    : "Próximo";
}

function mostrarErro(mensagem) {
  erro.textContent = mensagem;
  erro.hidden = false;
}

function definirSalvando(valor) {
  salvando = valor;
  proximo.disabled = valor;
  voltar.disabled = valor;
  pular.disabled = valor;
}

async function concluir() {
  if (salvando) return;
  definirSalvando(true);
  erro.hidden = true;
  try {
    if (!usuario.orientacaoVista) {
      await api("POST", "/api/eu/orientacao-vista");
      sessionStorage.removeItem("participa.termo-provisorio");
      usuario = await api("GET", "/api/eu");
    }
    await abrirDestinoDoUsuario(usuario);
  } catch (falha) {
    if (falha.status === 401) {
      window.location.replace("/login.html");
      return;
    }
    mostrarErro(falha.message || "Não foi possível salvar o fim da orientação. Tente novamente.");
    definirSalvando(false);
  }
}

proximo.addEventListener("click", () => {
  if (indice < passos.length - 1) {
    indice += 1;
    desenharPasso();
  } else {
    void concluir();
  }
});

voltar.addEventListener("click", () => {
  if (indice > 0 && !salvando) {
    indice -= 1;
    desenharPasso();
  }
});

pular.addEventListener("click", () => void concluir());

try {
  usuario = await api("GET", "/api/eu", undefined, { redirecionar401: false });
  if (!usuario.aceiteTermo) {
    window.location.replace("/termo.html");
  } else if (usuario.orientacaoVista && !ajuda) {
    await abrirDestinoDoUsuario(usuario);
  } else {
    tela.hidden = false;
    desenharPasso();
  }
} catch (falha) {
  if (falha.status === 401) {
    window.location.replace("/login.html");
  } else {
    tela.hidden = false;
    mostrarErro(falha.message || "Não foi possível carregar a orientação.");
    definirSalvando(true);
  }
}
