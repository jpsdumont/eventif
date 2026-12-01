package br.ifce.eventif.service;

import br.ifce.eventif.dto.AtividadeView;
import br.ifce.eventif.dto.EventoDetalhe;
import br.ifce.eventif.dto.EventoForm;
import br.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.ifce.eventif.exception.RegraNegocioException;
import br.ifce.eventif.model.Atividade;
import br.ifce.eventif.model.Evento;
import br.ifce.eventif.model.StatusEvento;
import br.ifce.eventif.model.Usuario;
import br.ifce.eventif.repository.*;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class EventoService {

    public static final int TAMANHO_PAGINA = 6;

    private final EventoRepository eventos;
    private final CategoriaRepository categorias;
    private final UsuarioRepository usuarios;
    private final AtividadeRepository atividades;
    private final InscricaoRepository inscricoes;

    public EventoService(EventoRepository eventos, CategoriaRepository categorias, UsuarioRepository usuarios,
                         AtividadeRepository atividades, InscricaoRepository inscricoes) {
        this.eventos = eventos;
        this.categorias = categorias;
        this.usuarios = usuarios;
        this.atividades = atividades;
        this.inscricoes = inscricoes;
    }

    /** RF09: eventos publicados, paginados e com filtro opcional por categoria. */
    @Transactional(readOnly = true)
    public Page<Evento> listarPublicados(Long categoriaId, int pagina) {
        PageRequest pr = PageRequest.of(Math.max(pagina, 0), TAMANHO_PAGINA, Sort.by("dataInicio").ascending());
        return categoriaId == null
                ? eventos.findByStatus(StatusEvento.PUBLICADO, pr)
                : eventos.findByStatusAndCategoriaId(StatusEvento.PUBLICADO, categoriaId, pr);
    }

    /** RF10: detalhes do evento com as atividades e as vagas restantes. */
    @Transactional(readOnly = true)
    public EventoDetalhe detalhes(Long id, String emailLogado) {
        Evento e = buscar(id);
        boolean dono = emailLogado != null && e.isDoOrganizador(emailLogado);
        if (e.getStatus() == StatusEvento.RASCUNHO && !dono) {
            throw new RecursoNaoEncontradoException("Evento não encontrado.");
        }
        Usuario usuario = emailLogado == null ? null : usuarios.findByEmailIgnoreCase(emailLogado).orElse(null);
        List<AtividadeView> views = atividades.findByEventoIdOrderByInicioAsc(id).stream()
                .map(a -> new AtividadeView(a,
                        inscricoes.countByAtividadeIdAndListaEsperaFalse(a.getId()),
                        inscricoes.countByAtividadeIdAndListaEsperaTrue(a.getId()),
                        usuario == null ? null
                                : inscricoes.findByUsuarioIdAndAtividadeId(usuario.getId(), a.getId()).orElse(null)))
                .toList();
        return new EventoDetalhe(e, views);
    }

    @Transactional(readOnly = true)
    public List<Evento> listarDoOrganizador(String email) {
        Usuario u = usuario(email);
        return eventos.findByOrganizadorIdOrderByDataInicioDesc(u.getId());
    }

    /** RS05: devolve o evento apenas se pertencer ao organizador; senão, 403. */
    @Transactional(readOnly = true)
    public Evento buscarDoOrganizador(Long id, String email) {
        Evento e = buscar(id);
        if (!e.isDoOrganizador(email)) {
            throw new AccessDeniedException("Este evento pertence a outro organizador.");
        }
        return e;
    }

    @Transactional(readOnly = true)
    public EventoForm paraForm(Evento e) {
        EventoForm f = new EventoForm();
        f.setTitulo(e.getTitulo());
        f.setDescricao(e.getDescricao());
        f.setLocal(e.getLocal());
        f.setDataInicio(e.getDataInicio());
        f.setDataFim(e.getDataFim());
        f.setCategoriaId(e.getCategoria().getId());
        return f;
    }

    /** RF05: o evento nasce em RASCUNHO. */
    public Evento criar(EventoForm form, String email) {
        validarDatas(form);
        Evento e = new Evento();
        e.setOrganizador(usuario(email));
        e.setStatus(StatusEvento.RASCUNHO);
        aplicar(e, form);
        return eventos.save(e);
    }

    public Evento atualizar(Long id, EventoForm form, String email) {
        Evento e = buscarDoOrganizador(id, email);
        if (e.getStatus() == StatusEvento.ENCERRADO) {
            throw new RegraNegocioException("Evento encerrado não pode ser editado.");
        }
        validarDatas(form);
        for (Atividade a : atividades.findByEventoIdOrderByInicioAsc(id)) {
            if (a.getInicio().toLocalDate().isBefore(form.getDataInicio())
                    || a.getFim().toLocalDate().isAfter(form.getDataFim())) {
                throw new RegraNegocioException("dataInicio", "A atividade \"" + a.getTitulo()
                        + "\" ficaria fora do período do evento. Ajuste a atividade antes.");
            }
        }
        aplicar(e, form);
        return e;
    }

    /** RF06: publicar (RASCUNHO -> PUBLICADO). */
    public Evento publicar(Long id, String email) {
        Evento e = buscarDoOrganizador(id, email);
        if (e.getStatus() != StatusEvento.RASCUNHO) {
            throw new RegraNegocioException("Somente eventos em rascunho podem ser publicados.");
        }
        e.setStatus(StatusEvento.PUBLICADO);
        return e;
    }

    /** RF06: encerrar (PUBLICADO -> ENCERRADO). */
    public Evento encerrar(Long id, String email) {
        Evento e = buscarDoOrganizador(id, email);
        if (e.getStatus() != StatusEvento.PUBLICADO) {
            throw new RegraNegocioException("Somente eventos publicados podem ser encerrados.");
        }
        e.setStatus(StatusEvento.ENCERRADO);
        return e;
    }

    public void excluir(Long id, String email) {
        Evento e = buscarDoOrganizador(id, email);
        if (inscricoes.existsByAtividadeEventoId(id)) {
            throw new RegraNegocioException("O evento já possui inscrições e não pode ser excluído.");
        }
        eventos.delete(e);
    }

    private Evento buscar(Long id) {
        return eventos.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Evento não encontrado."));
    }

    private Usuario usuario(String email) {
        return usuarios.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
    }

    /** RN02 (evento): dataFim >= dataInicio. */
    private void validarDatas(EventoForm f) {
        if (f.getDataFim().isBefore(f.getDataInicio())) {
            throw new RegraNegocioException("dataFim", "A data de fim não pode ser anterior à data de início.");
        }
    }

    private void aplicar(Evento e, EventoForm f) {
        e.setTitulo(f.getTitulo().trim());
        e.setDescricao(f.getDescricao().trim());
        e.setLocal(f.getLocal().trim());
        e.setDataInicio(f.getDataInicio());
        e.setDataFim(f.getDataFim());
        e.setCategoria(categorias.findById(f.getCategoriaId())
                .orElseThrow(() -> new RegraNegocioException("categoriaId", "Categoria inválida.")));
    }
}
