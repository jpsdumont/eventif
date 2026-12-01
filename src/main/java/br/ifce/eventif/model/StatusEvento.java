package br.ifce.eventif.model;

public enum StatusEvento {
    RASCUNHO("Rascunho"), PUBLICADO("Publicado"), ENCERRADO("Encerrado");

    private final String rotulo;

    StatusEvento(String rotulo) { this.rotulo = rotulo; }

    public String getRotulo() { return rotulo; }
}
