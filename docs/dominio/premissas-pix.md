# Premissas de domínio: PixSim

Documento de referência das regras de negócio. Cada regra tem um ID usado em código, testes e commits.

**Legenda da origem**
- `[BCB]` regra real do Pix (Regulamento/manuais do Banco Central).
- `[SIM]` simplificação deliberada de algo real.
- `[PROJ]` decisão do projeto, sem equivalente normativo.
- `[VALIDAR]` valor ou prazo que mudou recentemente ou foi visto só em fonte secundária. Confirmar em
  https://www.bcb.gov.br/estabilidadefinanceira/pix antes de tratar como definitivo.

Todo valor numérico (limites, prazos) fica em `application.yml` (`pixsim.*`), nunca hardcoded.

Última revisão das regras: novembro/2026.

---

## 1. Escopo

**Dentro:** contas, chaves Pix, transferência por chave e por dados manuais, QR code estático e dinâmico (fase 2),
liquidação via SPI simulado, devolução, MED simplificado, limites, antifraude básico, ledger e extrato.

**Fora (por ora):** integração real com BCB/DICT/SPI, Pix Automático, Pix Saque/Troco, Pix Parcelado,
Pix Agendado, portabilidade/reivindicação de chave, KYC, front-end, rastreamento do MED em múltiplas camadas.

## 2. Atores
Titular (PF ou PJ) · Conta · **PSP pagador** (o PixSim) · **PSP recebedor** (o PixSim ou um PSP externo simulado) ·
**DICT simulado** (diretório de chaves) · **SPI simulado** (liquidação entre PSPs).

---

## 3. Chaves Pix (`chavepix`)

| ID | Regra | Origem |
|---|---|---|
| RN-CH-01 | Tipos: CPF, CNPJ, e-mail, celular, chave aleatória (EVP). | BCB |
| RN-CH-02 | Uma chave pertence a **uma única conta** no sistema inteiro (unicidade global). | BCB |
| RN-CH-03 | Limite de chaves por conta: **5** para PF e **20** para PJ. | BCB |
| RN-CH-04 | Chave CPF só pode ser registrada se o CPF for o do titular da conta (PF). Chave CNPJ idem para PJ. | BCB |
| RN-CH-05 | Normalização: CPF (somente dígitos)/CNPJ (alfanumérico) - ambos com validação de dígitos verificadores; e-mail em minúsculas; celular `+55DDNNNNNNNNN`; EVP (Endereço Virtual de Pagamento) é UUID v4 gerado pelo sistema. | BCB |
| RN-CH-06 | Só conta **ativa** registra chave. Conta bloqueada/encerrada tem as chaves removidas ou suspensas. | PROJ |
| RN-CH-07 | Exclusão de chave é imediata e libera o valor para registro por outra conta. | PROJ |
| RN-CH-08 | Consulta de chave devolve nome e documento do titular **parcialmente mascarados**, mais dados da conta (ISPB, agência, tipo). | BCB |
| RN-CH-09 | Verificação de posse de e-mail/celular (código de confirmação) é simulada com código fixo ou log. | SIM |

## 4. Transferência (`transferencia`)

| ID | Regra | Origem |
|---|---|---|
| RN-TR-01 | Valor > 0, escala 2, moeda única BRL. Mínimo R$ 0,01. | BCB |
| RN-TR-02 | Pix liquidado é **irrevogável**: não existe cancelar/desfazer. Correção só por **devolução** (nova transação). | BCB |
| RN-TR-03 | Todo Pix tem um `EndToEndId` único de 32 caracteres: `E` + ISPB (8) + data/hora UTC `yyyyMMddHHmm` (12) + sequência alfanumérica (11). | BCB |
| RN-TR-04 | Disponível 24x7x365, sem restrição de dia útil ou feriado. | BCB |
| RN-TR-05 | Meta de liquidação de até 10 segundos. Além disso, a transferência vira `PENDENTE_CONFIRMACAO` e o sistema consulta o SPI simulado. | BCB (SLA) / SIM |
| RN-TR-06 | Intra-PSP (mesmo banco): débito, crédito e lançamentos em **uma transação ACID**. Inter-PSP: reservar saldo, commit, chamar SPI fora da transação, confirmar ou compensar. | PROJ |
| RN-TR-07 | Conta de origem e destino devem estar ativas. Origem = destino é rejeitado. | PROJ |
| RN-TR-08 | `Idempotency-Key` obrigatório em toda iniciação. | PROJ |
| RN-TR-09 | Campo de mensagem opcional, até 140 caracteres. | BCB |
| RN-TR-10 | Formas de iniciação: chave, dados manuais (ISPB/agência/conta/tipo) e QR code. | BCB |

