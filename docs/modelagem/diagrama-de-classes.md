# Diagrama de classes

Retrata o código em `src/main/java` em 29/11/2026. Para manter a leitura simples, mostra os atributos principais e omite getters e métodos privados.

## Domínio

```mermaid
classDiagram
    class Pedido {
        -Long id
        -Long clienteId
        -UUID chaveIdempotencia
        -Integer numeroChamada
        -LocalDate dataChamada
        -String nomeChamada
        -StatusPedido status
        -BigDecimal valorTotal
        +alterarStatus(StatusPedido)
    }
    class ItemPedido {
        -Long id
        -Long produtoId
        -int quantidade
        -BigDecimal precoUnitario
        -BigDecimal subtotal
    }
    class StatusPedido {
        <<enumeration>>
        AGUARDANDO_PAGAMENTO
        RECEBIDO
        EM_PREPARO
        PRONTO
        ENTREGUE
        CANCELADO
        +podeTransicionarPara(StatusPedido) boolean
    }
    class Pagamento {
        -Long id
        -FormaPagamento forma
        -StatusPagamento status
        -BigDecimal valor
        -OffsetDateTime registradoEm
    }
    class FormaPagamento {
        <<enumeration>>
        PIX
        CARTAO_CREDITO
        CARTAO_DEBITO
    }
    class StatusPagamento {
        <<enumeration>>
        PENDENTE
        APROVADO
        RECUSADO
    }
    class Produto {
        -Long id
        -boolean controlaEstoque
    }
    class Estoque {
        -Long id
        -Long produtoId
        -int quantidade
        -OffsetDateTime atualizadoEm
    }
    class MovimentacaoEstoque {
        -Long id
        -Long produtoId
        -Long pedidoId
        -Long funcionarioId
        -Tipo tipo
        -int quantidade
        -String motivo
    }

    Pedido "1" *-- "1..*" ItemPedido : contém
    Pedido --> StatusPedido
    Pagamento "0..*" --> "1" Pedido
    Pagamento --> FormaPagamento
    Pagamento --> StatusPagamento
    Estoque ..> Produto : produtoId
    MovimentacaoEstoque ..> Produto : produtoId
```

As setas tracejadas indicam ligação apenas por identificador, sem referência entre objetos.

## Controladores, serviços e repositórios

```mermaid
classDiagram
    class PedidoController
    class PagamentoController
    class OperacaoController
    class HomeController
    class PedidoService {
        +criarPedido()
        +buscarPorId()
        +listarTodos()
    }
    class PagamentoService {
        +registrar()
        +listarPorPedido()
    }
    class PedidoOperacaoService {
        +avancarStatus()
        +listarFilaOperacaoDoDia()
        +listarProntosParaChamadaDoDia()
    }
    class EstoqueService {
        +baixarEstoque()
        +estornarEstoque()
        +registrarEntrada()
        +ajustarEstoque()
        +consultarSaldo()
        +consultarHistorico()
        +consultarEstoqueBaixo()
    }
    class PedidoRepository {
        <<interface>>
    }
    class PagamentoRepository {
        <<interface>>
    }
    class EstoqueRepository {
        <<interface>>
    }
    class ProdutoRepository {
        <<interface>>
    }
    class MovimentacaoEstoqueRepository {
        <<interface>>
    }

    PedidoController --> PedidoService
    PagamentoController --> PagamentoService
    OperacaoController --> PedidoOperacaoService
    PedidoService --> PedidoRepository
    PagamentoService --> PedidoRepository
    PagamentoService --> PagamentoRepository
    PedidoOperacaoService --> PedidoRepository
    EstoqueService --> EstoqueRepository
    EstoqueService --> ProdutoRepository
    EstoqueService --> MovimentacaoEstoqueRepository
```

Nenhum controlador usa o `EstoqueService` (defeito DEF-03 nos requisitos). As tabelas `categorias`, `funcionarios` e `clientes` existem no banco, mas ainda não têm classes.
