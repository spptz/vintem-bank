# Vintém Bank

> Cada vintém conta.

Banco digital fictício, com cadastro, depósito simulado, transferência entre contas e extrato. O foco do projeto é a consistência do dinheiro: nenhuma operação fica pela metade, nenhum saldo fica negativo e nenhum centavo some.

**Status:** em desenvolvimento

> **Aviso:** projeto pessoal, feito para estudo. Não é uma instituição financeira, não movimenta dinheiro real e usa apenas dados falsos. Não cadastre dados pessoais verdadeiros.

## Tecnologias

| Camada | Tecnologias |
|---|---|
| Back-end | Java 25 (LTS), Spring Boot, Spring Data JPA, Spring Security (JWT), Flyway |
| Front-end | React, TypeScript, Vite, React Router |
| Banco de dados | MySQL |
| Testes | JUnit, Mockito, Testcontainers |
| Ambiente e documentação | Docker Compose, Swagger/OpenAPI |

## Funcionalidades

### Primeira versão

- [x] Cadastro de usuário, com conta criada automaticamente
- [x] Login com JWT (por e-mail ou CPF)
- [ ] Consulta de saldo
- [ ] Depósito simulado
- [ ] Transferência entre contas
- [ ] Extrato com filtro por período e paginação

### Próximas versões

- [ ] Pix simulado, com chave
- [ ] Limite diário de transferência
- [ ] Estorno
- [ ] Cartão virtual
- [ ] Gráfico de gastos
- [ ] Painel de administração

## Decisões técnicas

- **Dinheiro sem `double`:** os valores usam `BigDecimal` no Java e `DECIMAL(19,2)` no MySQL, para evitar erros de arredondamento.
- **Transferência atômica:** débito, crédito e registro acontecem na mesma transação do banco. Se uma parte falha, tudo é desfeito.
- **Controle de concorrência:** as duas contas são travadas antes da operação, sempre na mesma ordem, para proteger o saldo e reduzir o risco de deadlock.
- **Idempotência:** cada operação leva uma chave única. Repetir a mesma requisição não cobra duas vezes.
- **Histórico imutável:** transações e lançamentos nunca são editados nem apagados.
- **Conta de origem segura:** ela vem sempre do usuário autenticado, nunca do corpo da requisição.
- **JWT sem dados pessoais:** o token leva só o id do usuário e vale 30 minutos. O conteúdo de um JWT pode ser lido por qualquer um; a assinatura só impede que seja alterado.
- **Login sem revelar cadastros:** e-mail/CPF inexistente e senha errada dão a mesma resposta, no mesmo tempo.
- **Número de conta com dígito verificador:** seis dígitos aleatórios e um dígito calculado por módulo 11 (ex.: `482913-1`), que pega erros de digitação.
- **Erros padronizados:** todas as respostas de erro seguem o formato `ProblemDetail` (RFC 9457), com mensagens em português.

## Modelo de dados

```mermaid
erDiagram
    USUARIO ||--|| CONTA : possui
    CONTA ||--o{ LANCAMENTO : registra
    TRANSACAO ||--|{ LANCAMENTO : gera

    USUARIO {
        bigint id PK
        varchar nome
        varchar cpf UK
        varchar email UK
        varchar senha_hash
        datetime criado_em
    }
    CONTA {
        bigint id PK
        bigint usuario_id FK
        varchar numero UK
        decimal saldo
        varchar status
    }
    TRANSACAO {
        bigint id PK
        varchar tipo
        decimal valor
        bigint conta_origem_id FK
        bigint conta_destino_id FK
        datetime data_hora
        varchar chave_idempotencia UK
    }
    LANCAMENTO {
        bigint id PK
        bigint transacao_id FK
        bigint conta_id FK
        varchar tipo
        decimal valor
        decimal saldo_apos
        datetime data_hora
    }
```

Uma transferência gera uma transação e dois lançamentos: um débito na origem e um crédito no destino.

## API

Documentação interativa (Swagger): `http://localhost:8080/swagger-ui.html`

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/auth/cadastro` | Cria o usuário e a conta, e devolve o token ✅ |
| `POST` | `/auth/login` | Autentica por e-mail ou CPF e devolve o token ✅ |
| `GET` | `/conta` | Mostra os dados e o saldo da conta |
| `POST` | `/depositos` | Faz um depósito simulado |
| `POST` | `/transferencias` | Transfere para outra conta |
| `GET` | `/extrato` | Lista os lançamentos, com filtro por período |

## Estrutura planejada

```text
vintem-bank/
├── backend/             API em Java com Spring Boot
├── frontend/            Interface em React com TypeScript
├── docker-compose.yml   MySQL para desenvolvimento
└── README.md
```

## Como rodar

### Pré-requisitos

- Java 21
- Docker Desktop (com a virtualização ligada na BIOS)
- Não precisa instalar o Maven: o projeto usa o Maven Wrapper (`mvnw`), que baixa a versão certa sozinho.

### Passo a passo

1. Copie o arquivo de variáveis e troque as senhas e o `JWT_SECRET`:

   ```bash
   cp .env.example .env
   ```

   Para gerar um `JWT_SECRET` aleatório (Git Bash): `openssl rand -base64 48`

2. Suba o MySQL:

   ```bash
   docker compose up -d
   ```

3. Rode a API (na pasta `backend`):

   ```bash
   cd backend
   ./mvnw spring-boot:run      # no Windows (PowerShell/CMD): .\mvnw.cmd spring-boot:run
   ```

   Ao subir, o Flyway cria as tabelas automaticamente. A API fica em `http://localhost:8080` e o Swagger em `http://localhost:8080/swagger-ui.html`.

### Testes

```bash
cd backend
./mvnw test
```

Os testes usam Testcontainers: cada execução sobe um MySQL descartável no Docker. Sem Docker, eles são pulados.

## Etapas

- [x] Estrutura do projeto, Docker Compose e migrations
- [x] Cadastro, login e JWT
- [ ] Depósito e saldo
- [ ] Transferência, com testes de concorrência
- [ ] Extrato
- [ ] Front-end: login e tela inicial
- [ ] Front-end: extrato e transferência
- [ ] Deploy

## Autor

Feito por **Lucas Erick**, estudante de Engenharia de Software na PUC Minas.
