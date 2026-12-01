package br.ifce.eventif.controller;

import br.ifce.eventif.service.CertificadoPdfService;
import br.ifce.eventif.service.InscricaoService;
import java.security.Principal;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Telas do participante. O usuário sempre vem da sessão (Principal), nunca do formulário (RS06). */
@Controller
public class ParticipanteController {

    private final InscricaoService inscricoes;
    private final CertificadoPdfService pdf;

    public ParticipanteController(InscricaoService inscricoes, CertificadoPdfService pdf) {
        this.inscricoes = inscricoes;
        this.pdf = pdf;
    }

    /** RF11 */
    @PostMapping("/inscricoes/atividade/{atividadeId}")
    public String inscrever(@PathVariable Long atividadeId, @RequestParam Long eventoId,
                            @RequestParam(defaultValue = "false") boolean listaEspera,
                            Principal principal, RedirectAttributes ra) {
        var inscricao = inscricoes.inscrever(principal.getName(), atividadeId, listaEspera);
        ra.addFlashAttribute("sucesso", inscricao.isListaEspera()
                ? "Você entrou na lista de espera. Será promovido automaticamente se surgir uma vaga."
                : "Inscrição realizada com sucesso!");
        return "redirect:/eventos/" + eventoId;
    }

    /** RF12 */
    @PostMapping("/inscricoes/{id}/cancelar")
    public String cancelar(@PathVariable Long id, @RequestParam(required = false) Long eventoId,
                           Principal principal, RedirectAttributes ra) {
        inscricoes.cancelar(principal.getName(), id);
        ra.addFlashAttribute("sucesso", "Inscrição cancelada.");
        return eventoId != null ? "redirect:/eventos/" + eventoId : "redirect:/minhas-inscricoes";
    }

    /** RF13 */
    @GetMapping("/minhas-inscricoes")
    public String minhasInscricoes(Principal principal, Model model) {
        model.addAttribute("inscricoes", inscricoes.minhasInscricoes(principal.getName()));
        return "participante/minhas-inscricoes";
    }

    /** RF14 */
    @GetMapping("/certificados/{eventoId}")
    public String certificado(@PathVariable Long eventoId, Principal principal, Model model) {
        model.addAttribute("cert", inscricoes.certificado(principal.getName(), eventoId));
        return "participante/certificado";
    }

    /** EX03: o mesmo certificado em PDF (mesma regra RN07, aplicada no service). */
    @GetMapping("/certificados/{eventoId}/pdf")
    public ResponseEntity<byte[]> certificadoPdf(@PathVariable Long eventoId, Principal principal) {
        byte[] bytes = pdf.gerar(inscricoes.certificado(principal.getName(), eventoId));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("certificado-evento-" + eventoId + ".pdf").build().toString())
                .body(bytes);
    }
}
