package br.com.snacksys.pedido;

public enum TipoConsumo {
    COMER_AQUI("Comer aqui"),
    LEVAR("Levar");

    private final String descricao;

    TipoConsumo(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
