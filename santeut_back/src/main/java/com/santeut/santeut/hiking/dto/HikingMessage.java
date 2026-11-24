package com.santeut.santeut.hiking.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class HikingMessage {
    private MessageType type;
    private Long partyId;
    private Long userId;
    private String nickname;

    private String message; // 시스템 메세지

    private Double lat;     // 위도
    private Double lng;     // 경도

    public enum MessageType {
        ENTER,
        LEAVE,
        DISCONNECT,
        LOCATION,           // 위치
        HEALTH_WARNING,     // 건강 위험 신호
        OFF_ROUTE           // 경로 이탈
    }
}
