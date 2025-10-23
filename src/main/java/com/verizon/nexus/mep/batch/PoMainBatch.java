package com.verizon.nexus.mep.batch;

import com.verizon.nexus.mep.model.PoMain;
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
public class PoMainBatch {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;

    public PoMainBatch(JobRepository jobRepository,
                             PlatformTransactionManager transactionManager) {
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
    }

    @Bean
    public JdbcCursorItemReader<PoMain> poMainReader(
            @Qualifier("primaryDataSource") DataSource primaryDataSource) {

        String sql = "SELECT PO_NUM, TEO_NUM, VEND_CODE, PO_STATUS, PO_ISSUE_DATE " +
                     "FROM VNADSPRD.CCP_PO_MAIN";

        return new JdbcCursorItemReaderBuilder<PoMain>()
                .name("poMainReader")
                .dataSource(primaryDataSource)
                .sql(sql)
                .rowMapper(new BeanPropertyRowMapper<>(PoMain.class))
                .build();
    }

    @Bean
    public ItemProcessor<PoMain, PoMain> poMainProcessor() {
        return po -> {
            System.out.println("Processing PO: " + po.getPoNum());
            return po;
        };
    }

    @Bean
    public JdbcBatchItemWriter<PoMain> poMainWriter(
            @Qualifier("secondaryDataSource") DataSource secondaryDataSource) {

        String sql = "INSERT INTO target_po_main " +
                    "(po_num, teo_num, vend_code, po_status, po_issue_date) " +
                    "VALUES (:poNum, :teoNum, :vendCode, :poStatus, :poIssueDate) " +
                    "ON CONFLICT (po_num) DO UPDATE SET " +
                    "teo_num = EXCLUDED.teo_num, " +
                    "vend_code = EXCLUDED.vend_code, " +
                    "po_status = EXCLUDED.po_status, " +
                    "po_issue_date = EXCLUDED.po_issue_date";

        return new JdbcBatchItemWriterBuilder<PoMain>()
                .dataSource(secondaryDataSource)
                .sql(sql)
                .beanMapped()
                .build();
    }

    @Bean
    public Step poMainStep(ItemReader<PoMain> poMainReader,
                          ItemProcessor<PoMain, PoMain> poMainProcessor,
                          ItemWriter<PoMain> poMainWriter) {

        return new StepBuilder("poMainStep", jobRepository)
                .<PoMain, PoMain>chunk(100, transactionManager)
                .reader(poMainReader)
                .processor(poMainProcessor)
                .writer(poMainWriter)
                .build();
    }

    @Bean
    public Job poMainJob(Step poMainStep) {
        return new JobBuilder("poMainJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(poMainStep)
                .build();
    }
}
