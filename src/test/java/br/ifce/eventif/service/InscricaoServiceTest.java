package br.ifce.eventif.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ifce.eventif.exception.RegraNegocioException;
import br.ifce.eventif.model.*;
import java.time.LocalDateTime;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;

class InscricaoServiceTest extends BaseServiceTest {

    @Autowired InscricaoService service;

    Usuario org;
    Usuario ana;
    Usuario bia;

    @BeforeEach
    void init() {
        org = usuario(Perfil.ORGANIZADOR);
        ana = usuario(Perfil.PARTICIPANTE);
        bia = usuario(Perfil.PARTICIPANTE);
    }

    @Test
    void RF11_inscricaoValidaEhCriada() {
        Atividade a = atividadeFutura(evento(org, StatusEvento.PUBLICADO), 5);
        Inscricao i = service.inscrever(ana.getEmail(), a.getId(), false);
        assertThat(i.getId()).isNotNull();
        assertThat(i.isListaEspera()).isFalse();
        assertThat(i.isPresente()).isFalse();
    }

    @Test
    void RN03_naoInscreveEmEventoNaoPublicado() {
        Atividade rascunho = atividadeFutura(evento(org, StatusEvento.RASCUNHO), 5);
        Atividade encerrado = atividadeFutura(evento(org, StatusEvento.ENCERRADO), 5);
        assertThatThrownBy(() -> service.inscrever(ana.getEmail(), rascunho.getId(), false))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("publicados");
        assertThatThrownBy(() -> service.inscrever(ana.getEmail(), encerrado.getId(), false))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("publicados");
    }

    @Test
    void RN04_naoInscreveDuasVezesNaMesmaAtividade() {
        Atividade a = atividadeFutura(evento(org, StatusEvento.PUBLICADO), 5);
        service.inscrever(ana.getEmail(), a.getId(), false);
        assertThatThrownBy(() -> service.inscrever(ana.getEmail(), a.getId(), false))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("já está inscrito");
    }

    @Test
    void RN05_vagasEsgotadasRecusamInscricao() {
        Atividade a = atividadeFutura(evento(org, StatusEvento.PUBLICADO), 1);
        service.inscrever(ana.getEmail(), a.getId(), false);
        assertThatThrownBy(() -> service.inscrever(bia.getEmail(), a.getId(), false))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("esgotadas");
    }

    @Test
    void RN06_cancelamentoAntesDoInicioFunciona() {
        Atividade a = atividadeFutura(evento(org, StatusEvento.PUBLICADO), 5);
        Inscricao i = service.inscrever(ana.getEmail(), a.getId(), false);
        service.cancelar(ana.getEmail(), i.getId());
        assertThat(inscricoes.existsByUsuarioIdAndAtividadeId(ana.getId(), a.getId())).isFalse();
    }

    @Test
    void RN06_cancelamentoDepoisDoInicioEhRejeitado() {
        Atividade a = atividade(evento(org, StatusEvento.PUBLICADO), LocalDateTime.now().minusHours(1), 3, 5);
        Inscricao i = inscricoes.save(new Inscricao(ana, a, false));
        assertThatThrownBy(() -> service.cancelar(ana.getEmail(), i.getId()))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("antes do início");
    }

    @Test
    void RS06_participanteNaoCancelaInscricaoDeOutro() {
        Atividade a = atividadeFutura(evento(org, StatusEvento.PUBLICADO), 5);
        Inscricao i = service.inscrever(ana.getEmail(), a.getId(), false);
        assertThatThrownBy(() -> service.cancelar(bia.getEmail(), i.getId()))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(service.minhasInscricoes(bia.getEmail())).isEmpty();
        assertThat(service.minhasInscricoes(ana.getEmail())).hasSize(1);
    }

    @Test
    void RN07_certificadoSoParaEventoEncerrado() {
        Evento ev = evento(org, StatusEvento.PUBLICADO);
        assertThatThrownBy(() -> service.certificado(ana.getEmail(), ev.getId()))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("encerramento");
    }

    @Test
    void RN07_certificadoExigePresencaEmPeloMenosUmaAtividade() {
        Evento ev = evento(org, StatusEvento.ENCERRADO);
        Atividade a = atividadeFutura(ev, 5);
        inscricoes.save(new Inscricao(ana, a, false)); // inscrita, mas sem presença
        assertThatThrownBy(() -> service.certificado(ana.getEmail(), ev.getId()))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("presença");
    }

