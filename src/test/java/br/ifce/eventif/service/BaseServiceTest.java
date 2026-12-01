package br.ifce.eventif.service;

import br.ifce.eventif.model.*;
import br.ifce.eventif.repository.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/** Base com fábricas de dados. Cada teste roda em transação com rollback. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
abstract class BaseServiceTest {

    @Autowired protected UsuarioRepository usuarios;
    @Autowired protected PerfilRepository perfis;
    @Autowired protected CategoriaRepository categorias;
    @Autowired protected EventoRepository eventos;
    @Autowired protected AtividadeRepository atividades;
    @Autowired protected InscricaoRepository inscricoes;
    @Autowired protected PasswordEncoder encoder;

    private int seq = 0;

    protected Usuario usuario(String perfil) {
        Perfil p = perfis.findByNome(perfil).orElseThrow();
        Usuario u = new Usuario("Usuario " + (++seq), "u" + seq + "@teste.com", encoder.encode("senha123"));
        u.getPerfis().add(p);
        return usuarios.save(u);
    }

    protected Evento evento(Usuario organizador, StatusEvento status) {
        Categoria c = categorias.save(new Categoria("Cat " + (++seq)));
        Evento e = new Evento();
        e.setTitulo("Evento " + seq);
        e.setDescricao("Descricao");
        e.setLocal("Auditorio");
        e.setDataInicio(LocalDate.now().minusDays(1));
        e.setDataFim(LocalDate.now().plusDays(30));
        e.setStatus(status);
        e.setCategoria(c);
        e.setOrganizador(organizador);
        return eventos.save(e);
    }

    protected Atividade atividade(Evento ev, LocalDateTime inicio, int horas, int vagas) {
        Atividade a = new Atividade();
        a.setEvento(ev);
        a.setTitulo("Atividade " + (++seq));
        a.setTipo(TipoAtividade.PALESTRA);
        a.setMinistrante("Fulano");
        a.setInicio(inicio);
        a.setFim(inicio.plusHours(horas));
        a.setCargaHoraria(horas);
        a.setVagas(vagas);
        return atividades.save(a);
    }

    protected Atividade atividadeFutura(Evento ev, int vagas) {
        return atividade(ev, LocalDateTime.now().plusDays(5), 2, vagas);
    }
}
