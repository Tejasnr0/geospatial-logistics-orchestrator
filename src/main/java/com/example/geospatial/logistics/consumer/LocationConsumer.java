package com.example.geospatial.logistics.consumer;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import com.example.geospatial.logistics.dto.DriverLocationDto;
import com.example.geospatial.logistics.service.SpatialService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class LocationConsumer {

    private final SpatialService spatialService;

    // This method is triggered every time a message hits the "driver-locations" topic
    @KafkaListener(topics = "driver-locations", groupId = "logistics-group")
    public void consume(DriverLocationDto location) {
        log.info("Consumed location for driver: {}", location.driverId());
        
        // Hand off the data to the Spatial Service to index it in Redis
        spatialService.updateDriverLocation(location);
    }
}
