# Backend — Asanuma Odonto

API REST responsável por autenticação, autorização, regras de negócio e persistência relacional.

## Tecnologias

- Java 21 e Spring Boot
- Spring Web, JDBC e Flyway
- MySQL 8.0.19 ou superior
- BCrypt para senhas

## Execução local

Crie o schema `asanumaodonto` e um usuário MySQL que possa executar migrações e operações da aplicação. Na pasta `backend/`:

```bash
export DB_URL='jdbc:mysql://localhost:3306/asanumaodonto?useUnicode=true&characterEncoding=UTF-8&serverTimezone=America/Sao_Paulo'
export DB_USER='asanumaodonto_app'
export DB_PASSWORD='senha-do-banco'
mvn spring-boot:run
```

A API fica em `http://localhost:8080`; a verificação de saúde é `GET /api/health`. O Flyway aplica as migrações no startup.

Em uma base sem usuários e com `DEMO_MODE=false`, o primeiro cadastro público recebe o perfil de administradora; os seguintes são secretárias. Restrinja o acesso ao sistema até concluir esse cadastro. A aplicação escolhe o perfil no servidor e serializa os cadastros iniciais para impedir que duas requisições simultâneas criem administradoras adicionais. Com `DEMO_MODE=true`, a conta de demonstração já existe.

## Configuração

| Variável | Padrão | Descrição |
| --- | --- | --- |
| `PORT` | `8080` | Porta HTTP. |
| `DB_URL` | `jdbc:mysql://localhost:3306/asanumaodonto` | URL JDBC do banco MySQL. |
| `DB_USER` | `asanumaodonto_app` | Usuário do banco. |
| `DB_PASSWORD` | vazio | Senha do banco; configure fora do código. |
| `DEMO_MODE` | `false` | Habilita dados e conta de demonstração. |
| `ALLOWED_ORIGINS` | hosts locais do Vite | Origens CORS permitidas, separadas por vírgula. |
| `COOKIE_SECURE` | `false` | Use `true` com HTTPS. |

## Persistência e migração

O MySQL é o datasource padrão. Migrações versionadas ficam em [`../database/migrations/`](../database/migrations/) e criam tabelas para usuários, configurações, funcionários, especialidades, pacientes, procedimentos, agendamentos e prontuários.

Senhas são protegidas com BCrypt. Sessões usam cookies `HttpOnly` e `SameSite=Strict`. Para produção, use HTTPS, `COOKIE_SECURE=true`, origens CORS explícitas e segredos fornecidos pelo ambiente.

## Perfis e rotas

A API verifica as permissões no servidor. Os perfis podem ser administrados pela administradora:

| Perfil | Acesso |
| --- | --- |
| Administradora | Dashboard, procedimentos, agenda, pacientes, prontuários, configurações e usuários. |
| Dentista | Agenda, pacientes e prontuários; pode criar e editar pacientes, consultas e prontuários. Para cancelar uma consulta, altera o status; a exclusão permanece restrita. |
| Secretária | Agenda, pacientes e a própria conta. Pode criar e editar pacientes e consultas; não acessa prontuários ou informações financeiras. |

O primeiro cadastro público recebe o perfil de administradora em uma base vazia; os seguintes recebem perfil de secretária. Dentistas são contas criadas pela administradora em **Configurações → Usuários**. Os nomes ativos dessas contas alimentam a lista de dentistas da agenda; a lista não é mantida como dado mockado separado.

| Recurso | Endpoints principais | Acesso |
| --- | --- | --- |
| Autenticação | `POST /auth/login`, `POST /auth/register`, `GET /auth/me`, `POST /auth/logout` | Login e cadastro públicos; o primeiro cadastro é admin se não existir usuário. |
| Configuração pública | `GET /config` | Público; informa se modo demo está habilitado. |
| Dados iniciais | `GET /bootstrap` | Sessão autenticada. |
| Usuários | `/users`, `/users/{id}`, `/users/{id}/unlock` | Administradora. |
| Pacientes | `/patients` | Sessão autenticada; remoção só pela administradora. |
| Procedimentos e configurações | `/procedures`, `/settings` | Administradora. |
| Prontuários | `/records` | Administradora e dentista; remoção só pela administradora. |
| Agendamentos | `/appointments` | Sessão autenticada; remoção não disponível para dentistas. |

Após três senhas incorretas, a conta fica bloqueada por cinco minutos. Administradoras podem desbloquear usuários, ativar ou inativar contas e o backend invalida sessões de contas inativas na próxima requisição autenticada.

## Testes

Execute `mvn test` nesta pasta.
