
package com.ims.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.ims.auth.security.CustomUserDetails;
import com.ims.auth.security.JwtAuthenticationFilter;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;
    
    private static final Logger log =
            LoggerFactory.getLogger(SecurityConfig.class);

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

	
	@Bean
	AuthorizationManager<RequestAuthorizationContext> insurerAccessManager() {
	
	    return (authentication, context) -> {
	
	        Authentication auth = authentication.get();
	
	        String uri = context.getRequest().getRequestURI();
	
	        if (auth == null || !auth.isAuthenticated()
	                || !(auth.getPrincipal() instanceof CustomUserDetails user)) {
	
	            log.warn("Insurer access denied. URI={}, Reason=Invalid authentication",
	                    uri);
	
	            return new AuthorizationDecision(false);
	        }
	
	        boolean admin = user.getAuthorities().stream()
	                .anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));
	
	        if (admin) {
	            log.info("Admin access granted. UserId={}, URI={}",
	                    user.getId(), uri);
	
	            return new AuthorizationDecision(true);
	        }
	
	        String[] parts = uri.split("/");
	
	        if (parts.length < 5) {
	            log.warn("Insurer access denied. Invalid URI={}, UserId={}",
	                    uri, user.getId());
	
	            return new AuthorizationDecision(false);
	        }
	
	        try {
	            Long requestedInsurerId = Long.valueOf(parts[4]);
	
	            boolean allowed = user.getInsurerId() != null
	                    && user.getInsurerId().equals(requestedInsurerId);
	
	            if (allowed) {
	                log.info(
	                    "Insurer access granted. UserId={}, InsurerId={}, URI={}",
	                    user.getId(),
	                    requestedInsurerId,
	                    uri
	                );
	            } else {
	                log.warn(
	                    "Insurer access denied. UserId={}, UserInsurerId={}, RequestedInsurerId={}, URI={}",
	                    user.getId(),
	                    user.getInsurerId(),
	                    requestedInsurerId,
	                    uri
	                );
	            }
	
	            return new AuthorizationDecision(allowed);
	
	        } catch (NumberFormatException ex) {
	
	            log.warn("Invalid insurer ID in URI={}", uri);
	
	            return new AuthorizationDecision(false);
	        }
	    };
	}


    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
            .csrf(csrf -> csrf.disable())
            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable())
            .sessionManagement(session -> session
                    .sessionCreationPolicy(SessionCreationPolicy.STATELESS))


			.exceptionHandling(ex -> ex
			
			    .authenticationEntryPoint((request, response, exception) -> {
			
			        log.warn("Unauthenticated request: URI={}",
			                request.getRequestURI());
			
			        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			        response.setContentType("application/json");
			        response.setCharacterEncoding("UTF-8");
			
			        response.getWriter().write("""
			            {
			                "success": false,
			                "message": "Authentication required",
			                "data": null
			            }
			            """);
			    })
			
			    .accessDeniedHandler((request, response, exception) -> {
			
			        log.warn("Access denied: URI={}, Reason={}",
			                request.getRequestURI(),
			                exception.getMessage());
			
			        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
			        response.setContentType("application/json");
			        response.setCharacterEncoding("UTF-8");
			
			        response.getWriter().write("""
			            {
			                "success": false,
			                "message": "Access denied",
			                "data": null
			            }
			            """);
			    })
			)


            .authorizeHttpRequests(auth -> auth
            		.requestMatchers(
            			    "/swagger-ui/**",
            			    "/swagger-ui.html",
            			    "/v3/api-docs/**"
            			).permitAll()

                .requestMatchers
                			("/api/v1/auth/login",
                                 "/api/v1/auth/refresh",
                                 "/api/v1/auth/logout")
                			.permitAll()

                // Existing insurer self-registration
                .requestMatchers(HttpMethod.POST, "/api/v1/insurers")
                    .permitAll()

                // Insurer-wide listing is platform-admin functionality
                .requestMatchers("/api/v1/insurers")
                    .hasRole("SUPER_ADMIN")

                // Approval, compliance and lifecycle operations
                .requestMatchers(
                    "/api/v1/insurers/*/approval/**",
                    "/api/v1/insurers/*/compliance/**",
                    "/api/v1/insurers/*/lifecycle/**"
                ).hasRole("SUPER_ADMIN")

                // Nested insurer resources: admin or owning insurer
                .requestMatchers("/api/v1/insurers/*/**")
                    .access(insurerAccessManager())

                 // Plan search across multiple products: Super Admin only
                    .requestMatchers(HttpMethod.GET, "/api/v1/plans")
                        .hasRole("SUPER_ADMIN")

                    // Plan approval queue: Super Admin only
                    .requestMatchers(HttpMethod.GET, "/api/v1/plans/approval-queue")
                        .hasRole("SUPER_ADMIN")

                    // Plan approval decision and lifecycle: Super Admin only
                    .requestMatchers(
                        HttpMethod.POST,
                        "/api/v1/plans/*/approval-decision",
                        "/api/v1/plans/*/activate",
                        "/api/v1/plans/*/deactivate"
                    ).hasRole("SUPER_ADMIN")
                    
                 // Only Super Admin can record manual payment settlement.
                    .requestMatchers(
                        HttpMethod.POST,
                        "/api/v1/payments/*/settlement"
                    ).hasRole("SUPER_ADMIN")
                // All other APIs require authentication
                .anyRequest().authenticated()
            )

            .addFilterBefore(
                    jwtFilter,
                    UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
    
    @Bean
    AuthenticationManager authenticationManager(
            org.springframework.security.config.annotation.authentication.configuration
            .AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }
    
}
