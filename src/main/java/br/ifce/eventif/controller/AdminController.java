package br.ifce.eventif.controller;

import br.ifce.eventif.dto.CategoriaForm;
import br.ifce.eventif.exception.RegraNegocioException;
import br.ifce.eventif.model.Categoria;
import br.ifce.eventif.service.CategoriaService;
import br.ifce.eventif.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final CategoriaService categorias;
    private final UsuarioService usuarios;

    public AdminController(CategoriaService categorias, UsuarioService usuarios) {
        this.categorias = categorias;
        this.usuarios = usuarios;
    }

    @GetMapping({"", "/"})
    public String raiz() {
        return "redirect:/admin/categorias";
    }

    // ---------- categorias (RF03) ----------

    @GetMapping("/categorias")
    public String listarCategorias(Model model) {
        model.addAttribute("form", new CategoriaForm());
        return paginaCategorias(model, null);
    }

    @PostMapping("/categorias")
    public String criarCategoria(@Valid @ModelAttribute("form") CategoriaForm form, BindingResult br,
                                 Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            return paginaCategorias(model, null);
        }
        try {
            categorias.criar(form);
        } catch (RegraNegocioException ex) {
            FormErrors.rejeitar(br, ex);
            return paginaCategorias(model, null);
        }
        ra.addFlashAttribute("sucesso", "Categoria criada.");
        return "redirect:/admin/categorias";
    }

    @GetMapping("/categorias/{id}/editar")
    public String editarCategoria(@PathVariable Long id, Model model) {
        Categoria c = categorias.buscar(id);
        CategoriaForm form = new CategoriaForm();
        form.setNome(c.getNome());
        model.addAttribute("form", form);
        return paginaCategorias(model, id);
    }

    @PostMapping("/categorias/{id}")
    public String atualizarCategoria(@PathVariable Long id, @Valid @ModelAttribute("form") CategoriaForm form,
                                     BindingResult br, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            return paginaCategorias(model, id);
        }
        try {
            categorias.atualizar(id, form);
        } catch (RegraNegocioException ex) {
            FormErrors.rejeitar(br, ex);
            return paginaCategorias(model, id);
        }
        ra.addFlashAttribute("sucesso", "Categoria atualizada.");
        return "redirect:/admin/categorias";
    }

    @PostMapping("/categorias/{id}/excluir")
    public String excluirCategoria(@PathVariable Long id, RedirectAttributes ra) {
        categorias.excluir(id);
        ra.addFlashAttribute("sucesso", "Categoria excluída.");
        return "redirect:/admin/categorias";
    }

    private String paginaCategorias(Model model, Long categoriaId) {
        model.addAttribute("categorias", categorias.listar());
        model.addAttribute("categoriaId", categoriaId);
        return "admin/categorias";
    }

    // ---------- usuários (RF04) ----------

    @GetMapping("/usuarios")
    public String listarUsuarios(Model model) {
        model.addAttribute("usuarios", usuarios.listar());
        return "admin/usuarios";
    }

    @PostMapping("/usuarios/{id}/conceder")
    public String conceder(@PathVariable Long id, RedirectAttributes ra) {
        var u = usuarios.conceder(id);
        ra.addFlashAttribute("sucesso", u.getNome() + " agora é organizador.");
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/usuarios/{id}/retirar")
    public String retirar(@PathVariable Long id, RedirectAttributes ra) {
        var u = usuarios.retirar(id);
        ra.addFlashAttribute("sucesso", "Perfil de organizador retirado de " + u.getNome() + ".");
        return "redirect:/admin/usuarios";
    }
}
