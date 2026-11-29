# Codetickets

Projeto de estudo para aprender **Spring Batch** com Spring Boot 4, Java 21 e PostgreSQL. A aplicação lê um CSV de ingressos, valida e normaliza os registros, calcula a taxa administrativa conforme o tipo de ingresso, salva os dados válidos no banco e depois arquiva o arquivo processado.

## Pré-requisitos

- JDK 21
- Docker com Docker Compose (ou um PostgreSQL 16 local)
- Não é necessário instalar Maven: o projeto inclui o Maven Wrapper (`mvnw` / `mvnw.cmd`)

## 1. Configurar o ambiente

Copie o arquivo de exemplo e ajuste os valores conforme sua necessidade:

```bash
cp .env.example .env
```

No Windows (PowerShell):

```powershell
Copy-Item .env.example .env
```

Variáveis usadas:

| Variável | Descrição |
| --- | --- |
| `POSTGRES_USER` | Usuário do banco criado pelo Docker |
| `POSTGRES_PASSWORD` | Senha do banco criada pelo Docker |
| `POSTGRES_DB` | Nome do banco (padrão: `postgres`) |
| `SPRING_DATASOURCE_URL` | JDBC da aplicação (padrão: `jdbc:postgresql://localhost:9518/postgres`) |
| `SPRING_DATASOURCE_USERNAME` | Usuário usado pela aplicação |
| `SPRING_DATASOURCE_PASSWORD` | Senha usada pela aplicação |

Os valores de `SPRING_DATASOURCE_*` devem corresponder ao `POSTGRES_*`. O arquivo `.env` é carregado automaticamente pela aplicação e não deve ser versionado.

## 2. Preparar o CSV de entrada

Crie a pasta `files/` na raiz do projeto e coloque o arquivo `dados.csv` nela. Já existe um exemplo em `imported-files/dados.csv` que pode ser copiado:

```powershell
New-Item -ItemType Directory -Force files | Out-Null
Copy-Item imported-files\dados.csv files\dados.csv
```

Formato esperado (delimitador `;`, primeira linha ignorada, linhas que começam com `--` tratadas como comentário):

```csv
123.456.789-00;João Silva;1985-04-23;Roberto Carlos;2024-09-15;Pista;120.50
987.654.321-00;Maria Oliveira;1992-08-15;Anitta;2024-12-20;Camarote;250.00
```

Colunas, nesta ordem: `cpf;cliente;dataNascimento;evento;dataEvento;tipoIngresso;valorIngresso`. Datas no formato `yyyy-MM-dd`. Tipos de ingresso aceitos (sem distinção de maiúsculas): `pista`, `pista premium`, `arquibancada`, `camarote` e `VIP`.

Após a importação, todos os `.csv` de `files/` são movidos para `imported-files/`. Para processar novamente, coloque o arquivo de volta em `files/`.

## 3. Subir o PostgreSQL

```bash
docker compose up -d
```

O container `pgcode` usa PostgreSQL 16 e expõe a porta **9518**, com volume persistente `pgcode-data`. Para derrubar: `docker compose down`.

Se preferir usar um PostgreSQL já existente, ajuste `SPRING_DATASOURCE_URL` no `.env` para a URL correspondente.

## 4. Executar a aplicação

```powershell
.\mvnw.cmd spring-boot:run
```

Em Linux/macOS:

```bash
./mvnw spring-boot:run
```

Alternativamente, gere e execute o JAR:

```powershell
.\mvnw.cmd clean package
java -jar target/codetickets-0.0.1-SNAPSHOT.jar
```

Na inicialização, o Hibernate cria a tabela `importacao` (`ddl-auto: update`) e o Spring Batch cria suas tabelas de metadados (`initialize-schema: always`). O job **não** dispara automaticamente (`spring.batch.job.enabled: false`).

## 5. Disparar a importação

Com a aplicação rodando, acesse:

```
GET http://localhost:8080/importar-arquivo
```

Exemplo com `curl`:

```bash
curl "http://localhost:8080/importar-arquivo"
```

Exemplo em PowerShell:

```powershell
Invoke-RestMethod "http://localhost:8080/importar-arquivo"
```

O parâmetro `requestId` é opcional e deve ser um UUID. Se omitido, um UUID é gerado automaticamente:

```
GET http://localhost:8080/importar-arquivo?requestId=11111111-1111-1111-1111-111111111111
```

A resposta traz os dados da execução, por exemplo:

```json
{
  "executionId": 1,
  "jobName": "geracao-tickets",
  "status": "COMPLETED",
  "requestId": "4f2a1c4e-...",
  "inicio": "2026-11-29T10:15:30",
  "fim": "2026-11-29T10:15:31",
  "lidos": 5,
  "gravados": 5,
  "filtrados": 0
}
```

Use um `requestId` novo a cada execução: repetir um identificador já concluído gera erro de instância de job já finalizada.

## 6. Testes

```powershell
.\mvnw.cmd test
```

O teste de carregamento de contexto (`CodeticketsApplicationTests`) sobe a aplicação completa, portanto o PostgreSQL precisa estar disponível e configurado.

## Como funciona

1. `passo-inicial` lê `files/dados.csv` em chunks de 200 registros.
2. `ImportacaoProcessor` normaliza os campos, rejeita registros inválidos (contabilizados como filtrados) e calcula a taxa: VIP = 130, Camarote = 80, demais tipos = 50.
3. `ImportacaoService.salvarValidos` grava no banco, ignorando duplicados por CPF + evento + data + tipo de ingresso.
4. `mover-arquivo` move os CSVs processados para `imported-files/`.
5. Os logs informam a quantidade de registros lidos, gravados e filtrados.
