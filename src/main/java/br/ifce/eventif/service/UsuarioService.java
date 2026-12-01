package br.ifce.eventif.service;

import br.ifce.eventif.dto.CadastroForm;
import br.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.ifce.eventif.exception.RegraNegocioException;
import br.ifce.eventif.model.Perfil;
import br.ifce.eventif.model.Usuario;
import br.ifce.eventif.repository.PerfilRepository;
import br.ifce.eventif.repository.UsuarioRepository;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final PerfilRepository perfis;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository usuarios, PerfilRepository perfis, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.perfis = perfis;
        this.encoder = encoder;
    }

    /** RF01 + RN01: toda conta nova é PARTICIPANTE e o email é único. */
    public Usuario cadastrar(CadastroForm form) {
        String email = form.getEmail().trim().toLowerCase();
        if (usuarios.existsByEmailIgnoreCase(email)) {
            throw new RegraNegocioException("email", "Já existe uma conta cadastrada com este email.");
        }
        Usuario u = new Usuario(form.getNome().trim(), email, encoder.encode(form.getSenha()));
        u.getPerfis().add(perfil(Perfil.PARTICIPANTE));
        return usuarios.save(u);
    }

    @Transactional(readOnly = true)
    public List<Usuario> listar() {
        return usuarios.findAllByOrderByNomeAsc();
    }

    /** RF04: concede o perfil de organizador. */
    public Usuario conceder(Long id) {
        Usuario u = buscar(id);
        validarAlteravel(u);
        u.getPerfis().add(perfil(Perfil.ORGANIZADOR));
        return u;
    }

    /** RF04: retira o perfil de organizador. */
    public Usuario retirar(Long id) {
        Usuario u = buscar(id);
        validarAlteravel(u);
        u.getPerfis().removeIf(p -> p.getNome().equals(Perfil.ORGANIZADOR));
        return u;
    }

    private void validarAlteravel(Usuario u) {
        if (u.temPerfil(Perfil.ADMIN)) {
            throw new RegraNegocioException("Não é possível alterar os perfis de um administrador.");
        }
    }

    private Usuario buscar(Long id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
    }

    private Perfil perfil(String nome) {
        return perfis.findByNome(nome)
                .orElseThrow(() -> new IllegalStateException("Perfil não cadastrado: " + nome));
    }
}
