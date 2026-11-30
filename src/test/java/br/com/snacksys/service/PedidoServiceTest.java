package br.com.snacksys.service;

import br.com.snacksys.estoque.Estoque;
import br.com.snacksys.estoque.EstoqueRepository;
import br.com.snacksys.estoque.Produto;
import br.com.snacksys.estoque.ProdutoRepository;
import br.com.snacksys.pedido.Pedido;
import br.com.snacksys.pedido.PedidoRepository;
import br.com.snacksys.pedido.RegraNegocioException;
import br.com.snacksys.pedido.TipoConsumo;
import br.com.snacksys.produto.Categoria;
import br.com.snacksys.service.PedidoService.ItemSolicitado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PedidoServiceTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private EstoqueRepository estoqueRepository;

    @InjectMocks
    private PedidoService pedidoService;

    private final Categoria categoria = new Categoria("Salgados");
    private final Produto produto = new Produto();

    @BeforeEach
    void preparar() {
        produto.setNome("Pão de queijo");
        produto.setCategoria(categoria);
        produto.setPreco(new BigDecimal("12.90"));
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto));
        when(pedidoRepository.proximoNumeroChamada(any())).thenReturn(7);
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void criaPedidoComPrecoDoCadastroENumeroDoDia() {
        Pedido pedido = criar(List.of(new ItemSolicitado(1L, 2)), "  josé   da silva ", TipoConsumo.LEVAR);

        assertEquals(new BigDecimal("25.80"), pedido.getValorTotal());
        assertEquals(7, pedido.getNumeroChamada());
        assertEquals("josé da silva", pedido.getNomeChamada());
        assertEquals(TipoConsumo.LEVAR, pedido.getTipoConsumo());
    }

    @Test
    void somaLinhasRepetidasDoMesmoProduto() {
        Pedido pedido = criar(List.of(new ItemSolicitado(1L, 4), new ItemSolicitado(1L, 6)));

        assertEquals(1, pedido.getItens().size());
        assertEquals(10, pedido.getItens().getFirst().getQuantidade());
    }

    @Test
    void recusaMaisDeDezUnidadesDoMesmoProduto() {
        assertRegra("RN16", () -> criar(List.of(new ItemSolicitado(1L, 6), new ItemSolicitado(1L, 5))));
        assertRegra("RN16", () -> criar(List.of(new ItemSolicitado(1L, Integer.MAX_VALUE))));
    }

    @Test
    void devolvePedidoExistenteQuandoChaveSeRepete() {
        UUID chave = UUID.randomUUID();
        Pedido existente = mock(Pedido.class);
        when(pedidoRepository.findByChaveIdempotencia(chave)).thenReturn(Optional.of(existente));

        assertSame(existente, pedidoService.criarPedido(chave, List.of(), null, null));
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    void recusaDadosObrigatoriosAusentes() {
        List<ItemSolicitado> itens = List.of(new ItemSolicitado(1L, 1));
        assertRegra("RN09", () -> pedidoService.criarPedido(null, itens, "Ana", TipoConsumo.LEVAR));
        assertRegra("RN01", () -> criar(null));
        assertRegra("RN01", () -> criar(List.of()));
        assertRegra("RN01", () -> criar(Collections.singletonList(null)));
        assertRegra("RN01", () -> criar(List.of(new ItemSolicitado(null, 1))));
        assertRegra("RN01", () -> criar(List.of(new ItemSolicitado(1L, 0))));
        assertRegra("RN28", () -> criar(itens, "A", TipoConsumo.LEVAR));
        assertRegra("RN29", () -> criar(itens, "Ana", null));
    }

    @Test
    void recusaProdutoInexistenteOuInativo() {
        assertRegra("RN14", () -> criar(List.of(new ItemSolicitado(99L, 1))));
        produto.setAtivo(false);
        assertRegra("RN14", () -> criar(List.of(new ItemSolicitado(1L, 1))));
    }

    @Test
    void recusaProdutoDeCategoriaInativa() {
        categoria.alternarAtiva();
        assertRegra("RN14", () -> criar(List.of(new ItemSolicitado(1L, 1))));
    }

    @Test
    void recusaQuantidadeMaiorQueOSaldo() {
        produto.setControlaEstoque(true);
        assertRegra("RN13", () -> criar(List.of(new ItemSolicitado(1L, 1))));

        Estoque estoque = mock(Estoque.class);
        when(estoque.getQuantidade()).thenReturn(2);
        when(estoqueRepository.findByProdutoId(1L)).thenReturn(Optional.of(estoque));
        assertRegra("RN13", () -> criar(List.of(new ItemSolicitado(1L, 3))));
        assertNotNull(criar(List.of(new ItemSolicitado(1L, 2))));
    }

    @Test
    void deveBuscarPedidoPorId() {
        when(pedidoRepository.findById(1L)).thenReturn(Optional.of(mock(Pedido.class)));
        assertTrue(pedidoService.buscarPorId(1L).isPresent());
    }

    @Test
    void deveListarTodosOsPedidos() {
        when(pedidoRepository.findAll()).thenReturn(List.of(mock(Pedido.class)));
        assertEquals(1, pedidoService.listarTodos().size());
    }

    private Pedido criar(List<ItemSolicitado> itens) {
        return criar(itens, "Ana", TipoConsumo.COMER_AQUI);
    }

    private Pedido criar(List<ItemSolicitado> itens, String nome, TipoConsumo tipo) {
        return pedidoService.criarPedido(UUID.randomUUID(), itens, nome, tipo);
    }

    private static void assertRegra(String regra, org.junit.jupiter.api.function.Executable acao) {
        assertEquals(regra, assertThrows(RegraNegocioException.class, acao).getRegra());
    }
}
