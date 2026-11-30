package br.com.snacksys;

import br.com.snacksys.funcionario.Funcionario;
import br.com.snacksys.funcionario.FuncionarioAutenticado;
import br.com.snacksys.funcionario.FuncionarioRepository;
import br.com.snacksys.funcionario.Perfil;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Testes de sistema: percorrem a aplicação inteira, das rotas ao PostgreSQL. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SistemaIT {

    private static final String SENHA_TESTE = "valor-de-teste";

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private FuncionarioRepository funcionarioRepository;
    @Autowired private PasswordEncoder encoder;

    private final String sufixo = UUID.randomUUID().toString();
    private Long categoriaId;
    private Long produtoId;
    private FuncionarioAutenticado gerente;
    private FuncionarioAutenticado atendente;

    @BeforeEach
    void preparar() {
        jdbc.update("INSERT INTO categorias (nome) VALUES (?)", "Categoria " + sufixo);
        categoriaId = jdbc.queryForObject("SELECT id FROM categorias WHERE nome = ?", Long.class, "Categoria " + sufixo);
        jdbc.update("INSERT INTO produtos (categoria_id, nome, preco, estoque_minimo) VALUES (?, ?, 12.90, 3)",
                categoriaId, "Produto " + sufixo);
        produtoId = jdbc.queryForObject("SELECT id FROM produtos WHERE nome = ?", Long.class, "Produto " + sufixo);
        jdbc.update("INSERT INTO estoques (produto_id, quantidade) VALUES (?, 5)", produtoId);
        gerente = funcionario("g-" + sufixo, Perfil.GERENTE, true);
        atendente = funcionario("a-" + sufixo, Perfil.ATENDENTE, true);
    }

    @Test
    @DisplayName("Fluxo principal: pedido no totem, pagamento, preparo, chamada e entrega")
    void fluxoPrincipal() throws Exception {
        long id = criarPedido(2);
        assertEquals(5, saldo());

        pagar(id, "RECUSADO").andExpect(status().isCreated());
        assertEquals(5, saldo());
        pagar(id, "APROVADO").andExpect(status().isCreated());
        assertEquals(3, saldo());
        mvc.perform(get("/pedidos/{id}/pagamentos", id).with(user(atendente)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].status").value("APROVADO"));

        avancar(id, "EM_PREPARO");
        avancar(id, "PRONTO");
        mvc.perform(get("/chamada")).andExpect(status().isOk()).andExpect(content().string(containsString("Zuleica")));
        avancar(id, "ENTREGUE");
        mvc.perform(get("/chamada")).andExpect(content().string(not(containsString("Zuleica"))));
        mvc.perform(get("/operacao/historico").with(user(atendente)))
                .andExpect(content().string(containsString("Zuleica")));
        mvc.perform(get("/gestao/relatorios").with(user(gerente)))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Produto " + sufixo)));
    }

    @Test
    @DisplayName("RN55 e RN51: cancelar pedido pago reembolsa e devolve o estoque")
    void cancelamentoDePedidoPago() throws Exception {
        long id = criarPedido(2);
        pagar(id, "APROVADO");

        acao(atendente, post("/operacao/pedidos/{id}/cancelar", id).param("motivo", "Desistiu"))
                .andExpect(flash().attributeExists("sucesso"));

        assertEquals(5, saldo());
        mvc.perform(get("/pedidos/{id}", id).with(user(gerente)))
                .andExpect(jsonPath("$.status").value("CANCELADO"))
                .andExpect(jsonPath("$.canceladoPor").value(atendente.getId().intValue()));
        mvc.perform(get("/pedidos/{id}/pagamentos", id).with(user(gerente)))
                .andExpect(jsonPath("$[0].status").value("REEMBOLSADO"));
    }

    @Test
    @DisplayName("RN36: o painel não recebe pedido sem pagamento")
    void painelNaoRecebePedidoSemPagamento() throws Exception {
        long id = criarPedido(1);
        acao(atendente, post("/operacao/pedidos/{id}/status", id).param("novoStatus", "RECEBIDO"))
                .andExpect(flash().attribute("erro", containsString("RN36")));
    }

    @Test
    @DisplayName("RN13: pedido acima do saldo é recusado")
    void pedidoAcimaDoSaldo() throws Exception {
        enviarPedido(UUID.randomUUID(), 6).andExpect(status().isBadRequest()).andExpect(jsonPath("$.regra").value("RN13"));
    }

    @Test
    @DisplayName("RN44: pagamento é recusado quando o estoque acaba depois do pedido")
    void estoqueAcabaAntesDoPagamento() throws Exception {
        long id = criarPedido(2);
        jdbc.update("UPDATE estoques SET quantidade = 1 WHERE produto_id = ?", produtoId);
        pagar(id, "APROVADO").andExpect(status().isBadRequest()).andExpect(jsonPath("$.regra").value("RN44"));
    }

    @Test
    @DisplayName("RN26: a mesma chave devolve o mesmo pedido e RN19: abandono cancela")
    void chaveRepetidaEAbandono() throws Exception {
        UUID chave = UUID.randomUUID();
        long id = idDe(enviarPedido(chave, 1));
        assertEquals(id, idDe(enviarPedido(chave, 1)));

        mvc.perform(post("/totem/api/pedidos/{chave}/cancelar", chave).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/pedidos/{id}", id).with(user(atendente))).andExpect(jsonPath("$.status").value("CANCELADO"));
        mvc.perform(post("/totem/api/pedidos/invalida/cancelar").with(csrf())).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("RN27: o número de chamada é sequencial no dia")
    void numeroSequencial() throws Exception {
        long primeiro = criarPedido(1);
        long segundo = criarPedido(1);
        Integer a = jdbc.queryForObject("SELECT numero_chamada FROM pedidos WHERE id = ?", Integer.class, primeiro);
        Integer b = jdbc.queryForObject("SELECT numero_chamada FROM pedidos WHERE id = ?", Integer.class, segundo);
        assertEquals(a + 1, b);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 5})
    @DisplayName("RN13: o cardápio informa o máximo por pedido, e zero é esgotado")
    void cardapio(int quantidade) throws Exception {
        jdbc.update("UPDATE estoques SET quantidade = ? WHERE produto_id = ?", quantidade, produtoId);
        mvc.perform(get("/totem/api/cardapio")).andExpect(status().isOk())
                .andExpect(jsonPath("$.produtos[?(@.id == " + produtoId + ")].maximo", hasItem(quantidade)));
    }

    @Test
    void cardapioEscondeProdutoInativo() throws Exception {
        jdbc.update("UPDATE produtos SET ativo = false WHERE id = ?", produtoId);
        mvc.perform(get("/totem/api/cardapio"))
                .andExpect(content().string(not(containsString("Produto " + sufixo))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "/login", "/totem", "/chamada", "/totem/api/cardapio"})
    void paginasPublicas(String pagina) throws Exception {
        mvc.perform(get(pagina)).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/operacao", "/operacao/historico", "/pedidos", "/gestao/estoque", "/gestao/clientes"})
    @DisplayName("RN58: área da equipe exige login")
    void paginasDaEquipe(String pagina) throws Exception {
        mvc.perform(get(pagina)).andExpect(status().is3xxRedirection());
        mvc.perform(get(pagina).with(user(atendente))).andExpect(status().isOk());
        mvc.perform(get(pagina).with(user(gerente))).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/gestao/produtos", "/gestao/produtos/novo", "/gestao/categorias", "/gestao/funcionarios",
            "/gestao/funcionarios/novo", "/gestao/relatorios"})
    @DisplayName("D-08: gestão é exclusiva do gerente")
    void paginasDoGerente(String pagina) throws Exception {
        mvc.perform(get(pagina)).andExpect(status().is3xxRedirection());
        mvc.perform(get(pagina).with(user(atendente))).andExpect(status().isForbidden());
        mvc.perform(get(pagina).with(user(gerente))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("RN57 e RN59: login aceita só senha correta de funcionário ativo")
    void login() throws Exception {
        funcionario("inativo-" + sufixo, Perfil.ATENDENTE, false);
        mvc.perform(formLogin().user("g-" + sufixo).password(SENHA_TESTE)).andExpect(authenticated());
        mvc.perform(formLogin().user("g-" + sufixo).password("outra")).andExpect(unauthenticated());
        mvc.perform(formLogin().user("inativo-" + sufixo).password(SENHA_TESTE)).andExpect(unauthenticated());
    }

    @Test
    @DisplayName("RF-46 a RF-50: cadastro completo de produto")
    void cadastroDeProduto() throws Exception {
        String nome = "Novo " + sufixo;
        acao(gerente, produto("/gestao/produtos", nome, "9.90")).andExpect(flash().attributeExists("sucesso"));
        Long id = jdbc.queryForObject("SELECT id FROM produtos WHERE nome = ?", Long.class, nome);
        assertEquals(0, jdbc.queryForObject("SELECT quantidade FROM estoques WHERE produto_id = ?", Integer.class, id));
        mvc.perform(get("/gestao/produtos").param("busca", nome).with(user(gerente)))
                .andExpect(content().string(containsString(nome)));
        mvc.perform(get("/gestao/produtos/{id}", id).with(user(gerente))).andExpect(status().isOk());

        acao(gerente, produto("/gestao/produtos/" + id, nome, "11.90")).andExpect(flash().attributeExists("sucesso"));
        acao(gerente, post("/gestao/produtos/{id}/ativo", id)).andExpect(flash().attributeExists("sucesso"));
        acao(gerente, post("/gestao/produtos/{id}/excluir", id)).andExpect(flash().attributeExists("sucesso"));
        mvc.perform(get("/gestao/produtos/{id}", id).with(user(gerente))).andExpect(redirectedUrl("/gestao/produtos"));
    }

    @Test
    void produtoInvalidoVoltaAoFormulario() throws Exception {
        acao(gerente, produto("/gestao/produtos", "X", "0")).andExpect(status().isOk())
                .andExpect(content().string(containsString("O preço deve ser maior que zero")));
        acao(gerente, produto("/gestao/produtos/" + produtoId, "", "1")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Informe o nome")));
        acao(gerente, produto("/gestao/produtos", "Mantido " + sufixo, "abc")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Mantido " + sufixo)))
                .andExpect(content().string(containsString("erro-campo")));
    }

    @Test
    @DisplayName("Formulário de produto: caixa desmarcada e estoque mínimo vazio")
    void produtoComCaixaDesmarcadaOuMinimoVazio() throws Exception {
        String nome = "Caixa " + sufixo;
        acao(gerente, post("/gestao/produtos").param("nome", nome).param("categoriaId", categoriaId.toString())
                .param("preco", "5").param("estoqueMinimo", "0").param("_ativo", "on")
                .param("controlaEstoque", "true").param("_controlaEstoque", "on"))
                .andExpect(flash().attributeExists("sucesso"));
        assertEquals(false, jdbc.queryForObject("SELECT ativo FROM produtos WHERE nome = ?", Boolean.class, nome));
        assertEquals(true, jdbc.queryForObject("SELECT controla_estoque FROM produtos WHERE nome = ?", Boolean.class, nome));

        acao(gerente, post("/gestao/produtos").param("nome", "Y").param("categoriaId", categoriaId.toString())
                .param("preco", "5").param("estoqueMinimo", "").param("_ativo", "on").param("_controlaEstoque", "on"))
                .andExpect(content().string(containsString("Informe o estoque mínimo")));
    }

    @Test
    @DisplayName("RN15: produto com pedido não é excluído")
    void produtoComPedidoNaoEExcluido() throws Exception {
        criarPedido(1);
        acao(gerente, post("/gestao/produtos/{id}/excluir", produtoId))
                .andExpect(flash().attribute("erro", containsString("RN15")));
    }

    @Test
    void cadastroDeCategoria() throws Exception {
        String nome = "Nova " + sufixo;
        acao(gerente, post("/gestao/categorias").param("nome", nome)).andExpect(flash().attributeExists("sucesso"));
        Long id = jdbc.queryForObject("SELECT id FROM categorias WHERE nome = ?", Long.class, nome);
        acao(gerente, post("/gestao/categorias/{id}", id).param("nome", nome + "2")).andExpect(flash().attributeExists("sucesso"));
        acao(gerente, post("/gestao/categorias/{id}/ativa", id)).andExpect(flash().attributeExists("sucesso"));
        acao(gerente, post("/gestao/categorias/{id}/excluir", id)).andExpect(flash().attributeExists("sucesso"));
        acao(gerente, post("/gestao/categorias/{id}/excluir", categoriaId)).andExpect(flash().attributeExists("erro"));
    }

    @Test
    @DisplayName("RN46 e RN47: entrada e ajuste são do gerente")
    void movimentacaoDeEstoque() throws Exception {
        acao(gerente, post("/gestao/estoque/{id}/entrada", produtoId).param("quantidade", "4"))
                .andExpect(flash().attributeExists("sucesso"));
        acao(gerente, post("/gestao/estoque/{id}/ajuste", produtoId).param("diferenca", "-2").param("motivo", "Quebra"))
                .andExpect(flash().attributeExists("sucesso"));
        assertEquals(7, saldo());
        acao(gerente, post("/gestao/estoque/{id}/ajuste", produtoId).param("diferenca", "-50").param("motivo", "Erro"))
                .andExpect(flash().attributeExists("erro"));
        acao(atendente, post("/gestao/estoque/{id}/entrada", produtoId).param("quantidade", "4"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/gestao/estoque/{id}", produtoId).with(user(gerente)))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Quebra")));
        mvc.perform(get("/gestao/estoque/0").with(user(gerente))).andExpect(redirectedUrl("/gestao/estoque"));
    }

    @Test
    void cadastroDeCliente() throws Exception {
        acao(atendente, post("/gestao/clientes").param("nome", "Cliente " + sufixo).param("cpf", "987.654.321-00"))
                .andExpect(flash().attributeExists("sucesso"));
        Long id = jdbc.queryForObject("SELECT id FROM clientes WHERE nome = ?", Long.class, "Cliente " + sufixo);
        mvc.perform(get("/gestao/clientes").with(user(atendente)))
                .andExpect(content().string(containsString("***.654.321-**")));
        mvc.perform(get("/gestao/clientes/novo").with(user(atendente))).andExpect(status().isOk());
        mvc.perform(get("/gestao/clientes/{id}", id).with(user(atendente))).andExpect(status().isOk());
        mvc.perform(get("/gestao/clientes/0").with(user(atendente))).andExpect(redirectedUrl("/gestao/clientes"));
        acao(atendente, post("/gestao/clientes").param("nome", "")).andExpect(content().string(containsString("Informe o nome")));
        acao(atendente, post("/gestao/clientes").param("nome", "Outro").param("cpf", "1"))
                .andExpect(content().string(containsString("RN60")));
        acao(atendente, post("/gestao/clientes/{id}", id).param("nome", "Editado")).andExpect(flash().attributeExists("sucesso"));
        acao(atendente, post("/gestao/clientes/{id}/excluir", id)).andExpect(flash().attributeExists("sucesso"));
    }

    @Test
    void cadastroDeFuncionario() throws Exception {
        String login = "novo-" + sufixo;
        acao(gerente, funcionarioForm("/gestao/funcionarios", login, "curta"))
                .andExpect(content().string(containsString("RN57")));
        acao(gerente, funcionarioForm("/gestao/funcionarios", login, SENHA_TESTE)).andExpect(flash().attributeExists("sucesso"));
        acao(gerente, funcionarioForm("/gestao/funcionarios", "", SENHA_TESTE))
                .andExpect(content().string(containsString("Informe o login")));
        Long id = funcionarioRepository.findByLogin(login).orElseThrow().getId();
        mvc.perform(get("/gestao/funcionarios/{id}", id).with(user(gerente))).andExpect(status().isOk());
        mvc.perform(get("/gestao/funcionarios/0").with(user(gerente))).andExpect(redirectedUrl("/gestao/funcionarios"));
        acao(gerente, funcionarioForm("/gestao/funcionarios/" + id, login, "")).andExpect(flash().attributeExists("sucesso"));
        acao(gerente, funcionarioForm("/gestao/funcionarios/" + id, "", "")).andExpect(status().isOk());
        acao(gerente, funcionarioForm("/gestao/funcionarios/" + id, "a-" + sufixo, ""))
                .andExpect(content().string(containsString("RN57")));
        acao(gerente, post("/gestao/funcionarios/{id}/ativo", id)).andExpect(flash().attributeExists("sucesso"));
        acao(gerente, post("/gestao/funcionarios/{id}/ativo", gerente.getId())).andExpect(flash().attributeExists("erro"));
    }

    @Test
    void relatorioRecusaPeriodoInvertido() throws Exception {
        mvc.perform(get("/gestao/relatorios").param("inicio", "2026-12-31").param("fim", "2026-01-01").with(user(gerente)))
                .andExpect(status().isOk()).andExpect(content().string(containsString("RN61")));
    }

    private FuncionarioAutenticado funcionario(String login, Perfil perfil, boolean ativo) {
        Funcionario funcionario = new Funcionario();
        funcionario.setNome("Teste");
        funcionario.setCargo("Teste");
        funcionario.setLogin(login);
        funcionario.setSenhaHash(encoder.encode(SENHA_TESTE));
        funcionario.setPerfil(perfil);
        funcionario.setAtivo(ativo);
        return new FuncionarioAutenticado(funcionarioRepository.saveAndFlush(funcionario));
    }

    private MockHttpServletRequestBuilder produto(String rota, String nome, String preco) {
        return post(rota).param("nome", nome).param("categoriaId", categoriaId.toString()).param("preco", preco)
                .param("estoqueMinimo", "1").param("ativo", "true").param("controlaEstoque", "true");
    }

    private MockHttpServletRequestBuilder funcionarioForm(String rota, String login, String senha) {
        return post(rota).param("nome", "Novo").param("cargo", "Caixa").param("login", login)
                .param("senha", senha).param("perfil", "ATENDENTE");
    }

    private ResultActions acao(FuncionarioAutenticado usuario, MockHttpServletRequestBuilder requisicao) throws Exception {
        return mvc.perform(requisicao.with(user(usuario)).with(csrf()));
    }

    private void avancar(long id, String status) throws Exception {
        acao(atendente, post("/operacao/pedidos/{id}/status", id).param("novoStatus", status))
                .andExpect(flash().attributeExists("sucesso"));
    }

    private ResultActions enviarPedido(UUID chave, int quantidade) throws Exception {
        return mvc.perform(post("/pedidos").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("""
                {"chaveIdempotencia": "%s", "nomeChamada": "Zuleica", "tipoConsumo": "LEVAR",
                 "itens": [{"produtoId": %d, "quantidade": %d, "precoUnitario": 0.01}]}
                """.formatted(chave, produtoId, quantidade)));
    }

    private long criarPedido(int quantidade) throws Exception {
        return idDe(enviarPedido(UUID.randomUUID(), quantidade).andExpect(status().isCreated())
                .andExpect(jsonPath("$.itens[0].precoUnitario").value(12.90)));
    }

    private long idDe(ResultActions resultado) throws Exception {
        return ((Number) JsonPath.read(resultado.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }

    private ResultActions pagar(long id, String resultado) throws Exception {
        return mvc.perform(post("/pedidos/{id}/pagamentos", id).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"forma\": \"PIX\", \"resultado\": \"" + resultado + "\"}"));
    }

    private Integer saldo() {
        return jdbc.queryForObject("SELECT quantidade FROM estoques WHERE produto_id = ?", Integer.class, produtoId);
    }
}
