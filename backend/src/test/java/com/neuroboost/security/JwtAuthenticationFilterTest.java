package com.neuroboost.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JwtAuthenticationFilterTest {

    @Mock private JwtUtil jwtUtil;
    @Mock private UserDetailsService userDetailsService;
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;
    @Mock private FilterChain chain;

    @InjectMocks private JwtAuthenticationFilter filter;

    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        userDetails = new org.springframework.security.core.userdetails.User("user", "pass", List.of());
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // классы хороших данных
    @Test
    void doFilter_validBearerToken_setsAuthenticationAndProceeds() throws Exception {
        when(request.getRequestURI()).thenReturn("/protected");
        when(request.getHeader("Authorization")).thenReturn("Bearer abc");
        when(jwtUtil.extractUsername("abc")).thenReturn("user");
        when(userDetailsService.loadUserByUsername("user")).thenReturn(userDetails);
        when(jwtUtil.validateToken("abc", "user")).thenReturn(true);

        filter.doFilterInternal(request, response, chain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertEquals(userDetails, auth.getPrincipal());
        verify(chain).doFilter(request, response);
    }

    // классы плохих данных
    @Test
    void doFilter_invalidToken_doesNotSetAuthAndProceeds() throws Exception {
        when(request.getRequestURI()).thenReturn("/protected");
        when(request.getHeader("Authorization")).thenReturn("Bearer abc");
        when(jwtUtil.extractUsername("abc")).thenReturn("user");
        when(userDetailsService.loadUserByUsername("user")).thenReturn(userDetails);
        when(jwtUtil.validateToken("abc", "user")).thenReturn(false);

        filter.doFilterInternal(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain).doFilter(request, response);
    }

    // классы плохих данных
    @Test
    void doFilter_nonBearerHeader_skipsTokenExtraction() throws Exception {
        when(request.getRequestURI()).thenReturn("/protected");
        when(request.getHeader("Authorization")).thenReturn("Basic xxx");

        filter.doFilterInternal(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(jwtUtil, never()).extractUsername(anyString());
        verify(chain).doFilter(request, response);
    }

    // разделение на классы эквивалентности
    @Test
    void doFilter_publicPath_skipsAuthenticationEntirely() throws Exception {
        when(request.getRequestURI()).thenReturn("/health");

        filter.doFilterInternal(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(jwtUtil, never()).extractUsername(anyString());
        verify(userDetailsService, never()).loadUserByUsername(anyString());
        verify(chain).doFilter(request, response);
    }

    // разделение на классы эквивалентности
    @Test
    void doFilter_missingAuthHeader_skipsAuth() throws Exception {
        when(request.getRequestURI()).thenReturn("/protected");
        when(request.getHeader("Authorization")).thenReturn(null);

        filter.doFilterInternal(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(jwtUtil, never()).extractUsername(anyString());
        verify(chain).doFilter(request, response);
    }

    // анализ граничных условий
    @Test
    void doFilter_bearerPrefixWithEmptyToken_callsAuthenticateWithEmptyToken() throws Exception {
        when(request.getRequestURI()).thenReturn("/protected");
        when(request.getHeader("Authorization")).thenReturn("Bearer ");

        filter.doFilterInternal(request, response, chain);

        verify(jwtUtil).extractUsername("");
        verify(chain).doFilter(request, response);
    }

    // анализ граничных условий
    @Test
    void doFilter_publicPathBoundary_nearMatchIsNotPublic() throws Exception {
        when(request.getRequestURI()).thenReturn("/health2");
        when(request.getHeader("Authorization")).thenReturn(null);

        filter.doFilterInternal(request, response, chain);

        verify(request).getHeader("Authorization");
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    // угадывание ошибок
    @Test
    void doFilter_alreadyAuthenticated_skipsTokenValidation() throws Exception {
        when(request.getRequestURI()).thenReturn("/protected");
        when(request.getHeader("Authorization")).thenReturn("Bearer abc");
        when(jwtUtil.extractUsername("abc")).thenReturn("user");
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("existing", null));

        filter.doFilterInternal(request, response, chain);

        verify(jwtUtil, never()).validateToken(anyString(), anyString());
        verify(chain).doFilter(request, response);
    }

    // структурированное базисное тестирование
    @Test
    void doFilter_coversPublicAndProtectedBranches() throws Exception {
        when(request.getRequestURI()).thenReturn("/health");
        filter.doFilterInternal(request, response, chain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());

        when(request.getRequestURI()).thenReturn("/protected");
        when(request.getHeader("Authorization")).thenReturn("Bearer abc");
        when(jwtUtil.extractUsername("abc")).thenReturn("user");
        when(userDetailsService.loadUserByUsername("user")).thenReturn(userDetails);
        when(jwtUtil.validateToken("abc", "user")).thenReturn(true);
        filter.doFilterInternal(request, response, chain);
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());

        verify(chain, atLeastOnce()).doFilter(request, response);
    }

    // тестирование основанное на потоках данных
    @Test
    void doFilter_tokenDataFlowsToAuthenticationPrincipal() throws Exception {
        when(request.getRequestURI()).thenReturn("/protected");
        when(request.getHeader("Authorization")).thenReturn("Bearer abc");
        when(jwtUtil.extractUsername("abc")).thenReturn("user");
        when(userDetailsService.loadUserByUsername("user")).thenReturn(userDetails);
        when(jwtUtil.validateToken("abc", "user")).thenReturn(true);

        filter.doFilterInternal(request, response, chain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertEquals("user", auth.getName());
        assertEquals(userDetails, auth.getPrincipal());
    }
}