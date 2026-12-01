package br.ifce.eventif.controller;

import br.ifce.eventif.service.CategoriaService;
import br.ifce.eventif.service.EventoService;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class HomeController {

    private final EventoService eventos;
    private final CategoriaService categorias;

    public HomeController(EventoService eventos, CategoriaService categorias) {
        this.eventos = eventos;
        this.categorias = categorias;
    }

    /** RF09 */
    @GetMapping("/")
    public String index(@RequestParam(required = false) Long categoria,
                        @RequestParam(defaultValue = "0") int pagina, Model model) {
        model.addAttribute("eventos", eventos.listarPublicados(categoria, pagina));
        model.addAttribute("categorias", categorias.listar());
        model.addAttribute("categoriaId", categoria);
        return "eventos/lista";
    }

    /** RF10 */
    @GetMapping("/eventos/{id}")
    public String detalhe(@PathVariable Long id, Principal principal, Model model) {
        model.addAttribute("detalhe", eventos.detalhes(id, principal == null ? null : principal.getName()));
        return "eventos/detalhe";
    }
}
