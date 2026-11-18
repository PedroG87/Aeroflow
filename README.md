# AeroFlow

Sistema acadêmico de gestão de uma frota de aviões com **Spring Boot, Thymeleaf e PostgreSQL**. Reúne área pública, cadastro/login, favoritos, dashboard operacional, cadastro de aeronaves e agenda de voos, com perfis de usuário, operador e administrador. Os registros permanecem salvos após encerrar e reiniciar a aplicação.

## Integrantes

- Nome do integrante 1
- Nome do integrante 2

> Substitua os nomes acima antes de entregar o trabalho.

## Tecnologias

- Java 21
- Spring Boot 4
- Spring Web
- Spring Security e senhas com hash BCrypt
- Thymeleaf
- Spring Data JPA e Hibernate
- PostgreSQL com driver JDBC
- Bean Validation
- HTML, CSS e JavaScript
- Maven

## Executar com PostgreSQL

Pré-requisitos: Java 21 ou superior e um servidor PostgreSQL instalado e em execução. O Maven Wrapper acompanha o projeto e baixa o Maven/dependências na primeira execução.

### 1. Criar o banco

No pgAdmin, abra o Query Tool conectado ao banco `postgres` e execute uma vez:

```sql
CREATE DATABASE aeroflow;
```

O comando também está em `database/criar-banco.sql`. Para executar pelo terminal, se `psql` estiver no PATH:

```powershell
psql -h localhost -U postgres -d postgres -f database/criar-banco.sql
```

### 2. Configurar a conexão

Abra um terminal **na pasta que contém `pom.xml`**. No PowerShell:

```powershell
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "SUA_SENHA_DO_POSTGRESQL"
```

Se a instalação usar outro endereço, porta ou banco, configure também:

```powershell
$env:DB_HOST = "localhost"
$env:DB_PORT = "5432"
$env:DB_NAME = "aeroflow"
```

Em Linux/macOS:

```bash
export DB_USERNAME=postgres
export DB_PASSWORD='SUA_SENHA_DO_POSTGRESQL'
```

Também é possível definir essas variáveis na configuração de execução da IDE. `.env.example` documenta os nomes; **o Spring Boot não lê `.env` automaticamente**. Não coloque senhas reais no código ou Git. `DB_URL` permite substituir a URL JDBC inteira quando necessário.

### 3. Iniciar

Windows PowerShell:

```powershell
./mvnw.cmd spring-boot:run
```

Linux/macOS:

```bash
sh mvnw spring-boot:run
```

