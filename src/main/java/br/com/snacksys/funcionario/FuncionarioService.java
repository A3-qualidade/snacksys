package br.com.snacksys.funcionario;

import br.com.snacksys.pedido.RegraNegocioException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class FuncionarioService {

    private static final int SENHA_MINIMA = 8;
    // Limite do BCrypt, em bytes
    private static final int SENHA_MAXIMA = 72;

    private final FuncionarioRepository funcionarioRepository;
    private final PasswordEncoder passwordEncoder;

    public FuncionarioService(FuncionarioRepository funcionarioRepository, PasswordEncoder passwordEncoder) {
        this.funcionarioRepository = funcionarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<Funcionario> listar() {
        return funcionarioRepository.findAllByOrderByNomeAsc();
    }

    @Transactional(readOnly = true)
    public Funcionario buscar(Long id) {
        return funcionarioRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException("RN56", "funcionário não encontrado: " + id));
    }

    @Transactional
    public Funcionario criar(FuncionarioForm form) {
        if (form.getSenha() == null || form.getSenha().isBlank()) {
            throw new RegraNegocioException("RN57", "a senha é obrigatória");
        }
        return gravar(new Funcionario(), form);
    }

    @Transactional
    public Funcionario atualizar(Long id, FuncionarioForm form, Long idLogado) {
        Funcionario funcionario = buscar(id);
        if (id.equals(idLogado) && form.getPerfil() != funcionario.getPerfil()) {
            throw new RegraNegocioException("RN56", "você não pode mudar o próprio perfil");
        }
        return gravar(funcionario, form);
    }

    @Transactional
    public void alternarAtivo(Long id, Long idLogado) {
        if (id.equals(idLogado)) {
            throw new RegraNegocioException("RN59", "você não pode desativar a si mesmo");
        }
        Funcionario funcionario = buscar(id);
        funcionario.setAtivo(!funcionario.isAtivo());
        funcionarioRepository.save(funcionario);
    }

    private Funcionario gravar(Funcionario funcionario, FuncionarioForm form) {
        String login = form.getLogin().strip();
        boolean repetido = funcionarioRepository.findByLogin(login)
                .filter(f -> !f.getId().equals(funcionario.getId()))
                .isPresent();
        if (repetido) {
            throw new RegraNegocioException("RN57", "já existe um funcionário com esse login");
        }
        funcionario.setNome(form.getNome().strip());
        funcionario.setCargo(form.getCargo().strip());
        funcionario.setLogin(login);
        funcionario.setPerfil(form.getPerfil());
        if (form.getSenha() != null && !form.getSenha().isBlank()) {
            funcionario.setSenhaHash(passwordEncoder.encode(validarSenha(form.getSenha())));
        }
        return funcionarioRepository.save(funcionario);
    }

    private static String validarSenha(String senha) {
        if (senha.length() < SENHA_MINIMA || senha.getBytes(StandardCharsets.UTF_8).length > SENHA_MAXIMA) {
            throw new RegraNegocioException("RN57",
                    "a senha deve ter de " + SENHA_MINIMA + " a " + SENHA_MAXIMA + " caracteres");
        }
        return senha;
    }
}
