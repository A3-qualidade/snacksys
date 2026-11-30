package br.com.snacksys;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.io.IOException;
import java.net.CookieManager;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Usa HTTP real porque o csrf() do MockMvc troca o repositório de tokens da aplicação. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class CsrfIT {

    @LocalServerPort
    private int porta;

    private final CookieManager cookies = new CookieManager();
    private final HttpClient cliente = HttpClient.newBuilder().cookieHandler(cookies).build();

    @Test
    @DisplayName("As chamadas do totem sem token são recusadas")
    void recusaSemToken() throws Exception {
        assertEquals(403, enviar("/pedidos", null));
        assertEquals(403, enviar("/pedidos/1/pagamentos", null));
        assertEquals(403, enviar("/totem/api/pedidos/invalida/cancelar", null));
    }

    @Test
    @DisplayName("O cardápio entrega o token em cookie e o totem passa a ser aceito")
    void aceitaComTokenDoCookie() throws Exception {
        cliente.send(HttpRequest.newBuilder(uri("/totem/api/cardapio")).build(), BodyHandlers.discarding());
        String token = cookies.getCookieStore().getCookies().stream()
                .filter(c -> c.getName().equals("XSRF-TOKEN")).map(HttpCookie::getValue).findFirst().orElseThrow();

        // 400 vem da validação do pedido: a requisição passou pela proteção
        assertEquals(400, enviar("/pedidos", token));
        assertEquals(400, enviar("/totem/api/pedidos/invalida/cancelar", token));
    }

    private int enviar(String rota, String token) throws IOException, InterruptedException {
        HttpRequest.Builder requisicao = HttpRequest.newBuilder(uri(rota))
                .header("Content-Type", "application/json").POST(BodyPublishers.ofString("{}"));
        if (token != null) {
            requisicao.header("X-XSRF-TOKEN", token);
        }
        return cliente.send(requisicao.build(), BodyHandlers.discarding()).statusCode();
    }

    private URI uri(String rota) {
        return URI.create("http://localhost:" + porta + rota);
    }
}
