# Plano de testes

Um caso de teste por critério de aceitação de cada uma das 16 histórias do `docs/plano-de-desenvolvimento.md` (seção 9), mais os itens de "Interações e comportamento" do handoff (`docs/design/design_handoff_participa/README.md`). Cada caso tem um identificador (`TC-USxx-n`), os passos, o resultado esperado e o tipo (Automatizado, com a classe/método do JUnit que já cobre o caso, ou Manual, a fazer no navegador).

Esta é a branch `docs/plano-de-testes` (linha 23 do plano). Os casos "Automatizado" já existem e passam (`./mvnw test`, 49/49 em 06/12/2026); os casos "Manual" ainda não têm confirmação de ninguém da equipe neste documento — a coluna **Resultado** fica em branco até alguém rodar o roteiro e preencher Passou/Falhou + data + quem testou.

## Como usar este documento

1. Antes de uma release (`release/vX.Y.Z`), rodar `./mvnw test` (cobre todos os casos "Automatizado") e, em paralelo, dividir os casos "Manual" entre a equipe.
2. Preencher a coluna **Resultado** de cada caso manual com `Passou (DD/MM, nome)` ou `Falhou (DD/MM, nome) — descrição do defeito`.
3. Um caso que falhar gera uma branch `fix/<descrição>` (seção 6.1 do plano); só repetir o teste depois do merge.
4. `docs/testes/acessibilidade.md` (branch `feature/US11-acessibilidade`) detalha os casos de teclado/leitor de tela/contraste citados aqui como `TC-US11-*`; `docs/testes/navegadores.md` (branch `feature/US15-acesso-navegador`) detalha os `TC-US15-*`. Este documento só referencia os dois, para não duplicar.

---

## US01 — Enviar dúvida anônima

| # | Critério | Passos | Resultado esperado | Tipo |
|---|---|---|---|---|
| TC-US01-1 | O envio oferece a opção de anonimato, marcada por padrão | Estudante abre a aula ao vivo e olha o cartão de envio, sem marcar nada | A caixa "Enviar como anônimo" já vem marcada | Manual |
| TC-US01-2 | Uma dúvida anônima não exibe nome, e-mail nem RA a nenhum usuário, incluindo o professor | Enviar uma dúvida anônima; consultar `GET /api/aulas/{id}/estado` como o próprio estudante, como outro estudante da turma e como o professor | `autorNome` vem nulo nos três casos | Automatizado — `DuvidaApiTests.duvidaAnonima_naoTrazAutorNomeNemParaProfessor` |
| TC-US01-3 | A dúvida aparece na lista da aula em até três segundos após o envio | Enviar uma dúvida pela tela; observar a lista, sem recarregar a página | A dúvida aparece sozinha em até ~3 s (um ciclo de polling) | Manual |
| TC-US01-4 | O texto da dúvida é limitado a 500 caracteres | Enviar texto com 501 caracteres; enviar texto só com espaços | As duas tentativas são recusadas com 400 | Automatizado — `DuvidaApiTests.textoComMaisDe500Caracteres_eRecusado`, `textoComApenasEspacos_eRecusado` |
| TC-US01-5 (teste extra da branch) | Estudante de outra turma não acessa a aula | `POST /api/aulas/{id}/duvidas` para uma aula de turma em que não está matriculado | 403 | Automatizado — `DuvidaApiTests.estudanteDeOutraTurma_recebe403` |
| TC-US01-6 (teste extra da branch) | `GET /estado` usa ETag para economizar dados (US16) | Duas chamadas seguidas com o mesmo `If-None-Match`, sem mudança de estado | A segunda responde 304 sem corpo | Automatizado — `DuvidaApiTests.rotaDeEstado_responde304ComMesmoIfNoneMatch` |

## US02 — Participação sem ranques nem comparação

