package com.devteria.identity_service.service;

import java.text.ParseException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.StringJoiner;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import com.devteria.identity_service.dto.request.AuthenticationRequest;
import com.devteria.identity_service.dto.request.IntrospectRequest;
import com.devteria.identity_service.dto.request.LogoutRequest;
import com.devteria.identity_service.dto.request.RefreshRequest;
import com.devteria.identity_service.dto.response.AuthenticationResponse;
import com.devteria.identity_service.dto.response.IntrospectResponse;
import com.devteria.identity_service.entity.InvalidatedToken;
import com.devteria.identity_service.entity.User;
import com.devteria.identity_service.exception.AppException;
import com.devteria.identity_service.exception.ErrorCode;
import com.devteria.identity_service.repository.InvalidatedTokenRepository;
import com.devteria.identity_service.repository.UserRepository;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuthenticationService {
    UserRepository userRepository;
    InvalidatedTokenRepository invalidatedTokenRepository;

    @NonFinal
    @Value("${jwt.signerKey}")
    protected String SIGNER_KEY;

    @NonFinal
    @Value("${jwt.valid-duration}")
    protected long VALID_DURATION;

    @NonFinal
    @Value("${jwt.refreshable-duration}")
    protected long REFRESHABLE_DURATION;

    public IntrospectResponse introspect(IntrospectRequest request)
            throws JOSEException, ParseException { // /  hàm kiểm tra token hợp lệ -> trả về IntrospectResponse
        var token = request.getToken();
        boolean isValid = true;

        try {
            verifyToken(token, false); // / Kiểm tra token
        } catch (AppException e) {
            isValid = false;
        }

        return IntrospectResponse.builder().valid(isValid).build();
    }

    public AuthenticationResponse authenticate(AuthenticationRequest request) { // /  kiểm tra đăng nhập
        log.info("SignerKey : {}", SIGNER_KEY);
        var user = userRepository
                .findByUsername(request.getUsername()) . /// lấy ra user trong database theo username , nếu không có throw ra AppException
                orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(10);
        boolean authenticated = passwordEncoder.matches(request.getPassword(), user.getPassword());

        if (!authenticated) throw new AppException(ErrorCode.UN_AUTHENTICATED);

        var token = generateToken(user);

        return AuthenticationResponse.builder().token(token).authenticated(true).build();
    }

    public void logout(LogoutRequest request)
            throws JOSEException, ParseException { // /  khi gọi logout sẽ lưu token đó vào bảng invalidatedToken
        try {
            var signToken = verifyToken(
                    request.getToken(),
                    true); /// để isRefresh là true tránh trường hợp throw ra lỗi ở verify(Token) khi token đã hết hạn-> k lưu được vào blacklist -> có thể sử dụng token đã logout để refresh
            String jti = signToken.getJWTClaimsSet().getJWTID(); // / lấy ra jti có trong token
            Date expiryTime = signToken.getJWTClaimsSet().getExpirationTime(); // / lấy ra expiration có trong token

            InvalidatedToken invalidatedToken =
                    InvalidatedToken.builder().id(jti).expiryTime(expiryTime).build();

            invalidatedTokenRepository.save(invalidatedToken);
        } catch (AppException exception) {
            log.info("Token already expired");
        }
    }

    public AuthenticationResponse refreshToken(RefreshRequest request) throws ParseException, JOSEException {
        var signedJWT = verifyToken(request.getToken(), true);
        var jit = signedJWT.getJWTClaimsSet().getJWTID(); /// lấy ra id của token
        var expiryTime = signedJWT.getJWTClaimsSet().getExpirationTime(); /// lấy ra expiryTimne của token

        InvalidatedToken invalidatedToken = InvalidatedToken.builder() /// logout token cũ
                .id(jit)
                .expiryTime(expiryTime)
                .build();

        invalidatedTokenRepository.save(invalidatedToken);

        var username = signedJWT.getJWTClaimsSet().getSubject(); /// lấy ra username của token hiện tại

        var user = userRepository
                .findByUsername(username)
                .orElseThrow( /// lấy ra user trong bảng user
                        () -> new AppException(ErrorCode.UN_AUTHENTICATED));

        var token = generateToken(user); /// tạo token mới

        return AuthenticationResponse.builder().token(token).authenticated(true).build();
    }

    private SignedJWT verifyToken(String token, boolean isRefresh)
            throws JOSEException,
                    ParseException { ///  ham kiem tra token : nếu lỗi throw ra appexception - nếu hợp lệ trả về SignedJWT (gồm các thông tin có trong token đã dược giải mã)

        JWSVerifier verifier = new MACVerifier(SIGNER_KEY.getBytes());

        SignedJWT signedJWT = SignedJWT.parse(token);

        Date expityTime =
                (isRefresh) ///  kiểm tra xem đang verifier cho việc authentication hay refreshtoken để biết sử dụng hạn thời gian nào
                        ? new Date(signedJWT
                                .getJWTClaimsSet()
                                .getIssueTime()
                                .toInstant()
                                .plus(REFRESHABLE_DURATION, ChronoUnit.SECONDS)
                                .toEpochMilli())
                        : signedJWT.getJWTClaimsSet().getExpirationTime();

        var verified = signedJWT.verify(verifier);

        if (!(verified && expityTime.after(new Date()))) throw new AppException(ErrorCode.UN_AUTHENTICATED);

        if (invalidatedTokenRepository /// Kiểm tra xem token có trong bảng tokenInvalid không
                .existsById(signedJWT.getJWTClaimsSet().getJWTID())) throw new AppException(ErrorCode.UN_AUTHENTICATED);

        return signedJWT;
    }

    private String generateToken(User user) { // /  hàm tạo token
        JWSHeader header = new JWSHeader(JWSAlgorithm.HS512);

        JWTClaimsSet jwtClaimsSet = new JWTClaimsSet.Builder()
                .subject(user.getUsername())
                .issuer("devteria.com") // /  thường truyền vào domain
                .issueTime(new Date())
                .expirationTime(new Date(
                        Instant.now().plus(VALID_DURATION, ChronoUnit.SECONDS).toEpochMilli())) // /  thời hạn của token
                .jwtID(UUID.randomUUID().toString()) /// ID cua token
                .claim("scope", buildScope(user))
                .build();

        Payload payload = new Payload(jwtClaimsSet.toJSONObject());

        JWSObject jwsObject = new JWSObject(header, payload);
        ///  để spotlesss tắt format
        // spotless : off
        try {
            jwsObject.sign(new MACSigner(SIGNER_KEY.getBytes()));
            return jwsObject.serialize();
        } catch (JOSEException e) {
            log.error("Cannot create token", e);
            throw new RuntimeException(e);
        }
        // spotless : on
        ///  để spotlesss bật format
    }

    private String buildScope(User user) {
        StringJoiner stringJoiner = new StringJoiner(" ");

        if (!CollectionUtils.isEmpty(user.getRoles())) {
            user.getRoles().forEach(role -> {
                stringJoiner.add("ROLE_" + role.getName()); // / gán prefix
                if (!CollectionUtils.isEmpty(role.getPermissions())) {
                    role.getPermissions().forEach(permission -> {
                        stringJoiner.add(permission.getName());
                    });
                }
            });
        }
        return stringJoiner.toString();
    }
}
