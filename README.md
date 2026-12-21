# Vintém Bank

<img src="frontend/public/previa.png" alt="Vintém Bank: a fictional digital bank. Java, Spring Boot, React and TypeScript" width="100%">

[![CI](https://github.com/spptz/vintem-bank/actions/workflows/ci.yml/badge.svg)](https://github.com/spptz/vintem-bank/actions/workflows/ci.yml)

🇧🇷 [Leia em português](README.pt-BR.md)

> Every penny counts. *(A "vintém" was an old Brazilian coin of very little value.)*

A fictional digital bank with simulated deposits, transfers and Pix, a spending dashboard, notifications on the phone and an admin panel with refunds. The project is about keeping money consistent: no operation is left half-done, no balance goes negative and no cent disappears, even under many simultaneous requests.

**Status:** live, with 430 automated tests.

> **Disclaimer:** personal study project. It is not a financial institution, moves no real money and uses only fake data. Do not register real personal data.

## Try it

**[Open Vintém Bank](https://vintem-bank.northcentralus.cloudapp.azure.com)** (the interface is in Portuguese)

1. On **Abrir conta**, click **Preencher com dados fictícios** and create the account. No real data needed.
2. Make a simulated deposit: **Transferir → Depositar**.
3. Transfer to the demo account by clicking **Usar a conta de demonstração**.
4. Open **Extrato** and click an entry to see its receipt.

## Screens

<table>
  <tr><th></th><th>Desktop</th><th>Phone</th></tr>
  <tr>
    <td><b>Sign in</b><br>With e-mail or CPF. The sign-up page has a button that fills in fictional data.</td>
    <td><img src="docs/imagens/entrar-desktop.png" alt="Sign-in page" width="520"></td>
    <td><img src="docs/imagens/entrar-celular.png" alt="Sign-in page on a phone" width="180"></td>
  </tr>
  <tr>
    <td><b>Home</b><br>Balance you can hide, shortcuts and the latest entries, with category and message.</td>
    <td><img src="docs/imagens/inicio-desktop.png" alt="Home screen with balance and latest entries" width="520"></td>
    <td><img src="docs/imagens/inicio-celular.png" alt="Home screen on a phone" width="180"></td>
  </tr>
  <tr>
    <td><b>Transfer and Pix</b><br>One field for an account number or any Pix key. The confirmation shows who receives before the money moves.</td>
    <td><img src="docs/imagens/transferir-desktop.png" alt="Transfer confirmation with the recipient, message and category" width="520"></td>
    <td><img src="docs/imagens/transferir-celular.png" alt="Transfer confirmation on a phone" width="180"></td>
  </tr>
  <tr>
    <td><b>Statement</b><br>Filters by period and category, with the balance after each entry.</td>
    <td><img src="docs/imagens/extrato-desktop.png" alt="Statement with period and category filters" width="520"></td>
    <td><img src="docs/imagens/extrato-celular.png" alt="Statement on a phone" width="180"></td>
  </tr>
  <tr>
    <td><b>Receipt</b><br>Both parties, never the balance. The sender can change the category here.</td>
    <td><img src="docs/imagens/comprovante-desktop.png" alt="Transfer receipt" width="520"></td>
    <td><img src="docs/imagens/comprovante-celular.png" alt="Transfer receipt on a phone" width="180"></td>
  </tr>
  <tr>
    <td><b>Summary</b><br>By month or year: spending by category, money in and out, balance over time and top recipients.</td>
    <td><img src="docs/imagens/resumo-desktop.png" alt="Summary dashboard with charts" width="520"></td>
    <td><img src="docs/imagens/resumo-celular.png" alt="Summary on a phone" width="180"></td>
  </tr>
  <tr>
    <td><b>Notifications</b><br>Money received and security changes, with a "Wasn't you?" shortcut. Push to phone and computer.</td>
    <td><img src="docs/imagens/notificacoes-desktop.png" alt="Notifications with the push notifications card" width="520"></td>
    <td><img src="docs/imagens/notificacoes-celular.png" alt="Notifications on a phone" width="180"></td>
  </tr>
  <tr>
    <td><b>Profile</b><br>Personal data, photo, Pix and limits, security and privacy.</td>
    <td><img src="docs/imagens/perfil-desktop.png" alt="Profile menu" width="520"></td>
    <td><img src="docs/imagens/perfil-celular.png" alt="Profile on a phone" width="180"></td>
  </tr>
  <tr>
    <td><b>Pix and limits</b><br>Up to 5 keys, always from your own data, and a daily limit: lowering it is instant, raising it takes 24 hours.</td>
    <td><img src="docs/imagens/pix-desktop.png" alt="Pix keys and daily limit" width="520"></td>
    <td><img src="docs/imagens/pix-celular.png" alt="Pix keys on a phone" width="180"></td>
  </tr>
  <tr>
    <td><b>Admin panel</b><br>A scam case: the account was blocked and the transfer refunded, each with a reason that stays in the log.</td>
    <td><img src="docs/imagens/admin-desktop.png" alt="Admin view of a blocked account with its history" width="520"></td>
    <td><img src="docs/imagens/admin-celular.png" alt="Admin view on a phone" width="180"></td>
  </tr>
</table>

## Highlights

- **Atomic transfers that stay correct under concurrency:** both accounts are locked in ascending id order. One test fires 30 simultaneous transfers from an account that can only afford 10: exactly 10 succeed, the balance never goes negative and the total across accounts never changes.
- **Real idempotency:** repeating a request with the same `Idempotency-Key` returns the original receipt without charging twice, even when 10 repeats arrive at the same time.
- **Tests that prove what they claim:** the concurrency and performance tests were validated by deliberately breaking the code (no lock, no lock ordering, N+1 queries) and checking that they fail.
- **Security designed for a bank:** 10-minute JWTs that carry only the user id, refresh tokens in `HttpOnly` cookies with rotation and theft detection, login attempt limiting, a login that doesn't reveal who has an account, and a nighttime transfer limit.

## Tech stack

| Layer | Technologies |
|---|---|
| Back end | Java 21, Spring Boot 4, Spring Data JPA, Spring Security (JWT), Bean Validation, Flyway |
| Front end | React 19, TypeScript, Vite, React Router, Tailwind CSS |
| Database | MySQL 8.4 |
| Tests | JUnit 5, Mockito, Testcontainers |
| Environment and docs | Docker Compose, Caddy, GitHub Actions, Swagger/OpenAPI |

> The code, database tables and API messages are in Portuguese, since the bank simulates a Brazilian product. A quick glossary: *conta* = account, *transação* = transaction, *lançamento* = ledger entry, *extrato* = statement, *depósito* = deposit, *transferência* = transfer, *comprovante* = receipt.

## Features

### First version

- [x] Sign-up, with the account created automatically
- [x] Login with JWT (by e-mail or CPF, the Brazilian taxpayer ID)
- [x] Login attempt limit: 5 wrong passwords lock login for 15 minutes
- [x] Balance inquiry
- [x] Simulated deposit (up to R$ 10,000.00 each)
- [x] Transfers between accounts, with recipient confirmation and a nighttime limit
- [x] Account statement with date filter and pagination
- [x] Reopen the receipt of any transaction from the statement
- [x] Profile: edit name and e-mail, optional phone number and address
- [x] Profile picture, resized in the browser before upload
- [x] Change password, sign out of other devices, download your data and close the account

### Next versions

- [x] Simulated Pix (Brazil's instant payment system), with keys
- [x] Optional message on transfers and Pix, seen by both sides
- [x] Saved contacts with nicknames, and recent recipients
- [x] Adjustable daily transfer limit
- [x] Summary dashboard, by month or year: spending by category, money in and out, balance over time and who you sent the most to
- [x] Private category on transfers and Pix, with a statement filter
- [x] Notifications: received money and security changes, with a "Wasn't you?" shortcut
- [x] Push notifications on phone and computer, even with the site closed (Web Push)
- [x] Admin panel: find accounts, block and unblock with a reason, refund transfers, and a log of everything admins do

## Technical decisions

### Keeping money consistent

- **No `double` for money:** amounts use `BigDecimal` in Java and `DECIMAL(19,2)` in MySQL. With `double`, `0.10 + 0.20` is `0.30000000000000004`; a test checks that here it is `0.30`.
- **Atomic transfers:** debit, credit and records happen in a single database transaction. A test makes the database fail on purpose while saving the credit, after the debit is done, and checks that nothing is left behind: no debit, no transaction, no ledger entry.
- **Rules enforced by the database too:** `CHECK (saldo >= 0)`, `CHECK (valor > 0)`, unique keys and foreign keys. Even if the code had a bug, the database would reject a negative balance.
- **Immutable history:** transactions and ledger entries are never updated or deleted. The entities use `@Immutable` and their repositories expose only `save` and `find`, so code that tries to delete an entry doesn't even compile.

### Concurrency

- **Locks in ascending id order:** both accounts are locked (`SELECT ... FOR UPDATE`) before the operation, always in ascending id order. Concurrent transfers on the same account run one at a time, and "Maria → João" at the same moment as "João → Maria" does not deadlock: 40 simultaneous transfers in both directions finish with no errors. With the ordering removed on purpose, the same test fails with deadlocks.
- **Idempotency:** every operation carries a unique key in the `Idempotency-Key` header (the convention used by Stripe and Adyen). Repeating the request returns the original receipt with an `Idempotent-Replayed: true` header; the same key with different data returns 409. Since the account is locked, a simultaneous repeat waits for the first request to finish and then finds it.
- **`READ COMMITTED` for money operations:** each query sees what other transactions have already committed, which matters for finding an idempotency key that was just saved.

### Security

- **The source account is never taken from the request:** it always comes from the authenticated user (a custom `@UsuarioLogado` annotation), never from the URL or the body.
- **No personal data in the JWT:** the token carries only the user id and lasts 10 minutes. Anyone can read a JWT's payload; the signature only prevents tampering.
- **Unencrypted token (no JWE), on purpose:** since the token carries only the id and travels over HTTPS, encrypting it would add little. The real risk is the whole token being stolen, which is reduced by its short lifetime and by where the front end stores it.
- **Rotating refresh tokens with theft detection:** the access token lives only in the front end's memory; the refresh token goes in an `HttpOnly`, `Secure`, `SameSite=Strict` cookie that JavaScript can't read. Every refresh swaps it for a new one. If an already-used token shows up again, someone has a copy: the whole session is revoked. Two tabs refreshing at once don't count as theft (there is a 10-second grace window, and the token is locked during refresh). The database stores only each token's SHA-256 hash.
- **Bank-style sessions:** 10 minutes of inactivity end the session; even with continuous use, the maximum is 8 hours.
- **Changing the password signs out every other device:** if someone got in with the old password, changing it only helps if that person is also kicked out. Other devices can't renew their session anymore; the access token they already hold works until it expires, about 10 minutes later. That is the cost of not checking the database on every request.
- **Consistent lock order for sessions too (user → account → token):** token refresh, password change and "sign out of other devices" all lock the user first. In a test with 8 devices refreshing while their owner signs them out, no session escapes and nothing deadlocks. Without that order, the same test fails with deadlocks.
- **Changing the e-mail asks for the password:** the e-mail is also the login, so someone holding an unlocked phone can't take the account over. The password is checked before looking up whether the new e-mail is taken.
- **Uploads are never trusted:** the file name and `Content-Type` prove nothing, so the API opens the image, crops it and draws a new 256×256 JPEG. The received bytes are never stored, which discards hidden scripts and the GPS location phones embed in photos. Declared dimensions are checked before decoding, so a tiny PNG claiming 50,000 × 50,000 pixels can't exhaust the server's memory. Tests cover each of these files.
- **Profile picture stored in the database, on purpose:** it takes a few KB, and free hosting usually wipes the disk on every restart. It lives in its own table, so reading a user never loads an image. At larger scale, object storage (such as S3) would be the right place. Only the owner can see it.
- **Wrong password on a confirmation returns 422, not 401:** for the front end, 401 means "expired token", so it would silently refresh the session and repeat the request, burning two attempts. These failures count toward the same limit as login.
- **Closing an account keeps its history:** it requires the password and a zero balance, and keeps every transaction, since the other party's statement depends on those entries. The account is locked before its balance is read, so a deposit arriving at the same moment is never lost.
- **Personal data download (LGPD, Brazil's data protection law):** profile and full history as JSON. The CPF stays masked even there, because the route asks only for the access token.
- **Login that doesn't reveal accounts:** an unknown e-mail/CPF and a wrong password get the same response. One of the tests runs outside a shared transaction on purpose: the usual `@Transactional` tests hid a bug that only showed at commit time, where an unknown e-mail returned 500 instead of 401.
- **Login attempt limit:** 5 consecutive wrong passwords lock login for 15 minutes (HTTP 429 with `Retry-After`). Failures by e-mail and by CPF count together, and the user row is locked during login so simultaneous attempts can't slip past the limit. Known trade-off: someone who knows a person's e-mail can lock that person out for 15 minutes.
- **Per-address limit against bots:** at most 30 failed logins or sign-ups every 15 minutes, and 5 new accounts per hour, from the same internet address. It stops one common password from being tried against many accounts, which the per-user limit would never notice. Only failures count, so a whole classroom behind one address can still log in. Forging `X-Forwarded-For` doesn't help: Caddy discards what the client sends, and CI checks that. The count lives in memory, which is enough for a single API instance; several would need a shared store such as Redis.
- **Transfer limits:** from 6 a.m. to 8 p.m. (Brasília time), each account has its own daily limit, starting at R$ 20,000.00. At night, the sum is capped at R$ 10,000.00 or at the account's own limit, whichever is lower. Capping the sum, not each transfer, is what actually protects the customer.
- **Lowering the limit is instant; raising it takes 24 hours:** a thief holding an unlocked phone, even knowing the password, can't raise the limit and empty the account right away. Going back to the old limit after lowering it also waits. No scheduled job activates the increase: whoever reads the limit compares its start time with the clock.
- **Pix keys always come from the customer's own profile:** the request carries only the key type. If it carried the value, anyone could register someone else's e-mail and receive their money. Known limitation: a real bank confirms ownership with a code by e-mail or SMS, which this project doesn't send.
- **Pix goes to the account the person saw:** the transfer carries the account shown on the confirmation screen. If the key changed owners in between, it returns 409 instead of paying a stranger.
- **A contact stores the account, not the Pix key used to find it:** a key can be deleted and registered by someone else, and months later "Mom" would point to a stranger. An account never changes owners. It also means no one's CPF, e-mail or phone is stored in other people's lists. The confirmation screen always shows the holder's real name, never the nickname.
- **Transfer messages are cleaned before saving:** up to 140 characters on a single line, without invisible control characters. Some of them reverse text direction on screen, so the recipient would read something other than what was sent.
- **Recipient search can't be used to harvest names:** 20 searches without a result block the next ones for up to an hour. Keys are sent in the request body, never in the URL, where a CPF would end up in logs and browser history.
- **One field for account or Pix key:** the screen recognizes what was typed. A CPF and a mobile number both have 11 digits, and some numbers are valid as both; then it asks, instead of guessing.
- **Recipient confirmation:** before transferring, `GET /contas/{numero}` shows the recipient's name, masked CPF, institution, branch and account, like Brazil's Pix confirmation screen. Accounts that can't receive money don't have their data exposed.
- **Receipts without balances:** a transfer receipt shows both parties but nobody's balance, because receipts are made to be shared.
- **Someone else's transaction returns 404, not 403:** so nobody can find out which ids exist.
- **Account status:** a `BLOQUEADA` (blocked) account can log in and view its data but can't move money; an `ENCERRADA` (closed) account can't log in.

### Statement and performance

- **No N+1 queries:** the statement is a single query that projects straight into a record. A test counts queries using Hibernate statistics: always 3, with 5 or with 50 entries. The naive version (loading entities and navigating their relationships) ran 37 queries for 30 entries.
- **The right index, checked with `EXPLAIN`:** the `(conta_id, data_hora, id)` index serves the whole query, read backwards (`Backward index scan`) so results already come out newest first. With 400,000 ledger entries, a statement page takes under 1 ms.
- **Dates in Brasília time:** "the 18th" means 00:00 to 23:59 in Brasília, even though the database stores UTC. The query uses a half-open interval (`>= start` and `< end`), avoiding the gap left by "until 23:59:59".
- **The database does the summing:** the summary takes a handful of queries that return a few ready-made rows, instead of every entry in the account. The chart's days and months go to MySQL as a JSON list that `JSON_TABLE` turns into a table, so one query answers for all of them. The boundaries are computed in Brasília time: a Pix at 10 p.m. on the 31st doesn't show up in the following month, as it would with `MONTH(data_hora)` over UTC. Everything is read in the same database snapshot, so the parts always add up to the total.
- **Categories live outside the transaction:** transactions are never edited, but people change their minds about a category. It sits in its own table, is visible only to the sender and is deleted when the account is closed.
- **A notice is part of the operation:** it is written in the same database transaction as the transfer, login or password change that caused it, so it can't announce something that was rolled back. The methods that create notices refuse to run outside a transaction.
- **Notices with a future date:** a limit increase takes 24 hours. Its "now in effect" notice is written at request time, dated for the next day and hidden until then, so no job has to wake up to send it. Cancelling the increase deletes it.
- **Little is kept about logins:** the notice says "Chrome on Windows", never the IP address or the raw User-Agent, and everything is deleted after 90 days.
- **Web Push without a library:** the RFC 8291 encryption and the VAPID signature use only what ships with Java 21, and a test checks the result against the RFC's own example, byte for byte. Another test plays the phone: a fake push service receives the message, and the test decrypts it.
- **The server only calls push services it knows:** the address comes from the browser, so without an allowlist (Apple, Google, Mozilla, Microsoft, HTTPS only) anyone could make the server send requests wherever they wanted (SSRF).
- **The API has no internet access:** it lives on an internal network, and the only way out is a tiny proxy (tinyproxy, 32 MB) that lets through HTTPS to the four push services and nothing else. If the API were ever compromised, it still could not send data anywhere. The allowlist exists twice: in the code and in the network.
- **Refunds never rewrite history:** a refund is a new transaction going the other way, pointing to the original. A `UNIQUE` on that link makes the database itself refuse a second refund, and ten simultaneous attempts let exactly one through. It works even when the receiving account is blocked, which is the typical scam case: block the scammer, give the money back to the victim. If the money was already spent, it is refused with how much is missing; balances never go negative.
- **The admin role is checked on every request:** it isn't in the token, so removing it takes effect immediately, not when the token expires. Non-admins get 404 for the whole area, as if it didn't exist. The only way to become an admin is a command run on the server (`scripts/servidor/admin.sh`).
- **Admins leave a trail too:** every block, unblock and refund is stored with its reason, and so is every time an admin merely looks at someone's statement or receipt. Like transactions, that log is never edited or deleted.
- **Pushes go out after the commit:** in another thread, so a transfer never waits for Apple. A rolled-back transfer never reaches the phone, and `SKIP LOCKED` keeps two senders from delivering the same notice twice.
- **Charts without a library:** they are HTML, CSS and SVG. Each month is a real button, and the balance line is driven by a native range input, so keyboard, touch and screen readers work. Category colors can be told apart in any combination, including with color blindness, and every chart has its numbers in text.
- **Stable pagination:** ordering breaks ties by id, so entries with the same timestamp never repeat or vanish between pages. Responses use a dedicated DTO instead of Spring's `Page`, so the API contract doesn't change across versions.
- **Known limitation:** page-number pagination needs a total count. That's fast for a personal account; at larger scale, the next step would be cursor-based pagination.

### Production

- **One way in:** only Caddy, which serves the site and forwards `/api`, has open ports. The API and MySQL live on an internal Docker network with no route to the internet, in either direction; the API's only way out is the push proxy below.
- **HTTPS by default:** Caddy requests and renews the certificate by itself, redirects `http://` and sends HSTS, so browsers never try the insecure address again.
- **Strict Content-Security-Policy:** everything is denied, then only the site's own files are allowed, with no `unsafe-inline`. An injected script doesn't run, and there is nowhere to send stolen data.
- **Containers with the least privilege:** the API runs as a non-root user, on a read-only disk and with no Linux capabilities. The final image has no compiler or source code.
- **Fits a 1 GB server:** memory is capped per container, with MySQL and the JVM tuned for it. The four containers together use about 680 MB.
- **Backups that were actually restored:** a daily copy keeps 7 days. The restore was tested by corrupting the database on purpose, and a damaged backup file is rejected before anything is touched. Known limitation: the copies live on the same machine.
- **Every push is checked from scratch:** GitHub Actions runs the tests, builds the images, starts the whole system on a clean machine and checks redirects, headers, cookies and a full sign-up from the outside. That script caught a real mistake during development: the health endpoint was reachable from the internet.

### API design

- **Layers:** controller, service, repository and DTO. Entities are never exposed by the API.
- **400 vs. 422:** 400 when the request is malformed (negative amount, three decimal places, missing header); 422 when it is well formed but a business rule forbids it (insufficient balance, blocked account).
- **Standardized errors:** every error response follows the `ProblemDetail` format (RFC 9457), with Portuguese messages, handled in one `@RestControllerAdvice`.
- **Account number with a check digit:** six random digits plus a mod-11 check digit (e.g. `482913-1`), validated by a custom Bean Validation annotation (`@NumeroDeConta`).
- **Injectable clock:** time-dependent rules use a `Clock`, so tests can simulate 11 p.m. or 2 a.m. at any time of day.

## Easy to try

- **Made-up sign-up data in one click:** nobody should type their own CPF into a stranger's project. The button draws a name, a CPF that passes the check digits, an address at `example.com` (reserved for examples) and a password.
- **A demo account that only receives:** created when the API starts, with a random password nobody knows. A shared login would be renamed or closed by the first visitor.

## Data model

```mermaid
erDiagram
    USUARIO ||--|| CONTA : possui
    USUARIO ||--o| ENDERECO : mora
    USUARIO ||--o| FOTO_PERFIL : mostra
    USUARIO ||--o{ REFRESH_TOKEN : sessoes
    CONTA ||--o{ LANCAMENTO : registra
    CONTA ||--o{ CHAVE_PIX : recebe
    CONTA ||--o{ CONTATO : salva
    CONTA ||--o{ NOTIFICACAO : avisa
    TRANSACAO ||--o| NOTIFICACAO : causa
    TRANSACAO ||--|{ LANCAMENTO : gera
    TRANSACAO ||--o| TRANSACAO : estorna
    USUARIO ||--o{ ACAO_ADMIN : registra
    CONTA ||--o{ ACAO_ADMIN : afeta
    TRANSACAO ||--o| CATEGORIA_TRANSFERENCIA : classifica

    USUARIO {
        bigint id PK
        varchar nome
        varchar cpf UK
        varchar email UK
        varchar senha_hash
        datetime criado_em
        int falhas_login
        datetime bloqueado_ate
        varchar telefone
        datetime foto_atualizada_em
        varchar papel
    }
    FOTO_PERFIL {
        bigint usuario_id PK, FK
        mediumblob conteudo
    }
    ENDERECO {
        bigint usuario_id PK, FK
        char cep
        varchar logradouro
        varchar numero
        varchar complemento
        varchar bairro
        varchar cidade
        char uf
    }
    CONTA {
        bigint id PK
        bigint usuario_id FK
        varchar numero UK
        decimal saldo
        varchar status
        decimal limite_diario
        decimal limite_solicitado
        datetime limite_vale_em
    }
    CONTATO {
        bigint id PK
        bigint conta_id FK
        bigint conta_contato_id FK
        varchar apelido
        datetime criado_em
    }
    CHAVE_PIX {
        bigint id PK
        bigint conta_id FK
        varchar tipo
        varchar valor
        datetime criada_em
    }
    TRANSACAO {
        bigint id PK
        varchar tipo
        decimal valor
        bigint conta_origem_id FK
        bigint conta_destino_id FK
        datetime data_hora
        varchar chave_idempotencia UK
        boolean via_pix
        varchar comentario
        bigint estorno_de FK, UK
    }
    NOTIFICACAO {
        bigint id PK
        bigint conta_id FK
        varchar tipo
        bigint transacao_id FK
        decimal valor
        varchar detalhe
        datetime aparece_em
        datetime lida_em
    }
    ACAO_ADMIN {
        bigint id PK
        bigint admin_id FK
        varchar tipo
        bigint conta_id FK
        bigint transacao_id FK
        varchar motivo
        datetime data_hora
    }
    CATEGORIA_TRANSFERENCIA {
        bigint transacao_id PK, FK
        varchar categoria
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
    REFRESH_TOKEN {
        bigint id PK
        bigint usuario_id FK
        char familia
        char hash_token UK
        datetime expira_em
        datetime sessao_expira_em
        datetime usado_em
        datetime revogado_em
    }
```

A transfer creates one transaction (*transacao*) and two ledger entries (*lancamento*): a debit on the source account and a credit on the destination. A deposit creates one transaction and one ledger entry. The statement is the list of an account's ledger entries.

## API

All routes live under the `/api` prefix (e.g. `/api/auth/login`), so the front end and the API can share the same origin.

Interactive docs (Swagger): `http://localhost:8080/api/swagger-ui.html`

| Method | Route | Description |
|---|---|---|
| `POST` | `/auth/cadastro` | Signs up the user, creates the account and returns the token |
| `POST` | `/auth/login` | Logs in by e-mail or CPF and returns the token; locks after 5 failures |
| `POST` | `/auth/refresh` | Renews the access token using the session cookie (with rotation) |
| `POST` | `/auth/logout` | Ends the session on the server and clears the cookie |
| `POST` | `/auth/senha` | Changes the password and signs out the other devices |
| `POST` | `/auth/sessoes/encerrar-outras` | Signs out every device except the current one |
| `POST` | `/auth/encerrar-conta` | Closes the account (asks for the password, requires a zero balance) |
| `GET` `PATCH` | `/perfil` | Shows the profile; changes name and/or e-mail (the e-mail requires the current password) |
| `PUT` `DELETE` | `/perfil/telefone` | Saves or removes the phone number |
| `PUT` `DELETE` | `/perfil/endereco` | Saves or removes the address |
| `GET` `PUT` `DELETE` | `/perfil/foto` | Shows, saves or removes the profile picture |
| `GET` | `/perfil/meus-dados` | Downloads the profile and full history as JSON |
| `GET` | `/conta` | Branch, number, balance and status of the account |
| `POST` | `/depositos` | Simulated deposit (requires `Idempotency-Key`) |
| `GET` | `/contas/{numero}` | Shows who will receive the money, before confirming a transfer |
| `POST` | `/transferencias` | Transfers to another account (requires `Idempotency-Key`) |
| `GET` `POST` | `/pix/chaves` | Lists and registers Pix keys (up to 5) |
| `DELETE` | `/pix/chaves/{id}` | Removes a Pix key |
| `POST` | `/pix/consultas` | Shows who owns a Pix key, before confirming |
| `POST` | `/pix/transferencias` | Transfers by Pix key (requires `Idempotency-Key`) |
| `GET` | `/resumo` | Totals, categories, recipients and balance for a month (`?mes=2026-12`) or a year (`?ano=2026`) |
| `PUT` | `/transacoes/{id}/categoria` | Set or change the category of a transfer you sent |
| `GET` | `/notificacoes` | Notices from the last 90 days, 20 per page |
| `GET` | `/notificacoes/nao-lidas` | Number of unread notices |
| `PUT` | `/notificacoes/lidas` | Mark as read up to a given notice |
| `GET` | `/push/chave-publica` | VAPID key for the browser to subscribe |
| `POST` `DELETE` | `/push/inscricoes` | Turns notifications on or off for this device |
| `GET` | `/admin/contas` | (admin) Finds accounts by name, e-mail, CPF or number |
| `GET` | `/admin/contas/{numero}` `/extrato` | (admin) An account, its history and statement |
| `POST` `DELETE` | `/admin/contas/{numero}/bloqueio` | (admin) Blocks or unblocks an account, with a reason |
| `GET` | `/admin/transacoes/{id}` | (admin) Any receipt |
| `POST` | `/admin/transacoes/{id}/estorno` | (admin) Refunds a transfer |
| `GET` | `/admin/acoes` | (admin) The log of everything admins did |
| `GET` `POST` | `/contatos` | Saved contacts and recent recipients; saves a contact |
| `PUT` `DELETE` | `/contatos/{id}` | Renames or removes a contact |
| `GET` | `/limites` | Current limit, how much was used and how much is left |
| `PUT` | `/limites/diario` | Changes the daily limit |
| `GET` | `/extrato` | Account statement, with date filter (`inicio`, `fim`) and pagination (`pagina`, `tamanho`) |
| `GET` | `/transacoes/{id}` | Reopens a transaction receipt |

## Project structure

```text
vintem-bank/
├── backend/             Java API with Spring Boot
├── frontend/            React + TypeScript UI (Vite, Tailwind CSS)
├── docs/                Screenshots
├── scripts/             Server setup, updates, backups and checks for the deployed site
├── docker-compose.yml   MySQL for development
├── docker-compose.prod.yml  The whole system, as in production
├── README.md            This document, in English
└── README.pt-BR.md      This document, in Portuguese
```

## Running locally

### Requirements

- Java 21
- Node.js 20.19+ (for the front end)
- Docker Desktop (with virtualization enabled in the BIOS)
- No need to install Maven: the project uses the Maven Wrapper (`mvnw`), which downloads the right version.

### Steps

1. Copy the environment file and change the passwords and `JWT_SECRET`:

   ```bash
   cp .env.example .env
   ```

   To generate a random `JWT_SECRET`: `openssl rand -base64 48`

   Phone notifications are optional. To turn them on, generate the keys with `node scripts/gerar-chaves-push.mjs` and paste both lines into `.env`.

2. Start MySQL:

   ```bash
   docker compose up -d
   ```

3. Run the API (from the `backend` folder):

   ```bash
   cd backend
   ./mvnw spring-boot:run      # on Windows (PowerShell/CMD): .\mvnw.cmd spring-boot:run
   ```

   On startup, Flyway creates the tables automatically. The API runs at `http://localhost:8080/api` and Swagger at `http://localhost:8080/api/swagger-ui.html`.

4. Run the front end (in another terminal, from the `frontend` folder):

   ```bash
   cd frontend
   npm install
   npm run dev
   ```

   Open `http://localhost:5173`. In development, Vite forwards `/api` to the API on port 8080, so the browser sees a single origin: the session cookie works and no CORS setup is needed.

### The whole system in containers

To run it exactly as in production, with only Docker installed:

```bash
cp .env.prod.example .env.prod      # then fill in the passwords
docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build
```

Open `https://vintem.localhost`. The browser warns about the certificate because, locally, Caddy issues its own. To check everything from the outside:

```bash
bash scripts/verificar-producao.sh https://vintem.localhost --completo
```

### On a server

On a fresh Ubuntu server, with ports 80 and 443 open and a domain pointing to it:

```bash
git clone https://github.com/spptz/vintem-bank.git && cd vintem-bank
bash scripts/servidor/preparar.sh your-domain.com   # Docker, swap, secrets and daily backup
bash scripts/servidor/atualizar.sh                  # downloads the latest version and starts it
```

The server never compiles anything: it downloads the images GitHub Actions has just tested. Run `atualizar.sh` again for each new version; it backs up the database first. `VERSAO=<commit>` goes back to an earlier version, and `restaurar.sh` restores a backup.

### Tests

```bash
cd backend
./mvnw test
```

There are 430 tests: unit tests (JUnit and Mockito, no database) and integration tests that start the whole application against a throwaway MySQL in Docker (Testcontainers). Without Docker, the integration tests are skipped.

## Roadmap

- [x] Project setup, Docker Compose and migrations
- [x] Sign-up, login and JWT
- [x] Login attempt limit
- [x] Deposits and balance
- [x] Transfers, with concurrency tests
- [x] Account statement
- [x] Rotating refresh tokens
- [x] Front end: sign-up and login, with silent session renewal
- [x] Front end: home screen (balance and latest entries)
- [x] Front end: statement and transfers
- [x] Profile and account security: API
- [x] Front end: profile and account security
- [x] Profile picture
- [x] Production setup: containers, enforced HTTPS, security headers and CI
- [x] Published on Azure
- [x] Pix and daily limit: API
- [x] Front end: Pix, messages and daily limit
- [x] Saved contacts and recent recipients
- [x] Summary dashboard with charts and categories
- [x] Notifications
- [x] Admin panel and refunds

## Author

Built by **Lucas Erick**, Software Engineering student at PUC Minas (Brazil).

## License

[MIT](LICENSE): use, change and share the code freely, keeping the copyright notice. It comes with no warranty.
