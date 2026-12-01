package br.ifce.eventif.service;

import br.ifce.eventif.dto.CategoriaForm;
import br.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.ifce.eventif.exception.RegraNegocioException;
import br.ifce.eventif.model.Categoria;
import br.ifce.eventif.repository.CategoriaRepository;
import br.ifce.eventif.repository.EventoRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CategoriaService {

    private final CategoriaRepository categorias;
    private final EventoRepository eventos;

    public CategoriaService(CategoriaRepository categorias, EventoRepository eventos) {
        this.categorias = categorias;
        this.eventos = eventos;
    }

    @Transactional(readOnly = true)
    public List<Categoria> listar() {
        return categorias.findAllByOrderByNomeAsc();
    }

    @Transactional(readOnly = true)
    public Categoria buscar(Long id) {
        return categorias.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria não encontrada."));
    }

    public Categoria criar(CategoriaForm form) {
        String nome = form.getNome().trim();
        if (categorias.existsByNomeIgnoreCase(nome)) {
            throw new RegraNegocioException("nome", "Já existe uma categoria com este nome.");
        }
        return categorias.save(new Categoria(nome));
    }

    public Categoria atualizar(Long id, CategoriaForm form) {
        Categoria c = buscar(id);
        String nome = form.getNome().trim();
        if (categorias.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new RegraNegocioException("nome", "Já existe uma categoria com este nome.");
        }
        c.setNome(nome);
        return c;
    }

    public void excluir(Long id) {
        Categoria c = buscar(id);
        if (eventos.existsByCategoriaId(id)) {
            throw new RegraNegocioException("Não é possível excluir a categoria \"" + c.getNome()
                    + "\" porque existem eventos associados a ela.");
        }
        categorias.delete(c);
    }
}
