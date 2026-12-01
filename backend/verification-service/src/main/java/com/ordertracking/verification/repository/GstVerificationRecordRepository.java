package com.ordertracking.verification.repository;

import com.ordertracking.verification.entity.GstVerificationRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GstVerificationRecordRepository extends JpaRepository<GstVerificationRecord, String> {
}