    @Test
    void RF14_certificadoSomaCargaHorariaDasAtividadesComPresenca() {
        Evento ev = evento(org, StatusEvento.ENCERRADO);
        Atividade a1 = atividade(ev, LocalDateTime.now().minusDays(3), 2, 5);
        Atividade a2 = atividade(ev, LocalDateTime.now().minusDays(2), 4, 5);
        Atividade a3 = atividade(ev, LocalDateTime.now().minusDays(1), 8, 5);
        for (Atividade a : new Atividade[] {a1, a2}) {
            Inscricao i = new Inscricao(ana, a, false);
            i.setPresente(true);
            inscricoes.save(i);
        }
        inscricoes.save(new Inscricao(ana, a3, false)); // faltou
        var cert = service.certificado(ana.getEmail(), ev.getId());
        assertThat(cert.getAtividadesComPresenca()).hasSize(2);
        assertThat(cert.getTotalHoras()).isEqualTo(6);
        assertThat(cert.getParticipante()).isEqualTo(ana.getNome());
    }

    @Test
    void RF08_organizadorMarcaPresencaSoDosSeus() {
        Evento ev = evento(org, StatusEvento.PUBLICADO);
        Atividade a = atividadeFutura(ev, 5);
        Inscricao ia = service.inscrever(ana.getEmail(), a.getId(), false);
        Inscricao ib = service.inscrever(bia.getEmail(), a.getId(), false);

        assertThat(service.registrarPresenca(a.getId(), Set.of(ia.getId()), org.getEmail())).isEqualTo(1);
        assertThat(ia.isPresente()).isTrue();
        assertThat(ib.isPresente()).isFalse();

        Usuario outro = usuario(Perfil.ORGANIZADOR);
        assertThatThrownBy(() -> service.registrarPresenca(a.getId(), Set.of(ib.getId()), outro.getEmail()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.inscritos(a.getId(), outro.getEmail()))
                .isInstanceOf(AccessDeniedException.class);
    }

    // ---------- EX01: lista de espera ----------

    @Test
    void EX01_semVagaEntraNaListaDeEsperaEOCancelamentoPromoveOPrimeiro() {
        Atividade a = atividadeFutura(evento(org, StatusEvento.PUBLICADO), 1);
        Inscricao confirmada = service.inscrever(ana.getEmail(), a.getId(), false);
        Inscricao espera = service.inscrever(bia.getEmail(), a.getId(), true);
        assertThat(espera.isListaEspera()).isTrue();

        service.cancelar(ana.getEmail(), confirmada.getId());
        inscricoes.flush();

        assertThat(inscricoes.findById(espera.getId()).orElseThrow().isListaEspera()).isFalse();
    }

    @Test
    void EX01_cancelarQuemEstaNaEsperaNaoPromoveNinguem() {
        Atividade a = atividadeFutura(evento(org, StatusEvento.PUBLICADO), 1);
        Usuario cae = usuario(Perfil.PARTICIPANTE);
        service.inscrever(ana.getEmail(), a.getId(), false);
        Inscricao e1 = service.inscrever(bia.getEmail(), a.getId(), true);
        Inscricao e2 = service.inscrever(cae.getEmail(), a.getId(), true);
        service.cancelar(bia.getEmail(), e1.getId());
        assertThat(inscricoes.findById(e2.getId()).orElseThrow().isListaEspera()).isTrue();
        assertThat(inscricoes.countByAtividadeIdAndListaEsperaFalse(a.getId())).isEqualTo(1);
    }

    // ---------- EX02: conflito de horário ----------

    @Test
    void EX02_horariosSobrepostosSaoRejeitados() {
        Evento ev = evento(org, StatusEvento.PUBLICADO);
        LocalDateTime base = LocalDateTime.now().plusDays(3).withHour(9).withMinute(0).withSecond(0).withNano(0);
        Atividade a1 = atividade(ev, base, 3, 10);              // 09h-12h
        Atividade a2 = atividade(ev, base.plusHours(2), 3, 10); // 11h-14h (sobrepõe)
        service.inscrever(ana.getEmail(), a1.getId(), false);
        assertThatThrownBy(() -> service.inscrever(ana.getEmail(), a2.getId(), false))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("Conflito de horário");
    }

    @Test
    void EX02_atividadesEmSequenciaSemSobreposicaoSaoPermitidas() {
        Evento ev = evento(org, StatusEvento.PUBLICADO);
        LocalDateTime base = LocalDateTime.now().plusDays(3).withHour(9).withMinute(0).withSecond(0).withNano(0);
        Atividade a1 = atividade(ev, base, 3, 10);              // 09h-12h
        Atividade a2 = atividade(ev, base.plusHours(3), 2, 10); // 12h-14h (encosta, não sobrepõe)
        service.inscrever(ana.getEmail(), a1.getId(), false);
        assertThat(service.inscrever(ana.getEmail(), a2.getId(), false).getId()).isNotNull();
    }
}
