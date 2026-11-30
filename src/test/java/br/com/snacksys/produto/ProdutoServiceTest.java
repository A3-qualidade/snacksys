package br.com.snacksys.produto;

import br.com.snacksys.estoque.EstoqueRepository;
import br.com.snacksys.estoque.EstoqueService;
import br.com.snacksys.estoque.MovimentacaoEstoqueRepository;
import br.com.snacksys.estoque.Produto;
import br.com.snacksys.estoque.ProdutoRepository;
import br.com.snacksys.pedido.RegraNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProdutoServiceTest {

    @Mock private ProdutoRepository produtoRepository;
    @Mock private CategoriaRepository categoriaRepository;
    @Mock private EstoqueRepository estoqueRepository;
    @Mock private MovimentacaoEstoqueRepository movimentacaoRepository;
    @Mock private EstoqueService estoqueService;
    @InjectMocks private ProdutoService service;

    @Test
    void criaProdutoComRegistroDeEstoque() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(new Categoria("Doces")));
        when(produtoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Produto produto = service.criar(form(true));

        assertEquals("Brownie", produto.getNome());
        assertNull(produto.getDescricao());
        verify(estoqueService).garantirEstoque(produto.getId());
    }

    @Test
    void naoCriaEstoqueParaProdutoSemControle() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(new Categoria("Doces")));
        when(produtoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.criar(form(false));

        verifyNoInteractions(estoqueService);
    }

    @Test
    void recusaCategoriaInexistente() {
        ProdutoForm form = form(true);
        assertRegra("RN11", () -> service.criar(form));
    }

    @Test
    void atualizaProdutoExistente() {
        Produto produto = new Produto();
        when(produtoRepository.findById(5L)).thenReturn(Optional.of(produto));
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(new Categoria("Doces")));
        when(produtoRepository.save(produto)).thenReturn(produto);

        service.atualizar(5L, form(false));

        assertEquals(new BigDecimal("10.90"), produto.getPreco());
    }

    @Test
    void alternaDisponibilidade() {
        Produto produto = new Produto();
        when(produtoRepository.findById(5L)).thenReturn(Optional.of(produto));

        service.alternarAtivo(5L);
        assertFalse(produto.isAtivo());
        service.alternarAtivo(5L);
        assertTrue(produto.isAtivo());
    }

    @Test
    void naoExcluiProdutoComPedidos() {
        when(produtoRepository.findById(5L)).thenReturn(Optional.of(new Produto()));
        when(produtoRepository.possuiPedidos(5L)).thenReturn(true);

        assertRegra("RN15", () -> service.excluir(5L));
        verify(produtoRepository, never()).delete(any());
    }

    @Test
    void excluiProdutoSemPedidosComSeuEstoque() {
        Produto produto = new Produto();
        when(produtoRepository.findById(5L)).thenReturn(Optional.of(produto));

        service.excluir(5L);

        verify(movimentacaoRepository).deleteByProdutoId(5L);
        verify(estoqueRepository).deleteByProdutoId(5L);
        verify(produtoRepository).delete(produto);
    }

    @Test
    void buscaVaziaListaTudo() {
        when(produtoRepository.findByNomeContainingIgnoreCaseOrderByNomeAsc("")).thenReturn(List.of(new Produto()));
        assertEquals(1, service.listar(null).size());
        assertEquals(1, service.listar("  ").size());
    }

    @Test
    void recusaProdutoInexistente() {
        assertRegra("RN14", () -> service.buscar(99L));
    }

    private static ProdutoForm form(boolean controlaEstoque) {
        ProdutoForm form = new ProdutoForm();
        form.setNome(" Brownie ");
        form.setCategoriaId(1L);
        form.setDescricao(" ");
        form.setPreco(new BigDecimal("10.90"));
        form.setControlaEstoque(controlaEstoque);
        return form;
    }

    private static void assertRegra(String regra, org.junit.jupiter.api.function.Executable acao) {
        assertEquals(regra, assertThrows(RegraNegocioException.class, acao).getRegra());
    }
}
