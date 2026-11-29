package br.com.alura.codetickets.controller;

import br.com.alura.codetickets.dto.ImportacaoResponse;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.InvalidJobParametersException;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobExecutionAlreadyRunningException;
import org.springframework.batch.core.launch.JobInstanceAlreadyCompleteException;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.launch.JobRestartException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class ImportacaoController {
    @Autowired
    private JobOperator jobOperator;

    @Autowired
    private Job job;

    @GetMapping("/importar-arquivo")
    public ResponseEntity<?> importarArquivo(@RequestParam(name = "requestId", required = false) String requestId)
            throws JobInstanceAlreadyCompleteException, InvalidJobParametersException, JobExecutionAlreadyRunningException, JobRestartException {
        String identificador = requestId == null || requestId.isBlank()
                ? UUID.randomUUID().toString()
                : requestId.trim();
        try {
            UUID.fromString(identificador);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("requestId inválido: informe um UUID");
        }

        JobParameters jobParameters = new JobParametersBuilder()
                .addString("requestId", identificador)
                .toJobParameters();
        JobExecution execucao = jobOperator.start(job, jobParameters);
        return ResponseEntity.ok(ImportacaoResponse.de(execucao));
    }
}
