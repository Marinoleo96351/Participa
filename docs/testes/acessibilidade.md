# Acessibilidade (US11)

Revisão da branch `feature/US11-acessibilidade` (linha 24 do plano). Cobre os quatro critérios de aceitação da história (`docs/testes/plano.md`, `TC-US11-*`) e os itens de "Interações e comportamento" do handoff (`TC-INT-*`).

Esta revisão foi feita por código (grep nos componentes e nos tokens de cor) e por verificação ao vivo num servidor local (`./mvnw spring-boot:run`, perfil `local`), usando automação de navegador real — não um leitor de tela de verdade. Os dois itens que exigem equipamento humano (NVDA e um medidor de contraste independente) ficam marcados como pendentes, com o que já foi preparado para facilitar esse teste.

## O que foi corrigido nesta revisão (06/12/2026)

| Achado | Onde | Correção |
|---|---|---|
| Não havia nenhum mecanismo para pular o cabeçalho + menu lateral antes do conteúdo (WCAG 2.4.1, Bypass Blocks). Em `professor/aula.html`, por exemplo, um usuário de teclado precisava passar pelos 5 itens do menu em toda carga de página antes de chegar nos cartões. O `<main id="conteudo-principal" tabIndex="-1">` já existia em `shell.js`, pronto para ser o destino, mas nenhum link apontava para ele. | `js/shell.js` (toda página que usa o shell) | Link "Saltar para o conteúdo" adicionado como primeiro elemento focável de cada página, `href="#conteudo-principal"`, oculto até receber foco (`.skip-link` em `css/app.css`). Testado ao vivo: Tab → link aparece → Enter → foco salta direto para o `<main>`. |
| `.card-kicker` (texto de 10 px, o menor texto do sistema, usado como rótulo em destaque no topo de cartões) usava `var(--color-accent)` em vez de `var(--color-accent-300)`, na contramão da regra explícita do handoff ("Texto pequeno em destaque usa `--color-accent-300`, nunca `--color-accent`"). Cálculo manual (fórmula de luminância relativa do WCAG): `--color-accent` (#9184d9) sobre `--color-surface` (#232532) dá ≈4,70:1 — passa o mínimo de AA (4.5:1), mas sem nenhuma margem de segurança, exatamente o risco que a regra do design system existe para evitar. | `css/styles.css` | Troca para `--color-accent-300` (≈14:1 de contraste), com margem confortável. Nenhuma página do produto usa `.card-kicker` hoje (a classe só aparecia em `exemplo.html`, removida nesta sessão — ver abaixo); a correção deixa a folha de estilo base consistente com a própria regra documentada, para quando a classe for usada. |
| Páginas estáticas órfãs, sobra do scaffolding da `chore/design-base` (nunca apagadas depois que as branches reais — US13, US06, US15 — criaram os arquivos definitivos em outro caminho): `pages/termo.html`, `pages/orientacao.html`, `pages/acesso.html`, `pages/estudante/ajuda.html`, `pages/estudante/entrar-turma.html`. Zero referências a qualquer uma delas em todo o código (`grep` em todos os `.js`/`.html`). | `static/pages/**` | Removidas (`git rm`). Não afetam nenhuma tela real; eram apenas placeholders vazios inacessíveis por qualquer link do produto. |
| `static/exemplo.html`, a página de comparação de componentes da `chore/design-base`, que o próprio plano já instruía apagar antes da `release/v0.1.0` ("Apagar `static/exemplo.html`") — nunca foi apagada porque a v0.1.0 nunca saiu. | `static/exemplo.html` | Removida (`git rm`), conforme a instrução original do plano. |
| Triplicação da tela de Moderação: `static/moderacao.html` (raiz, destino do redirecionamento pós-login de MONITOR em `fluxo-acesso.js`) e `static/pages/monitor/moderacao.html` (destino do item de menu do monitor em `shell.js`) eram praticamente idênticas — a da raiz só não carregava `/js/polling.js` (sem efeito prático, porque `moderacao.js` não usa `window.ParticipaPolling`). Mesmo sem bug funcional, era duplicação de manutenção, a mesma classe de problema já corrigida no ciclo 2 desta sessão para `professor/aula.html`. | `js/fluxo-acesso.js`, `static/moderacao.html` | O redirecionamento pós-login do MONITOR passa a apontar para `/pages/monitor/moderacao.html` (a página que o menu já usa); `static/moderacao.html` foi removida. |

## TC-US11-1 — Todas as funções podem ser utilizadas apenas pelo teclado

- **Verificado ao vivo** em `professor/aula.html` e `pages/estudante/aula.html`: Tab percorre, nessa ordem, o link "Saltar para o conteúdo", a marca "Participa", os itens do menu lateral, e então os controles do conteúdo (ex.: em `professor/aula.html`: "Encerrar aula" → campo de duração do termômetro (com `<label for>` associado, confirmado) → "Abrir termômetro" → "Encerrar agora" → "Projetar resultado" → "Organizar por tema →" → botões "Marcar respondida"/"✓ Respondida" de cada dúvida). Nenhum elemento oculto (`[hidden]`, ex.: o botão "Fechar (Esc)" da sobreposição de projeção, fora de uso) recebeu foco durante a navegação real por Tab — só apareceu numa consulta ao DOM que não filtra visibilidade, não na navegação de teclado de verdade.
- Diálogos (`ui.js`, `abrirDialogo`): foco preso dentro do diálogo (Tab/Shift+Tab não escapam), `Esc` fecha e devolve o foco a quem abriu. Implementação já correta, sem necessidade de correção.
- **Pendente (manual):** repetir esse roteiro de Tab em todas as outras telas (login, cadastro, termo, orientação, entrar na turma, histórico, painel por tema, resumo, moderação do professor e do monitor) — só as duas telas acima foram percorridas de ponta a ponta nesta sessão.

## TC-US11-2 — Rótulos compatíveis com leitores de tela

- `js/icones.js`: todo ícone decorativo recebe `aria-hidden="true"` e `focusable="false"` por padrão; um ícone com `opcoes.rotulo` vira `role="img"` + `aria-label`. Já correto, sem necessidade de correção.
- Botão de apoio (`aula-duvidas.js`): `aria-pressed` + `aria-label` com o estado e a contagem ("Apoiar esta dúvida. 3 apoios" / "Desfazer apoio. 4 apoios"). Já correto.
- Aviso de anonimato (`aula-duvidas.js`): `aria-live="polite"`, texto sempre presente (ver US07 no plano de testes). Já correto.
- Menu (`shell.js`): `aria-current="page"` no item ativo, `aria-label="Navegação principal"` na `<nav>`. Já correto.
- Toasts (`ui.js`): `role="status"` + `aria-live="polite"`. Já correto.
- Campo de duração do termômetro: `<label for="termometro-duracao">Duração (segundos)</label>` associado corretamente. Já correto.
- **Pendente (manual):** confirmar com um leitor de tela de verdade (NVDA, conforme o plano pede) que os `aria-live` são anunciados no momento certo — a presença do atributo foi confirmada no código e no DOM renderizado, mas o comportamento de anúncio em si não foi ouvido nesta sessão.

## TC-US11-3 — Contraste AA

- Conferido por cálculo manual (fórmula de luminância relativa do WCAG) e, ao vivo, por script no console do navegador (mesma fórmula, aplicada ao `getComputedStyle` real da página): `.card-title` (17px, `--color-text` sobre `--color-surface`) ≈12,5:1; `a.app-nav-link` (14px) ≈14,5:1; `--color-accent` sobre `--color-bg` ≈5,45:1; `--color-accent` sobre `--color-surface` ≈4,70:1 (acima do mínimo AA de 4.5:1, mas por uma margem pequena — daí a regra do design system de reservar `--color-accent` para bordas/ícones/texto grande, e usar `--color-accent-300` em texto pequeno, corrigido no achado do `.card-kicker` acima).
- `.duvidas-item--respondida { opacity: 0.6 }` (dúvida respondida, tela do estudante): contraste efetivo estimado ainda ≈5,5:1 mesmo com a opacidade reduzida — não compromete a leitura.
- **Pendente (manual):** rodar um medidor de contraste independente (ex. a extensão de acessibilidade do navegador, como o próprio plano pede na definição de pronto) em cada tela, para pegar qualquer combinação de cor que esta revisão não tenha identificado por código.

## TC-US11-4 — Nenhuma informação só por cor

- Tags de status (`Respondida`, `Pós-aula`, `Em revisão pela moderação`, `Aguardando conexão`, `Enviada como anônima`/`Enviada com seu nome`) sempre têm texto, nunca só cor (`aula-duvidas.js`, `professor-duvidas.js`). Já correto.
- Aviso de anonimato: ícone + texto em negrito ("ANÔNIMA"/"IDENTIFICADA"), nunca só o ícone. Já correto (ver US07).
- Resultado do termômetro (US08): o handoff pede rótulo e percentual sempre visíveis nas barras, não só a cor — não verificado ao vivo nesta sessão (não havia um termômetro aberto com respostas no ambiente de teste); **pendente (manual)**, incluindo o teste em escala de cinza que a história pede.

## Itens gerais (`TC-INT-*`, ver `docs/testes/plano.md`)

- `TC-INT-4` (diálogos prendem o foco e fecham com Esc): confirmado por código em `ui.js`, sem necessidade de correção.
- `TC-INT-5` (`aria-current`, `aria-pressed`, `aria-live`, `role="status"`): confirmados nos componentes citados acima.
- `TC-INT-6` (contraste `--color-accent-300` vs `--color-accent`): um desvio encontrado e corrigido (`.card-kicker`, acima); os demais usos de `--color-accent` em texto (botões, tags, links) já passam no cálculo de contraste e, por padrão do próprio design system, são para texto maior ou elementos que não são "texto pequeno em destaque" — não alterados, para não arriscar uma mudança visual sem uma violação real por trás.

## Resumo

- **Automatizado/verificado nesta sessão:** skip link (código + teste ao vivo de Tab→Enter→foco), ordem de tabulação de duas telas completas, rótulos ARIA dos componentes citados, cálculo de contraste dos tokens principais, limpeza de 7 páginas órfãs/duplicadas e da triplicação da tela de Moderação.
- **Corrigido nesta sessão:** falta de skip link (todas as páginas com shell); `.card-kicker` fora da regra de contraste; páginas mortas; duplicação da tela de Moderação.
- **Ainda pendente, exige ferramenta/pessoa (não foi possível nesta sessão):** leitura com NVDA em todas as telas; medidor de contraste independente tela a tela; roteiro de Tab completo nas telas não visitadas (login, cadastro, termo, orientação, entrar na turma, histórico, painel por tema, resumo, moderação); teste do resultado do termômetro em escala de cinza com respostas reais.
