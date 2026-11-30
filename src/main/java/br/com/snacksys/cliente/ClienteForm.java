package br.com.snacksys.cliente;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ClienteForm {

    @NotBlank(message = "Informe o nome")
    @Size(max = 120, message = "Use no máximo 120 caracteres")
    private String nome;

    private String cpf;

    @Size(max = 20, message = "Use no máximo 20 caracteres")
    private String telefone;

    public static ClienteForm de(Cliente cliente) {
        ClienteForm form = new ClienteForm();
        form.nome = cliente.getNome();
        form.cpf = cliente.getCpf();
        form.telefone = cliente.getTelefone();
        return form;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getCpf() {
        return cpf;
    }

    public void setCpf(String cpf) {
        this.cpf = cpf;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }
}
