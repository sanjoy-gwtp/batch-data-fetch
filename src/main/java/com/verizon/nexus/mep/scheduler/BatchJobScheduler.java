package com.verizon.nexus.mep.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class BatchJobScheduler {

    private static final Logger logger = LoggerFactory.getLogger(BatchJobScheduler.class);

    @Autowired
    private JobLauncher jobLauncher;

    @Autowired
    @Qualifier("projectMigrationJob")
    private Job projectMigrationJob;

    @Autowired
    @Qualifier("projectAccountJob")
    private Job projectAccountJob;

    @Autowired
    @Qualifier("teoMainJob")
    private Job teoMainJob;

    @Autowired
    @Qualifier("poMainJob")
    private Job poMainJob;

    @Autowired
    @Qualifier("vsapExpoJob")
    private Job vsapExpoJob;

    @Autowired
    @Qualifier("vsapRsegJob")
    private Job vsapRsegJob;

    @Autowired
    @Qualifier("vsapPsprJob")
    private Job vsapPsprJob;

    @Autowired
    @Qualifier("nearPoMaterialJob")
    private Job nearPoMaterialJob;

    @Autowired
    @Qualifier("vsapEkpoJob")
    private Job vsapEkpoJob;

    @Autowired
    @Qualifier("nsapEkpoJob")
    private Job nsapEkpoJob;

    @Autowired
    @Qualifier("nsapRsegJob")
    private Job nsapRsegJob;

    @Autowired
    @Qualifier("nsapPsprJob")
    private Job nsapPsprJob;

    /**
     * Scheduled to run daily at 12:00 AM (midnight)
     * Cron expression: "0 0 0 * * ?"
     * - Second: 0
     * - Minute: 0
     * - Hour: 0 (midnight)
     * - Day of month: * (every day)
     * - Month: * (every month)
     * - Day of week: ? (any)
     */
    @Scheduled(cron = "0 0 0 * * ?")
    public void runAllBatchJobs() {
        logger.info("====== Starting scheduled batch jobs execution at midnight ======");

        try {
            // Run all jobs in sequence with unique job parameters
            long timestamp = System.currentTimeMillis();

            runJob(projectMigrationJob, "projectMigrationJob", timestamp);
            runJob(projectAccountJob, "projectAccountJob", timestamp);
            runJob(teoMainJob, "teoMainJob", timestamp);
            runJob(poMainJob, "poMainJob", timestamp);
            runJob(vsapExpoJob, "vsapExpoJob", timestamp);
            runJob(vsapRsegJob, "vsapRsegJob", timestamp);
            runJob(vsapPsprJob, "vsapPsprJob", timestamp);
            runJob(nearPoMaterialJob, "nearPoMaterialJob", timestamp);
            runJob(vsapEkpoJob, "vsapEkpoJob", timestamp);
            runJob(nsapEkpoJob, "nsapEkpoJob", timestamp);
            runJob(nsapRsegJob, "nsapRsegJob", timestamp);
            runJob(nsapPsprJob, "nsapPsprJob", timestamp);

            logger.info("====== All scheduled batch jobs completed successfully ======");

        } catch (Exception e) {
            logger.error("Error occurred while running scheduled batch jobs", e);
        }
    }

    /**
     * Helper method to run a single job
     */
    private void runJob(Job job, String jobName, long timestamp) {
        try {
            logger.info("Starting job: {}", jobName);

            JobParameters jobParameters = new JobParametersBuilder()
                    .addLong("timestamp", timestamp)
                    .addString("jobName", jobName)
                    .toJobParameters();

            jobLauncher.run(job, jobParameters);

            logger.info("Completed job: {}", jobName);

        } catch (Exception e) {
            logger.error("Failed to execute job: {}", jobName, e);
            throw new RuntimeException("Job execution failed: " + jobName, e);
        }
    }
}
