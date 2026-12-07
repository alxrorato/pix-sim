# Cadastro e Login do Cliente

**Como cliente, quero me cadastrar e fazer login, para acessar minhas contas com segurança.**

## Regras e Exemplos

### Regra: Deve cadastrar um novo cliente criando Titular + acesso numa única operação, com e-mail único e papel `CLIENTE` (RN-AUT-01)

O cadastro cria o `Titular` (sem KYC) e a credencial de acesso. Nenhuma `Conta` bancária é aberta aqui. O e-mail é o identificador único do acesso. Antes de validar e de checar unicidade ele é normalizado (sem espaços nas pontas e em minúsculas), de modo que `  Ana@Exemplo.COM ` e `ana@exemplo.com` são o mesmo e-mail.

- **Exemplo:** O caso em que um e-mail ainda não usado, com senha válida e dados de titular válidos, resulta em titular e acesso criados, papel `CLIENTE`, acesso ativo e nenhuma conta bancária.
- **Contraexemplo:** O caso em que o e-mail já pertence a um acesso existente → cadastro rejeitado (`EMAIL_JA_CADASTRADO`), nada é criado.
- **Contraexemplo:** O caso em que o e-mail é ausente ou está em branco → cadastro rejeitado (`EMAIL_INVALIDO`), nada é criado.

---

### Regra: Deve exigir documento do titular válido, único no sistema e coerente com o tipo de pessoa (RN-AUT-02)

Reaproveita a validação de dígitos verificadores de `RN-CH-05`. PF usa CPF; PJ usa CNPJ.
O documento é uma **string alfanumérica sem máscara**: o CNPJ passou a aceitar letras (A-Z) nas 12 primeiras posições,
mantendo os 2 dígitos verificadores numéricos. CNPJ numérico antigo continua válido.

| Tipo | Documento | Dígitos verificadores | Já cadastrado? | Resultado |
|---|---|---|---|---|
| PF | CPF `52998224725` | Válidos | Não | Aceito |
| PJ | CNPJ numérico `11222333000181` | Válidos | Não | Aceito |
| PJ | CNPJ alfanumérico `12ABC34501DE35` | Válidos | Não | Aceito |
| PF | CPF | Inválidos | — | `DOCUMENTO_INVALIDO` |
| PJ | CNPJ alfanumérico `12ABC34501DE36` | Inválidos | — | `DOCUMENTO_INVALIDO` |
| PF | CPF | Válidos | Sim | `DOCUMENTO_JA_CADASTRADO` |
| PF | CNPJ | Válidos | Não | `DOCUMENTO_INCOMPATIVEL` |

A última linha é o limite: o documento precisa casar com o tipo de pessoa (PF exige CPF, 11 dígitos numéricos;
PJ exige CNPJ, 14 caracteres alfanuméricos).

**Normalização antes de validar e de checar unicidade:** remover máscara (`.`, `/`, `-`) e converter letras para maiúsculas.
Assim `12.abc.345/01de-35` e `12ABC34501DE35` são o mesmo documento (`DOCUMENTO_JA_CADASTRADO` na segunda tentativa).

---

### Regra: Deve exigir que a senha atenda à política mínima: tamanho mínimo e não ser senha comum (RN-AUT-03)

| Senha | Tamanho (mínimo configurável) | É senha comum? | Resultado |
|---|---|---|---|
| `Un1corn!oVerde#42` | Acima do mínimo | Não | Aceita |
| `Abc1!x` | Abaixo do mínimo | Não | `SENHA_FRACA` |
| `Senha@12345678` | Acima do mínimo | Sim (lista interna) | `SENHA_FRACA` |

A senha nunca é armazenada nem registrada em texto puro.

---

### Regra: Deve autenticar quando e-mail e senha estiverem corretos e o acesso ativo, emitindo token de acesso de vida curta que identifica o titular (RN-AUT-04)

O token tem validade de até 15 minutos e não contém dado pessoal (CPF, e-mail). Não há refresh token nesta história.

- **Exemplo:** O caso em que e-mail e senha corretos, com acesso ativo, resultam em token de acesso emitido.
- **Contraexemplo:** O caso em que a senha está correta mas o acesso está bloqueado (RN-AUT-06) → login negado, nenhum token emitido.

---

### Regra: Deve responder a qualquer falha de credencial de forma genérica e indistinguível, sem revelar se o usuário existe (RN-AUT-05)

| Cenário | Resposta |
|---|---|
| Senha incorreta | `401` "credenciais inválidas", tempo de resposta equivalente |
| E-mail inexistente | `401` "credenciais inválidas", idêntica à de senha incorreta |

A linha "e-mail inexistente" é o limite: a resposta não pode diferir da de senha errada em corpo, código nem tempo (anti-enumeração).

---

### Regra: Deve bloquear o acesso por 15 minutos após 5 falhas consecutivas de login, zerando o contador a cada sucesso (RN-AUT-06)

Durante o bloqueio a resposta continua genérica (RN-AUT-05). Os valores (5 e 15 min) são configuráveis.

| Falhas consecutivas | Próxima tentativa |
|---|---|
| 1 a 4 | Login normal (a senha é avaliada) |
| 5 | Acesso bloqueado por 15 min, mesmo com senha correta |
| Sucesso antes da 5ª falha | Contador zerado |

---

### Regra: Deve expirar a sessão ao fim da validade do token, exigindo nova autenticação (RN-AUT-07)

- **Exemplo:** O caso em que uma requisição com token dentro da validade (até 15 min) é aceita.
- **Contraexemplo:** O caso em que uma requisição com token expirado é negada (`401`), sem renovação automática.

---

## Decisões definidas (para implementação)

- **O que o cadastro cria:** `Titular` (nome, tipo PF/PJ, documento) + acesso (`usuario`) numa única operação, sem KYC. Papel padrão `CLIENTE`. Nenhuma `Conta` bancária é aberta.
- **Documento alfanumérico:** `documento` é `String` normalizada (sem máscara, maiúsculas), coluna `VARCHAR(14)` com `UNIQUE`; nunca tipo numérico.
  Dígitos verificadores do CNPJ calculados sobre o valor ASCII do caractere menos 48 (algoritmo oficial da Receita; exemplo oficial `12ABC34501DE35`).
- **Identificador de login:** e-mail, único por acesso.
- **Força bruta:** bloqueio de 15 min após 5 falhas consecutivas, configurável. Rate limit por IP e por login (Redis/Bucket4j) é salvaguarda de infraestrutura.
- **Refresh token:** fora desta história (fase posterior, conforme `security.md`). Apenas access token de vida curta (<= 15 min), assinatura assimétrica via classes do Spring Security.
- **IDs `RN-AUT-01` a `RN-AUT-07`:** registrados em `docs/dominio/premissas-seguranca.md`.
- **Cadastro duplicado:** o cadastro revela `EMAIL_JA_CADASTRADO` e `DOCUMENTO_JA_CADASTRADO`; o login, ao contrário, é anti-enumeração.
- **Fora do escopo:** abertura de conta bancária; autorização por propriedade do recurso (401/403/404) e leitura das contas, que pertencem às histórias de cada recurso; confirmação de posse de e-mail; logout/revogação; recuperação de senha; MFA.
