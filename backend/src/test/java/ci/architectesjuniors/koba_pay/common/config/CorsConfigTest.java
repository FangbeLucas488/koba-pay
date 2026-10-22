package ci.architectesjuniors.koba_pay.common.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import ci.architectesjuniors.koba_pay.auth.controller.AuthController;
import ci.architectesjuniors.koba_pay.auth.service.AuthService;
import ci.architectesjuniors.koba_pay.user.service.UserService;

/**
 * Verifies the "preflight" request (OPTIONS) that the browser sends before a
 * call coming from Angular.
 */
@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false) // we only test the MVC CORS configuration, not security
class CorsConfigTest {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    AuthService authService;
    @MockitoBean
    UserService userService;

    @Test
    void preflight_fromAllowedOrigin_isAccepted() throws Exception {
        mvc.perform(options("/api/v1/auth/login")
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
    }

    @Test
    void preflight_fromUnknownOrigin_isRejected() throws Exception {
        mvc.perform(options("/api/v1/auth/login")
                        .header("Origin", "http://site-malveillant.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }
}