Estados: `PENDENTE → PROCESSANDO → CONCLUIDA → (DEVOLVIDA_PARCIAL | DEVOLVIDA_TOTAL)`; `PROCESSANDO → FALHOU`;
`PROCESSANDO → PENDENTE_CONFIRMACAO → CONCLUIDA | FALHOU`. Transições inválidas lançam exceção.

## 5. Limites e segurança de acesso

| ID | Regra | Origem |
|---|---|---|
| RN-LM-01 | Limites são definidos **por período** (diurno e noturno), por conta. Não há limite por transação. | BCB |
| RN-LM-02 | Período noturno: **20h às 6h**, fuso `America/Sao_Paulo`. Limite noturno padrão PF: **R$ 1.000,00**. | BCB |
| RN-LM-03 | Limite diurno padrão: R$ 20.000,00 (PF) e R$ 100.000,00 (PJ). Limite noturno padrão PJ: R$ 5.000,00. | PROJ |
| RN-LM-04 | O titular pode ajustar os limites. **Redução** vale na hora; **aumento** só após carência (padrão 24h). | PROJ |
| RN-LM-05 | Dispositivo **não cadastrado**: máximo **R$ 200,00 por operação** e **R$ 1.000,00 por dia**. Acima disso, exige dispositivo previamente cadastrado. Dispositivo identificado por `X-Device-Id`. | BCB (vigente desde 01/11/2024) |
| RN-LM-06 | O consumo do limite é verificado e atualizado **sob o lock da conta de origem**; requisições paralelas não podem exceder o limite. Janela contábil no fuso de São Paulo. | PROJ |
| RN-LM-07 | Devolução não consome limite de envio. | PROJ |
| RN-LM-08 | Valem sempre os dois limites: o do período e o de dispositivo; prevalece o menor. | PROJ |

## 6. Devolução (`devolucao`)

| ID | Regra | Origem |
|---|---|---|
| RN-DV-01 | Devolução é uma **nova transação** ligada à original. Possui `EndToEndId` de devolução: `D` + ISPB (8) + data/hora UTC (12) + sequência (11). | BCB |
| RN-DV-02 | Só é possível devolver transação `CONCLUIDA`. | BCB |
| RN-DV-03 | Devolução parcial permitida; soma das devoluções <= valor original. | BCB |
| RN-DV-04 | Prazo para solicitar devolução: até **90 dias** da transação original. | BCB `[VALIDAR]` |
| RN-DV-05 | Devoluções concorrentes sobre a mesma transação nunca excedem o valor original (lock na transação original). | PROJ |
| RN-DV-06 | Motivos: `FRAUDE`, `FALHA_OPERACIONAL`, `SOLICITACAO_RECEBEDOR`. | BCB |

## 7. MED simplificado (`med`)

O MED 2.0 é obrigatório desde fevereiro/2026. O PixSim implementa uma versão **simplificada de 1 nível**.

