package com.yowyob.demo.adapter.out.persistence.repository;

import com.yowyob.demo.adapter.out.persistence.entity.ReportEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportJpaRepository extends JpaRepository<ReportEntity, Long> {
}

