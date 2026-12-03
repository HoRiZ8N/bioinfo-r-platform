package by.bsu.bioinfo.job.messaging;

import by.bsu.bioinfo.contracts.JobMessaging;
import by.bsu.bioinfo.contracts.JobStatusEvent;
import by.bsu.bioinfo.job.service.JobService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class JobStatusListener {

    private final JobService jobService;

    public JobStatusListener(JobService jobService) {
        this.jobService = jobService;
    }

    @RabbitListener(queues = JobMessaging.STATUS_QUEUE)
    public void onStatus(JobStatusEvent event) {
        jobService.applyStatus(event);
    }
}
