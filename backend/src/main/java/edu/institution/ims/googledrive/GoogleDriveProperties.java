package edu.institution.ims.googledrive;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.google-drive")
public class GoogleDriveProperties {
    private String clientId = "";
    private String clientSecret = "";
    private String redirectUri = "http://localhost:8080/api/v1/admin/google-drive/oauth/callback";
    private String frontendRedirectUrl = "http://localhost:3010/admin/settings/academic-sessions";
    private String scope = "https://www.googleapis.com/auth/drive https://www.googleapis.com/auth/userinfo.email";
    private String oauthStateSecret = "";
    private int workerThreads = 4;
    private int maxRetries = 8;
    private boolean retryEnabled = true;

    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }
    public String getClientSecret() { return clientSecret; }
    public void setClientSecret(String clientSecret) { this.clientSecret = clientSecret; }
    public String getRedirectUri() { return redirectUri; }
    public void setRedirectUri(String redirectUri) { this.redirectUri = redirectUri; }
    public String getFrontendRedirectUrl() { return frontendRedirectUrl; }
    public void setFrontendRedirectUrl(String frontendRedirectUrl) { this.frontendRedirectUrl = frontendRedirectUrl; }
    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }
    public String getOauthStateSecret() { return oauthStateSecret; }
    public void setOauthStateSecret(String oauthStateSecret) { this.oauthStateSecret = oauthStateSecret; }
    public int getWorkerThreads() { return workerThreads; }
    public void setWorkerThreads(int workerThreads) { this.workerThreads = workerThreads; }
    public int getMaxRetries() { return maxRetries; }
    public void setMaxRetries(int maxRetries) { this.maxRetries = maxRetries; }
    public boolean isRetryEnabled() { return retryEnabled; }
    public void setRetryEnabled(boolean retryEnabled) { this.retryEnabled = retryEnabled; }
}
