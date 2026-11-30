package br.com.snacksys.produto;

import br.com.snacksys.estoque.ProdutoRepository;
import br.com.snacksys.pedido.RegraNegocioException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoriaService {

    private static final String REGRA = "RN11";
    private static final int NOME_MAXIMO = 100;

    private final CategoriaRepository categoriaRepository;
    private final ProdutoRepository produtoRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, ProdutoRepository produtoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.produtoRepository = produtoRepository;
    }

    @Transactional(readOnly = true)
    public List<Categoria> listar() {
        return categoriaRepository.findAllByOrderByIdAsc();
    }

    @Transactional
    public Categoria criar(String nome) {
        return categoriaRepository.save(new Categoria(validarNome(nome, null)));
    }

    @Transactional
    public void renomear(Long id, String nome) {
        Categoria categoria = buscar(id);
        categoria.renomear(validarNome(nome, id));
        categoriaRepository.save(categoria);
    }

    @Transactional
    public void alternarAtiva(Long id) {
        Categoria categoria = buscar(id);
        categoria.alternarAtiva();
        categoriaRepository.save(categoria);
    }

    @Transactional
    public void excluir(Long id) {
        Categoria categoria = buscar(id);
        if (produtoRepository.existsByCategoriaId(id)) {
            throw new RegraNegocioException(REGRA, "a categoria possui produtos e só pode ser desativada");
        }
        categoriaRepository.delete(categoria);
    }

    private Categoria buscar(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException(REGRA, "categoria não encontrada: " + id));
    }

    private String validarNome(String nome, Long idAtual) {
        if (nome == null || nome.isBlank() || nome.strip().length() > NOME_MAXIMO) {
            throw new RegraNegocioException(REGRA, "o nome da categoria deve ter de 1 a " + NOME_MAXIMO + " caracteres");
        }
        String limpo = nome.strip();
        boolean repetido = categoriaRepository.findByNomeIgnoreCase(limpo)
                .filter(c -> !c.getId().equals(idAtual))
                .isPresent();
        if (repetido) {
            throw new RegraNegocioException(REGRA, "já existe uma categoria com esse nome");
        }
        return limpo;
    }
}
