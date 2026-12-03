package by.bsu.bioinfo.executor.config;

import by.bsu.bioinfo.contracts.JobMessaging;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    @Bean
    public TopicExchange jobsExchange() {
        return new TopicExchange(JobMessaging.EXCHANGE, true, false);
    }

    @Bean
    public Queue requestQueue() {
        return QueueBuilder.durable(JobMessaging.REQUEST_QUEUE).build();
    }

    @Bean
    public Queue statusQueue() {
        return QueueBuilder.durable(JobMessaging.STATUS_QUEUE).build();
    }

    @Bean
    public Binding requestBinding(Queue requestQueue, TopicExchange jobsExchange) {
        return BindingBuilder.bind(requestQueue).to(jobsExchange).with(JobMessaging.REQUEST_ROUTING_KEY);
    }

    @Bean
    public Binding statusBinding(Queue statusQueue, TopicExchange jobsExchange) {
        return BindingBuilder.bind(statusQueue).to(jobsExchange).with(JobMessaging.STATUS_ROUTING_KEY);
    }

    @Bean
    public MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter("by.bsu.bioinfo.contracts");
    }
}
