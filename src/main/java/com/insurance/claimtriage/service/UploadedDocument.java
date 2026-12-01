package com.insurance.claimtriage.service;

import com.insurance.claimtriage.domain.DocumentType;

public record UploadedDocument(DocumentType type, String fileName, String contentType, byte[] content) {
}
