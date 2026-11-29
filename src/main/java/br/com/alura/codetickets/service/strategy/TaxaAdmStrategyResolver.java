package br.com.alura.codetickets.service.strategy;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Component
public class TaxaAdmStrategyResolver {
    private final Map<String, TaxaAdmStrategy> strategies;

    public TaxaAdmStrategyResolver(List<TaxaAdmStrategy> strategies) {
        Map<String, TaxaAdmStrategy> mapa = new HashMap<>();
        for (TaxaAdmStrategy strategy : strategies) {
            strategy.tiposIngresso().forEach(tipo -> mapa.put(tipo, strategy));
        }
        this.strategies = Map.copyOf(mapa);
    }

    public Optional<TaxaAdmStrategy> resolver(String tipoIngresso) {
        if (tipoIngresso == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(strategies.get(tipoIngresso.toLowerCase(Locale.ROOT)));
    }

    public boolean contem(String tipoIngresso) {
        return resolver(tipoIngresso).isPresent();
    }
}
