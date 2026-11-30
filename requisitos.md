# SnackSys: Especificação de Requisitos de Software (ERS)

**Sistema de gestão de lanchonete com totem de autoatendimento**

Estrutura baseada nas normas IEEE Std 830-1998 e ISO/IEC/IEEE 29148:2018.

| Campo | Valor |
|---|---|
| Projeto | SnackSys (Snack System) |
| Disciplina | Garantia e Qualidade de Software, UNISUL |
| Versão | 1.0, para revisão da equipe |
| Data | 29/11/2026 |
| Autoria | Equipe SnackSys |
| Documentos relacionados | [regras-de-negocio.md](regras-de-negocio.md), [visao-geral.md](visao-geral.md), [decisoes.md](decisoes.md), [catálogo de erros](docs/catalogo-de-erros.md), [protótipo](prototipos/README.md) |

## Sumário

1. [Introdução](#1-introdução)
2. [Descrição geral](#2-descrição-geral)
3. [Requisitos específicos](#3-requisitos-específicos)
4. [Verificação e critérios de aceitação](#4-verificação-e-critérios-de-aceitação)
5. [Rastreabilidade](#5-rastreabilidade)
- [Apêndice A: Glossário](#apêndice-a-glossário)
- [Apêndice B: Pendências (TBD)](#apêndice-b-pendências-tbd)
- [Apêndice C: Atributos mínimos de dados](#apêndice-c-atributos-mínimos-de-dados)
- [Apêndice D: Defeitos e divergências conhecidos](#apêndice-d-defeitos-e-divergências-conhecidos)

---

## 1. Introdução

### 1.1 Propósito

Este documento especifica o que o SnackSys deve fazer e com qual qualidade. Ele serve de referência para quem desenvolve, para quem testa e para a avaliação da disciplina.

### 1.2 Escopo

O SnackSys atende uma pequena lanchonete de proposta gourmet com venda presencial. O sistema permite que:

- o **cliente** consulte o cardápio, monte o pedido e pague (de forma simulada) no totem;
- a **equipe** acompanhe os pedidos, atualize o andamento e chame o cliente;
- a **gestão** mantenha produtos, estoque, funcionários e clientes e consulte relatórios.

**Fora do escopo inicial** ([visão geral](visao-geral.md), seção 4): delivery, aplicativo para celular, plataformas de entrega, programa de fidelidade, múltiplas unidades, integração real com terminal de pagamento e pager físico.

### 1.3 Siglas

| Sigla | Significado |
|---|---|
| ERS | Especificação de Requisitos de Software |
| RF / RNF | Requisito funcional / não funcional |
| RN | Regra de negócio |
| UC | Caso de uso |
| CA | Critério de aceitação |
| DEF | Defeito conhecido |
| D-nn | Decisão pendente |
| TBD | A ser definido (*to be determined*) |

Os termos do negócio estão no [Apêndice A](#apêndice-a-glossário).

### 1.4 Referências e origens

A coluna **Origem** das tabelas usa estas abreviações:

| Abreviação | Fonte |
|---|---|
| A3 | Enunciado da A3 (PDF principal do professor) |
| TEMA | PDF de temas do professor, itens 1.3 e 2.3 (Gestão de Lanchonetes) |
| VG | [visao-geral.md](visao-geral.md), com o número da seção |
| PR p.N | [Protótipo do totem](prototipos/totem.pdf), página N |
| E-nn | [Catálogo de erros e avisos](docs/catalogo-de-erros.md) |
| BPMN | [Diagrama de processo](docs/modelagem/BPMN.png) |
| COD | Código em `src/main/java` |
| BD | Migrations em `src/main/resources/db/migration` |

Quando a origem é código, a branch que o introduziu aparece entre parênteses. Todas essas branches já estão incorporadas à `main`.

| Parte do sistema | Branch de origem |
|---|---|
| Domínio de pedido e itens | `feat/gabriel-setup-ambiente` |
| Painel de operação e tela de chamada | `feat/gabriel-operacao-completa` |
| Controle de estoque | `feat/estoque`, `feat/estoque-entradas-ajustes` |
| API de criação e consulta de pedidos | `feat/integracao-pedido-http` |
| Pagamento simulado | `feat/formas-pagamento` |

### 1.5 Convenções

**Linguagem:** "deve" indica obrigação; "pode" indica opção.

Cada requisito tem duas classificações independentes. A **situação** diz se a equipe já decidiu. A **implementação** diz se já está pronto. Um requisito pode estar decidido e ainda não existir.

| Situação | Significado |
|---|---|
| **Aprovado** | Está no código, nos documentos do projeto ou no enunciado |
| **Proposto** | Sugestão que a equipe precisa aprovar |
| **TBD** | Depende de uma decisão do Apêndice B |

| Implementação | Significado |
|---|---|
| **Sim** | Existe no código e atende ao requisito |
| **Parcial** | Existe só uma parte (por exemplo, o serviço sem a tela) |
| **Não** | Não existe |

**Prioridade:** **Alta** (o fluxo principal ou o enunciado depende dele), **Média** (importante) e **Baixa** (desejável). As prioridades são uma proposta deste documento, pois nenhuma fonte as define (D-18).

**Verificação:** **T** teste, **I** inspeção, **A** análise e **D** demonstração.

> A coluna Implementação foi revisada por leitura do código em 30/11/2026, nas branches `feat/cadastro-produtos` e `feat/totem`. A última execução dos testes, no mesmo dia, teve 194 testes sem falhas (147 unitários e 47 de integração e sistema). As telas do totem não têm testes automatizados.

---

## 2. Descrição geral

### 2.1 Perspectiva do produto

Aplicação web em Java com Spring Boot, que expõe uma API HTTP e páginas Thymeleaf e grava os dados em PostgreSQL.

```mermaid
flowchart LR
    C[Cliente] --> T[Totem]
    A[Atendente] --> P[Painel de operação]
    G[Gerente] --> M[Telas de gestão]
    T --> B[Aplicação SnackSys]
    P --> B
    M --> B
    B --> D[(PostgreSQL)]
```

Estado atual: existem o totem (`/totem`), o painel de operação e o histórico (`/operacao`), a tela de chamada (`/chamada`) e as telas de gestão (`/gestao`) de produtos, categorias, estoque, clientes, funcionários e relatórios. As áreas internas exigem login.

### 2.2 Funções do produto

| Grupo | Funções | Estado geral |
|---|---|---|
| Totem | Cardápio, sacola, identificação, pagamento e confirmação | Implementado; o chamado de atendente e o tempo do Pix são só demonstração |
| Operação | Fila do dia, mudança de situação, cancelamento e chamada | Implementado, com histórico e cancelamento com motivo |
| Produtos | Cadastro e categorias | Implementado |
| Estoque | Entrada, ajuste, baixa, estorno, histórico e alerta | Implementado e ligado ao pagamento e ao cancelamento |
| Acesso e clientes | Funcionários, login, perfis e clientes | Implementado |
| Relatórios | Vendas, mais vendidos e estoque baixo | Implementado |

### 2.3 Usuários

| Ator | Descrição | Origem |
|---|---|---|
| Cliente | Usa o totem sem login e informa apenas o nome | PR p.5 |
| Atendente | Opera os pedidos no painel | BD (perfil `ATENDENTE`) |
| Gerente | Administra produtos, estoque, equipe e relatórios | BD (perfil `GERENTE`) |

O BPMN mostra uma raia "Cozinha & Operação", mas não há perfil de cozinha no banco (D-08).

### 2.4 Restrições

- **Acadêmicas (A3):** equipe com papéis definidos, repositório no GitHub com branch `main`, cobertura de testes de pelo menos 75%, aprovação no quality gate e issues resolvidas.
- **Prazo (A3):** postagem até **02/12/2026** e apresentação a partir de 04/12/2026.
- **Tecnológicas (COD):** Java 21, Spring Boot, Maven, Thymeleaf, PostgreSQL 17, Flyway e Docker Compose.
- **De negócio (VG):** atendimento presencial; pagamento e falhas de sistema são simulados.

### 2.5 Premissas e dependências

| ID | Premissa | Situação |
|---|---|---|
| P-01 | O totem usa tela sensível ao toque, com referência de 1280 × 832 px (tamanho do protótipo). O equipamento final não foi definido | TBD |
| P-02 | Há produtos, categorias e estoque cadastrados antes da operação | Proposto |
| P-03 | O servidor e o banco estão acessíveis ao totem e ao painel | Proposto |

---

## 3. Requisitos específicos

### 3.1 Interfaces externas

| Interface | Descrição |
|---|---|
| Usuário (totem) | Página `/totem`; tem o protótipo como referência inicial e segue o catálogo de erros |
| Usuário (operação) | Páginas `/operacao`, `/operacao/historico` e `/chamada`; não há protótipo no repositório |
| Usuário (gestão) | Páginas em `/gestao`; não há protótipo, embora o TEMA peça protótipo de pedidos e estoque |
| Hardware | Tela sensível ao toque (P-01). Sem leitor de cartão, impressora ou pager |
| Software | PostgreSQL 17, com esquema versionado por Flyway. Sem serviço externo de pagamento |
| Comunicação | HTTP |

**Rotas existentes (COD):**

| Método e caminho | Função |
|---|---|
| `POST /pedidos` | Cria um pedido |
| `GET /pedidos` e `GET /pedidos/{id}` | Lista e consulta pedidos |
| `POST /pedidos/{id}/pagamentos` | Registra um pagamento simulado |
| `GET /pedidos/{id}/pagamentos` | Lista as tentativas de pagamento |
| `GET /operacao` | Painel de operação |
| `POST /operacao/pedidos/{id}/status` | Muda a situação de um pedido |
| `POST /operacao/pedidos/{id}/cancelar` | Cancela um pedido, com motivo |
| `GET /operacao/historico` | Histórico de pedidos por data |
| `GET /chamada` | Tela de pedidos prontos |
| `GET /totem` | Totem de autoatendimento |
| `GET /totem/api/cardapio` | Cardápio com vitrines e disponibilidade |
| `POST /totem/api/pedidos/{chave}/cancelar` | Cancela o pedido não pago de um totem abandonado |
| `GET /login` | Entrada dos funcionários |
| `/gestao/produtos`, `/gestao/categorias` | Cadastro de produtos e categorias (gerente) |
| `/gestao/estoque` | Saldos e histórico (ambos os perfis); entrada e ajuste (gerente) |
| `/gestao/clientes` | Cadastro de clientes (ambos os perfis) |
| `/gestao/funcionarios` | Cadastro de funcionários (gerente) |
| `GET /gestao/relatorios` | Vendas, mais vendidos e estoque baixo (gerente) |

### 3.2 Requisitos funcionais

#### 3.2.1 Totem: início e cardápio

| ID | Requisito | Prior. | Situação | Impl. | Verif. | Origem |
|---|---|---|---|---|---|---|
| RF-01 | O totem deve exibir uma tela de espera com a ação "Começar pedido" e iniciar um novo pedido ao toque | Alta | Aprovado | Sim | D | PR p.1; E01 |
| RF-02 | O totem deve exibir o cardápio por categorias, com foto, nome e preço de cada produto | Alta | Aprovado | Sim | D, T | PR p.2; VG 3.1 |
| RF-03 | O totem deve permitir navegar entre as categorias Salgados, Sanduíches, Doces, Cafés, Sucos e Chás, além das vitrines Mais pedidos e Novidades (D-07) | Alta | Aprovado | Sim | D | PR p.2; VG 3.1 |
| RF-04 | O totem deve permitir consultar a descrição e os detalhes de um produto. Falta a tela no protótipo | Média | Aprovado | Sim | D | VG 3.1 |
| RF-05 | O totem deve marcar o produto sem estoque como "Esgotado" e impedir que ele seja adicionado | Alta | Aprovado | Sim | T, D | E03; PR p.2 |

#### 3.2.2 Totem: sacola e sessão

| ID | Requisito | Prior. | Situação | Impl. | Verif. | Origem |
|---|---|---|---|---|---|---|
| RF-06 | O totem deve abrir os detalhes do produto ao toque (foto, descrição, preço e quantidade), adicionar à sacola a quantidade escolhida e avisar o cliente. As sugestões da sacola podem ser adicionadas com um toque | Alta | Aprovado | Sim | T, D | PR p.3 |
| RF-07 | O totem deve permitir aumentar a quantidade, diminuir e remover itens da sacola | Alta | Aprovado | Sim | T | PR p.4 |
| RF-08 | O sistema deve recalcular e exibir o total quando a sacola mudar | Alta | Aprovado | Sim | T | PR p.4; COD calcula o total ao criar o pedido |
| RF-09 | O sistema deve impedir o pagamento com a sacola vazia e exibir "Sua sacola está vazia" | Alta | Aprovado | Sim | T, D | E04 |
| RF-10 | O sistema deve limitar cada item a 10 unidades, desabilitar o "+" e exibir "Máximo de 10 unidades" | Média | Aprovado | Sim | T | E06 |
| RF-11 | O sistema deve avisar quando um item da sacola esgotar e bloquear o pagamento até a remoção | Média | Aprovado | Sim | T | E05 |
| RF-12 | O totem deve sugerir produtos disponíveis na área "Combina com seu pedido!", sem produtos esgotados (D-14) | Baixa | Aprovado | Sim | D | PR p.4 |
| RF-13 | O botão "Editar item" fica fora do MVP (D-14) | Baixa | Aprovado: fora do MVP | Não | D | PR p.4 |
| RF-14 | O totem deve permitir recomeçar o pedido, apagando a sacola após confirmação | Média | Aprovado | Sim | T | E02; PR p.14 |
| RF-15 | Após 30 s sem toque, o totem deve abrir um aviso com contagem de 15 s e cancelar o pedido ao fim dela (D-19) | Média | Aprovado | Sim | T, D | E01; PR p.13 |
| RF-16 | O botão "Ajuda" deve abrir um aviso que permite chamar um atendente | Baixa | Aprovado | Parcial | D | E17; o botão só mostra a mensagem, sem avisar um atendente |

#### 3.2.3 Identificação e pedido

| ID | Requisito | Prior. | Situação | Impl. | Verif. | Origem |
|---|---|---|---|---|---|---|
| RF-17 | O totem deve pedir o nome do cliente em teclado na tela e exigir de 2 a 20 letras | Alta | Aprovado | Sim | T | E07, E08; PR p.5, 20, 21 |
| RF-18 | O totem deve permitir escolher "Comer aqui" ou "Levar" e gravar a escolha no pedido | Alta | Aprovado | Sim | T | PR p.6 |
| RF-19 | O totem deve exibir o resumo (itens, nome, tipo e total) antes do pagamento | Alta | Aprovado | Sim | D | PR p.7 |
| RF-20 | O sistema deve registrar um pedido com seus itens, na situação `AGUARDANDO_PAGAMENTO`, com o total calculado | Alta | Aprovado | Sim | T | COD (`feat/integracao-pedido-http`) |
| RF-21 | O sistema deve obter o preço de cada item do cadastro do produto e guardar uma cópia no pedido | Alta | Aprovado | Sim | T | COD (comentário de `ItemPedido`, RN03); VG 3.5 |
| RF-22 | O sistema deve recusar pedido com produto inexistente ou sem saldo suficiente | Alta | Aprovado | Sim | T | BPMN; E05; VG 3.3 |
| RF-23 | O sistema deve recusar pedido com produto inativo | Alta | Proposto (já implementado): nenhuma fonte diz que o campo `ativo` bloqueia o pedido | Sim | T | BD |
| RF-24 | O sistema deve exigir uma chave de idempotência e não gravar dois pedidos com a mesma chave | Alta | Aprovado | Sim | T | COD (RN09); BD |
| RF-25 | Ao receber de novo uma chave já usada, o sistema deve devolver o pedido existente, sem erro | Média | Proposto (já implementado) | Sim | T | VG 6 |
| RF-26 | O sistema deve identificar o pedido para a chamada do cliente pelo nome e pelo número sequencial do dia (D-02) | Alta | Aprovado (D-02) | Sim | T, D | COD gera número; PR p.10 chama pelo nome |
| RF-27 | O sistema deve permitir listar os pedidos e consultar um pedido pelo identificador | Alta | Aprovado | Sim | T | COD (`feat/integracao-pedido-http`) |

#### 3.2.4 Pagamento

| ID | Requisito | Prior. | Situação | Impl. | Verif. | Origem |
|---|---|---|---|---|---|---|
| RF-28 | O sistema deve registrar um pagamento simulado de um pedido, com forma (`PIX`, `CARTAO_CREDITO` ou `CARTAO_DEBITO`) e resultado (`APROVADO` ou `RECUSADO`) | Alta | Aprovado | Sim | T | COD (`feat/formas-pagamento`); README |
| RF-29 | O totem deve permitir escolher a forma de pagamento, exibindo o total e o aviso "Modo demonstração" | Alta | Aprovado | Sim | D | PR p.8 (agrupa crédito e débito em "Cartão") |
| RF-30 | Com o pagamento aprovado, o sistema deve mudar o pedido para `RECEBIDO` | Alta | Aprovado | Sim | T | COD |
| RF-31 | Com o pagamento recusado, o sistema deve manter o pedido e oferecer "Tentar de novo" e "Escolher outra forma" | Alta | Aprovado | Sim | T | E09; PR p.15 |
| RF-32 | O sistema deve permitir consultar as tentativas de pagamento de um pedido, da mais recente para a mais antiga | Média | Aprovado | Sim | T | COD |
| RF-33 | O pagamento em dinheiro fica fora do MVP (D-03). O protótipo ainda mostra a opção e precisa ser ajustado | Média | Aprovado: fora do MVP | Não | T | PR p.8; BD |
| RF-34 | Quando o tempo do Pix acabar, o totem deve permitir gerar novo código ou escolher outra forma. O tempo depende de D-13 | Baixa | Aprovado | Parcial | T | E10; as opções existem, mas o tempo só acaba pelo botão de demonstração |
| RF-35 | O totem deve permitir cancelar durante o pagamento, com confirmação, mantendo o pedido salvo | Média | Aprovado | Sim | T | E11 |
| RF-36 | Durante o processamento, o totem deve exibir "Simulando o pagamento" e oferecer o controle "Simular falha (demo)" | Média | Aprovado | Sim | D | PR p.9; E09 |
| RF-37 | O totem deve exibir "Pedido confirmado" com a instrução de retirada e voltar sozinho ao início. O tempo depende de D-13 | Alta | Aprovado | Sim | D | PR p.10 |

#### 3.2.5 Operação

| ID | Requisito | Prior. | Situação | Impl. | Verif. | Origem |
|---|---|---|---|---|---|---|
| RF-38 | O sistema deve exibir a fila de pedidos do dia ainda não finalizados, por ordem de criação | Alta | Aprovado | Sim | T, D | COD (`feat/gabriel-operacao-completa`) |
| RF-39 | O sistema deve permitir avançar a situação do pedido somente pelas transições permitidas | Alta | Aprovado | Sim | T | COD (RN05); VG 3.5 |
| RF-40 | O sistema deve permitir cancelar um pedido somente antes do preparo | Alta | Aprovado | Sim | T | COD (RN07) |
| RF-41 | O sistema deve exibir em uma tela de chamada os pedidos prontos do dia, atualizada automaticamente | Alta | Aprovado | Sim | T, D | COD (atualiza a cada 10 s); PR p.10 |
| RF-42 | Um pedido somente deve passar a `RECEBIDO` quando houver pagamento aprovado | Alta | Aprovado | Sim | T | VG 3.6 |
| RF-43 | O sistema deve permitir consultar o histórico de pedidos conforme as permissões do usuário | Média | Aprovado | Sim | T | VG 3.5 |
| RF-44 | O sistema deve registrar quem mudou a situação do pedido e quando | Média | Proposto: rastreabilidade; só o cancelamento grava o responsável | Parcial | T | VG 6 |
| RF-45 | O cancelamento deve exigir motivo, ser feito por atendente ou gerente e, se houver pagamento aprovado, registrar reembolso simulado (D-05) | Média | Aprovado (D-05) | Sim | T | VG 7 |

#### 3.2.6 Produtos e categorias

| ID | Requisito | Prior. | Situação | Impl. | Verif. | Origem |
|---|---|---|---|---|---|---|
| RF-46 | O sistema deve permitir cadastrar produtos com nome, categoria, descrição, preço e controle de estoque | Alta | Aprovado | Sim | T | TEMA; VG 3.3 |
| RF-47 | O sistema deve permitir consultar produtos | Alta | Aprovado | Sim | T | TEMA; VG 3.3 |
| RF-48 | O sistema deve permitir editar produtos e definir a disponibilidade no totem | Alta | Aprovado | Sim | T | TEMA; VG 3.3 |
| RF-49 | O sistema deve permitir desativar um produto | Alta | Aprovado | Sim | T | VG 3.3 |
| RF-50 | O sistema deve permitir excluir um produto sem histórico de pedidos. Produto com histórico só pode ser desativado (D-12) | Alta | Aprovado (D-12, RN-15) | Sim | T | TEMA |
| RF-51 | O sistema deve permitir organizar os produtos em categorias | Média | Aprovado | Sim | T | VG 3.3; BD |

#### 3.2.7 Estoque

| ID | Requisito | Prior. | Situação | Impl. | Verif. | Origem |
|---|---|---|---|---|---|---|
| RF-52 | O sistema deve registrar entradas de estoque, com o funcionário responsável | Alta | Aprovado | Sim | T | COD (`feat/estoque-entradas-ajustes`); TEMA |
| RF-53 | O sistema deve registrar ajustes de estoque, com funcionário e motivo | Alta | Aprovado | Sim | T | COD |
| RF-54 | O sistema deve permitir consultar o saldo e o histórico de movimentações de um produto | Alta | Aprovado | Sim | T | COD; VG 3.4 |
| RF-55 | O sistema deve identificar produtos com estoque baixo | Média | Aprovado | Sim | T | COD; VG 3.4 |
| RF-56 | O sistema deve baixar o estoque dos itens vendidos quando o pagamento for aprovado (D-06) | Alta | Aprovado (D-06) | Sim | T | COD; TEMA |
| RF-57 | O sistema deve devolver ao estoque os itens de um pedido cancelado depois da baixa (D-05, D-06) | Média | Aprovado (D-05, D-06) | Sim | T | COD |
| RF-58 | O sistema deve oferecer uma tela de controle de estoque para as funções RF-52 a RF-55 | Alta | Aprovado | Sim | D | TEMA |

#### 3.2.8 Funcionários, acesso e clientes

| ID | Requisito | Prior. | Situação | Impl. | Verif. | Origem |
|---|---|---|---|---|---|---|
| RF-59 | O sistema deve permitir cadastrar, consultar, editar e desativar funcionários, com cargo e perfil | Média | Aprovado | Sim | T | VG 3.2; TEMA; BD |
| RF-60 | O sistema deve autenticar funcionários por login e senha | Alta | Aprovado | Sim | T | VG 3.2; TEMA |
| RF-61 | O sistema deve restringir as áreas internas conforme o perfil, segundo a matriz da seção 5 de `regras-de-negocio.md` (D-08) | Alta | Aprovado | Sim | T | VG 3.2 |
| RF-62 | O sistema deve oferecer gestão de clientes (nome, CPF e telefone), sem exigir cadastro no totem | Média | Aprovado; confirmar a obrigatoriedade da tela (D-09) | Sim | T | TEMA; BD |

#### 3.2.9 Relatórios

| ID | Requisito | Prior. | Situação | Impl. | Verif. | Origem |
|---|---|---|---|---|---|---|
| RF-63 | O sistema deve apresentar pedidos e vendas por período | Média | Aprovado | Sim | T | VG 3.8; TEMA |
| RF-64 | O sistema deve apresentar os produtos mais vendidos | Média | Aprovado | Sim | T | VG 3.8 |
| RF-65 | O sistema deve apresentar os produtos com estoque baixo | Média | Aprovado | Sim | T | VG 3.8; COD tem a consulta |

#### 3.2.10 Erros e falhas

| ID | Requisito | Prior. | Situação | Impl. | Verif. | Origem |
|---|---|---|---|---|---|---|
| RF-66 | Ao violar uma regra de pedido ou pagamento, a API deve responder HTTP 400 com o código da regra e a mensagem | Alta | Aprovado | Sim | T | COD |
| RF-67 | Se o registro do pedido falhar, o totem deve informar que nada foi cobrado e oferecer nova tentativa ou atendente | Média | Aprovado | Sim | T | E12 |
| RF-68 | Sem conexão, o totem deve exibir uma faixa de aviso até a conexão voltar | Baixa | Aprovado | Sim | T, D | E14 |
| RF-69 | Quando indisponível, o totem deve orientar o cliente a pedir no caixa | Baixa | Aprovado | Sim | D | E15 |
| RF-70 | Em erro inesperado, o totem deve exibir o código do erro e permitir voltar ao início | Média | Aprovado | Sim | T | E16 |
| RF-71 | O cenário de pagamento aprovado com pedido não gravado fica fora do MVP (D-04) | Baixa | Aprovado: fora do MVP | Não | T | E13 |

### 3.3 Casos de uso

| ID | Caso de uso | Ator | Requisitos |
|---|---|---|---|
| UC-01 | Fazer pedido no totem | Cliente | RF-01 a RF-37, RF-66 a RF-71 |
| UC-02 | Operar pedidos | Atendente ou Gerente | RF-38 a RF-45 |
| UC-03 | Manter produtos e categorias | Gerente | RF-46 a RF-51 |
| UC-04 | Controlar estoque | Gerente | RF-52 a RF-58 |
| UC-05 | Controlar acesso e funcionários | Gerente | RF-59 a RF-61 |
| UC-06 | Gerenciar clientes | Atendente ou Gerente (D-08) | RF-62 |
| UC-07 | Consultar relatórios | Gerente | RF-63 a RF-65 |

#### Fluxo principal (UC-01 seguido de UC-02)

**Pré-condição:** o totem está na tela de espera e há ao menos um produto disponível.

| Passo | Ação | Requisitos | Já existe? |
|---|---|---|---|
| 1 | O cliente toca em "Começar pedido" | RF-01 | Sim |
| 2 | O sistema exibe o cardápio; o cliente abre um produto, escolhe a quantidade e adiciona | RF-02, RF-06 | Sim |
| 3 | O cliente revisa a sacola e toca em "Pagar pedido" | RF-07 a RF-09 | Sim |
| 4 | O cliente informa o nome | RF-17 | Sim |
| 5 | O cliente escolhe "Comer aqui" ou "Levar" | RF-18 | Sim |
| 6 | O cliente confere o resumo | RF-19 | Sim |
| 7 | O cliente escolhe a forma de pagamento e confirma | RF-29 | Sim |
| 8 | O sistema grava o pedido como `AGUARDANDO_PAGAMENTO` ao confirmar o pagamento (D-19) | RF-20 | Sim |
| 9 | O sistema processa o pagamento simulado, que é aprovado | RF-28, RF-36 | Sim |
| 10 | O pedido passa a `RECEBIDO` e o totem confirma | RF-30, RF-37 | Sim |
| 11 | O atendente muda o pedido para `EM_PREPARO` e depois `PRONTO` | RF-39 | Sim |
| 12 | A tela de chamada exibe o pedido | RF-41 | Sim |
| 13 | O atendente entrega e marca `ENTREGUE` | RF-39 | Sim |

**Pós-condição de sucesso:** pedido `ENTREGUE`, com um pagamento aprovado.

**Alternativas e exceções**

| ID | Condição | Resultado |
|---|---|---|
| A1 | Produto esgotado no cardápio | Não é adicionado (E03) |
| A2 | Sacola vazia | Pagamento bloqueado (E04) |
| A3 | Nome vazio ou fora do tamanho | O fluxo não avança (E07, E08) |
| A4 | Pagamento recusado | Pedido continua `AGUARDANDO_PAGAMENTO`; nova tentativa (E09) |
| A5 | Pedido cancelado antes do preparo | Situação `CANCELADO` |
| X1 | 30 s sem toque | Aviso com contagem de 15 s (E01) |
| X2 | "Recomeçar pedido" | Confirmação antes de apagar (E02) |
| X3 | Item esgota durante a compra | Pagamento bloqueado (E05) |
| X4 | Falha ao registrar o pedido | Aviso sem cobrança (E12) |

### 3.4 Requisitos não funcionais

O TEMA pede **usabilidade, segurança e desempenho**. Os demais atributos vêm da visão geral e das metas da disciplina.

#### Desempenho

| ID | Requisito | Prior. | Situação | Impl. | Verif. |
|---|---|---|---|---|---|
| RNF-01 | O totem deve responder a um toque em até 2 s em operação normal | Média | Aprovado (D-15) | Não verificado: tempo não medido | T |
| RNF-02 | O sistema deve registrar um pedido em até 3 s em operação normal | Média | Aprovado (D-15) | Não verificado: tempo não medido | T |

#### Usabilidade

| ID | Requisito | Prior. | Situação | Impl. | Verif. | Origem |
|---|---|---|---|---|---|---|
| RNF-03 | Um cliente sem treinamento deve concluir um pedido simples usando apenas toques | Alta | Proposto: critério para o teste de usabilidade | Não verificado: falta o teste com usuários | T, D | TEMA; VG 6 |
| RNF-04 | As mensagens devem ser em português e seguir o catálogo, prevenindo o erro sempre que possível | Média | Aprovado | Parcial: o texto do E02 difere do catálogo | I | Catálogo |
| RNF-05 | As telas de pagamento devem indicar que se trata de demonstração | Alta | Aprovado | Sim | I | PR p.8, 9 |
| RNF-06 | As telas do totem devem ter o protótipo como referência inicial de layout; mudanças aprovadas pelo grupo prevalecem sobre ele | Média | Aprovado | Parcial: o cardápio evoluiu em relação ao protótipo (pop-up do produto e sacola no rodapé) | I | PR |

#### Segurança

| ID | Requisito | Prior. | Situação | Impl. | Verif. | Origem |
|---|---|---|---|---|---|---|
| RNF-07 | Senhas devem ser gravadas somente como hash (algoritmo sugerido: BCrypt) | Alta | Aprovado (algoritmo Proposto) | Sim | T, I | BD (`senha_hash`) |
| RNF-08 | As áreas internas devem exigir autenticação | Alta | Aprovado | Sim | T | VG 3.2 |
| RNF-09 | O sistema não deve armazenar dados de cartão | Alta | Aprovado | Sim | I | VG 3.6 |
| RNF-10 | Senhas reais e tokens não devem ser versionados no repositório | Alta | Aprovado | Sim: o workflow contém apenas a senha descartável do banco de CI | I | README; `.gitignore`; CI |
| RNF-11 | O sistema deve coletar apenas os dados pessoais necessários e proteger o CPF | Média | Proposto: o A3 cita proteção de dados no contexto | Sim: CPF opcional e mascarado na listagem | I | A3 |

#### Confiabilidade e integridade

| ID | Requisito | Prior. | Situação | Impl. | Verif. | Origem |
|---|---|---|---|---|---|---|
| RNF-12 | Valores monetários devem usar tipo decimal exato, com duas casas | Alta | Aprovado | Sim | T, I | COD (`BigDecimal`); BD |
| RNF-13 | O estoque não deve ficar negativo | Alta | Aprovado | Sim | T | COD; BD |
| RNF-14 | Operações que gravam mais de um registro relacionado devem ser atômicas | Alta | Aprovado | Sim | T | COD; VG 6 |
| RNF-15 | Entradas inválidas devem gerar resposta tratada, sem erro interno do servidor | Média | Aprovado | Sim | T | VG 6 |

#### Manutenibilidade e testabilidade

| ID | Requisito | Prior. | Situação | Impl. | Verif. | Origem |
|---|---|---|---|---|---|---|
| RNF-16 | O código deve separar controladores, serviços e acesso a dados | Média | Aprovado | Sim | I | COD |
| RNF-17 | A cobertura de testes deve ser de pelo menos 75% | Alta | Aprovado | Sim: 98,3% das linhas Java em 30/11/2026, e o build falha abaixo de 75%. O JavaScript do totem não é medido | A | A3 |
| RNF-18 | O código deve passar no quality gate (segurança, confiabilidade, manutenibilidade, duplicação e complexidade) | Alta | Aprovado | Sim: aprovado nos PRs #23 e #24 em 30/11/2026 (o gate não mede complexidade), e a regra da `main` exige a aprovação do SonarQube Cloud | A | A3 |
| RNF-19 | Testes devem rodar automaticamente em push e pull request para a `main` | Alta | Aprovado | Sim | D | A3; CI |
| RNF-20 | O projeto deve ter testes unitários, de integração, de validação, de sistema e de usabilidade, descritos em um plano de testes | Alta | Aprovado | Parcial: há unitários, de integração e de sistema; faltam o teste de usabilidade e o plano de testes | I | A3; TEMA |
| RNF-21 | As issues abertas pelo professor devem ser resolvidas até a entrega | Alta | Aprovado | Não verificado | I | A3 |

#### Restrições de projeto

| ID | Requisito | Prior. | Situação | Impl. | Verif. | Origem |
|---|---|---|---|---|---|---|
| RNF-22 | O sistema deve usar Java 21, Spring Boot, Maven, Thymeleaf, PostgreSQL 17 e Flyway | Alta | Aprovado | Sim | I | COD; README |
| RNF-23 | O banco de desenvolvimento deve ser reproduzível com Docker Compose | Alta | Aprovado | Sim | D | README |
| RNF-24 | Mudanças no banco devem ser novas migrations; migrations já executadas não são alteradas | Alta | Aprovado | Sim | I | README |
| RNF-25 | O repositório deve estar no GitHub, com branch `main`, licença, README e `src` | Alta | Aprovado | Sim | I | A3 |
| RNF-26 | Os commits devem seguir uma convenção, ser atômicos e feitos pela conta do próprio autor | Alta | Aprovado (Conventional Commits, D-16) | Parcial: nem todo commit segue um padrão | I | A3 |

---

## 4. Verificação e critérios de aceitação

### 4.1 Estratégia

| Nível | Foco | Ferramenta | Situação |
|---|---|---|---|
| Unitário | Regras isoladas | JUnit, Mockito | Existe |
| Integração | Serviços com PostgreSQL | Spring Boot Test, Failsafe | Existe para estoque e operação (`EstoqueIntegracaoIT`, `PedidoOperacaoIT`) |
| Sistema | Fluxo principal completo pelo servidor | Spring Boot Test, MockMvc | Existe (`SistemaIT`) |
| Validação | Telas do totem, do início à confirmação | Roteiro de demonstração (Proposto) | A criar |
| Usabilidade | Pessoa nova fazendo um pedido | Roteiro com usuários (Proposto) | A criar |
| Estático | Qualidade do código | SonarQube Cloud | Existe |

### 4.2 Critérios cobertos por testes existentes

Formato: **Dado** (situação inicial), **Quando** (ação), **Então** (resultado esperado). Os nomes são das classes e métodos em `src/test/java`.

| ID | RF | Critério | Teste |
|---|---|---|---|
| CA-01 | RF-20 | **Dado** itens válidos e uma chave, **quando** o pedido for criado, **então** ele fica `AGUARDANDO_PAGAMENTO` com o total igual à soma dos subtotais | `PedidoTest.criarPedido_comItensValidos_calculaTotalEIniciaAguardandoPagamento`; `PedidoControllerTest.criarPedido_comDadosValidos_retorna201Created` |
| CA-02 | RF-09, RF-66 | **Dado** um pedido sem itens, **quando** for enviado, **então** é recusado com a regra RN01 | `PedidoTest.criarPedido_quandoListaVaziaOuNula_lancaExcecao`; `PedidoControllerTest.criarPedido_semItens_retorna400BadRequest` |
| CA-03 | RF-10 | **Dado** um item, **quando** a quantidade for menor que 1 ou maior que 10, **então** é recusado; 1 e 10 são aceitos | `PedidoTest.criarItem_quandoQuantidadeForaDoLimite_lancaExcecao`; `criarItem_comQuantidadeNoLimite_aceita` |
| CA-04 | RF-24 | **Dado** um pedido sem chave de idempotência, **quando** for criado, **então** é recusado (RN09) | `PedidoTest.criarPedido_quandoChaveIdempotenciaNula_lancaExcecao` |
| CA-05 | RF-28, RF-30 | **Dado** um pedido aguardando pagamento, **quando** o pagamento for aprovado, **então** é gravado com o valor do pedido e o pedido passa a `RECEBIDO` | `PagamentoServiceTest.registraPagamentoAprovadoEAvancaPedido` |
| CA-06 | RF-31 | **Dado** um pedido aguardando pagamento, **quando** o pagamento for recusado, **então** o pedido continua aguardando | `PagamentoServiceTest.registraPagamentoRecusadoSemAvancarPedido` |
| CA-07 | RF-28 | **Dado** um pedido que não aguarda pagamento, **quando** se tentar pagar, **então** é recusado (RN10) | `PagamentoServiceTest.rejeitaPedidoQueNaoAguardaPagamento` |
| CA-08 | RF-39 | **Dado** um pedido, **quando** percorrer as transições permitidas, **então** chega a `ENTREGUE` | `PedidoOperacaoServiceTest.avancarStatus_quandoFluxoCompletoDeOperacao_percorreTodosOsEstados` |
| CA-09 | RF-40 | **Dado** um pedido `EM_PREPARO`, **quando** se tentar cancelar, **então** é recusado e a situação se mantém | `PedidoOperacaoIT.avancarStatus_quandoCancelamentoEmPreparo_lancaExcecaoEMantemEstado` |
| CA-10 | RF-41 | **Dado** um pedido marcado como `PRONTO`, **quando** a chamada for consultada, **então** ele aparece | `PedidoOperacaoIT.listarProntosParaChamada_quandoPedidoPronto_retornaNaConsulta` |
| CA-11 | RF-53 | **Dado** saldo 10, **quando** se ajustar em -20, **então** é recusado e o saldo continua 10 | `EstoqueIntegracaoIT.naoDevePermitirSaldoNegativo` |
| CA-12 | RF-55 | **Dado** saldo 10 e mínimo 15, **quando** consultar estoque baixo, **então** o produto aparece; após entrada de 10, não aparece | `EstoqueIntegracaoIT.deveIdentificarProdutoComEstoqueBaixo` |

### 4.3 Demais critérios

| ID | RF | Critério | Situação | Teste |
|---|---|---|---|---|
| CA-13 | RF-05 | **Dado** um produto sem estoque, **quando** o cardápio abrir, **então** aparece "Esgotado" e ele não pode ser adicionado | Aprovado (E03) | `SistemaIT.cardapio` (só a API) |
| CA-14 | RF-09 | **Dado** uma sacola com um item, **quando** ele for removido, **então** aparece o estado vazio e não é possível pagar | Aprovado (E04) | A criar |
| CA-15 | RF-11 | **Dado** um item que esgotou, **quando** a sacola abrir, **então** o item mostra o aviso e o pagamento fica bloqueado | Aprovado (E05) | A criar |
| CA-16 | RF-14 | **Dado** itens na sacola, **quando** o cliente confirmar "Recomeçar", **então** a sacola esvazia; se cancelar, nada muda | Aprovado (E02) | A criar |
| CA-17 | RF-15 | **Dado** itens na sacola, **quando** passarem 30 s sem toque, **então** o aviso aparece; após mais 15 s, o pedido é cancelado (D-19) | Aprovado (E01) | A criar |
| CA-18 | RF-17 | **Dado** um nome vazio, com 1 letra ou com mais de 20, **quando** continuar, **então** a mensagem correspondente aparece e o fluxo não avança | Aprovado (E07, E08) | `NomeClienteTest` (só a regra; falta a tela) |
| CA-19 | RF-21 | **Dado** um produto de R$ 12,90, **quando** a requisição informar outro preço, **então** o pedido usa R$ 12,90 | Proposto: o preço informado pode ser ignorado ou recusado | `PedidoServiceTest.criaPedidoComPrecoDoCadastroENumeroDoDia` |
| CA-20 | RF-22 | **Dado** um produto com 2 unidades, **quando** se pedirem 3, **então** o pedido é recusado | Aprovado (BPMN) | `PedidoServiceTest.recusaQuantidadeMaiorQueOSaldo`; `SistemaIT.pedidoAcimaDoSaldo` |
| CA-21 | RF-25 | **Dado** um pedido criado, **quando** a mesma chave for enviada de novo, **então** o mesmo pedido é devolvido | Proposto | `PedidoServiceTest.devolvePedidoExistenteQuandoChaveSeRepete`; `SistemaIT.chaveRepetidaEAbandono` |
| CA-22 | RF-42 | **Dado** um pedido sem pagamento aprovado, **quando** o painel tentar marcá-lo como `RECEBIDO`, **então** é recusado | Aprovado (VG 3.6) | `SistemaIT.painelNaoRecebePedidoSemPagamento` |
| CA-23 | RF-60, RF-61 | **Dado** um usuário sem login, **quando** acessar `/operacao`, **então** o acesso é negado | Aprovado (VG 3.2) | `SistemaIT.paginasDaEquipe` |

---

## 5. Rastreabilidade

### 5.1 Requisitos, regras, telas, código e testes

| Requisitos | UC | Tela ou erro | Regras | Código principal | Aceitação |
|---|---|---|---|---|---|
| RF-01 a RF-05 | UC-01 | PR p.1, 2; E03 | RN-11 a RN-13, RN-22 | `TotemController`, `CardapioService`, `totem.js` | CA-13 |
| RF-06 a RF-16 | UC-01 | PR p.3, 4, 13, 14, 17, 18; E01, E02, E04 a E06, E17 | RN-01, RN-16 a RN-20 | `totem.js`, `ItemPedido` | CA-02, CA-03, CA-14 a CA-17 |
| RF-17 a RF-19 | UC-01 | PR p.5 a 7; E07, E08 | RN-28, RN-29 | `totem.js`, `NomeCliente`, `TipoConsumo` | CA-18 |
| RF-20 a RF-27 | UC-01 | API `/pedidos` | RN-01, RN-03, RN-09, RN-14, RN-23 a RN-27 | `PedidoController`, `PedidoService`, `Pedido`, `ItemPedido` | CA-01, CA-04, CA-19 a CA-21 |
| RF-28 a RF-37 | UC-01 | PR p.8 a 10, 15; E09 a E11 | RN-10, RN-21, RN-30 a RN-39 | `PagamentoController`, `PagamentoService`, `Pagamento` | CA-05 a CA-07 |
| RF-38 a RF-45 | UC-02 | `/operacao`, `/operacao/historico`, `/chamada` | RN-05, RN-07, RN-36, RN-52 a RN-55 | `OperacaoController`, `PedidoOperacaoService`, `StatusPedido` | CA-08 a CA-10, CA-22 |
| RF-46 a RF-51 | UC-03 | `/gestao/produtos`, `/gestao/categorias` | RN-11, RN-12, RN-14, RN-15 | `ProdutoController`, `ProdutoService`, `CategoriaController`, `CategoriaService` | `SistemaIT.cadastroDeProduto`, `SistemaIT.cadastroDeCategoria` |
| RF-52 a RF-58 | UC-04 | `/gestao/estoque` | RN-42 a RN-51 | `EstoqueController`, `EstoqueService`, `MovimentacaoEstoque` | CA-11, CA-12, CA-20 |
| RF-59 a RF-62 | UC-05, UC-06 | `/login`, `/gestao/funcionarios`, `/gestao/clientes` | RN-56 a RN-60 | `SecurityConfig`, `FuncionarioService`, `ClienteService` | CA-23 |
| RF-63 a RF-65 | UC-07 | `/gestao/relatorios` | RN-48, RN-61 | `RelatorioController`, `RelatorioService` | `SistemaIT.fluxoPrincipal` |
| RF-66 a RF-71 | UC-01 | E12 a E16 | RN-40, RN-41 | `ApiExceptionHandler`, `totem.js` | CA-02 |

### 5.2 Atendimento ao enunciado

| Exigência | Onde está | Situação atual |
|---|---|---|
| Problema, atores e tecnologias | Seções 1.2, 2.3 e 2.4 | Documentado |
| Três ou mais requisitos funcionais | Seção 3.2 | Documentado |
| Requisitos de qualidade | Seção 3.4 | Documentado |
| Fluxo principal com critérios de aceitação | Seções 3.3 e 4 | Documentado; telas do totem implementadas |
| Um cadastro ou registro | RF-20, RF-28, RF-46 | Implementado |
| Uma consulta | RF-27, RF-32, RF-38 | Implementado |
| Uma regra validada por testes | RN-01, RN-05, RN-07, RN-10 | Implementado |
| Cadastro de produtos | RF-46 a RF-51 | Implementado |
| Gestão de pedidos | RF-38 a RF-45 | Implementado; RF-44 parcial |
| Controle de estoque | RF-52 a RF-58 | Implementado |
| Pagamentos | RF-28 a RF-37 | Implementado; RF-34 parcial |
| Telas de produtos, pedidos, estoque, clientes e relatórios | RF-46, RF-38, RF-58, RF-62, RF-63 | Implementadas |
| UML de casos de uso, classes e sequência, e BPM | [docs/modelagem](docs/modelagem/README.md) | Há diagramas desatualizados no pagamento |
| Protótipo de pedidos e estoque | [prototipos](prototipos/README.md) | Só o totem |
| Cobertura de 75% e quality gate | RNF-17, RNF-18 | Cobertura de 98,3% das linhas Java; quality gate aprovado nos PRs #23 e #24 |
| Plano de testes e usabilidade | RNF-20 | **Faltam** o plano e o teste de usabilidade |

---

## Apêndice A: Glossário

| Termo | Definição |
|---|---|
| Totem | Terminal de autoatendimento onde o cliente faz o pedido |
| Sacola | Itens escolhidos pelo cliente antes de o pedido ser gravado |
| Pedido | Registro de uma compra, com itens, total e situação. Nasce aguardando pagamento |
| Item do pedido | Produto, quantidade, preço aplicado e subtotal |
| Número de chamada | Número do pedido, único dentro de um dia |
| Pagamento simulado | Registro de demonstração, sem cobrança real |
| Movimentação de estoque | Entrada, saída por venda, ajuste ou estorno |
| Estoque baixo | Saldo menor ou igual ao estoque mínimo do produto |
| Esgotado | Produto com controle de estoque e saldo zero |
| Chave de idempotência | Código único enviado na criação do pedido para impedir gravação repetida |
| Quality gate | Conjunto de condições que a análise estática precisa aprovar |

## Apêndice B: Pendências (TBD)

As opções e sugestões estão em [regras-de-negocio.md](regras-de-negocio.md#8-decisões-pendentes).

| ID | Assunto | Itens afetados |
|---|---|---|
| D-01 | Texto das regras RN-02, RN-04, RN-06 e RN-08 | Catálogo de regras e diagramas |
| D-09 | Obrigatoriedade da gestão de clientes (perguntar ao professor) | RF-62 |
| D-13 | Tempos do Pix e do retorno após a confirmação | RF-34, RF-37 |
| D-17 | "Do zero" ou "sistema legado" no enunciado (perguntar ao professor) | Relatório escrito |
| D-18 | Prioridades dos requisitos e relatórios | Seção 3 |

As demais pendências foram decididas e estão em [decisoes.md](decisoes.md).

## Apêndice C: Atributos mínimos de dados

Comparação entre o item 2.3 do PDF de temas e o banco atual.

| Exigido | Como o banco atende | Observação |
|---|---|---|
| **Produtos:** ID, Nome, Categoria, Preço, Estoque | `produtos` (com `categoria_id`) e `estoques.quantidade` | Estoque em tabela própria |
| **Pedidos:** ID, ID_Cliente, ID_Produto, Quantidade, Valor_Total, Status | `pedidos` (`cliente_id`, `valor_total`, `status`) e `itens_pedido` (`produto_id`, `quantidade`) | Separado para o pedido ter vários produtos |
| **Clientes:** ID, Nome, CPF, Telefone | `clientes` | Cadastro em `/gestao/clientes` |
| **Funcionários:** ID, Nome, Cargo, Login, Senha | `funcionarios` (`senha_hash`, `perfil`) | Senha gravada como hash BCrypt; cadastro em `/gestao/funcionarios` |
| **Estoque:** ID, ID_Produto, Quantidade_Entrada, Quantidade_Saída | `estoques` (saldo) e `movimentacoes_estoque` (tipo e quantidade com sinal) | Entradas e saídas saem da soma das movimentações. Confirmar com o professor se a equivalência é aceita |

O banco tem ainda `categorias` e `pagamentos`.

CRUD pedido no item 2.3: criar produtos e pedidos, consultar estoque e pedidos, atualizar produtos ou pedidos e excluir produtos ou cancelar pedidos. Todas essas operações existem por tela ou API.

## Apêndice D: Defeitos e divergências conhecidos

Identificados por leitura do código em 29/11/2026 e revisados da mesma forma em 30/11/2026, **sem reprodução em execução**.

### Defeitos

| ID | Descrição original | Itens afetados | Prior. | Situação em 30/11/2026 |
|---|---|---|---|---|
| DEF-01 | O preço do item vem de quem chama a API, não do cadastro | RF-21, RN-03 | Alta | Resolvido |
| DEF-02 | Não se verifica se o produto existe, está ativo ou tem saldo; produto inexistente só falha no banco | RF-22, RF-23 | Alta | Resolvido |
| DEF-03 | O fluxo de pedido, pagamento e cancelamento não usa o `EstoqueService` | RF-56, RF-57 | Alta | Resolvido |
| DEF-04 | O botão "Confirmar Pagamento" do painel muda o pedido para `RECEBIDO` sem registrar pagamento | RF-42, RN-36 | Alta | Resolvido |
| DEF-05 | O painel e a API não exigem autenticação | RF-60, RF-61 | Alta | Resolvido |
| DEF-06 | Repetir a chave de idempotência viola a restrição do banco e tende a gerar erro 500 | RF-25, RNF-15 | Média | Resolvido |
| DEF-07 | O número de chamada é sorteado ou informado pelo cliente da API; repetição no dia ou valor menor que 1 falha no banco | RF-26, RNF-15 | Média | Resolvido na API: número sequencial gerado pelo sistema |
| DEF-08 | O limite de 10 vale por linha: o mesmo produto em duas linhas o ultrapassa, e a segunda baixa de estoque seria recusada | RN-16, RN-44 | Média | Resolvido |
| DEF-09 | O nome do cliente é opcional e não é validado (aceita até 100 caracteres no banco) | RF-17 | Média | Resolvido |
| DEF-10 | Não há campo para "Comer aqui" ou "Levar" | RF-18 | Média | Resolvido |
| DEF-11 | Item sem `produtoId` lança exceção não tratada | RNF-15 | Baixa | Resolvido |
| DEF-12 | A API aceita preço zero, mas um pedido de total zero não pode ser pago (o banco exige valor maior que zero) | RN-32 | Baixa | Resolvido no cadastro, que não aceita preço zero |
| DEF-13 | O CI não falha com cobertura abaixo de 75% nem com quality gate reprovado | RNF-17, RNF-18 | Alta | Resolvido: a cobertura bloqueia o build, e a regra da `main` exige o quality gate aprovado |
| DEF-14 | `POST /pedidos/{id}/pagamentos` é público: quem tiver acesso à rede pode marcar como pago um pedido em aberto. O pagamento é simulado | RF-28, RNF-08 | Média | Aberto |
| DEF-15 | Desativar um funcionário bloqueia novos logins, mas não encerra a sessão que já estava aberta | RF-59, RN-59 | Média | Aberto |

### Divergências entre documentos

| ID | Descrição | Encaminhamento |
|---|---|---|
| DIV-01 | BPMN, casos de uso e sequência mostram pagamento no balcão; protótipo, catálogo, README e migration V1.2 mostram no totem | Vale o totem; diagramas marcados como desatualizados |
| DIV-02 | O protótipo exibe "Comer aqui" no cardápio, antes da tela em que o cliente escolhe | Resolvido em D-11: ajustar o protótipo |
| DIV-03 | Categorias e preços diferem entre protótipo, dados de desenvolvimento e visão geral | Resolvido em D-07: usar a lista do protótipo; ajustar os dados de desenvolvimento |
| DIV-04 | O enunciado pede exclusão de produtos; a visão geral fala em desativação | Resolvido em D-12: excluir sem histórico, desativar com histórico |
| DIV-05 | O enunciado pede sistema "do zero", mas o roteiro do relatório cita "sistema legado" | D-17 |
