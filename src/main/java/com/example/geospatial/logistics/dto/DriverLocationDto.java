package com.example.geospatial.logistics.dto;

public record DriverLocationDto( 
    String driverId,
    double latitude,
    double longitude,
    long timestamp) // Always use timestamps for geospatial data to handle "out of order" pings
{

}
