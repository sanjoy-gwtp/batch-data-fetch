package com.verizon.nexus.mep.batch;

import com.verizon.nexus.mep.model.VsapRseg;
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
public class VsapRsegBatch {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;

    public VsapRsegBatch(JobRepository jobRepository,
                               PlatformTransactionManager transactionManager) {
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
    }

    @Bean
    public JdbcCursorItemReader<VsapRseg> vsapRsegReader(
            @Qualifier("primaryDataSource") DataSource primaryDataSource) {

        String sql = "SELECT BELNR, GJAHR, BUZEI, EBELN, EBELP, WRBTR, SHKZG, MENGE, BSTME " +
                     "FROM GSAMDSPRD.VSAP_RSEG";

        return new JdbcCursorItemReaderBuilder<VsapRseg>()
                .name("vsapRsegReader")
                .dataSource(primaryDataSource)
                .sql(sql)
                .rowMapper(new BeanPropertyRowMapper<>(VsapRseg.class))
                .build();
    }

    @Bean
    public ItemProcessor<VsapRseg, VsapRseg> vsapRsegProcessor() {
        return rseg -> {
            System.out.println("Processing VSAP_RSEG: " + rseg.getBelnr() + "-" + rseg.getGjahr());
            return rseg;
        };
    }

    @Bean
    public JdbcBatchItemWriter<VsapRseg> vsapRsegWriter(
            @Qualifier("secondaryDataSource") DataSource secondaryDataSource) {

        String sql = "INSERT INTO target_vsap_rseg " +
                    "(belnr, gjahr, buzei, ebeln, ebelp, wrbtr, shkzg, menge, bstme) " +
                    "VALUES (:belnr, :gjahr, :buzei, :ebeln, :ebelp, :wrbtr, :shkzg, :menge, :bstme) " +
                    "ON CONFLICT (belnr, gjahr, buzei) DO UPDATE SET " +
                    "ebeln = EXCLUDED.ebeln, " +
                    "ebelp = EXCLUDED.ebelp, " +
                    "wrbtr = EXCLUDED.wrbtr, " +
                    "shkzg = EXCLUDED.shkzg, " +
                    "menge = EXCLUDED.menge, " +
                    "bstme = EXCLUDED.bstme";

        return new JdbcBatchItemWriterBuilder<VsapRseg>()
                .dataSource(secondaryDataSource)
                .sql(sql)
                .beanMapped()
                .build();
    }

    @Bean
    public Step vsapRsegStep(ItemReader<VsapRseg> vsapRsegReader,
                            ItemProcessor<VsapRseg, VsapRseg> vsapRsegProcessor,
                            ItemWriter<VsapRseg> vsapRsegWriter) {

        return new StepBuilder("vsapRsegStep", jobRepository)
                .<VsapRseg, VsapRseg>chunk(100, transactionManager)
                .reader(vsapRsegReader)
                .processor(vsapRsegProcessor)
                .writer(vsapRsegWriter)
                .build();
    }

    @Bean
    public Job vsapRsegJob(Step vsapRsegStep) {
        return new JobBuilder("vsapRsegJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(vsapRsegStep)
                .build();
    }
}
