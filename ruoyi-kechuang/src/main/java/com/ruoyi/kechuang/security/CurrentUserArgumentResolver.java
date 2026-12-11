package com.ruoyi.kechuang.security;

import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/** 将控制器方法中的 {@code @CurrentUser SessionPrincipal} 解析为当前若依登录用户对应的科创身份。 */
@Component
public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

    private final KechuangIdentityResolver identityResolver;

    public CurrentUserArgumentResolver(KechuangIdentityResolver identityResolver) {
        this.identityResolver = identityResolver;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentUser.class)
                && SessionPrincipal.class.isAssignableFrom(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory) {
        return identityResolver.resolveCurrentUser();
    }
}
