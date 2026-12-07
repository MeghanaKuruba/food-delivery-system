package com.ordertracking.verification.repository;

import com.ordertracking.verification.entity.VehicleInsuranceVerificationRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleInsuranceVerificationRecordRepository
        extends JpaRepository<VehicleInsuranceVerificationRecord, String> {
}