package com.tonga.satsia.rfid;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ScanEventRepository extends JpaRepository<ScanEvent, Long> {
  Optional<ScanEvent> findByDeviceIdAndEventId(String deviceId, String eventId);

  List<ScanEvent> findTop8ByOrderByReceivedAtDesc();

  @Modifying
  @Query("""
      delete from ScanEvent s
      where s.personId = :id or (s.personId is null and s.cardUid = :uid)
      """)
  void deletePersonHistory(@Param("id") long personId, @Param("uid") String uid);
}