| # | Critério | Passos | Resultado esperado | Tipo |
|---|---|---|---|---|
| TC-US02-1 | Nenhuma tela exibe classificação, pontuação ou contagem de participações por estudante | Percorrer `historico.html`, `professor/aula.html` (cartão Participação) e `professor/painel.html` | Nenhuma tela mostra nome + número de contribuições de um estudante específico | Manual |
| TC-US02-2 | O painel do professor apresenta a participação apenas em números da turma inteira | `GET /api/professor/aulas/{id}/participacao` | Resposta só com totais da aula (`duvidas`, `apoios`, `respostasTermometro`), sem nenhum campo por estudante | Manual (inspecionar a resposta; não há teste automatizado dedicado hoje) |
| TC-US02-3 | Cada estudante visualiza somente o próprio histórico de contribuições | Logar como Estudante A; chamar `GET /api/eu/turmas/{id}/historico`; comparar com o que o Estudante B enviou | A resposta de A só lista dúvidas enviadas por A | Manual |

## US03 — Apoiar a dúvida de um colega

| # | Critério | Passos | Resultado esperado | Tipo |
|---|---|---|---|---|
| TC-US03-1 | Cada dúvida exibe um botão de apoio e o total de apoios recebidos | Abrir a lista de dúvidas da aula | Cada item mostra o ícone/contagem de apoio | Manual |
| TC-US03-2 | Cada estudante apoia uma mesma dúvida uma única vez, podendo desfazer o apoio | Apoiar duas vezes a mesma dúvida; depois desapoiar | O segundo apoio não aumenta o total; desapoiar remove e volta a contagem | Automatizado — `ApoioApiTests.segundoApoioDoMesmoEstudante_naoAumentaOTotal`, `desapoiar_removeOApoioEDiminuiOTotal` |
| TC-US03-3 | O apoio não revela a identidade de quem apoiou | Consultar a resposta do `POST /api/duvidas/{id}/apoio` | A resposta só traz `{apoios, apoiadaPorMim}`, nunca uma lista de quem apoiou | Automatizado — `ApoioApiTests.respostaDoApoio_naoTrazQuemApoiou` |
| TC-US03-4 (regra extra, D5) | Proibição de apoiar a própria dúvida | Autor tenta apoiar a própria dúvida | 409 | Automatizado — `ApoioApiTests.apoioNaPropriaDuvida_eRecusado` |

## US04 — Termômetro de compreensão

| # | Critério | Passos | Resultado esperado | Tipo |
|---|---|---|---|---|
| TC-US04-1 | O professor aciona o termômetro com uma única ação na tela da aula | Na aula ao vivo do professor, informar a duração e clicar "Abrir termômetro" | Um termômetro novo abre, sem passo intermediário | Manual |
| TC-US04-2 | O estudante responde com uma de três opções: entendi, entendi em parte, não entendi | Responder o termômetro como estudante | As três opções aparecem e a resposta é aceita uma única vez | Automatizado — `TermometroServiceTest.primeiraRespostaNoPrazoEGravada`, `segundaRespostaDoMesmoEstudanteERecusada` |
| TC-US04-3 | O resultado é exibido ao professor em percentuais, sem identificar respostas individuais | Consultar o resultado como professor; consultar como estudante | Professor vê percentuais agregados; estudante nunca recebe `resultado` | Automatizado — `TermometroServiceTest.resultadoSomaAsOpcoesSemIdentificarNinguem`, `estudanteNaoRecebeResultadoEProfessorNaoRecebeMinhaResposta` |
| TC-US04-4 | O termômetro permanece aberto pelo tempo definido pelo professor, com padrão de 60 segundos | Abrir termômetro sem informar duração; tentar responder depois do prazo; tentar abrir um segundo termômetro na mesma aula | Duração padrão 60 s; resposta fora do prazo é recusada; segundo termômetro aberto é recusado (409) | Automatizado — `TermometroServiceTest.respostaDepoisDoPrazoERecusada`, `segundoTermometroAbertoNaMesmaAulaERecusado`, `duracaoForaDoLimiteERecusada` |

## US05 — Registro de dúvida após a aula

