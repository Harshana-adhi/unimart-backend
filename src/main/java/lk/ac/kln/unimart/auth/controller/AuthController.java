package lk.ac.kln.unimart.auth.controller;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lk.ac.kln.unimart.auth.dto.LoginRequest;
import lk.ac.kln.unimart.auth.dto.RegisterRequest;
import lk.ac.kln.unimart.auth.dto.TokenResponse;
import lk.ac.kln.unimart.auth.service.AuthService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@Valid @RequestBody RegisterRequest request) {
        service.register(request);
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        TokenResponse tokenResponse = service.login(request);
        issueRefreshCookie(response, tokenResponse.universityEmail());
        return tokenResponse;
    }

    // Reads the refresh token from the httpOnly cookie the browser sends
    // automatically — never from the request body. Rotates the cookie on
    // every call.
    @PostMapping("/refresh")
    public TokenResponse refresh(@CookieValue(name = "refresh_token", required = false) String refreshToken,
                                 HttpServletResponse response) {
        TokenResponse tokenResponse = service.refresh(refreshToken);
        issueRefreshCookie(response, tokenResponse.universityEmail());
        return tokenResponse;
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, service.clearRefreshCookie().toString());
    }

    private void issueRefreshCookie(HttpServletResponse response, String universityEmail) {
        ResponseCookie cookie = service.buildRefreshCookie(universityEmail);
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}