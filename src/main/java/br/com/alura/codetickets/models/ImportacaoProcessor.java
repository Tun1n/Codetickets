package br.com.alura.codetickets.models;

import br.com.alura.codetickets.service.ImportacaoService;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.infrastructure.item.ItemProcessor;

import java.util.List;

public class ImportacaoProcessor implements ItemProcessor<Importacao, Importacao> {
    private static final Logger logger = LoggerFactory.getLogger(ImportacaoProcessor.class);

    private final ImportacaoService importacaoService;

    public ImportacaoProcessor(ImportacaoService importacaoService) {
        this.importacaoService = importacaoService;
    }

    @Override
    public @Nullable Importacao process(Importacao item) {
        importacaoService.normalizar(item);
        List<String> erros = importacaoService.validar(item);
        if (!erros.isEmpty()) {
            logger.warn("Registro rejeitado (cpf={}): {}", item == null ? null : item.getCpf(), String.join("; ", erros));
            return null;
        }
        item.setTaxaAdm(importacaoService.calcularTaxaAdm(item.getTipoIngresso()));
        return item;
    }
}
