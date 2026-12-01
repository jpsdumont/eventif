package br.ifce.eventif.service;

import br.ifce.eventif.dto.AtividadeForm;
import br.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.ifce.eventif.exception.RegraNegocioException;
import br.ifce.eventif.model.Atividade;
import br.ifce.eventif.model.Evento;
import br.ifce.eventif.model.StatusEvento;
import br.ifce.eventif.repository.AtividadeRepository;
import br.ifce.eventif.repository.InscricaoRepository;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AtividadeService {

    private final AtividadeRepository atividades;
    private final InscricaoRepository inscricoes;
    private final EventoService eventoService;
    private final InscricaoService inscricaoService;

    public AtividadeService(AtividadeRepository atividades, InscricaoRepository inscricoes,
                            EventoService eventoService, InscricaoService inscricaoService) {
        this.atividades = atividades;
        this.inscricoes = inscricoes;
        this.eventoService = eventoService;
        this.inscricaoService = inscricaoService;
    }

    @Transactional(readOnly = true)
    public List<Atividade> listar(Long eventoId, String email) {
        eventoService.buscarDoOrganizador(eventoId, email);
        return atividades.findByEventoIdOrderByInicioAsc(eventoId);
    }

    /** RS05: a atividade só é devolvida se o evento dela for do organizador. */
    @Transactional(readOnly = true)
    public Atividade buscarDoOrganizador(Long id, String email) {
        Atividade a = atividades.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Atividade não encontrada."));
        if (!a.getEvento().isDoOrganizador(email)) {
            throw new AccessDeniedException("Esta atividade pertence a outro organizador.");
        }
        return a;
    }

    @Transactional(readOnly = true)
    public AtividadeForm paraForm(Atividade a) {
        AtividadeForm f = new AtividadeForm();
        f.setTitulo(a.getTitulo());
        f.setTipo(a.getTipo());
        f.setMinistrante(a.getMinistrante());
        f.setInicio(a.getInicio());
        f.setFim(a.getFim());
        f.setCargaHoraria(a.getCargaHoraria());
        f.setVagas(a.getVagas());
        return f;
    }

    public Atividade criar(Long eventoId, AtividadeForm form, String email) {
        Evento evento = eventoService.buscarDoOrganizador(eventoId, email);
        exigirEditavel(evento);
        validar(evento, form);
        Atividade a = new Atividade();
        a.setEvento(evento);
        aplicar(a, form);
        return atividades.save(a);
    }

    public Atividade atualizar(Long id, AtividadeForm form, String email) {
        Atividade a = buscarDoOrganizador(id, email);
        exigirEditavel(a.getEvento());
        validar(a.getEvento(), form);
        long confirmadas = inscricoes.countByAtividadeIdAndListaEsperaFalse(id);
        if (form.getVagas() < confirmadas) {
            throw new RegraNegocioException("vagas", "Já existem " + confirmadas
                    + " inscritos; o número de vagas não pode ser menor que isso.");
        }
        aplicar(a, form);
        atividades.flush();
        inscricaoService.promoverListaEspera(a); // EX01: mais vagas liberam a fila
        return a;
    }

    public void excluir(Long id, String email) {
        Atividade a = buscarDoOrganizador(id, email);
        if (inscricoes.existsByAtividadeId(id)) {
            throw new RegraNegocioException("A atividade já possui inscrições e não pode ser excluída.");
        }
        atividades.delete(a);
    }

    private void exigirEditavel(Evento evento) {
        if (evento.getStatus() == StatusEvento.ENCERRADO) {
            throw new RegraNegocioException("O evento está encerrado e não aceita alterações em suas atividades.");
        }
    }

    /** RN02 (atividade): fim > início e dentro do período do evento. */
    private void validar(Evento evento, AtividadeForm f) {
        if (!f.getFim().isAfter(f.getInicio())) {
            throw new RegraNegocioException("fim", "O fim deve ser posterior ao início.");
        }
        if (f.getInicio().toLocalDate().isBefore(evento.getDataInicio())
                || f.getInicio().toLocalDate().isAfter(evento.getDataFim())) {
            throw new RegraNegocioException("inicio", "O início deve estar dentro do período do evento ("
                    + evento.getDataInicio() + " a " + evento.getDataFim() + ").");
        }
        if (f.getFim().toLocalDate().isAfter(evento.getDataFim())) {
            throw new RegraNegocioException("fim", "O fim deve estar dentro do período do evento ("
                    + evento.getDataInicio() + " a " + evento.getDataFim() + ").");
        }
    }

    private void aplicar(Atividade a, AtividadeForm f) {
        a.setTitulo(f.getTitulo().trim());
        a.setTipo(f.getTipo());
        a.setMinistrante(f.getMinistrante().trim());
        a.setInicio(f.getInicio());
        a.setFim(f.getFim());
        a.setCargaHoraria(f.getCargaHoraria());
        a.setVagas(f.getVagas());
    }
}
