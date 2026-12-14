package com.tonga.satsia.person;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PersonRepository extends JpaRepository<Person, Long> {
  Optional<Person> findByRfidUid(String rfidUid);

  Optional<Person> findByCode(String code);

  List<Person> findAllByOrderByLastNameAscFirstNameAsc();

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select p from Person p where p.id = :id")
  Optional<Person> findByIdForUpdate(@Param("id") long id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select p from Person p where p.rfidUid = :uid")
  Optional<Person> findByUidForUpdate(@Param("uid") String uid);
}
