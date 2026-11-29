package br.com.alura.codetickets.service.strategy;

import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class CamaroteTaxaAdmStrategy implements TaxaAdmStrategy {
    @Override
    public Set<String> tiposIngresso() {
        return Set.of("camarote");
    }

    @Override
    public double taxa() {
        return 80.0;
    }
}
