package com.example.linkedinapi.client;

import com.example.linkedinapi.config.LinkedInConfig;
import com.example.linkedinapi.exception.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("LinkedInApiClient Tests with MockRestServiceServer")
class LinkedInApiClientTest {

    private LinkedInApiClient apiClient;
    private MockRestServiceServer mockServer;

    @Mock
    private LinkedInConfig config;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://www.linkedin.com");
        mockServer = MockRestServiceServer.bindTo(builder).build();
        RestClient restClient = builder.build();

        when(config.getCookieHeader()).thenReturn("li_at=test_cookie; JSESSIONID=\"ajax:12345\"");
        when(config.getCsrfToken()).thenReturn("ajax:12345");

        apiClient = new LinkedInApiClient(restClient, config);
    }

    @Test
    @DisplayName("Should successfully return raw response on 200 OK")
    void shouldReturnRawResponseOn200() {
        String expectedResponse = "{\"success\": true, \"data\": {}}";

        mockServer.expect(requestTo("https://www.linkedin.com/voyager/api/identity/dash/profiles?q=memberIdentity&memberIdentity=satyanadella&decorationId=com.linkedin.voyager.dash.deco.identity.profile.FullProfileWithEntities-35"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("cookie", "li_at=test_cookie; JSESSIONID=\"ajax:12345\""))
                .andExpect(header("csrf-token", "ajax:12345"))
                .andRespond(withSuccess(expectedResponse, MediaType.APPLICATION_JSON));

        String raw = apiClient.fetchRawProfile("satyanadella");

        assertNotNull(raw);
        assertEquals(expectedResponse, raw);
        mockServer.verify();
    }

    @Test
    @DisplayName("Should throw LinkedInProfileNotFoundException on 404")
    void shouldThrowNotFoundOn404() {
        mockServer.expect(requestTo("https://www.linkedin.com/voyager/api/identity/dash/profiles?q=memberIdentity&memberIdentity=unknown&decorationId=com.linkedin.voyager.dash.deco.identity.profile.FullProfileWithEntities-35"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThrows(LinkedInProfileNotFoundException.class, () -> apiClient.fetchRawProfile("unknown"));
        mockServer.verify();
    }

    @Test
    @DisplayName("Should throw LinkedInAuthException on 401")
    void shouldThrowAuthExceptionOn401() {
        mockServer.expect(requestTo("https://www.linkedin.com/voyager/api/identity/dash/profiles?q=memberIdentity&memberIdentity=satyanadella&decorationId=com.linkedin.voyager.dash.deco.identity.profile.FullProfileWithEntities-35"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThrows(LinkedInAuthException.class, () -> apiClient.fetchRawProfile("satyanadella"));
        mockServer.verify();
    }

    @Test
    @DisplayName("Should throw LinkedInForbiddenException on 403")
    void shouldThrowForbiddenOn403() {
        mockServer.expect(requestTo("https://www.linkedin.com/voyager/api/identity/dash/profiles?q=memberIdentity&memberIdentity=satyanadella&decorationId=com.linkedin.voyager.dash.deco.identity.profile.FullProfileWithEntities-35"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.FORBIDDEN));

        assertThrows(LinkedInForbiddenException.class, () -> apiClient.fetchRawProfile("satyanadella"));
        mockServer.verify();
    }

    @Test
    @DisplayName("Should throw LinkedInRateLimitException on 429")
    void shouldThrowRateLimitOn429() {
        mockServer.expect(requestTo("https://www.linkedin.com/voyager/api/identity/dash/profiles?q=memberIdentity&memberIdentity=satyanadella&decorationId=com.linkedin.voyager.dash.deco.identity.profile.FullProfileWithEntities-35"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        assertThrows(LinkedInRateLimitException.class, () -> apiClient.fetchRawProfile("satyanadella"));
        mockServer.verify();
    }
}
