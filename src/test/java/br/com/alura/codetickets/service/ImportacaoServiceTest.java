package br.com.alura.codetickets.service;

import br.com.alura.codetickets.models.Importacao;
import br.com.alura.codetickets.repository.ImportacaoRepository;
import br.com.alura.codetickets.service.strategy.CamaroteTaxaAdmStrategy;
import br.com.alura.codetickets.service.strategy.PadraoTaxaAdmStrategy;
import br.com.alura.codetickets.service.strategy.TaxaAdmStrategyResolver;
import br.com.alura.codetickets.service.strategy.VipTaxaAdmStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImportacaoServiceTest {
    @Mock
    private ImportacaoRepository repository;

    private ImportacaoService service;

    @BeforeEach
    void setUp() {
        TaxaAdmStrategyResolver resolver = new TaxaAdmStrategyResolver(List.of(
                new VipTaxaAdmStrategy(),
                new CamaroteTaxaAdmStrategy(),
                new PadraoTaxaAdmStrategy()));
        service = new ImportacaoService(repository, resolver);
    }

    @Test
    void deveValidarRegistroCorretoECalcularTaxas() {
        Importacao item = novaImportacao("123.456.789-00", "VIP", 450.90);

        assertTrue(service.validar(item).isEmpty());
        assertEquals(130.0, service.calcularTaxaAdm("VIP"));
        assertEquals(80.0, service.calcularTaxaAdm("camarote"));
        assertEquals(50.0, service.calcularTaxaAdm("Pista Premium"));
        assertEquals(50.0, service.calcularTaxaAdm("pista"));
        assertEquals(50.0, service.calcularTaxaAdm("arquibancada"));
        assertNull(service.calcularTaxaAdm("Sorteado"));
        assertNull(service.calcularTaxaAdm(null));
    }

    @Test
    void deveRejeitarDadosInvalidos() {
        Importacao item = novaImportacao("123", "Sorteado", -10.0);
        item.setCliente("");
        item.setEvento("");
        item.setDataNascimento(LocalDate.now().plusDays(1));
        item.setDataEvento(LocalDate.of(1800, 1, 1));
        item.setHoraImportacao(null);

        List<String> erros = service.validar(item);

        assertTrue(erros.contains("CPF inválido"));
        assertTrue(erros.contains("Cliente obrigatório"));
        assertTrue(erros.contains("Evento obrigatório"));
        assertTrue(erros.contains("Tipo de ingresso inválido"));
        assertTrue(erros.contains("Valor do ingresso inválido"));
        assertTrue(erros.contains("Hora de importação obrigatória"));
        assertTrue(erros.stream().anyMatch(erro -> erro.contains("Data de nascimento")));
        assertTrue(erros.stream().anyMatch(erro -> erro.contains("Data do evento")));
    }

    @Test
    void deveDetectarDuplicidadeNoBanco() {
        when(repository.existsByCpfAndEventoAndDataEventoAndTipoIngressoIgnoreCase(
                anyString(), anyString(), any(LocalDate.class), anyString())).thenReturn(true);

        assertTrue(service.isDuplicado(novaImportacao("123.456.789-00", "VIP", 100.0), new HashSet<>()));
    }

    @Test
    void deveDetectarDuplicidadeNoLoteSemConsultarBancoNovamente() {
        Importacao item = novaImportacao("123.456.789-00", "VIP", 100.0);
        Set<String> chaves = new HashSet<>();

        assertFalse(service.isDuplicado(item, chaves));
        assertTrue(service.isDuplicado(item, chaves));
        verify(repository).existsByCpfAndEventoAndDataEventoAndTipoIngressoIgnoreCase(
                anyString(), anyString(), any(LocalDate.class), anyString());
    }

    @Test
    void deveSalvarApenasRegistrosNaoDuplicados() {
        when(repository.existsByCpfAndEventoAndDataEventoAndTipoIngressoIgnoreCase(
                anyString(), anyString(), any(LocalDate.class), anyString())).thenReturn(false);
        when(repository.saveAll(anyList())).thenAnswer(invocacao -> invocacao.getArgument(0));

        Importacao primeiro = novaImportacao("123.456.789-00", "VIP", 100.0);
        Importacao segundo = novaImportacao("123.456.789-00", "VIP", 100.0);

        assertEquals(1, service.salvarValidos(List.of(primeiro, segundo)));
        verify(repository).saveAll(anyList());
    }

    private Importacao novaImportacao(String cpf, String tipoIngresso, double valor) {
        Importacao item = new Importacao();
        item.setCpf(cpf);
        item.setCliente("João Silva");
        item.setDataNascimento(LocalDate.of(1985, 4, 23));
        item.setEvento("Roberto Carlos");
        item.setDataEvento(LocalDate.of(2026, 12, 15));
        item.setTipoIngresso(tipoIngresso);
        item.setValorIngresso(valor);
        item.setHoraImportacao(LocalDateTime.now());
        return item;
    }
}
