package br.com.alura.codetickets.service.strategy;

import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class PadraoTaxaAdmStrategy implements TaxaAdmStrategy {
    @Override
    public Set<String> tiposIngresso() {
        return Set.of("pista", "pista premium", "arquibancada");
    }

    @Override
    public double taxa() {
        return 50.0;
    }
}
