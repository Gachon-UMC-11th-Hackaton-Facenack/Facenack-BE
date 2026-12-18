package org.example.facenack.domain.snack.repository;

import org.example.facenack.domain.snack.entity.Snack;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SnackRepository extends JpaRepository<Snack, Long> {
}
