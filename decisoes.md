# Decisões do projeto

Registro das decisões do SnackSys. Os detalhes estão em [requisitos.md](requisitos.md) e [regras-de-negocio.md](regras-de-negocio.md).

## Decisões aprovadas

### Base do projeto

Já estão no código, nos documentos ou no enunciado.

| ID | Decisão | Origem |
|---|---|---|
| DA-01 | Tecnologias: Java 21, Spring Boot, Maven, Thymeleaf, PostgreSQL 17, Flyway e Docker Compose | Código e README |
| DA-02 | O pagamento é simulado e feito no totem, sem funcionário e sem dados de cartão | Protótipo, catálogo de erros, README e migration V1.2 |
| DA-03 | Formas de pagamento aceitas: Pix, crédito e débito | Código |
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

### Decisões tomadas pelo grupo

Respostas registradas em 29/11/2026, com as sugestões dos documentos anteriores.

| ID | Decisão | Afeta |
|---|---|---|
| D-02 | O cliente é chamado pelo nome e pelo número sequencial do dia | RN-27, RF-26 |
| D-03 | Pagamento em dinheiro fica fora do MVP | RN-31, RF-33 |
| D-04 | O caso E13 (pagamento aprovado, pedido não gravado) fica fora do MVP | RN-41, RF-71 |
| D-05 | Cancelamento feito por atendente ou gerente, com motivo. Se houver pagamento aprovado, registra-se reembolso simulado | RN-55, RF-45, RF-57 |
| D-06 | O estoque é baixado quando o pagamento é aprovado | RN-51, RF-56 |
| D-07 | Categorias: Salgados, Sanduíches, Doces, Cafés, Sucos e Chás. "Mais pedidos" e "Novidades" são vitrines, não categorias | RF-03 |
| D-08 | Matriz de permissões da [seção 5 das regras](regras-de-negocio.md#5-permissões-por-perfil) e dois perfis | RN-38, RF-61, UC-06 |
| D-10 | O nome aceita acentos e espaços. Contam só as letras | RN-28, RF-17 |
| D-11 | A escolha "Comer aqui" ou "Levar" só aparece quando o cliente chega à tela própria | RF-18, DIV-02 |
| D-12 | Produto sem histórico de pedidos pode ser excluído. Com histórico, só pode ser desativado | RN-15, RF-50 |
| D-14 | "Editar item" fica fora do MVP. As sugestões mostram produtos disponíveis | RF-12, RF-13 |
| D-15 | Metas de desempenho: 2 s para responder a um toque e 3 s para registrar um pedido | RNF-01, RNF-02 |
| D-16 | Convenção de commits: Conventional Commits | RNF-26 |
| D-19 | O pedido é gravado ao confirmar o pagamento. Se o cliente abandonar o totem, o pedido vai para `CANCELADO` e não é apagado | RN-19, RF-15, RF-20, CA-17 |

## Ações decorrentes das decisões

Mudanças que não são de documento e precisam ser feitas por quem cuida do protótipo e do código.

| Ação | Decisão | Responsável |
|---|---|---|
| Remover "Dinheiro" da tela de pagamento no protótipo | D-03 | A definir |
| Esconder "Comer aqui" até o cliente escolher o tipo de pedido | D-11 | A definir |
| Trocar "apagado" por "cancelado" nos textos de inatividade do protótipo e do catálogo | D-19 | A definir |

## Questões pendentes

Estas não tinham uma sugestão aplicável.

| ID | Questão | Quem decide |
|---|---|---|
| D-01 | Textos das regras reservadas RN-02, RN-04, RN-06 e RN-08 | Quem fez os diagramas |
| D-09 | A gestão de clientes é obrigatória? | Professor |
| D-13 | Tempos do Pix e do retorno ao início | Grupo |
| D-17 | O sistema é "do zero" ou "legado" no relatório? | Professor |
| D-18 | Prioridades dos requisitos e ordem dos relatórios | Grupo, em reunião |
