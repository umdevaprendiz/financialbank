package com.example.financialbank.configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Cabeçalho da documentação gerada (springdoc). As rotas e os formatos saem dos próprios
// controllers e DTOs, então a documentação acompanha o código sem manutenção à parte.
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI financialbankOpenApi() {
        return new OpenAPI()
            .info(new Info()
                .title("FinancialBank API")
                .version("v1")
                .description("""
                    API do FinancialBank: renda, gastos, categorias, orçamentos, recorrentes,
                    notificações e conta.

                    Autenticação por sessão: POST /api/auth/login devolve o cookie SESSION.
                    Toda requisição que altera algo (POST, PUT, PATCH, DELETE) precisa do token
                    CSRF de GET /api/auth/csrf no header X-CSRF-TOKEN.
                    Erros vêm sempre como {"error": "..."} (e "fields" na validação)."""))
            .components(new Components().addSecuritySchemes("sessao",
                new SecurityScheme().type(SecurityScheme.Type.APIKEY).in(SecurityScheme.In.COOKIE).name("SESSION")))
            .addSecurityItem(new SecurityRequirement().addList("sessao"));
    }
}
