package br.com.snacksys.estoque;

public record SaldoProduto(Long produtoId, String nome, String categoria,
                           int quantidade, int estoqueMinimo, boolean ativo) {

    /** Saldo menor ou igual ao mínimo, em produto ativo (RN48). */
    public boolean isBaixo() {
        return ativo && quantidade <= estoqueMinimo;
    }
}
