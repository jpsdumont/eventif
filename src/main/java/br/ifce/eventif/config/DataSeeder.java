package br.ifce.eventif.config;

import br.ifce.eventif.model.*;
import br.ifce.eventif.repository.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cria os perfis e o ADMIN em toda subida (RS07) e, se eventif.seed=true e o banco
 * estiver vazio, carrega os dados de exemplo (RT04).
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final PerfilRepository perfis;
    private final UsuarioRepository usuarios;
    private final CategoriaRepository categorias;
    private final EventoRepository eventos;
    private final AtividadeRepository atividades;
    private final InscricaoRepository inscricoes;
    private final PasswordEncoder encoder;
    private final String adminEmail;
    private final String adminSenha;
    private final boolean seed;

    public DataSeeder(PerfilRepository perfis, UsuarioRepository usuarios, CategoriaRepository categorias,
                      EventoRepository eventos, AtividadeRepository atividades, InscricaoRepository inscricoes,
                      PasswordEncoder encoder,
                      @Value("${eventif.admin.email}") String adminEmail,
                      @Value("${eventif.admin.senha}") String adminSenha,
                      @Value("${eventif.seed}") boolean seed) {
        this.perfis = perfis;
        this.usuarios = usuarios;
        this.categorias = categorias;
        this.eventos = eventos;
        this.atividades = atividades;
        this.inscricoes = inscricoes;
        this.encoder = encoder;
        this.adminEmail = adminEmail;
        this.adminSenha = adminSenha;
        this.seed = seed;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Perfil participante = perfil(Perfil.PARTICIPANTE);
        Perfil organizador = perfil(Perfil.ORGANIZADOR);
        Perfil admin = perfil(Perfil.ADMIN);

        if (!usuarios.existsByEmailIgnoreCase(adminEmail)) {
            criarUsuario("Administrador", adminEmail, adminSenha, admin);
            log.info("Usuário ADMIN criado: {}", adminEmail);
        }

        if (!seed || eventos.count() > 0) {
            return;
        }

        Usuario org = criarUsuarioSeNaoExiste("Olívia Organizadora", "organizador@eventif.com", "org123", organizador);
        Usuario part = criarUsuarioSeNaoExiste("Paulo Participante", "participante@eventif.com", "part123", participante);

        Categoria tecnologia = categorias.save(new Categoria("Tecnologia"));
        Categoria engenharia = categorias.save(new Categoria("Engenharia"));

        LocalDate hoje = LocalDate.now();

        // Evento 1: publicado, futuro
        Evento semanaTi = evento("Semana de Tecnologia da Informação",
                "Palestras e oficinas sobre desenvolvimento web, nuvem e inteligência artificial.",
                "Auditório Central - IFCE Fortaleza", hoje.plusDays(10), hoje.plusDays(12),
                StatusEvento.PUBLICADO, tecnologia, org);
        LocalDateTime d1 = hoje.plusDays(10).atTime(LocalTime.of(9, 0));
        atividade(semanaTi, "Spring Boot na prática", TipoAtividade.PALESTRA, "Profa. Marina Lopes", d1, 2, 2, 50);
        atividade(semanaTi, "Introdução ao Docker", TipoAtividade.MINICURSO, "Prof. Carlos Alves", d1.plusDays(1), 4, 4, 30);
        atividade(semanaTi, "Oficina de Git e GitHub", TipoAtividade.OFICINA, "Ana Beatriz", d1.plusDays(2), 3, 3, 1);

        // Evento 2: publicado, futuro
        Evento jornada = evento("Jornada de Engenharia",
                "Debates e oficinas sobre inovação, sustentabilidade e mercado de trabalho.",
                "Bloco de Engenharia", hoje.plusDays(20), hoje.plusDays(21),
                StatusEvento.PUBLICADO, engenharia, org);
        LocalDateTime d2 = hoje.plusDays(20).atTime(LocalTime.of(14, 0));
        atividade(jornada, "Energias renováveis", TipoAtividade.PALESTRA, "Dr. Roberto Nunes", d2, 2, 2, 80);
        atividade(jornada, "Prototipagem com Arduino", TipoAtividade.OFICINA, "Eng. Juliana Prado", d2.plusDays(1), 4, 4, 20);

        // Evento 3: encerrado, para demonstrar o certificado (RF14)
        Evento congresso = evento("Congresso de Pesquisa 2025",
                "Apresentação de trabalhos de iniciação científica.",
                "Biblioteca do IFCE", hoje.minusDays(40), hoje.minusDays(39),
                StatusEvento.ENCERRADO, tecnologia, org);
        LocalDateTime d3 = hoje.minusDays(40).atTime(LocalTime.of(8, 30));
        Atividade a1 = atividade(congresso, "Como escrever um artigo científico", TipoAtividade.PALESTRA, "Profa. Helena Costa", d3, 2, 2, 40);
        Atividade a2 = atividade(congresso, "Ferramentas de revisão bibliográfica", TipoAtividade.MINICURSO, "Prof. Davi Matos", d3.plusDays(1), 4, 4, 40);
        for (Atividade a : List.of(a1, a2)) {
            Inscricao i = new Inscricao(part, a, false);
            i.setDataHora(a.getInicio().minusDays(15));
            i.setPresente(true);
            inscricoes.save(i);
        }

        log.info("Dados de exemplo carregados (organizador@eventif.com/org123, participante@eventif.com/part123)");
    }

    private Perfil perfil(String nome) {
        return perfis.findByNome(nome).orElseGet(() -> perfis.save(new Perfil(nome)));
    }

    private Usuario criarUsuario(String nome, String email, String senha, Perfil perfil) {
        Usuario u = new Usuario(nome, email, encoder.encode(senha));
        u.getPerfis().add(perfil);
        return usuarios.save(u);
    }

    private Usuario criarUsuarioSeNaoExiste(String nome, String email, String senha, Perfil perfil) {
        return usuarios.findByEmailIgnoreCase(email).orElseGet(() -> criarUsuario(nome, email, senha, perfil));
    }

    private Evento evento(String titulo, String descricao, String local, LocalDate ini, LocalDate fim,
                          StatusEvento status, Categoria cat, Usuario org) {
        Evento e = new Evento();
        e.setTitulo(titulo);
        e.setDescricao(descricao);
        e.setLocal(local);
        e.setDataInicio(ini);
        e.setDataFim(fim);
        e.setStatus(status);
        e.setCategoria(cat);
        e.setOrganizador(org);
        return eventos.save(e);
    }

    private Atividade atividade(Evento ev, String titulo, TipoAtividade tipo, String ministrante,
                                LocalDateTime inicio, int horas, int cargaHoraria, int vagas) {
        Atividade a = new Atividade();
        a.setEvento(ev);
        a.setTitulo(titulo);
        a.setTipo(tipo);
        a.setMinistrante(ministrante);
        a.setInicio(inicio);
        a.setFim(inicio.plusHours(horas));
        a.setCargaHoraria(cargaHoraria);
        a.setVagas(vagas);
        return atividades.save(a);
    }
}
