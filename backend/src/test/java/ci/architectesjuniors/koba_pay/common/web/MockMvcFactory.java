package ci.architectesjuniors.koba_pay.common.web;

import org.springframework.core.MethodParameter;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import ci.architectesjuniors.koba_pay.common.exception.GlobalExceptionHandler;
import ci.architectesjuniors.koba_pay.common.security.AuthUser;

public final class MockMvcFactory {

    private MockMvcFactory() {
    }

    public static MockMvc standalone(Object controller) {
        return standalone(controller, null);
    }

    public static MockMvc standalone(Object controller, AuthUser authenticatedUser) {
        HandlerMethodArgumentResolver authUserResolver = new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter parameter) {
                return AuthUser.class.equals(parameter.getParameterType());
            }

            @Override
            public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                          NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
                return authenticatedUser;
            }
        };

        return MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver(), authUserResolver)
                .build();
    }
}