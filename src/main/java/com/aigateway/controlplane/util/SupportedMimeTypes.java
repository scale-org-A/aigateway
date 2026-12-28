package com.aigateway.controlplane.util;

import java.util.Set;

public final class SupportedMimeTypes {

    private SupportedMimeTypes() {}

    public static final Set<String> OPENAI = Set.of(
            "image/jpeg", "image/png"
    );

    public static final Set<String> GEMINI = Set.of(
            "image/jpeg", "image/png",
            "application/pdf",
            "text/xml", "application/xml"
    );

    public static final Set<String> CLAUDE = Set.of(
            "image/jpeg", "image/png",
            "application/pdf"
    );
}
