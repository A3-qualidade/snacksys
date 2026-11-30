package br.com.snacksys.produto;

import br.com.snacksys.estoque.Produto;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class ProdutoForm {

    @NotBlank(message = "Informe o nome")
    @Size(max = 120, message = "Use no máximo 120 caracteres")
    private String nome;

    @NotNull(message = "Escolha a categoria")
    private Long categoriaId;

    @Size(max = 500, message = "Use no máximo 500 caracteres")
    private String descricao;

    @NotNull(message = "Informe o preço")
    @DecimalMin(value = "0.01", message = "O preço deve ser maior que zero")
    @Digits(integer = 10, fraction = 2, message = "Use no máximo duas casas decimais")
    private BigDecimal preco;

    private boolean ativo = true;

    private boolean controlaEstoque = true;

    @Min(value = 0, message = "O estoque mínimo não pode ser negativo")
    private int estoqueMinimo;

    @Size(max = 255, message = "Use no máximo 255 caracteres")
    @Pattern(regexp = "^$|^/img/[\\w/-]+\\.(jpg|jpeg|png|webp)$",
            message = "Use um caminho como /img/produtos/nome.jpg")
    private String imagemUrl;

    public static ProdutoForm de(Produto produto) {
        ProdutoForm form = new ProdutoForm();
        form.nome = produto.getNome();
        form.categoriaId = produto.getCategoria().getId();
        form.descricao = produto.getDescricao();
        form.preco = produto.getPreco();
        form.ativo = produto.isAtivo();
        form.controlaEstoque = produto.isControlaEstoque();
        form.estoqueMinimo = produto.getEstoqueMinimo();
        form.imagemUrl = produto.getImagemUrl();
        return form;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public Long getCategoriaId() {
        return categoriaId;
    }

    public void setCategoriaId(Long categoriaId) {
        this.categoriaId = categoriaId;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public void setPreco(BigDecimal preco) {
        this.preco = preco;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    public boolean isControlaEstoque() {
        return controlaEstoque;
    }

    public void setControlaEstoque(boolean controlaEstoque) {
        this.controlaEstoque = controlaEstoque;
    }

    public int getEstoqueMinimo() {
        return estoqueMinimo;
    }

    public void setEstoqueMinimo(int estoqueMinimo) {
        this.estoqueMinimo = estoqueMinimo;
    }

    public String getImagemUrl() {
        return imagemUrl;
    }

    public void setImagemUrl(String imagemUrl) {
        this.imagemUrl = imagemUrl;
    }
}
