package br.ifce.eventif.controller;

import br.ifce.eventif.dto.CadastroForm;
import br.ifce.eventif.exception.RegraNegocioException;
import br.ifce.eventif.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final UsuarioService usuarios;

    public AuthController(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    /** RF02 */
    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }

    /** RF01 */
    @GetMapping("/cadastro")
    public String cadastro(Model model) {
        model.addAttribute("form", new CadastroForm());
        return "auth/cadastro";
    }

    @PostMapping("/cadastro")
    public String cadastrar(@Valid @ModelAttribute("form") CadastroForm form, BindingResult br,
                            RedirectAttributes ra) {
        if (br.hasErrors()) {
            return "auth/cadastro";
        }
        try {
            usuarios.cadastrar(form);
        } catch (RegraNegocioException ex) {
            FormErrors.rejeitar(br, ex);
            return "auth/cadastro";
        }
        ra.addFlashAttribute("sucesso", "Conta criada com sucesso. Faça login para continuar.");
        return "redirect:/login";
    }
}
