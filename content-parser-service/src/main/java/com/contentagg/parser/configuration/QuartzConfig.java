package com.contentagg.parser.configuration;

import org.quartz.Trigger;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.quartz.CronTriggerFactoryBean;
import org.springframework.scheduling.quartz.JobDetailFactoryBean;
import org.springframework.scheduling.quartz.SchedulerFactoryBean;

import java.util.Properties;

/**
 * Quartz scheduler configuration.
 */
@Configuration
public class QuartzConfig {

    /**
     * Job detail for parsing all sources.
     */
    @Bean
    public JobDetailFactoryBean parseAllSourcesJobDetail() {
        JobDetailFactoryBean jobDetailFactory = new JobDetailFactoryBean();
        jobDetailFactory.setJobClass(ParseAllSourcesJob.class);
        jobDetailFactory.setDescription("Trigger parsing for all active sources");
        jobDetailFactory.setDurability(true);
        jobDetailFactory.setName("parseAllSourcesJob");
        return jobDetailFactory;
    }

    /**
     * Trigger for parsing job - runs every 5 minutes by default.
     */
    @Bean
    public CronTriggerFactoryBean parseAllSourcesTrigger(JobDetailFactoryBean parseAllSourcesJobDetail) {
        CronTriggerFactoryBean trigger = new CronTriggerFactoryBean();
        trigger.setJobDetail(parseAllSourcesJobDetail.getObject());
        // Default: every 5 minutes. Can be overridden via environment variable
        String cronExpression = System.getenv().getOrDefault("PARSER_CRON_EXPRESSION", "0 */5 * * * ?");
        trigger.setCronExpression(cronExpression);
        trigger.setName("parseAllSourcesTrigger");
        return trigger;
    }

    /**
     * Quartz scheduler factory bean.
     */
    @Bean
    public SchedulerFactoryBean schedulerFactoryBean(JobDetailFactoryBean parseAllSourcesJobDetail, Trigger parseAllSourcesTrigger) {
        SchedulerFactoryBean schedulerFactoryBean = new SchedulerFactoryBean();
        schedulerFactoryBean.setJobDetails(parseAllSourcesJobDetail.getObject());
        schedulerFactoryBean.setTriggers(parseAllSourcesTrigger);

        // Configure Quartz properties
        Properties quartzProperties = new Properties();
        quartzProperties.put("org.quartz.scheduler.instanceName", "ContentParserScheduler");
        quartzProperties.put("org.quartz.scheduler.instanceId", "AUTO");
        quartzProperties.put("org.quartz.threadPool.class", "org.quartz.simpl.SimpleThreadPool");
        quartzProperties.put("org.quartz.threadPool.threadCount", "3");
        quartzProperties.put("org.quartz.threadPool.threadPriority", "5");
        quartzProperties.put("org.quartz.jobStore.class", "org.quartz.simpl.RAMJobStore");

        schedulerFactoryBean.setQuartzProperties(quartzProperties);
        schedulerFactoryBean.setOverwriteExistingJobs(true);
        schedulerFactoryBean.setStartupDelay(10); // 10 seconds delay

        return schedulerFactoryBean;
    }
}
