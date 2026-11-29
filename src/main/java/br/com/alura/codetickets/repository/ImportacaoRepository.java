package br.com.alura.codetickets.repository;

import br.com.alura.codetickets.models.Importacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;

public interface ImportacaoRepository extends JpaRepository<Importacao, Long> {
    boolean existsByCpfAndEventoAndDataEventoAndTipoIngressoIgnoreCase(
            String cpf, String evento, LocalDate dataEvento, String tipoIngresso);
}
