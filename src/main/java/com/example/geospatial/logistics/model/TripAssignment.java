package com.example.geospatial.logistics.model;

import jakarta.persistence.*;
import lombok.*;
import org.locationtech.jts.geom.Point;
import java.time.LocalDateTime;

@Entity
@Table(name = "trip_assignments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TripAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false, unique = true)
    private String orderId;

    @Column(name = "driver_id", nullable = false)
    private String driverId;

    @Column(name = "status", nullable = false)
    private String status;

    /*
     * We use JTS (Java Topology Suite) Point.
     * This maps directly to a PostGIS 'GEOMETRY(Point, 4326)' column type.
     * 4326 is the spatial reference system code (SRID) for standard global GPS coordinates (WGS 84).
     */
    @Column(columnDefinition = "geometry(Point, 4326)", name = "assignment_location")
    private Point assignmentLocation;

    @Column(name = "assigned_at", nullable = false)
    private LocalDateTime assignedAt;
}