# Segurança

## Autenticação (login próprio + JWT)
O próprio PixSim emite os tokens, no módulo `identidade`. Decisão e alternativas em `docs/adr/0002-autenticacao.md`.
O resto da API continua sendo um **OAuth2 Resource Server** (valida JWT em todo endpoint), então a emissão
pode ser trocada por um provedor externo no futuro sem mexer nos demais módulos.

**Endpoints públicos (únicos):** `POST /api/v1/auth/cadastro`, `POST /api/v1/auth/login`, `POST /api/v1/auth/refresh`,
`/actuator/health/**` e a documentação OpenAPI em perfil `local`.

**Credenciais**
- Tabela `usuario` (id, titular_id, e-mail/login, `senha_hash`, papel, status, tentativas_falhas, bloqueado_ate).
- Hash com `DelegatingPasswordEncoder` do Spring Security (Argon2 ou BCrypt). Nunca MD5/SHA simples, nunca senha em log.
- Política mínima de senha (tamanho, bloqueio de senhas comuns).
- Login com erro responde mensagem **genérica** ("credenciais inválidas"), sem revelar se o usuário existe. Tempo de resposta equivalente.
- Proteção contra força bruta: rate limit por IP e por login (Redis/Bucket4j) + bloqueio temporário após N falhas.

**Emissão e validação do token**
- Usar as classes do Spring Security (`NimbusJwtEncoder`/`JwtDecoder`). **Não implementar criptografia à mão.**
- Assinatura **assimétrica** (RS256 ou ES256). A chave privada vem de variável de ambiente/segredo, nunca do repositório.
  Incluir `kid` no header para permitir rotação de chave.
- Claims: `iss`, `sub` (id do usuário), `titularId`, `roles`, `iat`, `exp`, `jti`. Sem dado pessoal (CPF, e-mail) no token.
- Access token com vida curta (<= 15 min). Validação de assinatura, `iss`, `exp`.
- Refresh token (fase posterior): opaco, aleatório, guardado **apenas como hash** no banco, de uso único com **rotação**
  e detecção de reuso (reuso revoga a família). Validade de dias, não semanas.
- Logout/revogação: o access token expira sozinho; o refresh token é revogado no banco. Lista de `jti` revogados no Redis é opcional.
- O `titularId` vem sempre do token, nunca do corpo da requisição.

## Autorização
- Papéis: `CLIENTE` e `ANALISTA_MED` (único com acesso a análise de contestação). O papel vem do banco no login e é gravado no token.
- Regra de propriedade: o titular só lê/movimenta **as próprias contas e chaves**. A checagem acontece na camada
  `application` (caso de uso), não só no controller. Vazar dado de outro titular é bug crítico.
- Acesso negado a recurso de terceiro responde `404` (não `403`), para não confirmar a existência do recurso.
- Autorização por método com `@PreAuthorize` para papéis; propriedade verificada explicitamente no caso de uso.

## Regras específicas do Pix que viram segurança
- `Idempotency-Key` é **escopada ao titular autenticado** (chave única = `titular_id + chave`). Sem isso, um usuário
  poderia colidir ou ler resposta de outro.
- `X-Device-Id` é tratado como dado do cliente, não prova de identidade. Serve às regras RN-LM-05 e RN-AF-04, nunca para autenticar.
- Consulta de chave (DICT) tem **rate limit por titular** (ex.: Bucket4j com Redis) contra enumeração de chaves. Resposta mascara dados (RN-CH-08).
- Limites de valor e antifraude são verificados no servidor. Nunca confiar em valor ou flag vindo do cliente.

## Dados e segredos
- Nenhum segredo no repositório. Local: `.env` (no `.gitignore`) com `.env.example` versionado. CI: GitHub Secrets.
- CPF/CNPJ/e-mail/celular nunca completos em log nem em mensagem de erro (ver `coding-standards.md`).
- Documentos pessoais em repouso: colunas sensíveis protegidas (criptografia de coluna ou, no mínimo, mascaramento nas projeções de leitura). Registrar a escolha em ADR.
- Trilha de auditoria: toda operação que move dinheiro ou altera chave/limite grava quem, quando, de qual dispositivo e `endToEndId`.

## HTTP e proteção da aplicação
- CSRF desabilitado apenas porque a API é stateless com token no header `Authorization`. Sem cookie de sessão.
- CORS com lista explícita de origens. Sem `*`.
- Cabeçalhos de segurança padrão do Spring Security mantidos.
- Validação de entrada com Bean Validation; mensagens de erro sem detalhe interno (`ProblemDetail`, sem stack trace).
- Sem SQL concatenado. Apenas consultas parametrizadas.

## Cadeia de suprimentos
- Dependabot ou Renovate ativo.
- Varredura de dependências e da imagem no CI (ex.: Trivy). Falha crítica quebra o build.
- Imagem Docker roda como usuário não-root.

## Proibido
Segredo ou chave privada em código/commit · JWT sem expiração · senha em texto puro ou em log · criptografia caseira · confiar em `titularId` do corpo · log de dado pessoal completo ·
endpoint do Actuator sensível (`env`, `heapdump`, `beans`) exposto · `permitAll()` genérico para "facilitar".

## Testes de segurança
- Login: sucesso, senha errada, usuário inexistente (mesma resposta), bloqueio após N falhas, rate limit.
- Token: expirado, assinatura inválida, `iss` errado, claim de papel adulterado.
- Teste de integração por endpoint: sem token (401), token de outro titular (404), papel errado (403).
- Teste de que `Idempotency-Key` de um titular não é visível por outro.
- Teste de rate limit na consulta de chave.
