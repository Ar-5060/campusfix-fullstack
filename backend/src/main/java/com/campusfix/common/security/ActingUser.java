package com.campusfix.common.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Put on a controller parameter of type CurrentUser:
 * {@code public X create(@ActingUser CurrentUser user)}.
 * CurrentUserArgumentResolver fills it from the X-User-Id header.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface ActingUser {
}
