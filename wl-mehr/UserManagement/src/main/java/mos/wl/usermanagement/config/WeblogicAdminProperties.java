package mos.wl.usermanagement.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import javax.validation.constraints.NotBlank;

@Component
@Validated
@ConfigurationProperties(prefix = "weblogic.admin")
public class WeblogicAdminProperties {

    @NotBlank(message = "weblogic.admin.url must be configured")
    private String url;

    @NotBlank(message = "weblogic.admin.username must be configured")
    private String username;

    @NotBlank(message = "weblogic.admin.password must be configured")
    private String password;

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
