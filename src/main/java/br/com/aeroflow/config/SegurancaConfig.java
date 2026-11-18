package br.com.aeroflow.config;

import br.com.aeroflow.security.*;
import jakarta.servlet.DispatcherType;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SegurancaConfig {
    @Bean
    public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, UsuarioDetailsService detalhes,
                                                  PasswordEncoder encoder, AtualizarPerfilFilter perfilFilter) throws Exception {
        var provider = new DaoAuthenticationProvider(detalhes);
        provider.setPasswordEncoder(encoder);
        http.authenticationProvider(provider)
                .authorizeHttpRequests(rotas -> rotas
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/admin", "/admin/**").hasRole("ADMIN")
                        .requestMatchers("/operacao", "/operacao/**", "/avioes/novo",
                                "/avioes/*/editar", "/avioes/*/excluir").hasAnyRole("OPERADOR", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/avioes", "/avioes/*/status").hasAnyRole("OPERADOR", "ADMIN")
                        .requestMatchers("/login", "/cadastro", "/acesso-negado", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/", "/avioes", "/avioes/*", "/voos",
                                "/css/**", "/js/**", "/img/**", "/favicon.ico").permitAll()
                        .requestMatchers("/minha-conta", "/entrar", "/favoritos/**").authenticated()
                        .anyRequest().denyAll())
                .formLogin(login -> login.loginPage("/login").usernameParameter("email")
                        .defaultSuccessUrl("/entrar", true).failureUrl("/login?erro").permitAll())
                .logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/?saiu")
                        .invalidateHttpSession(true).deleteCookies("JSESSIONID"))
                .exceptionHandling(erros -> erros.accessDeniedPage("/acesso-negado"))
                .addFilterAfter(perfilFilter, UsernamePasswordAuthenticationFilter.class);
        // Mantém a proteção CSRF padrão, inclusive em cadastro, favoritos e logout.
        return http.build();
    }

    @Bean
    public FilterRegistrationBean<AtualizarPerfilFilter> evitarFiltroDuplicado(AtualizarPerfilFilter filtro) {
        var registro = new FilterRegistrationBean<>(filtro);
        registro.setEnabled(false);
        return registro;
    }
}
