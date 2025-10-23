package com.verizon.nexus.mep.batch;

import com.verizon.nexus.mep.model.TeoMain;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.database.JdbcBatchItemWriter;
import org.springframework.batch.item.database.JdbcCursorItemReader;
import org.springframework.batch.item.database.builder.JdbcBatchItemWriterBuilder;
import org.springframework.batch.item.database.builder.JdbcCursorItemReaderBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.BeanPropertyRowMapper;

import javax.sql.DataSource;

@Configuration
public class TeoMainBatch {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;

    public TeoMainBatch(JobRepository jobRepository,
                              PlatformTransactionManager transactionManager) {
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
    }

    @Bean
    public JdbcCursorItemReader<TeoMain> teoMainReader(
            @Qualifier("primaryDataSource") DataSource primaryDataSource) {

        String sql = "SELECT TEO_NUM, PROJECTID, PRJCODE " +
                     "FROM VNADSPRD.CCP_TEO_MAIN";

        return new JdbcCursorItemReaderBuilder<TeoMain>()
                .name("teoMainReader")
                .dataSource(primaryDataSource)
                .sql(sql)
                .rowMapper(new BeanPropertyRowMapper<>(TeoMain.class))
                .build();
    }

    @Bean
    public ItemProcessor<TeoMain, TeoMain> teoMainProcessor() {
        return teo -> {
            System.out.println("Processing TEO: " + teo.getTeoNum());
            return teo;
        };
    }

    @Bean
    public JdbcBatchItemWriter<TeoMain> teoMainWriter(
            @Qualifier("secondaryDataSource") DataSource secondaryDataSource) {

        String sql = "INSERT INTO target_teo_main " +
                    "(teo_num, projectid, prjcode) " +
                    "VALUES (:teoNum, :projectId, :prjCode) " +
                    "ON CONFLICT (teo_num) DO UPDATE SET " +
                    "projectid = EXCLUDED.projectid, " +
                    "prjcode = EXCLUDED.prjcode";

        return new JdbcBatchItemWriterBuilder<TeoMain>()
                .dataSource(secondaryDataSource)
                .sql(sql)
                .beanMapped()
                .build();
    }

    @Bean
    public Step teoMainStep(ItemReader<TeoMain> teoMainReader,
                           ItemProcessor<TeoMain, TeoMain> teoMainProcessor,
                           ItemWriter<TeoMain> teoMainWriter) {

        return new StepBuilder("teoMainStep", jobRepository)
                .<TeoMain, TeoMain>chunk(100, transactionManager)
                .reader(teoMainReader)
                .processor(teoMainProcessor)
                .writer(teoMainWriter)
                .build();
    }

    @Bean
    public Job teoMainJob(Step teoMainStep) {
        return new JobBuilder("teoMainJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(teoMainStep)
                .build();
    }
}