| # | Critério | Passos | Resultado esperado | Tipo |
|---|---|---|---|---|
| TC-US05-1 | Após o encerramento da aula, o registro permanece aberto até o prazo configurado pelo professor | Encerrar a aula com prazo de 24h; enviar dúvida dentro desse prazo | A dúvida é aceita, com `posAula = true` | Automatizado — `DuvidaApiTests.envioEmPosAulaDentroDoPrazo_eAceitoEMarcadoComoPosAula` |
| TC-US05-2 | Dúvidas enviadas após a aula aparecem identificadas como pós-aula no painel | Enviar uma dúvida em pós-aula; olhar a lista do estudante e do professor | A tag "Pós-aula" aparece nos dois lados | Manual (o campo `posAula` já é testado no caso acima; falta confirmar a tag na tela) |
| TC-US05-3 | Encerrado o prazo, o envio fica indisponível e a tela informa a data de encerramento | Enviar dúvida depois do `prazoPosAula`; enviar dúvida com a aula já ENCERRADA | 409 com a data de encerramento na mensagem, nos dois casos | Automatizado — `DuvidaApiTests.envioEmPosAulaDepoisDoPrazo_eRecusadoCom409EMensagemComAData`, `envioComAulaEncerrada_eRecusadoCom409` |

## US06 — Orientação no primeiro acesso

| # | Critério | Passos | Resultado esperado | Tipo |
|---|---|---|---|---|
| TC-US06-1 | No primeiro acesso é exibida uma orientação com no máximo três telas | Cadastrar um estudante novo, aceitar o termo e entrar | `orientacao.html` abre com até 3 passos, antes da aula | Manual |
| TC-US06-2 | A orientação pode ser pulada e revista pelo menu de ajuda | Clicar "Pular"; depois abrir "Ajuda" no menu | A orientação some; reabre pelo item Ajuda (`orientacao.html?ajuda=1`) com "Voltar para a aula" no fim | Manual |
| TC-US06-3 | A orientação explica o anonimato e quem visualiza cada informação | Ler os três passos | A tabela "Quem vê o quê" aparece e explica o anonimato | Manual |

## US07 — Indicação clara de anônimo ou identificado

| # | Critério | Passos | Resultado esperado | Tipo |
|---|---|---|---|---|
| TC-US07-1 | Antes do envio, a tela indica em destaque se a dúvida será anônima ou identificada | Abrir o cartão de envio | Aviso com ícone + texto em negrito ("ANÔNIMA"/"IDENTIFICADA") acima do botão Enviar | **Verificado manualmente em 06/12/2026** (sessão desta branch), com `marina@alunos.utfpr.edu.br` no ambiente local |
| TC-US07-2 | O modo pode ser alterado até o momento do envio | Desmarcar/marcar "Enviar como anônimo" antes de enviar | O aviso muda de texto e ícone a cada alternância, sem precisar enviar | **Verificado manualmente em 06/12/2026** — alternar a caixa trocou o texto de "Sua dúvida será enviada como ANÔNIMA..." para "...IDENTIFICADA. A turma e o professor verão seu nome: Lucas Prado." |
| TC-US07-3 | Após o envio, o autor vê um indicador do modo escolhido na própria dúvida | Enviar uma dúvida identificada; olhar a própria dúvida na lista | Tag "Enviada com seu nome" (ou "Enviada como anônima") aparece só na própria dúvida (`duvida.minha`) | **Verificado manualmente em 06/12/2026** — a dúvida de teste mostrou a tag "Enviada com seu nome" |
| TC-US07-4 | A indicação usa texto, e não depende apenas de cor ou ícone | Inspecionar o aviso e a tag | Os dois sempre têm texto, nunca só cor/ícone | **Verificado manualmente em 06/12/2026**, lendo o código (`aula-duvidas.js`) e o DOM renderizado |
| TC-US07-5 (teste do plano) | Com leitor de tela, a mudança do aviso é anunciada | Ativar um leitor de tela (NVDA); alternar a caixa de anonimato | O NVDA anuncia o novo texto do aviso | Manual — pendente (depende de `aria-live="polite"` no `avisoAnonimato`, já presente no código; falta confirmar com leitor de tela de verdade). Ver `docs/testes/acessibilidade.md`. |

