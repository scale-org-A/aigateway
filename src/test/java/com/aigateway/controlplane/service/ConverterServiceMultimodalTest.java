package com.aigateway.controlplane.service;

import com.aigateway.controlplane.domain.dto.InBoundDTO;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;

public class ConverterServiceMultimodalTest {

    private static final String JPG_PATH = "C:\\Users\\김진환\\Documents\\workspaces\\aigateway\\src\\test\\resources\\files\\data.jpg";
    private static final String PDF_PATH = "C:\\Users\\김진환\\Documents\\workspaces\\aigateway\\src\\test\\resources\\files\\gateway.pdf";
    private static final String DOC_PATH = "C:\\Users\\김진환\\Documents\\workspaces\\aigateway\\src\\test\\resources\\files\\doc.docx";

    public static void main(String[] args) throws IOException {
        // printPart("JPG", JPG_PATH, "image/jpeg");
        printPart("docx", DOC_PATH, "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        // printPart("PDF", PDF_PATH, "application/pdf");
    }

    private static void printPart(String label, String path, String mimeType) throws IOException {
        InBoundDTO.Part part = fileToInBoundPart(new File(path), mimeType);

        Path outFile = Paths.get(path).getParent().resolve(label.toLowerCase() + "_base64.txt");
        String content = "type    : " + part.getType() + "\n"
                + "mimeType: " + part.getMimeType() + "\n"
                + "base64  : " + part.getBase64() + "\n";
        Files.writeString(outFile, content);

        System.out.println("=== " + label + " → " + outFile + " ===");
    }

    public static InBoundDTO.Part fileToInBoundPart(File file, String mimeType) throws IOException {
        byte[] bytes = Files.readAllBytes(file.toPath());
        String base64 = Base64.getEncoder().encodeToString(bytes);
        String type = mimeType.startsWith("image/") ? "image" : "file";
        return InBoundDTO.Part.builder()
                .type(type)
                .mimeType(mimeType)
                .base64(base64)
                .build();
    }
}
