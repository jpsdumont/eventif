package br.ifce.eventif.config;

import br.ifce.eventif.model.Perfil;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /** RS03: senhas sempre com BCrypt. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** RS01 e RS04: regras por URL e página de login própria. */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/css/**", "/js/**", "/error/**", "/error").permitAll()
                .requestMatchers("/", "/login", "/cadastro").permitAll()
                // somente leitura é pública; inscrição/cancelamento ficam em /inscricoes/**
                .requestMatchers(HttpMethod.GET, "/eventos/**").permitAll()
                // matriz de acesso: só o participante se inscreve, vê inscrições e certificados (RS06)
                .requestMatchers("/inscricoes/**", "/minhas-inscricoes", "/certificados/**")
                    .hasAuthority(Perfil.PARTICIPANTE)
                .requestMatchers("/organizador/**").hasAuthority(Perfil.ORGANIZADOR)
                .requestMatchers("/admin/**").hasAuthority(Perfil.ADMIN)
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                // true: ignora a "requisição salva" (ex.: favicon.ico pedido pelo navegador após o logout),
                // que levava o usuário a uma página 404 logo depois de entrar
                .defaultSuccessUrl("/", true)
                .failureUrl("/login?erro")
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .permitAll());
        return http.build();
    }
}
