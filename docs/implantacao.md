# Implantação (chore/implantacao)

Decisão Q6 (hospedagem do piloto): **Render, plano gratuito**.

Render não tem runtime nativo para Java — o deploy é feito via Docker (`Dockerfile` na raiz
do projeto, detectado automaticamente pelo Render).

## 1. Banco de dados (PostgreSQL gratuito do Render)

1. No painel do Render, criar um **PostgreSQL** novo, tipo **Free**.
2. Na aba "Info" do banco criado, anotar `Hostname`, `Port`, `Database`, `Username` e
   `Password` (não usar a `Internal/External Database URL` combinada — ela vem no formato
   `postgres://...`, e o Spring/JDBC espera `jdbc:postgresql://...`).
3. Montar `DB_URL` a partir desses campos:

   ```
   jdbc:postgresql://<Hostname>:<Port>/<Database>
   ```

**Atenção:** o PostgreSQL do tipo Free do Render expira automaticamente depois de 30 dias.
Antes de vencer, recriar o banco (e rodar as migrações de novo) ou avaliar migrar para o
tipo Starter (pago) se o piloto precisar durar mais que isso.

## 2. Web Service

1. Criar um **Web Service** novo no Render, apontando para este repositório, ambiente
   **Docker** (o Render encontra o `Dockerfile` da raiz sozinho).
2. Plano **Free**.
3. Variáveis de ambiente do serviço:

   | Variável | Valor |
   |---|---|
   | `DB_URL` | `jdbc:postgresql://<Hostname>:<Port>/<Database>` (passo 1.3) |
   | `DB_USUARIO` | `Username` do banco (passo 1.2) |
   | `DB_SENHA` | `Password` do banco (passo 1.2) |

   `PORT` já é definida automaticamente pelo Render (o `application-prod.properties` lê
   `server.port=${PORT:8080}`); não precisa criar essa variável.

4. HTTPS no domínio `*.onrender.com` é automático — não precisa de configuração extra, e por
   isso os cookies de sessão com `server.servlet.session.cookie.secure=true` funcionam sem
   mais nada.

## Limites do plano Free a ter em mente durante o piloto

- **Hibernação:** o Web Service free hiberna depois de um tempo sem tráfego e demora até
  ~1 minuto para voltar no primeiro acesso seguinte (cold start). O `js/polling.js` (US16) já
  trata quedas de conexão, mas um primeiro acesso "frio" pode parecer mais lento que o normal
  — vale avisar a turma do piloto sobre isso.
- **RAM:** o Web Service free tem 512 MB. O `Dockerfile` limita o heap da JVM com
  `-Xmx400m` (variável `JAVA_OPTS`, pode ajustar nas variáveis de ambiente do serviço se
  precisar) para deixar margem para o resto do processo.
- **Banco:** expira em 30 dias (ver seção 1).

## Por que não há variável `APP_URL_BASE`

O plano original previa uma variável `APP_URL_BASE` para montar o endereço de entrada por
código. Ela não foi criada porque a branch 21 (US15) já resolveu isso de outra forma:
`professor-turmas.js` usa `window.location.host`, que mostra o endereço real onde a aplicação
está rodando em qualquer ambiente (local, teste ou Render), sem precisar de configuração.

## Como testar antes de publicar

```bash
./mvnw clean package -DskipTests
java -jar target/*.jar --spring.profiles.active=prod \
  --DB_URL=jdbc:postgresql://localhost:5432/participa_prod_teste \
  --DB_USUARIO=postgres --DB_SENHA=<sua senha>
```

Ou, com Docker, igual ao que o Render vai rodar:

```bash
docker build -t participa .
docker run -p 8080:8080 \
  -e DB_URL=jdbc:postgresql://host.docker.internal:5432/participa_prod_teste \
  -e DB_USUARIO=postgres -e DB_SENHA=<sua senha> \
  participa
```

Em qualquer um dos dois, apontar para um banco **vazio**: as migrações do Flyway devem rodar
do zero (sem `db/dev`, por isso sem os dados de exemplo) e o login deve funcionar depois de
cadastrar um usuário novo.
