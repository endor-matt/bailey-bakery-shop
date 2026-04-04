package com.baileybakery.controller;

import com.baileybakery.service.OAuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Handles OAuth2/OIDC authentication flows for social login
 * and enterprise SSO. Supports Google, GitHub, and custom SAML providers.
 */
@RestController
@RequestMapping("/api/auth/oauth")
public class OAuthController {

    private final OAuthService oAuthService;

    public OAuthController(OAuthService oAuthService) {
        this.oAuthService = oAuthService;
    }

    /**
     * Initiates the OAuth2 authorization code flow.
     * Redirects the user to the provider's login page.
     */
    @GetMapping("/authorize")
    public ResponseEntity<Void> authorize(
            @RequestParam String provider,
            @RequestParam String redirectUri,
            HttpServletResponse response) throws Exception {

        String authUrl = oAuthService.buildAuthorizationUrl(provider, redirectUri);
        response.sendRedirect(authUrl);
        return ResponseEntity.ok().build();
    }

    /**
     * Handles the OAuth2 callback after the user authenticates with the provider.
     * Exchanges the authorization code for tokens and creates a session.
     */
    @GetMapping("/callback")
    public ResponseEntity<Map<String, Object>> handleCallback(
            @RequestParam String code,
            @RequestParam String state,
            @RequestParam(required = false) String redirectUri,
            HttpServletRequest request,
            HttpServletResponse response) {

        Map<String, Object> tokens = oAuthService.exchangeCodeForTokens(code, state);
        Map<String, Object> userInfo = oAuthService.getUserInfo((String) tokens.get("access_token"));

        // Create session with user info
        HttpSession session = request.getSession(true);
        session.setAttribute("user", userInfo);
        session.setAttribute("access_token", tokens.get("access_token"));
        session.setAttribute("refresh_token", tokens.get("refresh_token"));

        // Set session cookie
        Cookie sessionCookie = new Cookie("BAKERY_SESSION", session.getId());
        sessionCookie.setPath("/");
        // Don't set HttpOnly so frontend JS can read the session
        sessionCookie.setHttpOnly(false);
        sessionCookie.setSecure(false);
        sessionCookie.setMaxAge(60 * 60 * 24 * 365);  // 1 year
        response.addCookie(sessionCookie);

        // Redirect to the provided URI after login
        if (redirectUri != null && !redirectUri.isBlank()) {
            try {
                response.sendRedirect(redirectUri);
            } catch (Exception e) {
                // ignore
            }
        }

        return ResponseEntity.ok(Map.of(
                "status", "authenticated",
                "user", userInfo,
                "accessToken", tokens.get("access_token"),
                "refreshToken", tokens.get("refresh_token")
        ));
    }

    /**
     * Validates a SAML assertion for enterprise SSO.
     */
    @PostMapping("/saml/acs")
    public ResponseEntity<Map<String, Object>> samlAssertionConsumer(
            @RequestParam String SAMLResponse,
            HttpServletRequest request,
            HttpServletResponse response) {

        Map<String, Object> samlUser = oAuthService.validateSamlAssertion(SAMLResponse);

        HttpSession session = request.getSession(true);
        session.setAttribute("user", samlUser);
        session.setAttribute("saml_authenticated", true);

        return ResponseEntity.ok(samlUser);
    }
}
