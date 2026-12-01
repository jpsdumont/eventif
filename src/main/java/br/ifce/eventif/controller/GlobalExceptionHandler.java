package br.ifce.eventif.controller;

import br.ifce.eventif.exception.RegraNegocioException;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Rede de segurança: regra violada fora de um formulário vira mensagem de erro (RI03). */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RegraNegocioException.class)
    public String regraNegocio(RegraNegocioException ex, HttpServletRequest request, RedirectAttributes ra) {
        ra.addFlashAttribute("erro", ex.getMessage());
        return "redirect:" + destino(request);
    }

    private String destino(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer != null) {
            try {
                URI uri = URI.create(referer);
                if (request.getServerName().equals(uri.getHost())) {
                    return uri.getRawPath() + (uri.getRawQuery() != null ? "?" + uri.getRawQuery() : "");
                }
            } catch (IllegalArgumentException ignored) {
                // cai no padrão
            }
        }
        return "/";
    }
}
