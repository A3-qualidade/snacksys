# SnackSys: Catálogo de Regras de Negócio

| Campo | Valor |
|---|---|
| Projeto | SnackSys (Snack System) |
| Versão | 1.0, para revisão da equipe |
| Data | 29/11/2026 |
| Autoria | Equipe SnackSys |
| Documentos relacionados | [requisitos.md](requisitos.md), [catálogo de erros](docs/catalogo-de-erros.md), [decisoes.md](decisoes.md) |

## Sumário

1. [Introdução](#1-introdução)
2. [Vocabulário de negócio](#2-vocabulário-de-negócio)
3. [Catálogo de regras](#3-catálogo-de-regras)
4. [Ciclo de vida do pedido e do pagamento](#4-ciclo-de-vida-do-pedido-e-do-pagamento)
5. [Permissões por perfil](#5-permissões-por-perfil)
6. [Fórmulas](#6-fórmulas)
7. [Casos de teste](#7-casos-de-teste)
8. [Decisões pendentes](#8-decisões-pendentes)

---

## 1. Introdução

### 1.1 Propósito

Reunir as regras que o negócio impõe ao SnackSys, para que a equipe as interprete do mesmo modo, implemente e teste.

**Requisito e regra são coisas diferentes.** O requisito diz o que o sistema faz ("registrar um pagamento"). A regra diz sob quais condições isso é permitido ("somente se o pedido estiver aguardando pagamento").

### 1.2 Identificadores

Os identificadores seguem o formato `RN-nn`. No código e nas mensagens da API, a mesma regra aparece sem hífen (`RN-05` é `RN05`).

- **RN-01 a RN-10** preservam a numeração que já existe no código. `RN-02`, `RN-04`, `RN-06` e `RN-08` estão **reservadas**, porque nenhum arquivo do repositório as define.
- **RN-11 em diante** são numeradas por este catálogo.
- Um número não deve ser reaproveitado, mesmo que a regra seja retirada.

As regras `RN-01` e `RN-10` agrupam mais de uma condição, porque é assim que o código as identifica.

### 1.3 Tipos de regra

| Sigla | Tipo | O que expressa |
|---|---|---|
| RE | Restrição de estrutura | Condição sobre os dados que nunca pode ser violada |
| RO | Restrição de operação | Condição para uma ação ser permitida |
| ER | Estímulo e resposta | Quando algo acontece, o sistema reage de certa forma |
| IN | Inferência | De um fato se conclui outro |
| CA | Cálculo | Como um valor é obtido |

A classificação é a usada pelo RUP, derivada do trabalho do Business Rules Group.

### 1.4 Situação e implementação

| Situação | Significado |
|---|---|
| **Aprovada** | Está no código, nos documentos do projeto ou no enunciado |
| **Proposta** | Sugestão que a equipe precisa aprovar |
| **TBD** | Depende de uma decisão da seção 8 |

| Implementação | Significado |
|---|---|
| **Sim** | O código ou o banco já garante a regra |
| **Parcial** | A garantia está incompleta |
| **Não** | Nada garante a regra |

A implementação foi revisada por leitura do código em 30/11/2026, nas branches `feat/cadastro-produtos` e `feat/totem`. As abreviações de origem (A3, TEMA, VG, PR, E-nn, BD, COD) são as da [seção 1.4 dos requisitos](requisitos.md#14-referências-e-origens).

---

## 2. Vocabulário de negócio

| Termo | Definição | No sistema |
|---|---|---|
| Produto | Item vendido pela lanchonete | tabela `produtos` |
| Categoria | Grupo de produtos | tabela `categorias` |
| Sacola | Itens escolhidos antes de o pedido ser gravado | memória do totem (`totem.js`) |
| Pedido | Compra registrada, com itens, total e situação | `Pedido` |
| Item do pedido | Produto, quantidade, preço aplicado e subtotal | `ItemPedido` |
| Número de chamada | Número do pedido, único no dia | `numero_chamada` |
| Pagamento | Uma tentativa de pagar um pedido, com forma e resultado | `Pagamento` |
| Estoque | Saldo de um produto | `Estoque` |
| Movimentação | Registro de `ENTRADA`, `SAIDA_VENDA`, `AJUSTE` ou `ESTORNO` | `MovimentacaoEstoque` |
| Estorno | Devolução ao estoque do que foi baixado por um pedido | tipo `ESTORNO` |
| Funcionário | Pessoa que opera o sistema | tabela `funcionarios` |
| Perfil | `GERENTE` ou `ATENDENTE` | coluna `perfil` |
| Cliente | Quem compra. No totem informa só o nome | tabela `clientes` (cadastro opcional) |

---

## 3. Catálogo de regras

### 3.1 Regras com numeração do código (RN-01 a RN-10)

| ID | Regra | Tipo | RF | Origem e justificativa | Situação | Impl. |
|---|---|---|---|---|---|---|
| RN-01 | Um pedido deve ter ao menos um item, sem item nulo, e cada item deve ter de 1 a 10 unidades | RE | RF-09, RF-10, RF-20 | COD e BD (`feat/gabriel-setup-ambiente`). Evita pedido vazio e quantidade exagerada; E06 usa o mesmo limite | Aprovada | Sim |
| RN-02 | *Reservada.* Texto não encontrado no repositório | — | — | D-01 | TBD | — |
| RN-03 | Cada item deve guardar uma cópia do preço do produto no momento da confirmação, não negativa e com no máximo duas casas decimais | RE | RF-21 | COD (`ItemPedido`). Mudanças no cardápio não alteram pedidos antigos | Aprovada | Sim |
| RN-04 | *Reservada.* O diagrama de casos de uso a associa a "Confirmar Pedido" | — | — | D-01 | TBD | — |
| RN-05 | A situação de um pedido só pode mudar pelas transições da seção 4.1 | RO | RF-39 | COD (`StatusPedido`). Impede pular etapas ou reabrir pedido encerrado | Aprovada | Sim |
| RN-06 | *Reservada.* O diagrama de casos de uso a associa a "Simular Pagamento" | — | — | D-01 | TBD | — |
| RN-07 | Um pedido só pode ser cancelado em `AGUARDANDO_PAGAMENTO` ou `RECEBIDO` | RO | RF-40 | COD (`feat/gabriel-operacao-completa`). Depois do preparo já houve consumo de insumos | Aprovada | Sim |
| RN-08 | *Reservada.* Texto não encontrado no repositório | — | — | D-01 | TBD | — |
| RN-09 | Todo pedido deve ter uma chave de idempotência, e uma chave não pode ser usada em dois pedidos | RE | RF-24 | COD e BD. Um toque repetido não grava o pedido duas vezes | Aprovada | Sim |
| RN-10 | Um pagamento só pode ser registrado para um pedido existente e em `AGUARDANDO_PAGAMENTO`, com forma informada e resultado `APROVADO` ou `RECUSADO` | RO | RF-28 | COD (`feat/formas-pagamento`). Impede pagar duas vezes ou registrar resultado indefinido | Aprovada | Sim |

> O código também usa `RN05` quando o pedido não é encontrado na operação, e `RN10` quando não é encontrado no pagamento.

### 3.2 Cardápio e produtos

| ID | Regra | Tipo | RF | Origem e justificativa | Situação | Impl. |
|---|---|---|---|---|---|---|
| RN-11 | Todo produto deve pertencer a uma categoria, e o nome da categoria é único | RE | RF-02, RF-51 | BD. Organiza o cardápio | Aprovada | Sim |
| RN-12 | O preço de um produto deve ser maior que zero | RE | RF-46, RF-48 | BD. Não há produto gratuito no cadastro | Aprovada | Sim |
| RN-13 | Um produto com controle de estoque e saldo zero deve aparecer como "Esgotado" e não pode ser adicionado | RO | RF-05, RF-22 | E03. Evita vender o que não existe | Aprovada | Sim |
| RN-14 | Um produto inativo não deve aparecer no totem nem entrar em pedido | RO | RF-23 | Proposta, já implementada: o efeito do campo `ativo` não estava definido | Proposta | Sim |
| RN-15 | Um produto presente em algum pedido deve ser desativado, não excluído; sem histórico, pode ser excluído | RO | RF-49, RF-50 | Proposta que concilia a exclusão pedida no TEMA com a preservação do histórico (D-12) | Proposta | Sim |

### 3.3 Sacola e sessão do totem

| ID | Regra | Tipo | RF | Origem e justificativa | Situação | Impl. |
|---|---|---|---|---|---|---|
| RN-16 | O limite de 10 unidades deve valer por produto no pedido, somando linhas repetidas | RO | RF-10 | Proposta, já implementada (DEF-08) | Proposta | Sim |
| RN-17 | Com a sacola vazia, o pagamento não pode ser iniciado | RO | RF-09 | E04. Prevenir é melhor que avisar | Aprovada | Sim |
| RN-18 | Se um item da sacola esgotar, o pagamento fica bloqueado até ele ser removido | RO | RF-11, RF-22 | E05. O saldo pode mudar durante a compra | Aprovada | Sim |
| RN-19 | Após 30 s sem toque, abre-se um aviso com contagem de 15 s; ao zerar, o pedido é cancelado (`CANCELADO`), sem apagar o registro. Não vale em "Processando" nem em "Pedido confirmado" | ER | RF-15 | E01 e D-19. Libera o totem e preserva o histórico | Aprovada | Sim |
| RN-20 | "Recomeçar pedido" só apaga a sacola após confirmação | ER | RF-14 | E02. Ação destrutiva exige confirmação | Aprovada | Sim |
| RN-21 | Depois de "Pedido confirmado", o totem volta sozinho ao início | ER | RF-37 | PR p.10. Tempo em D-13 | Aprovada (tempo TBD) | Sim |
| RN-22 | Um novo pedido deve começar sem itens, nome ou escolhas do cliente anterior | ER | RF-01 | Proposta: privacidade em terminal de uso público | Proposta | Sim |

**Observação sobre pedido já gravado:** o pedido é gravado ao confirmar o pagamento (D-19). Se o cliente abandonar o totem depois disso, o pedido vai para `CANCELADO` (RN-07 permite o cancelamento nessa situação).

### 3.4 Pedido

| ID | Regra | Tipo | RF | Origem e justificativa | Situação | Impl. |
|---|---|---|---|---|---|---|
| RN-23 | Todo pedido novo começa em `AGUARDANDO_PAGAMENTO` | RE | RF-20 | COD. Só segue para o preparo depois de pago | Aprovada | Sim |
| RN-24 | O total do pedido é a soma dos subtotais, calculada pelo sistema | CA | RF-08, RF-20 | COD e BD. O total não é aceito de fora | Aprovada | Sim |
| RN-25 | Os itens de um pedido registrado não podem ser alterados | RE | RF-20 | COD (não há operação de alteração e a lista é imutável). Integridade financeira | Aprovada | Sim |
| RN-26 | O reenvio da mesma chave deve devolver o pedido já criado | ER | RF-25 | Proposta: completa a RN-09 sem mostrar erro ao cliente | Proposta | Sim |
| RN-27 | O número de chamada deve ser sequencial no dia, maior que zero e único. Aparece junto ao nome do cliente | RE | RF-26 | BD. Evita chamar dois pedidos pelo mesmo número. Decidido em D-02 | Aprovada | Sim |
| RN-28 | O nome do cliente é obrigatório e deve ter de 2 a 20 letras | RE | RF-17 | E07 e E08. É a forma de chamar o cliente. Acentos e espaços são aceitos, e só as letras contam (D-10) | Aprovada | Sim |
| RN-29 | Todo pedido do totem deve registrar "Comer aqui" ou "Levar" | RE | RF-18 | PR p.6. Define a embalagem | Aprovada | Sim |

### 3.5 Pagamento

| ID | Regra | Tipo | RF | Origem e justificativa | Situação | Impl. |
|---|---|---|---|---|---|---|
| RN-30 | O pagamento é simulado: nada é cobrado e nenhum dado de cartão é coletado ou armazenado | RE | RF-28, RF-29 | VG 3.6; catálogo. Projeto acadêmico | Aprovada | Sim |
| RN-31 | As formas aceitas são `PIX`, `CARTAO_CREDITO` e `CARTAO_DEBITO` | RE | RF-28, RF-33 | COD. Dinheiro fica fora do MVP (D-03) | Aprovada | Sim |
| RN-32 | O valor do pagamento é o total do pedido e deve ser maior que zero | CA | RF-28 | COD e BD. Não há pagamento parcial | Aprovada | Sim |
| RN-33 | Um pagamento aprovado muda o pedido para `RECEBIDO` na mesma transação | ER | RF-30 | COD. Os dois registros não podem se contradizer | Aprovada | Sim |
| RN-34 | Um pagamento recusado mantém o pedido aguardando e permite nova tentativa | ER | RF-31 | E09 e COD. O cliente não perde o pedido | Aprovada | Sim |
| RN-35 | Um pedido pode ter no máximo um pagamento aprovado | RE | RF-28 | BD (índice único). Evita cobrança em duplicidade | Aprovada | Sim (código e banco) |
| RN-36 | Um pedido só pode passar a `RECEBIDO` com pagamento aprovado | RO | RF-42 | VG 3.6 (consistência) | Aprovada | Sim |
| RN-37 | O pagamento feito no totem não depende de funcionário | RE | RF-28 | BD (migration V1.2). O cliente paga sozinho | Aprovada | Sim |
| RN-38 | Cancelar durante o pagamento mantém o pedido salvo | ER | RF-35 | E11 | Aprovada | Sim |
| RN-39 | Quando o tempo do Pix acabar, o cliente pode gerar novo código ou trocar a forma | ER | RF-34 | E10. Tempo em D-13 | Aprovada (tempo TBD) | Parcial: as opções existem, mas o tempo só acaba pelo botão de demonstração |
| RN-40 | Se o registro do pedido falhar, nenhum valor é cobrado | ER | RF-67 | E12 | Aprovada | Sim |
| RN-41 | Pagamento aprovado sem pedido gravado deve gerar um código para o atendimento manual | ER | RF-71 | E13. Fica fora do MVP (D-04) | Fora do MVP (D-04) | Não |

### 3.6 Estoque

| ID | Regra | Tipo | RF | Origem e justificativa | Situação | Impl. |
|---|---|---|---|---|---|---|
| RN-42 | O estoque é contado em unidades do produto, e cada produto indica se tem controle de estoque | RE | RF-46, RF-52 | COD e BD. Bebidas preparadas na hora, por exemplo, ficam sem controle nos dados de desenvolvimento | Aprovada | Sim |
| RN-43 | O saldo de um produto nunca pode ficar negativo | RE | RF-53, RF-56 | COD e BD | Aprovada | Sim |
| RN-44 | A baixa por venda exige saldo suficiente e ocorre uma única vez por pedido e produto; produto sem controle é ignorado | RO | RF-56 | COD e BD (`feat/estoque`) | Aprovada | Sim |
| RN-45 | O estorno exige uma baixa anterior, devolve exatamente a quantidade baixada e ocorre uma única vez | RO | RF-57 | COD e BD | Aprovada | Sim |
| RN-46 | Uma entrada exige quantidade maior que zero, funcionário e estoque cadastrado | RO | RF-52 | COD (`feat/estoque-entradas-ajustes`) | Aprovada | Sim |
| RN-47 | Um ajuste deve ser diferente de zero, ter funcionário e motivo (até 255 caracteres) e não deixar o saldo negativo | RO | RF-53 | COD e BD. Todo acerto manual precisa de justificativa | Aprovada | Sim |
| RN-48 | Há estoque baixo quando o produto é ativo, tem controle e o saldo é menor ou igual ao mínimo | IN | RF-55, RF-65 | COD | Aprovada | Sim |
| RN-49 | Todo produto com controle de estoque deve ter um registro de estoque | RE | RF-46 | Proposta: sem o registro, entrada e baixa falham | Proposta | Sim |
| RN-50 | Movimentações não devem ser alteradas nem apagadas | RE | RF-54 | Proposta: a VG 3.4 pede histórico, mas o banco não impede a alteração | Proposta | Parcial: não há alteração, mas excluir um produto nunca pedido apaga as movimentações dele |
| RN-51 | A baixa do estoque ocorre quando o pagamento é aprovado. O cancelamento de um pedido já baixado devolve o estoque | ER | RF-56, RF-57 | Decidido em D-06. O diagrama de sequência, que sugeria reservar na criação, fica descartado | Aprovada | Sim |

### 3.7 Operação

| ID | Regra | Tipo | RF | Origem e justificativa | Situação | Impl. |
|---|---|---|---|---|---|---|
| RN-52 | A fila mostra os pedidos do dia em `AGUARDANDO_PAGAMENTO`, `RECEBIDO`, `EM_PREPARO` e `PRONTO`, do mais antigo para o mais novo | RO | RF-38 | COD. Atende por ordem de chegada | Aprovada | Sim |
| RN-53 | A chamada mostra apenas os pedidos do dia em `PRONTO`, com o atualizado mais recentemente primeiro | RO | RF-41 | COD | Aprovada | Sim |
| RN-54 | Toda mudança de situação deve registrar o responsável e o horário | RE | RF-44 | Proposta: rastreabilidade | Proposta | Parcial: o horário da última mudança é gravado; o responsável, só no cancelamento |
| RN-55 | O cancelamento exige motivo e pode ser feito por atendente ou gerente. Se houver pagamento aprovado, registra-se um reembolso simulado | RO | RF-45 | Decidido em D-05 | Aprovada | Sim |

### 3.8 Acesso, clientes e relatórios

| ID | Regra | Tipo | RF | Origem e justificativa | Situação | Impl. |
|---|---|---|---|---|---|---|
| RN-56 | Todo funcionário tem um perfil: `GERENTE` ou `ATENDENTE` | RE | RF-59, RF-61 | BD | Aprovada | Sim |
| RN-57 | O login é único e a senha é gravada somente como hash | RE | RF-60 | BD. Protege a credencial | Aprovada | Sim |
| RN-58 | Áreas internas só podem ser usadas por funcionário autenticado e autorizado | RO | RF-60, RF-61 | VG 3.2 | Aprovada | Sim |
| RN-59 | Um funcionário é desativado em vez de excluído, e o desativado não acessa o sistema | RO | RF-59 | VG 3.2 prevê a desativação; o bloqueio de acesso é uma proposta | Aprovada (desativação); Proposta (bloqueio) | Parcial: bloqueia novos logins, mas não encerra a sessão já aberta (DEF-15) |
| RN-60 | O cliente cadastrado exige nome; o CPF é opcional, único e com 11 dígitos; o pedido pode existir sem cliente | RE | RF-62 | BD. O totem não exige cadastro | Aprovada | Sim |
| RN-61 | Relatórios de vendas consideram apenas pedidos com pagamento aprovado e não cancelados | RO | RF-63, RF-64 | Proposta: evita contar venda que não ocorreu | Proposta | Sim |

---

## 4. Ciclo de vida do pedido e do pagamento

### 4.1 Situações do pedido (RN-05 e RN-07)

```mermaid
stateDiagram-v2
    [*] --> AGUARDANDO_PAGAMENTO : pedido criado
    AGUARDANDO_PAGAMENTO --> RECEBIDO : pagamento aprovado
    AGUARDANDO_PAGAMENTO --> CANCELADO
    RECEBIDO --> EM_PREPARO : iniciar preparo
    RECEBIDO --> CANCELADO
    EM_PREPARO --> PRONTO : marcar pronto
    PRONTO --> ENTREGUE : confirmar retirada
    ENTREGUE --> [*]
    CANCELADO --> [*]
```

| De | Para | Condição | Quem |
|---|---|---|---|
| (novo) | `AGUARDANDO_PAGAMENTO` | RN-01, RN-09 | Cliente |
| `AGUARDANDO_PAGAMENTO` | `RECEBIDO` | Pagamento aprovado (RN-36) | Sistema |
| `AGUARDANDO_PAGAMENTO` | `CANCELADO` | RN-07 e RN-55; ou totem abandonado (RN-19) | Atendente, Gerente ou Sistema |
| `RECEBIDO` | `EM_PREPARO` | — | Atendente ou Gerente |
| `RECEBIDO` | `CANCELADO` | RN-07 e RN-55; reembolso simulado | Atendente ou gerente |
| `EM_PREPARO` | `PRONTO` | — | Atendente ou Gerente |
| `PRONTO` | `ENTREGUE` | — | Atendente ou Gerente |

Qualquer outra mudança é recusada. `ENTREGUE` e `CANCELADO` são finais. A visão geral chama o estado final de "finalizado"; no sistema ele é `ENTREGUE`.

### 4.2 Pagamento

Cada tentativa é um **registro novo**, que já nasce com o resultado. Um pagamento recusado não muda para aprovado: cria-se outro.

```mermaid
flowchart LR
    A[Pedido aguardando pagamento] --> T{Tentativa}
    T -->|RECUSADO| R[Registro recusado] --> A
    T -->|APROVADO| P[Registro aprovado] --> B[Pedido RECEBIDO]
```

| Situação | Uso atual |
|---|---|
| `APROVADO` | Aceita; avança o pedido |
| `RECUSADO` | Aceita; o pedido não muda |
| `REEMBOLSADO` | Gravado pelo sistema ao cancelar um pedido pago; a API recusa |
| `PENDENTE` | Existe no código e no banco, mas a API recusa. Seu uso (por exemplo, Pix aguardando) não foi definido |

Não há situação de pagamento cancelado. O reembolso simulado é um novo registro `REEMBOLSADO` (D-05).

---

## 5. Permissões por perfil

Os perfis e a matriz abaixo foram decididos (RN-56 e D-08). O sistema aplica a matriz em `SecurityConfig`. Na rede, criar pedido e pagar são rotas públicas, usadas pelo totem (DEF-14).

| Ação | Cliente (totem) | Atendente | Gerente |
|---|---|---|---|
| Criar pedido e pagar | Sim | Não | Não |
| Ver a fila e mudar situação | Não | Sim | Sim |
| Cancelar pedido antes do preparo | Não | Sim | Sim |
| Consultar histórico de pedidos | Não | Sim | Sim |
| Consultar estoque | Não | Sim | Sim |
| Registrar entrada e ajuste | Não | Não | Sim |
| Manter produtos e categorias | Não | Não | Sim |
| Gerenciar clientes | Não | Sim | Sim |
| Gerenciar funcionários | Não | Não | Sim |
| Ver relatórios | Não | Não | Sim |

A tela de chamada é pública, porque mostra apenas número e nome.

---

## 6. Fórmulas

| Cálculo | Fórmula | Regra |
|---|---|---|
| Subtotal do item | `quantidade × preço unitário` | RN-03 |
| Total do pedido | `soma dos subtotais` | RN-24 |
| Valor do pagamento | `total do pedido` | RN-32 |
| Saldo após baixa | `saldo − quantidade vendida`, somente se `saldo ≥ quantidade` | RN-43, RN-44 |
| Saldo após estorno | `saldo + quantidade da baixa original` | RN-45 |
| Saldo após entrada | `saldo + quantidade recebida` | RN-46 |
| Saldo após ajuste | `saldo + diferença`, somente se o resultado for `≥ 0` | RN-47 |
| Estoque baixo | `saldo ≤ estoque mínimo` | RN-48 |

Valores em reais usam decimal exato (`BigDecimal` no Java e `NUMERIC(12,2)` no banco). Números em ponto flutuante não são usados porque acumulam erro de arredondamento.

**Exemplo:** 2 × R$ 12,90 + 1 × R$ 11,90 = R$ 25,80 + R$ 11,90 = **R$ 37,70**.

---

## 7. Casos de teste

### 7.1 Regras com teste existente

| Regra | Testes em `src/test/java` |
|---|---|
| RN-01 | `PedidoTest`: quantidade no limite, fora do limite, lista vazia ou nula, item nulo |
| RN-03 | `PedidoTest`: duas casas, preço nulo, negativo ou com mais casas |
| RN-05 | `PedidoOperacaoServiceTest`: fluxo completo e transição inválida; `PedidoOperacaoIT`: persistência da transição |
| RN-07 | `PedidoOperacaoServiceTest`: cancelar antes do preparo e recusar em preparo; `PedidoOperacaoIT` |
| RN-09 | `PedidoTest.criarPedido_quandoChaveIdempotenciaNula_lancaExcecao` (cobre só a obrigatoriedade) |
| RN-10 | `PagamentoServiceTest`: pedido inexistente, fora de situação, forma ausente, resultado inválido |
| RN-23, RN-24 | `PedidoTest.criarPedido_comItensValidos_calculaTotalEIniciaAguardandoPagamento` |
| RN-25 | `PedidoTest`: imutabilidade da lista de itens |
| RN-32 | `PagamentoTest.criaPagamentoComFormaStatusValorEData` |
| RN-33, RN-34 | `PagamentoServiceTest`: aprovado avança o pedido; recusado não avança |
| RN-43 | `EstoqueIntegracaoIT.naoDevePermitirSaldoNegativo` |
| RN-44 | `EstoqueServiceTest`: baixa, produto sem controle, duplicada, saldo insuficiente |
| RN-45 | `EstoqueServiceTest`: estorno e estorno duplicado |
| RN-46 | `EstoqueServiceTest`: entrada, quantidade inválida, sem estoque cadastrado |
| RN-47 | `EstoqueServiceTest`: ajustes e recusas; `MovimentacaoEstoqueTest`: motivo longo |
| RN-48 | `EstoqueIntegracaoIT.deveIdentificarProdutoComEstoqueBaixo` |
| RN-52, RN-53 | `PedidoOperacaoServiceTest`: listagens; `PedidoOperacaoIT`: pedido pronto na chamada |
| RN-03 | `PedidoServiceTest.criaPedidoComPrecoDoCadastroENumeroDoDia` (preço do cadastro) |
| RN-13 | `PedidoServiceTest.recusaQuantidadeMaiorQueOSaldo`; `SistemaIT.pedidoAcimaDoSaldo` e `cardapio` |
| RN-14 | `PedidoServiceTest.recusaProdutoInexistenteOuInativo`; `SistemaIT.cardapioEscondeProdutoInativo` |
| RN-15 | `ProdutoServiceTest.naoExcluiProdutoComPedidos`; `SistemaIT.produtoComPedidoNaoEExcluido` |
| RN-16 | `PedidoServiceTest.recusaMaisDeDezUnidadesDoMesmoProduto` |
| RN-19, RN-26 | `SistemaIT.chaveRepetidaEAbandono` (parte do servidor) |
| RN-27 | `SistemaIT.numeroSequencial` |
| RN-28 | `NomeClienteTest` |
| RN-36 | `SistemaIT.painelNaoRecebePedidoSemPagamento` |
| RN-44 | `SistemaIT.fluxoPrincipal` (baixa no pagamento) e `estoqueAcabaAntesDoPagamento` |
| RN-51, RN-55 | `SistemaIT.cancelamentoDePedidoPago` |
| RN-57, RN-59 | `FuncionarioServiceTest`; `SistemaIT.login` |
| RN-58 | `SistemaIT.paginasDaEquipe` e `paginasDoGerente` |
| RN-60 | `ClienteServiceTest` |

### 7.2 Casos sugeridos (a criar)

| Regra | Caso | Entrada | Resultado esperado |
|---|---|---|---|
| RN-29 | Tipo ausente | Pedido sem tipo | Recusado |
| RN-59 | Sessão aberta | Desativar um funcionário com sessão aberta | Próxima ação negada |
| RN-35 | Segundo aprovado | Gravar dois aprovados no banco | Segundo recusado |

---

## 8. Decisões pendentes

As decisões tomadas em 29/11/2026 estão em [decisoes.md](decisoes.md). A tabela abaixo mantém o histórico das perguntas. Os itens já decididos aparecem com a resposta. Os que continuam abertos estão marcados como pendentes no próprio `decisoes.md`.

| ID | Pergunta | Opções | Sugestão e motivo | Afeta |
|---|---|---|---|---|
| D-01 | Quais são os textos de RN-02, RN-04, RN-06 e RN-08? | Recuperar a lista original · aposentar os números | Perguntar a quem fez os diagramas | Seção 3.1 |
| D-02 | Como chamar o cliente? | Nome · número · ambos | Ambos, com número sequencial no dia: o nome é amigável e o número desfaz homônimos | RN-27, RF-26 |
| D-03 | Haverá pagamento em dinheiro? | Incluir no totem · só no caixa · retirar | Retirar do totem: dinheiro exige confirmação de um funcionário | RN-31, RF-33 |
| D-04 | O que fazer com o E13? | Retirar · reinterpretar como falha ao atualizar o pedido | Retirar do MVP: pedido e pagamento já são consistentes | RN-41, RF-71 |
| D-05 | Quem cancela, com qual motivo e o que ocorre com o pagamento? | Só gerente · atendente e gerente; com ou sem reembolso simulado | Atendente e gerente, com motivo, registrando reembolso simulado | RN-55, RF-45, RF-57 |
| D-06 | Quando baixar o estoque? | Na criação · no pagamento aprovado · no preparo | No pagamento aprovado: não reserva para quem desiste e baixa antes do preparo | RN-51, RF-56 |
| D-07 | Quais são as categorias e como entram as vitrines? | Lista do protótipo · lista dos dados iniciais | Lista do protótipo; "Mais pedidos" e "Novidades" como vitrines | RF-03 |
| D-08 | A matriz da seção 5 está correta? Haverá perfil de cozinha? | Dois perfis · três | Dois perfis, já suportados pelo banco | RF-61 |
| D-09 | A tela de gestão de clientes é obrigatória? | Perguntar ao professor | Perguntar antes de implementar | RF-62 |
| D-10 | O nome aceita acentos e espaços? | Só A–Z · com acentos e espaços | Aceitar ambos e contar só letras | RN-28 |
| D-11 | Quando o totem mostra o tipo do pedido? | Escolher no início · esconder até a escolha | Ajustar o protótipo para esconder até a escolha | RF-18 |
| D-12 | Produtos podem ser excluídos? | Excluir sem histórico · só desativar | RN-15 | RF-50 |
| D-13 | Quais os tempos do Pix e do retorno ao início? | Definir valores | Definir junto ao protótipo | RN-21, RN-39 |
| D-14 | "Editar item" e sugestões entram? Com qual critério? | Entram · ficam fora | Deixar "Editar item" fora; sugerir produtos disponíveis | RF-12, RF-13 |
| D-15 | Quais metas de desempenho? | Adotar 2 s e 3 s · outras | Adotar e medir | RNF-01, RNF-02 |
| D-16 | Qual a convenção de commits? | Conventional Commits · outra | Conventional Commits, já usado em parte do histórico | RNF-26 |
| D-17 | O sistema é "do zero" ou "legado" no relatório? | Perguntar ao professor | Perguntar antes de escrever o relatório | Relatório |
| D-18 | As prioridades estão corretas? Quais relatórios primeiro? | Revisar | Revisar na reunião do grupo | Requisitos |
| D-19 | Quando o totem grava o pedido, e o que ocorre se for abandonado? | Ao confirmar o pagamento · no resumo | Gravar ao confirmar o pagamento e cancelar se abandonado | RN-19, RN-20, RF-20 |
