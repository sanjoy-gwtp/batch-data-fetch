package com.verizon.nexus.mep.batch;

import com.verizon.nexus.mep.model.NsapPspr;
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
public class NsapPsprBatch {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;

    public NsapPsprBatch(JobRepository jobRepository,
                               PlatformTransactionManager transactionManager) {
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
    }

    @Bean
    public JdbcCursorItemReader<NsapPspr> nsapPsprReader(
            @Qualifier("primaryDataSource") DataSource primaryDataSource) {

        String sql = "SELECT POSID, POST1, POSKI, VERNR, VERNA, ASTNA " +
                     "FROM GSAMDSPRD.NSAP_PSPR";

        return new JdbcCursorItemReaderBuilder<NsapPspr>()
                .name("nsapPsprReader")
                .dataSource(primaryDataSource)
                .sql(sql)
                .rowMapper(new BeanPropertyRowMapper<>(NsapPspr.class))
                .build();
    }

    @Bean
    public ItemProcessor<NsapPspr, NsapPspr> nsapPsprProcessor() {
        return pspr -> {
            System.out.println("Processing NSAP_PSPR: " + pspr.getPosid());
            return pspr;
        };
    }

    @Bean
    public JdbcBatchItemWriter<NsapPspr> nsapPsprWriter(
            @Qualifier("secondaryDataSource") DataSource secondaryDataSource) {

        String sql = "INSERT INTO target_nsap_pspr " +
                    "(posid, post1, poski, vernr, verna, astna) " +
                    "VALUES (:posid, :post1, :poski, :vernr, :verna, :astna) " +
                    "ON CONFLICT (posid) DO UPDATE SET " +
                    "post1 = EXCLUDED.post1, " +
                    "poski = EXCLUDED.poski, " +
                    "vernr = EXCLUDED.vernr, " +
                    "verna = EXCLUDED.verna, " +
                    "astna = EXCLUDED.astna";

        return new JdbcBatchItemWriterBuilder<NsapPspr>()
                .dataSource(secondaryDataSource)
                .sql(sql)
                .beanMapped()
                .build();
    }

    @Bean
    public Step nsapPsprStep(ItemReader<NsapPspr> nsapPsprReader,
                            ItemProcessor<NsapPspr, NsapPspr> nsapPsprProcessor,
                            ItemWriter<NsapPspr> nsapPsprWriter) {

        return new StepBuilder("nsapPsprStep", jobRepository)
                .<NsapPspr, NsapPspr>chunk(100, transactionManager)
                .reader(nsapPsprReader)
                .processor(nsapPsprProcessor)
                .writer(nsapPsprWriter)
                .build();
    }

    @Bean
    public Job nsapPsprJob(Step nsapPsprStep) {
        return new JobBuilder("nsapPsprJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(nsapPsprStep)
                .build();
    }
}
