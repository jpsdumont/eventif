package br.ifce.eventif.service;

import static org.assertj.core.api.Assertions.assertThat;

import br.ifce.eventif.model.*;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class CertificadoPdfServiceTest extends BaseServiceTest {

    @Autowired InscricaoService inscricaoService;
    @Autowired CertificadoPdfService pdf;

    @Test
    void EX03_geraPdfValido() {
        Usuario org = usuario(Perfil.ORGANIZADOR);
        Usuario ana = usuario(Perfil.PARTICIPANTE);
        Evento ev = evento(org, StatusEvento.ENCERRADO);
        Atividade a = atividade(ev, LocalDateTime.now().minusDays(2), 3, 10);
        Inscricao i = new Inscricao(ana, a, false);
        i.setPresente(true);
        inscricoes.save(i);

        byte[] bytes = pdf.gerar(inscricaoService.certificado(ana.getEmail(), ev.getId()));

        assertThat(new String(bytes, 0, 5)).isEqualTo("%PDF-");
        assertThat(bytes.length).isGreaterThan(1000);
    }
}
