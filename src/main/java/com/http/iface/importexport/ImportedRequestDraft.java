package com.http.iface.importexport;

import com.http.iface.web.dto.RequestDto;

/**
 * One request to persist after parsing an import file.
 *
 * @param folderName null = collection root; one-level folder only
 */
public record ImportedRequestDraft(String folderName, RequestDto request) {
}
