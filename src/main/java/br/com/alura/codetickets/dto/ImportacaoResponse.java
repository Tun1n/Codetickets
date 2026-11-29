package br.com.alura.codetickets.dto;

import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.step.StepExecution;

import java.time.LocalDateTime;

public record ImportacaoResponse(long executionId,
                                 String jobName,
                                 String status,
                                 String requestId,
                                 LocalDateTime inicio,
                                 LocalDateTime fim,
                                 long lidos,
                                 long gravados,
                                 long filtrados) {
    public static ImportacaoResponse de(JobExecution execucao) {
        long lidos = 0;
        long gravados = 0;
        long filtrados = 0;
        for (StepExecution step : execucao.getStepExecutions()) {
            lidos += step.getReadCount();
            gravados += step.getWriteCount();
            filtrados += step.getFilterCount();
        }
        return new ImportacaoResponse(
                execucao.getId(),
                execucao.getJobInstance().getJobName(),
                execucao.getStatus().name(),
                execucao.getJobParameters().getString("requestId"),
                execucao.getStartTime(),
                execucao.getEndTime(),
                lidos,
                gravados,
                filtrados);
    }
}
