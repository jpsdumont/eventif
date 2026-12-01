package br.ifce.eventif.service;

import br.ifce.eventif.dto.CertificadoView;
import br.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.ifce.eventif.exception.RegraNegocioException;
import br.ifce.eventif.model.*;
import br.ifce.eventif.repository.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class InscricaoService {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final InscricaoRepository inscricoes;
    private final AtividadeRepository atividades;
    private final UsuarioRepository usuarios;
    private final EventoRepository eventos;

    public InscricaoService(InscricaoRepository inscricoes, AtividadeRepository atividades,
                            UsuarioRepository usuarios, EventoRepository eventos) {
        this.inscricoes = inscricoes;
        this.atividades = atividades;
        this.usuarios = usuarios;
        this.eventos = eventos;
    }

    /**
     * RF11. Aplica RN03, RN04, EX02 e RN05. Quando as vagas acabaram, só entra na lista de espera
     * (EX01) se o participante pedir explicitamente; caso contrário vale a RN05 e a inscrição é recusada.
     */
    public Inscricao inscrever(String email, Long atividadeId, boolean aceitaListaEspera) {
        Usuario usuario = usuario(email);
        // lock pessimista: serializa inscrições simultâneas na mesma atividade
        Atividade atividade = atividades.findByIdParaAtualizar(atividadeId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Atividade não encontrada."));

        if (atividade.getEvento().getStatus() != StatusEvento.PUBLICADO) {
            throw new RegraNegocioException("Só é possível se inscrever em atividades de eventos publicados.");
        }
        if (inscricoes.existsByUsuarioIdAndAtividadeId(usuario.getId(), atividadeId)) {
            throw new RegraNegocioException("Você já está inscrito nesta atividade.");
        }
        List<Inscricao> conflitos = inscricoes.findConflitantes(
                usuario.getId(), atividadeId, atividade.getInicio(), atividade.getFim());
        if (!conflitos.isEmpty()) {
            Atividade c = conflitos.get(0).getAtividade();
            throw new RegraNegocioException("Conflito de horário com a atividade \"" + c.getTitulo()
                    + "\" (" + c.getInicio().format(HORA) + " a " + c.getFim().format(HORA) + ").");
        }

        boolean lotada = inscricoes.countByAtividadeIdAndListaEsperaFalse(atividadeId) >= atividade.getVagas();
        if (lotada && !aceitaListaEspera) {
            throw new RegraNegocioException("As vagas desta atividade estão esgotadas.");
        }
        return inscricoes.save(new Inscricao(usuario, atividade, lotada));
    }

    /** RF12 + RS06 + RN06. Promove o primeiro da lista de espera (EX01). */
    public void cancelar(String email, Long inscricaoId) {
        Inscricao i = inscricoes.findById(inscricaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Inscrição não encontrada."));
        if (!i.getUsuario().getEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("Esta inscrição pertence a outro usuário.");
        }
        Atividade atividade = atividades.findByIdParaAtualizar(i.getAtividade().getId()).orElseThrow();
        if (!LocalDateTime.now().isBefore(atividade.getInicio())) {
            throw new RegraNegocioException("O cancelamento só é permitido antes do início da atividade.");
        }
        boolean tinhaVaga = !i.isListaEspera();
        inscricoes.delete(i);
        inscricoes.flush();
        if (tinhaVaga) {
            promoverListaEspera(atividade);
        }
    }

    /** EX01: enquanto houver vaga livre, promove quem espera há mais tempo. */
    public void promoverListaEspera(Atividade atividade) {
        while (inscricoes.countByAtividadeIdAndListaEsperaFalse(atividade.getId()) < atividade.getVagas()) {
            Optional<Inscricao> proxima =
                    inscricoes.findFirstByAtividadeIdAndListaEsperaTrueOrderByDataHoraAsc(atividade.getId());
            if (proxima.isEmpty()) {
                return;
            }
            proxima.get().setListaEspera(false);
            inscricoes.flush();
        }
    }

    /** RF13: somente as inscrições do usuário logado. */
    @Transactional(readOnly = true)
    public List<Inscricao> minhasInscricoes(String email) {
        return inscricoes.findDoUsuario(usuario(email).getId());
    }

    /** RF08: lista os inscritos de uma atividade do organizador (RS05). */
    @Transactional(readOnly = true)
    public List<Inscricao> inscritos(Long atividadeId, String emailOrganizador) {
        Atividade a = atividadeDoOrganizador(atividadeId, emailOrganizador);
        return inscricoes.findByAtividadeIdOrderByListaEsperaAscDataHoraAsc(a.getId());
    }

    /** RF08: marca presença; quem não vier marcado fica ausente. Lista de espera nunca tem presença. */
    public int registrarPresenca(Long atividadeId, Set<Long> presentes, String emailOrganizador) {
        Atividade a = atividadeDoOrganizador(atividadeId, emailOrganizador);
        int total = 0;
        for (Inscricao i : inscricoes.findByAtividadeIdOrderByListaEsperaAscDataHoraAsc(a.getId())) {
            boolean presente = !i.isListaEspera() && presentes.contains(i.getId());
            i.setPresente(presente);
            if (presente) {
                total++;
            }
        }
        return total;
    }

    /** RF14 + RN07. */
    @Transactional(readOnly = true)
    public CertificadoView certificado(String email, Long eventoId) {
        Usuario u = usuario(email);
        Evento e = eventos.findById(eventoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Evento não encontrado."));
        if (e.getStatus() != StatusEvento.ENCERRADO) {
            throw new RegraNegocioException("O certificado só está disponível após o encerramento do evento.");
        }
        List<Inscricao> presencas = inscricoes.findComPresenca(u.getId(), eventoId);
        if (presencas.isEmpty()) {
            throw new RegraNegocioException("Você não tem presença registrada em nenhuma atividade deste evento.");
        }
        return new CertificadoView(u.getNome(), e, presencas);
    }

    private Atividade atividadeDoOrganizador(Long id, String email) {
        Atividade a = atividades.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Atividade não encontrada."));
        if (!a.getEvento().isDoOrganizador(email)) {
            throw new AccessDeniedException("Esta atividade pertence a outro organizador.");
        }
        return a;
    }

    private Usuario usuario(String email) {
        return usuarios.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
    }
}
