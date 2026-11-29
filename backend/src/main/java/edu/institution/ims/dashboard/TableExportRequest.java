package edu.institution.ims.dashboard;

import java.util.List;

public record TableExportRequest(
        String title,
        String sessionName,
        String subtitle,
        String filename,
        String format,
        List<String> headers,
        List<List<String>> rows
) {}
