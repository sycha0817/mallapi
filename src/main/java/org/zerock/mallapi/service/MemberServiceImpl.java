package org.zerock.mallapi.service;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.zerock.mallapi.domain.Member;
import org.zerock.mallapi.domain.MemberRole;
import org.zerock.mallapi.dto.MemberDTO;
import org.zerock.mallapi.dto.MemberModifyDTO;
import org.zerock.mallapi.repository.MemberRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;

@Service
@RequiredArgsConstructor
@Log4j2
@SuppressWarnings("null")
public class MemberServiceImpl implements MemberService {

    private static final String KAKAO_GET_USER_URL = "https://kapi.kakao.com/v2/user/me";

    private static final String NAVER_TOKEN_URL = "https://nid.naver.com/oauth2.0/token";

    private static final String NAVER_GET_USER_URL = "https://openapi.naver.com/v1/nid/me";

    private static final String NAVER_CLIENT_ID = "OxQ9O1hm1DYGS8n7Ko9X";

    private static final String NAVER_CLIENT_SECRET = "wJQDVkswJD";

    private static final String GOOGLE_TOKEN_URL = "https://oauth2.googleapis.com/token";

    private static final String GOOGLE_GET_USER_URL = "https://www.googleapis.com/oauth2/v2/userinfo";

    private static final String GOOGLE_CLIENT_ID = "GOOGLE_CLIENT_ID_HERE";

    private static final String GOOGLE_CLIENT_SECRET = "GOOGLE_CLIENT_SECRET_HERE";

    private static final String GOOGLE_REDIRECT_URI = "http://localhost:3000/member/google";

    private final MemberRepository memberRepository;

    private final PasswordEncoder passwordEncoder;

    @Override
    public MemberDTO getKakaoMember(String accessToken) {

        String email = Objects.requireNonNull(
                getEmailFromKakaoAccessToken(accessToken),
                "email must not be null");

        log.info("email: " + email);

        Optional<Member> result = memberRepository.findById(email);

        if (result.isPresent()) {
            return entityToDTO(result.get());
        }

        Member socialMember = makeSocialMember(email);

        Member savedMember = memberRepository.save(socialMember);

        return entityToDTO(savedMember);
    }

    @Override
    public MemberDTO getNaverMember(String code, String state) {

        String accessToken = getNaverAccessToken(code, state);

        String email = Objects.requireNonNull(
                getEmailFromNaverAccessToken(accessToken),
                "email must not be null");

        log.info("naver email: " + email);

        Optional<Member> result = memberRepository.findById(email);

        if (result.isPresent()) {
            return entityToDTO(result.get());
        }

        Member socialMember = makeSocialMember(email);

        Member savedMember = memberRepository.save(socialMember);

        return entityToDTO(savedMember);
    }

    @Override
    public MemberDTO getGoogleMember(String code) {

        String accessToken = getGoogleAccessToken(code);

        String email = Objects.requireNonNull(
                getEmailFromGoogleAccessToken(accessToken),
                "email must not be null");

        log.info("google email: " + email);

        Optional<Member> result = memberRepository.findById(email);

        if (result.isPresent()) {
            return entityToDTO(result.get());
        }

        Member socialMember = makeSocialMember(email);

        Member savedMember = memberRepository.save(socialMember);

        return entityToDTO(savedMember);
    }

    @Override
    public void modifyMember(MemberModifyDTO memberModifyDTO) {

        String email = Objects.requireNonNull(
                memberModifyDTO.getEmail(),
                "email must not be null");

        String pw = Objects.requireNonNull(
                memberModifyDTO.getPw(),
                "password must not be null");

        Member member = memberRepository.findById(email).orElseThrow();

        member.changePw(passwordEncoder.encode(pw));
        member.changeSocial(false);
        member.changeNickname(memberModifyDTO.getNickname());

        memberRepository.save(member);
    }

    private String getEmailFromKakaoAccessToken(String accessToken) {

        if (accessToken == null) {
            throw new RuntimeException("Access Token is null");
        }

        RestTemplate restTemplate = new RestTemplate();

        HttpHeaders headers = new HttpHeaders();
        headers.add("Authorization", "Bearer " + accessToken);
        headers.add("Content-Type", "application/x-www-form-urlencoded");

        HttpEntity<String> entity = new HttpEntity<>(headers);

        ResponseEntity<Map<String, Object>> response =
                restTemplate.exchange(
                        KAKAO_GET_USER_URL,
                        HttpMethod.GET,
                        entity,
                        new ParameterizedTypeReference<Map<String, Object>>() {
                        });

        log.info(response);

        Map<String, Object> bodyMap = response.getBody();

        if (bodyMap == null) {
            throw new RuntimeException("Kakao response body is null");
        }

        log.info("------------------------------------");
        log.info(bodyMap);

        Object kakaoAccountObj = bodyMap.get("kakao_account");

        if (!(kakaoAccountObj instanceof Map<?, ?> kakaoAccount)) {
            throw new RuntimeException("Kakao account is null");
        }

        log.info("kakaoAccount: " + kakaoAccount);

        Object emailObj = kakaoAccount.get("email");

        if (emailObj == null) {
            throw new RuntimeException("Kakao email is null");
        }

        return emailObj.toString();
    }

