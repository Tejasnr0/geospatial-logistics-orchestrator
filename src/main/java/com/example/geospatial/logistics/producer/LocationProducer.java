package com.example.geospatial.logistics.producer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.example.geospatial.logistics.dto.DriverLocationDto;


@Service
@Slf4j
@RequiredArgsConstructor
public class LocationProducer {
    private final KafkaTemplate<String, DriverLocationDto> kafkaTemplate;

    private static final String TOPIC = "driver-locations";

    public void sendLocation(DriverLocationDto location) {
        log.info("Producing location to Kafka for driver: {}", location.driverId());
        
        /*
         * We use the driverId as the 'Key'. 
         * Why? Kafka uses the key to ensure all pings from the SAME driver 
         * always go to the SAME partition. This keeps the location history in order!
         */
        kafkaTemplate.send(TOPIC, location.driverId(), location);
    }
}
