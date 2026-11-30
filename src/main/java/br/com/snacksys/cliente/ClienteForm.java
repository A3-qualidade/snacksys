package br.com.snacksys.cliente;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClienteForm(
        @NotBlank(message = "Informe o nome")
        @Size(max = 120, message = "Use no máximo 120 caracteres")
        String nome,

        String cpf,

        @Size(max = 20, message = "Use no máximo 20 caracteres")
        String telefone) {

    public static ClienteForm vazio() {
        return new ClienteForm(null, null, null);
    }

    public static ClienteForm de(Cliente cliente) {
        return new ClienteForm(cliente.getNome(), cliente.getCpf(), cliente.getTelefone());
    }
}
