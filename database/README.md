# Banco de dados — Asanuma Odonto

Este diretório reúne o schema aplicado pela API, modelagens e materiais SQL legados.

## Conteúdo

| Caminho | Descrição |
| --- | --- |
| `migrations/V1__create_relational_schema.sql` | Migração Flyway do schema relacional. |
| `modelagens/modelagemV1.pdf` | Modelagem acadêmica inicial usada como referência. |
| `modelagens/modelagemRelacionalV2.pdf` | Diagrama relacional alinhado às tabelas atuais do backend. |
| `modelagens/modelagemRelacionalV2.png` | Prévia do diagrama V2. |
| `modelagens/modelagemRelacionalV2.dot` | Fonte Graphviz do diagrama. |
| `scripts/clinica_odonto.sql` | Script MySQL do modelo inicial; não é aplicado pelo backend. |

## Banco da aplicação

O backend usa MySQL e Flyway. Antes de iniciar, crie o schema e usuário MySQL; as migrações em `migrations/` criam e versionam as tabelas relacionais. O banco contém usuários e credenciais, configurações, funcionários/dentistas, especialidades, pacientes, procedimentos, agendamentos e prontuários, com chaves estrangeiras e índices.

A migração V1 inclui convênio do paciente, relações entre consulta, paciente, procedimento e dentista, restrições de valores/duração e campos de bloqueio de login. A modelagem V2 descreve esse schema.

## SQL legado

`clinica_odonto.sql` descreve o modelo inicial, não o schema da API. Ele contém uma divergência entre `clinica_odonto` e `clinia_odonto`; não o use para preparar o banco atual.
