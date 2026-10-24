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

As tabelas são criadas automaticamente pelo Hibernate na primeira inicialização. A configuração `ddl-auto=update` mantém os registros nas próximas execuções e é adequada ao escopo acadêmico. Os exemplos são fictícios e inseridos somente quando a matrícula ou o código de voo ainda não existem. Reiniciar não duplica esses registros nem sobrescreve os existentes. Para usar um banco sem exemplos, defina `DADOS_EXEMPLO=false` antes da primeira execução.

## Integração com o banco

```text
Formulário Thymeleaf -> AviaoController -> FrotaService -> AviaoRepository -> PostgreSQL
```

| Tabela | Conteúdo |
|---|---|
| `avioes` | ID gerado pelo banco, matrícula única, modelo, fabricante, capacidade, autonomia, status e próxima manutenção |
| `voos` | ID gerado pelo banco, código único, origem, destino, horário, status e `aviao_id` |

Cada voo pertence a uma aeronave (`@ManyToOne`); uma aeronave pode aparecer em vários voos. O dashboard consulta o banco para montar as listas e contar aeronaves por status. A agenda também vem do PostgreSQL, com horários fictícios.

O cadastro valida campos obrigatórios, números positivos, status permitido, formato da manutenção e matrícula duplicada. A matrícula é normalizada para maiúsculas. Os erros aparecem no formulário sem salvar registros inválidos. Uma aeronave inexistente retorna HTTP 404.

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

O comando `verify` executa os testes de páginas, cadastro no repositório, validação, matrícula duplicada, erro 404 e inicialização sem duplicações. Os testes automatizados usam H2 no modo PostgreSQL em um perfil isolado (`test`); não acessam o banco de desenvolvimento. A aplicação normal utiliza PostgreSQL. Para executar o JAR, mantenha as variáveis de conexão configuradas no mesmo terminal.

## Rotas principais

| Método | Rota | Função |
|---|---|---|
| GET | `/` | Área pública com a frota e os próximos voos |
| GET | `/avioes` | Listagem dinâmica das aeronaves |
| GET | `/avioes/novo` | Formulário de cadastro |
| POST | `/avioes` | Valida e salva a nova aeronave no PostgreSQL |
| GET | `/avioes/{id}` | Detalhes de uma aeronave |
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
| Operador | Recursos de usuário, painel operacional, cadastro de aeronaves e atualização de status |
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
