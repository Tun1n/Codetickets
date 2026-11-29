package br.com.alura.codetickets.service.strategy;

import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class VipTaxaAdmStrategy implements TaxaAdmStrategy {
    @Override
    public Set<String> tiposIngresso() {
        return Set.of("vip");
    }

    @Override
    public double taxa() {
        return 130.0;
    }
}