*Nota desta revisão:* a US07 não tem branch de código própria — os critérios acima já foram implementados de passagem na `feature/US16-baixo-consumo` (24/11/2026), em `js/aula-duvidas.js`. Não há necessidade de abrir uma `feature/US07-indicacao-anonimato` com código novo; falta só o TC-US07-5 (leitor de tela), que é compartilhado com a revisão de acessibilidade da US11.

## US08 — Termômetro com resultado legível

| # | Critério | Passos | Resultado esperado | Tipo |
|---|---|---|---|---|
| TC-US08-1 | O resultado é exibido em barras com percentual e rótulo textual de cada opção | Abrir o resultado do termômetro como professor | Três barras, cada uma com rótulo e percentual visíveis | Manual |
| TC-US08-2 | As cores acompanham os rótulos, sem que a informação dependa apenas da cor | Ver a mesma tela em escala de cinza (ferramenta de acessibilidade do navegador) | As três opções continuam distinguíveis pelo texto, mesmo sem cor | Manual — ver `docs/testes/acessibilidade.md` (`TC-US11-4`) |
| TC-US08-3 | O resultado permanece legível quando projetado em sala | Abrir o "Modo projeção" | Sobreposição em tela cheia, números grandes (56 px), fecha com Esc | Manual |

## US09 — Dúvidas ordenadas por apoio

| # | Critério | Passos | Resultado esperado | Tipo |
|---|---|---|---|---|
| TC-US09-1 | A lista da aula é ordenada do maior para o menor número de apoios | Apoiar dúvidas em quantidades diferentes; consultar `GET /estado` | A dúvida mais apoiada vem primeiro | Automatizado — `DuvidaApiTests.duvidaComMaisApoios_apareceAntesNaLista` |
| TC-US09-2 | Em caso de empate, a dúvida mais antiga aparece primeiro | Duas dúvidas com o mesmo número de apoios | A mais antiga aparece primeiro | Automatizado — `DuvidaApiTests.empateDeApoios_colocaAMaisAntigaPrimeiro` |
| TC-US09-3 | A ordenação é atualizada sem recarregar a página | Apoiar uma dúvida pela tela, sem recarregar | A lista se reordena sozinha (polling de 3 s) | Manual |
| TC-US09-4 | Dúvidas marcadas como respondidas pelo professor vão para o fim da lista | Professor marca uma dúvida como respondida | A dúvida vai para o fim da lista, mesmo com apoios | Automatizado — `DuvidaApiTests.duvidaRespondida_vaiParaOFimDaLista`, `professorMarcaEDesmarcaRespondida` |
| TC-US09-5 (teste extra da branch) | Só o dono da aula marca como respondida | Estudante tenta marcar; professor de outra turma tenta marcar | 403 nos dois casos | Automatizado — `DuvidaApiTests.estudanteRecebe403AoMarcarRespondida`, `professorDeOutraTurma_recebe403AoMarcarRespondida` |

## US10 — Painel do professor por tema

| # | Critério | Passos | Resultado esperado | Tipo |
|---|---|---|---|---|
| TC-US10-1 | O painel é acessível apenas a usuários com perfil de professor | Estudante tenta acessar `GET /api/professor/aulas/{id}/painel` | 403 | Automatizado — `TemaApiTests.estudanteRecebe403NoPainel` |
| TC-US10-2 | As dúvidas são agrupadas pelos temas cadastrados pelo professor para a aula | Criar dois temas; mover dúvidas para eles; consultar o painel | As dúvidas aparecem agrupadas por tema, com "Sem tema" por último | Manual (a movimentação é testada abaixo; falta confirmar o agrupamento visual) |
| TC-US10-3 | Cada tema exibe a quantidade de dúvidas e de apoios | Consultar o painel depois de mover dúvidas | Cada grupo mostra os totais corretos | Automatizado — `TemaApiTests.contagensFicamCertasDepoisDeMoverUmaDuvida` |
| TC-US10-4 | O professor pode mover uma dúvida para outro tema | `PATCH /api/professor/duvidas/{id}/tema` | A dúvida passa a ter o novo `temaId`; mover para um tema de outra aula é recusado | Automatizado — `TemaApiTests.contagensFicamCertasDepoisDeMoverUmaDuvida`, `temaDeOutraAula_eRecusadoAoMover` |