| ID | Regra | Origem |
|---|---|---|
| RN-MD-01 | O pagador pode contestar um Pix por suspeita de fraude/golpe em até **80 dias** a partir da transação. | BCB `[VALIDAR]` (era 30 dias para parte dos casos; prazo ampliado em set/2026) |
| RN-MD-02 | Aberta a contestação, o PSP recebedor faz **bloqueio cautelar** do valor disponível em até **72 horas**. | BCB `[VALIDAR]` |
| RN-MD-03 | Se a conta recebedora não tem saldo suficiente, monitorar a conta por até 90 dias e capturar créditos novos, parcialmente. | BCB `[VALIDAR]` (fonte secundária) |
| RN-MD-04 | Análise concluída e valor devolvido em até 11 dias da contestação (meta de SLA). | BCB `[VALIDAR]` |
| RN-MD-05 | O recebedor que sofreu devolução indevida pode contestá-la em até 80 dias da devolução. | BCB `[VALIDAR]` |
| RN-MD-06 | Rastreamento do dinheiro além da conta recebedora (até 5 camadas no MED 2.0 real) **não** é implementado. | SIM |
| RN-MD-07 | Valor bloqueado sai do **saldo disponível** (`disponivel = saldo - bloqueado`), nunca fica negativo, e a operação é concorrente-segura com saques (invariante I7). | PROJ |

Estados da contestação: `ABERTA → BLOQUEIO_EFETUADO → EM_ANALISE → (DEVOLVIDA | NEGADA | EXPIRADA)`.

## 8. Antifraude (`antifraude`)

Todas `[PROJ]`. Pipeline de regras que retorna `APROVAR`, `REVISAR` (retém e aguarda análise) ou `NEGAR`.

| ID | Regra |
|---|---|
| RN-AF-01 | Valor > N vezes a média dos últimos 30 dias da conta (N configurável, padrão 5). |
| RN-AF-02 | Velocidade: mais de X transferências em Y minutos (padrão 5 em 10 min), com contador em Redis. |
| RN-AF-03 | Primeiro Pix para um beneficiário novo + período noturno + valor acima de R$ 500. |
| RN-AF-04 | Dispositivo novo seguido de transferência alta nas primeiras 24h. |
| RN-AF-05 | Chave do recebedor marcada como suspeita (lista interna). |

## 9. Ledger (`ledger`)
- Dupla entrada: todo lançamento tem débito e crédito de mesmo valor; soma global sempre zero. `[PROJ]`
- Lançamentos são imutáveis; correção é novo lançamento. `[PROJ]`
- Conta contábil de trânsito representa o SPI simulado nas liquidações inter-PSP. `[SIM]`
- Saldo da conta é projeção do ledger (mantida em coluna para leitura rápida, reconciliada por job). `[PROJ]`

## 10. QR Code / BR Code (fase 2)
- Estático (reutilizável, valor opcional) e dinâmico (cobrança com `txid`, valor e expiração). `[BCB]`
- Payload no padrão EMV-MPM com CRC16-CCITT. `[BCB]`
- O dinâmico é simplificado: a "URL do payload" é um endpoint do próprio PixSim. `[SIM]`

---

## 11. Outros pontos que serão adotados no projeto
1. Prazo de contestação do MED: fontes recentes indicam **80 dias**. Deixar este valor configurável.
2. Detalhes de bloqueio cautelar (72h), monitoramento de 90 dias e SLA de 11 dias.
3. Prazo de 90 dias para devolução comum
4. Limites diurnos e carência de aumento: são padrões do PixSim, não do BCB.

## 12. Fontes oficiais para consulta
Regulamento do Pix · Manual de Padrões para Iniciação do Pix (BR Code) · Manual de Fluxos do Processo de Efetivação ·
Manual de Segurança do Pix · Guia do MED · atas do Fórum Pix. Todos em https://www.bcb.gov.br/estabilidadefinanceira/pix
Algoritmo de cálculos de dígito verificador de CPF: procurar a pertir do site oficial https://www.gov.br/receitafederal; caso não encontre, procurar a regra na internet
Algoritmo de cálculos de dígito verificador de CNPJ alfanumérico: https://www.gov.br/receitafederal/pt-br/centrais-de-conteudo/publicacoes/documentos-tecnicos/cnpj