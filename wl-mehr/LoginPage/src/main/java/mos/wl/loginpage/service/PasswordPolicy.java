package mos.wl.loginpage.service;

import mos.wl.loginpage.config.PasswordProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class PasswordPolicy {

    private final PasswordProperties props;

    public PasswordPolicy(PasswordProperties props) {
        this.props = props;
    }

    /** @return Persian violation messages; empty list when the password is acceptable. */
    public List<String> validate(String password, String username) {
        List<String> errors = new ArrayList<String>();
        if (password == null || password.isEmpty()) {
            errors.add("رمز عبور جدید را وارد کنید.");
            return errors;
        }
        if (password.length() < props.getMinLength()) {
            errors.add("رمز عبور باید حداقل " + props.getMinLength() + " کاراکتر باشد.");
        }
        if (password.length() > props.getMaxLength()) {
            errors.add("رمز عبور نباید بیش از " + props.getMaxLength() + " کاراکتر باشد.");
        }
        boolean upper = false;
        boolean lower = false;
        boolean special = false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isUpperCase(c)) {
                upper = true;
            } else if (Character.isLowerCase(c)) {
                lower = true;
            } else if (!Character.isLetterOrDigit(c) && !Character.isWhitespace(c)) {
                special = true;
            }
        }
        if (!upper) {
            errors.add("رمز عبور باید حداقل یک حرف بزرگ انگلیسی داشته باشد.");
        }
        if (!lower) {
            errors.add("رمز عبور باید حداقل یک حرف کوچک انگلیسی داشته باشد.");
        }
        if (!special) {
            errors.add("رمز عبور باید حداقل یک کاراکتر خاص (مانند ! @ # $ %) داشته باشد.");
        }
        if (username != null && !username.trim().isEmpty()
                && password.toLowerCase(Locale.ROOT).contains(username.trim().toLowerCase(Locale.ROOT))) {
            errors.add("رمز عبور نباید شامل نام کاربری باشد.");
        }
        return errors;
    }
}
