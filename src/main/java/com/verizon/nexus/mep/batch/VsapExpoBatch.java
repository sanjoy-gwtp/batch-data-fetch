package com.verizon.nexus.mep.batch;

import com.verizon.nexus.mep.model.VsapExpo;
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
public class VsapExpoBatch {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;

    public VsapExpoBatch(JobRepository jobRepository,
                               PlatformTransactionManager transactionManager) {
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
    }

    @Bean
    public JdbcCursorItemReader<VsapExpo> vsapExpoReader(
            @Qualifier("primaryDataSource") DataSource primaryDataSource) {

        String sql = "SELECT EBELN, EBELP, AEDAT, TXZ01, MENGE, MEINS, NETPR, BRTWR, EMLIF, ADRN2 " +
                     "FROM GSAMDSPRD.VSAP_EXPO";

        return new JdbcCursorItemReaderBuilder<VsapExpo>()
                .name("vsapExpoReader")
                .dataSource(primaryDataSource)
                .sql(sql)
                .rowMapper(new BeanPropertyRowMapper<>(VsapExpo.class))
                .build();
    }

    @Bean
    public ItemProcessor<VsapExpo, VsapExpo> vsapExpoProcessor() {
        return expo -> {
            System.out.println("Processing VSAP_EXPO: " + expo.getEbeln() + "-" + expo.getEbelp());
            return expo;
        };
    }

    @Bean
    public JdbcBatchItemWriter<VsapExpo> vsapExpoWriter(
            @Qualifier("secondaryDataSource") DataSource secondaryDataSource) {

        String sql = "INSERT INTO target_vsap_expo " +
                    "(ebeln, ebelp, aedat, txz01, menge, meins, netpr, brtwr, emlif, adrn2) " +
                    "VALUES (:ebeln, :ebelp, :aedat, :txz01, :menge, :meins, :netpr, :brtwr, :emlif, :adrn2) " +
                    "ON CONFLICT (ebeln, ebelp) DO UPDATE SET " +
                    "aedat = EXCLUDED.aedat, " +
                    "txz01 = EXCLUDED.txz01, " +
                    "menge = EXCLUDED.menge, " +
                    "meins = EXCLUDED.meins, " +
                    "netpr = EXCLUDED.netpr, " +
                    "brtwr = EXCLUDED.brtwr, " +
                    "emlif = EXCLUDED.emlif, " +
                    "adrn2 = EXCLUDED.adrn2";

        return new JdbcBatchItemWriterBuilder<VsapExpo>()
                .dataSource(secondaryDataSource)
                .sql(sql)
                .beanMapped()
                .build();
    }

    @Bean
    public Step vsapExpoStep(ItemReader<VsapExpo> vsapExpoReader,
                            ItemProcessor<VsapExpo, VsapExpo> vsapExpoProcessor,
                            ItemWriter<VsapExpo> vsapExpoWriter) {

        return new StepBuilder("vsapExpoStep", jobRepository)
                .<VsapExpo, VsapExpo>chunk(100, transactionManager)
                .reader(vsapExpoReader)
                .processor(vsapExpoProcessor)
                .writer(vsapExpoWriter)
                .build();
    }

    @Bean
    public Job vsapExpoJob(Step vsapExpoStep) {
        return new JobBuilder("vsapExpoJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(vsapExpoStep)
                .build();
    }
}
