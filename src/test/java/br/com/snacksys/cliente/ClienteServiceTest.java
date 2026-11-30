package br.com.snacksys.cliente;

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
class ClienteServiceTest {

    @Mock private ClienteRepository repository;
    @InjectMocks private ClienteService service;

    @Test
    void gravaCpfSomenteComDigitosEExibeMascarado() {
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Cliente cliente = service.criar(form("123.456.789-01"));

        assertEquals("12345678901", cliente.getCpf());
        assertEquals("***.456.789-**", cliente.getCpfMascarado());
        assertNull(cliente.getTelefone());
    }

    @Test
    void cpfEOpcional() {
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        assertNull(service.criar(form("")).getCpfMascarado());
    }

    @Test
    void recusaCpfInvalidoOuRepetido() {
        Cliente outro = mock(Cliente.class);
        when(outro.getId()).thenReturn(8L);
        when(repository.findByCpf("12345678901")).thenReturn(Optional.of(outro));

        assertThrows(RegraNegocioException.class, () -> service.criar(form("123")));
        assertThrows(RegraNegocioException.class, () -> service.criar(form("1234567890a")));
        assertThrows(RegraNegocioException.class, () -> service.criar(form("12345678901")));
    }

    @Test
    void atualizaCliente() {
        Cliente cliente = new Cliente();
        when(repository.findById(1L)).thenReturn(Optional.of(cliente));
        when(repository.save(cliente)).thenReturn(cliente);

        assertEquals("Ana", service.atualizar(1L, form(null)).getNome());
    }

    @Test
    void soExcluiClienteSemPedidos() {
        Cliente cliente = new Cliente();
        when(repository.findById(1L)).thenReturn(Optional.of(cliente));
        when(repository.possuiPedidos(1L)).thenReturn(true, false);

        assertThrows(RegraNegocioException.class, () -> service.excluir(1L));
        service.excluir(1L);

        verify(repository, times(1)).delete(cliente);
    }

    @Test
    void recusaClienteInexistente() {
        assertThrows(RegraNegocioException.class, () -> service.buscar(9L));
    }

    private static ClienteForm form(String cpf) {
        ClienteForm form = new ClienteForm();
        form.setNome(" Ana ");
        form.setCpf(cpf);
        form.setTelefone(" ");
        return form;
    }
}
