package com.limnj.media.photo.repository;

import com.limnj.media.photo.entity.Photo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PhotoRepository extends JpaRepository<Photo, Long> {
    List<Photo> findByGuestIdOrderByFlightRecordIdAscSortOrderAsc(Long guestId);

    List<Photo> findByFlightRecordIdAndGuestId(Long flightRecordId, Long guestId);
}
