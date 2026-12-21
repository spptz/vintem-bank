# Vintém Bank

<img src="frontend/public/previa.png" alt="Vintém Bank: banco digital fictício. Java, Spring Boot, React e TypeScript" width="100%">

[![CI](https://github.com/spptz/vintem-bank/actions/workflows/ci.yml/badge.svg)](https://github.com/spptz/vintem-bank/actions/workflows/ci.yml)

🇺🇸 [Read in English](README.md)

> Cada vintém conta.

Banco digital fictício, com depósito simulado, transferência e Pix, painel de gastos, notificações no celular e painel de administração com estorno. O foco do projeto é a consistência do dinheiro: nenhuma operação fica pela metade, nenhum saldo fica negativo e nenhum centavo some, mesmo com muitas requisições ao mesmo tempo.

**Status:** no ar, com 430 testes automatizados.

> **Aviso:** projeto pessoal, feito para estudo. Não é uma instituição financeira, não movimenta dinheiro real e usa apenas dados falsos. Não cadastre dados pessoais verdadeiros.

## Experimente

**[Abrir o Vintém Bank](https://vintem-bank.northcentralus.cloudapp.azure.com)**

1. Em **Abrir conta**, clique em **Preencher com dados fictícios** e crie a conta. Não precisa de nenhum dado real.
2. Faça um depósito simulado: **Transferir → Depositar**.
3. Transfira para a conta de demonstração, clicando em **Usar a conta de demonstração**.
4. Abra o **Extrato** e clique num lançamento para ver o comprovante.

## Telas

<table>
  <tr><th></th><th>Computador</th><th>Celular</th></tr>
  <tr>
    <td><b>Entrar</b><br>Com e-mail ou CPF. A página de cadastro tem um botão que preenche dados fictícios.</td>
    <td><img src="docs/imagens/entrar-desktop.png" alt="Página de entrar" width="520"></td>
    <td><img src="docs/imagens/entrar-celular.png" alt="Página de entrar no celular" width="180"></td>
  </tr>
  <tr>
    <td><b>Início</b><br>Saldo que dá para esconder, atalhos e os últimos lançamentos, com categoria e recado.</td>
    <td><img src="docs/imagens/inicio-desktop.png" alt="Tela inicial com saldo e últimos lançamentos" width="520"></td>
    <td><img src="docs/imagens/inicio-celular.png" alt="Tela inicial no celular" width="180"></td>
  </tr>
  <tr>
    <td><b>Transferir e Pix</b><br>Um campo só para número de conta ou qualquer chave Pix. A confirmação mostra quem recebe antes de o dinheiro sair.</td>
    <td><img src="docs/imagens/transferir-desktop.png" alt="Confirmação da transferência, com quem recebe, recado e categoria" width="520"></td>
    <td><img src="docs/imagens/transferir-celular.png" alt="Confirmação da transferência no celular" width="180"></td>
  </tr>
  <tr>
    <td><b>Extrato</b><br>Filtros de período e de categoria, com o saldo depois de cada lançamento.</td>
    <td><img src="docs/imagens/extrato-desktop.png" alt="Extrato com filtros de período e categoria" width="520"></td>
    <td><img src="docs/imagens/extrato-celular.png" alt="Extrato no celular" width="180"></td>
  </tr>
  <tr>
    <td><b>Comprovante</b><br>As duas partes, nunca o saldo. Quem enviou troca a categoria por aqui.</td>
    <td><img src="docs/imagens/comprovante-desktop.png" alt="Comprovante de transferência" width="520"></td>
    <td><img src="docs/imagens/comprovante-celular.png" alt="Comprovante no celular" width="180"></td>
  </tr>
  <tr>
    <td><b>Resumo</b><br>Por mês ou por ano: gastos por categoria, o que entrou e saiu, evolução do saldo e quem mais recebeu.</td>
    <td><img src="docs/imagens/resumo-desktop.png" alt="Painel de resumo com gráficos" width="520"></td>
    <td><img src="docs/imagens/resumo-celular.png" alt="Resumo no celular" width="180"></td>
  </tr>
  <tr>
    <td><b>Notificações</b><br>Dinheiro recebido e mudanças de segurança, com o atalho "Não foi você?". Push no celular e no computador.</td>
    <td><img src="docs/imagens/notificacoes-desktop.png" alt="Notificações, com o cartão de ativar no aparelho" width="520"></td>
    <td><img src="docs/imagens/notificacoes-celular.png" alt="Notificações no celular" width="180"></td>
  </tr>
  <tr>
    <td><b>Perfil</b><br>Dados pessoais, foto, Pix e limites, segurança e privacidade.</td>
    <td><img src="docs/imagens/perfil-desktop.png" alt="Menu do perfil" width="520"></td>
    <td><img src="docs/imagens/perfil-celular.png" alt="Perfil no celular" width="180"></td>
  </tr>
  <tr>
    <td><b>Pix e limites</b><br>Até 5 chaves, sempre com os seus próprios dados, e o limite diário: diminuir vale na hora, aumentar leva 24 horas.</td>
    <td><img src="docs/imagens/pix-desktop.png" alt="Chaves Pix e limite diário" width="520"></td>
    <td><img src="docs/imagens/pix-celular.png" alt="Chaves Pix no celular" width="180"></td>
  </tr>
  <tr>
    <td><b>Painel de administração</b><br>Um caso de golpe: a conta foi bloqueada e a transferência estornada, cada uma com um motivo que fica no registro.</td>
    <td><img src="docs/imagens/admin-desktop.png" alt="Visão do administrador de uma conta bloqueada, com o histórico" width="520"></td>
    <td><img src="docs/imagens/admin-celular.png" alt="Visão do administrador no celular" width="180"></td>
  </tr>
</table>

## Destaques

- **Transferências atômicas e seguras sob concorrência:** as duas contas são travadas em ordem crescente de id. Um teste dispara 30 transferências simultâneas com saldo para só 10: exatamente 10 passam, o saldo nunca fica negativo e a soma das contas não muda.
- **Idempotência de verdade:** repetir uma requisição com o mesmo `Idempotency-Key` devolve o comprovante original, sem cobrar duas vezes, inclusive com 10 repetições chegando ao mesmo tempo.
- **Testes que provam o que dizem:** os testes de concorrência e de desempenho foram validados sabotando o código de propósito (sem trava, sem ordenação, com N+1) e conferindo que eles falham.
- **Segurança pensada para banco:** JWT de 10 minutos só com o id do usuário, refresh token em cookie `HttpOnly` com rotação e detecção de roubo, limite de tentativas de login, login que não revela quem tem cadastro, limite noturno para transferências.

## Tecnologias

| Camada | Tecnologias |
|---|---|
| Back-end | Java 21, Spring Boot 4, Spring Data JPA, Spring Security (JWT), Bean Validation, Flyway |
| Front-end | React 19, TypeScript, Vite, React Router, Tailwind CSS |
| Banco de dados | MySQL 8.4 |
| Testes | JUnit 5, Mockito, Testcontainers |
| Ambiente e documentação | Docker Compose, Caddy, GitHub Actions, Swagger/OpenAPI |

## Funcionalidades

### Primeira versão

- [x] Cadastro de usuário, com conta criada automaticamente
- [x] Login com JWT (por e-mail ou CPF)
- [x] Limite de tentativas de login: 5 senhas erradas bloqueiam por 15 minutos
- [x] Consulta de saldo
- [x] Depósito simulado (até R$ 10.000,00 por vez)
- [x] Transferência entre contas, com confirmação do destinatário e limite noturno
- [x] Extrato com filtro por período e paginação
- [x] Reabrir o comprovante de qualquer transação a partir do extrato
- [x] Perfil: alterar nome e e-mail, com telefone e endereço opcionais
- [x] Foto de perfil, reduzida no navegador antes do envio
- [x] Alterar senha, sair dos outros dispositivos, baixar os próprios dados e encerrar a conta

### Próximas versões

- [x] Pix simulado, com chaves
- [x] Comentário opcional em transferências e Pix, visto pelos dois lados
- [x] Contatos salvos, com apelido, e destinatários recentes
- [x] Limite diário de transferência, ajustável
- [x] Painel de resumo, por mês ou por ano: gastos por categoria, o que entrou e saiu, evolução do saldo e para quem você mais enviou
- [x] Categoria particular nas transferências e no Pix, com filtro no extrato
- [x] Notificações: dinheiro recebido e mudanças de segurança, com o atalho "Não foi você?"
- [x] Notificações no celular e no computador, mesmo com o site fechado (Web Push)
- [x] Painel de administração: achar contas, bloquear e desbloquear com motivo, estornar transferências e um registro de tudo o que os administradores fazem

## Decisões técnicas

### Consistência do dinheiro

- **Dinheiro sem `double`:** os valores usam `BigDecimal` no Java e `DECIMAL(19,2)` no MySQL. Com `double`, `0.10 + 0.20` dá `0.30000000000000004`; há um teste que confere que aqui dá `0.30`.
- **Transferência atômica:** débito, crédito e registro acontecem na mesma transação do banco. Um teste faz o banco falhar de propósito ao gravar o crédito, depois do débito já feito, e confere que nada sobra: nem débito, nem transação, nem lançamento.
- **Regras também no banco:** `CHECK (saldo >= 0)`, `CHECK (valor > 0)`, chaves únicas e chaves estrangeiras. Mesmo que o código tenha um bug, o banco recusa um saldo negativo.
- **Histórico imutável:** transações e lançamentos nunca são editados nem apagados. As entidades usam `@Immutable` e os repositórios delas só têm `save` e `find`: código que tente apagar um lançamento nem compila.

### Concorrência

- **Travas em ordem crescente de id:** as duas contas são travadas (`SELECT ... FOR UPDATE`) antes da operação, sempre em ordem crescente de id. Transferências simultâneas na mesma conta passam uma de cada vez, e "Maria → João" ao mesmo tempo que "João → Maria" não gera deadlock: com 40 idas e voltas simultâneas, nenhum erro. Tirando a ordenação de propósito, o mesmo teste falha com deadlock.
- **Idempotência:** cada operação leva uma chave única no cabeçalho `Idempotency-Key` (o padrão usado por Stripe e Adyen). Repetir a requisição devolve o comprovante original, com o cabeçalho `Idempotent-Replayed: true`; a mesma chave com outros dados devolve 409. Como a conta fica travada, uma repetição simultânea espera a primeira terminar e então a encontra.
- **`READ COMMITTED` nas operações de dinheiro:** cada consulta enxerga o que outras transações já confirmaram, o que importa para achar uma chave de idempotência recém-gravada.

### Segurança

- **Conta de origem segura:** ela vem sempre do usuário autenticado (anotação `@UsuarioLogado`), nunca da URL ou do corpo da requisição.
- **JWT sem dados pessoais:** o token leva só o id do usuário e vale 10 minutos. O conteúdo de um JWT pode ser lido por qualquer um; a assinatura só impede que seja alterado.
- **Token não criptografado (sem JWE), por escolha:** como o token carrega só o id e trafega por HTTPS, criptografá-lo protegeria pouco. O risco real é o roubo do token inteiro, reduzido pela validade curta e pela escolha de onde o front guarda o token.
- **Refresh token com rotação e detecção de roubo:** o token de acesso fica só na memória do front; o refresh token vai num cookie `HttpOnly`, `Secure` e `SameSite=Strict`, que o JavaScript não consegue ler. A cada renovação ele é trocado por um novo. Se um token já usado aparece de novo, alguém tem uma cópia: a sessão inteira é revogada. Duas abas renovando juntas não contam como roubo (há uma janela de 10 segundos, e o token é travado durante a renovação). No banco fica só o hash SHA-256 de cada token.
- **Sessão de banco:** 10 minutos sem usar o app encerram a sessão; mesmo usando, o máximo é de 8 horas.
- **Trocar a senha derruba os outros dispositivos:** se alguém entrou com a senha antiga, trocá-la só adianta se essa pessoa também sair. Os outros dispositivos não renovam mais a sessão; o token de acesso que já têm vale até vencer, em cerca de 10 minutos. É o preço de não consultar o banco a cada requisição.
- **Ordem de travas também nas sessões (usuário → conta → token):** renovar a sessão, trocar a senha e "sair dos outros dispositivos" travam primeiro o usuário. Num teste com 8 aparelhos renovando enquanto o dono os derruba, nenhuma sessão escapa e nada trava. Sem essa ordem, o mesmo teste falha com deadlocks.
- **Trocar o e-mail pede a senha:** ele também é o login, então quem pegar um celular desbloqueado não consegue tomar a conta. A senha é conferida antes de verificar se o e-mail novo já tem dono.
- **Upload nunca é confiável:** o nome do arquivo e o `Content-Type` não provam nada, então a API abre a imagem, recorta e desenha um JPEG novo de 256×256. Os bytes recebidos nunca são guardados, o que descarta scripts escondidos e a localização (GPS) que o celular grava nas fotos. As dimensões declaradas são conferidas antes de abrir a imagem, então um PNG minúsculo que diz ter 50.000 × 50.000 pixels não esgota a memória do servidor. Os testes cobrem cada um desses arquivos.
- **Foto guardada no banco, por escolha:** ela ocupa poucos KB, e hospedagens gratuitas costumam apagar o disco a cada reinício. Fica em tabela própria, para ler um usuário nunca carregar uma imagem. Em escala maior, o lugar certo seria um armazenamento de objetos, como o S3. Só o dono vê a própria foto.
- **Senha errada numa confirmação dá 422, não 401:** para o front, 401 significa "token vencido"; ele renovaria a sessão e repetiria o pedido sozinho, gastando duas tentativas. Esses erros contam no mesmo limite do login.
- **Encerrar a conta mantém o histórico:** exige a senha e saldo zero, e mantém todas as transações, porque o extrato da outra pessoa depende desses lançamentos. A conta é travada antes de ler o saldo, então um depósito que chega no mesmo instante nunca se perde.
- **Baixar os próprios dados (LGPD):** cadastro e histórico completo em JSON. O CPF sai mascarado até ali, porque a rota pede só o token de acesso.
- **Login sem revelar cadastros:** e-mail/CPF inexistente e senha errada dão a mesma resposta. Um dos testes roda fora de uma transação única, de propósito: os testes com `@Transactional` escondiam um erro que só aparecia no commit, em que um e-mail inexistente dava 500 em vez de 401.
- **Limite de tentativas de login:** 5 senhas erradas seguidas bloqueiam o login por 15 minutos (HTTP 429 com `Retry-After`). Erros pelo e-mail e pelo CPF somam juntos, e a linha do usuário é travada durante o login, para que tentativas simultâneas não escapem do limite. Ressalva consciente: quem souber o e-mail de alguém pode bloquear o login dessa pessoa por 15 minutos.
- **Limite por endereço, contra robôs:** no máximo 30 logins ou cadastros com erro a cada 15 minutos, e 5 contas novas por hora, do mesmo endereço de internet. Isso impede testar uma senha comum em muitas contas, o que o limite por usuário nunca perceberia. Só os erros contam, então uma sala inteira atrás do mesmo endereço consegue entrar. Falsificar o `X-Forwarded-For` não adianta: o Caddy descarta o que o cliente manda, e o CI confere isso. A contagem fica na memória, o que basta para uma API só; com várias, seria preciso um armazenamento comum, como o Redis.
- **Limites de transferência:** das 6h às 20h (horário de Brasília), cada conta tem o seu limite diário, que começa em R$ 20.000,00. À noite, a soma é limitada a R$ 10.000,00 ou ao limite da conta, o que for menor. Somar, e não limitar cada transferência, é o que protege de fato.
- **Diminuir o limite vale na hora; aumentar leva 24 horas:** quem pega um celular desbloqueado, mesmo sabendo a senha, não consegue aumentar o limite e esvaziar a conta em seguida. Voltar ao limite antigo depois de diminuir também espera. Nenhuma tarefa agendada ativa o aumento: quem lê o limite compara a hora marcada com o relógio.
- **A chave Pix vem sempre do cadastro da própria pessoa:** a requisição leva só o tipo da chave. Se levasse o valor, qualquer um registraria o e-mail de outra pessoa e receberia no lugar dela. Limite conhecido: um banco real confirma a posse com um código por e-mail ou SMS, que este projeto não envia.
- **O Pix vai para a conta que a pessoa viu:** a transferência leva a conta mostrada na confirmação. Se a chave mudou de dono nesse meio-tempo, a resposta é 409, em vez de pagar um estranho.
- **O contato guarda a conta, e não a chave Pix usada para achá-la:** uma chave pode ser excluída e cadastrada por outra pessoa, e meses depois "Mãe" apontaria para um estranho. A conta nunca troca de dono. Assim também ninguém fica com o CPF, o e-mail ou o telefone guardado na lista dos outros. A confirmação mostra sempre o nome verdadeiro do titular, nunca o apelido.
- **O comentário é limpo antes de ser salvo:** até 140 caracteres, numa linha só, sem caracteres invisíveis de controle. Alguns deles invertem a direção do texto na tela, e quem recebe leria algo diferente do que foi enviado.
- **A busca de destinatário não serve para colher nomes:** 20 buscas sem resultado bloqueiam as próximas por até uma hora. A chave vai no corpo da requisição, nunca na URL, onde um CPF ficaria em logs e no histórico do navegador.
- **Um campo só para conta ou chave Pix:** a tela reconhece o que foi digitado. Um CPF e um celular têm 11 dígitos, e alguns números valem como os dois; nesse caso ela pergunta, em vez de adivinhar.
- **Confirmação do destinatário:** antes de transferir, `GET /contas/{numero}` mostra nome, CPF mascarado, instituição, agência e conta, como a tela do Pix. Contas que não podem receber não têm os dados expostos.
- **Comprovante sem saldo:** o comprovante de transferência mostra as duas partes, mas não o saldo de ninguém, porque é feito para ser compartilhado.
- **Transação de outra pessoa dá 404, não 403:** assim ninguém descobre quais ids existem.
- **Status da conta:** conta `BLOQUEADA` faz login e consulta, mas não movimenta dinheiro; conta `ENCERRADA` não faz login.

### Extrato e desempenho

- **Sem N+1:** o extrato é uma consulta só, com projeção direta para um record. Um teste conta as consultas com as estatísticas do Hibernate: são sempre 3, com 5 ou com 50 lançamentos. Na versão ingênua (buscar entidades e navegar pelos relacionamentos), seriam 37 consultas para 30 itens.
- **Índice certo, conferido com `EXPLAIN`:** o índice `(conta_id, data_hora, id)` atende a consulta inteira, lido de trás para frente (`Backward index scan`) para já sair na ordem "mais recente primeiro". Com 400 mil lançamentos, uma página do extrato leva menos de 1 ms.
- **Datas no horário de Brasília:** "dia 18" é de 00:00 a 23:59 em Brasília, mesmo com o banco em UTC. A consulta usa um intervalo semiaberto (`>= início` e `< fim`), sem a brecha do "até 23:59:59".
- **Quem soma é o banco:** o resumo faz poucas consultas, que devolvem linhas já prontas, em vez de cada lançamento da conta. Os dias e meses dos gráficos vão para o MySQL como uma lista em JSON, que o `JSON_TABLE` transforma em tabela, e uma consulta responde por todos. As fronteiras são calculadas no horário de Brasília: um Pix das 22h do dia 31 não aparece no mês seguinte, como aconteceria com `MONTH(data_hora)` em UTC. Tudo é lido no mesmo instantâneo do banco, então as partes sempre somam o total.
- **A categoria fica fora da transação:** transações nunca são editadas, mas a pessoa pode mudar de ideia sobre a categoria. Ela mora numa tabela própria, só quem enviou vê, e é apagada quando a conta é encerrada.
- **O aviso faz parte da operação:** ele é gravado na mesma transação do banco que a transferência, o login ou a troca de senha que o causou, então nunca anuncia algo que foi desfeito. Os métodos que criam avisos se recusam a rodar fora de uma transação.
- **Avisos com data no futuro:** um aumento de limite leva 24 horas. O aviso de que ele já vale é gravado no pedido, com a data do dia seguinte, e fica escondido até lá: nenhuma tarefa precisa acordar para enviá-lo. Cancelar o aumento apaga o aviso.
- **Pouco se guarda sobre os logins:** o aviso diz "Chrome no Windows", nunca o endereço IP nem o User-Agent completo, e tudo é apagado depois de 90 dias.
- **Web Push sem biblioteca:** a criptografia da RFC 8291 e a assinatura VAPID usam só o que vem no Java 21, e um teste confere o resultado com o exemplo da própria RFC, byte a byte. Outro teste faz o papel do celular: um serviço de push falso recebe a mensagem, e o teste a decifra.
- **O servidor só chama serviços de push conhecidos:** o endereço vem do navegador, então, sem uma lista (Apple, Google, Mozilla e Microsoft, só HTTPS), qualquer um faria o servidor chamar o endereço que quisesse (SSRF).
- **A API não tem internet:** ela mora numa rede interna, e a única saída é um proxy minúsculo (tinyproxy, 32 MB) que só deixa passar HTTPS para os quatro serviços de push. Se a API um dia fosse invadida, ainda assim não conseguiria mandar dados para lugar nenhum. A lista de liberados existe duas vezes: no código e na rede.
- **O estorno nunca reescreve a história:** ele é uma transação nova, no sentido contrário, que aponta para a original. Um `UNIQUE` nessa ligação faz o próprio banco recusar um segundo estorno, e dez tentativas ao mesmo tempo deixam passar exatamente uma. Funciona mesmo com a conta de quem recebeu bloqueada, que é o caso típico de golpe: bloqueia o golpista e devolve o dinheiro à vítima. Se o dinheiro já foi gasto, é recusado, dizendo quanto falta; o saldo nunca fica negativo.
- **O papel de administrador é conferido a cada pedido:** ele não vai no token, então tirar o papel vale na hora, e não só quando o token vencer. Quem não é administrador recebe 404 na área inteira, como se ela não existisse. O único jeito de virar administrador é um comando rodado no servidor (`scripts/servidor/admin.sh`).
- **O administrador também deixa rastro:** cada bloqueio, desbloqueio e estorno fica guardado com o motivo, e também cada vez que ele só olha o extrato ou um comprovante de alguém. Como as transações, esse registro nunca é alterado nem apagado.
- **O push sai depois da confirmação:** numa outra thread, então uma transferência nunca espera a Apple. Uma transferência desfeita nunca chega ao celular, e o `SKIP LOCKED` impede que dois envios mandem o mesmo aviso duas vezes.
- **Gráficos sem biblioteca:** são HTML, CSS e SVG. Cada mês é um botão de verdade, e a linha do saldo é comandada por um `<input type="range">`, então teclado, toque e leitor de tela funcionam. As cores das categorias se distinguem em qualquer combinação, inclusive para daltônicos, e todo gráfico tem os números em texto.
- **Paginação estável:** a ordem desempata por id, então lançamentos no mesmo instante nunca se repetem nem somem entre uma página e outra. A resposta usa um DTO próprio, não o `Page` do Spring, para o contrato da API não mudar com as versões.
- **Limite conhecido:** a paginação por número de página precisa contar o total de itens. Para uma conta pessoal, isso é rápido; em escala maior, o próximo passo seria paginação por cursor.

### Produção

- **Uma entrada só:** apenas o Caddy, que entrega o site e repassa `/api`, tem portas abertas. A API e o MySQL ficam numa rede interna do Docker, sem caminho para a internet em nenhum sentido; a única saída da API é o proxy das notificações, descrito abaixo.
- **HTTPS por padrão:** o Caddy pede e renova o certificado sozinho, redireciona `http://` e envia HSTS, para o navegador nunca mais tentar o endereço inseguro.
- **Content-Security-Policy rígida:** tudo é proibido, e só os arquivos do próprio site são liberados, sem `unsafe-inline`. Um script injetado não roda, e não há para onde mandar dados roubados.
- **Containers com o mínimo de privilégio:** a API roda sem ser root, com disco somente leitura e sem capacidades do Linux. A imagem final não tem compilador nem código-fonte.
- **Cabe num servidor de 1 GB:** cada container tem limite de memória, com MySQL e JVM ajustados para isso. Os quatro juntos usam cerca de 680 MB.
- **Backup que foi restaurado de verdade:** uma cópia diária, guardada por 7 dias. A restauração foi testada estragando o banco de propósito, e um arquivo danificado é recusado antes de mexer em qualquer coisa. Limite conhecido: as cópias ficam na mesma máquina.
- **Cada push é conferido do zero:** o GitHub Actions roda os testes, constrói as imagens, sobe o sistema inteiro numa máquina limpa e confere de fora redirecionamento, cabeçalhos, cookies e um cadastro completo. Esse script pegou um erro real durante o desenvolvimento: o endpoint de saúde estava acessível pela internet.

### Organização da API

- **Camadas:** controller, service, repository e DTO. As entidades nunca saem na API.
- **400 × 422:** 400 quando a requisição está malformada (valor negativo, 3 casas decimais, cabeçalho faltando); 422 quando ela está correta, mas uma regra de negócio impede (saldo insuficiente, conta bloqueada).
- **Erros padronizados:** todas as respostas de erro seguem o formato `ProblemDetail` (RFC 9457), com mensagens em português, centralizadas num `@RestControllerAdvice`.
- **Número de conta com dígito verificador:** seis dígitos aleatórios e um dígito calculado por módulo 11 (ex.: `482913-1`), validado por uma anotação própria do Bean Validation (`@NumeroDeConta`).
- **Relógio injetável:** as regras que dependem de hora usam um `Clock`, então os testes simulam 23h ou 2h da manhã a qualquer hora do dia.

## Fácil de experimentar

- **Dados de cadastro inventados num clique:** ninguém deveria digitar o próprio CPF no projeto de um desconhecido. O botão sorteia um nome, um CPF que passa nos dígitos verificadores, um endereço em `example.com` (reservado para exemplos) e uma senha.
- **Uma conta de demonstração que só recebe:** criada quando a API sobe, com uma senha aleatória que ninguém conhece. Um login compartilhado seria renomeado ou encerrado pelo primeiro visitante.

## Modelo de dados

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

Uma transferência gera uma transação e dois lançamentos: um débito na origem e um crédito no destino. Um depósito gera uma transação e um lançamento. O extrato é a lista de lançamentos da conta.

## API

Todas as rotas ficam sob o prefixo `/api` (ex.: `/api/auth/login`), para o front e a API poderem morar no mesmo endereço.

Documentação interativa (Swagger): `http://localhost:8080/api/swagger-ui.html`

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/auth/cadastro` | Cria o usuário e a conta, e devolve o token |
| `POST` | `/auth/login` | Autentica por e-mail ou CPF e devolve o token; bloqueia após 5 erros |
| `POST` | `/auth/refresh` | Renova o token de acesso usando o cookie de sessão (com rotação) |
| `POST` | `/auth/logout` | Encerra a sessão no servidor e apaga o cookie |
| `POST` | `/auth/senha` | Troca a senha e encerra as sessões nos outros dispositivos |
| `POST` | `/auth/sessoes/encerrar-outras` | Sai de todos os dispositivos, menos do atual |
| `POST` | `/auth/encerrar-conta` | Encerra a conta (pede a senha e exige saldo zero) |
| `GET` `PATCH` | `/perfil` | Mostra os dados cadastrais; altera nome e/ou e-mail (o e-mail exige a senha atual) |
| `PUT` `DELETE` | `/perfil/telefone` | Grava ou exclui o telefone |
| `PUT` `DELETE` | `/perfil/endereco` | Grava ou exclui o endereço |
| `GET` `PUT` `DELETE` | `/perfil/foto` | Mostra, grava ou exclui a foto de perfil |
| `GET` | `/perfil/meus-dados` | Baixa o cadastro e o histórico completo em JSON |
| `GET` | `/conta` | Agência, número, saldo e status da conta |
| `POST` | `/depositos` | Depósito simulado (exige `Idempotency-Key`) |
| `GET` | `/contas/{numero}` | Mostra quem vai receber, antes de confirmar uma transferência |
| `POST` | `/transferencias` | Transfere para outra conta (exige `Idempotency-Key`) |
| `GET` `POST` | `/pix/chaves` | Lista e cadastra chaves Pix (até 5) |
| `DELETE` | `/pix/chaves/{id}` | Exclui uma chave Pix |
| `POST` | `/pix/consultas` | Mostra de quem é uma chave, antes de confirmar |
| `POST` | `/pix/transferencias` | Transfere por chave Pix (exige `Idempotency-Key`) |
| `GET` | `/resumo` | Totais, categorias, destinatários e saldo de um mês (`?mes=2026-12`) ou de um ano (`?ano=2026`) |
| `PUT` | `/transacoes/{id}/categoria` | Escolhe ou troca a categoria de uma transferência enviada |
| `GET` | `/notificacoes` | Avisos dos últimos 90 dias, de 20 em 20 |
| `GET` | `/notificacoes/nao-lidas` | Quantidade de avisos não lidos |
| `PUT` | `/notificacoes/lidas` | Marca como lidos todos até um certo aviso |
| `GET` | `/push/chave-publica` | Chave VAPID para o navegador se inscrever |
| `POST` `DELETE` | `/push/inscricoes` | Liga ou desliga os avisos neste aparelho |
| `GET` | `/admin/contas` | (admin) Procura contas por nome, e-mail, CPF ou número |
| `GET` | `/admin/contas/{numero}` `/extrato` | (admin) Uma conta, o histórico e o extrato dela |
| `POST` `DELETE` | `/admin/contas/{numero}/bloqueio` | (admin) Bloqueia ou desbloqueia, com motivo |
| `GET` | `/admin/transacoes/{id}` | (admin) Qualquer comprovante |
| `POST` | `/admin/transacoes/{id}/estorno` | (admin) Estorna uma transferência |
| `GET` | `/admin/acoes` | (admin) O registro de tudo o que os administradores fizeram |
| `GET` `POST` | `/contatos` | Contatos salvos e destinatários recentes; salva um contato |
| `PUT` `DELETE` | `/contatos/{id}` | Renomeia ou exclui um contato |
| `GET` | `/limites` | O limite atual, quanto já foi usado e quanto resta |
| `PUT` | `/limites/diario` | Altera o limite diário |
| `GET` | `/extrato` | Lançamentos da conta, com filtro por período (`inicio`, `fim`) e paginação (`pagina`, `tamanho`) |
| `GET` | `/transacoes/{id}` | Reabre o comprovante de uma transação |

## Estrutura

```text
vintem-bank/
├── backend/             API em Java com Spring Boot
├── frontend/            Interface em React com TypeScript (Vite, Tailwind CSS)
├── docs/                Capturas de tela
├── scripts/             Instalação do servidor, atualização, backup e conferência do site
├── docker-compose.yml   MySQL para desenvolvimento
├── docker-compose.prod.yml  O sistema inteiro, como em produção
├── README.md            Este documento, em inglês
└── README.pt-BR.md      Este documento, em português
```

## Como rodar

### Pré-requisitos

- Java 21
- Node.js 20.19+ (para o front-end)
- Docker Desktop (com a virtualização ligada na BIOS)
- Não precisa instalar o Maven: o projeto usa o Maven Wrapper (`mvnw`), que baixa a versão certa sozinho.

### Passo a passo

1. Copie o arquivo de variáveis e troque as senhas e o `JWT_SECRET`:

   ```bash
   cp .env.example .env
   ```

   Para gerar um `JWT_SECRET` aleatório (Git Bash): `openssl rand -base64 48`

   Os avisos no celular são opcionais. Para ligá-los, gere as chaves com `node scripts/gerar-chaves-push.mjs` e cole as duas linhas no `.env`.

2. Suba o MySQL:

   ```bash
   docker compose up -d
   ```

3. Rode a API (na pasta `backend`):

   ```bash
   cd backend
   ./mvnw spring-boot:run      # no Windows (PowerShell/CMD): .\mvnw.cmd spring-boot:run
   ```

   Ao subir, o Flyway cria as tabelas automaticamente. A API fica em `http://localhost:8080/api` e o Swagger em `http://localhost:8080/api/swagger-ui.html`.

4. Rode o front-end (em outro terminal, na pasta `frontend`):

   ```bash
   cd frontend
   npm install
   npm run dev
   ```

   Abra `http://localhost:5173`. Em desenvolvimento, o Vite repassa `/api` para a API na porta 8080, então o navegador enxerga um endereço só: o cookie de sessão funciona e não é preciso configurar CORS.

### O sistema inteiro em containers

Para rodar exatamente como em produção, só com o Docker instalado:

```bash
cp .env.prod.example .env.prod      # e preencha as senhas
docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build
```

Abra `https://vintem.localhost`. O navegador avisa sobre o certificado porque, no computador local, quem o emite é o próprio Caddy. Para conferir tudo de fora:

```bash
bash scripts/verificar-producao.sh https://vintem.localhost --completo
```

### Num servidor

Num Ubuntu novo, com as portas 80 e 443 abertas e um domínio apontando para ele:

```bash
git clone https://github.com/spptz/vintem-bank.git && cd vintem-bank
bash scripts/servidor/preparar.sh seu-dominio.com   # Docker, swap, segredos e backup diário
bash scripts/servidor/atualizar.sh                  # baixa a última versão e sobe o site
```

O servidor não compila nada: ele baixa as imagens que o GitHub Actions acabou de testar. Rode `atualizar.sh` de novo a cada versão; ele faz um backup do banco antes. `VERSAO=<commit>` volta a uma versão anterior, e `restaurar.sh` recupera um backup.

### Testes

```bash
cd backend
./mvnw test
```

São 430 testes: de unidade (JUnit e Mockito, sem banco) e de integração, que sobem a aplicação inteira contra um MySQL descartável no Docker (Testcontainers). Sem Docker, os de integração são pulados.

## Etapas

- [x] Estrutura do projeto, Docker Compose e migrations
- [x] Cadastro, login e JWT
- [x] Limite de tentativas de login
- [x] Depósito e saldo
- [x] Transferência, com testes de concorrência
- [x] Extrato
- [x] Refresh token com rotação
- [x] Front-end: cadastro e login, com renovação silenciosa da sessão
- [x] Front-end: tela inicial (saldo e últimos lançamentos)
- [x] Front-end: extrato e transferência
- [x] Perfil e segurança da conta: API
- [x] Front-end: perfil e segurança da conta
- [x] Foto de perfil
- [x] Preparação para produção: containers, HTTPS obrigatório, cabeçalhos de segurança e CI
- [x] Publicado na Azure
- [x] Pix e limite diário: API
- [x] Front-end: Pix, comentário e limite diário
- [x] Contatos salvos e destinatários recentes
- [x] Painel de resumo com gráficos e categorias
- [x] Notificações
- [x] Painel de administração e estorno

## Autor

Feito por **Lucas Erick**, estudante de Engenharia de Software na PUC Minas.

## Licença

[MIT](LICENSE): use, altere e compartilhe o código à vontade, mantendo o aviso de copyright. Ele vem sem garantia nenhuma.
