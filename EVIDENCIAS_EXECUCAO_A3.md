# Evidências definitivas — avaliação A3

## Identificação

- Data/hora local: 02/12/2026, aproximadamente 22:21–22:28 (America/Sao_Paulo).
- Ambiente: Windows; Gradle Wrapper 9.7.1; Java 21.0.13.1; Docker Desktop 29.5.3; container PostgreSQL 17.12.
- Banco de teste: `colaborador_test`, iniciado pelo serviço `postgres` do Compose em `localhost:5432`, com credenciais temporárias para esta execução. O banco foi criado vazio; Flyway aplicou as três migrações. Os registros usados nos cenários manuais foram removidos ao final; o schema e o container do banco permaneceram ativos.
- Commit base: `615353500bddd831b1727a4f53b8391f9ecfe726`. O working tree estava modificado durante a execução; este hash identifica o HEAD de base, não um commit contendo as alterações. Nenhum commit foi criado.

## Suíte automatizada e cobertura

Comando executado: `gradlew.bat clean test jacocoTestReport`.

- Resultado: BUILD SUCCESSFUL.
- JUnit: 76 testes descobertos; 75 aprovados, 0 reprovados, 1 ignorado.
- JaCoCo: instruções 906/981 = 92,35%; ramos 12/14 = 85,71%. A meta de 80% foi atingida em ambas as métricas.
- Flyway: V1 `create colaborador tables`, V2 `regras zero e negativos` e V3 `matricula obrigatoria unica` aplicadas com sucesso; histórico verificado no PostgreSQL e todas marcadas como sucesso.
- O teste de atualização com matrícula de outro colaborador passou após executar o cenário sem a transação externa de rollback do framework de testes; ambas as matrículas foram removidas no cleanup do teste.

## Cenários solicitados

| Cenário | Esperado | Observado | Situação |
|---|---|---|---|
| CT009 — persistência após reinício | Registro segue disponível após reiniciar a aplicação | Colaborador de ID 68 persistido; container Java parado; novo container iniciou e `GET /v1/colaborador/68` retornou 200 com a matrícula; consulta individual também retornou 200 e salário final 4500,00. | Aprovado |
| CT017 — folha consolidada | Total de R$ 23.933,00 com o cenário original | Três cadastros retornaram 201; `GET /v1/folha-de-pagamento` retornou total `23933.00`. O teste unitário dos totais também passou. | Aprovado |
| CT018 — quantidade produzida ausente | Adicional zero | Cadastro retornou 201; folha individual retornou 200, adicional `0.00`, salário final `2000.00`. O teste de integração CT018 passou na suíte. | Aprovado |
| CT033 — valor por unidade ausente | Adicional zero | Cadastro retornou 201; folha individual retornou 200, adicional `0.00`, salário final `2000.00`. O teste de integração CT033 passou na suíte. | Aprovado |
| CT020 — base vazia | Lista vazia e total zero | `FolhaDePagamentoCasosTest.folhaSemColaboradoresTemTotalZeroESemItens` passou. | Aprovado |
| CT021 — Swagger | Interface e documentação disponíveis | `GET /swagger-ui/index.html`: 200; `GET /v3/api-docs`: 200; caminho da folha presente no documento OpenAPI. Os testes Swagger também passaram na suíte. | Aprovado |
| CT034 — matrícula ausente | HTTP 400 | Teste JUnit e chamada direta à API retornaram 400. | Aprovado |
| CT035 — matrícula em branco | HTTP 400 | Teste JUnit e chamada direta à API retornaram 400. | Aprovado |
| CT036 — matrícula duplicada | HTTP 400 no mesmo tipo e entre tipos | Testes JUnit e chamadas diretas à API retornaram 400 para ambos os casos. | Aprovado |
| Atualização de matrícula | Rejeitar matrícula de outro colaborador e permitir manter a própria | API retornou 400 para matrícula já usada e 200 ao manter a matrícula própria. Teste JUnit passou. | Aprovado |
| Folha individual e inexistente | Consulta individual 200; colaborador inexistente 404 | Consulta individual retornou 200; ID inexistente retornou 404, tanto no teste JUnit quanto na chamada direta à API. | Aprovado |

## BUG006 — Docker Compose

- `docker compose config --quiet` validou a configuração.
- O serviço Java foi iniciado pelo Compose com porta `8080:8080`; os logs registraram Tomcat na porta 8080.
- A aplicação conectou-se ao PostgreSQL usando `jdbc:postgresql://postgres:5432/colaborador_test`; Flyway validou as três migrações.
- A interface Swagger respondeu via porta publicada do host em `localhost:8080` com HTTP 200.
- PostgreSQL e aplicação Java permaneceram ativos para inspeção local após os cenários.

## Relatórios

- JUnit HTML: `build/reports/tests/test/index.html`.
- JUnit XML: `build/test-results/test/`.
- JaCoCo HTML: `build/reports/jacoco/test/html/index.html`.
- JaCoCo XML: `build/reports/jacoco/test/jacocoTestReport.xml`.

Os resultados acima vêm das execuções JUnit, das respostas HTTP obtidas e das consultas ao PostgreSQL descritas. Não houve alteração de regras salariais nem commit.
