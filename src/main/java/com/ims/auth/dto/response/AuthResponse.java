
package com.ims.auth.dto.response;

import java.util.List;

public record AuthResponse(
    String accessToken,
    String refreshToken,
    String tokenType,
    long expiresIn,
    Long userId,
    String email,
    Long insurerId,
    List<String> roles
) {}
