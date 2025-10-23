package com.verizon.nexus.mep.batch;

import com.verizon.nexus.mep.model.ProjectMain;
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
import org.springframework.batch.item.database.JdbcCursorItemReader;
import org.springframework.batch.item.database.JdbcBatchItemWriter;
import org.springframework.batch.item.database.builder.JdbcCursorItemReaderBuilder;
import org.springframework.batch.item.database.builder.JdbcBatchItemWriterBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.BeanPropertyRowMapper;

import javax.sql.DataSource;

@Configuration
public class ProjectMainBatch {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;

    public ProjectMainBatch(JobRepository jobRepository,
                                  PlatformTransactionManager transactionManager) {
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
    }

    /**
     * Item Reader - Reads from Primary Database (VNADSPRD.CCP_PROJECT_MAIN)
     * Filters projects based on status and commit timestamp
     */
    @Bean
    public JdbcCursorItemReader<ProjectMain> projectReader(
            @Qualifier("primaryDataSource") DataSource primaryDataSource) {

        String sql = "SELECT SEQID, PROJECT_TYPEID, PROJECT_TITLE, VSAP_SITECODE, " +
                     "VSAP_PROJECTID, PROJECTID, ORIGINATIONDATE, TOTALCDOL, TOTALXDOL, " +
                     "TOTALMDDOL, TOTALRDOL, GRANDTOT, VERSION_NUM, PROJECT_STATUSID, " +
                     "COMMIT_TIMESTAMP " +
                     "FROM VNADSPRD.CCP_PROJECT_MAIN " +
                     "WHERE PROJECT_STATUSID NOT IN (2, 5, 6, 11, 13) " +
                     "AND COMMIT_TIMESTAMP >= TO_DATE('2023-09-24', 'YYYY-MM-DD')";

        return new JdbcCursorItemReaderBuilder<ProjectMain>()
                .name("projectReader")
                .dataSource(primaryDataSource)
                .sql(sql)
                .rowMapper(new BeanPropertyRowMapper<>(ProjectMain.class))
                .build();
    }

    /**
     * Item Processor - Transforms project data
     * Add any business logic or data validation here
     */
    @Bean
    public ItemProcessor<ProjectMain, ProjectMain> projectProcessor() {
        return project -> {
            // Add your transformation/validation logic here
            // Example: Validate data, enrich data, etc.

            // Log processing
            System.out.println("Processing project: " + project.getProjectId());

            // Return the project to be written (or return null to filter it out)
            return project;
        };
    }

    /**
     * Item Writer - Writes to Secondary Database
     * Inserts or updates project data in target database
     */
    @Bean
    public JdbcBatchItemWriter<ProjectMain> projectWriter(
            @Qualifier("secondaryDataSource") DataSource secondaryDataSource) {

        String insertSql = "INSERT INTO target_project_main " +
                          "(seqid, project_typeid, project_title, vsap_sitecode, vsap_projectid, " +
                          "projectid, originationdate, totalcdol, totalxdol, totalmddol, " +
                          "totalrdol, grandtot, version_num, project_statusid, commit_timestamp) " +
                          "VALUES (:seqid, :projectTypeId, :projectTitle, :vsapSiteCode, :vsapProjectId, " +
                          ":projectId, :originationDate, :totalCdol, :totalXdol, :totalMdol, " +
                          ":totalRdol, :grandTot, :versionNum, :projectStatusId, :commitTimestamp) " +
                          "ON CONFLICT (seqid) DO UPDATE SET " +
                          "project_typeid = EXCLUDED.project_typeid, " +
                          "project_title = EXCLUDED.project_title, " +
                          "vsap_sitecode = EXCLUDED.vsap_sitecode, " +
                          "vsap_projectid = EXCLUDED.vsap_projectid, " +
                          "projectid = EXCLUDED.projectid, " +
                          "originationdate = EXCLUDED.originationdate, " +
                          "totalcdol = EXCLUDED.totalcdol, " +
                          "totalxdol = EXCLUDED.totalxdol, " +
                          "totalmddol = EXCLUDED.totalmddol, " +
                          "totalrdol = EXCLUDED.totalrdol, " +
                          "grandtot = EXCLUDED.grandtot, " +
                          "version_num = EXCLUDED.version_num, " +
                          "project_statusid = EXCLUDED.project_statusid, " +
                          "commit_timestamp = EXCLUDED.commit_timestamp";

        return new JdbcBatchItemWriterBuilder<ProjectMain>()
                .dataSource(secondaryDataSource)
                .sql(insertSql)
                .beanMapped()
                .build();
    }

    /**
     * Batch Step - Processes projects from primary to secondary database
     */
    @Bean
    public Step projectMigrationStep(ItemReader<ProjectMain> projectReader,
                                     ItemProcessor<ProjectMain, ProjectMain> projectProcessor,
                                     ItemWriter<ProjectMain> projectWriter) {

        return new StepBuilder("projectMigrationStep", jobRepository)
                .<ProjectMain, ProjectMain>chunk(100, transactionManager)
                .reader(projectReader)
                .processor(projectProcessor)
                .writer(projectWriter)
                .build();
    }

    /**
     * Batch Job - Migrates CCP_PROJECT_MAIN data
     */
    @Bean
    public Job projectMigrationJob(Step projectMigrationStep) {
        return new JobBuilder("projectMigrationJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(projectMigrationStep)
                .build();
    }
}
//
