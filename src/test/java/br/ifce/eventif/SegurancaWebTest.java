package br.ifce.eventif;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ifce.eventif.model.*;
import br.ifce.eventif.repository.*;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** RS04, RS05 e RS06 pela camada web: o que o navegador realmente enfrenta. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SegurancaWebTest {

    @Autowired MockMvc mvc;
    @Autowired UsuarioRepository usuarios;
    @Autowired PerfilRepository perfis;
    @Autowired CategoriaRepository categorias;
    @Autowired EventoRepository eventos;
    @Autowired PasswordEncoder encoder;

    Usuario dono;
    Usuario outro;
    Usuario participante;
    Evento evento;

    @BeforeEach
    void init() {
        dono = novo("dono@t.com", Perfil.ORGANIZADOR);
        outro = novo("outro@t.com", Perfil.ORGANIZADOR);
        participante = novo("part@t.com", Perfil.PARTICIPANTE);
        Evento e = new Evento();
        e.setTitulo("E");
        e.setDescricao("D");
        e.setLocal("L");
        e.setDataInicio(LocalDate.now());
        e.setDataFim(LocalDate.now().plusDays(1));
        e.setStatus(StatusEvento.RASCUNHO);
        e.setCategoria(categorias.save(new Categoria("C")));
        e.setOrganizador(dono);
        evento = eventos.save(e);
    }

    private Usuario novo(String email, String perfil) {
        Usuario u = new Usuario("Nome", email, encoder.encode("x12345"));
        u.getPerfis().add(perfis.findByNome(perfil).orElseThrow());
        return usuarios.save(u);
    }

    @Test
    void paginasPublicasAbremSemLogin() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/cadastro")).andExpect(status().isOk());
    }

    @Test
    void visitanteEhRedirecionadoParaLoginNasAreasProtegidas() throws Exception {
        for (String url : new String[] {"/organizador/eventos", "/admin/categorias", "/minhas-inscricoes"}) {
            mvc.perform(get(url)).andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrlPattern("**/login"));
        }
    }

    @Test
    void RS04_participanteNaoAcessaAreaDeOrganizadorNemAdmin() throws Exception {
        mvc.perform(get("/organizador/eventos").with(user("part@t.com").authorities(() -> Perfil.PARTICIPANTE)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/admin/usuarios").with(user("part@t.com").authorities(() -> Perfil.PARTICIPANTE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void RS04_organizadorNaoAcessaAdminNemInscricoes() throws Exception {
        mvc.perform(get("/admin/categorias").with(user("dono@t.com").authorities(() -> Perfil.ORGANIZADOR)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/minhas-inscricoes").with(user("dono@t.com").authorities(() -> Perfil.ORGANIZADOR)))
                .andExpect(status().isForbidden());
    }

    @Test
    void RS05_donoAbreOEditarDoProprioEvento() throws Exception {
        mvc.perform(get("/organizador/eventos/" + evento.getId() + "/editar")
                        .with(user("dono@t.com").authorities(() -> Perfil.ORGANIZADOR)))
                .andExpect(status().isOk());
    }

    @Test
    void RS05_trocarOIdNaUrlResultaEm403() throws Exception {
        var outroOrg = user("outro@t.com").authorities(() -> Perfil.ORGANIZADOR);
        mvc.perform(get("/organizador/eventos/" + evento.getId() + "/editar").with(outroOrg))
                .andExpect(status().isForbidden());
        mvc.perform(get("/organizador/eventos/" + evento.getId() + "/atividades").with(outroOrg))
                .andExpect(status().isForbidden());
        mvc.perform(post("/organizador/eventos/" + evento.getId() + "/publicar").with(outroOrg).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/organizador/eventos/" + evento.getId() + "/excluir").with(outroOrg).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void postSemCsrfEhBloqueado() throws Exception {
        mvc.perform(post("/organizador/eventos/" + evento.getId() + "/publicar")
                        .with(user("dono@t.com").authorities(() -> Perfil.ORGANIZADOR)))
                .andExpect(status().isForbidden());
    }

    @Test
    void rascunhoNaoApareceNaPaginaPublicaDeDetalhes() throws Exception {
        mvc.perform(get("/eventos/" + evento.getId())).andExpect(status().isNotFound());
    }
}
