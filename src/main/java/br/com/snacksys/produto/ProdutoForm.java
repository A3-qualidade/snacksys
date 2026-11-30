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

public record ProdutoForm(
        @NotBlank(message = "Informe o nome")
        @Size(max = 120, message = "Use no máximo 120 caracteres")
        String nome,

        @NotNull(message = "Escolha a categoria")
        Long categoriaId,

        @Size(max = 500, message = "Use no máximo 500 caracteres")
        String descricao,

        @NotNull(message = "Informe o preço")
        @DecimalMin(value = "0.01", message = "O preço deve ser maior que zero")
        @Digits(integer = 10, fraction = 2, message = "Use no máximo duas casas decimais")
        BigDecimal preco,

        boolean ativo,

        boolean controlaEstoque,

        @NotNull(message = "Informe o estoque mínimo")
        @Min(value = 0, message = "O estoque mínimo não pode ser negativo")
        Integer estoqueMinimo,

        @Size(max = 255, message = "Use no máximo 255 caracteres")
        @Pattern(regexp = "^$|^/img/[\\w/-]+\\.(jpg|jpeg|png|webp)$",
                message = "Use um caminho como /img/produtos/nome.jpg")
        String imagemUrl) {

    public static ProdutoForm vazio() {
        return new ProdutoForm(null, null, null, null, true, true, 0, null);
    }

    public static ProdutoForm de(Produto produto) {
        return new ProdutoForm(produto.getNome(), produto.getCategoria().getId(), produto.getDescricao(),
                produto.getPreco(), produto.isAtivo(), produto.isControlaEstoque(),
                produto.getEstoqueMinimo(), produto.getImagemUrl());
    }
}
