package com.limnj.flight_record_service.record.repository;

import com.limnj.flight_record_service.record.entity.FlightRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;


@Repository
public interface FlightRecordRepository extends JpaRepository<FlightRecord, Long> {
    List<FlightRecord> findByGuestIdOrderByFlightDateDescIdDesc(Long guestId);
}
