package com.santeut.santeut.hiking.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // 잠시 CSRF 보호 기능 끄기
                .csrf(csrf -> csrf.disable())

                // 모든 HTTP 요청에 대한 권한 설정
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/portfolio/**").permitAll() // 웹소켓 엔드포인트 연결은 조건 없이 허용!
                        .anyRequest().permitAll() // 테스트를 위해 일단 모든 접근을 허용해둠
                );

        return http.build();
    }
}
