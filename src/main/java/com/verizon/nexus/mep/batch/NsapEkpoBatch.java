package com.verizon.nexus.mep.batch;

import com.verizon.nexus.mep.model.NsapEkpo;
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
public class NsapEkpoBatch {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;

    public NsapEkpoBatch(JobRepository jobRepository,
                               PlatformTransactionManager transactionManager) {
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
    }

    @Bean
    public JdbcCursorItemReader<NsapEkpo> nsapEkpoReader(
            @Qualifier("primaryDataSource") DataSource primaryDataSource) {

        String sql = "SELECT EBELN, EBELP, AEDAT, TXZ01, MENGE, MEINS, NETPR, BRTWR, EMLIF, ADRN2 " +
                     "FROM GSAMDSPRD.NSAP_EKPO";

        return new JdbcCursorItemReaderBuilder<NsapEkpo>()
                .name("nsapEkpoReader")
                .dataSource(primaryDataSource)
                .sql(sql)
                .rowMapper(new BeanPropertyRowMapper<>(NsapEkpo.class))
                .build();
    }

    @Bean
    public ItemProcessor<NsapEkpo, NsapEkpo> nsapEkpoProcessor() {
        return ekpo -> {
            System.out.println("Processing NSAP_EKPO: " + ekpo.getEbeln() + "-" + ekpo.getEbelp());
            return ekpo;
        };
    }

    @Bean
    public JdbcBatchItemWriter<NsapEkpo> nsapEkpoWriter(
            @Qualifier("secondaryDataSource") DataSource secondaryDataSource) {

        String sql = "INSERT INTO target_nsap_ekpo " +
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

        return new JdbcBatchItemWriterBuilder<NsapEkpo>()
                .dataSource(secondaryDataSource)
                .sql(sql)
                .beanMapped()
                .build();
    }

    @Bean
    public Step nsapEkpoStep(ItemReader<NsapEkpo> nsapEkpoReader,
                            ItemProcessor<NsapEkpo, NsapEkpo> nsapEkpoProcessor,
                            ItemWriter<NsapEkpo> nsapEkpoWriter) {

        return new StepBuilder("nsapEkpoStep", jobRepository)
                .<NsapEkpo, NsapEkpo>chunk(100, transactionManager)
                .reader(nsapEkpoReader)
                .processor(nsapEkpoProcessor)
                .writer(nsapEkpoWriter)
                .build();
    }

    @Bean
    public Job nsapEkpoJob(Step nsapEkpoStep) {
        return new JobBuilder("nsapEkpoJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(nsapEkpoStep)
                .build();
    }
}
