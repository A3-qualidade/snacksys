package br.com.snacksys.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/** Permissões da seção 5 de regras-de-negocio.md (RN58, D-08). */
@Configuration
public class SecurityConfig {

    private static final String GERENTE = "GERENTE";
    private static final String ATENDENTE = "ATENDENTE";

    // Chamadas do totem, que não usam a sessão de um funcionário
    private static final String CRIAR_PEDIDO = "/pedidos";
    private static final String PAGAR_PEDIDO = "/pedidos/*/pagamentos";
    private static final String API_TOTEM = "/totem/api/**";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/login", "/error", "/totem", API_TOTEM, "/chamada",
                                "/css/**", "/js/**", "/img/**", "/fonts/**").permitAll()
                        .requestMatchers(HttpMethod.POST, CRIAR_PEDIDO, PAGAR_PEDIDO).permitAll()
                        .requestMatchers("/operacao/**", "/pedidos/**", "/gestao/clientes/**")
                        .hasAnyRole(GERENTE, ATENDENTE)
                        .requestMatchers(HttpMethod.GET, "/gestao/estoque/**").hasAnyRole(GERENTE, ATENDENTE)
                        .requestMatchers("/gestao/**").hasRole(GERENTE)
                        .anyRequest().authenticated())
                // Token em cookie: o totem fica aberto o dia todo e não pode depender da sessão
                .csrf(csrf -> csrf.spa())
                .headers(headers -> headers.contentSecurityPolicy(csp -> csp.policyDirectives(
                        "default-src 'self'; img-src 'self' data:; object-src 'none'; frame-ancestors 'none'")))
                .formLogin(login -> login.loginPage("/login").defaultSuccessUrl("/operacao").permitAll())
                .logout(Customizer.withDefaults());
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
