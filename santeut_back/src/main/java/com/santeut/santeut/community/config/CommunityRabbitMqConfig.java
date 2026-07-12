package com.santeut.santeut.community.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CommunityRabbitMqConfig {

    public static final String EXCHANGE_TOPIC = "santeut.hiking.topic";
    public static final String QUEUE_NAME = "community.location.save.queue";
    public static final String ROUTING_KEY = "location.save";

    /**
     * Topic Exchange 등록
     * : Community 서버는 큐는 몰라도 되고, 그냥 이 exchange만 알고있으면 된다
     * : Hiking 서버와 동일한 exchange 바라봄
     */
    @Bean
    public TopicExchange communityHikingTopicExchange(){
        return new TopicExchange(EXCHANGE_TOPIC);
    }

    /**
     * Community 전용 Queue 생성
     */
    @Bean
    public Queue locationSaveQueue() {
        return new Queue(QUEUE_NAME);
    }

    /**
     *  exchange와 queue를 라우팅 키로 바인딩
     */

    @Bean
    public Binding locationSaveBinding(Queue locationSaveQueue, TopicExchange communityHikingTopicExchange) {
        return BindingBuilder.bind(locationSaveQueue).to(communityHikingTopicExchange).with(ROUTING_KEY);
    }

    /**
     * MessageConverter 설정
     * : 자바 객체인 DTO를 메세지 큐에 넣을 대 자동으로 json 변환해줌.
     * : 받은 json을 DTO 변환
     */
    @Bean
    public MessageConverter communityJsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }


    /**
     *  RabbitListener가 메세지 수신할 때 사용할 Factory 설정
     *  json 변환기 강제 주입
     *
     *  : 스프링이 하나의 프로젝트에서 여러 json 변환기가 감지되어서 자동 주입을 포기하기 때문에,
     *  수동으로 리스터 팩토리 구성
     */
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory,
            MessageConverter communityJsonMessageConverter) {

        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(communityJsonMessageConverter); // 핵심: JSON 변환기 장착

        // 수동 ACK 활성화
        factory.setAcknowledgeMode(AcknowledgeMode.MANUAL);

        // 트래픽 부하시를 위해 최대 스레드 수 증가
        factory.setConcurrentConsumers(3);
        factory.setMaxConcurrentConsumers(10);

        return factory;
    }

}
