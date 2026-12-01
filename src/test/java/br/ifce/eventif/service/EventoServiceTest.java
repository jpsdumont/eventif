package br.ifce.eventif.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ifce.eventif.dto.AtividadeForm;
import br.ifce.eventif.dto.EventoForm;
import br.ifce.eventif.exception.RegraNegocioException;
import br.ifce.eventif.model.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;

class EventoServiceTest extends BaseServiceTest {

    @Autowired EventoService eventoService;
    @Autowired AtividadeService atividadeService;

    private EventoForm formEvento(Long categoriaId, LocalDate ini, LocalDate fim) {
        EventoForm f = new EventoForm();
        f.setTitulo("Semana");
        f.setDescricao("Desc");
        f.setLocal("Sala 1");
        f.setDataInicio(ini);
        f.setDataFim(fim);
        f.setCategoriaId(categoriaId);
        return f;
    }

    private AtividadeForm formAtividade(LocalDateTime ini, LocalDateTime fim) {
        AtividadeForm f = new AtividadeForm();
        f.setTitulo("Palestra");
        f.setTipo(TipoAtividade.PALESTRA);
        f.setMinistrante("Fulano");
        f.setInicio(ini);
        f.setFim(fim);
        f.setCargaHoraria(2);
        f.setVagas(10);
        return f;
    }

    @Test
    void RF05_eventoNasceEmRascunho() {
        Usuario org = usuario(Perfil.ORGANIZADOR);
        Categoria c = categorias.save(new Categoria("Tec"));
        Evento e = eventoService.criar(formEvento(c.getId(), LocalDate.now(), LocalDate.now().plusDays(2)), org.getEmail());
        assertThat(e.getStatus()).isEqualTo(StatusEvento.RASCUNHO);
        assertThat(e.getOrganizador().getId()).isEqualTo(org.getId());
    }

    @Test
    void RN02_eventoComDataFimAnteriorEhRejeitado() {
        Usuario org = usuario(Perfil.ORGANIZADOR);
        Categoria c = categorias.save(new Categoria("Tec"));
        assertThatThrownBy(() -> eventoService.criar(
                formEvento(c.getId(), LocalDate.now().plusDays(5), LocalDate.now()), org.getEmail()))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("data de fim");
    }

    @Test
    void RN02_atividadeComFimNaoPosteriorAoInicioEhRejeitada() {
        Usuario org = usuario(Perfil.ORGANIZADOR);
        Evento ev = evento(org, StatusEvento.RASCUNHO);
        LocalDateTime t = LocalDateTime.now().plusDays(2);
        assertThatThrownBy(() -> atividadeService.criar(ev.getId(), formAtividade(t, t), org.getEmail()))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("posterior ao início");
    }

    @Test
    void RN02_atividadeForaDoPeriodoDoEventoEhRejeitada() {
        Usuario org = usuario(Perfil.ORGANIZADOR);
        Evento ev = evento(org, StatusEvento.RASCUNHO); // termina em hoje+30
        LocalDateTime fora = LocalDateTime.now().plusDays(60);
        assertThatThrownBy(() -> atividadeService.criar(ev.getId(), formAtividade(fora, fora.plusHours(2)), org.getEmail()))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("período do evento");
    }

    @Test
    void RN02_atividadeValidaEhCriada() {
        Usuario org = usuario(Perfil.ORGANIZADOR);
        Evento ev = evento(org, StatusEvento.RASCUNHO);
        LocalDateTime ini = LocalDateTime.now().plusDays(2);
        Atividade a = atividadeService.criar(ev.getId(), formAtividade(ini, ini.plusHours(2)), org.getEmail());
        assertThat(a.getId()).isNotNull();
    }

    @Test
    void RF06_publicarEEncerrarSeguemOFluxo() {
        Usuario org = usuario(Perfil.ORGANIZADOR);
        Evento ev = evento(org, StatusEvento.RASCUNHO);
        assertThat(eventoService.publicar(ev.getId(), org.getEmail()).getStatus()).isEqualTo(StatusEvento.PUBLICADO);
        assertThatThrownBy(() -> eventoService.publicar(ev.getId(), org.getEmail()))
                .isInstanceOf(RegraNegocioException.class);
        assertThat(eventoService.encerrar(ev.getId(), org.getEmail()).getStatus()).isEqualTo(StatusEvento.ENCERRADO);
    }

    @Test
    void RS05_organizadorNaoAlteraEventoDeOutro() {
        Usuario dono = usuario(Perfil.ORGANIZADOR);
        Usuario outro = usuario(Perfil.ORGANIZADOR);
        Evento ev = evento(dono, StatusEvento.RASCUNHO);
        assertThatThrownBy(() -> eventoService.buscarDoOrganizador(ev.getId(), outro.getEmail()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> eventoService.publicar(ev.getId(), outro.getEmail()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> eventoService.excluir(ev.getId(), outro.getEmail()))
                .isInstanceOf(AccessDeniedException.class);
        Atividade a = atividadeFutura(ev, 5);
        assertThatThrownBy(() -> atividadeService.buscarDoOrganizador(a.getId(), outro.getEmail()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void RF09_listagemPublicaMostraSomentePublicadosEFiltraPorCategoria() {
        Usuario org = usuario(Perfil.ORGANIZADOR);
        Evento pub = evento(org, StatusEvento.PUBLICADO);
        evento(org, StatusEvento.RASCUNHO);
        evento(org, StatusEvento.ENCERRADO);
        var todos = eventoService.listarPublicados(null, 0);
        assertThat(todos.getContent()).extracting(Evento::getId).contains(pub.getId())
                .allMatch(id -> eventos.findById(id).orElseThrow().getStatus() == StatusEvento.PUBLICADO);
        assertThat(eventoService.listarPublicados(pub.getCategoria().getId(), 0).getContent())
                .extracting(Evento::getId).containsExactly(pub.getId());
    }
}
