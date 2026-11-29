package br.com.alura.codetickets.service.strategy;

import java.util.Set;

public interface TaxaAdmStrategy {
    Set<String> tiposIngresso();

    double taxa();
}
