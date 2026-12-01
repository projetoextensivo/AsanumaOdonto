# Asanuma Odonto

Sistema web acadêmico para apoiar a gestão de uma clínica odontológica. A aplicação reúne agenda, pacientes, procedimentos, prontuários e rotinas administrativas em uma interface única.

## Funcionalidades

- Autenticação por sessão, com senhas armazenadas por BCrypt.
- Primeiro cadastro administrativo automático em banco sem usuários; cadastros seguintes recebem perfil de secretária.
- Perfis de administradora, dentista e secretária, com permissões aplicadas pela API.
- Gerenciamento de contas, status ativo/inativo, bloqueio por tentativas e desbloqueio administrativo.
- Cadastro de pacientes, procedimentos, agendamentos e prontuários.
- Controle de acesso aplicado no backend conforme o perfil.
- Persistência em tabelas relacionais MySQL, gerenciadas pelo Flyway.
- Modo opcional de demonstração com dados fictícios.

## Tecnologias

| Camada | Tecnologias |
| --- | --- |
| Frontend | React 19, JavaScript, Vite, Axios |
| Backend | Java 21, Spring Boot, JDBC, Flyway |
| Banco | MySQL 8.0.19 ou superior |
| Testes | JUnit, Spring Boot Test, MockMvc e Playwright |

## Estrutura

```text
AsanumaOdonto/
├── backend/       # API Spring Boot e recursos da aplicação
├── database/      # Migrações, scripts e modelagens
├── frontend/      # Aplicação React/Vite
└── README.md
```

## Pré-requisitos

- JDK 21
- Maven 3.9 ou superior
- MySQL 8.0.19 ou superior
- Node.js 22.13 ou superior e npm

## Executar localmente

Crie o schema `asanumaodonto` e um usuário MySQL com permissões para executar as migrações Flyway. Configure as variáveis do banco e inicie o backend:

```bash
cd backend
export DB_URL='jdbc:mysql://localhost:3306/asanumaodonto?useUnicode=true&characterEncoding=UTF-8&serverTimezone=America/Sao_Paulo'
export DB_USER='asanumaodonto_app'
export DB_PASSWORD='senha-do-banco'
mvn spring-boot:run
```

Em outra janela:

```bash
cd frontend
npm ci
npm run dev
```

Acesse `http://localhost:5173`. O Vite encaminha as chamadas `/api` ao backend em `http://localhost:8080`.

Em uma base vazia com `DEMO_MODE=false`, o primeiro cadastro público será administradora. Os próximos serão secretárias. Restrinja o acesso à aplicação até concluir esse primeiro cadastro. O perfil enviado pelo navegador não consegue conceder privilégios. Quando `DEMO_MODE=true`, uma conta administrativa de demonstração já existe, portanto os novos cadastros serão secretárias.

## Banco e migração de dados

O Flyway aplica automaticamente as migrações versionadas de [`database/migrations/`](database/migrations/) ao iniciar o backend. O MySQL deve estar criado e acessível; o Flyway cria as tabelas e registra cada versão aplicada.


## Variáveis principais

| Variável | Padrão | Finalidade |
| --- | --- | --- |
| `DB_URL` | JDBC MySQL local | URL do banco ativo. |
| `DB_USER` | `asanumaodonto_app` | Usuário do MySQL. |
| `DB_PASSWORD` | vazio | Senha do MySQL; configure no ambiente. |
| `DEMO_MODE` | `false` | Carrega dados e conta fictícios quando `true`. |
| `PORT` | `8080` | Porta HTTP da API. |
| `ALLOWED_ORIGINS` | hosts locais do Vite | Origens permitidas para CORS. |
| `COOKIE_SECURE` | `false` | Ative quando a aplicação estiver publicada com HTTPS. |

## Documentação complementar

- [Backend](backend/README.md)
- [Frontend](frontend/README.md)
- [Banco de dados](database/README.md)

## Testes

Na pasta `backend/`, execute `mvn test`. Na pasta `frontend/`, use os scripts documentados em `frontend/package.json`.
