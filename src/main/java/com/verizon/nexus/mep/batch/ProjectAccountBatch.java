package com.verizon.nexus.mep.batch;

import com.verizon.nexus.mep.model.ProjectAccount;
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
public class ProjectAccountBatch {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;

    public ProjectAccountBatch(JobRepository jobRepository,
                                     PlatformTransactionManager transactionManager) {
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
    }

    @Bean
    public JdbcCursorItemReader<ProjectAccount> projectAccountReader(
            @Qualifier("primaryDataSource") DataSource primaryDataSource) {

        String sql = "SELECT SEQID, VSAP_SITECODE, PRJCODE, YEAR, WBS_ELEMENT " +
                     "FROM VNADSPRD.CCP_PROJECT_ACCOUNT " +
                     "WHERE PRJCODE LIKE '%C'";

        return new JdbcCursorItemReaderBuilder<ProjectAccount>()
                .name("projectAccountReader")
                .dataSource(primaryDataSource)
                .sql(sql)
                .rowMapper(new BeanPropertyRowMapper<>(ProjectAccount.class))
                .build();
    }

    @Bean
    public ItemProcessor<ProjectAccount, ProjectAccount> projectAccountProcessor() {
        return account -> {
            System.out.println("Processing project account: " + account.getSeqid());
            return account;
        };
    }

    @Bean
    public JdbcBatchItemWriter<ProjectAccount> projectAccountWriter(
            @Qualifier("secondaryDataSource") DataSource secondaryDataSource) {

        String sql = "INSERT INTO target_project_account " +
                    "(seqid, vsap_sitecode, prjcode, year, wbs_element) " +
                    "VALUES (:seqid, :vsapSiteCode, :prjCode, :year, :wbsElement) " +
                    "ON CONFLICT (seqid) DO UPDATE SET " +
                    "vsap_sitecode = EXCLUDED.vsap_sitecode, " +
                    "prjcode = EXCLUDED.prjcode, " +
                    "year = EXCLUDED.year, " +
                    "wbs_element = EXCLUDED.wbs_element";

        return new JdbcBatchItemWriterBuilder<ProjectAccount>()
                .dataSource(secondaryDataSource)
                .sql(sql)
                .beanMapped()
                .build();
    }

    @Bean
    public Step projectAccountStep(ItemReader<ProjectAccount> projectAccountReader,
                                   ItemProcessor<ProjectAccount, ProjectAccount> projectAccountProcessor,
                                   ItemWriter<ProjectAccount> projectAccountWriter) {

        return new StepBuilder("projectAccountStep", jobRepository)
                .<ProjectAccount, ProjectAccount>chunk(100, transactionManager)
                .reader(projectAccountReader)
                .processor(projectAccountProcessor)
                .writer(projectAccountWriter)
                .build();
    }

    @Bean
    public Job projectAccountJob(Step projectAccountStep) {
        return new JobBuilder("projectAccountJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(projectAccountStep)
                .build();
    }
}
