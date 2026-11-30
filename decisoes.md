# Decisões do projeto

Registro das decisões do SnackSys. Os detalhes estão em [requisitos.md](requisitos.md) e [regras-de-negocio.md](regras-de-negocio.md).

## Decisões aprovadas

Consolidadas em 29/11/2026 a partir do que já está no código, nos documentos e no enunciado. O grupo deve revisá-las na próxima reunião.

| ID | Decisão | Origem |
|---|---|---|
| DA-01 | Tecnologias: Java 21, Spring Boot, Maven, Thymeleaf, PostgreSQL 17, Flyway e Docker Compose | Código e README |
| DA-02 | O pagamento é simulado e feito no totem, sem funcionário e sem dados de cartão | Protótipo, catálogo de erros, README e migration V1.2 |
| DA-03 | Formas de pagamento aceitas hoje: Pix, crédito e débito | Código |
| DA-04 | O pedido é gravado como `AGUARDANDO_PAGAMENTO` e passa a `RECEBIDO` com pagamento aprovado | Código |
| DA-05 | Situações: `AGUARDANDO_PAGAMENTO`, `RECEBIDO`, `EM_PREPARO`, `PRONTO`, `ENTREGUE` e `CANCELADO` | Código e banco |
| DA-06 | O cancelamento só é permitido antes do preparo | Código |
| DA-07 | Cada item aceita de 1 a 10 unidades | Código e banco |
| DA-08 | O estoque é controlado por unidade de produto, e o controle é opcional por produto | Código e banco |
| DA-09 | Perfis de funcionário: Gerente e Atendente | Banco |
| DA-10 | O totem exige nome (2 a 20 letras) e a escolha entre comer aqui ou levar. Ainda não implementado | Catálogo de erros e protótipo |
| DA-11 | Cadastro de produtos, gestão de clientes e relatórios fazem parte do sistema. Ainda não implementados | Enunciado e visão geral |
| DA-12 | A numeração de regras do código (RN01, RN03, RN05, RN07, RN09, RN10) é mantida no catálogo | Código |
| DA-13 | Requisitos e regras registram separadamente a situação da decisão e o estado da implementação | Documentação |

## Questões pendentes

As opções e sugestões estão na [seção 8 do catálogo de regras](regras-de-negocio.md#8-decisões-pendentes).

| ID | Questão | Quem decide |
|---|---|---|
| D-01 | Textos das regras RN-02, RN-04, RN-06 e RN-08 | Grupo |
| D-02 | Chamar o cliente por nome, número ou ambos | Grupo |
| D-03 | Pagamento em dinheiro | Grupo |
| D-04 | Erro E13 (pagamento aprovado, pedido não gravado) | Grupo |
| D-05 | Regras de cancelamento e reembolso | Grupo |
| D-06 | Momento da baixa de estoque | Grupo |
| D-07 | Categorias e vitrines | Grupo |
| D-08 | Permissões por perfil | Grupo |
| D-09 | Obrigatoriedade da gestão de clientes | Professor |
| D-10 | Caracteres aceitos no nome | Grupo |
| D-11 | Momento da escolha entre comer aqui ou levar | Grupo |
| D-12 | Excluir ou desativar produtos | Grupo |
| D-13 | Tempos do Pix e do retorno ao início | Grupo |
| D-14 | "Editar item" e sugestões na sacola | Grupo |
| D-15 | Metas de desempenho | Grupo |
| D-16 | Convenção de commits | Grupo |
| D-17 | Sistema "do zero" ou "legado" no relatório | Professor |
| D-18 | Prioridades dos requisitos e relatórios | Grupo |
| D-19 | Momento em que o totem grava o pedido | Grupo |
