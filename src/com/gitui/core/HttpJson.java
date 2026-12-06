package com.gitui.core;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 极简 HTTP 客户端：优先用 JDK 自带实现，
 * 遇到 TLS 握手失败时回退到系统 curl（Windows 上走 schannel 证书栈）。
 */
public final class HttpJson {

    public static final class Response {
        public final int status;
        public final String body;

        Response(int status, String body) {
            this.status = status;
            this.body = body;
        }
    }

    private HttpJson() {
    }

    public static Response call(String method, String url, Map<String, String> headers, String body) {
        try {
            return jdk(method, url, headers, body);
        } catch (Exception jdkError) {
            Response curl = curl(method, url, headers, body);
            if (curl != null) {
                return curl;
            }
            throw new IllegalStateException("网络请求失败：" + jdkError.getMessage(), jdkError);
        }
    }

    private static Response jdk(String method, String url, Map<String, String> headers, String body)
            throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setRequestMethod(method);
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(10000);
        connection.setRequestProperty("User-Agent", "GitUI");
        connection.setRequestProperty("Accept", "application/json");
        if (headers != null) {
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                connection.setRequestProperty(entry.getKey(), entry.getValue());
            }
        }
        if (body != null) {
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body.getBytes(StandardCharsets.UTF_8));
            }
        }
        try {
            int code = connection.getResponseCode();
            InputStream stream = code >= 400 ? connection.getErrorStream() : connection.getInputStream();
            return new Response(code, read(stream));
        } finally {
            connection.disconnect();
        }
    }

    /** 系统 curl 回退；Windows 10+ 自带，默认使用 schannel。 */
    private static Response curl(String method, String url, Map<String, String> headers, String body) {
        try {
            File out = File.createTempFile("gitui-http", ".json");
            out.deleteOnExit();
            java.util.List<String> command = new java.util.ArrayList<>();
            command.add("curl");
            command.add("-sS");
            command.add("--max-time");
            command.add("30");
            command.add("-X");
            command.add(method);
            command.add("-o");
            command.add(out.getAbsolutePath());
            command.add("-w");
            command.add("%{http_code}");
            command.add("-H");
            command.add("User-Agent: GitUI");
            if (headers != null) {
                for (Map.Entry<String, String> entry : headers.entrySet()) {
                    command.add("-H");
                    command.add(entry.getKey() + ": " + entry.getValue());
                }
            }
            if (body != null) {
                command.add("-H");
                command.add("Content-Type: application/json; charset=UTF-8");
                command.add("--data-binary");
                command.add(body);
            }
            command.add(url);
            ProcessBuilder builder = new ProcessBuilder(command);
            builder.redirectErrorStream(true);
            Process process = builder.start();
            StringBuilder stdout = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    stdout.append(line);
                }
            }
            if (!process.waitFor(40, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return null;
            }
            int code = Integer.parseInt(stdout.toString().trim());
            String text = new String(Files.readAllBytes(out.toPath()), StandardCharsets.UTF_8);
            Files.deleteIfExists(out.toPath());
            return new Response(code, text);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String read(InputStream stream) throws Exception {
        if (stream == null) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                text.append(line);
            }
        }
        return text.toString();
    }
}
