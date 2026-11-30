package br.com.snacksys.funcionario;

import br.com.snacksys.pedido.RegraNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FuncionarioServiceTest {

    private static final String SENHA_TESTE = "valor-de-teste";

    @Mock private FuncionarioRepository repository;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private FuncionarioService service;

    @BeforeEach
    void preparar() {
        service = new FuncionarioService(repository, encoder);
    }

    @Test
    void gravaSenhaSomenteComoHash() {
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Funcionario criado = service.criar(form(SENHA_TESTE));

        assertNotEquals(SENHA_TESTE, criado.getSenhaHash());
        assertTrue(encoder.matches(SENHA_TESTE, criado.getSenhaHash()));
    }

    @Test
    void recusaSenhaAusenteCurtaOuLonga() {
        assertRegra("RN57", () -> service.criar(form(null)));
        assertRegra("RN57", () -> service.criar(form(" ")));
        assertRegra("RN57", () -> service.criar(form("curta")));
        assertRegra("RN57", () -> service.criar(form("x".repeat(73))));
    }

    @Test
    void recusaLoginRepetido() {
        Funcionario outro = mock(Funcionario.class);
        when(outro.getId()).thenReturn(3L);
        when(repository.findByLogin("ana")).thenReturn(Optional.of(outro));

        assertRegra("RN57", () -> service.criar(form(SENHA_TESTE)));
    }

    @Test
    void edicaoSemSenhaMantemAAtual() {
        Funcionario funcionario = new Funcionario();
        funcionario.setSenhaHash("hash-atual");
        when(repository.findById(1L)).thenReturn(Optional.of(funcionario));
        when(repository.save(funcionario)).thenReturn(funcionario);

        service.atualizar(1L, form(""), 2L);

        assertEquals("hash-atual", funcionario.getSenhaHash());
        assertEquals("Ana", funcionario.getNome());
    }

    @Test
    void naoPermiteMudarOProprioPerfilNemSeDesativar() {
        Funcionario funcionario = new Funcionario();
        funcionario.setPerfil(Perfil.GERENTE);
        when(repository.findById(1L)).thenReturn(Optional.of(funcionario));

        assertRegra("RN56", () -> service.atualizar(1L, form(""), 1L));
        assertRegra("RN59", () -> service.alternarAtivo(1L, 1L));
    }

    @Test
    void desativaOutroFuncionario() {
        Funcionario funcionario = new Funcionario();
        when(repository.findById(1L)).thenReturn(Optional.of(funcionario));

        service.alternarAtivo(1L, 2L);

        assertFalse(funcionario.isAtivo());
    }

    @Test
    void funcionarioInativoNaoPodeEntrar() {
        Funcionario funcionario = new Funcionario();
        funcionario.setLogin("ana");
        funcionario.setNome("Ana");
        funcionario.setSenhaHash("hash");
        funcionario.setPerfil(Perfil.ATENDENTE);
        funcionario.setAtivo(false);
        when(repository.findByLogin("ana")).thenReturn(Optional.of(funcionario));
        FuncionarioDetailsService details = new FuncionarioDetailsService(repository);

        UserDetails usuario = details.loadUserByUsername("ana");

        assertFalse(usuario.isEnabled());
        assertEquals("Ana", ((FuncionarioAutenticado) usuario).getNome());
        assertEquals("ROLE_ATENDENTE", usuario.getAuthorities().iterator().next().getAuthority());
        assertThrows(UsernameNotFoundException.class, () -> details.loadUserByUsername("ninguem"));
    }

    private static FuncionarioForm form(String senha) {
        FuncionarioForm form = new FuncionarioForm();
        form.setNome(" Ana ");
        form.setCargo("Caixa");
        form.setLogin("ana");
        form.setSenha(senha);
        form.setPerfil(Perfil.ATENDENTE);
        return form;
    }

    private static void assertRegra(String regra, org.junit.jupiter.api.function.Executable acao) {
        assertEquals(regra, assertThrows(RegraNegocioException.class, acao).getRegra());
    }
}
