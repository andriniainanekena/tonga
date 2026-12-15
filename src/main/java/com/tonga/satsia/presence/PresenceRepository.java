package com.tonga.satsia.presence;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PresenceRepository extends JpaRepository<Presence, Long> {
  List<Presence> findByPresenceDate(LocalDate date);

  List<Presence> findByPersonIdOrderByPresenceDateDescPeriodAsc(long personId);

  @Query("select distinct p.presenceDate from Presence p where p.presenceDate between :first and :last")
  Set<LocalDate> findRecordedDates(@Param("first") LocalDate first, @Param("last") LocalDate last);

  List<Presence> findByPersonIdAndPresenceDate(long personId, LocalDate date);

  @Modifying
  @Query("delete from Presence a where a.person.id = :personId")
  void deleteByPersonId(@Param("personId") long personId);
}
