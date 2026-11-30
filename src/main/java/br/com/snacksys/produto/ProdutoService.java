package br.com.snacksys.produto;

import br.com.snacksys.estoque.EstoqueRepository;
import br.com.snacksys.estoque.EstoqueService;
import br.com.snacksys.estoque.MovimentacaoEstoqueRepository;
import br.com.snacksys.estoque.Produto;
import br.com.snacksys.estoque.ProdutoRepository;
import br.com.snacksys.pedido.RegraNegocioException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProdutoService {

    private final ProdutoRepository produtoRepository;
    private final CategoriaRepository categoriaRepository;
    private final EstoqueRepository estoqueRepository;
    private final MovimentacaoEstoqueRepository movimentacaoRepository;
    private final EstoqueService estoqueService;

    public ProdutoService(ProdutoRepository produtoRepository,
                          CategoriaRepository categoriaRepository,
                          EstoqueRepository estoqueRepository,
                          MovimentacaoEstoqueRepository movimentacaoRepository,
                          EstoqueService estoqueService) {
        this.produtoRepository = produtoRepository;
        this.categoriaRepository = categoriaRepository;
        this.estoqueRepository = estoqueRepository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.estoqueService = estoqueService;
    }

    @Transactional(readOnly = true)
    public List<Produto> listar(String busca) {
        return produtoRepository.findByNomeContainingIgnoreCaseOrderByNomeAsc(busca == null ? "" : busca.strip());
    }

    @Transactional(readOnly = true)
    public Produto buscar(Long id) {
        return produtoRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException("RN14", "produto não encontrado: " + id));
    }

    @Transactional
    public Produto criar(ProdutoForm form) {
        return gravar(new Produto(), form);
    }

    @Transactional
    public Produto atualizar(Long id, ProdutoForm form) {
        return gravar(buscar(id), form);
    }

    @Transactional
    public void alternarAtivo(Long id) {
        Produto produto = buscar(id);
        produto.setAtivo(!produto.isAtivo());
        produtoRepository.save(produto);
    }

    /** Só exclui produto que nunca entrou em um pedido (RN15). */
    @Transactional
    public void excluir(Long id) {
        Produto produto = buscar(id);
        if (produtoRepository.possuiPedidos(id)) {
            throw new RegraNegocioException("RN15",
                    "o produto já foi pedido e só pode ser desativado");
        }
        movimentacaoRepository.deleteByProdutoId(id);
        estoqueRepository.deleteByProdutoId(id);
        produtoRepository.delete(produto);
    }

    private Produto gravar(Produto produto, ProdutoForm form) {
        Categoria categoria = categoriaRepository.findById(form.getCategoriaId())
                .orElseThrow(() -> new RegraNegocioException("RN11", "categoria não encontrada"));
        produto.setCategoria(categoria);
        produto.setNome(form.getNome().strip());
        produto.setDescricao(vazioParaNulo(form.getDescricao()));
        produto.setPreco(form.getPreco());
        produto.setAtivo(form.isAtivo());
        produto.setControlaEstoque(form.isControlaEstoque());
        produto.setEstoqueMinimo(form.getEstoqueMinimo());
        produto.setImagemUrl(vazioParaNulo(form.getImagemUrl()));
        Produto salvo = produtoRepository.save(produto);
        if (salvo.isControlaEstoque()) {
            estoqueService.garantirEstoque(salvo.getId());
        }
        return salvo;
    }

    private static String vazioParaNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
