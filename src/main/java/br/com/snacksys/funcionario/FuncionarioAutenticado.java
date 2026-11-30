package br.com.snacksys.funcionario;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.List;

/** Funcionário da sessão. Guarda o id e o nome para registrar quem fez cada ação. */
public class FuncionarioAutenticado extends User {

    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String nome;

    public FuncionarioAutenticado(Funcionario funcionario) {
        super(funcionario.getLogin(), funcionario.getSenhaHash(), funcionario.isAtivo(), true, true, true,
                List.of(new SimpleGrantedAuthority("ROLE_" + funcionario.getPerfil().name())));
        this.id = funcionario.getId();
        this.nome = funcionario.getNome();
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    @Override
    public boolean equals(Object outro) {
        return super.equals(outro);
    }

    @Override
    public int hashCode() {
        return super.hashCode();
    }
}
