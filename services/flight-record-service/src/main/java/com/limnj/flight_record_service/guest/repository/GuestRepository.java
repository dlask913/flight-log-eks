package com.limnj.flight_record_service.guest.repository;

import com.limnj.flight_record_service.guest.entity.Guest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface GuestRepository extends JpaRepository<Guest, Long> {
    boolean existsByNickname(String nickname);

    Optional<Guest> findByNickname(String nickname);
}