## US11 — Navegação por teclado e leitor de tela

Ver `docs/testes/acessibilidade.md` (branch `feature/US11-acessibilidade`) para o roteiro completo, tela por tela. Resumo dos casos:

| # | Critério | Tipo |
|---|---|---|
| TC-US11-1 | Todas as funções podem ser utilizadas apenas pelo teclado | Manual — `docs/testes/acessibilidade.md` |
| TC-US11-2 | Todos os elementos interativos possuem rótulos compatíveis com leitores de tela | Manual — `docs/testes/acessibilidade.md` |
| TC-US11-3 | O contraste do texto atende ao nível AA das diretrizes WCAG | Manual — `docs/testes/acessibilidade.md` |
| TC-US11-4 | Nenhuma informação é transmitida apenas por cor | Manual — `docs/testes/acessibilidade.md` |

## US12 — Resumo das dúvidas antes da aula

| # | Critério | Passos | Resultado esperado | Tipo |
|---|---|---|---|---|
| TC-US12-1 | O resumo é gerado automaticamente no encerramento do prazo de registro | Esperar o `prazoPosAula` vencer (ou adiantar no teste); rodar a tarefa agendada duas vezes | O resumo é criado uma única vez, mesmo rodando a tarefa de novo | Automatizado — `ResumoApiTests.resumoEGeradoUmaUnicaVez_mesmoRodandoDuasVezes` |
| TC-US12-2 | O resumo contém as dúvidas por tema, o número de apoios e os resultados dos termômetros | Consultar `GET /api/professor/aulas/{id}/resumo` depois do prazo | Resposta tipo FINAL com totais, temas e termômetros | Automatizado — `ResumoApiTests.professorVeResumoFinalDepoisDoPrazo` |
| TC-US12-3 | O professor recebe aviso no e-mail institucional com acesso ao resumo | Rodar a tarefa agendada no perfil `local` | `EnviadorEmailLog` registra o endereço do resumo no log, sem nenhum texto de dúvida | Manual (checar o log; não há teste automatizado do conteúdo do e-mail hoje) |
| TC-US12-4 (teste extra da branch) | Só o professor da turma vê o resumo | Estudante tenta acessar a rota do resumo | 403 | Automatizado — `ResumoApiTests.estudanteRecebe403NaRotaDoResumo` |

## US13 — Privacidade e dados agregados

| # | Critério | Passos | Resultado esperado | Tipo |
|---|---|---|---|---|
| TC-US13-1 | O professor visualiza apenas dados agregados de participação | Consultar as rotas de participação/resumo/painel como professor | Nenhuma resposta traz dado individual de estudante | Manual (checagem cruzada com US02; sem teste automatizado dedicado a este ponto específico) |
| TC-US13-2 | Os dados da disciplina são excluídos ao fim do semestre letivo, mantendo-se apenas relatórios agregados | Rodar a tarefa de retenção para uma turma com `fim_semestre` no passado, duas vezes | Os totais são gravados em `participacao_agregada`; dúvidas/apoios/respostas são apagados; rodar de novo não duplica nem altera nada | Automatizado — `PrivacidadeApiTests.retencaoAgregaEApagaUmaUnicaVez` |
| TC-US13-3 | O termo de uso e privacidade é apresentado e aceito no primeiro acesso | Cadastrar usuário novo; tentar usar a API sem aceitar o termo; aceitar o termo | Sem aceite, toda rota de `/api/**` (fora as liberadas) responde 403 `{"erro":"aceite-pendente"}`; depois do aceite, libera e o aceite é idempotente | Automatizado — `PrivacidadeApiTests.semAceiteBloqueiaApis_eAceiteLiberaEPermaneceIdempotente` |
| TC-US13-4 | O estudante pode solicitar a exclusão das próprias contribuições | `DELETE /api/eu/turmas/{id}/contribuicoes` de um estudante com dúvidas em duas turmas | Só as contribuições do próprio usuário, só na turma escolhida, são apagadas | Automatizado — `PrivacidadeApiTests.excluirContribuicoesApagaSoDoUsuarioENaTurmaEscolhida` |

