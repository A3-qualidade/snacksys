package br.com.snacksys.funcionario;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class FuncionarioForm {

    @NotBlank(message = "Informe o nome")
    @Size(max = 120, message = "Use no máximo 120 caracteres")
    private String nome;

    @NotBlank(message = "Informe o cargo")
    @Size(max = 60, message = "Use no máximo 60 caracteres")
    private String cargo;

    @NotBlank(message = "Informe o login")
    @Size(max = 100, message = "Use no máximo 100 caracteres")
    private String login;

    // Na edição, vazio mantém a senha atual
    private String senha;

    @NotNull(message = "Escolha o perfil")
    private Perfil perfil;

    public static FuncionarioForm de(Funcionario funcionario) {
        FuncionarioForm form = new FuncionarioForm();
        form.nome = funcionario.getNome();
        form.cargo = funcionario.getCargo();
        form.login = funcionario.getLogin();
        form.perfil = funcionario.getPerfil();
        return form;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getCargo() {
        return cargo;
    }

    public void setCargo(String cargo) {
        this.cargo = cargo;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }

    public Perfil getPerfil() {
        return perfil;
    }

    public void setPerfil(Perfil perfil) {
        this.perfil = perfil;
    }
}
