package com.santeut.santeut.community.common;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class GeometryUtil {

    private final ObjectMapper objectMapper = new ObjectMapper();

    // 공간 팩토리를 미리 생성하여 재사용
    private final GeometryFactory geometryFactory = new GeometryFactory(new PrecisionModel(), 4326);

    /**
     * JSON 좌표 문자열 리스트를 LineString 객체로 변환
     */
    public LineString toLineString(List<String> jsonLocations) {
        if (jsonLocations == null || jsonLocations.isEmpty()) {
            return null;
        }

        try {
            Coordinate[] coordinates = new Coordinate[jsonLocations.size()];
            for (int i = 0; i < jsonLocations.size(); i++) {
                JsonNode node = objectMapper.readTree(jsonLocations.get(i));
                coordinates[i] = new Coordinate(node.get("lng").asDouble(), node.get("lat").asDouble());
            }
            return geometryFactory.createLineString(coordinates);

        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("좌표 JSON 데이터 파싱 중 오류가 발생했습니다.", e);
        }
    }
}