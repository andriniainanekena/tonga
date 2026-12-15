package com.tonga.satsia.presence;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PresenceRepository extends JpaRepository<Presence, Long> {
  List<Presence> findByPresenceDate(LocalDate date);

  List<Presence> findByPersonIdOrderByPresenceDateDescPeriodAsc(long personId);

  List<Presence> findByPresenceDateBetweenOrderByPresenceDateAsc(LocalDate from, LocalDate to);

  Optional<Presence> findByPersonIdAndPresenceDateAndPeriod(
      long personId, LocalDate date, Period period);

  @Modifying
  @Query("delete from Presence a where a.person.id = :personId")
  void deleteByPersonId(@Param("personId") long personId);
}
