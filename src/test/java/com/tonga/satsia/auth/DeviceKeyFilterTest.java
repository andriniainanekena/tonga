package com.tonga.satsia.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class DeviceKeyFilterTest {
  private static final String KEY = "test-device-key-12345";
  private final DeviceKeyFilter filter = new DeviceKeyFilter(KEY);

  @Test
  void missingKeyIsRejectedEvenWithContextPath() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("POST", "/tonga/api/rfid/scan");
    request.setContextPath("/tonga");
    MockHttpServletResponse response = new MockHttpServletResponse();
    FilterChain chain = mock(FilterChain.class);

    filter.doFilter(request, response, chain);

    assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
    verifyNoInteractions(chain);
  }

  @Test
  void validKeyContinuesChain() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/rfid/scan");
    request.addHeader("X-Device-Key", KEY);
    MockHttpServletResponse response = new MockHttpServletResponse();
    FilterChain chain = mock(FilterChain.class);

    filter.doFilter(request, response, chain);

    verify(chain).doFilter(request, response);
  }
}
