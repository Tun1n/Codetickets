package br.com.alura.codetickets.service;

import br.com.alura.codetickets.models.Importacao;
import br.com.alura.codetickets.repository.ImportacaoRepository;
import br.com.alura.codetickets.service.strategy.TaxaAdmStrategy;
import br.com.alura.codetickets.service.strategy.TaxaAdmStrategyResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class ImportacaoService {
    private static final Logger logger = LoggerFactory.getLogger(ImportacaoService.class);
    private static final Pattern CPF_PATTERN = Pattern.compile("\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}");
    private static final LocalDate DATA_MINIMA_NASCIMENTO = LocalDate.of(1900, 1, 1);
    private static final LocalDate DATA_MINIMA_EVENTO = LocalDate.of(2000, 1, 1);
    private static final double VALOR_MAXIMO_INGRESSO = 100_000.0;

    private final ImportacaoRepository repository;
    private final TaxaAdmStrategyResolver taxaAdmStrategyResolver;

    public ImportacaoService(ImportacaoRepository repository, TaxaAdmStrategyResolver taxaAdmStrategyResolver) {
        this.repository = repository;
        this.taxaAdmStrategyResolver = taxaAdmStrategyResolver;
    }

    public void normalizar(Importacao item) {
        if (item == null) {
            return;
        }
        item.setCpf(item.getCpf() == null ? null : item.getCpf().trim());
        item.setCliente(item.getCliente() == null ? null : item.getCliente().trim());
        item.setEvento(item.getEvento() == null ? null : item.getEvento().trim());
        item.setTipoIngresso(item.getTipoIngresso() == null ? null : item.getTipoIngresso().trim());
        if (item.getCpf() != null) {
            item.setCpf(item.getCpf().replace(" ", ""));
        }
    }

    public List<String> validar(Importacao item) {
        List<String> erros = new ArrayList<>();
        if (item == null) {
            erros.add("Registro vazio");
            return erros;
        }

        if (item.getCpf() == null || !CPF_PATTERN.matcher(item.getCpf()).matches()) {
            erros.add("CPF inválido");
        }
        if (item.getCliente() == null || item.getCliente().isBlank()) {
            erros.add("Cliente obrigatório");
        } else if (item.getCliente().length() > 255) {
            erros.add("Cliente excede 255 caracteres");
        }
        validarData(erros, item.getDataNascimento(), "Data de nascimento", DATA_MINIMA_NASCIMENTO, LocalDate.now());
        if (item.getEvento() == null || item.getEvento().isBlank()) {
            erros.add("Evento obrigatório");
        } else if (item.getEvento().length() > 255) {
            erros.add("Evento excede 255 caracteres");
        }
        validarData(erros, item.getDataEvento(), "Data do evento", DATA_MINIMA_EVENTO, LocalDate.now().plusYears(10));
        if (item.getDataNascimento() != null && item.getDataEvento() != null
                && !item.getDataNascimento().isBefore(item.getDataEvento())) {
            erros.add("Data de nascimento posterior à data do evento");
        }
        if (!taxaAdmStrategyResolver.contem(item.getTipoIngresso())) {
            erros.add("Tipo de ingresso inválido");
        }
        Double valor = item.getValorIngresso();
        if (valor == null || Double.isNaN(valor) || Double.isInfinite(valor)
                || valor <= 0 || valor > VALOR_MAXIMO_INGRESSO) {
            erros.add("Valor do ingresso inválido");
        }
        if (item.getHoraImportacao() == null) {
            erros.add("Hora de importação obrigatória");
        }
        return erros;
    }

    public Double calcularTaxaAdm(String tipoIngresso) {
        return taxaAdmStrategyResolver.resolver(tipoIngresso)
                .map(TaxaAdmStrategy::taxa)
                .orElse(null);
    }

    public boolean isDuplicado(Importacao item, Set<String> chavesDoLote) {
        String chave = chaveDuplicidade(item);
        if (!chavesDoLote.add(chave)) {
            return true;
        }
        return repository.existsByCpfAndEventoAndDataEventoAndTipoIngressoIgnoreCase(
                item.getCpf(), item.getEvento(), item.getDataEvento(), item.getTipoIngresso());
    }

    @Transactional
    public int salvarValidos(List<? extends Importacao> itens) {
        Set<String> chavesDoLote = new HashSet<>();
        List<Importacao> paraSalvar = new ArrayList<>();
        for (Importacao item : itens) {
            if (isDuplicado(item, chavesDoLote)) {
                logger.warn("Duplicidade ignorada: cpf={} evento={} data={} tipo={}",
                        item.getCpf(), item.getEvento(), item.getDataEvento(), item.getTipoIngresso());
                continue;
            }
            paraSalvar.add(item);
        }
        return repository.saveAll(paraSalvar).size();
    }

    private String chaveDuplicidade(Importacao item) {
        return item.getCpf() + "|" + item.getEvento() + "|" + item.getDataEvento() + "|"
                + item.getTipoIngresso().toLowerCase(Locale.ROOT);
    }

    private void validarData(List<String> erros, LocalDate data, String nome, LocalDate minima, LocalDate maxima) {
        if (data == null) {
            erros.add(nome + " obrigatória");
            return;
        }
        if (data.isBefore(minima) || data.isAfter(maxima)) {
            erros.add(nome + " fora do intervalo permitido");
        }
    }
}
