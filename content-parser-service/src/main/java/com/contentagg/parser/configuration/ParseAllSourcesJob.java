package com.contentagg.parser.configuration;

import com.contentagg.parser.service.ParserOrchestrationService;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.quartz.QuartzJobBean;
import org.springframework.stereotype.Component;

/**
 * Quartz job for parsing all active sources on schedule.
 */
@Component
public class ParseAllSourcesJob extends QuartzJobBean {

    private static final Logger log = LoggerFactory.getLogger(ParseAllSourcesJob.class);

    private final ParserOrchestrationService orchestrationService;

    public ParseAllSourcesJob(ParserOrchestrationService orchestrationService) {
        this.orchestrationService = orchestrationService;
    }

    @Override
    protected void executeInternal(JobExecutionContext context) throws JobExecutionException {
        log.info("Scheduled job triggered: parse all active sources");
        try {
            orchestrationService.parseAllActiveSources();
        } catch (Exception e) {
            log.error("Failed to execute scheduled parse job: {}", e.getMessage(), e);
            throw new JobExecutionException(e, false);
        }
    }
}
