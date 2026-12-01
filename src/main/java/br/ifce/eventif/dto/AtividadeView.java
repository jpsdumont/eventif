package br.ifce.eventif.dto;

import br.ifce.eventif.model.Atividade;
import br.ifce.eventif.model.Inscricao;

/** Atividade com os números de ocupação, usada na página de detalhes do evento (RF10). */
public class AtividadeView {

    private final Atividade atividade;
    private final long ocupadas;
    private final long naEspera;
    private final Inscricao minhaInscricao;

    public AtividadeView(Atividade atividade, long ocupadas, long naEspera, Inscricao minhaInscricao) {
        this.atividade = atividade;
        this.ocupadas = ocupadas;
        this.naEspera = naEspera;
        this.minhaInscricao = minhaInscricao;
    }

    public Atividade getAtividade() { return atividade; }
    public long getOcupadas() { return ocupadas; }
    public long getNaEspera() { return naEspera; }
    public Inscricao getMinhaInscricao() { return minhaInscricao; }
    public long getRestantes() { return Math.max(0, atividade.getVagas() - ocupadas); }
    public boolean isEsgotada() { return getRestantes() == 0; }
}
