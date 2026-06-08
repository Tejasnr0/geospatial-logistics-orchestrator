package com.example.geospatial.logistics.api;

import com.example.geospatial.logistics.dto.DriverLocationDto;
import com.example.geospatial.logistics.producer.LocationProducer;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/ingest")
@RequiredArgsConstructor // This creates the constructor for LocationProducer automatically
public class IngestionController {

    private final LocationProducer locationProducer;

    @PostMapping("/location")
    public ResponseEntity<String> updateLocation(@RequestBody DriverLocationDto location) {
        // Hand off the data to the producer
        locationProducer.sendLocation(location);
        
        // Return 202 Accepted - tells the driver's phone "We got it, thanks!"
        return ResponseEntity.accepted().body("Location data sent to stream.");
    }
}