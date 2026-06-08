package com.example.geospatial.logistics.service;

import com.example.geospatial.logistics.dto.DriverLocationDto;
import lombok.RequiredArgsConstructor;

import java.util.stream.Collectors;

import org.springframework.data.geo.Circle;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import org.springframework.data.geo.Metrics;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.domain.geo.GeoLocation;
import org.springframework.data.redis.domain.geo.GeoReference;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SpatialService {

    private final RedisTemplate<String, String> redisTemplate;
    private static final String DRIVER_GEO_KEY = "drivers:locations";

    public void updateDriverLocation(DriverLocationDto location) {
        /*
         * This is the "Goldmine" command: GEOADD
         * It stores the driverId at the specific Longitude/Latitude
         * inside a Redis Geospatial Index.
         */
        redisTemplate.opsForGeo().add(
                DRIVER_GEO_KEY,
                new Point(location.longitude(), location.latitude()),
                location.driverId());

        // Optional: Set the driver's status in a separate key
        redisTemplate.opsForValue().set("driver:status:" + location.driverId(), "AVAILABLE");
    }

    public List<String> findNearestDrivers(double latitude, double longitude, double radiusKm) {
        // 1. Define the search area (A circle around the customer's lat/long)
        Point customerLocation = new Point(longitude, latitude); // Note: Redis uses Longitude, Latitude order
        Distance searchRadius = new Distance(radiusKm, Metrics.KILOMETERS);
        Circle searchArea = new Circle(customerLocation, searchRadius);

        // 2. Configure the search parameters (Include distance sorted from nearest to
        // farthest)
        RedisGeoCommands.GeoSearchCommandArgs args = RedisGeoCommands.GeoSearchCommandArgs
                .newGeoSearchArgs()
                .includeDistance()
                .sortAscending()
                .limit(5); // We only want the top 5 closest drivers

        // 3. Execute the search against our "drivers:locations" key
        GeoResults<RedisGeoCommands.GeoLocation<String>> results = redisTemplate.opsForGeo().search(DRIVER_GEO_KEY,
                GeoReference.fromCoordinate(customerLocation), // Search origin point
                searchRadius,                                  // Search radius distance
                args                                           // Arguments (sorting, limit, extra fields)
          );

        // 4. Extract the Driver IDs from the results
        if (results == null)
            return List.of();

        return results.getContent().stream()
                .map(geoResult -> geoResult.getContent().getName()) // Extracts the driverId string
                .collect(Collectors.toList());
    }
}