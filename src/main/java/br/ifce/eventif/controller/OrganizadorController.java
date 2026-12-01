package br.ifce.eventif.controller;

import br.ifce.eventif.dto.AtividadeForm;
import br.ifce.eventif.dto.EventoForm;
import br.ifce.eventif.exception.RegraNegocioException;
import br.ifce.eventif.model.Atividade;
import br.ifce.eventif.model.Evento;
import br.ifce.eventif.model.TipoAtividade;
import br.ifce.eventif.service.AtividadeService;
import br.ifce.eventif.service.CategoriaService;
import br.ifce.eventif.service.EventoService;
import br.ifce.eventif.service.InscricaoService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.HashSet;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Telas do organizador. Toda checagem de dono acontece nos services (RS05). */
@Controller
@RequestMapping("/organizador")
public class OrganizadorController {

    private final EventoService eventos;
    private final AtividadeService atividades;
    private final InscricaoService inscricoes;
    private final CategoriaService categorias;

    public OrganizadorController(EventoService eventos, AtividadeService atividades,
                                 InscricaoService inscricoes, CategoriaService categorias) {
        this.eventos = eventos;
        this.atividades = atividades;
        this.inscricoes = inscricoes;
        this.categorias = categorias;
    }

    @ModelAttribute("tipos")
    public TipoAtividade[] tipos() {
        return TipoAtividade.values();
    }

    @GetMapping({"", "/"})
    public String raiz() {
        return "redirect:/organizador/eventos";
    }

    // ---------- eventos (RF05, RF06) ----------

    @GetMapping("/eventos")
    public String meusEventos(Principal principal, Model model) {
        model.addAttribute("eventos", eventos.listarDoOrganizador(principal.getName()));
        return "organizador/eventos";
    }

    @GetMapping("/eventos/novo")
    public String novoEvento(Model model) {
        model.addAttribute("form", new EventoForm());
        return formEvento(model, null);
    }