## US14 — Moderação do canal anônimo

| # | Critério | Passos | Resultado esperado | Tipo |
|---|---|---|---|---|
| TC-US14-1 | As dúvidas passam por filtro automático de termos ofensivos antes da exibição | Enviar uma dúvida com um termo da lista, em qualquer combinação de maiúsculas/minúsculas | A dúvida fica com status PENDENTE e `termo_retido` preenchido | Automatizado — `ModeracaoApiTests.termoEmMaiusculasReteveDuvidaSemExporTermoNaRespostaNormalNemAutorAnonimo` |
| TC-US14-2 | Dúvidas retidas pelo filtro seguem para revisão do professor ou do monitor | Consultar `GET /api/moderacao/aulas/{id}/pendentes` como professor e como monitor vinculado | Ambos veem a dúvida pendente, com `termoRetido` | Automatizado — mesmo teste acima |
| TC-US14-3 | O professor ou o monitor pode ocultar uma dúvida já publicada | `PATCH /api/moderacao/duvidas/{id}/ocultar` como monitor vinculado à turma | A dúvida some da lista de publicadas e entra em "ocultadas" | Automatizado — `ModeracaoApiTests.monitorVinculadoPodeOcultarDuvidaPublicadaEAnonima` |
| TC-US14-4 | A moderação não revela a identidade do autor de uma dúvida anônima | Repetir os casos acima com uma dúvida anônima | `autorNome` nunca aparece, nem na fila de moderação | Automatizado — `ModeracaoApiTests.monitorVinculadoPodeOcultarDuvidaPublicadaEAnonima`, `termoEmMaiusculasReteveDuvidaSemExporTermoNaRespostaNormalNemAutorAnonimo` |
| TC-US14-5 (teste extra da branch) | Monitor só modera as turmas em que está vinculado | Monitor sem vínculo tenta acessar a fila de outra turma | 403 | Automatizado — `ModeracaoApiTests.monitorSemVinculoNaTurmaRecebe403` |
| TC-US14-6 (lacuna L1, corrigida em 06/12/2026) | O professor consegue promover alguém a MONITOR | Professor adiciona um ESTUDANTE existente pelo e-mail em `POST /api/professor/turmas/{id}/monitores`; tenta adicionar outro PROFESSOR | O estudante é promovido a MONITOR automaticamente; adicionar um professor é recusado com 400 | Automatizado — `ModeracaoApiTests.professorPromoveEstudanteExistenteAMonitorAoAdicionar`, `professorNaoPodeAdicionarOutroProfessorComoMonitor`. **Verificado também no navegador real em 06/12/2026** (`marina@alunos.utfpr.edu.br` promovida com sucesso; tentativa com `carla.nogueira@utfpr.edu.br` recusada com "Um professor não pode ser monitor.") |

## US15 — Acesso pelo navegador, sem instalação

Ver `docs/testes/navegadores.md` (branch `feature/US15-acesso-navegador`) para a tabela por navegador/dispositivo — ainda não preenchida (achado da sessão de 30/11/2026). Resumo dos casos:

| # | Critério | Tipo |
|---|---|---|
| TC-US15-1 | A aplicação funciona nas versões atuais do Chrome, Firefox, Edge e Safari | Manual — `docs/testes/navegadores.md` (pendente de preenchimento) |
| TC-US15-2 | O leiaute se adapta a telas a partir de 360 pixels de largura | Manual — `docs/testes/navegadores.md` |
| TC-US15-3 | O acesso à aula é feito por código ou endereço exibido pelo professor, sem instalação | Manual — testar `entrar.html?codigo=XXXXXX` em um aparelho sem nada instalado |

## US16 — Baixo consumo de dados e tolerância a quedas

