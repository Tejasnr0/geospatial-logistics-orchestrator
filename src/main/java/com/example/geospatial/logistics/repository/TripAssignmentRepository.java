package com.example.geospatial.logistics.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.geospatial.logistics.model.TripAssignment;

@Repository
public interface TripAssignmentRepository extends JpaRepository<TripAssignment,Long >{

}
