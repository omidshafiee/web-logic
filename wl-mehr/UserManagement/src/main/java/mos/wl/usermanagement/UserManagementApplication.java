package mos.wl.usermanagement;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

@SpringBootApplication
public class UserManagementApplication extends SpringBootServletInitializer {

    /**
     * این متد برای زمانی است که اپلیکیشن به صورت WAR در سرور خارجی (مانند WebLogic) اجرا می‌شود.
     */
    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
        return application.sources(UserManagementApplication.class);
    }

    /**
     * این متد برای اجرای استاندارد اسپرینگ بوت (Local) است.
     */
    public static void main(String[] args) {
        SpringApplication.run(UserManagementApplication.class, args);
    }

}
