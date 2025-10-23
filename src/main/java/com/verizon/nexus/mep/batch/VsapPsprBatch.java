package com.verizon.nexus.mep.batch;

import com.verizon.nexus.mep.model.VsapPspr;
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
public class VsapPsprBatch {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;

    public VsapPsprBatch(JobRepository jobRepository,
                               PlatformTransactionManager transactionManager) {
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
    }

    @Bean
    public JdbcCursorItemReader<VsapPspr> vsapPsprReader(
            @Qualifier("primaryDataSource") DataSource primaryDataSource) {

        String sql = "SELECT POSID, POST1, POSKI, VERNR, VERNA, ASTNA " +
                     "FROM GSAMDSPRD.VSAP_PSPR";

        return new JdbcCursorItemReaderBuilder<VsapPspr>()
                .name("vsapPsprReader")
                .dataSource(primaryDataSource)
                .sql(sql)
                .rowMapper(new BeanPropertyRowMapper<>(VsapPspr.class))
                .build();
    }

    @Bean
    public ItemProcessor<VsapPspr, VsapPspr> vsapPsprProcessor() {
        return pspr -> {
            System.out.println("Processing VSAP_PSPR: " + pspr.getPosid());
            return pspr;
        };
    }

    @Bean
    public JdbcBatchItemWriter<VsapPspr> vsapPsprWriter(
            @Qualifier("secondaryDataSource") DataSource secondaryDataSource) {

        String sql = "INSERT INTO target_vsap_pspr " +
                    "(posid, post1, poski, vernr, verna, astna) " +
                    "VALUES (:posid, :post1, :poski, :vernr, :verna, :astna) " +
                    "ON CONFLICT (posid) DO UPDATE SET " +
                    "post1 = EXCLUDED.post1, " +
                    "poski = EXCLUDED.poski, " +
                    "vernr = EXCLUDED.vernr, " +
                    "verna = EXCLUDED.verna, " +
                    "astna = EXCLUDED.astna";

        return new JdbcBatchItemWriterBuilder<VsapPspr>()
                .dataSource(secondaryDataSource)
                .sql(sql)
                .beanMapped()
                .build();
    }

    @Bean
    public Step vsapPsprStep(ItemReader<VsapPspr> vsapPsprReader,
                            ItemProcessor<VsapPspr, VsapPspr> vsapPsprProcessor,
                            ItemWriter<VsapPspr> vsapPsprWriter) {

        return new StepBuilder("vsapPsprStep", jobRepository)
                .<VsapPspr, VsapPspr>chunk(100, transactionManager)
                .reader(vsapPsprReader)
                .processor(vsapPsprProcessor)
                .writer(vsapPsprWriter)
                .build();
    }

    @Bean
    public Job vsapPsprJob(Step vsapPsprStep) {
        return new JobBuilder("vsapPsprJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(vsapPsprStep)
                .build();
    }
}
