# Modelagem do SnackSys

| Diagrama | Arquivo | Situação em 29/11/2026 |
|---|---|---|
| Casos de uso | [UML.png](UML.png) | **Desatualizado:** o atendente aparece simulando o pagamento |
| Sequência | [DiagramaDeSequencia.png](DiagramaDeSequencia.png) | **Desatualizado:** manda o cliente ao caixa, cita `TotemController`, que não existe, e mostra reserva de estoque, que não foi implementada |
| Processo (BPMN) | [BPMN.png](BPMN.png) | **Desatualizado:** o pagamento é registrado no balcão e há verificação de estoque, que não foi implementada |
| Entidade-relacionamento | [DER.png](DER.png) | Confere em geral com o banco. Desde a migration V1.2, o funcionário é opcional no pagamento |
| Classes | [diagrama-de-classes.md](diagrama-de-classes.md) | Reflete o código atual |

## O que vale quando houver diferença

O pagamento é **simulado e feito no totem** (decisão DA-02 em [decisoes.md](../../decisoes.md)). O fluxo correto está na [seção 3.3 dos requisitos](../../requisitos.md#33-casos-de-uso).

Os casos de uso e o diagrama de sequência citam `RN04` e `RN06`, cujos textos não foram encontrados (decisão D-01).

## Pendências

- Refazer os diagramas de casos de uso, sequência e processo.
- Atualizar o diagrama de classes quando o back-end mudar.
