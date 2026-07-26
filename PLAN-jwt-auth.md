# JWT Authentication Implementation Plan for FileNest

## Overview

Replace the current session-based authentication with JWT (JSON Web Token) authentication. All users will be assigned the `USER` role since there is no admin functionality yet.

---

## Current Architecture Analysis

### Session-Based Auth Flow (Current)
1. User sends `POST /auth/login` with username/password
2. Spring Security authenticates and creates an `HttpSession`
3. Session ID returned as `JSESSIONID` cookie
4. Subsequent requests include the cookie for session lookup
5. `@AuthenticationPrincipal UserPrincipal` resolves from SecurityContext

### Key Files Affected
| File | Change Type |
|------|-------------|
| `pom.xml` | Add JWT dependency |
| `SecurityConfig.java` | Add JWT filter, disable sessions |
| `AuthController.java` | Return JWT token on login, remove session logic |
| `CustomUserDetailsService.java` | No change needed |
| `UserPrincipal.java` | Add USER role |
| `application.properties` | Add JWT configuration |
| **NEW:** `JwtUtil.java` | Token generation/validation |
| **NEW:** `JwtAuthenticationFilter.java` | Filter to validate tokens |

---

## Implementation Steps

### Step 1: Add JWT Dependency to `pom.xml`

Add the `io.jsonwebtoken:jjwt` library (version 0.12.6):

```xml
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-api</artifactId>
    <version>0.12.6</version>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-impl</artifactId>
    <version>0.12.6</version>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-jackson</artifactId>
    <version>0.12.6</version>
    <scope>runtime</scope>
</dependency>
```

---

### Step 2: Add JWT Configuration to `application.properties`

```properties
# JWT Configuration
jwt.secret=<generate-strong-secret-base64>
jwt.expiration-ms=86400000
jwt.header=Authorization
jwt.prefix=Bearer
```

---

### Step 3: Create `JwtUtil.java` (`security/` package)

Responsibilities:
- Generate JWT token from UserPrincipal (userId, username, role)
- Validate JWT token
- Extract userId and username from token
- Secret key management via `@Value`

Token payload:
```json
{
  "sub": "username",
  "userId": 123,
  "role": "USER",
  "iat": 1721971200,
  "exp": 1722057600
}
```

---

### Step 4: Create `JwtAuthenticationFilter.java` (`filter/` package)

Extends `OncePerRequestFilter`:
1. Extract `Authorization: Bearer <token>` header
2. Validate token using `JwtUtil`
3. Extract userId and username
4. Create `UsernamePasswordAuthenticationToken` and set in `SecurityContextHolder`
5. Skip filter for `/auth/**`, `/share/**`, and Swagger paths

---

### Step 5: Update `UserPrincipal.java`

Add `USER` role to `getAuthorities()`:
```java
@Override
public Collection<? extends GrantedAuthority> getAuthorities() {
    return Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"));
}
```

---

### Step 6: Update `SecurityConfig.java`

1. Register `JwtAuthenticationFilter` before `UsernamePasswordAuthenticationFilter`
2. Change session policy to `STATELESS`
3. Keep existing permit rules

```java
http
    .csrf(csrf -> csrf.disable())
    .authorizeHttpRequests(auth -> auth
        .requestMatchers("/auth/**").permitAll()
        .requestMatchers("/share/**").permitAll()
        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/webjars/**").permitAll()
        .anyRequest().authenticated()
    )
    .sessionManagement(session -> session
        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
    )
    .formLogin(form -> form.disable())
    .httpBasic(basic -> basic.disable())
    .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
```

---

### Step 7: Update `AuthController.java`

Login endpoint returns JWT token instead of session:
```java
@PostMapping("/login")
public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody LoginRequest request) {
    Authentication authentication = authenticationManager.authenticate(
        new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
    );
    
    UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
    String token = jwtUtil.generateToken(principal);
    
    return ResponseEntity.ok(Map.of(
        "message", "Login successful",
        "token", token,
        "userId", principal.getId(),
        "username", principal.getUsername()
    ));
}
```

Remove:
- `HttpSession` parameter from login method
- Session attribute setting
- Session invalidation from logout

Logout becomes a no-op (client discards token):
```java
@PostMapping("/logout")
public ResponseEntity<Map<String, String>> logout() {
    return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
}
```

---

### Step 8: Update Controller Layer (No Changes Needed)

All controllers use `@AuthenticationPrincipal UserPrincipal` which will continue to work because:
- `JwtAuthenticationFilter` populates `SecurityContextHolder` with authentication
- `UserPrincipal` is the principal object
- Existing ownership-based authorization remains unchanged

---

## API Changes

### Login Response (Before)
```json
{
    "message": "Login successful",
    "userId": 1,
    "username": "john"
}
```

### Login Response (After)
```json
{
    "message": "Login successful",
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "userId": 1,
    "username": "john"
}
```

### Client Usage
```
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

---

## Files to Create/Modify

| # | File | Action |
|---|------|--------|
| 1 | `pom.xml` | Add jjwt dependencies |
| 2 | `application.properties` | Add JWT config |
| 3 | `security/JwtUtil.java` | **CREATE** - Token utilities |
| 4 | `filter/JwtAuthenticationFilter.java` | **CREATE** - Auth filter |
| 5 | `security/UserPrincipal.java` | Add USER role |
| 6 | `config/SecurityConfig.java` | Add JWT filter, disable sessions |
| 7 | `controller/AuthController.java` | Return JWT, remove session logic |

---

## Security Considerations

1. **Secret Key**: Must be at least 256 bits for HS256 algorithm
2. **Token Expiry**: 24 hours (configurable via `jwt.expiration-ms`)
3. **No Refresh Token**: For simplicity, single token with 24h expiry
4. **Stateless**: No server-side session storage required
5. **CORS**: If frontend on different domain, CORS config will be needed (not in scope now)

---

## Testing Checklist

- [ ] Login returns JWT token
- [ ] Protected endpoints require `Authorization: Bearer <token>` header
- [ ] Invalid/expired tokens return 401
- [ ] Register still works without auth
- [ ] Share endpoints still public
- [ ] `@AuthenticationPrincipal` resolves correctly in all controllers
- [ ] Logout returns success (client discards token)
- [ ] Rate limiting still works (filter runs before security)
