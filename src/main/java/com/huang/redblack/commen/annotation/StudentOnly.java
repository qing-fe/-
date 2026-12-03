package com.huang.redblack.commen.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记接口仅学生（role=1）可访问
 * <p>
 * 由 {@code AuthInterceptor} 统一校验，非学生返回 403。
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface StudentOnly {
}
