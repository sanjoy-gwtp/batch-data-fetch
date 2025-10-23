package com.verizon.nexus.mep.batch;

import com.verizon.nexus.mep.model.NearPoMaterial;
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
public class NearPoMaterialBatch {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;

    public NearPoMaterialBatch(JobRepository jobRepository,
                               PlatformTransactionManager transactionManager) {
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
    }

    @Bean
    public JdbcCursorItemReader<NearPoMaterial> nearPoMaterialReader(
            @Qualifier("primaryDataSource") DataSource primaryDataSource) {

        String sql = "SELECT PONUMBER, ITEM, MATERIAL, DESCRIPTION, QUANTITY, " +
                     "BUNIT, ORDERQUANTITY, WBSELEMENT " +
                     "FROM VNADSPRD.CCP_NEAR_PO_MATERIAL";

        return new JdbcCursorItemReaderBuilder<NearPoMaterial>()
                .name("nearPoMaterialReader")
                .dataSource(primaryDataSource)
                .sql(sql)
                .rowMapper(new BeanPropertyRowMapper<>(NearPoMaterial.class))
                .build();
    }

    @Bean
    public ItemProcessor<NearPoMaterial, NearPoMaterial> nearPoMaterialProcessor() {
        return material -> {
            System.out.println("Processing NEAR PO Material: " + material.getPonumber() + "-" + material.getItem());
            return material;
        };
    }

    @Bean
    public JdbcBatchItemWriter<NearPoMaterial> nearPoMaterialWriter(
            @Qualifier("secondaryDataSource") DataSource secondaryDataSource) {

        String sql = "INSERT INTO target_near_po_material " +
                    "(ponumber, item, material, description, quantity, bunit, orderquantity, wbselement) " +
                    "VALUES (:ponumber, :item, :material, :description, :quantity, :bunit, :orderquantity, :wbselement) " +
                    "ON CONFLICT (ponumber, item) DO UPDATE SET " +
                    "material = EXCLUDED.material, " +
                    "description = EXCLUDED.description, " +
                    "quantity = EXCLUDED.quantity, " +
                    "bunit = EXCLUDED.bunit, " +
                    "orderquantity = EXCLUDED.orderquantity, " +
                    "wbselement = EXCLUDED.wbselement";

        return new JdbcBatchItemWriterBuilder<NearPoMaterial>()
                .dataSource(secondaryDataSource)
                .sql(sql)
                .beanMapped()
                .build();
    }

    @Bean
    public Step nearPoMaterialStep(ItemReader<NearPoMaterial> nearPoMaterialReader,
                                   ItemProcessor<NearPoMaterial, NearPoMaterial> nearPoMaterialProcessor,
                                   ItemWriter<NearPoMaterial> nearPoMaterialWriter) {

        return new StepBuilder("nearPoMaterialStep", jobRepository)
                .<NearPoMaterial, NearPoMaterial>chunk(100, transactionManager)
                .reader(nearPoMaterialReader)
                .processor(nearPoMaterialProcessor)
                .writer(nearPoMaterialWriter)
                .build();
    }

    @Bean
    public Job nearPoMaterialJob(Step nearPoMaterialStep) {
        return new JobBuilder("nearPoMaterialJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(nearPoMaterialStep)
                .build();
    }
}
