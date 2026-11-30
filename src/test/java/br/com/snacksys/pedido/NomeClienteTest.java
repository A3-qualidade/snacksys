package br.com.snacksys.pedido;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NomeClienteTest {

    @ParameterizedTest
    @ValueSource(strings = {"Al", "José", "Maria da Silva", "abcdefghijklmnopqrst"})
    void aceitaDeDuasAVinteLetrasComAcentosEEspacos(String nome) {
        assertEquals(nome, NomeCliente.validar(nome));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "A", "abcdefghijklmnopqrstu", "Ana1", "Ana!"})
    void recusaNomeForaDaRegra(String nome) {
        assertEquals("RN28", assertThrows(RegraNegocioException.class, () -> NomeCliente.validar(nome)).getRegra());
    }

    @Test
    void removeEspacosSobrandoEUneAcentos() {
        assertEquals("José Lima", NomeCliente.validar("  José   Lima "));
    }
}
