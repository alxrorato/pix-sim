# Premissas de segurança de acesso: PixSim

Documento de referência das regras de negócio de **cadastro e autenticação** (módulo `identidade`).
Complementa `premissas-pix.md`, que cobre as regras do Pix em si. Cada regra tem um ID usado em código, testes, specs e commits.
A implementação técnica (JWT, hash, chaves) segue `.claude/rules/security.md` e `docs/adr/0002-autenticacao.md`.

**Legenda da origem**
- `[BCB]` regra real do Pix (Regulamento/manuais do Banco Central).
- `[SIM]` simplificação deliberada de algo real.
- `[PROJ]` decisão do projeto, sem equivalente normativo.

Todo valor numérico (tamanho de senha, número de falhas, duração de bloqueio, validade do token) fica em
`application.yml` (`pixsim.*`), nunca hardcoded.

---

## 1. Escopo

**Dentro:** cadastro de cliente (Titular + acesso), login por e-mail e senha, emissão de token de acesso de vida curta,
política de senha, resposta anti-enumeração, bloqueio temporário por força bruta, expiração de sessão.

**Fora (por ora):** refresh token (fase posterior), logout/revogação, recuperação de senha, MFA/SSO, KYC,
confirmação de posse de e-mail (ver `RN-CH-09` para chaves), abertura de conta bancária.

## 2. Cadastro e credenciais (`identidade`)

| ID | Regra | Origem |
|---|---|---|
| RN-AUT-01 | O cadastro cria **Titular + acesso numa única operação**, com e-mail único e papel `CLIENTE`. Não abre conta bancária. O e-mail é o identificador de login. | PROJ |
| RN-AUT-02 | O documento do titular (CPF para PF, CNPJ para PJ) deve ter dígitos verificadores válidos (reaproveita `RN-CH-05`), ser **único** no sistema e coerente com o tipo de pessoa. O documento é **alfanumérico** (CNPJ alfanumérico desde 2026), normalizado sem máscara e em maiúsculas antes de validar e de checar unicidade. | PROJ |
| RN-AUT-03 | Política mínima de senha: tamanho mínimo configurável e bloqueio de senhas comuns (lista interna). A senha nunca é guardada nem registrada em texto puro. | PROJ |

## 3. Autenticação e sessão

| ID | Regra | Origem |
|---|---|---|
| RN-AUT-04 | Credenciais corretas e acesso ativo emitem **token de acesso de vida curta** (<= 15 min) que identifica o titular. O token não contém dado pessoal (CPF, e-mail). | PROJ |
| RN-AUT-05 | Toda falha de credencial responde de forma **genérica e indistinguível** ("credenciais inválidas"): senha incorreta e e-mail inexistente não diferem em corpo, código nem tempo de resposta. | PROJ |
| RN-AUT-06 | Após **5 falhas consecutivas** o acesso fica bloqueado por **15 minutos**, mesmo com senha correta. Login bem-sucedido zera o contador. Durante o bloqueio a resposta segue genérica (`RN-AUT-05`). | PROJ |
| RN-AUT-07 | Ao fim da validade do token a sessão expira e exige nova autenticação. Não há renovação automática (sem refresh nesta fase). | PROJ |

## 4. Observações

1. O cadastro **revela** duplicidade (`EMAIL_JA_CADASTRADO`, `DOCUMENTO_JA_CADASTRADO`), decisão pragmática de usabilidade.
   O login, ao contrário, é anti-enumeração (`RN-AUT-05`).
2. Rate limit por IP e por login (Redis/Bucket4j) é salvaguarda de infraestrutura complementar a `RN-AUT-06`;
   os números dele ficam em configuração.
3. Autorização por propriedade do recurso (404 para recurso de terceiro, papéis) pertence às histórias de cada recurso;
   aqui só se garante que o token identifica o titular.
