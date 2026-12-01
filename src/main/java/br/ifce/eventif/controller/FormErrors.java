package br.ifce.eventif.controller;

import br.ifce.eventif.exception.RegraNegocioException;
import org.springframework.validation.BindingResult;

final class FormErrors {

    private FormErrors() {}

    /** Mostra a violação de regra de negócio no campo indicado, ou como erro geral do formulário. */
    static void rejeitar(BindingResult br, RegraNegocioException ex) {
        if (ex.getCampo() != null) {
            br.rejectValue(ex.getCampo(), "regra", ex.getMessage());
        } else {
            br.reject("regra", ex.getMessage());
        }
    }
}