    @PostMapping("/eventos")
    public String criarEvento(@Valid @ModelAttribute("form") EventoForm form, BindingResult br,
                              Principal principal, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            return formEvento(model, null);
        }
        try {
            eventos.criar(form, principal.getName());
        } catch (RegraNegocioException ex) {
            FormErrors.rejeitar(br, ex);
            return formEvento(model, null);
        }
        ra.addFlashAttribute("sucesso", "Evento criado como rascunho. Cadastre as atividades e publique-o.");
        return "redirect:/organizador/eventos";
    }

    @GetMapping("/eventos/{id}/editar")
    public String editarEvento(@PathVariable Long id, Principal principal, Model model) {
        Evento e = eventos.buscarDoOrganizador(id, principal.getName());
        model.addAttribute("form", eventos.paraForm(e));
        return formEvento(model, id);
    }

    @PostMapping("/eventos/{id}")
    public String atualizarEvento(@PathVariable Long id, @Valid @ModelAttribute("form") EventoForm form,
                                  BindingResult br, Principal principal, Model model, RedirectAttributes ra) {
        eventos.buscarDoOrganizador(id, principal.getName()); // 403 antes de qualquer validação
        if (br.hasErrors()) {
            return formEvento(model, id);
        }
        try {
            eventos.atualizar(id, form, principal.getName());
        } catch (RegraNegocioException ex) {
            FormErrors.rejeitar(br, ex);
            return formEvento(model, id);
        }
        ra.addFlashAttribute("sucesso", "Evento atualizado.");
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/eventos/{id}/publicar")
    public String publicar(@PathVariable Long id, Principal principal, RedirectAttributes ra) {
        eventos.publicar(id, principal.getName());
        ra.addFlashAttribute("sucesso", "Evento publicado. Agora ele aparece na página inicial.");
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/eventos/{id}/encerrar")
    public String encerrar(@PathVariable Long id, Principal principal, RedirectAttributes ra) {
        eventos.encerrar(id, principal.getName());
        ra.addFlashAttribute("sucesso", "Evento encerrado. Os certificados já podem ser emitidos.");
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/eventos/{id}/excluir")
    public String excluirEvento(@PathVariable Long id, Principal principal, RedirectAttributes ra) {
        eventos.excluir(id, principal.getName());
        ra.addFlashAttribute("sucesso", "Evento excluído.");
        return "redirect:/organizador/eventos";
    }

    private String formEvento(Model model, Long id) {
        model.addAttribute("categorias", categorias.listar());
        model.addAttribute("eventoId", id);
        return "organizador/evento-form";
    }

    // ---------- atividades (RF07) ----------

    @GetMapping("/eventos/{eventoId}/atividades")
    public String atividades(@PathVariable Long eventoId, Principal principal, Model model) {
        model.addAttribute("form", new AtividadeForm());
        return paginaAtividades(model, eventos.buscarDoOrganizador(eventoId, principal.getName()), null, principal);
    }

    @PostMapping("/eventos/{eventoId}/atividades")
    public String criarAtividade(@PathVariable Long eventoId, @Valid @ModelAttribute("form") AtividadeForm form,
                                 BindingResult br, Principal principal, Model model, RedirectAttributes ra) {
        Evento evento = eventos.buscarDoOrganizador(eventoId, principal.getName());
        if (br.hasErrors()) {
            return paginaAtividades(model, evento, null, principal);
        }
        try {
            atividades.criar(eventoId, form, principal.getName());
        } catch (RegraNegocioException ex) {
            FormErrors.rejeitar(br, ex);
            return paginaAtividades(model, evento, null, principal);
        }
        ra.addFlashAttribute("sucesso", "Atividade cadastrada.");
        return "redirect:/organizador/eventos/" + eventoId + "/atividades";
    }

    @GetMapping("/atividades/{id}/editar")
    public String editarAtividade(@PathVariable Long id, Principal principal, Model model) {
        Atividade a = atividades.buscarDoOrganizador(id, principal.getName());
        model.addAttribute("form", atividades.paraForm(a));
        return paginaAtividades(model, a.getEvento(), id, principal);
    }

    @PostMapping("/atividades/{id}")
    public String atualizarAtividade(@PathVariable Long id, @Valid @ModelAttribute("form") AtividadeForm form,
                                     BindingResult br, Principal principal, Model model, RedirectAttributes ra) {
        Atividade a = atividades.buscarDoOrganizador(id, principal.getName());
        if (br.hasErrors()) {
            return paginaAtividades(model, a.getEvento(), id, principal);
        }
        try {
            atividades.atualizar(id, form, principal.getName());
        } catch (RegraNegocioException ex) {
            FormErrors.rejeitar(br, ex);
            return paginaAtividades(model, a.getEvento(), id, principal);
        }
        ra.addFlashAttribute("sucesso", "Atividade atualizada.");
        return "redirect:/organizador/eventos/" + a.getEvento().getId() + "/atividades";
    }

    @PostMapping("/atividades/{id}/excluir")
    public String excluirAtividade(@PathVariable Long id, Principal principal, RedirectAttributes ra) {
        Long eventoId = atividades.buscarDoOrganizador(id, principal.getName()).getEvento().getId();
        atividades.excluir(id, principal.getName());
        ra.addFlashAttribute("sucesso", "Atividade excluída.");
        return "redirect:/organizador/eventos/" + eventoId + "/atividades";
    }

    private String paginaAtividades(Model model, Evento evento, Long atividadeId, Principal principal) {
        model.addAttribute("evento", evento);
        model.addAttribute("atividades", atividades.listar(evento.getId(), principal.getName()));
        model.addAttribute("atividadeId", atividadeId);
        return "organizador/atividades";
    }

    // ---------- inscritos e presença (RF08) ----------

    @GetMapping("/atividades/{id}/inscritos")
    public String inscritos(@PathVariable Long id, Principal principal, Model model) {
        model.addAttribute("atividade", atividades.buscarDoOrganizador(id, principal.getName()));
        model.addAttribute("inscritos", inscricoes.inscritos(id, principal.getName()));
        return "organizador/inscritos";
    }

    @PostMapping("/atividades/{id}/presenca")
    public String registrarPresenca(@PathVariable Long id,
                                    @RequestParam(name = "presentes", required = false) List<Long> presentes,
                                    Principal principal, RedirectAttributes ra) {
        int total = inscricoes.registrarPresenca(id, new HashSet<>(presentes == null ? List.of() : presentes),
                principal.getName());
        ra.addFlashAttribute("sucesso", "Presença registrada: " + total + " participante(s) presente(s).");
        return "redirect:/organizador/atividades/" + id + "/inscritos";
    }
}
