package br.com.snacksys.cliente;

import br.com.snacksys.pedido.RegraNegocioException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ClienteService {

    private static final String REGRA = "RN60";

    private final ClienteRepository clienteRepository;

    public ClienteService(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    @Transactional(readOnly = true)
    public List<Cliente> listar(String busca) {
        return clienteRepository.findByNomeContainingIgnoreCaseOrderByNomeAsc(busca == null ? "" : busca.strip());
    }

    @Transactional(readOnly = true)
    public Cliente buscar(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException(REGRA, "cliente não encontrado: " + id));
    }

    @Transactional
    public Cliente criar(ClienteForm form) {
        return gravar(new Cliente(), form);
    }

    @Transactional
    public Cliente atualizar(Long id, ClienteForm form) {
        return gravar(buscar(id), form);
    }

    @Transactional
    public void excluir(Long id) {
        Cliente cliente = buscar(id);
        if (clienteRepository.possuiPedidos(id)) {
            throw new RegraNegocioException(REGRA, "o cliente possui pedidos e não pode ser excluído");
        }
        clienteRepository.delete(cliente);
    }

    private Cliente gravar(Cliente cliente, ClienteForm form) {
        String cpf = limparCpf(form.getCpf());
        if (cpf != null) {
            boolean repetido = clienteRepository.findByCpf(cpf)
                    .filter(c -> !c.getId().equals(cliente.getId()))
                    .isPresent();
            if (repetido) {
                throw new RegraNegocioException(REGRA, "já existe um cliente com esse CPF");
            }
        }
        cliente.setNome(form.getNome().strip());
        cliente.setCpf(cpf);
        cliente.setTelefone(form.getTelefone() == null || form.getTelefone().isBlank()
                ? null : form.getTelefone().strip());
        return clienteRepository.save(cliente);
    }

    // Aceita o CPF com ou sem pontuação e grava só os 11 dígitos
    private static String limparCpf(String cpf) {
        if (cpf == null || cpf.isBlank()) {
            return null;
        }
        String digitos = cpf.replaceAll("[.\\-\\s]", "");
        if (!digitos.matches("[0-9]{11}")) {
            throw new RegraNegocioException(REGRA, "o CPF deve ter 11 dígitos");
        }
        return digitos;
    }
}
