package com.recruitflow.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "recruitflow")
public class AppProperties {

    private Storage storage = new Storage();
    private Linkedin linkedin = new Linkedin();
    private Gemini gemini = new Gemini();
    private Gmail gmail = new Gmail();
    private Outreach outreach = new Outreach();
    private Cors cors = new Cors();

    public static class Storage {
        private String root = "./data";

        public String getRoot() { return root; }
        public void setRoot(String root) { this.root = root; }
    }

    public static class Linkedin {
        private String sessionPath = "./data/linkedin/session.json";

        public String getSessionPath() { return sessionPath; }
        public void setSessionPath(String sessionPath) { this.sessionPath = sessionPath; }
    }

    public static class Gemini {
        private String apiKey = "";
        private String model = "gemini-2.0-flash";

        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }
        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
    }

    public static class Gmail {
        private String email = "";
        private String appPassword = "";
        private String adminBcc = "";
        private String defaultCc = "";

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getAppPassword() { return appPassword; }
        public void setAppPassword(String appPassword) { this.appPassword = appPassword; }
        public String getAdminBcc() { return adminBcc; }
        public void setAdminBcc(String adminBcc) { this.adminBcc = adminBcc; }
        public String getDefaultCc() { return defaultCc; }
        public void setDefaultCc(String defaultCc) { this.defaultCc = defaultCc; }
    }

    public static class Outreach {
        private int dailyLimit = 30;
        private int delaySeconds = 3;
        private int defaultFollowupDays = 7;
        private String defaultMode = "TEST";

        public int getDailyLimit() { return dailyLimit; }
        public void setDailyLimit(int dailyLimit) { this.dailyLimit = dailyLimit; }
        public int getDelaySeconds() { return delaySeconds; }
        public void setDelaySeconds(int delaySeconds) { this.delaySeconds = delaySeconds; }
        public int getDefaultFollowupDays() { return defaultFollowupDays; }
        public void setDefaultFollowupDays(int defaultFollowupDays) { this.defaultFollowupDays = defaultFollowupDays; }
        public String getDefaultMode() { return defaultMode; }
        public void setDefaultMode(String defaultMode) { this.defaultMode = defaultMode; }
    }

    public static class Cors {
        private String allowedOrigins = "http://localhost:5173";

        public String getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(String allowedOrigins) { this.allowedOrigins = allowedOrigins; }
    }

    public Storage getStorage() { return storage; }
    public void setStorage(Storage storage) { this.storage = storage; }
    public Linkedin getLinkedin() { return linkedin; }
    public void setLinkedin(Linkedin linkedin) { this.linkedin = linkedin; }
    public Gemini getGemini() { return gemini; }
    public void setGemini(Gemini gemini) { this.gemini = gemini; }
    public Gmail getGmail() { return gmail; }
    public void setGmail(Gmail gmail) { this.gmail = gmail; }
    public Outreach getOutreach() { return outreach; }
    public void setOutreach(Outreach outreach) { this.outreach = outreach; }
    public Cors getCors() { return cors; }
    public void setCors(Cors cors) { this.cors = cors; }
}
