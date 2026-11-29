---
name: tdd
model: não utilize o claude-sonnet-4-6
allowed-tools: Read, Write, Edit, Bash
description: >-
  Execute UM ciclo interno de TDD — RED (vermelho) → GREEN (verde) → REFACTOR (refatorar) → CHALLENGE (desafiar) → STOP (parar)
  (Etapa 3 do processo de desenvolvimento). Utilize para levar um único teste com falha ao estado "verde" (passando), 
  escrevendo o mínimo necessário de código de produção, e, em seguida, proponha o próximo caso de borda (*edge case*). 
  Um ciclo por invocação; o processo para e aguarda o usuário antes de continuar.
argument-hint: "<classe ou método de teste a ser trabalhado> [--to-green <teste de aceitação>]"
---

Execute UM ciclo interno de TDD para: $ARGUMENTS — um teste com falha é levado ao estado "verde", refatorado e, então, o processo PARA.

"UM ciclo" significa **um teste**: um novo `@Test` individual, ou uma nova linha/caso adicionado a um teste parametrizado 
(um novo limite/caso de borda constitui o próximo estado "vermelho" — adicione uma linha, não crie uma nova classe). 
Isso NÃO significa "continuar até que o teste de aceitação passe" — esse ciclo externo de ATDD geralmente requer vários ciclos internos ao longo de diversas invocações, 
e o teste de aceitação permanecerá no estado "vermelho" até a última delas. Após este ciclo, pare e aguarde; o caso de borda que você propõe na etapa CHALLENGE torna-se 
o próximo estado "vermelho" em uma *nova* invocação.
(A única exceção é o modo "executar até passar" — veja ESCAPE abaixo —, que o usuário deve solicitar explicitamente usando `--to-green`; nunca presuma que essa seja a intenção.)

Leia o arquivo CLAUDE.md para entender a arquitetura e as convenções de teste antes de escrever qualquer código.

**Onde isso se encaixa — o ciclo duplo.** Este é o ciclo *interno*. Ele geralmente é executado dentro de um ciclo externo de ATDD: 
o comando `/accept` criou um teste de aceitação com falha para uma regra da especificação; esse teste serve como sua **referência de objetivo, 
não como o alvo imediato**. Seu objetivo não é fazer com que o teste fique verde em um único ciclo — é conduzir as sub-regras subjacentes
por meio do fluxo VERMELHO → VERDE → REFATORAR, no nível mais baixo que permita validar cada uma,
até que o teste de aceitação fique verde *como resultado*. Espere que ele permaneça vermelho por vários
ciclos; nunca o enfraqueça apenas para obter um resultado verde antecipadamente. O teste de aceitação documenta o
comportamento de ponta a ponta, servindo como documentação viva; seus ciclos internos orientam a lógica
subjacente. Se for executado sem um teste de aceitação externo
(por exemplo, ao testar diretamente um *value object* ou uma regra de serviço), o mesmo ciclo
se aplica — apenas não há um marco de referência externo.

## OBJETIVO — escolha  (camada) antes de escrever o teste

Defina o **nível mais baixo capaz de validar a regra** antes de escrever o teste —
consulte a tabela de níveis em `test-patterns.md` ("Escolha o nível de forma deliberada") e
leia o exemplo compilado nesse arquivo para o nível escolhido antes de escrever o teste no estado VERMELHO.
Lógica pura — como cálculos,classificações, *parsing* ou arredondamentos — deve ser testada em um serviço ou *value object*,
sem a necessidade de um contexto Spring. Recorra a testes de "fatia" (*slice*) ou de contexto completo
apenas para validar integrações que não podem ser verificadas de outra forma (como mapeamento HTTP, serialização ou segurança).

Se o comportamento que você pretende implementar for uma *ramificação dentro* (*branch inside*) de um método já coberto
por um teste de aceitação — como uma alteração de maiúsculas/minúsculas, uma verificação de valor nulo (*null guard*),
um caso padrão (*default*) ou um valor de limite (*boundary*) — **desça um nível**:
implemente-o iniciando um novo ciclo VERMELHO no nível inferior. Não permita que essa lógica
seja testada apenas "de carona" dentro do teste de aceitação; e não tente acessar, por meio de um agregado,
um subvalor que deveria possuir seu próprio ponto de teste (*seam*).

## VERMELHO — escreva o teste; observe-o falhar pelo motivo correto

Escreva o teste no nível escolhido e execute-o. Ele deve falhar devido a uma
**falha de asserção** — indicando que a regra está incorreta —, e não por um erro de compilação ou de configuração.
Um teste que apresenta um *erro* está testando a infraestrutura, não a regra; ajuste o ponto de teste (*seam*)
até que a falha ocorra pelo motivo correto. Leia a mensagem de erro; 
entenda POR QUE o teste falha antes de escrever qualquer código de produção. Se ele já passa, PARE — há algo errado.

## VERDE — código mínimo para passar

Escreva o MÍNIMO de código de produção necessário para fazer esse teste passar.
Mínimo significa mínimo:
- Nada de métodos extras "aproveitando que estamos aqui"
- Nada de antecipar o próximo teste
- Nada de abstrações até que a refatoração as exija

Simule (use valores fixos ou retorne uma constante) quando um único exemplo ainda não justificar uma implementação genérica; 
depois, utilize a técnica de triangulação para chegar à lógica real conforme os próximos exemplos exigirem. 
Mas, se a implementação for óbvia e o teste já definir a forma geral (por exemplo, uma tabela parametrizada com várias linhas), 
escreva o código diretamente — não simule algo que você teria que desfazer no próximo ciclo.

Respeite os limites da arquitetura:
- Código de domínio: Java puro, sem Spring, sem JPA
- Controllers: delegação simples, sem lógica de negócio
- Persistência: entidades JPA permanecem na camada adapter
- Deixe que as regras de escopo orientem você

## REFACTOR (Refatoração) — limpe o código de produção E o de teste com segurança

Todos os testes estão passando (verde). Agora, melhore o código:
- Remova a duplicação, extraia nomes claros e simplifique condicionais
- Verifique se o código pode ser lido como a especificação
- Refatore também os **testes** — extraia métodos auxiliares, elimine a duplicação na configuração (setup) e nos construtores (builders)
- Mantenha a cobertura *exaustiva* em níveis mais baixos, não como documentação. 
  - Uma vez que você tenha validado os limites e casos de borda de uma regra em um nível inferior, mantenha a **enumeração** completa lá — não é 
    necessário revalidar cada limite em toda a pilha (stack). No entanto, **mantenha pelo menos um exemplo claro e representativo de cada regra no nível de aceitação**: 
    isso serve como documentação viva e deve ser legível como uma especificação executável da funcionalidade.
    É aceitável haver sobreposição nesse exemplo principal.