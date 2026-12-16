package com.fixora.fixora.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "fixora")
public class AppProperties {

    private final Storage storage = new Storage();
    private final Admin admin = new Admin();
    private final Ai ai = new Ai();

    public Storage getStorage() {
        return storage;
    }

    public Admin getAdmin() {
        return admin;
    }

    public Ai getAi() {
        return ai;
    }

    public static class Storage {
        private String uploadDir = "./uploads/complaints";
        private int maxFilesPerComplaint = 5;
        private long maxFileSizeBytes = 5 * 1024 * 1024;

        public String getUploadDir() {
            return uploadDir;
        }

        public void setUploadDir(String uploadDir) {
            this.uploadDir = uploadDir;
        }

        public int getMaxFilesPerComplaint() {
            return maxFilesPerComplaint;
        }

        public void setMaxFilesPerComplaint(int maxFilesPerComplaint) {
            this.maxFilesPerComplaint = maxFilesPerComplaint;
        }

        public long getMaxFileSizeBytes() {
            return maxFileSizeBytes;
        }

        public void setMaxFileSizeBytes(long maxFileSizeBytes) {
            this.maxFileSizeBytes = maxFileSizeBytes;
        }
    }

    public static class Admin {
        private String name;
        private String email;
        private String password;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }

    public static class Ai {
        private String geminiApiKey;
        private String geminiModel = "gemini-2.5-flash";
        private String geminiBaseUrl = "https://generativelanguage.googleapis.com";
        private int timeoutMs = 8000;

        public String getGeminiApiKey() {
            return geminiApiKey;
        }

        public void setGeminiApiKey(String geminiApiKey) {
            this.geminiApiKey = geminiApiKey;
        }

        public String getGeminiModel() {
            return geminiModel;
        }

        public void setGeminiModel(String geminiModel) {
            this.geminiModel = geminiModel;
        }

        public String getGeminiBaseUrl() {
            return geminiBaseUrl;
        }

        public void setGeminiBaseUrl(String geminiBaseUrl) {
            this.geminiBaseUrl = geminiBaseUrl;
        }

        public int getTimeoutMs() {
            return timeoutMs;
        }

        public void setTimeoutMs(int timeoutMs) {
            this.timeoutMs = timeoutMs;
        }
    }
}
