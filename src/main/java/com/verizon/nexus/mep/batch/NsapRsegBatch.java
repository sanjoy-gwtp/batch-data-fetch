package com.verizon.nexus.mep.batch;

import com.verizon.nexus.mep.model.NsapRseg;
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
public class NsapRsegBatch {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;

    public NsapRsegBatch(JobRepository jobRepository,
                               PlatformTransactionManager transactionManager) {
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
    }

    @Bean
    public JdbcCursorItemReader<NsapRseg> nsapRsegReader(
            @Qualifier("primaryDataSource") DataSource primaryDataSource) {

        String sql = "SELECT BELNR, GJAHR, BUZEI, EBELN, EBELP, WRBTR, SHKZG, MENGE, BSTME " +
                     "FROM GSAMDSPRD.NSAP_RSEG";

        return new JdbcCursorItemReaderBuilder<NsapRseg>()
                .name("nsapRsegReader")
                .dataSource(primaryDataSource)
                .sql(sql)
                .rowMapper(new BeanPropertyRowMapper<>(NsapRseg.class))
                .build();
    }

    @Bean
    public ItemProcessor<NsapRseg, NsapRseg> nsapRsegProcessor() {
        return rseg -> {
            System.out.println("Processing NSAP_RSEG: " + rseg.getBelnr() + "-" + rseg.getGjahr());
            return rseg;
        };
    }

    @Bean
    public JdbcBatchItemWriter<NsapRseg> nsapRsegWriter(
            @Qualifier("secondaryDataSource") DataSource secondaryDataSource) {

        String sql = "INSERT INTO target_nsap_rseg " +
                    "(belnr, gjahr, buzei, ebeln, ebelp, wrbtr, shkzg, menge, bstme) " +
                    "VALUES (:belnr, :gjahr, :buzei, :ebeln, :ebelp, :wrbtr, :shkzg, :menge, :bstme) " +
                    "ON CONFLICT (belnr, gjahr, buzei) DO UPDATE SET " +
                    "ebeln = EXCLUDED.ebeln, " +
                    "ebelp = EXCLUDED.ebelp, " +
                    "wrbtr = EXCLUDED.wrbtr, " +
                    "shkzg = EXCLUDED.shkzg, " +
                    "menge = EXCLUDED.menge, " +
                    "bstme = EXCLUDED.bstme";

        return new JdbcBatchItemWriterBuilder<NsapRseg>()
                .dataSource(secondaryDataSource)
                .sql(sql)
                .beanMapped()
                .build();
    }

    @Bean
    public Step nsapRsegStep(ItemReader<NsapRseg> nsapRsegReader,
                            ItemProcessor<NsapRseg, NsapRseg> nsapRsegProcessor,
                            ItemWriter<NsapRseg> nsapRsegWriter) {

        return new StepBuilder("nsapRsegStep", jobRepository)
                .<NsapRseg, NsapRseg>chunk(100, transactionManager)
                .reader(nsapRsegReader)
                .processor(nsapRsegProcessor)
                .writer(nsapRsegWriter)
                .build();
    }

    @Bean
    public Job nsapRsegJob(Step nsapRsegStep) {
        return new JobBuilder("nsapRsegJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(nsapRsegStep)
                .build();
    }
}
