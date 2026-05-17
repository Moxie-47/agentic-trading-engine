package com.agentic.trading.controller;

import com.agentic.trading.exception.GlobalExceptionHandler;
import com.agentic.trading.kite.config.KiteProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = StatusController.class)
@Import(GlobalExceptionHandler.class)
class StatusControllerTest {

    @Autowired private MockMvc mvc;
    @MockBean private KiteProperties props;

    @BeforeEach
    void setUp() {
        when(props.isEnabled()).thenReturn(false);
        when(props.getApiKey()).thenReturn("");
        when(props.getAccessToken()).thenReturn("");
    }

    @Test
    void status_returnsAppMetadata_kiteNotConfigured() throws Exception {
        mvc.perform(get("/api/status"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.app").value("agentic-trading"))
            .andExpect(jsonPath("$.phase").value(1))
            .andExpect(jsonPath("$.kiteEnabled").value(false))
            .andExpect(jsonPath("$.kiteConfigured").value(false))
            .andExpect(jsonPath("$.timestamp").isString());
    }

    @Test
    void status_marksKiteConfigured_whenApiKeyAndAccessTokenSet() throws Exception {
        when(props.getApiKey()).thenReturn("api-key");
        when(props.getAccessToken()).thenReturn("access-token");
        when(props.isEnabled()).thenReturn(true);
        mvc.perform(get("/api/status"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.kiteEnabled").value(true))
            .andExpect(jsonPath("$.kiteConfigured").value(true));
    }

    @Test
    void status_marksKiteNotConfigured_whenOnlyApiKeyPresent() throws Exception {
        when(props.getApiKey()).thenReturn("api-key");
        when(props.getAccessToken()).thenReturn("");
        mvc.perform(get("/api/status"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.kiteConfigured").value(false));
    }
}
