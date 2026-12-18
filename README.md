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
- [x] Limite de tentativas de login: 5 senhas erradas bloqueiam por 15 minutos
- [x] Consulta de saldo
- [x] Depósito simulado (até R$ 10.000,00 por vez)
- [x] Transferência entre contas, com confirmação do destinatário e limite noturno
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
- **Controle de concorrência:** as duas contas são travadas (`SELECT ... FOR UPDATE`) antes da operação, sempre em ordem crescente de id. Assim, transferências simultâneas na mesma conta passam uma de cada vez, e "Maria → João" ao mesmo tempo que "João → Maria" não gera deadlock. Os testes disparam 30 transferências simultâneas com saldo para só 10 (exatamente 10 passam, o saldo não fica negativo e a soma das contas não muda) e 40 idas e voltas ao mesmo tempo (nenhum erro). Tirando a ordenação de propósito, o teste de ida e volta falha com deadlock.
- **Atomicidade testada de verdade:** um teste faz o banco falhar de propósito ao gravar o crédito, depois do débito já feito. Nada sobra: nem débito, nem transação, nem lançamento.
- **Limite noturno:** das 20h às 6h (horário de Brasília), a soma das transferências enviadas na mesma noite é limitada a R$ 10.000,00. Somar, e não limitar cada transferência, é o que protege de fato (várias transferências de R$ 9.999,99 contornariam um teto por operação). A hora vem de um `Clock` injetável, então os testes simulam 23h ou 2h da manhã a qualquer hora do dia.
- **Confirmação do destinatário:** antes de transferir, `GET /contas/{numero}` mostra nome, CPF mascarado, instituição, agência e conta, como a tela do Pix. Contas que não podem receber não têm os dados expostos.
- **Comprovante sem saldo:** como num banco de verdade, o comprovante mostra os dados das duas partes, mas não o saldo de ninguém, porque é feito para ser compartilhado.
- **Idempotência:** cada operação leva uma chave única no cabeçalho `Idempotency-Key` (o padrão usado por Stripe e Adyen). Repetir a requisição devolve o comprovante original, com o cabeçalho `Idempotent-Replayed: true`, sem cobrar de novo; a mesma chave com outros dados devolve 409. Repetições simultâneas também são seguras: a conta fica travada e a segunda espera a primeira.
- **Histórico imutável:** transações e lançamentos nunca são editados nem apagados. As entidades usam `@Immutable` e os repositórios deles só têm `save` e `find`: código que tente apagar um lançamento nem compila.
- **Status da conta:** conta `BLOQUEADA` faz login e consulta, mas não movimenta dinheiro; conta `ENCERRADA` não faz login.
- **400 × 422:** 400 quando a requisição está malformada (valor negativo, 3 casas decimais, cabeçalho faltando); 422 quando ela está correta, mas uma regra de negócio impede (valor acima do teto, conta bloqueada).
- **Conta de origem segura:** ela vem sempre do usuário autenticado, nunca do corpo da requisição.
- **JWT sem dados pessoais:** o token leva só o id do usuário e vale 10 minutos. O conteúdo de um JWT pode ser lido por qualquer um; a assinatura só impede que seja alterado.
- **Login sem revelar cadastros:** e-mail/CPF inexistente e senha errada dão a mesma resposta, no mesmo tempo.
- **Limite de tentativas de login:** 5 senhas erradas seguidas bloqueiam o login por 15 minutos (HTTP 429 com `Retry-After`). O contador é do usuário, então erros pelo e-mail e pelo CPF somam juntos. A linha do usuário é travada durante o login (`SELECT ... FOR UPDATE`), para que tentativas simultâneas não escapem do limite; há um teste que dispara 20 senhas ao mesmo tempo. Ressalva consciente: quem souber o e-mail de alguém pode bloquear o login dessa pessoa por 15 minutos. Bancos reais combinam isso com limite por IP e verificação extra.
- **Token não criptografado (sem JWE):** o JWT carrega só o id do usuário e trafega por HTTPS, então criptografá-lo protegeria pouco. O risco real é o roubo do token inteiro, reduzido pela validade curta (10 minutos) e, na etapa 6, pela escolha de onde o front guarda o token.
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
        int falhas_login
        datetime bloqueado_ate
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
| `POST` | `/auth/login` | Autentica por e-mail ou CPF e devolve o token; bloqueia após 5 erros ✅ |
| `GET` | `/conta` | Mostra o número, o saldo e o status da conta ✅ |
| `POST` | `/depositos` | Faz um depósito simulado (exige `Idempotency-Key`) ✅ |
| `GET` | `/contas/{numero}` | Mostra quem vai receber, antes de confirmar ✅ |
| `POST` | `/transferencias` | Transfere para outra conta (exige `Idempotency-Key`) ✅ |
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
- [x] Limite de tentativas de login (etapa 2.1)
- [x] Depósito e saldo
- [x] Transferência, com testes de concorrência
- [ ] Extrato
- [ ] Front-end: login e tela inicial, com refresh token com rotação
- [ ] Front-end: extrato e transferência
- [ ] Deploy, com HTTPS obrigatório e cabeçalhos de segurança

## Autor

Feito por **Lucas Erick**, estudante de Engenharia de Software na PUC Minas.
