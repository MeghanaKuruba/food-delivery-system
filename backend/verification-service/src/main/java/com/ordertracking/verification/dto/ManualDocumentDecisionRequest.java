package com.ordertracking.verification.dto;

import com.ordertracking.verification.enums.DocumentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ManualDocumentDecisionRequest {

    @NotNull
    private DocumentStatus decision;

    @Size(max = 500)
    private String reason;
}