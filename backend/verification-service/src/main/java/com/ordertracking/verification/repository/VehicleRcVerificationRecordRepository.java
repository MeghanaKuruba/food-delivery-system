package com.ordertracking.verification.repository;

import com.ordertracking.verification.entity.VehicleRcVerificationRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleRcVerificationRecordRepository
        extends JpaRepository<VehicleRcVerificationRecord, String> {
}