    private String getNaverAccessToken(String code, String state) {

        if (code == null) {
            throw new RuntimeException("Naver code is null");
        }

        if (state == null) {
            throw new RuntimeException("Naver state is null");
        }

        RestTemplate restTemplate = new RestTemplate();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("grant_type", "authorization_code");
        params.add("client_id", NAVER_CLIENT_ID);
        params.add("client_secret", NAVER_CLIENT_SECRET);
        params.add("code", code);
        params.add("state", state);

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(params, headers);

        ResponseEntity<Map<String, Object>> response =
                restTemplate.exchange(
                        NAVER_TOKEN_URL,
                        HttpMethod.POST,
                        entity,
                        new ParameterizedTypeReference<Map<String, Object>>() {
                        });

        log.info(response);

        Map<String, Object> bodyMap = response.getBody();

        if (bodyMap == null) {
            throw new RuntimeException("Naver token response body is null");
        }

        Object accessTokenObj = bodyMap.get("access_token");

        if (accessTokenObj == null) {
            throw new RuntimeException("Naver access token is null");
        }

        return accessTokenObj.toString();
    }

    private String getEmailFromNaverAccessToken(String accessToken) {

        if (accessToken == null) {
            throw new RuntimeException("Access Token is null");
        }

        RestTemplate restTemplate = new RestTemplate();

        HttpHeaders headers = new HttpHeaders();
        headers.add("Authorization", "Bearer " + accessToken);

        HttpEntity<String> entity = new HttpEntity<>(headers);

        ResponseEntity<Map<String, Object>> response =
                restTemplate.exchange(
                        NAVER_GET_USER_URL,
                        HttpMethod.GET,
                        entity,
                        new ParameterizedTypeReference<Map<String, Object>>() {
                        });

        log.info(response);

        Map<String, Object> bodyMap = response.getBody();

        if (bodyMap == null) {
            throw new RuntimeException("Naver response body is null");
        }

        log.info("------------------------------------");
        log.info(bodyMap);

        Object responseObj = bodyMap.get("response");

        if (!(responseObj instanceof Map<?, ?> responseMap)) {
            throw new RuntimeException("Naver response is null");
        }

        log.info("naver response: " + responseMap);

        Object emailObj = responseMap.get("email");

        if (emailObj == null) {
            throw new RuntimeException("Naver email is null");
        }

        return emailObj.toString();
    }

    private String getGoogleAccessToken(String code) {

        if (code == null) {
            throw new RuntimeException("Google code is null");
        }

        RestTemplate restTemplate = new RestTemplate();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("grant_type", "authorization_code");
        params.add("client_id", GOOGLE_CLIENT_ID);
        params.add("client_secret", GOOGLE_CLIENT_SECRET);
        params.add("redirect_uri", GOOGLE_REDIRECT_URI);
        params.add("code", code);

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(params, headers);

        ResponseEntity<Map<String, Object>> response =
                restTemplate.exchange(
                        GOOGLE_TOKEN_URL,
                        HttpMethod.POST,
                        entity,
                        new ParameterizedTypeReference<Map<String, Object>>() {
                        });

        log.info(response);

        Map<String, Object> bodyMap = response.getBody();

        if (bodyMap == null) {
            throw new RuntimeException("Google token response body is null");
        }

        Object accessTokenObj = bodyMap.get("access_token");

        if (accessTokenObj == null) {
            throw new RuntimeException("Google access token is null");
        }

        return accessTokenObj.toString();
    }

    private String getEmailFromGoogleAccessToken(String accessToken) {

        if (accessToken == null) {
            throw new RuntimeException("Access Token is null");
        }

        RestTemplate restTemplate = new RestTemplate();

        HttpHeaders headers = new HttpHeaders();
        headers.add("Authorization", "Bearer " + accessToken);

        HttpEntity<String> entity = new HttpEntity<>(headers);

        ResponseEntity<Map<String, Object>> response =
                restTemplate.exchange(
                        GOOGLE_GET_USER_URL,
                        HttpMethod.GET,
                        entity,
                        new ParameterizedTypeReference<Map<String, Object>>() {
                        });

        log.info(response);

        Map<String, Object> bodyMap = response.getBody();

        if (bodyMap == null) {
            throw new RuntimeException("Google response body is null");
        }

        Object emailObj = bodyMap.get("email");

        if (emailObj == null) {
            throw new RuntimeException("Google email is null");
        }

        return emailObj.toString();
    }

    private String makeTempPassword() {

        StringBuilder buffer = new StringBuilder();

        for (int i = 0; i < 10; i++) {
            buffer.append((char) ((int) (Math.random() * 55) + 65));
        }

        return buffer.toString();
    }

    private Member makeSocialMember(String email) {

        String tempPassword = makeTempPassword();

        log.info("tempPassword: " + tempPassword);

        String nickname = "소셜회원";

        Member member = Member.builder()
                .email(email)
                .pw(passwordEncoder.encode(tempPassword))
                .nickname(nickname)
                .social(true)
                .build();

        member.addRole(MemberRole.USER);

        return member;
    }
}