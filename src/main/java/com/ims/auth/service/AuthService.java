
package com.ims.auth.service;

import com.ims.auth.dto.request.*;
import com.ims.auth.dto.response.AuthResponse;

public interface AuthService {

    AuthResponse login(LoginRequest request);

    AuthResponse refresh(RefreshTokenRequest request);

    void logout(RefreshTokenRequest request);

    Long createUser(CreateUserRequest request);
}
