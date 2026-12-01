package com.ordertracking.verification.repository;

import com.ordertracking.verification.entity.PanVerificationRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PanVerificationRecordRepository extends JpaRepository<PanVerificationRecord, String> {
}