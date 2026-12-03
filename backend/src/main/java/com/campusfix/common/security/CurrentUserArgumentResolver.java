package com.campusfix.common.security;

import com.campusfix.common.exception.UnauthorizedException;
import com.campusfix.user.User;
import com.campusfix.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * DEMO IDENTITY, NOT SECURE: anyone can send any X-User-Id.
 * Replaced by Spring Security + JWT in Project 2.
 */
@Component
@RequiredArgsConstructor
public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

    public static final String HEADER = "X-User-Id";

    private final UserRepository userRepository;

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(ActingUser.class)
                && parameter.getParameterType().equals(CurrentUser.class);
    }

    @Override
    public CurrentUser resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                       NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        String header = webRequest.getHeader(HEADER);
        if (header == null || header.isBlank()) {
            throw new UnauthorizedException("Missing " + HEADER + " header. Choose a user first.");
        }
        long id;
        try {
            id = Long.parseLong(header.trim());
        } catch (NumberFormatException e) {
            throw new UnauthorizedException(HEADER + " must be a number");
        }
        User user = userRepository.findById(id)
                .filter(User::isActive)
                .orElseThrow(() -> new UnauthorizedException("Unknown or inactive user: " + id));
        return new CurrentUser(user.getId(), user.getFullName(), user.getRole());
    }
}
