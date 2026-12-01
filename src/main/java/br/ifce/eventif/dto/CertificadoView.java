package br.ifce.eventif.dto;

import br.ifce.eventif.model.Evento;
import br.ifce.eventif.model.Inscricao;
import java.util.List;

public class CertificadoView {

    private final String participante;
    private final Evento evento;
    private final List<Inscricao> atividadesComPresenca;
    private final int totalHoras;

    public CertificadoView(String participante, Evento evento, List<Inscricao> atividadesComPresenca) {
        this.participante = participante;
        this.evento = evento;
        this.atividadesComPresenca = atividadesComPresenca;
        this.totalHoras = atividadesComPresenca.stream().mapToInt(i -> i.getAtividade().getCargaHoraria()).sum();
    }

    public String getParticipante() { return participante; }
    public Evento getEvento() { return evento; }
    public List<Inscricao> getAtividadesComPresenca() { return atividadesComPresenca; }
    public int getTotalHoras() { return totalHoras; }
}
