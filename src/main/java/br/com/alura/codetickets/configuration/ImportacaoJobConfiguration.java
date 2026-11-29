package br.com.alura.codetickets.configuration;

import br.com.alura.codetickets.models.Importacao;
import br.com.alura.codetickets.models.ImportacaoProcessor;
import br.com.alura.codetickets.service.ImportacaoService;
import br.com.alura.codetickets.utils.ImportacaoMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.job.parameters.DefaultJobParametersValidator;
import org.springframework.batch.core.listener.StepExecutionListener;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.batch.infrastructure.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.transaction.PlatformTransactionManager;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

@Configuration
public class ImportacaoJobConfiguration {
    private static final Logger logger = LoggerFactory.getLogger(ImportacaoJobConfiguration.class);
    int QUANTIDADE_ITENS_PROCESSA_POR_TRANSACTION = 200; // Chunk Size
    String CAMINHO_ARQUIVO = "files/"; // Caminho onde ficam os arquivos a serem lidos

    @Bean
    public Job takeJob(Step passoInicial, JobRepository jobRepository){
        return new JobBuilder("geracao-tickets", jobRepository)
                .validator(new DefaultJobParametersValidator(new String[]{"requestId"}, new String[]{}))
                .start(passoInicial)
                .next(moverArquivosStep(jobRepository))
                .build();
    }
    @Bean
    public Step passoInicial(ItemReader<Importacao> reader,
                             ItemWriter<Importacao> writer,
                             ImportacaoProcessor processor,
                             JobRepository jobRepository,
                             PlatformTransactionManager transactionManager){
        return new StepBuilder("passo-inicial", jobRepository)
                .<Importacao, Importacao>chunk(QUANTIDADE_ITENS_PROCESSA_POR_TRANSACTION)
                .transactionManager(transactionManager)
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .listener(importacaoStepListener())
                .build();
    }

    @Bean
    public ItemReader<Importacao> getItemReader(){
        return new FlatFileItemReaderBuilder<Importacao>()
                .name("leitura-csv") // Nome da instância do Reader
                .resource(new FileSystemResource(CAMINHO_ARQUIVO + "dados.csv")) // Diz o caminho do arquivo para o reader
                .strict(false)
                .linesToSkip(1)
                .comments("--") // Caso encontre uma linha do arquivos com -- , irá ser ignorado pois se trata como comentári
                .delimited() // Indica que o arquivo possui um delimitador
                .delimiter(";") // Indica o delimitador

                // Indica as colunas e a ordem a ser lida no arquivos (deve ser o mesmo nome da classe de referência, no caso Importacao)
                .names("cpf", "cliente", "dataNascimento", "evento",
                        "dataEvento", "tipoIngresso", "valorIngresso")
                .fieldSetMapper(new ImportacaoMapper())
                .build();
    }

    @Bean
    public ItemWriter<Importacao> getItemWriter(ImportacaoService importacaoService){
        return itens -> importacaoService.salvarValidos(itens.getItems());
    }

    @Bean
    public ImportacaoProcessor getProcessor(ImportacaoService importacaoService){
        return new ImportacaoProcessor(importacaoService);
    }

    @Bean
    public StepExecutionListener importacaoStepListener(){
        return new StepExecutionListener() {
            @Override
            public ExitStatus afterStep(StepExecution stepExecution) {
                logger.info("Importação: lidos={}, gravados={}, filtrados={}, status={}",
                        stepExecution.getReadCount(), stepExecution.getWriteCount(),
                        stepExecution.getFilterCount(), stepExecution.getStatus());
                return null;
            }
        };
    }

    @Bean
    public Tasklet moverArquivosTasklet() {
        return (contribution, chunkContext) -> {
            File pastaOrigem = new File(CAMINHO_ARQUIVO);
            File pastaDestino = new File("imported-files");

            if (!pastaDestino.exists()) {
                pastaDestino.mkdirs();
            }

            File[] arquivos = pastaOrigem.listFiles((dir, name) -> name.endsWith(".csv"));

            if (arquivos != null) {
                for (File arquivo : arquivos) {
                    File arquivoDestino = new File(pastaDestino, arquivo.getName());
                    Files.move(arquivo.toPath(), arquivoDestino.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    System.out.println("Arquivo movido: " + arquivo.getName());
                }
            }
            return RepeatStatus.FINISHED;
        };
    }

    @Bean
    public Step moverArquivosStep(JobRepository jobRepository){
        return new StepBuilder("mover-arquivo", jobRepository)
                .tasklet(moverArquivosTasklet())
                .build();
    }
}