| # | Critério | Passos | Resultado esperado | Tipo |
|---|---|---|---|---|
| TC-US16-1 | O carregamento inicial da página é inferior a 1 MB | Abrir `pages/estudante/aula.html` com a aba Rede do navegador aberta | Total transferido bem abaixo de 1 MB (medido em ~146 KB na sessão de 24/11/2026) | Manual |
| TC-US16-2 | O envio de dúvida funciona em conexões lentas e exibe confirmação de recebimento | Simular "Slow 3G" nas ferramentas do navegador; enviar uma dúvida | O envio completa e o toast de confirmação aparece | Manual |
| TC-US16-3 | Se a conexão cair, a dúvida fica salva no aparelho e é enviada ao reconectar | Ativar "Offline" nas ferramentas do navegador; enviar uma dúvida; reconectar | A dúvida aparece na lista com a tag "Aguardando conexão"; ao voltar, é enviada e o toast "N dúvida(s) enviada(s) ao reconectar." aparece | Manual |

---

## Casos adicionais — "Interações e comportamento" (handoff)

Itens que não são critério de aceitação de uma história específica, mas são exigidos em todas as telas pela definição de pronto (seção 6.4 do plano).

| # | Item | Resultado esperado | Tipo |
|---|---|---|---|
| TC-INT-1 | Status da dúvida (`PUBLICADA`/`PENDENTE`/`OCULTA`) | `PUBLICADA` visível à turma; `PENDENTE` só ao autor e à moderação; `OCULTA` a ninguém fora da moderação | Automatizado (coberto pelos testes de US01/US14 acima) |
| TC-INT-2 | Situação da aula (`ABERTA` → `POS_AULA` → `ENCERRADA`) | Transições corretas, com o `@Scheduled` encerrando no prazo e gerando o resumo | Automatizado (US05/US12) |
| TC-INT-3 | Contagem regressiva do termômetro usa o relógio do servidor | O cliente usa `servidorAgora` do `GET /estado`, não só o relógio local | Manual (verificar em um aparelho com o relógio errado) |
| TC-INT-4 | Diálogos prendem o foco e fecham com Esc | Abrir qualquer diálogo (`abrirDialogo` de `ui.js`); apertar Tab repetidamente; apertar Esc | O foco não sai do diálogo; Esc fecha e devolve o foco a quem abriu | Manual — ver `docs/testes/acessibilidade.md` |
| TC-INT-5 | `aria-current`, `aria-pressed`, `aria-live`, `role="status"` | Inspecionar o menu, o botão de apoio, as listas/avisos e os toasts | Atributos presentes como no handoff | Manual — ver `docs/testes/acessibilidade.md` |
| TC-INT-6 | Contraste AA (`--color-accent-300` vs `--color-accent`) | Inspecionar o CSS de texto pequeno em destaque | Nunca usa `--color-accent` puro para texto pequeno | Manual — ver `docs/testes/acessibilidade.md` |
| TC-INT-7 | Validações de formato (dúvida 1–500, código com 6 caracteres, termômetro 15–600 s, e-mail institucional) | Testar os limites de cada campo | Todos os limites já cobertos pelos testes automatizados das histórias correspondentes (US01, base-acesso, US04) | Automatizado |

---

## Cobertura atual (06/12/2026)

- **Automatizado:** 49 testes JUnit (`./mvnw test`, BUILD SUCCESS), cobrindo a maior parte dos critérios acima — ver a coluna Tipo de cada tabela para o mapeamento classe → caso.
- **Manual, ainda sem resultado registrado:** a maioria dos casos de tela (US01-1/3, US02, US06, US08-1/3, US09-3, US10-2, US12-3, US13-1, US16) e os dois documentos satélite (`docs/testes/navegadores.md`, ainda sem tabela preenchida, e `docs/testes/acessibilidade.md`, a criar na branch `feature/US11-acessibilidade`).
- **Verificado manualmente nesta sessão (06/12/2026), no navegador real, contra o banco local:** TC-US07-1 a TC-US07-4 e TC-US14-6 (detalhes nas células correspondentes).
