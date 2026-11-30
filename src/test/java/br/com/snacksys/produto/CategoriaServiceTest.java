package br.com.snacksys.produto;

import br.com.snacksys.estoque.ProdutoRepository;
import br.com.snacksys.pedido.RegraNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoriaServiceTest {

    @Mock private CategoriaRepository categoriaRepository;
    @Mock private ProdutoRepository produtoRepository;
    @InjectMocks private CategoriaService service;

    @Test
    void criaCategoriaSemEspacosSobrando() {
        when(categoriaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        assertEquals("Cafés", service.criar(" Cafés ").getNome());
    }

    @Test
    void recusaNomeInvalidoOuRepetido() {
        Categoria existente = mock(Categoria.class);
        when(existente.getId()).thenReturn(1L);
        when(categoriaRepository.findByNomeIgnoreCase("doces")).thenReturn(Optional.of(existente));
        String longo = "x".repeat(101);

        assertThrows(RegraNegocioException.class, () -> service.criar(null));
        assertThrows(RegraNegocioException.class, () -> service.criar(" "));
        assertThrows(RegraNegocioException.class, () -> service.criar(longo));
        assertThrows(RegraNegocioException.class, () -> service.criar("doces"));
    }

    @Test
    void renomeiaMantendoOProprioNome() {
        Categoria categoria = mock(Categoria.class);
        when(categoria.getId()).thenReturn(1L);
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria));
        when(categoriaRepository.findByNomeIgnoreCase("DOCES")).thenReturn(Optional.of(categoria));

        service.renomear(1L, "DOCES");

        verify(categoria).renomear("DOCES");
    }

    @Test
    void alternaSituacao() {
        Categoria categoria = new Categoria("Doces");
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria));

        service.alternarAtiva(1L);

        assertFalse(categoria.isAtiva());
    }

    @Test
    void soExcluiCategoriaSemProdutos() {
        Categoria categoria = new Categoria("Doces");
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria));
        when(produtoRepository.existsByCategoriaId(1L)).thenReturn(true, false);

        assertThrows(RegraNegocioException.class, () -> service.excluir(1L));
        service.excluir(1L);

        verify(categoriaRepository, times(1)).delete(categoria);
    }

    @Test
    void recusaCategoriaInexistente() {
        assertThrows(RegraNegocioException.class, () -> service.excluir(9L));
    }
}
