package br.com.snacksys.relatorio;

import br.com.snacksys.pedido.RegraNegocioException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/** Relatórios gerenciais. Só contam pedidos pagos e não cancelados (RN61). */
@Service
public class RelatorioService {

    private static final String VENDAS_VALIDAS = """
            FROM pedidos p
            JOIN pagamentos pg ON pg.pedido_id = p.id AND pg.status = 'APROVADO'
            WHERE p.status <> 'CANCELADO'
              AND p.data_chamada BETWEEN :inicio AND :fim
            """;

    private final JdbcClient jdbcClient;

    public RelatorioService(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Transactional(readOnly = true)
    public Relatorio gerar(LocalDate inicio, LocalDate fim) {
        if (inicio.isAfter(fim)) {
            throw new RegraNegocioException("RN61", "a data inicial deve ser anterior à final");
        }
        List<VendaDia> porDia = jdbcClient.sql("""
                        SELECT p.data_chamada AS data, COUNT(*) AS pedidos, SUM(p.valor_total) AS total
                        """ + VENDAS_VALIDAS + " GROUP BY p.data_chamada ORDER BY p.data_chamada")
                .param("inicio", inicio).param("fim", fim)
                .query(VendaDia.class).list();
        List<VendaForma> porForma = jdbcClient.sql("""
                        SELECT pg.forma AS forma, COUNT(*) AS pedidos, SUM(pg.valor) AS total
                        """ + VENDAS_VALIDAS + " GROUP BY pg.forma ORDER BY total DESC")
                .param("inicio", inicio).param("fim", fim)
                .query(VendaForma.class).list();
        List<ProdutoVendido> maisVendidos = jdbcClient.sql("""
                        SELECT pr.nome AS nome, SUM(i.quantidade) AS quantidade, SUM(i.subtotal) AS total
                        FROM itens_pedido i
                        JOIN produtos pr ON pr.id = i.produto_id
                        WHERE i.pedido_id IN (SELECT p.id
                        """ + VENDAS_VALIDAS + ") GROUP BY pr.id, pr.nome ORDER BY quantidade DESC, pr.nome LIMIT 10")
                .param("inicio", inicio).param("fim", fim)
                .query(ProdutoVendido.class).list();
        List<EstoqueBaixo> estoqueBaixo = jdbcClient.sql("""
                        SELECT pr.nome AS nome, e.quantidade AS saldo, pr.estoque_minimo AS minimo
                        FROM estoques e
                        JOIN produtos pr ON pr.id = e.produto_id
                        WHERE pr.controla_estoque AND pr.ativo AND e.quantidade <= pr.estoque_minimo
                        ORDER BY e.quantidade, pr.nome
                        """)
                .query(EstoqueBaixo.class).list();

        long pedidos = porDia.stream().mapToLong(VendaDia::pedidos).sum();
        BigDecimal total = porDia.stream().map(VendaDia::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal ticketMedio = pedidos == 0 ? BigDecimal.ZERO
                : total.divide(BigDecimal.valueOf(pedidos), 2, RoundingMode.HALF_UP);
        return new Relatorio(pedidos, total, ticketMedio, porDia, porForma, maisVendidos, estoqueBaixo);
    }

    public record Relatorio(long pedidos, BigDecimal total, BigDecimal ticketMedio, List<VendaDia> porDia,
                            List<VendaForma> porForma, List<ProdutoVendido> maisVendidos,
                            List<EstoqueBaixo> estoqueBaixo) {
    }

    public record VendaDia(LocalDate data, long pedidos, BigDecimal total) {
    }

    public record VendaForma(String forma, long pedidos, BigDecimal total) {
    }

    public record ProdutoVendido(String nome, long quantidade, BigDecimal total) {
    }

    public record EstoqueBaixo(String nome, int saldo, int minimo) {
    }
}
