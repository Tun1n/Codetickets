package br.com.alura.codetickets.utils;

import br.com.alura.codetickets.models.Importacao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.infrastructure.item.file.mapping.FieldSetMapper;
import org.springframework.batch.infrastructure.item.file.transform.FieldSet;
import org.springframework.validation.BindException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class ImportacaoMapper implements FieldSetMapper<Importacao> {
    private static final Logger logger = LoggerFactory.getLogger(ImportacaoMapper.class);
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public Importacao mapFieldSet(FieldSet fieldSet) throws BindException {
        Importacao importacao = new Importacao();

        importacao.setCpf(fieldSet.readString("cpf"));
        importacao.setCliente(fieldSet.readString("cliente"));
        importacao.setDataNascimento(parseData(fieldSet.readString("dataNascimento"), "dataNascimento"));
        importacao.setEvento(fieldSet.readString("evento"));
        importacao.setDataEvento(parseData(fieldSet.readString("dataEvento"), "dataEvento"));
        importacao.setTipoIngresso(fieldSet.readString("tipoIngresso"));
        importacao.setValorIngresso(parseValor(fieldSet.readString("valorIngresso"), "valorIngresso"));
        importacao.setHoraImportacao(LocalDateTime.now());

        return importacao;
    }

    private LocalDate parseData(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(valor.trim(), dateFormatter);
        } catch (DateTimeParseException e) {
            logger.warn("Data inválida no campo {}: {}", campo, valor);
            return null;
        }
    }

    private Double parseValor(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return Double.valueOf(valor.trim().replace(",", "."));
        } catch (NumberFormatException e) {
            logger.warn("Valor inválido no campo {}: {}", campo, valor);
            return null;
        }
    }
}
