package by.bsu.bioinfo.job.messaging;

import by.bsu.bioinfo.contracts.JobMessaging;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class JobRequestPublisher {

    private final RabbitTemplate rabbitTemplate;

    public JobRequestPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(JobQueuedEvent event) {
        rabbitTemplate.convertAndSend(JobMessaging.EXCHANGE, JobMessaging.REQUEST_ROUTING_KEY, event.request());
    }
}
