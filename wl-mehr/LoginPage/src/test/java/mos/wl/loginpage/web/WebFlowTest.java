package mos.wl.loginpage.web;

import mos.wl.loginpage.service.LoginService;
import mos.wl.loginpage.service.PasswordResetService;
import mos.wl.loginpage.service.ResetResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;

@SpringBootTest(properties = {
        "oas.base-url=http://oas.test:9502",
        "oas.extra-fields=j_character_encoding=UTF-8"
})
@AutoConfigureMockMvc
class WebFlowTest {

    @Autowired
    private MockMvc mvc;
    @MockBean
    private LoginService loginService;
    @MockBean
    private PasswordResetService resetService;

    @Test
    void pagesRender() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk())
                .andExpect(content().string(containsString("فراموشی رمز عبور")));
        mvc.perform(get("/forgot-password")).andExpect(status().isOk());
        mvc.perform(get("/reset-password?token=bad")).andExpect(status().isOk())
                .andExpect(content().string(containsString("نامعتبر")));
        mvc.perform(get("/health")).andExpect(status().isOk());
    }

    @Test
    void postWithoutCsrfIsRejected() throws Exception {
        mvc.perform(post("/login").param("username", "a").param("password", "b"))
                .andExpect(status().isForbidden());
    }

    @Test
    void successRendersAutoSubmitFormToOasWithoutCsrfLeak() throws Exception {
        when(loginService.login(anyString(), anyString())).thenReturn(LoginService.Outcome.SUCCESS);
        mvc.perform(post("/login").with(csrf()).param("username", "john").param("password", "pw"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("action=\"http://oas.test:9502/bi-security-login/j_security_check\"")))
                .andExpect(content().string(containsString("name=\"j_username\"")))
                .andExpect(content().string(containsString("name=\"j_character_encoding\"")))
                .andExpect(content().string(not(containsString("_csrf"))));
    }

    @Test
    void wrongPasswordShowsMessage() throws Exception {
        when(loginService.login(anyString(), anyString())).thenReturn(LoginService.Outcome.INVALID);
        mvc.perform(post("/login").with(csrf()).param("username", "john").param("password", "x"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("نام کاربری یا رمز عبور اشتباه است")));
    }

    @Test
    void forgotAnswerIsAlwaysTheSame() throws Exception {
        mvc.perform(post("/forgot-password").with(csrf()).param("username", "nobody").param("email", "a@b.com"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("اگر اطلاعات واردشده صحیح باشد")));
    }

    @Test
    void resetSuccessPage() throws Exception {
        when(resetService.resetPassword(anyString(), anyString(), anyString()))
                .thenReturn(ResetResult.of(ResetResult.Status.SUCCESS));
        mvc.perform(post("/reset-password").with(csrf()).param("token", "t")
                .param("password", "p").param("confirm", "p"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("با موفقیت تغییر کرد")));
    }
}
