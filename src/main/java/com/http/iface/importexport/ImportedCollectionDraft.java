package com.http.iface.importexport;

import java.util.ArrayList;
import java.util.List;

public class ImportedCollectionDraft {

	private String name;
	private String description = "";
	private final List<ImportedRequestDraft> requests = new ArrayList<>();
	private final List<String> warnings = new ArrayList<>();

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description == null ? "" : description;
	}

	public List<ImportedRequestDraft> getRequests() {
		return requests;
	}

	public List<String> getWarnings() {
		return warnings;
	}

	public void warn(String message) {
		if (message != null && !message.isBlank()) {
			warnings.add(message);
		}
	}
}
