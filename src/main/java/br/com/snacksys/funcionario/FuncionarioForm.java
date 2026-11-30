package br.com.snacksys.funcionario;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FuncionarioForm(
        @NotBlank(message = "Informe o nome")
        @Size(max = 120, message = "Use no máximo 120 caracteres")
        String nome,

        @NotBlank(message = "Informe o cargo")
        @Size(max = 60, message = "Use no máximo 60 caracteres")
        String cargo,

        @NotBlank(message = "Informe o login")
        @Size(max = 100, message = "Use no máximo 100 caracteres")
        String login,

        // Na edição, vazio mantém a senha atual
        String senha,

        @NotNull(message = "Escolha o perfil")
        Perfil perfil) {

    public static FuncionarioForm vazio() {
        return new FuncionarioForm(null, null, null, null, null);
    }

    public static FuncionarioForm de(Funcionario funcionario) {
        return new FuncionarioForm(funcionario.getNome(), funcionario.getCargo(), funcionario.getLogin(),
                null, funcionario.getPerfil());
    }
}
