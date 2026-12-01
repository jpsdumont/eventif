package br.ifce.eventif.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ifce.eventif.dto.CadastroForm;
import br.ifce.eventif.exception.RegraNegocioException;
import br.ifce.eventif.model.Perfil;
import br.ifce.eventif.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class UsuarioServiceTest extends BaseServiceTest {

    @Autowired UsuarioService service;

    private CadastroForm form(String email) {
        CadastroForm f = new CadastroForm();
        f.setNome("Maria");
        f.setEmail(email);
        f.setSenha("segredo123");
        return f;
    }

    @Test
    void RF01_contaNovaRecebeParticipanteESenhaBCrypt() {
        Usuario u = service.cadastrar(form("maria@teste.com"));
        assertThat(u.temPerfil(Perfil.PARTICIPANTE)).isTrue();
        assertThat(u.getSenha()).isNotEqualTo("segredo123").startsWith("$2");
        assertThat(encoder.matches("segredo123", u.getSenha())).isTrue();
    }

    @Test
    void RN01_emailDuplicadoERejeitado_mesmoComCaixaDiferente() {
        service.cadastrar(form("maria@teste.com"));
        assertThatThrownBy(() -> service.cadastrar(form("MARIA@teste.com")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Já existe uma conta");
    }

    @Test
    void RF04_concedeERetiraPerfilOrganizador() {
        Usuario u = service.cadastrar(form("maria@teste.com"));
        assertThat(service.conceder(u.getId()).temPerfil(Perfil.ORGANIZADOR)).isTrue();
        assertThat(service.retirar(u.getId()).temPerfil(Perfil.ORGANIZADOR)).isFalse();
    }
}
