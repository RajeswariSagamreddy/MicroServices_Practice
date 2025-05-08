package com.epam.resourceservice.rabbitmqconfig;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

	@Value("${resource.queue.name}")
    private String queueName;

    @Value("${resource.exchange.name}")
    private String exchangeName;

    @Value("${resource.routing.single}")
    private String singleRoutingKey;
	
	@Value("${resource.routing.bulk}")
    private String bulkRoutingKey;
    
    @Value("${resource.listqueue.name}")
	private String resourceListQueue;
	
	@Bean
    Queue singleResourceQueue() {
        return new Queue(queueName);
    }

    @Bean
    Queue bulkResourceQueue() {
        return new Queue(resourceListQueue);
    }
    
    @Bean
    TopicExchange resourceExchange() {
        return new TopicExchange(exchangeName);
    }
    
    @Bean
    Binding bindingSingleResourceQueue() {
        return BindingBuilder.bind(singleResourceQueue())
                .to(resourceExchange())
                .with(singleRoutingKey);
    }

    @Bean
    Binding bindingBulkResourceQueue() {
        return BindingBuilder.bind(bulkResourceQueue())
                .to(resourceExchange())
                .with(bulkRoutingKey);
    }

    @Bean
    Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        template.setUseDirectReplyToContainer(true);
        template.setReplyTimeout(10000);
        return template;
    }

}