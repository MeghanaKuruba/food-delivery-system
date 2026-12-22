package com.ordertracking.verification.repository;

import com.ordertracking.verification.entity.DrivingLicenseVerificationRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DrivingLicenseVerificationRecordRepository
        extends JpaRepository<DrivingLicenseVerificationRecord, String> {
}
