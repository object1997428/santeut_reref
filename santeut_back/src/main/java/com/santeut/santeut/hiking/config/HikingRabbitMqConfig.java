package com.santeut.santeut.hiking.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HikingRabbitMqConfig {

    public static final String HIKING_TOPIC_EXCHANGE = "santeut.hiking.topic";

    /**
     * Topic Exchange 등록
     * : Hiking 서버는 큐는 몰라도 되고, 그냥 이 exchange만 알고있으면 된다
     */
    @Bean
    public TopicExchange hikingTopicExchange(){
        return new TopicExchange(HIKING_TOPIC_EXCHANGE);
    }


    /**
     * MessageConverter 설정
     * : 자바 객체인 DTO를 메세지 큐에 넣을 대 자동으로 json 변환해줌.
     */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    /**
     *  RabbitTemplate 설정
     *  json 변환기를 RabbitTemplate에 붙여주기
     */
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        rabbitTemplate.setMessageConverter(jsonMessageConverter());
        return rabbitTemplate;
    }


}
