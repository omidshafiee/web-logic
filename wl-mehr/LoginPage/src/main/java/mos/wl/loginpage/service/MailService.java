package mos.wl.loginpage.service;

import mos.wl.loginpage.config.MailProperties;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Service;

import java.util.Properties;

/** Sends plain-text mail. INTERNAL = relay without auth; EXTERNAL = auth + STARTTLS/SSL. */
@Service
public class MailService {

    private final MailProperties props;

    public MailService(MailProperties props) {
        this.props = props;
    }

    public void send(String to, String subject, String body) {
        if (props.getHost() == null || props.getHost().trim().isEmpty()
                || props.getFrom() == null || props.getFrom().trim().isEmpty()) {
            throw new IllegalStateException("Mail is not configured (MAIL_HOST / MAIL_FROM)");
        }
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(props.getHost().trim());
        sender.setPort(props.getPort());
        sender.setDefaultEncoding("UTF-8");

        Properties p = new Properties();
        p.put("mail.smtp.connectiontimeout", "10000");
        p.put("mail.smtp.timeout", "15000");
        p.put("mail.smtp.writetimeout", "15000");
        if (props.isExternal()) {
            sender.setUsername(props.getUsername());
            sender.setPassword(props.getPassword());
            p.put("mail.smtp.auth", "true");
            if (props.isSsl()) {
                p.put("mail.smtp.ssl.enable", "true");
            } else if (props.isStarttls()) {
                p.put("mail.smtp.starttls.enable", "true");
                p.put("mail.smtp.starttls.required", "true");
            }
        } else {
            p.put("mail.smtp.auth", "false");
        }
        sender.setJavaMailProperties(p);

        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setFrom(props.getFrom().trim());
        msg.setTo(to);
        msg.setSubject(subject);
        msg.setText(body);
        sender.send(msg);
    }
}
