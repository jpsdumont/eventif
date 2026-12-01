package br.ifce.eventif.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "inscricao",
        uniqueConstraints = @UniqueConstraint(name = "uk_inscricao_usuario_atividade",
                columnNames = {"usuario_id", "atividade_id"}))
public class Inscricao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime dataHora;

    @Column(nullable = false)
    private boolean presente = false;

    /** EX01: true enquanto o participante aguarda vaga. */
    @Column(nullable = false)
    private boolean listaEspera = false;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atividade_id")
    private Atividade atividade;

    protected Inscricao() {}

    public Inscricao(Usuario usuario, Atividade atividade, boolean listaEspera) {
        this.usuario = usuario;
        this.atividade = atividade;
        this.listaEspera = listaEspera;
        this.dataHora = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public LocalDateTime getDataHora() { return dataHora; }
    public void setDataHora(LocalDateTime dataHora) { this.dataHora = dataHora; }
    public boolean isPresente() { return presente; }
    public void setPresente(boolean presente) { this.presente = presente; }
    public boolean isListaEspera() { return listaEspera; }
    public void setListaEspera(boolean listaEspera) { this.listaEspera = listaEspera; }
    public Usuario getUsuario() { return usuario; }
    public Atividade getAtividade() { return atividade; }
}