Abra [http://localhost:8080](http://localhost:8080). Para encerrar, use `Ctrl+C`.

As tabelas são criadas pelas migrations do Flyway; o Hibernate usa `ddl-auto=validate` e apenas verifica o mapeamento. Os exemplos fictícios são inseridos somente se as tabelas de aeronaves e voos estiverem vazias, sem recriar exemplos editados ou excluídos. Para usar um banco sem exemplos, defina `DADOS_EXEMPLO=false` antes da primeira execução. Se este banco já era usado pela versão anterior, siga a seção **Flyway e banco existente** antes de iniciar.

## Integração com o banco

```text
Formulário Thymeleaf -> AviaoController -> FrotaService -> AviaoRepository -> PostgreSQL
```

| Tabela | Conteúdo |
|---|---|
| `avioes` | ID gerado pelo banco, matrícula única, modelo, fabricante, capacidade, autonomia, status e próxima manutenção |
| `voos` | ID gerado pelo banco, código único, origem, destino, horário, status e `aviao_id` |

Cada voo pertence a uma aeronave (`@ManyToOne`); uma aeronave pode aparecer em vários voos. O dashboard consulta o banco para montar as listas e contar aeronaves por status. A agenda também vem do PostgreSQL, com horários fictícios.

Cadastro e edição validam campos obrigatórios, números positivos, status permitido, formato da manutenção e matrícula duplicada. A edição aceita a matrícula do próprio registro, preserva seu ID e os relacionamentos, e ignora IDs enviados no formulário. Os erros aparecem no formulário sem salvar dados inválidos. Uma aeronave inexistente retorna HTTP 404.

## Flyway e banco existente

As migrations versionadas ficam em `src/main/resources/db/migration`:

- `V1__criar_frota.sql`: aeronaves e voos, incluindo a chave estrangeira.
- `V2__criar_contas_e_favoritos.sql`: usuários, favoritos e seus relacionamentos.

Em um banco novo, basta configurar as credenciais e iniciar. Flyway registra as versões e checksums em `flyway_schema_history`; reiniciar não reaplica migrations concluídas. Os testes também executam essas mesmas migrations, sem depender da criação de tabelas pelo Hibernate.

Para adotar **o banco local que já contém registros da versão anterior**, faça um backup e confirme a `DB_URL` antes. No mesmo PowerShell das credenciais, habilite a adoção somente na primeira execução:

```powershell
$env:SPRING_FLYWAY_BASELINE_ON_MIGRATE = "true"
.\mvnw.cmd spring-boot:run
```

O baseline é registrado na versão `0`, para que V1 e V2 sejam executadas. Seus comandos `CREATE TABLE IF NOT EXISTS` preservam as tabelas e os registros existentes. Depois da inicialização bem-sucedida e de encerrar a aplicação, remova a variável antes da próxima execução:

```powershell
Remove-Item Env:SPRING_FLYWAY_BASELINE_ON_MIGRATE
```

O opt-in vem desativado por segurança: não autorize a adoção automática em um banco desconhecido. Se o banco hospedado já tiver a estrutura antiga, use o mesmo opt-in temporariamente no painel do Render e remova-o após concluir a implantação.

Não edite uma migration já aplicada nem apague o histórico. Novas alterações devem receber V3, V4 etc. Não há rollback automático destrutivo e `clean` está desabilitado: em caso de falha, interrompa a implantação, mantenha os dados, corrija por uma nova migration compatível ou restaure um backup previamente validado. Se uma tabela legada não corresponder às entidades, o Hibernate interromperá a inicialização em vez de tentar recriá-la.

## Edição e exclusão de aeronaves

Operador e administrador podem abrir os detalhes e escolher **Editar aeronave** ou **Excluir aeronave**. A edição reutiliza o formulário de cadastro preenchido. A exclusão possui uma página de confirmação e só acontece por POST com CSRF; abrir o link não apaga dados.

A regra no `FrotaService` bloqueia a exclusão quando existem voos ou favoritos vinculados, preservando esses registros. A aplicação mostra o motivo, e as chaves estrangeiras protegem também contra vínculos criados simultaneamente. Os novos caminhos continuam bloqueados para visitante e usuário comum.

## Conferir a persistência

1. Cadastre uma aeronave em `/avioes/novo`.
2. Confira a nova aeronave na listagem e nos detalhes.
3. Encerre o Spring Boot e inicie novamente usando o mesmo banco.
4. Confira que a aeronave permanece na listagem.

Para inspecionar no pgAdmin, conectado ao banco `aeroflow`:

```sql
SELECT id, matricula, modelo, status FROM avioes ORDER BY id;

SELECT v.codigo, v.origem, v.destino, a.matricula
FROM voos v
JOIN avioes a ON a.id = v.aviao_id
ORDER BY v.horario;
```

## Testes e pacote executável

```powershell
./mvnw.cmd clean verify
java -jar target/aeroflow-0.0.1-SNAPSHOT.jar
```

O comando `verify` executa os testes de páginas, CRUD de aeronaves, validação, matrícula duplicada, confirmação/bloqueio da exclusão, permissões, CSRF, preservação dos vínculos e migrations (banco novo, reinicialização, adoção explícita de legado e checksums). Os testes automatizados usam H2 no modo PostgreSQL em um perfil isolado (`test`); não acessam o banco de desenvolvimento. A aplicação normal utiliza PostgreSQL. Para executar o JAR, mantenha as variáveis de conexão configuradas no mesmo terminal.

## Rotas principais

| Método | Rota | Função |
|---|---|---|
| GET | `/` | Área pública com a frota e os próximos voos |
| GET | `/avioes` | Listagem dinâmica das aeronaves |
| GET | `/avioes/novo` | Formulário de cadastro |
| POST | `/avioes` | Valida e salva a nova aeronave no PostgreSQL |
| GET | `/avioes/{id}` | Detalhes de uma aeronave |
| GET/POST | `/avioes/{id}/editar` | Formulário preenchido e atualização validada |
| GET | `/avioes/{id}/excluir` | Confirmação da exclusão, sem apagar dados |
| POST | `/avioes/{id}/excluir` | Exclui somente quando não há vínculos |
| GET | `/voos` | Agenda de voos cadastrados no banco |

## Recursos do Thymeleaf

O projeto utiliza `th:text`, `th:each`, `th:href`, `th:action`, `th:object`, `th:field` e fragmentos reutilizáveis. O Java envia às páginas os dados consultados no PostgreSQL.

## Estrutura

```text
src/main/java/br/com/aeroflow/
├── config/
├── controller/
├── model/
├── repository/
├── service/
└── AeroFlowApplication.java

src/main/resources/
├── templates/
└── static/
    ├── css/
    └── js/
```

## Problemas comuns

- **Connection refused:** confira se o PostgreSQL está em execução e se `DB_HOST` e `DB_PORT` correspondem à instalação.
- **Password authentication failed:** confira `DB_USERNAME` e `DB_PASSWORD` no terminal/IDE que inicia o Spring Boot.
- **Database aeroflow does not exist:** crie o banco antes de iniciar a aplicação.
- **Permission denied for schema public:** use o usuário proprietário do banco ou peça ao administrador acesso ao schema.

Referência: [documentação oficial de bancos SQL no Spring Boot](https://docs.spring.io/spring-boot/4.0/reference/data/sql.html).

## Área pública, login e perfis

O site permite consultar a página inicial, a frota, os detalhes e a agenda sem login. A interação exige uma conta. Cadastro e login usam o mesmo PostgreSQL já configurado para aeronaves e voos.

| Perfil | Permissões |
|---|---|
| Visitante | Consultar conteúdo público e acessar login/cadastro |
| Usuário | Consultar conteúdo, adicionar/remover seus favoritos e ver sua conta |
| Operador | Recursos de usuário, painel operacional, cadastro/edição de aeronaves, exclusão sem vínculos e atualização de status |
| Administrador | Recursos de operador, listagem de contas e alteração de perfis |

O cadastro público sempre cria um usuário comum. Somente um administrador promove uma conta a operador ou administrador. O usuário não escolhe o próprio perfil; o administrador também não pode remover o próprio acesso administrativo.

### Primeiro administrador

Não existe senha administrativa padrão. No mesmo PowerShell em que configurou o banco, defina uma senha própria de 8 a 64 caracteres e inicie o projeto:

```powershell
$env:AEROFLOW_ADMIN_EMAIL = "admin@aeroflow.local"
$env:AEROFLOW_ADMIN_SENHA = "ESCOLHA_UMA_SENHA_FORTE"
.\mvnw.cmd spring-boot:run
```

Essas variáveis são independentes de `DB_USERNAME` e `DB_PASSWORD`: as primeiras criam uma conta do site; as últimas conectam ao PostgreSQL. A conta inicial só é criada se ainda não houver um administrador e o e-mail estiver livre. O e-mail/senha de bootstrap não alteram contas existentes e não são mostrados no site. Depois, entre em `/login`, abra **Usuários e perfis** e promova as contas necessárias. Remova a variável `AEROFLOW_ADMIN_SENHA` do ambiente após criar a conta; o login continuará disponível pelo registro persistido no banco.

Se usa a instalação local deste computador, a URL já identificada é `jdbc:postgresql://localhost:2508/aeroflow`; mantenha seu `DB_URL` no terminal. As propriedades de conexão existentes foram preservadas.

### Novas rotas

| Método | Rota | Acesso |
|---|---|---|
| GET/POST | `/cadastro` | Cadastro público de usuário comum |
| GET/POST | `/login` | Autenticação por e-mail e senha |
| POST | `/logout` | Encerrar sessão |
| GET | `/minha-conta` | Conta e favoritos do usuário conectado |
| POST | `/favoritos/{aviaoId}/adicionar` | Favoritar aeronave |
| POST | `/favoritos/{aviaoId}/remover` | Remover dos próprios favoritos |
| GET | `/operacao` | Painel de operador/administrador |
| POST | `/avioes/{id}/status` | Operador/administrador |
| GET | `/admin/usuarios` | Administrador |
| POST | `/admin/usuarios/{id}/perfil` | Administrador |

O dashboard operacional antes disponível em `/` agora fica em `/operacao`. A raiz `/` passou a ser a página pública.

### Persistência e proteção

São adicionadas as tabelas `usuarios` e `favoritos`; `avioes` e `voos` continuam com o mesmo mapeamento. Favoritos pertencem ao usuário autenticado, sem aceitar um ID de usuário pelo formulário. Senhas do site são armazenadas como hash BCrypt. Os formulários incluem proteção CSRF, e as permissões são verificadas nas rotas do backend. Uma alteração de perfil passa a valer na próxima requisição, inclusive para sessões já abertas.

Referências: [autorização no Spring Security](https://docs.spring.io/spring-security/reference/servlet/authorization/authorize-http-requests.html) e [proteção CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html).

## Docker e publicação no Render

O AeroFlow continua sendo um monólito: o mesmo JAR serve o backend, os templates Thymeleaf, o CSS e o JavaScript. O PostgreSQL é um serviço separado; não é copiado para a imagem nem enviado pelo Git.

### Construir a imagem

Com Docker instalado e em execução, abra o terminal na pasta do `pom.xml`:

```powershell
docker build -t aeroflow:local .
```

O Dockerfile usa Java 21, executa os testes com H2 isolado e copia apenas o JAR para a imagem final, que roda sem usuário root. O `.dockerignore` limita o contexto aos arquivos necessários e exclui credenciais, backups e logs. Nenhuma senha é necessária durante a construção.

Para executar localmente, configure `DB_URL`, `DB_USERNAME` e `DB_PASSWORD` no terminal e repasse-as sem colocar a senha no comando:

```powershell
docker run --rm --name aeroflow -p 127.0.0.1:8080:8080 -e PORT=8080 -e DB_URL -e DB_USERNAME -e DB_PASSWORD aeroflow:local
```

A `DB_URL` precisa ser acessível de dentro do container: `localhost` dentro dele não é o seu computador. No Docker Desktop, um PostgreSQL do computador pode ser acessado por `host.docker.internal`, na porta configurada, desde que o banco permita essa origem. Não amplie regras de acesso ao banco indiscriminadamente.

O perfil `render` não é ativado automaticamente no Docker local: ele exige HTTPS para o cookie de sessão. A execução normal com Maven e a conexão local existentes continuam disponíveis.

### Configurar o Render

1. Envie o código, o `Dockerfile` e o `.dockerignore` ao repositório Git, sem arquivos de credenciais.
2. No Render, crie ou selecione um PostgreSQL e um **Web Service** conectado ao repositório. Use a mesma região para ambos.
3. No Web Service, escolha **Language: Docker**, **Dockerfile Path: ./Dockerfile** e o diretório que contém o `pom.xml` como raiz do projeto. Não substitua o comando de inicialização do Dockerfile. Configure o **Health Check Path** como `/`, que também consulta os dados da aplicação.
4. Cadastre as variáveis abaixo no painel do serviço, não em arquivos versionados:

| Variável | Valor |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `render` |
| `DB_URL` | `jdbc:postgresql://HOST_INTERNO:5432/NOME_DO_BANCO?sslmode=require` |
| `DB_USERNAME` | Usuário fornecido pelo PostgreSQL hospedado |
| `DB_PASSWORD` | Senha fornecida pelo PostgreSQL hospedado |
| `AEROFLOW_ADMIN_EMAIL` | E-mail escolhido para o primeiro administrador |
| `AEROFLOW_ADMIN_SENHA` | Senha própria para criar o primeiro administrador |

Substitua `HOST_INTERNO` e `NOME_DO_BANCO` pelos dados do Render. Não cole diretamente uma URL que começa com `postgresql://`: o driver Java espera o formato JDBC mostrado na tabela, com usuário e senha nas variáveis separadas. Após criar o administrador, remova `AEROFLOW_ADMIN_SENHA` do painel; isso não apaga a conta persistida.

O Render fornece `PORT` automaticamente. A aplicação respeita esse valor e mantém `8080` como padrão local. No perfil `render`, os cookies são exclusivos para HTTPS e os cabeçalhos do proxy são reconhecidos. Os registros do PostgreSQL do computador não são transferidos automaticamente para o banco hospedado.

Os arquivos de implantação não criam recursos no Render nem fazem push automaticamente. O projeto já inclui Flyway e o CRUD de aeronaves; banco e variáveis da hospedagem ainda precisam ser configurados no painel.

Referências: [Docker no Render](https://render.com/docs/docker), [portas e serviços web](https://render.com/docs/web-services), [PostgreSQL no Render](https://render.com/docs/postgresql-creating-connecting) e [health checks](https://render.com/docs/health-checks).
