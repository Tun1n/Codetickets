package br.com.alura.codetickets.service;

import br.com.alura.codetickets.service.strategy.CamaroteTaxaAdmStrategy;
import br.com.alura.codetickets.service.strategy.PadraoTaxaAdmStrategy;
import br.com.alura.codetickets.service.strategy.TaxaAdmStrategyResolver;
import br.com.alura.codetickets.service.strategy.VipTaxaAdmStrategy;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaxaAdmStrategyResolverTest {
    private final TaxaAdmStrategyResolver resolver = new TaxaAdmStrategyResolver(List.of(
            new VipTaxaAdmStrategy(),
            new CamaroteTaxaAdmStrategy(),
            new PadraoTaxaAdmStrategy()));

    @Test
    void deveResolverEstrategiaIgnorandoCaixa() {
        assertTrue(resolver.contem("VIP"));
        assertEquals(130.0, resolver.resolver("vip").orElseThrow().taxa());
        assertEquals(80.0, resolver.resolver("Camarote").orElseThrow().taxa());
        assertEquals(50.0, resolver.resolver("PISTA PREMIUM").orElseThrow().taxa());
    }

    @Test
    void deveRetornarVazioParaTipoDesconhecidoOuNulo() {
        assertTrue(resolver.resolver("sorteado").isEmpty());
        assertTrue(resolver.resolver(null).isEmpty());
    }
}
