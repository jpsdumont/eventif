package br.ifce.eventif.dto;

import br.ifce.eventif.model.Evento;
import java.util.List;

public class EventoDetalhe {

    private final Evento evento;
    private final List<AtividadeView> atividades;

    public EventoDetalhe(Evento evento, List<AtividadeView> atividades) {
        this.evento = evento;
        this.atividades = atividades;
    }

    public Evento getEvento() { return evento; }
    public List<AtividadeView> getAtividades() { return atividades; }
}
