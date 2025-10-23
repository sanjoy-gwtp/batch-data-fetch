package com.verizon.nexus.mep.batch;

import com.verizon.nexus.mep.model.VsapEkpo;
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
public class VsapEkpoBatch {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;

    public VsapEkpoBatch(JobRepository jobRepository,
                               PlatformTransactionManager transactionManager) {
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
    }

    @Bean
    public JdbcCursorItemReader<VsapEkpo> vsapEkpoReader(
            @Qualifier("primaryDataSource") DataSource primaryDataSource) {

        String sql = "SELECT EBELN FROM GSAMDSPRD.VSAP_EKPO";

        return new JdbcCursorItemReaderBuilder<VsapEkpo>()
                .name("vsapEkpoReader")
                .dataSource(primaryDataSource)
                .sql(sql)
                .rowMapper(new BeanPropertyRowMapper<>(VsapEkpo.class))
                .build();
    }

    @Bean
    public ItemProcessor<VsapEkpo, VsapEkpo> vsapEkpoProcessor() {
        return ekpo -> {
            System.out.println("Processing VSAP_EKPO: " + ekpo.getEbeln());
            return ekpo;
        };
    }

    @Bean
    public JdbcBatchItemWriter<VsapEkpo> vsapEkpoWriter(
            @Qualifier("secondaryDataSource") DataSource secondaryDataSource) {

        String sql = "INSERT INTO target_vsap_ekpo (ebeln) VALUES (:ebeln) " +
                    "ON CONFLICT (ebeln) DO NOTHING";

        return new JdbcBatchItemWriterBuilder<VsapEkpo>()
                .dataSource(secondaryDataSource)
                .sql(sql)
                .beanMapped()
                .build();
    }

    @Bean
    public Step vsapEkpoStep(ItemReader<VsapEkpo> vsapEkpoReader,
                            ItemProcessor<VsapEkpo, VsapEkpo> vsapEkpoProcessor,
                            ItemWriter<VsapEkpo> vsapEkpoWriter) {

        return new StepBuilder("vsapEkpoStep", jobRepository)
                .<VsapEkpo, VsapEkpo>chunk(100, transactionManager)
                .reader(vsapEkpoReader)
                .processor(vsapEkpoProcessor)
                .writer(vsapEkpoWriter)
                .build();
    }

    @Bean
    public Job vsapEkpoJob(Step vsapEkpoStep) {
        return new JobBuilder("vsapEkpoJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(vsapEkpoStep)
                .build();
    }
}
