package com.ordertracking.verification.dto;

import org.springframework.http.MediaType;

import java.io.InputStream;

public record DocumentFile(InputStream content, MediaType contentType, String fileName) {
}
